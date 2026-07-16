package com.gameauto.utils

import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.BufferedWriter
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.LinkedBlockingDeque

/**
 * 日志管理工具
 * 
 * 功能：
 * 1. 记录日志到文件
 * 2. 内存中保存最近日志（用于UI显示）
 * 3. 支持日志级别（DEBUG, INFO, WARN, ERROR）
 */
object LogManager {
    
    private const val TAG = "GameAuto"
    private const val MAX_LOG_COUNT = 500  // 内存中最多保存500条日志
    private const val MAX_FILE_SIZE = 1024 * 1024  // 日志文件最大1MB
    
    private val logList = LinkedBlockingDeque<String>(MAX_LOG_COUNT)
    private val dateFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
    private var logFile: File? = null
    private var writer: BufferedWriter? = null
    
    /**
     * 初始化日志管理器
     * @param logDir 日志目录
     */
    fun init(logDir: File) {
        try {
            if (!logDir.exists()) {
                logDir.mkdirs()
            }
            logFile = File(logDir, "gameauto.log")
            writer = BufferedWriter(FileWriter(logFile, true))
        } catch (e: Exception) {
            Log.e(TAG, "初始化日志管理器失败: ${e.message}")
        }
    }
    
    /**
     * 记录调试日志
     */
    fun debug(message: String) {
        log("DEBUG", message)
    }
    
    /**
     * 记录信息日志
     */
    fun info(message: String) {
        log("INFO", message)
    }
    
    /**
     * 记录警告日志
     */
    fun warn(message: String) {
        log("WARN", message)
    }
    
    /**
     * 记录错误日志
     */
    fun error(message: String, throwable: Throwable? = null) {
        val errorMsg = if (throwable != null) {
            "$message\n${Log.getStackTraceString(throwable)}"
        } else {
            message
        }
        log("ERROR", errorMsg)
    }
    
    /**
     * 记录日志
     */
    private fun log(level: String, message: String) {
        val timestamp = dateFormat.format(Date())
        val logEntry = "[$level] $timestamp: $message"
        
        // 输出到 Logcat
        when (level) {
            "DEBUG" -> Log.d(TAG, message)
            "INFO" -> Log.i(TAG, message)
            "WARN" -> Log.w(TAG, message)
            "ERROR" -> Log.e(TAG, message)
        }
        
        // 保存到内存列表
        if (logList.size >= MAX_LOG_COUNT) {
            logList.poll()  // 移除最旧的日志
        }
        logList.offer(logEntry)
        
        // 写入文件
        writeToFile(logEntry)
    }
    
    /**
     * 写入日志到文件
     */
    private fun writeToFile(logEntry: String) {
        try {
            writer?.apply {
                write(logEntry)
                newLine()
                flush()
            }
            
            // 检查文件大小，超过限制则清空
            logFile?.let { file ->
                if (file.exists() && file.length() > MAX_FILE_SIZE) {
                    writer?.close()
                    file.delete()
                    writer = BufferedWriter(FileWriter(file, true))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "写入日志文件失败: ${e.message}")
        }
    }
    
    /**
     * 获取内存中的日志列表
     */
    fun getLogs(): List<String> {
        return logList.toList()
    }
    
    /**
     * 获取日志文件内容
     */
    fun getLogFileContent(): String {
        return try {
            logFile?.readText() ?: "日志文件不存在"
        } catch (e: Exception) {
            "读取日志文件失败: ${e.message}"
        }
    }
    
    /**
     * 清空日志
     */
    fun clearLogs() {
        logList.clear()
        try {
            logFile?.delete()
            writer = logFile?.let { BufferedWriter(FileWriter(it, true)) }
        } catch (e: Exception) {
            Log.e(TAG, "清空日志失败: ${e.message}")
        }
    }
    
    /**
     * 获取日志文件路径
     */
    fun getLogFilePath(): String? {
        return logFile?.absolutePath
    }
    
    /**
     * 关闭日志管理器
     */
    fun close() {
        try {
            writer?.close()
        } catch (e: Exception) {
            Log.e(TAG, "关闭日志管理器失败: ${e.message}")
        }
    }
}
