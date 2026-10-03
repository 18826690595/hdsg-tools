// pages/BattlePage.kt
package com.gameauto.pages

import android.graphics.Bitmap
import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv
import com.gameauto.utils.OcrHelperGoogle
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/**
 * 战斗页面
 */
class BattlePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {

        private const val TAG = "BattlePage"

        // ==================== 模板常量 ====================
        // 出战按钮
        private const val TEMPLATE_BATTLE = "templates/battle_page/battle.png"
        // 跳过战斗
        private const val TEMPLATE_SKIP = "templates/battle_page/skip.png"
        // 一键上阵
        private const val TEMPLATE_DEPLOYMENT = "templates/battle_page/Deployment.png"
        // 荆州选择加成
        private const val TEMPLATE_SELECT = "templates/battle_page/Select.png"
        // 荆州跳过战斗
        private const val TEMPLATE_JZ_PASS = "templates/battle_page/jzpass.png"
        // 挑战失败返回玩法
        private const val TEMPLATE_BACK_GAME = "templates/battle_page/backGame.png"
        // 云梦泽挑战失败“立即结算”按钮
        private const val TEMPLATE_SETTLEMENT = "templates/battle_page/Settlement.png"
        // 荆州可领取奖励按钮
        private const val TEMPLATE_OK_RECEIVE = "templates/battle_page/okReceive.png"

        // ==================== 区域常量 ====================

        private val BTT_REGION = ImageUtilsOpencv.Region(
            x = 50,
            y = 1000,
            width = 670,
            height = 160
        )
    }

    /**
     * 判断是否在战斗页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageOpencv(TEMPLATE_BATTLE, threshold = 0.8f)
    }

    /**
     * 等待战斗页面加载（智能轮询，找到立即返回）
     */
    suspend fun waitForPageLoad(timeout: Long = 5000L): Boolean {
        return waitForImageOpencv(TEMPLATE_BATTLE, timeoutMs = timeout)
    }

    /**
     * 点击图片（封装 clickImageOpencv，不带多余 delay）
     */
    suspend fun goClicked(template: String): Boolean {
        val confirm = clickImageOpencv(
            templateFileName = template,
            region = null,
            threshold = 0.8f
        )
        if (confirm) {
            Log.d(TAG, "✅ 点击成功")
            return true
        }
        return false
    }

    suspend fun clickedSettlement(): Boolean {

        // 点击立即结算按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_SETTLEMENT,
            region = null,
            verifyDisappear = true,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(BasePage.TAG, "✅ 点击立即结算按钮成功")
            return true
        }
        return false
    }

    /**
     * 一键上阵
     */
    suspend fun goDeployment(): Boolean {
        Log.d(TAG, "一键上阵")
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_DEPLOYMENT,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击一键上阵成功")
            return true
        }
        Log.w(TAG, "一键上阵失败")
        return false
    }

    /**
     * 常规战斗流程：出战 → 跳过战斗 → 确定
     *
     * 用 waitForImageOpencv 等 UI 元素自然出现，替代硬编码 delay
     */
    suspend fun waitForFightEnd(): Boolean {
        Log.d(TAG, "战斗操作")
        goDeployment()

        // 1. 点击出战按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_BATTLE,
            region = BTT_REGION,
            verifyDisappear = true,
            threshold = 0.8f
        )
        if (!clicked) {
            Log.w(TAG, "❌ 点击出战失败")
            return false
        }
        Log.d(TAG, "✅ 点击出战成功")

        // 2. 等待跳过按钮出现（替代 delay(1000)）
        if (!waitForImageOpencv(TEMPLATE_SKIP, region = BTT_REGION, timeoutMs = 5000)) {
            Log.w(TAG, "❌ 等待跳过按钮超时")
            return false
        }

        // 3. 点击跳过战斗
        val skip = clickImageOpencv(
            templateFileName = TEMPLATE_SKIP,
            region = BTT_REGION,
            verifyDisappear = true,
            threshold = 0.8f
        )
        if (skip) {
            Log.d(TAG, "✅ 跳过战斗")
            delay(800)
            // 4. 等待确定按钮出现（替代 delay(1500)）
            if (goConfirm()) {
                Log.d(TAG, "✅ 确定战斗结束")
                return true
            } else {
                // 兜底：尝试点击返回游戏
                goClicked(TEMPLATE_BACK_GAME)
                clickedSettlement()
            }
        }
        Log.w(TAG, "战斗失败")
        return false
    }

    /**
     * 荆州跳过战斗
     */
    suspend fun goJzPss(): Boolean {
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_JZ_PASS,
            region = BTT_REGION,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (confirm) {
            Log.d(TAG, "✅ 跳过战斗")
            return true
        }
        return false
    }

    /**
     * 荆州战斗操作
     *
     * 核心优化：用 waitForImageOpencv 等 UI 状态变化，
     * 替代原来的 delay(1000)+delay(500)+delay(1100) 硬编码等待。
     * 页面加载快 → 立即进入下一轮循环；加载慢 → 自动等到超时。
     */
    suspend fun jingZhouPK(): Boolean {
        Log.d(TAG, "荆州战斗操作")

        goDeployment()

        // 点击出战按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_BATTLE,
            region = null,
            threshold = 0.8f
        )
        if (!clicked) {
            Log.w(TAG, "❌ 点击出战失败")
            return false
        }
        Log.d(TAG, "✅ 点击出战成功")



        // 等待进入战斗（跳过/选择加成 按钮出现即视为加载完成）
        // 替代 delay(1000)
        val battleReady = waitForImageOpencv(
            templateFileName = TEMPLATE_SELECT,
            timeoutMs = 5000
        ) || waitForImageOpencv(
            templateFileName = TEMPLATE_JZ_PASS,
            timeoutMs = 2000
        )
        if (!battleReady) {
            Log.w(TAG, "❌ 等待战斗页面超时")
            return false
        }

        var index = 0
        while (index < 7) {
            // 1. 尝试跳过战斗
            if (goJzPss()) {
                continue
            }

            // 2. 尝试选择加成（clickImageOpencv 自带 timeoutMs=1000 轮询，
            //    替代了原来的 delay(500) + continue 双重等待）
            val select = clickImageOpencv(
                templateFileName = TEMPLATE_SELECT,
                region = null,
                timeoutMs = 1000,
                threshold = 0.8f
            )
            if (select) {
                Log.d(TAG, "✅ 选择加成")

                // 循环领取荆州挑战奖励（最多 30 次，领完即止）
                // 用 OCR 替代 clickImageOpencv —— 对背景变化更鲁棒
                var rewardCount = 0
                while (rewardCount < 30) {
                    coroutineContext.ensureActive()
                    // 点击出战按钮
                    val okReceive = clickImageOpencv(
                        templateFileName = TEMPLATE_OK_RECEIVE,
                        region = null,
                        threshold = 0.8f
                    )

                    if (!okReceive) {
                        Log.d(TAG, "🎁 荆州奖励已全部领取（共 $rewardCount 次）"); break
                    }
                    rewardCount++
                    Log.d(TAG, "🎁 第 $rewardCount 次领取荆州奖励")
                    goAcquire()
                }
                index++
                continue
            }

            // 3. 尝试点击确定退出战斗页面
            if (goConfirm()) {
                Log.d(TAG, "✅ 确定战斗结束")
                return true
            }
        }

        Log.w(TAG, "战斗失败（7轮未完成）")
        return false
    }

    // ==================== OCR 文字识别辅助 ====================

    /**
     * 通过 OCR 查找并点击包含指定关键词的按钮（带超时轮询）
     *
     * 替代 clickImageOpencv —— 对背景变化、色彩差异更鲁棒。
     * ML Kit 直接返回每个文字块的坐标，截图一次就能定位。
     *
     * @param keywords 关键词列表，任一文字块包含任意一个即命中
     * @param timeoutMs 总超时（毫秒），超时返回 false
     * @param intervalMs 每次轮询间隔（毫秒）
     * @param postClickDelayMs 点击成功后的延迟（毫秒）
     * @return true = 找到关键词文字块并点击成功
     */
    private suspend fun clickByOcrWithTimeout(
        keywords: List<String>,
        timeoutMs: Long = 5500,
        intervalMs: Long = 300,
        postClickDelayMs: Long = 350
    ): Boolean {
        val startTime = System.currentTimeMillis()
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            coroutineContext.ensureActive()
            attempt++

            val screenshot = captureScreen()
            if (screenshot == null) {
                Log.w(TAG, "OCR: 第${attempt}次截图失败"); delay(intervalMs); continue
            }

            val blocks = OcrHelperGoogle.findTextBlocks(screenshot)
            screenshot.recycle()

            // 找包含任一关键词的文字块（取第一个匹配）
            val matched = blocks.firstOrNull { block ->
                keywords.any { kw -> block.text.contains(kw) }
            }

            if (matched != null) {
                Log.d(TAG, "OCR点击: 第${attempt}次 → \"${matched.text}\" @(${matched.centerX}, ${matched.centerY})")
                val clicked = tap(matched.centerX, matched.centerY)
                if (clicked) {
                    delay(postClickDelayMs)
                    return true
                }
            } else {
                Log.d(TAG, "OCR点击: 第${attempt}次未匹配 ${keywords.joinToString()}")
            }

            delay(intervalMs)
        }

        Log.d(TAG, "OCR点击: ❌ 超时 ${timeoutMs}ms（共 $attempt 次），未找到 ${keywords.joinToString()}")
        return false
    }
}
