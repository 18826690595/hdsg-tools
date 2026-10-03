
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv

/**
 * clickPopupButton 返回值
 * - Acquire: 点了确定/打开，脚本走 goAcquire() 领奖励
 * - Fight:   点了挑战，脚本用 battlePage 进战斗
 * - None:    什么都没命中
 */
sealed class PopupResult {
    data object Acquire : PopupResult()
    data class Fight(val battlePage: BattlePage) : PopupResult()
    data object None : PopupResult()
}

/**
 * 红颜游园页面
 */
class VisitParkPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {

        private const val TAG = "VisitParkPage"

        // ==================== 模板常量 ====================
        private const val TEMPLATE_VISIT_PARK = "templates/VisitParkPage/visitPark.png"
        private const val TEMPLATE_VISIT_PARK_BTT = "templates/VisitParkPage/visitParkBtt.png"
        private const val TEMPLATE_SURE = "templates/VisitParkPage/sure.png"
        private const val TEMPLATE_CHALLENGE = "templates/VisitParkPage/Challenge.png"
        private const val TEMPLATE_OPEN = "templates/VisitParkPage/open.png"

        private val ALL_REGION = ImageUtilsOpencv.Region(0, 0, 720, 1280)
    }

    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_VISIT_PARK_BTT,
            threshold = 0.6f
        )
    }

    suspend fun waitForPageLoad(timeout: Long = 5000L): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeout) {
            if (isCurrentPage()) return true
            delay(300)
        }
        return false
    }

    /** 进入游园主入口 */
    suspend fun goVisitPark(): Boolean {
        Log.d(TAG, "点击游园主入口")
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_VISIT_PARK,
            region = ALL_REGION,
            threshold = 0.6f,
            timeoutMs = 500
        )
        if (clicked) {
            Log.d(TAG, "✅ 游园主入口 成功")
            return true
        }
        Log.w(TAG, "游园主入口 失败")
        return false
    }

    /** 点击游园按钮（循环中每次都要点） */
    suspend fun goVisitParkBtt(): Boolean {
        Log.d(TAG, "点击游园按钮")
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_VISIT_PARK_BTT,
            region = ALL_REGION,
            threshold = 0.9f,
            timeoutMs = 1500
        )
        if (clicked) {
            Log.d(TAG, "✅ 游园按钮 成功")
            return true
        }
        Log.w(TAG, "游园按钮 失败")
        return false
    }

    /** 确定按钮 */
    suspend fun goSure(): Boolean {
        Log.d(TAG, "点击确定按钮")
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SURE,
            region = ALL_REGION,
            threshold = 0.6f,
            timeoutMs = 1500
        )
        if (clicked) {
            Log.d(TAG, "✅ 确定按钮 成功")
            return true
        }
        return false
    }

    /** 挑战按钮 */
    suspend fun goChallenge(): BattlePage? {
        Log.d(TAG, "点击挑战按钮")
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_CHALLENGE,
            region = ALL_REGION,
            threshold = 0.6f,
            timeoutMs = 500
        )
        if (clicked) {
            Log.d(TAG, "✅ 挑战按钮 成功")
            return BattlePage(service)
        }
        return null
    }

    /** 打开按钮 */
    suspend fun goOpen(): Boolean {
        Log.d(TAG, "点击打开按钮")
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_OPEN,
            region = ALL_REGION,
            threshold = 0.6f,
            timeoutMs = 500
        )
        if (clicked) {
            Log.d(TAG, "✅ 打开按钮 成功")
            return true
        }
        return false
    }

    /**
     * 统一识别奖励弹窗按钮（一次截图同时扫所有模板）
     * 返回 PopupResult，脚本层 when 判断走不同分支
     */
    suspend fun clickPopupButton(): PopupResult {
        val popupTemplates = listOf(
            TEMPLATE_SURE to "确定",
            TEMPLATE_OPEN to "打开",
            TEMPLATE_CHALLENGE to "挑战",
        )
        val screenshot = captureScreen() ?: return PopupResult.None
        try {
            for ((templateFileName, label) in popupTemplates) {
                val template = loadTemplate(templateFileName) ?: continue
                val match = ImageUtilsOpencv.findTemplate(screenshot, template, ALL_REGION, 0.6f)
                if (match != null) {
                    Log.d(TAG, "clickPopupButton 命中 $label @(${match.x},${match.y})")
                    tap(match.x, match.y)
                    return if (label == "挑战") {
                        PopupResult.Fight(BattlePage(service))
                    } else {
                        PopupResult.Acquire
                    }
                }
            }
        } finally {
            screenshot.recycle()
        }
        return PopupResult.None
    }
}
