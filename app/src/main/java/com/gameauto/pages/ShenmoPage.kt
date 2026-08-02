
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
class ShenmoPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "templates/ShenmoPage"

        // ==================== 模板常量 ====================
        // 游园
        private const val TEMPLATE_SHEN_MO = "templates/ShenmoPage/Shenmo.png"
        // 游园按钮
        private const val TEMPLATE_SHEN_MO_CLOSE = "templates/ShenmoPage/Close.png"
        // 确定
        private const val TEMPLATE_SURE = "templates/ShenmoPage/sure.png"
        // 挑战
        private const val TEMPLATE_CHALLENGE = "templates/ShenmoPage/Challenge.png"
        // 打开
        private const val TEMPLATE_OPEN = "templates/ShenmoPage/open.png"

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
            templateFileName = TEMPLATE_SHEN_MO,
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
     * 切换到傲世神魔
     */
    suspend fun goShenMo(): Boolean {
        Log.d(TAG, "切换到傲世神魔")

        // 点击傲世神魔
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SHEN_MO,
            region = ALL_REGION,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 切换到傲世神魔 成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "切换到傲世神魔 失败")
        return false
    }



    /**
     * 关闭购买弹窗
     */
    suspend fun goCloseBuy(): Boolean {
        Log.d(TAG, "关闭购买弹窗")

        // 点击傲世神魔
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SHEN_MO_CLOSE,
            region = ALL_REGION,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 关闭购买弹窗 成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "关闭购买弹窗 失败")
        return false
    }



}