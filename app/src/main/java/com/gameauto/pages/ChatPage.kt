// pages/ChatPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.pages.HomePage.Companion.HOME_PAGE_CHAT
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils

/**
 * 好友页面 PO
 *
 * 功能：
 * - 赠礼给所有好友
 * - 领取回礼
 * - 批量操作
 */
class ChatPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {
        private const val TAG = "ChatPage"

        // ==================== 模板常量 ====================
        private const val TEMPLATE_PAGE_CHAT_INPUT = "templates/chat_page/chat_input.png"
        private const val TEMPLATE_PAGE_CHAT_OK = "templates/chat_page/chat_ok.png"
        // 表情列表入口
        private const val TEMPLATE_PAGE_EMOJI = "templates/chat_page/emoji.png"
        // 第28个表情
        private const val TEMPLATE_PAGE_EMOJI28 = "templates/chat_page/emoji28.png"
        // 军团模板
        private const val TEMPLATE_LEGION = "templates/chat_page/legion.png"
        // 联盟模板
        private const val TEMPLATE_ALLIANCE = "templates/chat_page/alliance.png"
        // 帮助按钮模板
        private const val TEMPLATE_HELP = "templates/chat_page/help_btt.png"
        // 援助按钮
        private const val TEMPLATE_AID = "templates/chat_page/aid_btt.png"
        // 碎片Shards
        private const val TEMPLATE_SHARDS = "templates/chat_page/shards.png"
        // 元宝ingots
        private const val TEMPLATE_INGOTS = "templates/chat_page/ingots.png"
        // 确定求助按钮
        private const val TEMPLATE_YES_AID = "templates/chat_page/yes_aid_btt.png"

        // 帮助他人入口
        private const val TEMPLATE_ENTRANCE_HELP = "templates/chat_page/entr_help.png"







        // 聊天输入框模板区域参数
        private val CHAT_INPUT_REGION = ImageUtils.Region(
            x = 10,
            y = 1100,
            width = 450,
            height = 200
        )

        // 发送消息按钮模板区域参数
        private val CHAT_OK_REGION = ImageUtils.Region(
            x = 400,
            y = 1080,
            width = 300,
            height = 150
        )

        // 表情包模板区域参数
        private val EMOJI_REGION = ImageUtils.Region(
            x = 200,
            y = 680,
            width = 500,
            height = 510
        )

        //军团、联盟入口区域0,300,300,280
        private val LEGION_AND_ALLIANCE_REGION = ImageUtils.Region(
            x = 0,
            y = 300,
            width = 300,
            height = 280
        )


        // 求助选择 20,300,680,680
        private val SELECTOR_REGION = ImageUtils.Region(
            x = 20,
            y = 300,
            width = 680,
            height = 680
        )

        // 求助选择 30,380,660,180shards
        private val SELECTOR_SHARDS_REGION = ImageUtils.Region(
            x = 30,
            y = 380,
            width = 660,
            height = 180
        )


        // 发起援助和帮助他人 (20,950,680,150)入口
        private val START_HELP_REGION = ImageUtils.Region(
            x = 20,
            y = 950,
            width = 680,
            height = 150
        )


        // 帮助按钮 (20,200,680,550)
        private val HELP_REGION = ImageUtils.Region(
            x = 20,
            y = 200,
            width = 680,
            height = 550
        )



    }

    /**
     * 判断是否在聊天页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageInRegion(
            templateFileName = TEMPLATE_PAGE_CHAT_INPUT,
            threshold = 0.8f
        )
    }



    /**
     * 发送文本聊天消息
     */
    suspend fun sendMessage(): Boolean {
        Log.d(TAG, "尝试一键赠礼...")

        val startTime = System.currentTimeMillis()
        val timeout = 5000L  // 5 秒超时
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            Log.d(TAG, "⏳ 第 $attempt 次检测聊天输入框...")

            val clicked_input = clickImage(
                templateFileName = TEMPLATE_PAGE_CHAT_INPUT,
                region = CHAT_INPUT_REGION,
                threshold = 0.8f
            )

            if (clicked_input) {
                Log.d(TAG, "✅ 通过图像识别点击聊天输入框（耗时 ${System.currentTimeMillis() - startTime}ms）")
                inputByAdb("虚道")
                val clicked_ok = clickImage(
                    templateFileName = TEMPLATE_PAGE_CHAT_OK,
                    region = CHAT_OK_REGION,
                    threshold = 0.8f
                )

                if (clicked_ok) {
                    Log.d(TAG, "✅ 通过图像识别点击发送聊天（耗时 ${System.currentTimeMillis() - startTime}ms）")
                    return true
                }else{
                    Log.d(TAG, "❌ 未找到发送聊天按钮")
                }

            }

            // 等待 300ms 再试
            delay(300)
        }

        Log.d(TAG, "❌ 5秒内未找到聊天按钮，共尝试 $attempt 次")
        return false
    }


    /**
     * 发送表情包消息
     */
    suspend fun sendEmoji(): Boolean {
        Log.d(TAG, "尝试一键赠礼...")

        val startTime = System.currentTimeMillis()
        val timeout = 5000L  // 5 秒超时
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            Log.d(TAG, "⏳ 第 $attempt 次检测聊天输入框...")

            val clicked_emoji = clickImage(
                templateFileName = TEMPLATE_PAGE_EMOJI,
                region = EMOJI_REGION,
                threshold = 0.8f
            )
            // 200,680,500,510
            if (clicked_emoji) {
                Log.d(TAG, "✅ 通过图像识别点击表情按钮（耗时 ${System.currentTimeMillis() - startTime}ms）")
                delay(500)
                val clicked_emoji28 = clickImage(
                    templateFileName = TEMPLATE_PAGE_EMOJI28,
                    region = EMOJI_REGION,
                    threshold = 0.8f
                )
                if (clicked_emoji28){
                    Log.d(TAG, "✅ 通过图像识别点击第28个表情（耗时 ${System.currentTimeMillis() - startTime}ms）")
                    delay(500)
                    tapPercent(0.035f,0.76f)
                    delay(500)
                    val clicked_ok = clickImage(
                        templateFileName = TEMPLATE_PAGE_CHAT_OK,
                        region = CHAT_OK_REGION,
                        threshold = 0.8f
                    )

                    if (clicked_ok) {
                        Log.d(TAG, "✅ 通过图像识别点击发送聊天（耗时 ${System.currentTimeMillis() - startTime}ms）")
                        delay(500)
                        // ✅ 最佳选择循环三次点击返回首页
                        repeat(3) {
                            tapPercent(0.035f, 0.96f)
                        }
                        return true
                    }else{
                        Log.d(TAG, "❌ 未找到发送聊天按钮")
                    }
                }


            }


            // 等待 300ms 再试
            delay(300)
        }

        Log.d(TAG, "❌ 5秒内未找到聊天按钮，共尝试 $attempt 次")
        return false
    }


        // 发起援助操作
    suspend fun aidHelp(): Boolean{
        val startTime = System.currentTimeMillis()
        val timeout = 5000L  // 5 秒超时
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            Log.d(TAG, "⏳ 第 $attempt 次检测求助按钮...")
            val clicked = clickImage(
                templateFileName = TEMPLATE_AID,
                region = START_HELP_REGION,
                threshold = 0.8f
            )

            if (clicked) {
                Log.d(
                    TAG,
                    "✅ 通过图像识别点击求助按钮（耗时 ${System.currentTimeMillis() - startTime}ms）"
                )
                delay(300)

                // 选择魏国碎片
                clickImage(
                    templateFileName = TEMPLATE_SHARDS,
                    region = SELECTOR_REGION,
                    threshold = 0.4f
                )
                // 选择元宝
                clickImage(
                    templateFileName = TEMPLATE_INGOTS,
                    region = SELECTOR_REGION,
                    threshold = 0.8f
                )
                // 点击确定
                val clAid = clickImage(
                    templateFileName = TEMPLATE_YES_AID,
                    region = SELECTOR_REGION,
                    threshold = 0.8f
                )
                if (clAid){
                    Log.d(TAG, "求助提交成功")
                    delay(300)
                    return true
                }

            } else {
                Log.d(TAG, "❌ 未找到求助按钮")
                return false
            }
        }
        Log.d(TAG, "❌ 5秒内未找到求助按钮，共尝试 $attempt 次")
        return false
    }


    // 帮助他人
    suspend fun helpOthers(): Boolean {
        val startTime = System.currentTimeMillis()
        val timeout = 5000L
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            Log.d(TAG, "⏳ 第 $attempt 次检测援助按钮...")
            val clicked = clickImage(
                templateFileName = TEMPLATE_ENTRANCE_HELP,
                region = START_HELP_REGION,
                threshold = 0.8f
            )

            if (clicked) {
                Log.d(TAG, "✅ 点击援助按钮成功")
                delay(300)

                // ✅ 点击帮助按钮（最多 5 次，快速失败）
                var successCount = 0
                val totalClicks = 5
                var consecutiveFailures = 0
                val maxConsecutiveFailures = 2  // 连续失败 2 次就退出
                val overallStartTime = System.currentTimeMillis()
                val overallTimeout = 15000L  // 整体超时 5 秒

                for (index in 1..totalClicks) {
                    // ✅ 检查整体超时
                    if (System.currentTimeMillis() - overallStartTime > overallTimeout) {
                        Log.w(TAG, "⚠️ 点击帮助按钮整体超时 (${overallTimeout}ms)，已成功 $successCount 次")
                        break
                    }

                    Log.d(TAG, "⏳ 第 $index/$totalClicks 次点击帮助按钮...")

                    // ✅ 单次点击：快速尝试 3 次，每次 300ms
                    var clickSuccess = false
                    val maxRetries = 3
                    for (retry in 1..maxRetries) {
                        val shardClicked = clickImage(
                            templateFileName = TEMPLATE_HELP,
                            region = HELP_REGION,
                            threshold = 0.8f
                        )

                        if (shardClicked) {
                            clickSuccess = true
                            successCount++
                            consecutiveFailures = 0  // ✅ 重置连续失败计数
                            Log.d(TAG, "✅ 第 $index 次点击帮助按钮成功")
                            delay(300)
                            break
                        } else {
                            delay(150)  // 快速重试间隔
                        }
                    }

                    if (!clickSuccess) {
                        consecutiveFailures++
                        Log.w(TAG, "⚠️ 第 $index 次点击帮助按钮失败 (连续失败 $consecutiveFailures 次)")

                        // ✅ 连续失败达到阈值，提前退出
                        if (consecutiveFailures >= maxConsecutiveFailures) {
                            Log.w(TAG, "⚠️ 连续 $maxConsecutiveFailures 次失败，退出帮助点击")
                            break
                        }
                    }
                }

                Log.d(TAG, "点击帮助按钮完成，成功 $successCount/$totalClicks 次")
                return successCount > 0

            } else {
                Log.d(TAG, "❌ 未找到援助按钮")
                return false
            }
        }
        Log.d(TAG, "❌ 5秒内未找到援助按钮，共尝试 $attempt 次")
        return false
    }

    // 军团援助
    suspend fun legionHelp(): Boolean {
        val startTime = System.currentTimeMillis()
        val timeout = 5000L
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            Log.d(TAG, "⏳ 第 $attempt 次检测军团按钮...")
            val clicked = clickImage(
                templateFileName = TEMPLATE_LEGION,
                region = LEGION_AND_ALLIANCE_REGION,
                threshold = 0.8f
            )

            if (clicked) {
                Log.d(TAG, "✅ 通过图像识别点击军团按钮成功")
                delay(300)

                // ✅ 执行军团援助
                val aidSuccess = aidHelp()
                if (aidSuccess) {
                    Log.d(TAG, "✅ 军团援助操作完成")
                } else {
                    Log.w(TAG, "⚠️ 军团援助操作失败")
                }

                // ✅ 返回首页
                tapPercent(0.035f, 0.8f)
                delay(300)

                // ✅ 帮助他人
                val helpSuccess = helpOthers()
                if (helpSuccess) {
                    Log.d(TAG, "✅ 援助他人操作完成")
                } else {
                    Log.w(TAG, "⚠️ 援助他人操作失败")
                }

                // ✅ 只要点击了军团按钮，就算任务完成
                return true

            } else {
                Log.d(TAG, "❌ 未找到军团按钮")
                return false
            }
        }
        Log.d(TAG, "❌ 5秒内未找到军团按钮，共尝试 $attempt 次")
        return false
    }


    // 联盟援助
    suspend fun allianceHelp(): Boolean {
        val startTime = System.currentTimeMillis()
        val timeout = 5000L
        var attempt = 0

        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            Log.d(TAG, "⏳ 第 $attempt 次检测联盟输入框...")
            val clicked = clickImage(
                templateFileName = TEMPLATE_ALLIANCE,
                region = LEGION_AND_ALLIANCE_REGION,
                threshold = 0.8f
            )

            if (clicked) {
                Log.d(TAG, "✅ 通过图像识别点击联盟按钮成功")
                delay(300)

                // ✅ 执行联盟援助
                val aidSuccess = aidHelp()
                if (aidSuccess) {
                    Log.d(TAG, "✅ 联盟援助操作完成")
                } else {
                    Log.w(TAG, "⚠️ 联盟援助操作失败")
                }

                // ✅ 返回上一页（无论援助是否成功，都回到上一页）
                tapPercent(0.035f, 0.8f)
                delay(300)

                // ✅ 帮助他人（无论援助是否成功，都尝试帮助他人）
                val helpSuccess = helpOthers()
                if (helpSuccess) {
                    Log.d(TAG, "✅ 援助他人操作完成")
                } else {
                    Log.w(TAG, "⚠️ 援助他人操作失败")
                }

                // ✅ 只要点击了联盟按钮，就算任务完成（援助是否成功不影响结果）
                return true

            } else {
                Log.d(TAG, "❌ 未找到联盟按钮")
                return false
            }
        }
        Log.d(TAG, "❌ 5秒内未找到联盟按钮，共尝试 $attempt 次")
        return false
    }



}