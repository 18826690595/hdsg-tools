// pages/RecruitPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv

/**
 * 试炼塔页面
 */
class RecruitPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "RecruitPage"

        // ==================== 模板常量 ====================
        //跳过勾选按钮
        private const val TEMPLATE_SKIPANIMATION = "templates/RecruitPage/skipAnimation.png"

        // 确定
        private const val TEMPLATE_CONFIRM = "templates/RecruitPage/confirm.png"
        // 免费招募
        private const val TEMPLATE_NO_FREE = "templates/RecruitPage/no_free.png"

        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )


        // 招募按钮区域
        private val SKIP_REGION = ImageUtilsOpencv.Region(
            x = 70,
            y = 800,
            width = 550,
            height = 240
        )

        // 招募完成区域
        private val CONFIRM_REGION = ImageUtilsOpencv.Region(
            x = 30,
            y = 1080,
            width = 680,
            height = 200
        )

    }

    /**
     * 判断是否在设置页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_SKIPANIMATION,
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
     * 购买名将令
     */
    suspend fun doRecruit(): Boolean {
        Log.d(TAG, "招募名将")


        // 点击勾选跳过动画按钮
        val clickedSkip = clickImageOpencv(
            templateFileName = TEMPLATE_SKIPANIMATION,
            region = SKIP_REGION,
            threshold = 0.95f
        )
        if (clickedSkip) {
            Log.d(TAG, "✅ 勾选跳过动画")
            delay(300)
        }

        // 点击免费招募
        val clickedNoFree = clickImageOpencv(
            templateFileName = TEMPLATE_NO_FREE,
            region = SKIP_REGION,
            threshold = 0.9f
        )
        if (clickedNoFree) {
            Log.d(TAG, "✅ 免费招募")
            delay(300)

            // 招募成功后点击确定，加长巡检时间，防止卡死招募成功页面
            val clickedConfirm = clickImageOpencv(
                templateFileName = TEMPLATE_CONFIRM,
                region = CONFIRM_REGION,
                timeoutMs = 12000,
                threshold = 0.8f
            )
            if (clickedConfirm) {
                Log.d(TAG, "✅ 点击确定")
                delay(300)
                return true
            }
        }

        Log.w(TAG, "❌ 招募失败")
        return false
    }


}