package com.gameauto.pages

import android.graphics.Point
import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv
import android.graphics.Bitmap
import kotlin.math.abs

class SaviorPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {
        private const val TAG = "SaviorPage"

        private const val TEMPLATE_BUILDING = "templates/SaviorPage/building.png"
        private const val TEMPLATE_GO = "templates/SaviorPage/go.png"

        private const val MIN_PRESS_TIME = 200L
        private const val MAX_PRESS_TIME = 3000L
        private const val MAX_DISTANCE = 600

        // ========== 速率参数 ==========
        // 桥延伸速率：每像素需要长按多少毫秒
        // 需要根据实际游戏标定，建议值 2.0 ~ 6.0 ms/px
        // 如果桥太快 → 减小速率；如果桥太慢 → 增大速率
        private const val DEFAULT_SPEED = 1.8f  // 默认 4ms/px
        // ===============================

        private const val PRESS_RETRY_COUNT = 1
        private const val Y_TOLERANCE = 50
    }

    override suspend fun isCurrentPage(): Boolean {
        val screenshot = captureScreen() ?: return false
        val template = loadTemplate(TEMPLATE_BUILDING) ?: return false

        try {
            val match = ImageUtilsOpencv.findTemplate(screenshot, template, threshold = 0.7f)
            return match != null
        } finally {
            screenshot.recycle()
            template.recycle()  // loadTemplate 返回 copy() 副本，必须回收
        }
    }

    suspend fun getBuildingCenters(): Pair<Point, Point>? {
        val screenshot = captureScreen() ?: return null
        val template = loadTemplate(TEMPLATE_BUILDING) ?: return null

        try {
            val allMatches = ImageUtilsOpencv.findAllTemplateMatches(
                source = screenshot,
                templates = listOf(template),
                threshold = 0.7f,
                deduplicateMode = "x"
            )

            val finalMatches = if (allMatches.size < 2) {
                ImageUtilsOpencv.findAllTemplateMatches(
                    source = screenshot,
                    templates = listOf(template),
                    threshold = 0.7f,
                    deduplicateMode = null
                )
            } else {
                allMatches
            }

            if (finalMatches.size < 2) {
                Log.w(TAG, "❌ 只找到 ${finalMatches.size} 个建筑")
                return null
            }

            val sortedMatches = finalMatches.sortedBy { it.x }
            val left = sortedMatches.first()
            val right = sortedMatches.last()

            val leftPoint = Point(left.x, left.y)
            val rightPoint = Point(right.x, right.y)

            Log.d(TAG, "✅ 左建筑: (${leftPoint.x}, ${leftPoint.y}), 右建筑: (${rightPoint.x}, ${rightPoint.y})")
            return Pair(leftPoint, rightPoint)

        } finally {
            screenshot.recycle()
            template.recycle()  // loadTemplate 返回 copy() 副本，必须回收
        }
    }

    private suspend fun findAllBuildingMatches(
        screenshot: Bitmap,
        template: Bitmap
    ): List<ImageUtilsOpencv.MatchResult> {
        val matches = mutableListOf<ImageUtilsOpencv.MatchResult>()
        val scales = floatArrayOf(0.8f, 0.9f, 1.0f, 1.1f, 1.2f)

        for (scale in scales) {
            val w = (template.width * scale).toInt()
            val h = (template.height * scale).toInt()
            if (w <= 0 || h <= 0) continue
            if (w > screenshot.width || h > screenshot.height) continue

            val scaledTemplate = Bitmap.createScaledBitmap(template, w, h, true)
            val match = ImageUtilsOpencv.findTemplate(screenshot, scaledTemplate, threshold = 0.7f)
            scaledTemplate.recycle()

            if (match != null) {
                val isDuplicate = matches.any { existing ->
                    kotlin.math.abs(existing.x - match.x) < w &&
                            kotlin.math.abs(existing.y - match.y) < h
                }
                if (!isDuplicate) {
                    matches.add(match)
                }
            }
        }

        return matches.sortedBy { it.x }
    }

    /**
     * 计算长按时间：时间 = 距离 × 速率
     */
    fun calculatePressTime(leftX: Int, rightX: Int, speed: Float = DEFAULT_SPEED): Long {
        val distance = kotlin.math.abs(rightX - leftX)
        val clampedDistance = distance.coerceAtMost(MAX_DISTANCE)
        val pressTime = (clampedDistance * speed).toLong()
        return pressTime.coerceIn(MIN_PRESS_TIME, MAX_PRESS_TIME)
    }

    suspend fun goGames(): Boolean {
        Log.d(TAG, "开始救主游戏。。。")

        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_GO,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 开始救主游戏")
            return true
        }

        Log.w(TAG, "开始救主游戏 失败")
        return false
    }

    suspend fun play(speed: Float = DEFAULT_SPEED): Boolean {
        Log.d(TAG, "========== 开始独木桥游戏 (速率: ${speed}ms/px) ==========")

        if (!isCurrentPage()) {
            Log.w(TAG, "❌ 不在独木桥游戏页面")
            return false
        }

        val buildingPair = getBuildingCenters()
        if (buildingPair == null) {
            Log.e(TAG, "❌ 未找到左右建筑位置")
            return false
        }

        val (leftBuilding, rightBuilding) = buildingPair

        val centerX = (leftBuilding.x + rightBuilding.x) / 2
        val centerY = (leftBuilding.y + rightBuilding.y) / 2

        val pressTime = calculatePressTime(leftBuilding.x, rightBuilding.x, speed)
        val distance = abs(rightBuilding.x - leftBuilding.x)

        Log.d(TAG, "点击: ($centerX, $centerY), 距离: ${distance}px, 速率: ${speed}ms/px, 长按: ${pressTime}ms")

        var success = false
        for (attempt in 1..PRESS_RETRY_COUNT) {
            Log.d(TAG, "长按尝试 $attempt/$PRESS_RETRY_COUNT")
            success = longPress(centerX, centerY, pressTime)
            if (success) {
                Log.d(TAG, "✅ 长按执行成功 (${pressTime}ms)")
                break
            }
            delay(200)
        }

        delay(4000)
        Log.d(TAG, "========== 独木桥游戏结束 ==========")
        return success
    }
}