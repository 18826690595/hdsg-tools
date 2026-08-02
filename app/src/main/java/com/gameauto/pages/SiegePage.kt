// pages/DungeonPage.kt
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
class SiegePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 攻城奖励
        private const val TEMPLATE_LEVY = "templates/SiegePage/levy.png"
        // 领取奖励
        private const val TEMPLATE_RECEIVE = "templates/SiegePage/receive.png"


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
            templateFileName = TEMPLATE_LEVY,
            threshold = 0.8f
        ) || findNodeByText("章节") != null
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
     * 攻城奖励
     */
    suspend fun goLevy(): Boolean {
        Log.d(TAG, "攻城奖励")
        delay(500)

        // 点击征收
        val clicked =  clickImageOpencv(
            templateFileName = TEMPLATE_LEVY,
            region = null,
            threshold = 0.8f
        )
        if (clicked){
            Log.w(TAG, "点击征收成功")
            delay(2000)

            // 点击领取
            val clicked =  clickImageOpencv(
                templateFileName = TEMPLATE_RECEIVE,
                region = null,
                threshold = 0.8f
            )
            if (clicked){
                Log.w(TAG, "点击领取成功")
                delay(1000)
                repeat(2) { index ->
                    tapPercent(0.3f, 0.95f)
                    delay(1000)
                }
            }else{
                tapPercent(0.3f, 0.95f)
                Log.w(TAG, "领取失败，使用兜底坐标点击")
                delay(1000)
            }
            return true
        }
        return false


    }

}