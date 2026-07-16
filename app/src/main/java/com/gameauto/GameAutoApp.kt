package com.gameauto

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.gameauto.utils.LogManager
import java.io.File

/**
 * 应用入口类
 * 初始化应用全局配置
 */
class GameAutoApp : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // 设置全局应用实例
        instance = this
        
        // 创建通知渠道（Android 8.0+）
        createNotificationChannels()
        
        // 初始化配置管理器
        ConfigManager.init(this)
        
        // 初始化日志管理器
        val logDir = File(filesDir, "logs")
        LogManager.init(logDir)
        LogManager.info("应用启动")
    }
    
    /**
     * 创建通知渠道
     */
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)
            
            // 运行状态通知渠道
            val runningChannel = NotificationChannel(
                "running",
                "运行状态",
                NotificationManager.IMPORTANCE_LOW
            )
            runningChannel.description = "脚本运行状态通知"
            notificationManager.createNotificationChannel(runningChannel)
            
            // 完成通知渠道
            val completeChannel = NotificationChannel(
                "complete",
                "完成通知",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            completeChannel.description = "任务完成通知"
            notificationManager.createNotificationChannel(completeChannel)
            
            // 错误通知渠道
            val errorChannel = NotificationChannel(
                "error",
                "错误通知",
                NotificationManager.IMPORTANCE_HIGH
            )
            errorChannel.description = "任务执行错误通知"
            notificationManager.createNotificationChannel(errorChannel)
        }
    }
    
    companion object {
        lateinit var instance: GameAutoApp
            private set
    }
}