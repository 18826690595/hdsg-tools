// pages/DungeonPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.pages.HomePage.Companion.HOME_PAGE_POUPS1
import com.gameauto.pages.HomePage.Companion.HOME_PAGE_POUPS2
import com.gameauto.pages.HomePage.Companion.HOME_PAGE_POUPS3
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
class DungeonPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "DungeonPage"

        // ==================== 模板常量 ====================
        // 获得奖励弹窗
        private const val TEMPLATE_ACQUIRE = "templates/DungeonPage/acquire.png"
        // 扫荡
        private const val TEMPLATE_SWEEPING = "templates/DungeonPage/sweeping.png"


        const val TEMPLATE_SWEEPING1 = "templates/DungeonPage/img.png"
        const val TEMPLATE_SWEEPING2 = "templates/DungeonPage/img_1.png"
        const val TEMPLATE_SWEEPING3 = "templates/DungeonPage/img_2.png"

        // 所有副本
        private val TEMPLATE_SWEEPINGS = listOf(
            TEMPLATE_SWEEPING1,
            TEMPLATE_SWEEPING2,
            TEMPLATE_SWEEPING3
        )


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
            templateFileName = TEMPLATE_ACQUIRE,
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
     * 扫荡
     */
    suspend fun goSweeping(): Boolean {
        Log.d(TAG, "扫荡操作")
        delay(500)
        // 点击祭祀入口
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_SWEEPING,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 扫荡 成功")
            delay(1000)
            return true
        }

        Log.w(TAG, "扫荡 失败")
        return false
    }





    /**
     * 选择副本扫荡
     */
    suspend fun goDungeon(): Boolean {
        Log.d(TAG, "选择副本扫荡")
        delay(500)

        for (index in 0 until 6) {
            // 扫荡
            if (goSweeping()) {
                // 获得奖励
                goAcquire()
                Log.d(TAG, "✅ 第${index}次扫荡 成功")
            } else {
                Log.d(TAG, "❌ 第${index}次扫荡 失败，结束循环")
                break  // 直接结束整个循环
            }
        }



        for (template in TEMPLATE_SWEEPINGS) {
            // 处理每个 template
            // 点击不同副本入口
            val confirm = clickImageOpencv(
                templateFileName = template,
                region = null,
                threshold = 0.9f
            )

            if (confirm) {
                Log.d(TAG, "✅ 选择副本${template} 成功")
                delay(1500)
                for (index in 0 until 6) {
                    // 扫荡
                    if (goSweeping()) {
                        // 获得奖励
                        goAcquire()
                        Log.d(TAG, "✅ 第${index}次扫荡 成功")
                    } else {
                        Log.d(TAG, "❌ 第${index}次扫荡 失败，结束循环")
                        break  // 直接结束整个循环
                    }
                }
            }
        }

        return true
    }



}