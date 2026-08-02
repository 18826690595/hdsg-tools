package com.gameauto.pages

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.gameauto.Constants
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv
import com.gameauto.utils.OcrHelper
import kotlin.math.abs
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc

/**
 * 页面基类（Page Object 模式）
 * 
 * 所有页面对象继承此基类，提供通用的操作方法
 * 
 * 类似 Python 的 BasePage，封装点击、滑动、识别等基础操作
 */
abstract class BasePage(
    protected val service: GameAccessibilityService
) {
    companion object {
        const val TAG = "BasePage"
        const val DEFAULT_DELAY = 500L
        // ✅ 全局开关：由 MainActivity 初始化时设置
        var openCvEnabled = false

        // 确定
        private const val TEMPLATE_YES = "templates/BasePage/yes.png"

        // 关闭按钮
        private const val TEMPLATE_CLOSE = "templates/BasePage/Close.png"
        // 返回上一级
        private const val TEMPLATE_BACK = "templates/BasePage/back.png"
        // 确定按钮
        private const val TEMPLATE_CONFIRM = "templates/BasePage/confirm.png"
        // 获得奖励
        private const val TEMPLATE_ACQUIRE = "templates/BasePage/Acquire.png"

        // 免费购买
        private const val TEMPLATE_FREE = "templates/ActivityPage/free.png"
        // 礼包
        private const val TEMPLATE_GIFT = "templates/ActivityPage/gift.png"
        // 元宝购买
        private const val TEMPLATE_SYCEE = "templates/ActivityPage/sycee.png"

    }

    /**
     * 等待指定时间
     */
    protected fun delay(milliseconds: Long = DEFAULT_DELAY) {
        try {
            Thread.sleep(milliseconds)
        } catch (e: InterruptedException) {
            Log.e(TAG, "等待被中断", e)
        }
    }

    /**
     * 按比例点击（类似 Python 的 tap_by_percent）
     * 
     * @param widthPercent 宽度百分比（0.0 - 1.0）
     * @param heightPercent 高度百分比（0.0 - 1.0）
     */
    protected fun tapPercent(widthPercent: Float, heightPercent: Float): Boolean {
        return service.clickAtPercent(widthPercent, heightPercent)
    }

    /**
     * 按坐标点击（带随机偏移，防脚本检测）
     * 
     * 在目标坐标 ±3 像素范围内随机偏移，
     * 模拟人手点击的自然误差，降低被反脚本系统检测的风险。
     * 
     * @param x X 坐标（屏幕像素）
     * @param y Y 坐标（屏幕像素）
     * @param offsetRange 随机偏移范围（像素），默认 3，即 ±3px
     * @return 是否成功派发点击手势
     */
    protected fun tap(x: Int, y: Int, offsetRange: Int = 3): Boolean {
        val offsetX = random.nextInt(offsetRange * 2 + 1) - offsetRange
        val offsetY = random.nextInt(offsetRange * 2 + 1) - offsetRange
        val finalX = x + offsetX
        val finalY = y + offsetY
        Log.d(TAG, "tap: 原始($x, $y) → 偏移后($finalX, $finalY), 偏移量=($offsetX, $offsetY)")
        return service.clickAt(finalX, finalY)
    }

    /** 随机数生成器，复用实例避免频繁创建 */
    private val random = java.util.Random()

    /**
     * 滑动
     * 
     * @param startX 起始 X
     * @param startY 起始 Y
     * @param endX 结束 X
     * @param endY 结束 Y
     * @param duration 滑动时长（毫秒）
     */
    protected fun swipe(startX: Int, startY: Int, endX: Int, endY: Int, duration: Long = 300): Boolean {
        return service.swipe(startX, startY, endX, endY, duration)
    }

    /**
     * 按比例滑动
     * 
     * @param startXPercent 起始宽度百分比
     * @param startYPercent 起始高度百分比
     * @param endXPercent 结束宽度百分比
     * @param endYPercent 结束高度百分比
     */
    protected fun swipePercent(
        startXPercent: Float, 
        startYPercent: Float, 
        endXPercent: Float, 
        endYPercent: Float,
        duration: Long = 300
    ): Boolean {
        return service.swipePercent(startXPercent, startYPercent, endXPercent, endYPercent, duration)
    }

    /**
     * 截取屏幕
     * 
     * @return 屏幕截图 Bitmap，失败返回 null
     */
    protected fun captureScreen(): Bitmap? {
        return service.captureScreen()
    }

    /**
     * 通过文字查找节点
     * 
     * @param text 要查找的文字
     * @return 找到的节点，未找到返回 null
     */
    protected fun findNodeByText(text: String): AccessibilityNodeInfo? {
        return service.findNodeByText(text)
    }

    /**
     * 通过包含文字查找节点
     * 
     * @param text 要包含的文字
     * @return 找到的节点，未找到返回 null
     */
    protected fun findNodeByTextContains(text: String): AccessibilityNodeInfo? {
        return service.findNodeByTextContains(text)
    }

    /**
     * 通过描述查找节点
     * 
     * @param desc 描述内容
     * @return 找到的节点，未找到返回 null
     */
    protected fun findNodeByDesc(desc: String): AccessibilityNodeInfo? {
        return service.findNodeByDesc(desc)
    }

    /**
     * 通过资源 ID 查找节点
     * 
     * @param id 资源 ID（如 com.game.app:id/btn_login）
     * @return 找到的节点，未找到返回 null
     */
    protected fun findNodeById(id: String): AccessibilityNodeInfo? {
        return service.findNodeById(id)
    }

    /**
     * 通过类名查找所有节点
     * 
     * @param className 类名（如 android.widget.EditText）
     * @return 找到的节点列表
     */
    protected fun findNodesByClassName(className: String): List<AccessibilityNodeInfo> {
        return service.findNodesByClassName(className)
    }

    /**
     * 找到所有输入框（EditText）
     * 
     * @return 输入框节点列表
     */
    protected fun findEditTexts(): List<AccessibilityNodeInfo> {
        return findNodesByClassName("android.widget.EditText")
    }

    /**
     * 点击节点
     * 
     * @param node 要点击的节点
     * @return 是否成功
     */
    protected fun clickNodeSafe(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        return service.clickNode(node)
    }

    /**
     * 在输入框中输入文字
     * 
     * @param node 输入框节点
     * @param text 要输入的文字
     * @return 是否成功
     */
    protected fun inputText(node: AccessibilityNodeInfo?, text: String): Boolean {
        if (node == null) return false
        return service.performInputText(node, text)
    }

    /**
     * 通过模板图像识别点击（类似 Python 的 tap_by_image）
     * 
     * @param template 模板图片
     * @param threshold 匹配阈值（0.0 - 1.0）
     * @return 是否成功
     */
    protected fun clickByImage(template: Bitmap, threshold: Float = 0.8f): Boolean {
        val screen = captureScreen()
        if (screen == null) return false
        
        val result = ImageUtils.findTemplate(screen, template, threshold)
        if (result != null) {
            return tap(result.x, result.y)
        }
        return false
    }

    /**
     * 通过模板文件识别点击
     * 
     * @param templateFileName 模板文件名（放在 assets/templates/ 目录）
     * @param threshold 匹配阈值
     * @return 是否成功
     */
    protected fun clickByTemplateFile(templateFileName: String, threshold: Float = 0.8f): Boolean {
        val screen = captureScreen()
        if (screen == null) return false
        
        // 从 assets 加载模板
        try {
            val inputStream = service.assets.open(templateFileName)
            val template = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            
            if (template != null) {
                val result = ImageUtils.findTemplateSmart(screen, template, threshold)
                if (result != null) {
                    return tap(result.x, result.y)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "加载模板文件失败: $templateFileName", e)
        }
        
        return false
    }

    /**
     * 多尺度图像识别点击（适配不同分辨率）
     * 
     * @param template 模板图片
     * @param threshold 匹配阈值
     * @return 是否成功
     */
    protected fun clickByImageMultiScale(template: Bitmap, threshold: Float = 0.8f): Boolean {
        val screen = captureScreen()
        if (screen == null) return false
        
        val result = ImageUtils.findTemplateMultiScale(screen, template, threshold)
        if (result != null) {
            return tap(result.x, result.y)
        }
        return false
    }

    /**
     * 在指定区域内通过图像识别点击
     * 
     * @param template 模板图片
     * @param xPercent 区域 X 百分比
     * @param yPercent 区域 Y 百分比
     * @param widthPercent 区域宽度百分比
     * @param heightPercent 区域高度百分比
     * @param threshold 匹配阈值
     * @return 是否成功
     */
    protected fun clickByImageInRegion(
        templateFileName: String,  // ← 改成和 hasImageInRegion 一样，传入文件名
        region: ImageUtils.Region? = null,
        threshold: Float = 0.8f
    ): Boolean {
        val screen = captureScreen()
        if (screen == null) {
            Log.w(TAG, "clickByImageInRegion: 截图失败")
            return false
        }

        try {
            // ✅ 和 hasImageInRegion 一样的方式加载模板
            val inputStream = service.assets.open(templateFileName)
            val template = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (template != null) {
                // ✅ 调用 ImageUtils.findTemplateInRegion 找到位置
                val result = ImageUtils.findTemplateInRegion(screen, template, region, threshold)

                if (result != null) {
                    Log.d(TAG, "clickByImageInRegion: 匹配成功 $templateFileName, 位置=(${result.x}, ${result.y})")
                    // ✅ 匹配成功 → 点击
                    return tap(result.x, result.y)
                } else {
                    Log.d(TAG, "clickByImageInRegion: 匹配失败 $templateFileName")
                }
            } else {
                Log.w(TAG, "clickByImageInRegion: 模板加载失败 $templateFileName")
            }
        } catch (e: Exception) {
            Log.w(TAG, "clickByImageInRegion: 异常 $templateFileName: ${e.message}")
        }

        return false
    }

    /**
     * 检测屏幕指定区域颜色
     * 
     * @param xPercent X 百分比
     * @param yPercent Y 百分比
     * @param widthPercent 宽度百分比
     * @param heightPercent 高度百分比
     * @param targetColor 目标颜色
     * @param tolerance 容差
     * @return 是否匹配
     */
    protected fun checkRegionColor(
        xPercent: Float,
        yPercent: Float,
        widthPercent: Float,
        heightPercent: Float,
        targetColor: Int,
        tolerance: Int = 30
    ): Boolean {
        val screen = captureScreen()
        if (screen == null) return false
        
        return ImageUtils.checkRegionColorByPercent(
            screen, xPercent, yPercent, widthPercent, heightPercent, targetColor, tolerance
        )
    }

    /**
     * 检测按钮是否存在
     * 
     * @param xPercent X 百分比
     * @param yPercent Y 百分比
     * @param widthPercent 宽度百分比
     * @param heightPercent 高度百分比
     * @return 是否存在按钮特征
     */
    protected fun hasButtonInRegion(
        xPercent: Float,
        yPercent: Float,
        widthPercent: Float,
        heightPercent: Float
    ): Boolean {
        val screen = captureScreen()
        if (screen == null) return false
        
        return ImageUtils.hasButtonInRegion(screen, xPercent, yPercent, widthPercent, heightPercent)
    }




    /**
     * 返回
     *
     */
    suspend fun goOpencvBack(): Boolean {

        // 点击返回
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_BACK,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击返回成功")
            delay(1000)
            return true
        }
        return false
    }

    /**
     * 关闭按钮，opencv识别
     */
    suspend fun goClose(): Boolean {

        // 点击返回
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_CLOSE,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击关闭成功")
            delay(500)
            return true
        }
        return false
    }

    /**
     * 关闭按钮，opencv识别
     */
    suspend fun goYes(): Boolean {

        // 点击返回
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_YES,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击确定成功")
            return true
        }
        return false
    }

    /**
     * 点击确定
     */
    suspend fun goConfirm(): Boolean {

        // 点击返回
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_CONFIRM,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 点击确定成功")
            return true
        }
        return false
    }




    /**
     * 返回上一页
     */
    protected fun goBack(): Boolean {
        return service.goBack()
    }


    /**
     * 返回首页（多次返回直到到达首页）
     */
    protected fun goBackToHome(): Boolean {
        return service.goBackToHome()
    }

    /**
     * 检测当前页面是否是目标页面
     * 子类需要实现具体的检测逻辑
     * 
     * @return 是否在当前页面
     */
    abstract suspend fun isCurrentPage(): Boolean

    /**
     * 等待进入目标页面
     * 
     * @param timeout 超时时间（毫秒）
     * @return 是否成功进入
     */
    suspend fun waitForPage(timeout: Long = 5000): Boolean {
        val startTime = System.currentTimeMillis()
        var attempt = 0
        while (System.currentTimeMillis() - startTime < timeout) {
            attempt++
            if (isCurrentPage()) {
                Log.d(TAG, "waitForPage: 第${attempt}次检测成功")
                return true
            }
            Log.d(TAG, "waitForPage: 第${attempt}次检测失败，等待500ms...")
            delay(500)
        }
        Log.e(TAG, "waitForPage: 超时(${timeout}ms)，共检测${attempt}次")
        return false
    }

    /**
     * 执行操作并验证结果（简单重试）
     * 
     * @param action 要执行的操作
     * @param verify 结果验证函数
     * @param retryCount 重试次数
     * @return 是否成功
     */
    protected fun executeWithRetry(
        action: () -> Boolean,
        verify: () -> Boolean,
        retryCount: Int = 3
    ): Boolean {
        for (i in 0 until retryCount) {
            if (action() && verify()) {
                return true
            }
            delay(1000)
        }
        return false
    }
    
    /**
     * 智能重试执行（带指数退避和恢复机制）
     * 
     * 使用 inline 修饰符支持 lambda 内的 return
     * 
     * @param action 要执行的操作
     * @param verify 结果验证函数（可选）
     * @param maxRetries 最大重试次数
     * @param initialDelay 初始等待时间（毫秒）
     * @param enableSmartRecovery 是否启用智能恢复（关闭弹窗）
     * @param recoveryAction 自定义恢复动作（可选）
     * @return 是否成功
     */
    protected suspend inline fun executeWithSmartRetry(
        action: suspend () -> Boolean,
        noinline verify: (suspend () -> Boolean)? = null,  // ✅ 改成 suspend
        maxRetries: Int = Constants.MAX_RETRY_COUNT,
        initialDelay: Long = Constants.RETRY_DELAY_MS,
        enableSmartRecovery: Boolean = true,
        noinline recoveryAction: (suspend () -> Unit)? = null  // ✅ 改成 suspend
    ): Boolean {
        var currentDelay = initialDelay

        for (attempt in 0 until maxRetries) {
            Log.d(TAG, "智能重试: 第${attempt + 1}次尝试")

            // 执行操作
            var success = action()

            // 验证结果（如果提供了验证函数）
            if (success && verify != null) {
                success = verify()  // ✅ 调用 suspend
            }

            if (success) {
                Log.d(TAG, "智能重试: 第${attempt + 1}次成功")
                return true
            }

            // 智能恢复：检测并处理中断
            if (enableSmartRecovery) {
                val recoveryResult = smartRecovery()  // smartRecovery 是 suspend
                if (recoveryResult != RecoveryResult.NONE) {
                    Log.d(TAG, "智能重试: 检测到中断 - ${recoveryResult}, 已恢复")
                }
            }

            // 执行自定义恢复动作
            if (recoveryAction != null) {
                Log.d(TAG, "智能重试: 执行自定义恢复动作")
                recoveryAction()  // ✅ 调用 suspend
            }

            // 指数退避：等待时间逐渐增加
            Log.d(TAG, "智能重试: 等待${currentDelay}ms后重试")
            delay(currentDelay)
            currentDelay = (currentDelay * 1.5).toLong().coerceAtMost(10000)
        }

        Log.e(TAG, "智能重试: ${maxRetries}次重试后仍然失败")
        return false
    }

    /**
     * 点击按钮带智能重试
     * 
     * @param xPercent X 百分比
     * @param yPercent Y 百分比
     * @param verify 验证函数（可选）
     * @return 是否成功
     */
    protected suspend fun tapWithRetry(
        xPercent: Float,
        yPercent: Float,
        verify: (suspend () -> Boolean)? = null
    ): Boolean {
        return executeWithSmartRetry(
            action = { tapPercent(xPercent, yPercent) },
            verify = verify
        )
    }
    
    /**
     * 通过图像识别点击带智能重试
     * 
     * @param templateFileName 模板文件名
     * @param threshold 匹配阈值
     * @param verify 验证函数（可选）
     * @return 是否成功
     */
    protected suspend fun clickByImageWithRetry(
        templateFileName: String,
        threshold: Float = 0.8f,
        verify: (suspend () -> Boolean)? = null
    ): Boolean {
        return executeWithSmartRetry(
            action = { clickByTemplateFile(templateFileName, threshold) },
            verify = verify
        )
    }
    
    /**
     * 等待图片出现带重试
     * 
     * @param templateFileName 模板文件名
     * @param timeout 超时时间（毫秒）
     * @return 是否成功
     */
    protected fun waitForImage(
        templateFileName: String,
        timeout: Long = 10000
    ): Boolean {
        val startTime = System.currentTimeMillis()
        
        while (System.currentTimeMillis() - startTime < timeout) {
            if (hasImage(templateFileName)) {
                return true
            }
            delay(500)
        }
        
        return false
    }
    
    /**
     * 等待文字出现
     * 
     * @param text 要等待的文字
     * @param timeout 超时时间（毫秒）
     * @return 是否成功
     */
    protected fun waitForText(
        text: String,
        timeout: Long = 10000
    ): Boolean {
        val startTime = System.currentTimeMillis()
        
        while (System.currentTimeMillis() - startTime < timeout) {
            if (findNodeByText(text) != null) {
                return true
            }
            delay(500)
        }
        
        return false
    }
    
    /**
     * 等待图片出现带重试（旧方法名兼容）
     * 
     * @param templateFileName 模板文件名
     * @param timeout 超时时间（毫秒）
     * @return 是否成功
     */
    protected suspend fun waitForImageWithRetry(
        templateFileName: String,
        timeout: Long = 10000
    ): Boolean {
        val startTime = System.currentTimeMillis()
        
        while (System.currentTimeMillis() - startTime < timeout) {
            // 检测图片是否存在
            if (hasImage(templateFileName)) {
                return true
            }
            
            // 智能恢复
            smartRecovery()
            
            delay(500)
        }
        
        return false
    }
    
    /**
     * 检测图片是否存在
     * 
     * @param templateFileName 模板文件名
     * @param threshold 匹配阈值
     * @return 是否存在
     */
    protected fun hasImage(templateFileName: String, threshold: Float = 0.8f): Boolean {
        val screen = captureScreen()
        if (screen == null) {
            Log.w(TAG, "hasImage: 截图失败")
            return false
        }
        
        try {
            val inputStream = service.assets.open(templateFileName)
            val template = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            
            if (template != null) {
                val result = ImageUtils.findTemplateSmart(screen, template, threshold)
                if (result != null) {
                    Log.d(TAG, "hasImage: 匹配成功 $templateFileName, 置信度=${result.score}")
                } else {
                    Log.d(TAG, "hasImage: 匹配失败 $templateFileName")
                }
                return result != null
            } else {
                Log.w(TAG, "hasImage: 模板加载失败 $templateFileName")
            }
        } catch (e: Exception) {
            Log.w(TAG, "hasImage: 异常 $templateFileName: ${e.message}")
        }
        
        return false
    }
    
    /**
     * 判断屏幕上是否存在指定图片（在指定区域内）
     * 
     * @param templateFileName 模板文件名
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值
     * @return 是否存在
     */
    protected fun hasImageInRegion(
        templateFileName: String,
        region: ImageUtils.Region? = null,
        threshold: Float = 0.8f
    ): Boolean {
        val screen = captureScreen()
        if (screen == null) {
            Log.w(TAG, "hasImageInRegion: 截图失败")
            return false
        }

        try {
            val inputStream = service.assets.open(templateFileName)
            val template = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            if (template != null) {
                val result = ImageUtils.findTemplateInRegion(screen, template, region, threshold)
                if (result != null) {
                    Log.d(TAG, "hasImageInRegion: 匹配成功 $templateFileName, 区域=$region, 置信度=${result.score}")
                } else {
                    Log.d(TAG, "hasImageInRegion: 匹配失败 $templateFileName, 区域=$region")
                }
                return result != null
            } else {
                Log.w(TAG, "hasImageInRegion: 模板加载失败 $templateFileName")
            }
        } catch (e: Exception) {
            Log.w(TAG, "hasImageInRegion: 异常 $templateFileName: ${e.message}")
        }

        return false
    }

    /**
     * 多尺度图像匹配（处理不同分辨率）
     * 在不同缩放比例下尝试匹配模板
     * 
     * @param templateFileName 模板文件名
     * @param scales 缩放比例列表（默认 [0.8f, 0.9f, 1.0f, 1.1f, 1.2f]）
     * @param threshold 匹配阈值
     * @return 是否存在
     */
    protected fun hasImageMultiScale(
        templateFileName: String,
        scales: FloatArray = floatArrayOf(0.8f, 0.9f, 1.0f, 1.1f, 1.2f),
        threshold: Float = 0.8f
    ): Boolean {
        val screen = captureScreen()
        if (screen == null) return false
        
        try {
            val inputStream = service.assets.open(templateFileName)
            val template = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            
            if (template != null) {
                val result = ImageUtils.findTemplateMultiScale(screen, template, scales, threshold)
                return result != null
            }
        } catch (e: Exception) {
            // 模板文件不存在，忽略
        }
        
        return false
    }
    
    /**
     * 判断屏幕上是否存在指定图片（使用百分比区域）
     * 
     * @param templateFileName 模板文件名
     * @param xPercent 区域左上角 X 百分比（0.0-1.0）
     * @param yPercent 区域左上角 Y 百分比（0.0-1.0）
     * @param widthPercent 区域宽度百分比（0.0-1.0）
     * @param heightPercent 区域高度百分比（0.0-1.0）
     * @param threshold 匹配阈值
     * @return 是否存在
     */
    protected fun hasImageInRegionPercent(
        templateFileName: String,
        xPercent: Float,
        yPercent: Float,
        widthPercent: Float,
        heightPercent: Float,
        threshold: Float = 0.8f
    ): Boolean {
        val screen = captureScreen()
        if (screen == null) return false
        
        val region = ImageUtils.Region.fromPercent(
            xPercent, yPercent, widthPercent, heightPercent,
            screen.width, screen.height
        )
        
        return hasImageInRegion(templateFileName, region, threshold)
    }
    
    /**
     * 智能恢复：检测中断并自动恢复
     * 
     * @return 检测到的中断类型
     */
    protected suspend fun smartRecovery(): RecoveryResult {
        val screen = captureScreen()
        if (screen == null) return RecoveryResult.NONE
        
        // 1. 检测并关闭通用弹窗（确定、取消、关闭等按钮）
        if (closeCommonPopup()) {
            Log.d(TAG, "智能恢复: 已关闭通用弹窗")
            return RecoveryResult.POPUP_CLOSED
        }
        
        // 2. 检测网络异常提示
        if (hasNetworkError()) {
            Log.d(TAG, "智能恢复: 检测到网络异常，等待恢复")
            delay(3000) // 等待网络恢复
            return RecoveryResult.NETWORK_ERROR
        }
        
        // 3. 检测是否被人工操作干扰（页面发生大的变化）
        if (isPageChangedUnexpectedly()) {
            Log.d(TAG, "智能恢复: 检测到页面异常变化，尝试返回首页")
            goBackToHome()
            return RecoveryResult.PAGE_CHANGED
        }
        
        return RecoveryResult.NONE
    }
    
    /**
     * 关闭通用弹窗（检测并点击关闭/确定/取消按钮）
     * 
     * @return 是否成功关闭
     */
    private fun closeCommonPopup(): Boolean {
        // 通过文字定位弹窗按钮
        val closeKeywords = listOf("关闭", "确定", "取消", "知道了", "好的", "OK", "Close")
        
        for (keyword in closeKeywords) {
            val node = findNodeByText(keyword)
            if (node != null && node.isClickable) {
                clickNodeSafe(node)
                delay(500)
                return true
            }
        }
        
        // 通过图像识别弹窗关闭按钮（右上角 X 按钮）
        val closeTemplates = listOf("close_btn.png", "popup_close.png", "x_btn.png")
        for (template in closeTemplates) {
            if (clickByTemplateFile(template, 0.7f)) {
                delay(500)
                return true
            }
        }
        
        // 点击右上角区域尝试关闭（常见弹窗关闭位置）
        tapPercent(0.9f, 0.1f)
        delay(500)
        
        return false
    }
    
    /**
     * 检测是否有网络异常提示
     * 
     * @return 是否存在网络异常
     */
    private fun hasNetworkError(): Boolean {
        val networkErrorKeywords = listOf(
            "网络异常", "网络错误", "连接失败", "请求超时",
            "请检查网络", "网络连接", "重新连接", "加载失败"
        )
        
        for (keyword in networkErrorKeywords) {
            if (findNodeByText(keyword) != null) {
                return true
            }
        }
        
        // 检测特定颜色（网络错误提示的红色背景）
        return checkRegionColor(0.3f, 0.4f, 0.4f, 0.2f, Color.RED, 50)
    }
    
    /**
     * 检测页面是否发生异常变化
     * 
     * @return 是否发生异常变化
     */
    private suspend fun isPageChangedUnexpectedly(): Boolean {
        // 检测是否还在当前页面
        if (!isCurrentPage()) {
            // 页面已经变化，检查是否在某个已知页面
            val knownPages = listOf(
                "首页", "主页", "竞技场", "副本", "活动",
                "邮件", "商店", "设置"
            )
            
            for (page in knownPages) {
                if (findNodeByText(page) != null) {
                    return false // 在已知页面，可能是正常导航
                }
            }
            
            return true // 在未知页面，可能是异常
        }
        
        return false
    }
    
    /**
     * 重试结果类型
     */
    enum class RecoveryResult {
        NONE,           // 无中断
        POPUP_CLOSED,   // 关闭了弹窗
        NETWORK_ERROR,  // 检测到网络异常
        PAGE_CHANGED    // 页面发生异常变化
    }
    
    /**
     * 安全执行操作（带超时和重试）
     * 
     * @param action 要执行的操作
     * @param timeout 超时时间（毫秒）
     * @param maxRetries 最大重试次数
     * @return 是否成功
     */
    protected suspend fun safeExecute(
        action: () -> Boolean,
        timeout: Long = Constants.DEFAULT_TIMEOUT_MS,
        maxRetries: Int = Constants.MAX_RETRY_COUNT
    ): Boolean {
        val startTime = System.currentTimeMillis()
        var retries = 0
        
        while (System.currentTimeMillis() - startTime < timeout && retries < maxRetries) {
            // 智能恢复
            smartRecovery()
            
            // 执行操作
            if (action()) {
                return true
            }
            
            retries++
            delay(Constants.RETRY_DELAY_MS)
        }
        
        return false
    }
    
    // ==================== 图像识别：找图 & 点击图（PO 模式标准接口） ====================

    /**
     * 通过图像识别在屏幕上查找指定元素，返回其中心坐标
     *
     * 使用示例：
     * ```kotlin
     * // 全屏搜索
     * val point = findImage("templates/icon.png")
     *
     * // 指定区域搜索
     * val point = findImage("templates/btn.png", ImageUtils.Region(200, 800, 350, 300))
     * ```
     *
     * @param templateFileName 模板文件名
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值（0.0 ~ 1.0），默认 0.8
     * @return 匹配点的中心坐标 (x, y)，未找到返回 null
     */
    protected suspend fun findImageOld(
        templateFileName: String,
        region: ImageUtils.Region? = null,
        threshold: Float = 0.8f
    ): android.graphics.Point? {
        // 第1步：截图
        val screenshot = service.captureScreen() ?: run {
            Log.w(TAG, "findImage: ❌ 截图失败")
            return null
        }

        // 第2步：加载模板图片
        val template = loadTemplate(templateFileName) ?: run {
            screenshot.recycle()
            return null
        }

        try {
            // 第3步：图像预处理
            val processedScreen = ImageUtils.preprocessForMatching(screenshot)
            val processedTemplate = ImageUtils.preprocessForMatching(template)

            // 第4步：执行模板匹配
            val searchMode = if (region != null) "区域搜索(${region.x},${region.y},${region.width}x${region.height})" else "全图搜索"
            Log.d(TAG, "findImage: $searchMode → $templateFileName, 阈值=$threshold")

            val (result, score) = if (region != null) {
                ImageUtils.findTemplateInRegionWithScore(processedScreen, processedTemplate, region, threshold)
            } else {
                ImageUtils.findTemplateWithScore(processedScreen, processedTemplate, threshold)
            }

            // 释放预处理后的图片
            processedScreen.recycle()
            processedTemplate.recycle()

            // 第5步：返回结果
            if (result != null) {
                Log.d(TAG, "findImage: ✅ 找到 → 坐标(${result.x}, ${result.y}), 置信度=${"%.2f".format(score)}")
                return android.graphics.Point(result.x, result.y)
            } else {
                Log.w(TAG, "findImage: ❌ 未找到 → 最高置信度=${"%.2f".format(score)}, 阈值=$threshold")
                return null
            }
        } finally {
            screenshot.recycle()
            template.recycle()
        }
    }

    /**
     * 通过图像识别查找并点击指定元素（持续轮询模式）
     *
     * @param templateFileName 模板文件名
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值
     * @param timeoutMs 超时时间（毫秒），默认 3000ms（3秒）
     * @param intervalMs 每次轮询间隔（毫秒），默认 50ms
     * @return true = 找到并点击成功
     */
    protected suspend fun clickImageOld(
        templateFileName: String,
        region: ImageUtils.Region? = null,
        threshold: Float = 0.8f,
        timeoutMs: Long = 5000,
        intervalMs: Long = 500
    ): Boolean {
        val startTime = System.currentTimeMillis()
        var attempt = 0
        var lastScore = 0f  // 记录最后一次匹配的最高置信度

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            attempt++
            Log.d(TAG, "clickImage: 🔄 第 $attempt 次轮询 (${System.currentTimeMillis() - startTime}ms) → $templateFileName")

            // 1. 截图
            val screenshot = service.captureScreen()
            if (screenshot == null) {
                Log.w(TAG, "clickImage: 截图失败")
                delay(intervalMs)
                continue
            }

            // 2. 加载模板
            val template = loadTemplate(templateFileName)
            if (template == null) {
                screenshot.recycle()
                Log.w(TAG, "clickImage: 模板加载失败 → $templateFileName")
                return false
            }

            try {
                // 3. 预处理（灰度 + 增强对比度）
                val processedScreen = ImageUtils.preprocessForMatching(screenshot)
                val processedTemplate = ImageUtils.preprocessForMatching(template)

                // 4. 执行匹配，获取匹配点和置信度
                val (point, score) = if (region != null) {
                    ImageUtils.findTemplateInRegionWithScore(processedScreen, processedTemplate, region, threshold)
                } else {
                    ImageUtils.findTemplateWithScore(processedScreen, processedTemplate, threshold)
                }

                // 释放预处理图片
                processedScreen.recycle()
                processedTemplate.recycle()

                // 记录本次置信度
                lastScore = score

                // 5. 判断结果
                if (point != null) {
                    val clicked = tap(point.x, point.y)
                    if (clicked) {
                        Log.d(TAG, "clickImage: ✅ 点击成功 ($templateFileName) → (${point.x}, ${point.y}), 置信度=${"%.2f".format(score)}，耗时 ${System.currentTimeMillis() - startTime}ms")
                    } else {
                        Log.w(TAG, "clickImage: ⚠️ 找到但点击失败 ($templateFileName)")
                    }
                    return clicked
                } else {
                    // ❌ 匹配失败，打印当前最高置信度
                    Log.d(TAG, "clickImage: ❌ 匹配失败，当前最高置信度=${"%.2f".format(score)} (阈值=$threshold)")
                }
            } finally {
                screenshot.recycle()
                template.recycle()
            }

            // 等待下一次轮询
            delay(intervalMs)
        }

        // 超时后输出最后一次置信度
        Log.w(TAG, "clickImage: ❌ 超时 ${timeoutMs}ms，共轮询 $attempt 次，仍未找到 $templateFileName，最后一次最高置信度=${"%.2f".format(lastScore)} (阈值=$threshold)")
        return false
    }

    
    /**
     * 从指定位置按偏移量滑动（传入起始点 + 滑动距离）
     * 
     * 比 swipe() 更直观：只需告诉从哪开始、滑多远。
     * 
     * @param x 起始点 X 坐标
     * @param y 起始点 Y 坐标
     * @param deltaX X 方向滑动距离（正=右滑，负=左滑）
     * @param deltaY Y 方向滑动距离（正=下滑，负=上滑）
     * @param duration 滑动持续时间（毫秒），默认 500ms
     * 
     * 示例：
     * ```kotlin
     * // 从屏幕中间向上滑 400 像素（翻页）
     * swipeBy(360, 640, 0, -400)
     * 
     * // 从右下角向左滑 300 像素
     * swipeBy(700, 1100, -300, 0)
     * ```
     */
    protected fun swipeBy(
        x: Int,
        y: Int,
        deltaX: Int,
        deltaY: Int,
        duration: Long = 500
    ): Boolean {
        return service.swipe(x, y, x + deltaX, y + deltaY, duration)
    }
    
    /**
     * 从 assets 目录加载模板图片
     * 
     * assets 目录位于 app/src/main/assets/，
     * 所有模板图片（如 templates/run_game.png）都放在这里。
     * 
     * @param fileName 相对于 assets 的文件路径，如 "templates/run_game.png"
     * @return Bitmap 或 null（文件不存在或读取失败）
     */
    private fun loadTemplate(fileName: String): Bitmap? {
        return try {
            val inputStream = service.assets.open(fileName)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (bitmap == null) {
                Log.e(TAG, "loadTemplate: ❌ 解码失败 → $fileName")
            }
            bitmap
        } catch (e: Exception) {
            Log.e(TAG, "loadTemplate: ❌ 加载失败 → $fileName: ${e.message}")
            null
        }
    }
    
    // ==================== 截图保存 ====================
    
    /**
     * 截图并保存到本地存储
     * 
     * 保存路径：/storage/emulated/0/Download/gameauto/{caller}_{name}_{timestamp}.png
     * 
     * 使用方式：
     *   saveScreenshot("login_debug")                    // 保存，默认 caller = 当前页面 TAG
     *   saveScreenshot("login_debug", saveToLocal = false) // 不保存（生产环境关闭调试）
     *   saveScreenshot("step1", caller = "LoginPage")    // 自定义 caller
     * 
     * @param name 文件名标识，如 "login_debug"、"step1"
     * @param saveToLocal 是否保存到本地，false 时跳过（用于生产环境关闭调试截图）
     * @param caller 调用来源标识，默认使用当前页面的 TAG
     * @return true 表示保存成功
     */
    protected fun saveScreenshot(
        name: String,
        saveToLocal: Boolean = true,
        caller: String = TAG
    ): Boolean {
        val bitmap = service.captureScreen() ?: return false
        return service.saveScreenshotToLocal(bitmap, name, saveToLocal, caller)
    }

    /**
     * 通过图像识别定位输入框，点击后使用 ADB 输入文本
     *
     * @param inputTemplate 输入框模板文件名
     * @param text 要输入的文字
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值
     * @return 是否成功
     */
    protected suspend fun inputByImageTemplate(
        inputTemplate: String,
        text: String,
        region: ImageUtils.Region? = null,
        threshold: Float = 0.8f
    ): Boolean {
        Log.d(TAG, "inputByImageTemplate: 查找输入框模板 $inputTemplate")

        // 1. 通过图像识别找到输入框位置
        val point = findImageOld(
            templateFileName = inputTemplate,
            region = region,
            threshold = threshold
        )

        if (point == null) {
            Log.w(TAG, "inputByImageTemplate: ❌ 未找到输入框")
            return false
        }

        Log.d(TAG, "inputByImageTemplate: ✅ 找到输入框 → (${point.x}, ${point.y})")

        // 2. 点击输入框（获取焦点）
        tap(point.x, point.y)
        delay(300)

        // 3. 通过 ADB 命令输入文本
        return inputByAdb(text)
    }

    /**
     * 通过 ADB 命令输入文字
     */
    protected fun inputByAdb(text: String): Boolean {
        return try {
            val escaped = text.replace(" ", "%s")
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "input text \"$escaped\""))
            process.waitFor()
            process.exitValue() == 0
        } catch (e: Exception) {
            Log.e(TAG, "ADB 输入失败: ${e.message}")
            false
        }
    }



    /**
     * 通过特征匹配点击（使用 ORB 特征，对背景变化更鲁棒）
     *
     * 使用 ORB 特征匹配代替逐像素灰度匹配。
     * 适用于：
     * - 背景颜色变化（如不同页面、不同主题）
     * - 亮度变化（如白天/夜晚模式）
     * - 轻微的缩放变化
     *
     * 注意：方法名保持不变，内部实现升级为 ORB 特征匹配，
     * 所有调用方无需修改代码。
     *
     * 使用示例：
     * ```kotlin
     * // 全屏特征匹配点击
     * ImageUtilsOpencv("templates/btn_confirm.png")
     *
     * // 指定区域特征匹配点击
     * ImageUtilsOpencv("templates/btn_confirm.png", ImageUtils.Region(200, 800, 350, 300))
     * ```
     *
     * @param templateFileName 模板文件名
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值（0.0 ~ 1.0），建议 0.4-0.6
     * @return true = 找到并点击成功
     */
    protected suspend fun ImageUtilsOld(
        templateFileName: String,
        region: ImageUtils.Region? = null,
        threshold: Float = 0.5f  // ORB 特征匹配建议使用较低阈值
    ): Boolean {
        // 第1步：截图
        val screenshot = service.captureScreen() ?: run {
            Log.w(TAG, "ImageUtils: ❌ 截图失败")
            return false
        }

        // 第2步：加载模板图片
        val template = loadTemplate(templateFileName) ?: run {
            screenshot.recycle()
            return false
        }

        try {
            // 第3步：执行 ORB 特征匹配（对背景变化更鲁棒）
            val searchMode = if (region != null) "区域搜索(${region.x},${region.y},${region.width}x${region.height})" else "全图搜索"
            Log.d(TAG, "ImageUtils: [ORB特征匹配] $searchMode → $templateFileName, 阈值=$threshold")

            // 使用 ORB 特征匹配
            val (point, score) = ImageUtils.findTemplateOrbInRegionWithScore(
                screenshot, template, region, threshold
            )

            // 如果 ORB 匹配失败，自动降级到灰度匹配
            if (point == null) {
                Log.d(TAG, ": ORB匹配失败，降级到灰度匹配")
                val (grayResult, grayScore) = ImageUtils.findTemplateGrayscaleInRegionWithScore(
                    screenshot, template, region, threshold
                )
                if (grayResult != null) {
                    Log.d(TAG, "clickByImageGrayscale: ✅ 灰度匹配成功 → 坐标(${grayResult.x}, ${grayResult.y}), 置信度=${"%.2f".format(grayScore)}")
                    val clicked = tap(grayResult.x, grayResult.y)
                    if (clicked) {
                        Log.d(TAG, "clickByImageGrayscale: ✅ 已点击 ($templateFileName) → (${grayResult.x}, ${grayResult.y})")
                    } else {
                        Log.w(TAG, "clickByImageGrayscale: ⚠️ 找到但点击失败 ($templateFileName)")
                    }
                    return clicked
                }
                Log.w(TAG, "clickByImageGrayscale: ❌ 灰度匹配也失败，最高置信度=${"%.2f".format(grayScore)}")
                return false
            }

            // 第4步：返回结果
            Log.d(TAG, "clickByImageGrayscale: ✅ ORB匹配成功 → 坐标(${point.x}, ${point.y}), 置信度=${"%.2f".format(score)}")
            val clicked = tap(point.x, point.y)
            if (clicked) {
                Log.d(TAG, "clickByImageGrayscale: ✅ 已点击 ($templateFileName) → (${point.x}, ${point.y})")
            } else {
                Log.w(TAG, "clickByImageGrayscale: ⚠️ 找到但点击失败 ($templateFileName)")
            }
            return clicked

        } finally {
            screenshot.recycle()
            template.recycle()
        }
    }




    // ==================== OpenCV 图像识别方法（更精确） ====================
    // 轮询识别
    suspend fun waitForImageOpencv(
        templateFileName: String,
        region: ImageUtilsOpencv.Region? = null,
        threshold: Float = 0.8f,
        timeoutMs: Long = 5000,
        intervalMs: Long = 500
    ): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            if (hasImageOpencv(templateFileName, region, threshold)) {
                return true
            }
            delay(intervalMs)
        }
        return false
    }

    // ==================== 检查 OpenCV 可用性 ====================
    /**
     * 检查 OpenCV 是否可用（仅返回开关状态，不触发 Native 调用）
     */
    // ---------- 检查 OpenCV 可用性（仅返回开关） ----------
    private fun isOpenCvAvailable(): Boolean = openCvEnabled

    // ---------- OpenCV 方法（带开关保护） ----------
    /**
     * 使用 OpenCV 检测图片是否存在（仅校验，不点击）
     *
     * @param templateFileName 模板文件名（assets 中的路径）
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值
     * @param timeoutMs 超时时间（毫秒），默认 0 表示只检测一次（不轮询）
     * @param intervalMs 轮询间隔（毫秒），默认 300ms
     * @return true 表示图片存在
     */
    protected suspend fun hasImageOpencv(
        templateFileName: String,
        region: ImageUtilsOpencv.Region? = null,
        threshold: Float = 0.8f,
        timeoutMs: Long = 0L,
        intervalMs: Long = 300
    ): Boolean {
        if (!isOpenCvAvailable()) {
            Log.w(TAG, "OpenCV 不可用，hasImageOpencv 返回 false")
            return false
        }

        val startTime = System.currentTimeMillis()
        var attempt = 0
        val shouldRetry = timeoutMs > 0

        while (true) {
            attempt++
            val screenshot = captureScreen()
            if (screenshot == null) {
                Log.w(TAG, "hasImageOpencv: 截图失败 (尝试 $attempt)")
                if (!shouldRetry || System.currentTimeMillis() - startTime >= timeoutMs) break
                delay(intervalMs)
                continue
            }

            val template = loadTemplate(templateFileName)
            if (template == null) {
                screenshot.recycle()
                Log.w(TAG, "hasImageOpencv: 模板加载失败 $templateFileName (尝试 $attempt)")
                if (!shouldRetry || System.currentTimeMillis() - startTime >= timeoutMs) break
                delay(intervalMs)
                continue
            }

            try {
                val match = ImageUtilsOpencv.findTemplate(screenshot, template, region, threshold)
                screenshot.recycle()
                template.recycle()

                if (match != null) {
                    Log.d(TAG, "hasImageOpencv: ✅ 找到图片 $templateFileName, 置信度=${"%.2f".format(match.score)} (尝试 $attempt)")
                    return true
                } else {
                    Log.d(TAG, "hasImageOpencv: ❌ 未找到图片 $templateFileName (尝试 $attempt)")
                    if (!shouldRetry || System.currentTimeMillis() - startTime >= timeoutMs) break
                    delay(intervalMs)
                }
            } catch (e: Exception) {
                screenshot.recycle()
                template.recycle()
                Log.e(TAG, "hasImageOpencv: 匹配异常", e)
                if (!shouldRetry || System.currentTimeMillis() - startTime >= timeoutMs) break
                delay(intervalMs)
            }
        }

        Log.d(TAG, "hasImageOpencv: ❌ 超时未找到图片 $templateFileName (超时 ${timeoutMs}ms, 尝试 $attempt 次)")
        return false
    }


    protected suspend fun clickImageOpencv(
        templateFileName: String,
        region: ImageUtilsOpencv.Region? = null,
        threshold: Float = 0.8f,
        timeoutMs: Long = 5000,
        intervalMs: Long = 500,
        stabilityFrames: Int = 3,              // 需要连续稳定的帧数
        stabilityTolerance: Int = 5            // 坐标波动容差（像素）
    ): Boolean {
        if (!isOpenCvAvailable()) {
            Log.w(TAG, "OpenCV 不可用，clickImageOpencv 返回 false")
            return false
        }

        val startTime = System.currentTimeMillis()
        var attempt = 0
        var lastScore = 0f

        // ===== 稳定检测相关变量 =====
        var stableMatch: ImageUtilsOpencv.MatchResult? = null
        var stableCount = 0
        var lastMatch: ImageUtilsOpencv.MatchResult? = null

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            attempt++
            val screenshot = captureScreen()
            if (screenshot == null) {
                delay(intervalMs)
                continue
            }
            val template = loadTemplate(templateFileName)
            if (template == null) {
                screenshot.recycle()
                delay(intervalMs)
                continue
            }

            try {
                val match = ImageUtilsOpencv.findTemplate(screenshot, template, region, threshold)
                lastScore = match?.score ?: 0f

                if (match != null) {
                    // ===== 坐标稳定检测 =====
                    if (lastMatch != null) {
                        val dx = abs(match.x - lastMatch.x)
                        val dy = abs(match.y - lastMatch.y)

                        if (dx <= stabilityTolerance && dy <= stabilityTolerance) {
                            // 坐标稳定，累加计数
                            stableCount++
                            Log.d(TAG, "clickImageOpencv: 第 $attempt 次匹配，坐标稳定 ($stableCount/$stabilityFrames) → (${match.x}, ${match.y}), 置信度=${"%.2f".format(match.score)}")

                            if (stableCount >= stabilityFrames) {
                                // ✅ 连续稳定达到要求，执行点击
                                stableMatch = match
                                Log.d(TAG, "clickImageOpencv: ✅ 坐标已稳定，执行点击 ($templateFileName)")

                                val clicked = tap(match.x, match.y)
                                if (clicked) {
                                    Log.d(TAG, "clickImageOpencv: ✅ 点击成功 ($templateFileName) → (${match.x}, ${match.y}), 置信度=${"%.2f".format(match.score)}")
                                } else {
                                    Log.w(TAG, "clickImageOpencv: ⚠️ 找到但点击失败 ($templateFileName)")
                                }
                                return clicked
                            }
                        } else {
                            // 坐标发生抖动，重置计数
                            stableCount = 0
                            Log.d(TAG, "clickImageOpencv: 坐标抖动 (dx=$dx, dy=$dy)，重置稳定计数")
                        }
                    } else {
                        // 第一次匹配到，初始化
                        stableCount = 1
                        Log.d(TAG, "clickImageOpencv: 首次匹配到元素 → (${match.x}, ${match.y})")
                    }

                    lastMatch = match
                } else {
                    // 匹配失败，重置稳定状态
                    lastMatch = null
                    stableCount = 0
                    Log.d(TAG, "clickImageOpencv: ❌ 第 $attempt 次匹配失败，当前最高置信度=${"%.2f".format(lastScore)}")
                }
            } finally {
                screenshot.recycle()
                template.recycle()
            }
            delay(intervalMs)
        }

        // ===== 超时处理：如果有最后一次匹配记录，尝试点击 =====
        if (lastMatch != null && stableCount > 0) {
            Log.w(TAG, "clickImageOpencv: ⚠️ 超时但元素存在（稳定计数=$stableCount），使用最后一次匹配位置点击")
            val clicked = tap(lastMatch.x, lastMatch.y)
            if (clicked) {
                Log.d(TAG, "clickImageOpencv: ✅ 降级点击成功 ($templateFileName)")
            } else {
                Log.w(TAG, "clickImageOpencv: ⚠️ 降级点击失败 ($templateFileName)")
            }
            return clicked
        }

        Log.w(TAG, "clickImageOpencv: ❌ 超时 ${timeoutMs}ms，共轮询 $attempt 次，仍未找到 $templateFileName")
        return false
    }




    // ==================== OCR 文字识别 ====================

    // 在 BasePage.kt 中添加
    protected suspend fun waitForTextOpencv(
        targetText: String,
        region: ImageUtilsOpencv.Region? = null,
        timeoutMs: Long = 3000,
        intervalMs: Long = 500
    ): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeoutMs) {
            val screenshot = captureScreen() ?: continue
            val targetBitmap = if (region != null) {
                try {
                    Bitmap.createBitmap(screenshot, region.x, region.y, region.width, region.height)
                } catch (e: Exception) {
                    screenshot.recycle()
                    continue
                }
            } else {
                screenshot
            }
            val text = OcrHelper.recognizeText(targetBitmap)
            Log.d(TAG, "🔍 OCR 识别结果: '$text'")  // 打印完整识别文本
            if (targetBitmap != screenshot) targetBitmap.recycle()
            screenshot.recycle()

            if (text.contains(targetText, ignoreCase = true)) {
                Log.d(TAG, "✅ 检测到文字: '$targetText'")
                return true
            }
            delay(intervalMs)
        }
        Log.w(TAG, "⏰ 等待文字 '$targetText' 超时")
        return false
    }



    protected suspend fun recognizeTextFromRegion(
        region: ImageUtilsOpencv.Region? = null
    ): String {
        val screenshot = captureScreen() ?: return ""
        val targetBitmap = if (region != null) {
            try {
                Bitmap.createBitmap(screenshot, region.x, region.y, region.width, region.height)
            } catch (e: Exception) {
                screenshot.recycle()
                return ""
            }
        } else {
            screenshot
        }
        screenshot.recycle()

        // ========== 新增：图像预处理 ==========
        val preprocessed = preprocessForOcr(targetBitmap)
        // =====================================

        val text = OcrHelper.recognizeText(preprocessed)
        preprocessed.recycle()  // 如果是新 Bitmap，记得回收
        return text
    }

    /**
     * OCR 图像预处理：灰度化 + 自适应二值化 + 降噪
     */
    private fun preprocessForOcr(bitmap: Bitmap): Bitmap {
        val mat = Mat()
        Utils.bitmapToMat(bitmap, mat)

        // 1. 灰度化
        val gray = Mat()
        Imgproc.cvtColor(mat, gray, Imgproc.COLOR_RGBA2GRAY)

        // 2. 🔥 灰度反转（白色数字变黑，背景变白）
        val inverted = Mat()
        Core.bitwise_not(gray, inverted)

        // 3. 自适应二值化
        val binary = Mat()
        Imgproc.adaptiveThreshold(
            inverted, binary,
            255.0,
            Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
            Imgproc.THRESH_BINARY,
            15,    // 块大小
            5.0    // 常量
        )

        // 4. 降噪
        val denoised = Mat()
        Imgproc.medianBlur(binary, denoised, 3)

        val resultBitmap = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(denoised, resultBitmap)

        mat.release()
        gray.release()
        inverted.release()
        binary.release()
        denoised.release()

        return resultBitmap
    }


    /**
     * 进入滑动到底部
     */
    suspend fun gobottom(): Boolean {
        swipeBy(x = 360, y = 1080, deltaX = 1, deltaY = -800, duration = 600)
        delay(1000)
        return true
    }


    /**
     * 进入滑动到底部
     */
    suspend fun gotop(): Boolean {
        swipeBy(x = 360, y = 208, deltaX = 5, deltaY = 800, duration = 300)
        delay(1000)
        return true
    }

    /**
     * 点击获得奖励弹窗
     */
    suspend fun goAcquire(): Boolean {
        Log.d(TAG, "获得奖励弹窗操作")
        delay(500)
        // 点击祭祀入口
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_ACQUIRE,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 获得奖励弹窗 成功")
            delay(1000)
        }

        Log.w(TAG, "获得奖励弹窗 失败")
        return false
    }


    /**
     * 点击礼包
     */
    suspend fun getGift(): Boolean {
        Log.d(ActivityPage.TAG, "点击礼包")

        // 点击礼包
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_GIFT,
            region = null,
            threshold = 0.7f
        )
        if (clicked) {
            Log.d(ActivityPage.TAG, "✅ 点击礼包 成功")
            delay(1000)
            return true
        }
        Log.d(ActivityPage.TAG, "❌ 点击礼包 失败")
        return false
    }


    /**
     * 免费购买
     */
    suspend fun getFree(): Boolean {
        Log.d(ActivityPage.TAG, "免费购买")

        // 点击礼包
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_FREE,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(ActivityPage.TAG, "✅ 免费购买 成功")
            delay(1000)
            return true
        }
        Log.d(ActivityPage.TAG, "❌ 免费购买 失败")
        return false
    }

    /**
     * 元宝购买
     */
    suspend fun getSycee(): Boolean {
        Log.d(ActivityPage.TAG, "元宝购买")

        // 点击礼包
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SYCEE,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(ActivityPage.TAG, "✅ 元宝购买 成功")
            delay(1000)
            return true
        }
        Log.d(ActivityPage.TAG, "❌ 免费购买 失败")
        return false
    }




    // BasePage.kt
    /**
     * 获取模板图片在屏幕上的位置（不点击）
     * @param templateFileName 模板文件名
     * @param region 搜索区域（null 表示全图）
     * @param threshold 匹配阈值
     * @return 匹配位置的中心点，未找到返回 null
     */
    protected suspend fun getTemplateLocation(
        templateFileName: String,
        region: ImageUtilsOpencv.Region? = null,
        threshold: Float = 0.8f
    ): android.graphics.Point? {
        val screenshot = captureScreen() ?: return null
        val template = loadTemplate(templateFileName) ?: run { screenshot.recycle(); return null }

        try {
            val match = ImageUtilsOpencv.findTemplate(screenshot, template, region, threshold)
            return if (match != null) {
                android.graphics.Point(match.x, match.y)
            } else {
                null
            }
        } finally {
            screenshot.recycle()
            template.recycle()
        }
    }


    /**
     * 在截图中查找模板，返回 Y 坐标在目标 Y 容差范围内的匹配结果
     * @param templateFileName 模板文件名
     * @param targetY 目标 Y 坐标
     * @param region 搜索区域（null 表示全图）
     * @param threshold 匹配阈值
     * @param yTolerance Y 坐标容差（像素）
     * @return 匹配位置，未找到返回 null
     */
    protected suspend fun findTemplateByY(
        templateFileName: String,
        targetY: Int,
        region: ImageUtilsOpencv.Region? = null,
        threshold: Float = 0.8f,
        yTolerance: Int = 10
    ): android.graphics.Point? {
        val screenshot = captureScreen() ?: return null
        val template = loadTemplate(templateFileName) ?: run { screenshot.recycle(); return null }

        try {
            // 先进行一次普通匹配
            val match = ImageUtilsOpencv.findTemplate(screenshot, template, region, threshold)
            if (match == null) {
                Log.d(TAG, "未找到模板: $templateFileName")
                return null
            }

            val yDiff = abs(match.y - targetY)
            if (yDiff <= yTolerance) {
                Log.d(TAG, "✅ Y 坐标匹配成功: ${match.y}，目标 Y: $targetY，差值: $yDiff (≤ $yTolerance)")
                return android.graphics.Point(match.x, match.y)
            } else {
                Log.d(TAG, "⚠️ Y 坐标不匹配: ${match.y}，目标 Y: $targetY，差值: $yDiff (> $yTolerance)")
                return null
            }
        } finally {
            screenshot.recycle()
            template.recycle()
        }
    }

    /**
     * 识别参考模板获取目标 Y 坐标，然后识别目标模板并点击 Y 坐标最接近的位置
     * @param refTemplateFileName 参考模板（用于获取目标 Y 坐标）
     * @param targetTemplateFileName 目标模板（要点击的按钮）
     * @param region 搜索区域
     * @param threshold 匹配阈值
     * @param offsetX X 方向偏移量（正数向右，负数向左）
     * @param yTolerance Y 坐标容差（像素），默认 10 像素
     * @param timeoutMs 超时时间
     * @param intervalMs 轮询间隔
     * @return 是否点击成功
     */
    protected suspend fun clickImageOpencvByY(
        refTemplateFileName: String,       // 参考模板（用于取 Y 坐标）
        targetTemplateFileName: String,     // 目标模板（要点击的按钮）
        region: ImageUtilsOpencv.Region? = null,
        threshold: Float = 0.8f,
        offsetX: Int = 350,
        yTolerance: Int = 10,              // Y 坐标容差，默认 10 像素
        timeoutMs: Long = 3000,
        intervalMs: Long = 300
    ): Boolean {
        val startTime = System.currentTimeMillis()

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            // 1. 获取参考模板的位置（用于确定 Y 坐标）
            val refPoint = getTemplateLocation(refTemplateFileName, region, threshold)
            if (refPoint == null) {
                Log.d(TAG, "未找到参考模板: $refTemplateFileName，等待重试...")
                delay(intervalMs)
                continue
            }

            val targetY = refPoint.y
            Log.d(TAG, "参考模板 Y 坐标: $targetY")

            // 2. 查找目标模板，匹配 Y 坐标在容差范围内的候选
            val targetPoint = findTemplateByY(
                templateFileName = targetTemplateFileName,
                targetY = targetY,
                region = region,
                threshold = threshold,
                yTolerance = yTolerance   // 传递容差参数
            )

            if (targetPoint != null) {
                // 3. 计算最终点击位置
                val finalX = (targetPoint.x + offsetX).coerceIn(0, service.resources.displayMetrics.widthPixels - 1)
                val finalY = targetPoint.y.coerceIn(0, service.resources.displayMetrics.heightPixels - 1)

                Log.d(TAG, "点击目标位置: ($finalX, $finalY)，偏移量: $offsetX")
                val clicked = tap(finalX, finalY)
                if (clicked) {
                    Log.d(TAG, "✅ 点击成功")
                    return true
                }
            } else {
                Log.d(TAG, "未找到目标模板或 Y 坐标不在容差范围内，等待重试...")
            }

            delay(intervalMs)
        }

        Log.w(TAG, "⏰ 超时：未能找到匹配的目标按钮")
        return false
    }


    /**
     * 识别模板，获取其位置，然后偏移点击
     * @param templateFileName 模板文件名
     * @param region 搜索区域
     * @param threshold 匹配阈值
     * @param offsetX X 方向偏移量（正数向右，负数向左）
     * @param timeoutMs 超时时间
     * @param intervalMs 轮询间隔
     * @return 是否点击成功
     */
    protected suspend fun clickByTemplateOffset(
        templateFileName: String,
        region: ImageUtilsOpencv.Region? = null,
        threshold: Float = 0.8f,
        offsetX: Int = 350,
        timeoutMs: Long = 1000,
        intervalMs: Long = 300
    ): Boolean {
        val startTime = System.currentTimeMillis()

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            // 直接获取模板位置
            val point = getTemplateLocation(templateFileName, region, threshold)

            if (point != null) {
                Log.d(TAG, "✅ 识别到模板: $templateFileName, 位置: (${point.x}, ${point.y})")

                // 计算点击位置（偏移）
                val finalX = (point.x + offsetX).coerceIn(0, service.resources.displayMetrics.widthPixels - 1)
                val finalY = point.y.coerceIn(0, service.resources.displayMetrics.heightPixels - 1)

                Log.d(TAG, "点击目标位置: ($finalX, $finalY)，偏移量: $offsetX")
                val clicked = tap(finalX, finalY)
                if (clicked) {
                    Log.d(TAG, "✅ 点击成功")
                    return true
                } else {
                    Log.w(TAG, "点击失败，等待重试...")
                }
            } else {
                Log.d(TAG, "未识别到模板: $templateFileName，等待重试...")
            }

            delay(intervalMs)
        }

        Log.w(TAG, "⏰ 超时：未能识别到模板或点击失败")
        return false
    }


}