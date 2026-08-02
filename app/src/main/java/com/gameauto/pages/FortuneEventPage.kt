
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv

/**
 * 游戏设置页面 PO
 *
 * 功能：
 * - 进入设置页面
 * - 调整画质/音效
 * - 切换账号/退出登录
 * - 其他设置操作
 */
class FortuneEventPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "FortuneEventPage"

        // ==================== 模板常量 ====================
        // 元宝购买
        private const val TEMPLATE_SYCEE_BUY = "templates/FortuneEventPage/syceeBuy.png"
        // 游园按钮
        private const val TEMPLATE_VISIT_PARK_BTT = "templates/FortuneEventPage/visitParkBtt.png"
        // 确定
        private const val TEMPLATE_SURE = "templates/FortuneEventPage/sure.png"
        // 挑战
        private const val TEMPLATE_CHALLENGE = "templates/FortuneEventPage/Challenge.png"
        // 打开
        private const val TEMPLATE_OPEN = "templates/FortuneEventPage/open.png"

        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )

    }

    /**
     * 判断是否在设置页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_VISIT_PARK_BTT,
            threshold = 0.8f
        )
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
     * 元宝购买
     */
    suspend fun goSyceeBuy(): Boolean {
        Log.d(TAG, "元宝购买")

        // 点击游园
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SYCEE_BUY,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 元宝购买 成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "元宝购买 失败")
        return false
    }





}