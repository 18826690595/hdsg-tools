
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
class TaskPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "TaskPage"

        // ==================== 模板常量 ====================
        // 游园
        private const val TEMPLATE_VISIT_PARK = "templates/TaskPage/visitPark.png"
        // 游园按钮
        private const val TEMPLATE_VISIT_PARK_BTT = "templates/TaskPage/visitParkBtt.png"
        // 确定
        private const val TEMPLATE_SURE = "templates/TaskPage/sure.png"
        // 挑战
        private const val TEMPLATE_CHALLENGE = "templates/TaskPage/Challenge.png"
        // 打开
        private const val TEMPLATE_ONE_RECEIVE = "templates/TaskPage/oneReceive.png"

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
     * 点击一键领取任务奖励
     */
    suspend fun goOneReceive(): Boolean {
        Log.d(TAG, "点击一键领取任务奖励")

        // 点击游园
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_ONE_RECEIVE,
            region = ALL_REGION,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击一键领取任务奖励 成功")
            delay(1000)
            return true
        }
        Log.w(TAG, "点击一键领取任务奖励 失败")
        return false
    }



}