// pages/SettingsPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv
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
class SupportPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "SupportPage"

        // ==================== 模板常量 ====================
        // 红颜
        private const val TEMPLATE_PAGE_BEAUTY = "templates/SupportPage/Beauty.png"
        // 神兽
        private const val TEMPLATE_MYTHICAL = "templates/SupportPage/Mythical.png"


        // ==================== 区域常量 ====================

        private val INDICATOR_REGION = ImageUtilsOpencv.Region(
            x = 600,
            y = 900,
            width = 120,
            height = 300
        )

        private val LOGOUT_REGION = ImageUtilsOpencv.Region(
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
            templateFileName = TEMPLATE_PAGE_BEAUTY,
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
     * 红颜
     */
    suspend fun goVisitPark(): VisitParkPage? {
        Log.d(TAG, "红颜")
        delay(500)

        // 点击红颜
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_PAGE_BEAUTY,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 进入红颜页面 成功")
            delay(1000)
            return VisitParkPage(service)
        }

        Log.w(TAG, "进入红颜页面 失败")
        return null
    }


    /**
     * 神兽
     */
    suspend fun goMythical(): MythicalPage? {
        Log.d(TAG, "神兽")
        delay(500)

        // 点击神兽
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_MYTHICAL,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 进入神兽页面 成功")
            delay(1000)
            return MythicalPage(service)
        }

        Log.w(TAG, "进入神兽页面 失败")
        return null
    }


}