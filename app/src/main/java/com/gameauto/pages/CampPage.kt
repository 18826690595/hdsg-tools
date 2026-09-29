
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import kotlinx.coroutines.delay

/**
 * 神魔页面 PO
 *
 * 功能：
 * - 神魔页面
 * - 购买神魔礼包
 */
class CampPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "CampPage"

        // ==================== 模板常量 ====================
        //免费领取按钮
        private const val TEMPLATE_REGISTRATION = "templates/CampPage/registration.png"


        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtils.Region(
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
            templateFileName = TEMPLATE_REGISTRATION,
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
     * 阵营夺魁报名
     */
    suspend fun goRegistration(): Boolean {
        Log.d(TAG, "阵营夺魁报名")

        // 点击宝箱按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_REGISTRATION,
            region = null,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 阵营夺魁报名 成功")
            return true
        }
        Log.w(TAG, "阵营夺魁报名 失败")
        return false
    }



}