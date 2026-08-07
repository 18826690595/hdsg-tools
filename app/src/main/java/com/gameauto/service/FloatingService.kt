package com.gameauto.service

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import com.gameauto.Constants
import com.gameauto.R

/**
 * 悬浮窗服务
 * 功能：
 * - 显示悬浮球，可拖动
 * - 点击展开控制面板
 * - 开始/停止脚本运行
 * - 返回主应用
 */
class FloatingService : android.app.Service() {



    private lateinit var windowManager: WindowManager
    private var floatingButton: View? = null
    private var controlPanel: View? = null
    private var isExpanded = false
    private var isRunning = false
    private var isLoopRunning = false  // 循环运行状态
    private var loopInterval = 60  // 循环间隔（秒）
    private var isCollapsed = false  // 悬浮窗是否收起状态
    
    // 透明度常量
    private val ALPHA_COLLAPSED = 0.2f  // 收起状态20%透明度
    private val ALPHA_NORMAL = 1.0f     // 正常状态100%透明度

    // 位置参数
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var lastX = 0
    private var lastY = 0

    // 广播接收器
    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Constants.ACTION_UPDATE_STATUS -> {
                    val status = intent.getStringExtra("status") ?: ""
                    updateStatus(status)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        
        // 注册广播接收器（兼容 Android 13+）
        val filter = IntentFilter(Constants.ACTION_UPDATE_STATUS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(statusReceiver, filter)
        }
        
        // 创建悬浮球
        createFloatingButton()
    }

    override fun onDestroy() {
        super.onDestroy()
        
        // 移除悬浮窗
        if (floatingButton != null) {
            windowManager.removeView(floatingButton)
            floatingButton = null
        }
        if (controlPanel != null) {
            windowManager.removeView(controlPanel)
            controlPanel = null
        }
        
        // 取消注册广播接收器
        unregisterReceiver(statusReceiver)
    }

    override fun onBind(intent: Intent?) = null

    /**
     * 创建悬浮球
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun createFloatingButton() {
        // 悬浮球布局参数
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        
        // 初始位置：右侧中间
        params.gravity = Gravity.TOP or Gravity.LEFT
        params.x = getScreenWidth() - 100
        params.y = getScreenHeight() / 2
        
        // 创建悬浮球视图
        floatingButton = LayoutInflater.from(this)
            .inflate(R.layout.floating_button, null)
        
        // 设置透明度
        floatingButton?.alpha = Constants.FLOATING_BUTTON_ALPHA
        
        // 添加到窗口
        windowManager.addView(floatingButton, params)
        
        // 设置触摸监听（拖动 + 点击 + 双击收起）
        var lastClickTime = 0L
        floatingButton?.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    lastX = params.x
                    lastY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(floatingButton, params)
                    lastX = params.x
                    lastY = params.y
                    true
                }
                MotionEvent.ACTION_UP -> {
                    // 判断是否是点击（移动距离小于 10px）
                    val deltaX = Math.abs(event.rawX - initialTouchX)
                    val deltaY = Math.abs(event.rawY - initialTouchY)
                    if (deltaX < 10 && deltaY < 10) {
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastClickTime < 300) {
                            // 双击：切换收起/展开状态
                            toggleCollapse()
                        } else {
                            // 单击：展开/收起控制面板
                            toggleControlPanel()
                        }
                        lastClickTime = currentTime
                    }
                    true
                }
                else -> false
            }
        }
        
        // 保存位置用于控制面板
        this.initialX = params.x
        this.initialY = params.y
    }

    /**
     * 创建控制面板
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun createControlPanel() {
        // 控制面板布局参数
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        
        params.gravity = Gravity.TOP or Gravity.LEFT
        params.x = lastX - 200  // 左侧展开
        params.y = lastY
        
        // 创建控制面板视图
        controlPanel = LayoutInflater.from(this)
            .inflate(R.layout.floating_control_panel, null)
        
        windowManager.addView(controlPanel, params)
        
        // 设置按钮点击
        controlPanel?.findViewById<ImageButton>(R.id.btnPlay)?.setOnClickListener {
            startScript()
        }
        
        controlPanel?.findViewById<ImageButton>(R.id.btnStop)?.setOnClickListener {
            stopScript()
        }
        
        controlPanel?.findViewById<ImageButton>(R.id.btnStopLoop)?.setOnClickListener {
            stopLoop()
        }
        
        controlPanel?.findViewById<ImageButton>(R.id.btnConfig)?.setOnClickListener {
            showConfigDialog()
        }
        
        controlPanel?.findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener {
            openMainActivity()
        }
    }

    /**
     * 切换控制面板显示/隐藏
     */
    private fun toggleControlPanel() {
        if (isExpanded) {
            // 隐藏控制面板
            if (controlPanel != null) {
                windowManager.removeView(controlPanel)
                controlPanel = null
            }
            isExpanded = false
            // 收起时设置20%透明度
            setFloatingAlpha(ALPHA_COLLAPSED)
        } else {
            // 显示控制面板
            createControlPanel()
            isExpanded = false  // 先不设置为展开，因为下面会设置
            isExpanded = true
            // 展开时设置100%透明度
            setFloatingAlpha(ALPHA_NORMAL)
        }
    }
    
    /**
     * 切换悬浮窗收起/展开状态
     */
    private fun toggleCollapse() {
        isCollapsed = !isCollapsed
        if (isCollapsed) {
            // 收起：隐藏控制面板，设置20%透明度
            if (controlPanel != null) {
                windowManager.removeView(controlPanel)
                controlPanel = null
            }
            isExpanded = false
            setFloatingAlpha(ALPHA_COLLAPSED)
            showToast("悬浮窗已收起（双击恢复）")
        } else {
            // 展开：设置100%透明度
            setFloatingAlpha(ALPHA_NORMAL)
            showToast("悬浮窗已展开")
        }
    }
    
    /**
     * 设置悬浮球透明度
     */
    private fun setFloatingAlpha(alpha: Float) {
        floatingButton?.alpha = alpha
    }

    /**
     * 开始脚本
     */
    private fun startScript() {
        if (!checkAccessibilityPermission()) {
            // 显示提示
            showToast("请先开启无障碍服务")
            return
        }
        
        // 读取循环运行配置
        val prefs = getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE)
        isLoopRunning = prefs.getBoolean("is_loop", false)
        loopInterval = prefs.getInt("loop_interval", 60)
        
        isRunning = true
        
        // 发送启动广播（包含循环配置）
        val intent = Intent(Constants.ACTION_START_SCRIPT)
        intent.putExtra("is_loop_run", isLoopRunning)
        intent.putExtra("loop_interval", loopInterval)
        sendBroadcast(intent)
        
        // 更新 UI
        controlPanel?.findViewById<ImageButton>(R.id.btnPlay)?.visibility = View.GONE
        controlPanel?.findViewById<ImageButton>(R.id.btnStop)?.visibility = View.VISIBLE
        
        // 显示运行模式
        val runModeText = if (isLoopRunning) {
            "循环运行（间隔${loopInterval}秒）"
        } else {
            "单次运行"
        }
        controlPanel?.findViewById<TextView>(R.id.tvRunMode)?.text = runModeText
        
        // 如果是循环运行，显示停止循环按钮
        if (isLoopRunning) {
            controlPanel?.findViewById<ImageButton>(R.id.btnStopLoop)?.visibility = View.VISIBLE
        }
        
        controlPanel?.findViewById<TextView>(R.id.tvStatus)?.text = "运行中..."
        
        showToast("脚本已启动 [$runModeText]")
        
        // 运行后自动收起悬浮窗
        autoCollapseAfterStart()
    }
    
    /**
     * 启动脚本后自动收起悬浮窗
     */
    private fun autoCollapseAfterStart() {
        // 延迟500ms后收起，让用户看到启动提示
        floatingButton?.postDelayed({
            // 隐藏控制面板
            if (controlPanel != null) {
                windowManager.removeView(controlPanel)
                controlPanel = null
            }
            isExpanded = false
            isCollapsed = true
            // 设置20%透明度
            setFloatingAlpha(ALPHA_COLLAPSED)
        }, 500)
    }

    /**
     * 停止脚本
     */
    private fun stopScript() {
        isRunning = false
        isLoopRunning = false
        
        // 发送停止广播
        val intent = Intent(Constants.ACTION_STOP_SCRIPT)
        sendBroadcast(intent)
        
        // 更新 UI
        controlPanel?.findViewById<ImageButton>(R.id.btnPlay)?.visibility = View.VISIBLE
        controlPanel?.findViewById<ImageButton>(R.id.btnStop)?.visibility = View.GONE
        controlPanel?.findViewById<ImageButton>(R.id.btnStopLoop)?.visibility = View.GONE
        controlPanel?.findViewById<TextView>(R.id.tvStatus)?.text = "已停止"
        controlPanel?.findViewById<TextView>(R.id.tvRunMode)?.text = ""
        
        showToast("脚本已停止")
    }
    
    /**
     * 停止循环运行（当前任务继续执行）
     */
    private fun stopLoop() {
        isLoopRunning = false
        
        // 发送停止循环广播
        val intent = Intent(Constants.ACTION_STOP_LOOP)
        sendBroadcast(intent)
        
        // 更新 UI
        controlPanel?.findViewById<ImageButton>(R.id.btnStopLoop)?.visibility = View.GONE
        controlPanel?.findViewById<TextView>(R.id.tvRunMode)?.text = "单次运行"
        
        showToast("循环已停止，当前任务继续执行")
    }

    /**
     * 打开主界面
     */
    private fun openMainActivity() {
        val intent = Intent(this, com.gameauto.MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        
        // 关闭控制面板
        toggleControlPanel()
    }
    
    /**
     * 显示配置对话框
     */
    @SuppressLint("InflateParams")
    private fun showConfigDialog() {
        // 创建配置对话框视图
        val configView = LayoutInflater.from(this)
            .inflate(R.layout.floating_config_dialog, null)
        
        // 创建对话框参数
        val dialogParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        
        dialogParams.gravity = Gravity.CENTER
        
        // 添加到窗口
        windowManager.addView(configView, dialogParams)
        
        // 读取当前配置
        val prefs = getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE)
        
        // 设置循环运行状态
        configView.findViewById<android.widget.CheckBox>(R.id.cbLoopRun)?.isChecked = 
            prefs.getBoolean("is_loop", false)
        configView.findViewById<android.widget.EditText>(R.id.etLoopInterval)?.setText(
            prefs.getInt("loop_interval", 60).toString()
        )
        
        // 取消按钮
        configView.findViewById<android.widget.Button>(R.id.btnCancel)?.setOnClickListener {
            windowManager.removeView(configView)
        }
        
        // 保存按钮
        configView.findViewById<android.widget.Button>(R.id.btnSave)?.setOnClickListener {
            // 保存循环运行配置
            val editor = prefs.edit()
            editor.putBoolean("is_loop", 
                configView.findViewById<android.widget.CheckBox>(R.id.cbLoopRun)?.isChecked ?: false)
            editor.putInt("loop_interval", 
                configView.findViewById<android.widget.EditText>(R.id.etLoopInterval)?.text.toString().toIntOrNull() ?: 60)
            editor.apply()
            
            // 收集选中的任务
            val selectedTasks = collectSelectedTasks(configView)
            
            // 保存选中的任务
            editor.putStringSet("selected_tasks", selectedTasks.toSet())
            editor.apply()
            
            // 关闭对话框
            windowManager.removeView(configView)
            
            showToast("配置已保存，已选择 ${selectedTasks.size} 个任务")
        }
    }
    
    /**
     * 收集选中的任务
     */
    private fun collectSelectedTasks(configView: View): List<String> {
        val tasks = mutableListOf<String>()
        
        // 日常任务
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbClaimEmail)?.isChecked == true) {
            tasks.add("claim_email")
        }
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbClaimIdleReward)?.isChecked == true) {
            tasks.add("claim_idle_reward")
        }
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbArena)?.isChecked == true) {
            tasks.add("arena")
        }
        
        // 活动任务
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbHongyun)?.isChecked == true) {
            tasks.add("hongyun")
        }
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbShenmo)?.isChecked == true) {
            tasks.add("shenmo")
        }
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbZhulu)?.isChecked == true) {
            tasks.add("zhulu")
        }
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbHuangbang)?.isChecked == true) {
            tasks.add("huangbang")
        }
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbBogu)?.isChecked == true) {
            tasks.add("bogu")
        }
        
        // 副本任务
        if (configView.findViewById<android.widget.CheckBox>(R.id.cbDungeonElite)?.isChecked == true) {
            tasks.add("dungeon_elite")
        }
        
        return tasks
    }

    /**
     * 检查无障碍服务权限
     */
    private fun checkAccessibilityPermission(): Boolean {
        return GameAccessibilityService.isConnected()
    }

    /**
     * 更新状态显示
     */
    private fun updateStatus(status: String) {
        controlPanel?.findViewById<TextView>(R.id.tvStatus)?.text = status
    }

    /**
     * 获取屏幕宽度
     */
    private fun getScreenWidth(): Int {
        val displayMetrics = resources.displayMetrics
        return displayMetrics.widthPixels
    }

    /**
     * 获取屏幕高度
     */
    private fun getScreenHeight(): Int {
        val displayMetrics = resources.displayMetrics
        return displayMetrics.heightPixels
    }

    /**
     * 显示 Toast
     */
    private fun showToast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}