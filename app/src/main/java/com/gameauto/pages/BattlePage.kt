// pages/BattlePage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv

/**
 * 战斗页面
 */
class BattlePage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "BattlePage"

        // ==================== 模板常量 ====================
        // 出战按钮
        private const val TEMPLATE_BATTLE = "templates/battle_page/battle.png"


        // 跳过战斗
        private const val TEMPLATE_SKIP = "templates/battle_page/skip.png"
        // 一键上阵
        private const val TEMPLATE_DEPLOYMENT = "templates/battle_page/Deployment.png"

        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )

        // 按钮所在区域 50,1000,670,160
        private val BTT_REGION = ImageUtilsOpencv.Region(
            x = 50,
            y = 1000,
            width = 670,
            height = 160
        )


        // 按钮所在区域 50,1000,670,160
        private val END_REGION = ImageUtilsOpencv.Region(
            x = 50,
            y = 1000,
            width = 370,
            height = 160
        )

    }

    /**
     * 判断是否在战斗页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_BATTLE,
            threshold = 0.8f
        )
    }

    /**
     * 等待战斗页面加载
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
     * 一键上阵
     */
    suspend fun goDeployment(): Boolean {
        Log.d(TAG, "一键上阵")

        // 点击出战按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_DEPLOYMENT,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击一键上阵成功")
            delay(500)
            return true
        }
        Log.w(TAG, "一键上阵失败")
        return false
    }





    /**
     * 战斗操作
     */
    suspend fun waitForFightEnd(): Boolean {
        Log.d(TAG, "战斗操作")

        // 点击出战按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_BATTLE,
            region = BTT_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击出战成功")
            delay(1000)

            // 点击跳过战斗
            val confirm = clickImageOpencv(
                templateFileName = TEMPLATE_SKIP,
                region = BTT_REGION,
                threshold = 0.8f
            )
            if (confirm) {
                Log.d(TAG, "✅ 跳过战斗")
                delay(1500)
                // 点击确定退出战斗页面
                if (goConfirm()) {
                    Log.d(TAG, "✅ 确定战斗结束")
                    delay(1500)
                    return true
                }
            }
        }
        Log.w(TAG, "战斗失败")
        return false
    }



}