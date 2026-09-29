package com.gameauto

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.gameauto.databinding.ActivitySettingsBinding
import com.gameauto.service.GameAccessibilityService

/**
 * 设置页面
 * 当前功能：
 * - 运行日志：查看脚本运行日志
 * - 测试截图：测试截图功能
 * - 关于作者：显示作者 QQ 信息
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var configManager: ConfigManager
    private var mediaProjectionManager: MediaProjectionManager? = null
    private val REQUEST_CODE_SCREEN_CAPTURE = 1002
    
    companion object {
        private const val TAG = "SettingsActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configManager = ConfigManager(this)
        
        // 初始化截图服务管理器
        mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        
        // 设置 Toolbar
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
        
        // 更新权限状态
        updatePermissionStatus()

        // ==================== 邮件通知设置 ====================
        setupEmailNotify()
        
        // 运行日志点击事件
        binding.cardLogs.setOnClickListener {
            startActivity(Intent(this, LogActivity::class.java))
        }
        
        // 测试截图点击事件
        binding.cardTestScreenshot.setOnClickListener {
            requestScreenCapturePermission()
        }
        
        // 关于作者点击事件
        binding.cardAbout.setOnClickListener {
            showAboutDialog()
        }
    }

    /**
     * 初始化邮件通知开关和收件邮箱配置
     */
    private fun setupEmailNotify() {
        // 加载当前配置
        val emailEnabled = configManager.isEmailNotifyEnabled()
        val receiverEmail = configManager.getReceiverEmail()

        binding.switchEmailNotify.isChecked = emailEnabled
        binding.etReceiverEmail.setText(receiverEmail)
        binding.layoutEmailConfig.visibility = if (emailEnabled) View.VISIBLE else View.GONE

        // 开关监听
        binding.switchEmailNotify.setOnCheckedChangeListener { _, isChecked ->
            configManager.setEmailNotify(isChecked)
            binding.layoutEmailConfig.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (isChecked) {
                Toast.makeText(this, "已开启邮件通知", Toast.LENGTH_SHORT).show()
            }
        }

        // 收件邮箱失焦时保存
        binding.etReceiverEmail.setOnFocusChangeListener { v, hasFocus ->
            if (!hasFocus) {
                val email = binding.etReceiverEmail.text.toString().trim()
                if (email.isNotEmpty() && android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    configManager.saveReceiverEmail(email)
                    android.util.Log.d(TAG, "收件邮箱已保存: $email")
                } else if (email.isNotEmpty()) {
                    Toast.makeText(this, "邮箱格式不正确", Toast.LENGTH_SHORT).show()
                    // 恢复上次保存的有效值
                    binding.etReceiverEmail.setText(configManager.getReceiverEmail())
                }
            }
        }
    }
    
    /**
     * 更新权限状态显示
     */
    private fun updatePermissionStatus() {
        // 无障碍服务状态
        val accessibilityEnabled = GameAccessibilityService.getInstance() != null
        binding.tvAccessibilityStatus.text = if (accessibilityEnabled) "已开启 ✓" else "未开启"
        binding.tvAccessibilityStatus.setTextColor(
            if (accessibilityEnabled) getColor(R.color.success) else getColor(R.color.error)
        )
        
        // 悬浮窗权限状态
        val overlayEnabled = android.provider.Settings.canDrawOverlays(this)
        binding.tvOverlayStatus.text = if (overlayEnabled) "已开启 ✓" else "未开启"
        binding.tvOverlayStatus.setTextColor(
            if (overlayEnabled) getColor(R.color.success) else getColor(R.color.error)
        )
    }
    
    override fun onResume() {
        super.onResume()
        // 返回时更新权限状态
        updatePermissionStatus()
    }
    
    /**
     * 请求截图权限
     */
    private fun requestScreenCapturePermission() {
        // 先检查是否已有权限
        val service = GameAccessibilityService.getInstance()
        if (service?.isScreenCaptureReady() == true) {
            // 已有权限，直接测试截图
            testScreenshot()
            return
        }
        
        // 请求权限
        val intent = mediaProjectionManager?.createScreenCaptureIntent()
        if (intent != null) {
            startActivityForResult(intent, REQUEST_CODE_SCREEN_CAPTURE)
        }
    }
    
    /**
     * 截图权限回调
     */
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == REQUEST_CODE_SCREEN_CAPTURE) {
            if (resultCode == Activity.RESULT_OK && data != null) {
                Log.d(TAG, "截图权限获取成功，初始化服务...")
                // 初始化截图服务
                val service = GameAccessibilityService.getInstance()
                if (service != null) {
                    val success = service.initScreenCapture(resultCode, data)
                    if (success) {
                        Toast.makeText(this, "截图服务初始化成功", Toast.LENGTH_SHORT).show()
                        // 测试截图
                        testScreenshot()
                    } else {
                        Toast.makeText(this, "截图服务初始化失败", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Log.e(TAG, "GameAccessibilityService 实例为 null")
                    Toast.makeText(this, "无障碍服务未启动", Toast.LENGTH_SHORT).show()
                }
            } else {
                Log.w(TAG, "截图权限被拒绝")
                Toast.makeText(this, "截图权限被拒绝", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * 测试截图
     */
    private fun testScreenshot() {
        Log.d(TAG, "开始测试截图...")
        val service = GameAccessibilityService.getInstance()
        if (service == null) {
            Log.e(TAG, "无障碍服务未启动：service 为 null")
            Toast.makeText(this, "无障碍服务未启动", Toast.LENGTH_SHORT).show()
            return
        }
        
        Log.d(TAG, "service 不为 null，检查截图服务状态...")
        val isReady = service.isScreenCaptureReady()
        Log.d(TAG, "isScreenCaptureReady: $isReady")
        
        if (isReady) {
            val success = service.debugSaveScreenshot()
            if (success) {
                Toast.makeText(this, "截图成功，请查看 Download 目录", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "截图失败", Toast.LENGTH_SHORT).show()
            }
        } else {
            Log.e(TAG, "截图服务未就绪")
            Toast.makeText(this, "截图服务未初始化", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 显示关于作者对话框
     */
    private fun showAboutDialog() {
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.about_title)
            .setMessage("${getString(R.string.about_content)}\n\n${getString(R.string.about_version, Constants.VERSION)}")
            .setPositiveButton("确定", null)
            .show()
    }
}
