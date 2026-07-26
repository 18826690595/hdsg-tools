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
class SevenStarsPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        private const val TEMPLATE_ALLIANCE = "templates/LegionPage/alliance.png"
        private const val TEMPLATE_LEGION = "templates/LegionPage/legion.png"
        // 祭祀入口
        private const val TEMPLATE_SACRIFICE = "templates/LegionPage/sacrifice.png"

        // 点击祭祀按钮
        private const val TEMPLATE_CLICK_SACRIFICE = "templates/LegionPage/clickSacrifice.png"
        // 挑战军团副本按钮
        private const val TEMPLATE_CHALLENGE = "templates/LegionPage/Challenge.png"
        // 军团副本入口
        private const val TEMPLATE_RAID = "templates/LegionPage/Raid.png"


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
            templateFileName = TEMPLATE_LEGION,
            threshold = 0.8f
        ) || findNodeByText("联盟") != null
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
     * 祭祀操作
     */
    suspend fun goSacrifice(): Boolean {
        Log.d(TAG, "祭祀操作")
        delay(500)
        // 点击祭祀入口
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_SACRIFICE,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 祭祀入口点击成功")
            delay(1000)

            // 点击祭祀
            val confirm = clickImageOpencv(
                templateFileName = TEMPLATE_CLICK_SACRIFICE,
                region = null,
                threshold = 0.8f
            )

            if (confirm) {
                Log.d(TAG, "✅ 祭祀点击成功")
                delay(1000)
                // 点击确定
                if (goYes()) {
                    Log.d(TAG, "✅ 确定祭祀成功")
                    delay(500)
                    return true
                }
            }
        }

        Log.w(TAG, "祭祀失败")
        return false
    }



    /**
     * 点击挑战
     */
    suspend fun goChallenge(): Boolean {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_CHALLENGE,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(BasePage.TAG, "✅ 点击挑战成功")
            return true
        }
        return false
    }


    suspend fun goRaid(): BattlePage? {
        // 军团副本
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_RAID,
            region = null,
            threshold = 0.8f
        )
        if (clicked){
            Log.w(TAG, "成功点击军团副本")
            delay(1000)
            // 点击挑战
            if (goChallenge()){
                Log.w(TAG, "成功点击挑战")
                delay(1000)
                return BattlePage(service)
            }

        }
        Log.w(TAG, "退出登录失败")
        return null

    }









    /**
     * 军团操作
     */
    suspend fun goLegion(): Boolean {
        Log.d(TAG, "军团任务")
        delay(500)

        // 点击军团入口
        clickImageOpencv(
            templateFileName = TEMPLATE_LEGION,
            region = null,
            threshold = 0.8f
        )
        delay(1000)
        // 祭祀
        if (goSacrifice()){
            Log.w(TAG, "祭祀完成点击关闭祭祀页面")
            if (goClose()){
                Log.w(TAG, "成功关闭祭祀页")
                delay(500)
            }else{
                tapPercent(0.9f, 0.03f)
                Log.w(TAG, "识别关闭按钮失败，使用兜底坐标点击")
                delay(1000)
            }
            return true
        }
        return false


    }


//    // 联盟操作
//    suspend fun goAlliance(): Boolean {
//        Log.d(TAG, "退出登录")
//        delay(500)
//
//        // 点击设置按钮
//        val clicked = clickImageOpencv(
//            templateFileName = TEMPLATE_ALLIANCE,
//            region = null,
//            threshold = 0.8f
//        )
//        delay(1000)
//
//        // 点击切换账号按钮
//        val confirm = clickImageOpencv(
//            templateFileName = TEMPLATE_LOGOUT_BTN,
//            region = null,
//            threshold = 0.8f
//        )
//
//        if (confirm) {
//            Log.d(TAG, "✅ 退出登录成功")
//            delay(1000)
//            return true
//        }
//
//        Log.w(TAG, "退出登录失败")
//        return false
//    }


}