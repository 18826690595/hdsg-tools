package com.gameauto.pages

import android.graphics.Point
import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv
import android.graphics.Bitmap
import kotlin.math.abs
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * 单骑救主（独木桥小游戏）页面对象
 *
 * ⚠️ 模板 player.png / building.png 可能已坏，需要根据实际游戏截图重新裁剪。
 */
class SaviorPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {
        private const val TAG = "SaviorPage"

        private const val TEMPLATE_BUILDING = "templates/SaviorPage/building.png"
        private const val TEMPLATE_PLAYER = "templates/SaviorPage/player.png"
        private const val TEMPLATE_GO = "templates/SaviorPage/go.png"

        private const val MIN_PRESS_TIME = 200L
        private const val MAX_PRESS_TIME = 5000L
        private const val MAX_DISTANCE = 900

        // 桥生长速率（ms/px）
        private const val DEFAULT_SPEED = 5.0f

        private const val ROUND_SETTLE_DELAY = 4500L
        private const val Y_TOLERANCE = 100
        private const val PLAYER_X_TOLERANCE = 150
        private const val MIN_BUILDING_GAP = 150
    }

    override suspend fun isCurrentPage(): Boolean {
        val screenshot = captureScreen() ?: return false
        val template = loadTemplate(TEMPLATE_BUILDING) ?: return false
        try {
            return ImageUtilsOpencv.findTemplate(screenshot, template, threshold = 0.7f) != null
        } finally {
            screenshot.recycle()
            template.recycle()
        }
    }

    /**
     * 检测建筑：返回 Triple(leftX, rightX, buildingY)
     */
    private suspend fun detectBuildings(round: Int): Triple<Int, Int, Int>? {
        val screenshot = captureScreen() ?: return null
        val template = loadTemplate(TEMPLATE_BUILDING) ?: run { screenshot.recycle(); return null }
        try {
            val raw = ImageUtilsOpencv.findAllTemplateMatches(
                source = screenshot, templates = listOf(template),
                threshold = 0.6f, deduplicateMode = null
            )

            if (raw.size < 2) {
                // 降级再试
                screenshot.recycle(); template.recycle()
                val s2 = captureScreen() ?: return null
                val t2 = loadTemplate(TEMPLATE_BUILDING) ?: run { s2.recycle(); return null }
                val fallback = ImageUtilsOpencv.findAllTemplateMatches(
                    source = s2, templates = listOf(t2),
                    threshold = 0.45f, deduplicateMode = null
                )
                s2.recycle(); t2.recycle()
                if (fallback.size < 2) {
                    Log.e(TAG, "❌ 降级后也只有 ${fallback.size} 个建筑"); return null
                }
                return pickTwoBest(fallback, round)
            }

            return pickTwoBest(raw, round)
        } finally {
            screenshot.recycle()
            template.recycle()
        }
    }

    private fun pickTwoBest(points: List<ImageUtilsOpencv.TemplateMatchResult>, round: Int): Triple<Int, Int, Int>? {
        val medianY = points.map { it.y }.sorted().let { it[it.size / 2] }
        val filtered = points.filter { abs(it.y - medianY) < Y_TOLERANCE }.sortedBy { it.x }
        Log.d(TAG, "🏛️ 第${round}轮：原始${points.size}→Y过滤${filtered.size} (Y≈$medianY)")

        if (filtered.size < 2) return null

        // 挑间距最大的相邻对
        var bestLeft = filtered[0]
        var bestRight = filtered[1]
        var bestGap = bestRight.x - bestLeft.x
        for (i in 1 until filtered.size - 1) {
            val gap = filtered[i + 1].x - filtered[i].x
            if (gap > bestGap) {
                bestGap = gap
                bestLeft = filtered[i]
                bestRight = filtered[i + 1]
            }
        }

        if (bestGap < MIN_BUILDING_GAP) {
            Log.w(TAG, "⚠️ 建筑间距只有 ${bestGap}px（可能碎片）")
        }

        val buildingY = (bestLeft.y + bestRight.y) / 2
        Log.d(TAG, "✅ 左=${bestLeft.x}, 右=${bestRight.x}, Y=$buildingY, 间距=${bestGap}px")
        return Triple(bestLeft.x, bestRight.x, buildingY)
    }

    /**
     * 检测人物位置
     */
    private suspend fun detectPlayer(round: Int): Point? {
        val screenshot = captureScreen() ?: return null
        val template = loadTemplate(TEMPLATE_PLAYER) ?: run { screenshot.recycle(); return null }
        try {
            val match = ImageUtilsOpencv.findTemplate(screenshot, template, threshold = 0.75f)
                ?: ImageUtilsOpencv.findTemplate(screenshot, template, threshold = 0.6f)
            if (match != null) {
                Log.d(TAG, "🧍 第${round}轮：人物=(${match.x}, ${match.y}) score=${"%.2f".format(match.score)}")
                return Point(match.x, match.y)
            }
            Log.w(TAG, "❌ player.png 没匹配到"); return null
        } finally {
            screenshot.recycle(); template.recycle()
        }
    }

    suspend fun goGames(): Boolean {
        Log.d(TAG, "点击开始单骑救主游戏...")
        return clickImageOpencv(
            templateFileName = TEMPLATE_GO,
            threshold = 0.8f,
            timeoutMs = 3000
        )
    }

    /**
     * 完整游戏循环
     */
    suspend fun playFullGame(count: Int, speed: Float = DEFAULT_SPEED): Boolean {
        Log.d(TAG, "🎮 开始单骑救主，共 $count 轮 (speed=${speed}ms/px)")

        var successCount = 0

        for (round in 1..count) {
            coroutineContext.ensureActive()
            Log.d(TAG, "============= 第 $round / $count 轮 =============")

            if (!isCurrentPage()) {
                Log.w(TAG, "⚠️ 不在搭桥页面")
                if (round == 1 && !goGames()) {
                    Log.e(TAG, "❌ 无法进入游戏"); return false
                } else if (round > 1) {
                    delay(2000)
                }
            }

            val player = detectPlayer(round)
            val buildings = detectBuildings(round)
            if (buildings == null) { Log.e(TAG, "❌ 建筑检测失败"); continue }

            val (leftCenterX, rightCenterX, buildingY) = buildings

            // startX：player 离左建筑近就用 player，否则用左建筑中心
            val startX = if (player != null && abs(player.x - leftCenterX) <= PLAYER_X_TOLERANCE) {
                player.x.also { Log.d(TAG, "✅ 使用 player 位置=$it") }
            } else {
                if (player != null) Log.w(TAG, "⚠️ player.x=${player.x} 离左建筑$leftCenterX 太远")
                leftCenterX.also { Log.d(TAG, "✅ 兜底用左建筑中心=$it") }
            }

            // pressY：用建筑的 Y 坐标（桥从建筑顶部附近长出来）
            val pressY = buildingY + 5

            val distance = abs(rightCenterX - startX)
            val pressTime = distance.coerceIn(50, MAX_DISTANCE).let { (it * speed).toLong().coerceIn(MIN_PRESS_TIME, MAX_PRESS_TIME) }

            Log.d(TAG, "📐 startX=$startX → rightX=$rightCenterX → 距离=${distance}px × ${speed}ms/px = 长按 ${pressTime}ms @ Y=$pressY")

            val ok = longPress(startX, pressY, pressTime)
            if (!ok) { Log.e(TAG, "❌ 长按返回 false"); continue }
            Log.d(TAG, "✅ dispatchGesture 成功执行长按 ${pressTime}ms")

            delay(ROUND_SETTLE_DELAY)
            successCount++
        }

        Log.d(TAG, "========== 结束：成功 $successCount / $count ==========")
        return successCount > 0
    }
}
