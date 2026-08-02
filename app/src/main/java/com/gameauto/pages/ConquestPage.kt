// pages/ConquestPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.pages.HomePage.Companion.HOME_PAGE_POUPS1
import com.gameauto.pages.HomePage.Companion.HOME_PAGE_POUPS2
import com.gameauto.pages.HomePage.Companion.HOME_PAGE_POUPS3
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

        // 收益入口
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
        // 挂机奖励
        private const val TEMPLATE_IDLE_REWARDS = "templates/conquest_page/idleRewards.png"
        // 体力溢出提示
        private const val TEMPLATE_TIPS = "templates/conquest_page/tips.png"
        // 勾选
        private const val TEMPLATE_CHECK = "templates/conquest_page/Check.png"
        // 确定
        private const val TEMPLATE_CONFIRM = "templates/conquest_page/Confirm.png"
        // 派遣
        private const val TEMPLATE_DISPATCH = "templates/conquest_page/dispatch.png"
        private const val TEMPLATE_DISPATCH2 = "templates/conquest_page/img_4.png"
        // 体力不足
        private const val TEMPLATE_DEFICIENCY = "templates/conquest_page/deficiency.png"
        // 一键领取
        private const val TEMPLATE_RECEIVE = "templates/conquest_page/Receive.png"
        // 免费刷新
        private const val TEMPLATE_FREE_REFRESH = "templates/conquest_page/freeRefresh.png"
        // 刷新
        private const val TEMPLATE_REFRESH = "templates/conquest_page/refresh.png"
        // 确定刷新
        private const val TEMPLATE_YES = "templates/conquest_page/Yes.png"


        // 派遣任务模板
        private const val REWARD_TEMPLATE1 = "templates/conquest_page/img.png"
        private const val REWARD_TEMPLATE2 = "templates/conquest_page/img_1.png"
        private const val REWARD_TEMPLATE3 = "templates/conquest_page/img_2.png"
        private const val REWARD_TEMPLATE4 = "templates/conquest_page/img_3.png"
        private const val REWARD_TEMPLATE5 = "templates/conquest_page/Sycee60.png"
        private const val REWARD_TEMPLATE6 = "templates/conquest_page/Sycee120.png"
        private const val REWARD_TEMPLATE7 = "templates/conquest_page/Sycee300.png"
        private const val REWARD_TEMPLATE8 = "templates/conquest_page/Sycee600.png"

        private val REWARD_TEMPLATES = listOf(
            REWARD_TEMPLATE1,
            REWARD_TEMPLATE2,
            REWARD_TEMPLATE3,
            REWARD_TEMPLATE4,
            REWARD_TEMPLATE5,
            REWARD_TEMPLATE6,
            REWARD_TEMPLATE7,
            REWARD_TEMPLATE8
        )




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
            y = 350,
            width = 136,
            height = 35
        )

        private val REWARD_REGION1 = ImageUtilsOpencv.Region(
            x = 300,
            y = 400,
            width = 420,
            height = 170
        )

        private val REWARD_REGION2 = ImageUtilsOpencv.Region(
            x = 300,
            y = 570,
            width = 420,
            height = 170
        )

        private val REWARD_REGION3 = ImageUtilsOpencv.Region(
            x = 300,
            y = 720,
            width = 420,
            height = 170
        )
        private val REWARD_REGION4 = ImageUtilsOpencv.Region(
            x = 300,
            y = 880,
            width = 420,
            height = 170
        )

        // 派遣任务区域
        private val REWARD_REGIONS = listOf(
            REWARD_REGION1,
            REWARD_REGION2,
            REWARD_REGION3,
            REWARD_REGION4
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

        // 尝试提取 "/" 左侧数字
        val parts = text.split("/")
        if (parts.size >= 2) {
            val digits = parts[0].trim().replace(Regex("[^0-9]"), "")
            return digits.toIntOrNull() ?: -1
        }

        // 🔥 兜底：如果识别结果中没有 "/"，尝试直接从纯数字中猜测
        // 假设体力值通常 ≤ 22000，所以第一个数字可能是体力值
        val digitsOnly = text.replace(Regex("[^0-9]"), "")
        if (digitsOnly.isNotEmpty()) {
            // 尝试提取最大的数字（可能有多个数字组合）
            val numbers = Regex("\\d+").findAll(text).map { it.value }.toList()
            if (numbers.isNotEmpty()) {
                // 取第一个数字（假设是体力值）
                return numbers.first().toIntOrNull() ?: -1
            }
        }
        return -1
    }

    // 体力溢出提示弹窗
    suspend fun doTips(): Boolean {
        delay(1000)

        // 点击跳过提示
        val clicked = hasImageOpencv(
            templateFileName = TEMPLATE_TIPS,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 体力溢出提示 成功")
            // 勾选不再提醒
            val clicked = clickImageOpencv(
                templateFileName = TEMPLATE_CHECK,
                region = ALL_REGION,
                threshold = 0.8f
            )
            if (clicked) {
                Log.d(TAG, "✅ 体力溢出提示 成功")
                delay(500)
                // 点击确定
                val clicked = clickImageOpencv(
                    templateFileName = TEMPLATE_CONFIRM,
                    region = ALL_REGION,
                    threshold = 0.9f
                )
                if (clicked) {
                    Log.d(TAG, "✅ 体力溢出提示 成功")
                    delay(1000)
                    return true

                }

            }

        }
        Log.w(TAG, "未找到体力溢出提示")
        return false
    }




    // 升级弹窗
    suspend fun doPass(): Boolean {

        // 点击关闭升级弹窗
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_UPGRADE,
            region = ALL_REGION,
            timeoutMs = 3000,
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




    // 挂机收益弹窗
    suspend fun doIdleRewards(): Boolean {

        // 点击关闭挂机收益弹窗
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_IDLE_REWARDS,
            region = ALL_REGION,
            timeoutMs = 3000,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 关闭挂机收益弹窗成功")
            delay(1000)
            return true

        }
        Log.w(TAG, "未找到挂机收益弹窗")
        return false
    }


    // 派遣操作
    suspend fun doDispatchs(): Boolean {

        for ( rewards in REWARD_REGIONS){
            innerLoop@ for (template in REWARD_TEMPLATES) {
                // 直接识别奖励图标，然后点击其右侧的“派遣”按钮
                val clicked = clickByTemplateOffset(
                    templateFileName = template,  // 奖励图标模板
                    region = rewards,
                    threshold = 0.95f,
                    offsetX = 155  // 派遣按钮在图标右侧约 350 像素
                )
                if (clicked){
                    Log.w(TAG, "点击派遣成功")
                    val clicked = hasImageOpencv(
                        templateFileName = TEMPLATE_DEFICIENCY,
                        region = ALL_REGION,
                        timeoutMs = 3000,
                        threshold = 0.8f
                    )
                    if (clicked){
                        Log.w(TAG, "体力不足结束派遣")
                        return false
                    }
                    delay(500)

                    tapPercent(0.2f, 0.9f)
                    delay(300)
                    break@innerLoop
                }
            }
        }
        return true

    }



    /**
     * 一键领取
     */
    suspend fun doFeceive(): Boolean {
        Log.d(TAG, "一键领取")

        // 1. 点击一键领取
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_RECEIVE,
            region = ALL_REGION,
            timeoutMs = 2000,
            threshold = 0.8f
        )
        if (!clicked) {
            Log.w(TAG, "点击一键领取失败")
            return false
        }
        delay(1000)
        goAcquire()

        return true
    }



    /**
     * 免费刷新
     */
    suspend fun doFreeRefresh(): Boolean {
        Log.d(TAG, "免费刷新")

        // 1. 点击免费刷新
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_FREE_REFRESH,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (!clicked) {
            Log.w(TAG, "点击免费刷新失败")
            return false
        }
        delay(1000)

        // 1. 刷新确定
        val clicked2 = clickImageOpencv(
            templateFileName = TEMPLATE_YES,
            region = ALL_REGION,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (!clicked2) {
            Log.w(TAG, "点击刷新确定失败")
            return false
        }
        delay(1000)


        return true
    }


    /**
     * 刷新
     */
    suspend fun doRefresh(): Boolean {
        Log.d(TAG, "刷新")

        // 1. 点击刷新
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_REFRESH,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (!clicked) {
            Log.w(TAG, "点击刷新失败")
            return false
        }
        delay(1000)
        // 1. 刷新确定
        val clicked2 = clickImageOpencv(
            templateFileName = TEMPLATE_YES,
            region = ALL_REGION,
            timeoutMs = 1000,
            threshold = 0.8f
        )
        if (!clicked2) {
            Log.w(TAG, "点击刷新确定失败")
            return false
        }
        delay(1000)


        return true
    }





    /**
     * 任务派遣
     */
    suspend fun doDispatch(): Boolean {
        Log.d(TAG, "任务派遣")

        // 1. 点击派遣入口
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_MUSCLE,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (!clicked) {
            Log.w(TAG, "点击派遣入口失败")
            return false
        }
        delay(1000)
        // 一键领取
        doFeceive()

        // 派遣操作
        for (index in 0 until 12){
            // 派遣--没有体力则结束
            if (!doDispatchs()){
                return true
            }


            if (index < 2){
                // 免费刷新
                doFreeRefresh()
            }else{
                // 刷新
                doRefresh()
            }




        }



        return true
    }



    /**
     * 征战挂机收益
     */
    suspend fun doRevenue(): Boolean {
        Log.d(TAG, "征战收益")
        if (!waitForPageLoad()) return false

        // 点击收益入口
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_REVENUE,
            region = ALL_REGION,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 点击收益入口成功")
            delay(1000)

            // 领取收益
            val clicked = clickImageOpencv(
                templateFileName = TEMPLATE_CLAIM_REVENUE,
                region = ALL_REGION,
                threshold = 0.9f
            )
            if (clicked){
                // 防止体力溢出弹窗
                doTips()
                Log.d(TAG, "✅ 点击领取收益成功")
                delay(2000)
                // 点击挂机收益窗口
                doIdleRewards()
                // 点击升级窗口
                doPass()

            }
            // 快速探采
            val clickedFast = clickImageOpencv(
                templateFileName = TEMPLATE_SWEEP_DOOR,
                region = ALL_REGION,
                threshold = 0.9f
            )
            if (clickedFast) {
                Log.d(TAG, "✅ 点击 快速探采 成功")
                delay(1000)
                // 免费
                val clickedFast = clickImageOpencv(
                    templateFileName = TEMPLATE_FREE_SWEEP,
                    region = ALL_REGION,
                    threshold = 0.9f
                )
                if (clickedFast) {

                    // 防止体力溢出弹窗
                    doTips()
                    Log.d(TAG, "✅ 点击 免费 成功")
                    delay(2000)
                    // 点击挂机收益窗口
                    doIdleRewards()
                    // 点击升级窗口
                    doPass()
                }


                repeat(3) { index ->
                    // 元宝
                    val clickedFast = clickImageOpencv(
                        templateFileName = TEMPLATE_SYCEE_SWEEP,
                        region = ALL_REGION,
                        threshold = 0.8f
                    )
                    if (clickedFast) {
                        // 防止体力溢出弹窗
                        doTips()
                        Log.d(TAG, "✅ 点击 元宝 成功")
                        delay(2000)
                        // 点击挂机收益窗口
                        doIdleRewards()
                        // 点击升级窗口
                        doPass()
                        tapPercent(0.93f, 0.03f)
                        tapPercent(0.93f, 0.03f)
                    }else{
                        tapPercent(0.93f, 0.03f)
                        return true
                    }

                }

            }
            tapPercent(0.93f, 0.03f)
            return true

        }
        Log.w(TAG, "挂机收益失败")
        return false
    }



}