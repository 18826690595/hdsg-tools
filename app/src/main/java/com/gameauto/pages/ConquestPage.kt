// pages/ConquestPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtilsOpencv
import kotlin.math.abs
import android.graphics.Bitmap
import com.gameauto.utils.OcrHelperGoogle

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

// ConquestPage.kt

    /**
     * 获取当前体力值
     * 格式：当前值/最大值，如 "150/22000"
     * 使用 Google ML Kit OCR 识别后提取斜杠左边的数值
     * @return 当前体力值，解析失败返回 -1
     */
    suspend fun getCurrentEnergy(): Int {
        val screenshot = captureScreen() ?: run {
            Log.w(TAG, "getCurrentEnergy: 截图失败")
            return -1
        }

        val muscleBitmap = try {
            Bitmap.createBitmap(
                screenshot,
                MUSCLE_REGION.x,
                MUSCLE_REGION.y,
                MUSCLE_REGION.width,
                MUSCLE_REGION.height
            )
        } catch (e: Exception) {
            Log.w(TAG, "getCurrentEnergy: 裁剪区域失败", e)
            screenshot.recycle()
            return -1
        }
        screenshot.recycle()

        // 使用 recognizeText 识别完整文本（包含 "/"）
        val text = OcrHelperGoogle.recognizeText(muscleBitmap)
        muscleBitmap.recycle()

        if (text.isBlank()) {
            Log.w(TAG, "OCR 结果为空")
            return -1
        }

        Log.d(TAG, "OCR 原始结果: '$text'")

        val currentEnergy = extractCurrentEnergy(text)
        if (currentEnergy != null && currentEnergy > 0) {
            Log.d(TAG, "✅ 解析体力值: $currentEnergy")
            return currentEnergy
        }

        Log.w(TAG, "❌ 无法解析体力值: '$text'")
        return -1
    }

    /**
     * 从 OCR 文本中提取体力值（斜杠左边）
     */
    private fun extractCurrentEnergy(text: String): Int? {
        // 按 "/" 分割
        if (text.contains("/")) {
            val parts = text.split("/")
            if (parts.isNotEmpty()) {
                val leftPart = parts[0].trim().replace(Regex("[^0-9]"), "")
                return leftPart.toIntOrNull()
            }
        }
        return null
    }



    /**
     * 智能派遣：全图匹配 → 逐个点击 → 过滤已派遣位置
     *
     * 优化点：
     * 1. 一次全图匹配所有模板，不分区域
     * 2. 记录已派遣的 Y 坐标，防止重复派遣
     * 3. 支持同一个模板匹配到多个位置（如页面有多个相同奖励）
     * 4. 按 Y 坐标去重（容差 30px）
     *
     * @param maxRounds 最大轮数（防止死循环）
     * @return 是否成功派遣了至少一个任务
     */
    suspend fun doDispatchsOptimized(maxRounds: Int = 20): Boolean {
        Log.d(TAG, "===== 开始智能派遣 =====")

        var totalClicked = 0
        val clickedYPositions = mutableSetOf<Int>()  // 记录已派遣的 Y 坐标
        var round = 0

        // 待匹配的模板列表（初始为全部）
        val remainingTemplates = REWARD_TEMPLATES.toMutableList()

        while (round < maxRounds && remainingTemplates.isNotEmpty()) {
            round++
            Log.d(TAG, "--- 第 $round 轮，剩余模板: ${remainingTemplates.size} ---")

            // 1. 截取当前页面
            val screenshot = captureScreen() ?: break

            // 2. 加载所有剩余模板为 Bitmap
            val templateBitmaps = remainingTemplates.mapNotNull { loadTemplate(it) }
            if (templateBitmaps.isEmpty()) {
                Log.w(TAG, "⚠️ 所有模板加载失败")
                screenshot.recycle()
                break
            }

            // 3. 调用工具类全图匹配所有模板（支持一个模板匹配多个位置）
            val allMatches = try {
                ImageUtilsOpencv.findAllTemplateMatches(
                    source = screenshot,
                    templates = templateBitmaps,
                    threshold = 0.95f
                )
            } finally {
                // 释放模板 Bitmap
                templateBitmaps.forEach { it.recycle() }
            }

            if (allMatches.isEmpty()) {
                Log.d(TAG, "❌ 没有更多匹配的任务")
                screenshot.recycle()
                break
            }

            Log.d(TAG, "本轮找到 ${allMatches.size} 个匹配")

            // 4. 过滤掉已派遣的 Y 坐标（容差 30px）
            val availableMatches = allMatches.filter { match ->
                val alreadyClicked = clickedYPositions.any { clickedY ->
                    abs(match.y - clickedY) <= 30
                }
                if (alreadyClicked) {
                    Log.d(TAG, "⏭️ 跳过已派遣: y=${match.y}")
                }
                !alreadyClicked
            }

            if (availableMatches.isEmpty()) {
                Log.d(TAG, "⚠️ 所有匹配都已派遣")
                screenshot.recycle()
                break
            }

            // 5. 按 Y 坐标排序（从上到下）
            val sortedMatches = availableMatches.sortedBy { it.y }

            // 6. 逐个点击派遣
            var hasNewClick = false
            for (match in sortedMatches) {
                // 点击派遣按钮（在奖励图标右侧偏移）
                val buttonX = (match.x + 155).coerceIn(0, screenshot.width - 1)
                val buttonY = match.y.coerceIn(0, screenshot.height - 1)

                Log.d(TAG, "✅ 点击派遣: 位置=(${match.x}, ${match.y})")

                val clicked = tap(buttonX, buttonY)
                if (clicked) {
                    clickedYPositions.add(match.y)
                    totalClicked++
                    hasNewClick = true
                    delay(500)  // 等待派遣动画

                    // 检查是否体力不足
                    if (hasImageOpencv(TEMPLATE_DEFICIENCY, timeoutMs = 500)) {
                        Log.w(TAG, "⚠️ 体力不足，停止派遣")
                        // 点击空白处关闭弹窗
                        tapPercent(0.5f, 0.5f)
                        screenshot.recycle()
                        return totalClicked > 0
                    }
                } else {
                    Log.w(TAG, "❌ 点击失败: (${match.x}, ${match.y})")
                }
            }

            screenshot.recycle()

            // 7. 如果没有新点击，退出循环
            if (!hasNewClick) {
                Log.d(TAG, "⚠️ 本轮没有新点击，退出")
                break
            }

            // 8. ✅ 新逻辑：检查是否所有匹配都已派遣
            // 注意：如果页面有多个相同任务，不删除模板，让下一轮继续匹配
            // 但为了效率，如果所有匹配都已被派遣，则移除该模板
            val allDispatched = allMatches.all { match ->
                clickedYPositions.any { clickedY ->
                    abs(match.y - clickedY) <= 30
                }
            }

            if (allDispatched) {
                // 所有匹配都已派遣，移除本轮匹配到的所有模板
                val matchedNames = allMatches.map { it.templateName }.toSet()
                remainingTemplates.removeAll { it in matchedNames }
                Log.d(TAG, "✅ 所有匹配已派遣，移除模板: ${matchedNames.joinToString()}")
            } else {
                // 还有未派遣的匹配，保留模板继续下一轮
                Log.d(TAG, "⏳ 还有未派遣的匹配，继续下一轮")
            }

            Log.d(TAG, "剩余模板: ${remainingTemplates.joinToString()}")

            // 9. 等待页面刷新
            delay(800)
        }

        Log.d(TAG, "===== 智能派遣完成，共点击 $totalClicked 次 =====")
        return totalClicked > 0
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

        // 2. 一键领取
        doFeceive()

        // 循环派遣：每次消耗 2000 体力，剩余体力 < 4000 时退出
        for (index in 0 until 12) {
            // 执行派遣
            val result = doDispatchsOptimized(maxRounds = 20)
            if (result) {
                Log.d(TAG, "✅ 派遣完成")
            }
            // 获取体力
            val currentEnergy = getCurrentEnergy()
            Log.d(TAG, "当前体力值: $currentEnergy")
            // 小于4000体力不刷新结束派遣
            if (currentEnergy < 4000) {
                break
            }
            if (index < 2){
                doFreeRefresh()
                continue
            }
            doRefresh()
            delay(1000)
        }
        // 返回上一页
        goOpencvBack()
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