// pages/ConquestPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv
import kotlinx.coroutines.delay

/**
 * 游戏设置页面 PO
 *
 * 功能：
 * - 进入设置页面
 * - 调整画质/音效
 * - 切换账号/退出登录
 * - 其他设置操作
 */
class ConquestPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "ConquestPage"

        // ==================== 模板常量 ====================
        //领取按钮
        private const val TEMPLATE_MUSCLE = "templates/conquest_page/muscle.png"

        // vip经验宝箱
        private const val TEMPLATE_REVENUE = "templates/conquest_page/revenue.png"
        // 升级弹窗
        private const val TEMPLATE_UPGRADE = "templates/conquest_page/upgrade.png"
        // 领取收益
        private const val TEMPLATE_CLAIM_REVENUE = "templates/conquest_page/claimRevenue.png"
        // 免费扫荡
        private const val TEMPLATE_FREE_SWEEP = "templates/conquest_page/freeSweep.png"
        // 扫荡入口
        private const val TEMPLATE_SWEEP_DOOR = "templates/conquest_page/sweepDoor.png"
        // 元宝扫荡
        private const val TEMPLATE_SYCEE_SWEEP = "templates/conquest_page/syceeSweep.png"




        // ==================== 区域常量 ====================

        private val ALL_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 0,
            width = 720,
            height = 1280
        )

        // 体力值muscle
        private val MUSCLE_REGION = ImageUtilsOpencv.Region(
            x = 0,
            y = 250,
            width = 150,
            height = 150
        )

    }

    /**
     * 判断是否在征战页页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageOpencv(
            templateFileName = TEMPLATE_REVENUE,
            threshold = 0.8f
        )
    }

    /**
     * 等待设置页面加载
     */
    suspend fun waitForPageLoad(timeout: Long = 3000L): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeout) {
            if (isCurrentPage()) return true
            delay(300)
        }
        return false
    }


    /**
     * 获取当前体力值
     * 假设格式为 "当前值/最大值"，例如 "150/22000"
     * @return 当前体力值（整数），解析失败返回 -1
     */
    suspend fun getCurrentEnergy(): Int {
        val text = recognizeTextFromRegion(MUSCLE_REGION)
        if (text.isBlank()) {
            Log.w(TAG, "体力区域 OCR 结果为空")
            return -1
        }
        Log.d(TAG, "OCR 原始结果: '$text'")

        // 提取 "/" 左侧的数字
        val parts = text.split("/")
        if (parts.size < 2) {
            Log.w(TAG, "体力文本格式异常，期望包含 '/'，实际: '$text'")
            return -1
        }
        val currentStr = parts[0].trim()
        // 只保留数字字符
        val digits = currentStr.replace(Regex("[^0-9]"), "")
        if (digits.isEmpty()) {
            Log.w(TAG, "未提取到数字，当前部分: '$currentStr'")
            return -1
        }
        return digits.toIntOrNull() ?: -1
    }


    /**
     * 任务派遣
     */
    suspend fun doDispatch(): Boolean {
        Log.d(TAG, "任务派遣")

        // 点击宝箱按钮
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_MUSCLE,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击派遣入口成功")
            delay(1000)
            val energy = getCurrentEnergy()
            if (energy == -1) {
                service.log("获取体力值失败")
                return false
            }
            service.log("当前体力值: $energy")
            return if (energy < 2000) {
                service.log("体力不足（$energy < 2000），无法派遣")
                false
            } else {
                service.log("体力充足，执行派遣任务...")
                true
            }
        }
        Log.w(TAG, "领取vip奖励失败")
        return false
    }

    /**
     * 征战挂机收益
     */
    suspend fun doRevenue(): Boolean {
        Log.d(TAG, "征战收益")
        if (!waitForPageLoad()) return false

        // 点击收益入口
        val clickedRevenue = clickImageOpencv(
            templateFileName = TEMPLATE_REVENUE,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clickedRevenue) {
            Log.d(TAG, "✅ 点击收益入口成功")
            delay(1000)

            // 领取收益
            val clickedClaim = clickImageOpencv(
                templateFileName = TEMPLATE_REVENUE,
                region = ALL_REGION,
                threshold = 0.8f
            )



        }
        Log.w(TAG, "领取vip奖励失败")
        return false
    }

    // 升级弹窗
    suspend fun doPass(): Boolean {

        // 点击关闭升级弹窗
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_UPGRADE,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 关闭升级弹窗成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "未找到升级弹窗")
        return false
    }


}