package com.gameauto.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.gameauto.R

/**
 * 截图前台服务
 * 
 * Android 10+ 要求 MediaProjection 必须在前台服务中使用
 */
class ScreenCaptureForegroundService : Service() {

    /**
     * 截图模式
     */
    enum class Mode { AUTO, MEDIA_PROJECTION, ROOT }

    companion object {
        private const val TAG = "ScreenCaptureService"
        private const val CHANNEL_ID = "screen_capture_channel"
        private const val NOTIFICATION_ID = 1

        // 静态引用，供外部访问
        var instance: ScreenCaptureForegroundService? = null

        // 保存权限信息
        @Volatile
        var savedResultCode: Int = -1
        @Volatile
        var savedData: Intent? = null

        // 当前生效模式
        @Volatile
        private var currentMode: Mode = Mode.AUTO

        /**
         * 设置截图模式（在 initScreenCapture 之前调用）
         */
        fun setMode(mode: Mode) {
            currentMode = mode
            Log.d(TAG, "截图模式设置为: $mode")
        }

        /**
         * 真正的 isReady：
         *   ROOT → 必须有 root 权限
         *   MEDIA_PROJECTION → 必须启动前台服务成功
         *   AUTO → 两者任一即可
         */
        fun isReady(): Boolean {
            val rootReady = RootScreenshot.hasRoot()
            val mpReady = instance?.isReady() == true
            return when (currentMode) {
                Mode.ROOT -> rootReady
                Mode.MEDIA_PROJECTION -> mpReady
                Mode.AUTO -> rootReady || mpReady
            }
        }

        /**
         * 截图：优先 Root，降级 MediaProjection
         */
        fun captureScreen(): Bitmap? {
            // 1. 先试 Root（最快，无弹窗）
            if (currentMode == Mode.ROOT || currentMode == Mode.AUTO) {
                RootScreenshot.capture()?.let { return it }
            }
            // 2. 再试 MediaProjection
            val serviceBitmap = instance?.doCaptureScreen()
            if (serviceBitmap != null) return serviceBitmap
            return null
        }

        fun isRootAvailable(): Boolean = RootScreenshot.hasRoot()

        /**
         * 设置权限信息（启动 MediaProjection 模式前调用）
         */
        fun setPermission(resultCode: Int, data: Intent) {
            Log.d(TAG, "setPermission 被调用: resultCode=$resultCode, data=${data != null}")
            savedResultCode = resultCode
            savedData = data
            Log.d(TAG, "setPermission 完成: savedResultCode=$savedResultCode")
        }
    }

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    
    private val handler = Handler(Looper.getMainLooper())
    
    private var screenWidth = 0
    private var screenHeight = 0
    private var screenDensity = 0
    
    private var lastBitmap: Bitmap? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        initDisplayMetrics()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 使用静态变量获取权限信息
        val resultCode = savedResultCode
        val data = savedData
        
        // resultCode = -1 表示 RESULT_OK（授权成功）
        // resultCode = 0 表示 RESULT_CANCELED（授权失败）
        if (data == null) {
            Log.e(TAG, "缺少必要参数: data=null")
            stopSelf()
            return START_NOT_STICKY
        }
        
        Log.d(TAG, "收到权限信息: resultCode=$resultCode (RESULT_OK=-1), data=${data != null}")
        
        // 启动前台服务
        startForeground(NOTIFICATION_ID, createNotification())
        
        // 创建 MediaProjection
        if (!createMediaProjection(resultCode, data)) {
            Log.e(TAG, "MediaProjection 创建失败")
            stopSelf()
        }
        
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        release()
        instance = null
    }

    private fun initDisplayMetrics() {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        screenDensity = metrics.densityDpi
        
        Log.d(TAG, "屏幕尺寸: ${screenWidth}x${screenHeight}, 密度: $screenDensity")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "截图服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "用于截图的后台服务"
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("截图服务运行中")
            .setContentText("正在提供截图功能")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createMediaProjection(resultCode: Int, data: Intent): Boolean {
        try {
            Log.d(TAG, "开始创建 MediaProjection...")
            
            val mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = mediaProjectionManager.getMediaProjection(resultCode, data)
            
            if (mediaProjection == null) {
                Log.e(TAG, "MediaProjection 创建失败：返回 null")
                return false
            }
            Log.d(TAG, "MediaProjection 创建成功")
            
            if (screenWidth <= 0 || screenHeight <= 0) {
                Log.e(TAG, "屏幕尺寸无效: ${screenWidth}x${screenHeight}")
                return false
            }
            
            imageReader = ImageReader.newInstance(
                screenWidth,
                screenHeight,
                PixelFormat.RGBA_8888,
                2
            )
            
            if (imageReader == null) {
                Log.e(TAG, "ImageReader 创建失败")
                return false
            }
            Log.d(TAG, "ImageReader 创建成功")
            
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
            
            Log.d(TAG, "截图服务初始化完成")
            return true
            
        } catch (e: Exception) {
            Log.e(TAG, "创建 MediaProjection 异常: ${e.message}", e)
            return false
        }
    }

    fun isReady(): Boolean {
        return mediaProjection != null && virtualDisplay != null && imageReader != null
    }

    fun doCaptureScreen(): Bitmap? {
        if (mediaProjection == null || imageReader == null) {
            Log.e(TAG, "MediaProjection 未初始化")
            return null
        }
        
        try {
            val image = imageReader?.acquireLatestImage()
            
            if (image == null) {
                Log.w(TAG, "未获取到 Image")
                // 返回副本！避免多个调用方拿到同一引用
                return lastBitmap?.let {
                    if (!it.isRecycled) it.copy(it.config ?: Bitmap.Config.ARGB_8888, false) else null
                }
            }
            
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * screenWidth
            
            val bitmap = Bitmap.createBitmap(
                screenWidth + rowPadding / pixelStride,
                screenHeight,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)
            
            val croppedBitmap = Bitmap.createBitmap(bitmap, 0, 0, screenWidth, screenHeight)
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

    private fun release() {
        virtualDisplay?.release()
        virtualDisplay = null
        
        imageReader?.close()
        imageReader = null
        
        mediaProjection?.stop()
        mediaProjection = null
        
        lastBitmap?.recycle()
        lastBitmap = null
    }
}
