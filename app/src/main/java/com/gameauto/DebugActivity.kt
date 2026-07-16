package com.gameauto

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.RectF
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.gameauto.service.GameAccessibilityService
import com.gameauto.service.ScreenCaptureService
import com.gameauto.utils.ImageUtils
import com.gameauto.view.SelectionView
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * 调试工具界面
 * 用于截取模板图片、调试点击坐标、测试图像识别
 */
class DebugActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "DebugActivity"
        private const val REQUEST_STORAGE_PERMISSION = 1001
    }

    private lateinit var screenshotButton: Button
    private lateinit var screenshotView: ImageView
    private lateinit var selectionView: SelectionView
    private lateinit var filenameInput: EditText
    private lateinit var saveSelectionButton: Button
    private lateinit var clearSelectionButton: Button
    private lateinit var selectionInfoText: TextView
    private lateinit var coordsInputX: EditText
    private lateinit var coordsInputY: EditText
    private lateinit var coordsPercentInputX: EditText
    private lateinit var coordsPercentInputY: EditText
    private lateinit var clickButton: Button
    private lateinit var clickPercentButton: Button
    private lateinit var templateSpinner: Spinner
    private lateinit var matchButton: Button
    private lateinit var matchResultText: TextView
    private lateinit var logTextView: TextView
    private lateinit var clearLogButton: Button

    private var lastScreenshot: Bitmap? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // 模板图片列表
    private val templateFiles = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_debug)

        initViews()
        checkPermissions()
        loadTemplateFiles()
    }

    private fun initViews() {
        screenshotButton = findViewById(R.id.btn_screenshot)
        screenshotView = findViewById(R.id.iv_screenshot)
        selectionView = findViewById(R.id.selection_view)
        filenameInput = findViewById(R.id.et_filename)
        saveSelectionButton = findViewById(R.id.btn_save_selection)
        clearSelectionButton = findViewById(R.id.btn_clear_selection)
        selectionInfoText = findViewById(R.id.tv_selection_info)
        coordsInputX = findViewById(R.id.et_coords_x)
        coordsInputY = findViewById(R.id.et_coords_y)
        coordsPercentInputX = findViewById(R.id.et_coords_percent_x)
        coordsPercentInputY = findViewById(R.id.et_coords_y_percent)
        clickButton = findViewById(R.id.btn_click_coords)
        clickPercentButton = findViewById(R.id.btn_click_percent)
        templateSpinner = findViewById(R.id.spinner_template)
        matchButton = findViewById(R.id.btn_match_template)
        matchResultText = findViewById(R.id.tv_match_result)
        logTextView = findViewById(R.id.tv_log)
        clearLogButton = findViewById(R.id.btn_clear_log)

        // 截图按钮
        screenshotButton.setOnClickListener {
            takeScreenshot()
        }

        // 选区变化回调
        selectionView.onSelectionChanged = { rect ->
            updateSelectionInfo(rect)
        }

        // 保存选中区域按钮
        saveSelectionButton.setOnClickListener {
            saveSelectedRegion()
        }

        // 清除选区按钮
        clearSelectionButton.setOnClickListener {
            selectionView.clearSelection()
            selectionInfoText.text = "提示：截图后在预览图上拖动选择区域"
        }

        // 坐标点击按钮
        clickButton.setOnClickListener {
            val x = coordsInputX.text.toString().toIntOrNull()
            val y = coordsInputY.text.toString().toIntOrNull()
            if (x != null && y != null) {
                clickAt(x, y)
            } else {
                appendLog("请输入有效坐标")
            }
        }

        // 百分比点击按钮
        clickPercentButton.setOnClickListener {
            val percentX = coordsPercentInputX.text.toString().toFloatOrNull()
            val percentY = coordsPercentInputY.text.toString().toFloatOrNull()
            if (percentX != null && percentY != null) {
                clickAtPercent(percentX, percentY)
            } else {
                appendLog("请输入有效百分比（0.0-1.0）")
            }
        }

        // 模板匹配按钮
        matchButton.setOnClickListener {
            val templateName = templateSpinner.selectedItem as? String
            if (templateName != null && lastScreenshot != null) {
                matchTemplate(templateName)
            } else {
                appendLog("请先截图或选择模板")
            }
        }

        // 清空日志按钮
        clearLogButton.setOnClickListener {
            logTextView.text = ""
        }
    }

    private fun checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                REQUEST_STORAGE_PERMISSION
            )
        }
    }

    private fun takeScreenshot() {
        if (!GameAccessibilityService.isConnected()) {
            appendLog("无障碍服务未连接")
            return
        }

        appendLog("开始截图...")
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                GameAccessibilityService.getInstance()?.captureScreen()
            }
            if (bitmap != null) {
                lastScreenshot = bitmap
                screenshotView.setImageBitmap(bitmap)
                selectionView.setImageSize(bitmap.width.toFloat(), bitmap.height.toFloat())
                selectionView.clearSelection()
                appendLog("截图成功：${bitmap.width}x${bitmap.height}")
            } else {
                appendLog("截图失败")
            }
        }
    }

    /**
     * 更新选区信息显示
     */
    private fun updateSelectionInfo(rect: RectF) {
        if (selectionView.hasSelection && lastScreenshot != null) {
            val bitmap = lastScreenshot!!
            val percent = selectionView.selectionPercent
            
            // 计算实际像素尺寸
            val realWidth = (percent.width() * bitmap.width).toInt()
            val realHeight = (percent.height() * bitmap.height).toInt()
            
            selectionInfoText.text = "选区尺寸：$realWidth x $realHeight 像素"
        } else {
            selectionInfoText.text = "提示：截图后在预览图上拖动选择区域"
        }
    }

    /**
     * 保存选中的区域
     */
    private fun saveSelectedRegion() {
        val bitmap = lastScreenshot
        if (bitmap == null) {
            appendLog("请先截图")
            return
        }

        if (!selectionView.hasSelection) {
            appendLog("请先在预览图上选择区域")
            return
        }

        // 获取选区比例
        val percent = selectionView.selectionPercent
        
        // 计算实际像素坐标
        val left = (percent.left * bitmap.width).toInt()
        val top = (percent.top * bitmap.height).toInt()
        val right = (percent.right * bitmap.width).toInt()
        val bottom = (percent.bottom * bitmap.height).toInt()
        
        // 确保坐标有效
        val safeLeft = maxOf(0, minOf(left, bitmap.width - 1))
        val safeTop = maxOf(0, minOf(top, bitmap.height - 1))
        val safeRight = maxOf(safeLeft + 1, minOf(right, bitmap.width))
        val safeBottom = maxOf(safeTop + 1, minOf(bottom, bitmap.height))
        
        val width = safeRight - safeLeft
        val height = safeBottom - safeTop
        
        appendLog("裁剪区域：($safeLeft, $safeTop) 到 ($safeRight, $safeBottom)，尺寸：$width x $height")

        try {
            // 裁剪图片
            val croppedBitmap = Bitmap.createBitmap(bitmap, safeLeft, safeTop, width, height)
            
            // 获取文件名
            val filename = filenameInput.text.toString().trim()
            val finalFilename = if (filename.isNotEmpty()) {
                "$filename.png"
            } else {
                val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                "template_${dateFormat.format(Date())}.png"
            }
            
            // 保存裁剪后的图片
            saveBitmap(croppedBitmap, finalFilename)
            
            // 提示用户
            appendLog("已保存：$finalFilename")
            appendLog("尺寸：${croppedBitmap.width} x ${croppedBitmap.height}")
            
            // 刷新模板列表
            loadTemplateFiles()
            
            // 清除选区
            selectionView.clearSelection()
            
        } catch (e: Exception) {
            appendLog("裁剪失败：${e.message}")
            Log.e(TAG, "裁剪图片失败", e)
        }
    }

    /**
     * 保存 Bitmap 到文件
     */
    private fun saveBitmap(bitmap: Bitmap, filename: String) {
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "templates")
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, filename)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun clickAt(x: Int, y: Int) {
        if (!GameAccessibilityService.isConnected()) {
            appendLog("无障碍服务未连接")
            return
        }

        scope.launch {
            GameAccessibilityService.getInstance()?.clickAt(x, y)
            appendLog("点击坐标：($x, $y)")
        }
    }

    private fun clickAtPercent(percentX: Float, percentY: Float) {
        if (!GameAccessibilityService.isConnected()) {
            appendLog("无障碍服务未连接")
            return
        }

        scope.launch {
            GameAccessibilityService.getInstance()?.clickAtPercent(percentX, percentY)
            appendLog("点击百分比：($percentX, $percentY)")
        }
    }

    private fun loadTemplateFiles() {
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "templates")
        if (!dir.exists()) {
            dir.mkdirs()
            return
        }

        templateFiles.clear()
        dir.listFiles()?.filter { it.extension == "png" }?.forEach {
            templateFiles.add(it.name)
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, templateFiles)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        templateSpinner.adapter = adapter

        appendLog("加载模板：${templateFiles.size} 个")
    }

    private fun matchTemplate(templateName: String) {
        val bitmap = lastScreenshot ?: return

        scope.launch {
            try {
                val templateFile = File(
                    getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "templates/$templateName"
                )

                if (!templateFile.exists()) {
                    appendLog("模板不存在：$templateName")
                    return@launch
                }

                appendLog("开始匹配...")

                // 在后台线程读取模板图片和匹配
                data class MatchData(val matchResult: ImageUtils.MatchResult?, val multiResult: ImageUtils.MatchResult?, val templateWidth: Int, val templateHeight: Int)
                
                val matchData = withContext(Dispatchers.IO) {
                    // 读取模板图片
                    val template = ImageUtils.loadBitmapFromFile(templateFile.absolutePath)
                    if (template == null) {
                        return@withContext MatchData(null, null, 0, 0)
                    }

                    // 尝试匹配
                    val matchResult = ImageUtils.findTemplateSmart(bitmap, template, 0.7f)
                    
                    if (matchResult != null) {
                        MatchData(matchResult, null, template.width, template.height)
                    } else {
                        // 尝试多尺度匹配
                        val multiResult = ImageUtils.findTemplateMultiScale(bitmap, template, 0.6f)
                        MatchData(null, multiResult, template.width, template.height)
                    }
                }

                appendLog("模板尺寸：${matchData.templateWidth}x${matchData.templateHeight}")

                if (matchData.matchResult != null) {
                    matchResultText.text = "匹配成功！\n位置：(${matchData.matchResult.x}, ${matchData.matchResult.y})\n相似度：${matchData.matchResult.score}"
                    appendLog("匹配成功：(${matchData.matchResult.x}, ${matchData.matchResult.y})，相似度：${matchData.matchResult.score}")
                } else if (matchData.multiResult != null) {
                    matchResultText.text = "多尺度匹配成功！\n位置：(${matchData.multiResult.x}, ${matchData.multiResult.y})\n缩放：${matchData.multiResult.scale}\n相似度：${matchData.multiResult.score}"
                    appendLog("多尺度匹配成功：缩放=${matchData.multiResult.scale}")
                } else {
                    matchResultText.text = "未找到匹配"
                    appendLog("未找到匹配")
                    appendLog("多尺度匹配也未找到")
                }

            } catch (e: Exception) {
                appendLog("匹配失败：${e.message}")
                Log.e(TAG, "模板匹配失败", e)
            }
        }
    }

    private fun appendLog(message: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val logMessage = "[$time] $message\n"
        logTextView.append(logMessage)
        Log.d(TAG, message)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}