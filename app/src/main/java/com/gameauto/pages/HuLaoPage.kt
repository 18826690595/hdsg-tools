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
class HuLaoPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 恭喜获得弹窗
        private const val TEMPLATE_ACQUIRE = "templates/HuLaoPage/acquire.png"
        // 升降段弹窗
        private const val TEMPLATE_RANK = "templates/HuLaoPage/rank.png"
        // 段位奖励
        private const val TEMPLATE_TANK_REWARDS = "templates/HuLaoPage/rankRewards.png"

        // 虎牢挑战
        private const val TEMPLATE_HU_LAO_PK = "templates/HuLaoPage/PK.png"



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
            templateFileName = TEMPLATE_HU_LAO_PK,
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
    suspend fun goHuLaoPk(): BattlePage? {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_HU_LAO_PK,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(BasePage.TAG, "✅ 点击挑战成功")
            delay(500)

            return BattlePage(service)
        }
        return null
    }


    /**
     * 恭喜获得弹窗
     */
    suspend fun goHuLaoAcquire(): Boolean {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_ACQUIRE,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(BasePage.TAG, "✅ 点击 恭喜获得弹窗 成功")
            delay(500)

            return true
        }
        return false
    }


    /**
     * 升降段弹窗
     */
    suspend fun goHuLaoRank(): Boolean {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_RANK,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(BasePage.TAG, "✅ 点击 升降段弹窗 成功")
            delay(500)
            return true
        }
        return false
    }


    /**
     * 段位奖励
     */
    suspend fun goHuLaoRankRewards(): Boolean {

        // 点击挑战
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_TANK_REWARDS,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(BasePage.TAG, "✅ 点击 段位奖励 成功")
            delay(500)

            return true
        }
        return false
    }




    /**
     * 领取虎牢奖励
     */
    suspend fun goHuLaoReceiveRewards(): Boolean {
        // 升降段弹窗
        goHuLaoRank()
        // 领取段位奖励
        if (goHuLaoRankRewards()){
            // 领取成功弹窗
            goHuLaoAcquire()
            return true
        }

        return false

    }






}