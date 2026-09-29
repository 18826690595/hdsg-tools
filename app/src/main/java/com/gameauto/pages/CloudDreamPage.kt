// pages/DungeonPage.kt
package com.gameauto.pages

import android.R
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
class CloudDreamPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 探宝猎人
        private const val TEMPLATE_HUNT = "templates/CloudDreamPage/Hunt.png"
        // 守界驻军
        private const val TEMPLATE_GUARD = "templates/CloudDreamPage/guard.png"
        // 猎人
        private const val TEMPLATE_LIEREN = "templates/CloudDreamPage/img.png"
        // 守卫
        private const val TEMPLATE_ZHUJUN = "templates/CloudDreamPage/zhujun.png"
        private const val TEMPLATE_PK = "templates/CloudDreamPage/PK.png"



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
            templateFileName = TEMPLATE_HUNT,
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
    suspend fun goChallenge(template: String): Boolean {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = template,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击成功")
            return true
        }
        return false
    }

    /**
     * 点击挑战猎人
     */
    suspend fun goHunt(): BattlePage? {
        if (goChallenge(TEMPLATE_GUARD)) {
            Log.d(TAG, "✅ 点击定位驻军位置")
        }

        if (goChallenge(TEMPLATE_HUNT)) {
            Log.d(TAG, "✅ 点击定位猎人位置")
        }

        // 点击挑战
        if (goChallenge(TEMPLATE_LIEREN)) {
            Log.d(TAG, "✅ 挑战猎人成功")

            if (goChallenge(TEMPLATE_PK)) {
                Log.d(TAG, "✅ 挑战猎人成功")
                return BattlePage(service)
            }

        }

        return null
    }



}