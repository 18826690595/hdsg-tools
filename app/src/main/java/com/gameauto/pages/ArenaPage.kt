// pages/ArenaPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv

/**
 * 试炼塔页面
 */
class ArenaPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "ArenaPage"

        // ==================== 模板常量 ====================
        //跳过勾选按钮
        private const val TEMPLATE_ARENA_PK = "templates/arena_page/arena_pk.png"
        // 确定
        private const val TEMPLATE_CONFIRM = "templates/arena_page/confirm.png"
        // 免费招募
        private const val TEMPLATE_PK = "templates/arena_page/pk.png"

        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )


        // home挑战按钮区域
        private val ARENA_PK_REGION = ImageUtilsOpencv.Region(
            x = 115,
            y = 1015,
            width = 580,
            height = 220
        )

        // 挑战完成区域
        private val END_REGION = ImageUtilsOpencv.Region(
            x = 30,
            y = 1080,
            width = 680,
            height = 200
        )
        // 挑战页挑战区域
        private val PK_REGION = ImageUtilsOpencv.Region(
            x = 420,
            y = 460,
            width = 248,
            height = 268
        )

    }

    /**
     * 判断是否在设置页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_ARENA_PK,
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


    suspend fun pkChallenge(): Boolean {
        // 点击对手挑战按钮
        val clickedNoFree = clickImageOpencv(
            templateFileName = TEMPLATE_PK,
            region = PK_REGION,
            threshold = 0.8f
        )
        if (clickedNoFree) {
            Log.d(TAG, "✅ 挑战对手")
            delay(300)

            // 点击对手挑战按钮
            val clickedConfirm = clickImageOpencv(
                templateFileName = TEMPLATE_CONFIRM,
                region = END_REGION,
                timeoutMs = 12000,
                threshold = 0.8f
            )
            if (clickedConfirm) {
                Log.d(TAG, "✅ 点击确定")
                delay(1000)
                return true
            }
        }
        return false
    }


    /**
     * 购买名将令
     *
     * 待完成无法跳过战斗的场景
     */
    suspend fun doChallenge(
        count: Int = 1
    ): Boolean {
        Log.d(TAG, "竞技场操作")
        delay(300)
        tapPercent(0.33f, 0.20f)
        delay(500)

        // 点击竞技场挑战按钮
        val clickedSkip = clickImageOpencv(
            templateFileName = TEMPLATE_ARENA_PK,
            region = ARENA_PK_REGION,
            threshold = 0.8f
        )
        if (clickedSkip) {
            Log.d(TAG, "✅ 竞技场挑战")
            delay(300)
            var retryCount = 0
            while (retryCount< count ){
                pkChallenge()
                retryCount++
            }

        }
        tapPercent(0.03f, 0.95f)

        Log.w(TAG, "❌ 竞技场失败")
        return false
    }


}