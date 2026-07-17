// pages/SettingsPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import kotlinx.coroutines.delay

/**
 * 游戏设置页面 PO
 *
 * 功能：
 * - 进入设置页面
 * - 调整画质/音效
 * - 切换账号/退出登录
 * - 其他设置操作
 */
class SettingsPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "SettingsPage"

        // ==================== 模板常量 ====================
        private const val TEMPLATE_PAGE_INDICATOR = "templates/settings/setting.png"
        private const val TEMPLATE_LOGOUT_BTN = "templates/settings/logout_btn.png"

        // ==================== 区域常量 ====================

        private val INDICATOR_REGION = ImageUtils.Region(
            x = 600,
            y = 900,
            width = 120,
            height = 300
        )

        private val LOGOUT_REGION = ImageUtils.Region(
            x = 200,
            y = 700,
            width = 300,
            height = 190
        )
    }

    /**
     * 判断是否在设置页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_PAGE_INDICATOR,
            threshold = 0.8f
        ) || findNodeByText("设置") != null
    }

    /**
     * 等待设置页面加载
     */
    suspend fun waitForPageLoad(timeout: Long = 5000L): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeout) {
            if (isCurrentPage()) return true
            delay(300)
        }
        return false
    }




    /**
     * 退出登录
     */
    // SettingsPage.kt
    suspend fun logout(): Boolean {
        Log.d(TAG, "退出登录")
        delay(500)

        // 点击设置按钮
        val clicked = clickImage(
            templateFileName = TEMPLATE_PAGE_INDICATOR,
            region = INDICATOR_REGION,
            threshold = 0.8f
        )

        if (!clicked) {
            // 尝试文字定位
            val logoutBtn = findNodeByText("退出登录")
            if (logoutBtn != null) {
                clickNodeSafe(logoutBtn)
            } else {
                Log.w(TAG, "未找到退出登录按钮")
                return false
            }
        }
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImage(
            templateFileName = TEMPLATE_LOGOUT_BTN,
            region = LOGOUT_REGION,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 退出登录成功")
            delay(1000)
            return true
        }

        Log.w(TAG, "退出登录失败")
        return false
    }


}