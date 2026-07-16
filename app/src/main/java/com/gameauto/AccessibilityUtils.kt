package com.gameauto

import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import com.gameauto.service.GameAccessibilityService

/**
 * 无障碍服务辅助类
 */
object AccessibilityUtils {
    
    /**
     * 获取无障碍服务实例
     */
    fun getAccessibilityService(): GameAccessibilityService? {
        return GameAccessibilityService.getInstance()
    }
    
    /**
     * 检查无障碍服务是否已开启
     */
    fun isAccessibilityEnabled(context: Context): Boolean {
        val serviceName = "${context.packageName}/${GameAccessibilityService::class.java.canonicalName}"
        
        try {
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            
            if (!TextUtils.isEmpty(enabledServices)) {
                val colonSplitter = TextUtils.SimpleStringSplitter(':')
                colonSplitter.setString(enabledServices)
                
                while (colonSplitter.hasNext()) {
                    val enabledService = colonSplitter.next()
                    if (enabledService.equals(serviceName, ignoreCase = true)) {
                        return true
                    }
                }
            }
        } catch (e: Exception) {
            // 忽略异常
        }
        
        return false
    }
    
    /**
     * 获取无障碍服务设置 Intent
     */
    fun getAccessibilitySettingsIntent(context: Context): android.content.Intent {
        val intent = android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
        
        // 某些设备可以直接跳转到服务详情页
        val packageName = context.packageName
        val serviceName = GameAccessibilityService::class.java.canonicalName
        
        // 尝试使用 ACTION_ACCESSIBILITY_SETTINGS
        return intent
    }
}