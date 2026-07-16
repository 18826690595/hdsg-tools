// utils/RootUtils.kt
package com.gameauto.utils

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

/**
 * Root 权限工具类
 */
object RootUtils {

    private const val TAG = "RootUtils"

    /**
     * 检查设备是否已 root
     */
    fun isDeviceRooted(): Boolean {
        // 检查 su 命令
        try {
            val process = Runtime.getRuntime().exec("which su")
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val line = reader.readLine()
            reader.close()
            if (line != null && line.isNotEmpty()) {
                Log.d(TAG, "找到 su: $line")
                return true
            }
        } catch (e: Exception) {
            // 忽略
        }

        // 检查常见 root 路径
        val rootPaths = arrayOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/system/sbin/su",
            "/sbin/su",
            "/vendor/bin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su"
        )

        for (path in rootPaths) {
            if (File(path).exists()) {
                Log.d(TAG, "找到 su: $path")
                return true
            }
        }

        return false
    }

    /**
     * 请求 root 权限（会弹出 SuperUser 授权弹窗）
     */
    suspend fun requestRootPermission(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "请求 root 权限...")
                val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "echo root"))
                val reader = BufferedReader(InputStreamReader(process.inputStream))
                val output = reader.readText()
                process.waitFor()
                val success = output.contains("root") || process.exitValue() == 0
                Log.d(TAG, if (success) "✅ Root 授权成功" else "❌ Root 授权失败")
                success
            } catch (e: Exception) {
                Log.e(TAG, "请求 root 失败: ${e.message}")
                false
            }
        }
    }

    /**
     * 执行 root 命令
     */
    suspend fun execRootCommand(command: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
                process.waitFor()
                val reader = BufferedReader(InputStreamReader(process.inputStream))
                reader.readText()
            } catch (e: Exception) {
                Log.e(TAG, "执行 root 命令失败: ${e.message}")
                null
            }
        }
    }
}