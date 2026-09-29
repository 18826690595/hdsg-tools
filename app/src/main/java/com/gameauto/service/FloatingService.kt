package com.gameauto.service

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.Process
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import com.gameauto.ConfigManager
import com.gameauto.Constants
import com.gameauto.R
import com.gameauto.model.Account
import com.gameauto.scripts.TaskRunner

/**
 * 悬浮窗服务
 *
 * 3 个状态 × 3 个按钮：
 *   IDLE    → [运行 ▶️] [隐藏] [退出]
 *   RUNNING → [暂停 ⏸️] [停止 ⏹️] [退出]
 *   PAUSED  → [继续 ▶️] [停止 ⏹️] [退出]
 */
class FloatingService : android.app.Service() {

    private lateinit var windowManager: WindowManager
    private var floatingButton: View? = null
    private var floatingParams: WindowManager.LayoutParams? = null
    private var controlPanel: View? = null
    private var controlParams: WindowManager.LayoutParams? = null

    private var state = State.IDLE
    private var isPanelVisible = false

    enum class State { IDLE, RUNNING, PAUSED }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Constants.ACTION_UPDATE_STATUS -> {
                    val status = intent.getStringExtra("status") ?: ""
                    handleStatus(status)
                }
                Constants.ACTION_SCRIPT_STOPPED -> {
                    state = State.IDLE
                    updateButtons()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val filter = IntentFilter().apply {
            addAction(Constants.ACTION_UPDATE_STATUS)
            addAction(Constants.ACTION_SCRIPT_STOPPED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(statusReceiver, filter)
        }

        state = when {
            TaskRunner.getCurrentRunner()?.isPaused() == true -> State.PAUSED
            TaskRunner.getCurrentRunner() != null -> State.RUNNING
            else -> State.IDLE
        }

        createFloatingButton()
    }

    override fun onDestroy() {
        super.onDestroy()
        floatingButton?.let { windowManager.removeView(it) }
        controlPanel?.let { windowManager.removeView(it) }
        floatingButton = null
        floatingParams = null
        controlPanel = null
        controlParams = null
        try { unregisterReceiver(statusReceiver) } catch (_: Exception) {}
    }

    override fun onBind(intent: Intent?) = null

    @SuppressLint("ClickableViewAccessibility")
    private fun createFloatingButton() {
        floatingParams = WindowManager.LayoutParams(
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
        floatingParams!!.gravity = Gravity.TOP or Gravity.LEFT
        floatingParams!!.x = getScreenWidth() - dp(21)  // 右边缘半隐藏，只露左半边（球直径 42dp）
        floatingParams!!.y = (getScreenHeight() * 0.3).toInt()

        floatingButton = LayoutInflater.from(this).inflate(R.layout.floating_button, null)
        floatingButton?.alpha = 0.45f
        windowManager.addView(floatingButton, floatingParams)

        var downX = 0f; var downY = 0f
        var downPx = 0; var downPy = 0
        var moved = false

        floatingButton?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    downPx = floatingParams!!.x; downPy = floatingParams!!.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (!moved && (Math.abs(dx) + Math.abs(dy) > 8)) moved = true
                    if (moved) {
                        floatingParams!!.x = downPx + dx
                        floatingParams!!.y = downPy + dy
                        windowManager.updateViewLayout(floatingButton, floatingParams)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        if (isPanelVisible) hideControlPanel() else showControlPanel()
                    } else {
                        snapToEdge()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun snapToEdge() {
        val w = getScreenWidth()
        val cx = floatingParams!!.x + dp(21)
        floatingParams!!.x = if (cx < w / 2) {
            0  // 左边缘：完整显示
        } else {
            w - dp(21)  // 右边缘：半隐藏（只露左半边）
        }
        windowManager.updateViewLayout(floatingButton, floatingParams)
    }

    private fun showControlPanel() {
        isPanelVisible = true
        floatingButton?.alpha = 1f
        // 如果悬浮球处于半隐藏状态，先拉出来完整显示（球直径 42dp）
        floatingParams?.let { p ->
            val fullRightEdge = getScreenWidth() - dp(42)
            if (p.x > fullRightEdge) {
                p.x = fullRightEdge
                windowManager.updateViewLayout(floatingButton, p)
            }
        }

        controlParams = WindowManager.LayoutParams(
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
        controlParams!!.gravity = Gravity.TOP or Gravity.LEFT

        // 先放一个临位置，addView 后测量实际宽度再修正
        val margin = dp(4)  // 悬浮球与面板的间距（贴紧）
        // 垂直：让面板按钮中心 (panelY + 20dp) = 悬浮球中心 (ballY + 21dp)
        controlParams!!.y = floatingParams!!.y + dp(1)
        // 水平：先估算放悬浮球右边
        controlParams!!.x = floatingParams!!.x + dp(42) + margin

        controlPanel = LayoutInflater.from(this).inflate(R.layout.floating_control_panel, null)
        windowManager.addView(controlPanel, controlParams)

        setupPanelButtons()
        updateButtons()

        // 测量面板实际宽高，修正位置（确保面板中心与悬浮球中心对齐）
        controlPanel?.post {
            val panelW = controlPanel!!.width
            val panelH = controlPanel!!.height
            val ballCenterX = floatingParams!!.x + dp(21)
            val ballCenterY = floatingParams!!.y + dp(21)

            controlParams!!.y = ballCenterY - panelH / 2

            if (ballCenterX > getScreenWidth() / 2) {
                // 悬浮球在右半屏 → 面板放左边
                controlParams!!.x = floatingParams!!.x - panelW - margin
            } else {
                // 悬浮球在左半屏 → 面板放右边
                controlParams!!.x = floatingParams!!.x + dp(42) + margin
            }
            windowManager.updateViewLayout(controlPanel, controlParams)
        }
    }

    private fun hideControlPanel() {
        isPanelVisible = false
        controlPanel?.let { windowManager.removeView(it) }
        controlPanel = null
        controlParams = null
        floatingButton?.alpha = 0.45f
        // 半隐藏：把悬浮球右半边挪到屏幕外，只露左半侧（21dp）
        floatingParams?.let { p ->
            p.x = getScreenWidth() - dp(21)
            windowManager.updateViewLayout(floatingButton, p)
        }
    }

    private fun setupPanelButtons() {
        controlPanel?.findViewById<ImageButton>(R.id.btn_action)?.setOnClickListener {
            when (state) {
                State.IDLE -> {
                    val ok = buildAndSendStartBroadcast()
                    if (ok) {
                        state = State.RUNNING
                        showToast("脚本已启动")
                    }
                }
                State.RUNNING -> {
                    TaskRunner.getCurrentRunner()?.pause()
                    state = State.PAUSED
                }
                State.PAUSED -> {
                    TaskRunner.getCurrentRunner()?.resume()
                    state = State.RUNNING
                }
            }
            hideControlPanel()
        }

        controlPanel?.findViewById<ImageButton>(R.id.btn_stop)?.setOnClickListener {
            sendBroadcast(Intent(Constants.ACTION_STOP_SCRIPT))
            state = State.IDLE
            hideControlPanel()
        }

        controlPanel?.findViewById<ImageButton>(R.id.btn_exit)?.setOnClickListener {
            sendBroadcast(Intent(Constants.ACTION_STOP_SCRIPT))
            try { stopService(Intent(this, ScreenCaptureForegroundService::class.java)) } catch (_: Exception) {}
            stopSelf()
            Process.killProcess(Process.myPid())
            System.exit(0)
        }
    }

    /**
     * 按 3 状态严格控制按钮显隐和图标
     */
    private fun updateButtons() {
        val panel = controlPanel ?: return
        val btnAction = panel.findViewById<ImageButton>(R.id.btn_action)
        val btnStop = panel.findViewById<ImageButton>(R.id.btn_stop)

        when (state) {
            State.IDLE -> {
                btnAction?.setImageResource(R.drawable.ic_play)
                btnAction?.contentDescription = "运行"
                btnStop?.visibility = View.GONE
            }
            State.RUNNING -> {
                btnAction?.setImageResource(android.R.drawable.ic_media_pause)
                btnAction?.contentDescription = "暂停"
                btnStop?.visibility = View.VISIBLE
            }
            State.PAUSED -> {
                btnAction?.setImageResource(R.drawable.ic_play)
                btnAction?.contentDescription = "继续"
                btnStop?.visibility = View.VISIBLE
            }
        }
    }

    private fun handleStatus(status: String) {
        when {
            status.contains("已停止") || status.contains("已完成") -> state = State.IDLE
            status.contains("暂停") -> state = State.PAUSED
            else -> if (state != State.PAUSED) state = State.RUNNING
        }
        updateButtons()
    }

    /**
     * 从 ConfigManager 读取保存的配置，构建完整的 ACTION_START_SCRIPT 广播并发送
     * @return true 表示发送成功，false 表示无可用任务
     */
    private fun buildAndSendStartBroadcast(): Boolean {
        val configManager = ConfigManager.getInstance()

        val dailyIds = configManager.getEnabledDailyTasks().map { it.id }.toTypedArray()
        val activityIds = configManager.getEnabledActivityTasks().map { it.id }.toTypedArray()
        val runMode = configManager.getRunMode()
        val loopRun = configManager.getLoopRun()
        val loopInterval = configManager.getLoopInterval()

        // 检查是否有任务
        if (dailyIds.isEmpty() && activityIds.isEmpty()) {
            showToast("暂无可用任务，请先在主页面配置")
            return false
        }

        val intent = Intent(Constants.ACTION_START_SCRIPT).apply {
            putExtra("daily_tasks", dailyIds)
            putExtra("activities", activityIds)
            putExtra("accounts_json", if (runMode == Constants.MODE_MULTI_ACCOUNT) {
                configManager.getEnabledAccounts()
                    .map { a -> "{\"username\":\"${a.username}\",\"password\":\"${a.password}\"}" }
                    .toTypedArray()
            } else emptyArray<String>())
            putExtra("dungeon_configs", HashMap<String, Int>())
            // ★ 自由模式强制不循环，只有多号模式才受循环开关控制
            putExtra("is_loop_run", runMode != Constants.MODE_FREE && loopRun)
            putExtra("loop_interval", loopInterval)
            putExtra("run_mode", runMode)
        }

        sendBroadcast(intent)
        return true
    }

    private fun getScreenWidth(): Int = resources.displayMetrics.widthPixels
    private fun getScreenHeight(): Int = resources.displayMetrics.heightPixels
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun showToast(msg: String) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
    }
}
