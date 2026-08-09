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
class KyushuPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 挑战
        private const val TEMPLATE_PK = "templates/KyushuPage/PK.png"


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
            templateFileName = TEMPLATE_PK,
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
     * 点击挑战
     */
    suspend fun goPK(): BattlePage? {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_PK,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击挑战成功")
            return BattlePage(service)
        }
        return null
    }



    /**
     * 领取收益
     */
    suspend fun goRevenue(): BattlePage? {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_PK,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击挑战成功")
            return BattlePage(service)
        }
        return null
    }


    /**
     * 升级剑阵
     */
    suspend fun goSword(): BattlePage? {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_PK,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击挑战成功")
            return BattlePage(service)
        }
        return null
    }

}