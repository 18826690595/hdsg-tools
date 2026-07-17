// pages/ChatPage.kt
package com.gameauto.pages

import android.util.Log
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

        private const val TEMPLATE_PAGE_EMOJI = "templates/chat_page/emoji.png"

        private const val TEMPLATE_PAGE_EMOJI28 = "templates/chat_page/emoji28.png"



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
     * 发送聊天消息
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



}