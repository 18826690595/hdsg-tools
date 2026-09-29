package com.gameauto.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager

/**
 * 截图服务类
 * 
 * 功能：
 * - 通过 MediaProjection API 截取屏幕
 * - 返回 Bitmap 供图像识别使用
 * 
 * 使用方法：
 * 1. 在 MainActivity 中请求权限：requestScreenCapturePermission()
 * 2. 权限回调后创建 ScreenCaptureService
 * 3. 调用 captureScreen() 获取截图
 */
class ScreenCaptureService(private val context: Context) {

    private val TAG = "ScreenCaptureService"
    
    private var mediaProjectionManager: MediaProjectionManager? = null
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    
    private val handler = Handler(Looper.getMainLooper())
    
    private var screenWidth = 0
    private var screenHeight = 0
    private var screenDensity = 0
    
    private var lastBitmap: Bitmap? = null
    private var isCapturing = false

    init {
        initDisplayMetrics()
        mediaProjectionManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    }

    /**
     * 初始化屏幕尺寸信息
     */
    private fun initDisplayMetrics() {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(metrics)
        
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        screenDensity = metrics.densityDpi
        
        Log.d(TAG, "屏幕尺寸: ${screenWidth}x${screenHeight}, 密度: $screenDensity")
    }

    /**
     * 创建 MediaProjection（从权限回调中获取）
     * 
     * @param resultCode 权限请求的 resultCode
     * @param data 权限请求的 Intent data
     */
    fun createMediaProjection(resultCode: Int, data: Intent): Boolean {
        try {
            Log.d(TAG, "开始创建 MediaProjection...")
            
            mediaProjection = mediaProjectionManager?.getMediaProjection(resultCode, data)
            
            if (mediaProjection == null) {
                Log.e(TAG, "MediaProjection 创建失败：返回 null")
                return false
            }
            Log.d(TAG, "MediaProjection 创建成功")
            
            // 检查屏幕尺寸
            if (screenWidth <= 0 || screenHeight <= 0) {
                Log.e(TAG, "屏幕尺寸无效: ${screenWidth}x${screenHeight}")
                return false
            }
            Log.d(TAG, "屏幕尺寸: ${screenWidth}x${screenHeight}")
            
            // 创建 ImageReader
            imageReader = ImageReader.newInstance(
                screenWidth,
                screenHeight,
                PixelFormat.RGBA_8888,
                2  // maxImages
            )
            
            if (imageReader == null) {
                Log.e(TAG, "ImageReader 创建失败")
                return false
            }
            Log.d(TAG, "ImageReader 创建成功")
            
            // 创建 VirtualDisplay
            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "ScreenCapture",
                screenWidth,
                screenHeight,
                screenDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                handler
            )
            
            if (virtualDisplay == null) {
                Log.e(TAG, "VirtualDisplay 创建失败")
                return false
            }
            Log.d(TAG, "VirtualDisplay 创建成功")
            
            Log.d(TAG, "截图服务初始化完成: mediaProjection=${mediaProjection != null}, imageReader=${imageReader != null}, virtualDisplay=${virtualDisplay != null}")
            return true
            
        } catch (e: Exception) {
            Log.e(TAG, "创建 MediaProjection 异常: ${e.message}", e)
            return false
        }
    }

    /**
     * 截取屏幕
     * 
     * @return 截图的 Bitmap，失败返回 null
     */
    fun captureScreen(): Bitmap? {
        if (mediaProjection == null || imageReader == null) {
            Log.e(TAG, "MediaProjection 未初始化，请先请求权限")
            return null
        }
        
        try {
            // 获取最新的 Image
            val image: Image? = imageReader?.acquireLatestImage()
            
            if (image == null) {
                Log.w(TAG, "未获取到 Image")
                // 返回副本！避免多个调用方拿到同一引用，一个 recycle 后其他全炸
                return lastBitmap?.let {
                    if (!it.isRecycled) it.copy(it.config ?: Bitmap.Config.ARGB_8888, false) else null
                }
            }
            
            // 将 Image 转换为 Bitmap
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * screenWidth
            
            // 创建 Bitmap
            val bitmap = Bitmap.createBitmap(
                screenWidth + rowPadding / pixelStride,
                screenHeight,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)
            
            // 裁剪掉多余部分
            val croppedBitmap = Bitmap.createBitmap(
                bitmap,
                0,
                0,
                screenWidth,
                screenHeight
            )
            bitmap.recycle()
            
            image.close()
            
            lastBitmap = croppedBitmap
            Log.d(TAG, "截图成功: ${screenWidth}x${screenHeight}")
            
            return croppedBitmap
            
        } catch (e: Exception) {
            Log.e(TAG, "截图异常: ${e.message}")
            return lastBitmap?.let {
                if (!it.isRecycled) it.copy(it.config ?: Bitmap.Config.ARGB_8888, false) else null
            }
        }
    }

    /**
     * 检查截图服务是否可用
     */
    fun isReady(): Boolean {
        return mediaProjection != null && virtualDisplay != null && imageReader != null
    }

    /**
     * 释放资源
     */
    fun release() {
        virtualDisplay?.release()
        virtualDisplay = null
        
        imageReader?.close()
        imageReader = null
        
        mediaProjection?.stop()
        mediaProjection = null
        
        lastBitmap?.recycle()
        lastBitmap = null
        
        Log.d(TAG, "资源已释放")
    }

    /**
     * 获取屏幕尺寸
     */
    fun getScreenSize(): Pair<Int, Int> {
        return Pair(screenWidth, screenHeight)
    }
}