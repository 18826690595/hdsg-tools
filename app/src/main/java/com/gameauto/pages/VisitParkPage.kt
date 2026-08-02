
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
class VisitParkPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "templates/VisitParkPage"

        // ==================== 模板常量 ====================
        // 游园
        private const val TEMPLATE_VISIT_PARK = "templates/VisitParkPage/visitPark.png"
        // 游园按钮
        private const val TEMPLATE_VISIT_PARK_BTT = "templates/VisitParkPage/visitParkBtt.png"
        // 确定
        private const val TEMPLATE_SURE = "templates/VisitParkPage/sure.png"
        // 挑战
        private const val TEMPLATE_CHALLENGE = "templates/VisitParkPage/Challenge.png"
        // 打开
        private const val TEMPLATE_OPEN = "templates/VisitParkPage/open.png"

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
     * 游园窗口
     */
    suspend fun goVisitPark(): Boolean {
        Log.d(TAG, "游园")

        // 点击游园
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_VISIT_PARK,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 游园 成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "游园 失败")
        return false
    }


    /**
     * 游园按钮
     */
    suspend fun goVisitParkBtt(): Boolean {
        Log.d(TAG, "游园按钮")

        // 点击游园
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_VISIT_PARK_BTT,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 游园按钮 成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "游园按钮 失败")
        return false
    }


    /**
     * 确定按钮
     */
    suspend fun goSure(): Boolean {
        Log.d(TAG, "确定按钮")

        // 点击游园
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SURE,
            region = ALL_REGION,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 确定按钮 成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "确定按钮 失败")
        return false
    }


    /**
     * 挑战按钮
     */
    suspend fun goChallenge(): BattlePage? {
        Log.d(TAG, "挑战按钮")

        // 点击游园
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_CHALLENGE,
            region = ALL_REGION,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 挑战按钮 成功")
            delay(1000)
            return BattlePage(service)

        }
        Log.w(TAG, "挑战按钮 失败")
        return null
    }


    /**
     * 打开按钮
     */
    suspend fun goOpen(): Boolean {
        Log.d(TAG, "打开按钮")

        // 点击游园
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_OPEN,
            region = ALL_REGION,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 打开按钮 成功")
            delay(1000)
            return true
        }
        Log.w(TAG, "打开按钮 失败")
        return false
    }



}