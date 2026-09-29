package com.gameauto

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.gameauto.adapter.AccountAdapter
import com.gameauto.adapter.DungeonAdapter
import com.gameauto.adapter.TaskAdapter
import com.gameauto.databinding.ActivityMainBinding
import com.gameauto.service.GameAccessibilityService
import com.gameauto.service.FloatingService
import com.gameauto.service.ScreenCaptureForegroundService
import com.gameauto.model.*
import com.gameauto.utils.RootUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import org.opencv.android.OpenCVLoader

import com.gameauto.pages.BasePage


/**
 * 主界面
 * 功能：
 * - 日常任务勾选配置
 * - 活动奖励勾选配置
 * - 多账号挂机配置
 * - 吸底按钮：开启悬浮窗、运行脚本
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var configManager: ConfigManager
    
    // Adapter
    private lateinit var dailyTaskAdapter: TaskAdapter
    private lateinit var activityTaskAdapter: TaskAdapter
    private lateinit var dungeonAdapter: DungeonAdapter
    private lateinit var accountAdapter: AccountAdapter
    
    // 数据
    private var dailyTasks: MutableList<TaskItem> = mutableListOf()
    private var activityTasks: MutableList<TaskItem> = mutableListOf()
    private var dungeonTasks: MutableList<DungeonConfig> = mutableListOf()
    private var accountGroups: MutableList<AccountGroup> = mutableListOf()
    
    // 状态
    private var isRunning = false
    private var isFloatingWindowShowing = false
    
    // 循环运行设置
    private var isLoopRun = true           // 是否循环运行
    private var loopInterval = 60          // 循环间隔（秒）
    
    // 当前运行模式（互斥控制）
    private var currentRunMode: RunMode = RunMode.NONE
    
    // 截图权限
    private var mediaProjectionManager: MediaProjectionManager? = null
    private val REQUEST_CODE_SCREEN_CAPTURE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ★ 初始化 RootUtils（必须在 checkAndRequestRoot 之前）
        RootUtils.init(this)

        // 初始化配置管理器
        configManager = ConfigManager(this)
        
        // 初始化截图服务管理器
        mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        
        // 设置 Toolbar
        setSupportActionBar(binding.toolbar)

        // -------------------- 初始化 OpenCV --------------------
        try {
            val initSuccess = OpenCVLoader.initDebug()
            if (initSuccess) {
                Log.d(TAG, "✅ OpenCV 初始化成功")
                BasePage.openCvEnabled = true
            } else {
                Log.e(TAG, "❌ OpenCV 初始化失败")
                BasePage.openCvEnabled = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ OpenCV 初始化异常", e)
            BasePage.openCvEnabled = false
        }
        // ----------------------------------------------------

        // ✅ 在这里添加 Root 权限检查（在初始化数据之前或之后都可以）
        checkAndRequestRoot()
        
        // 初始化数据
        loadData()
        
        // 设置 RecyclerView
        setupRecyclerViews()
        
        // 设置按钮点击事件
        setupButtons()
        
        // 设置 Tab 导航切换
        setupTabLayout()
        
        // 更新计数显示
        updateCounts()
        
        // 检查无障碍服务状态
        checkAccessibilityService()


    }
    

    
    /**
     * 检查无障碍服务是否已开启
     */
    private fun checkAccessibilityService() {
        if (!isAccessibilityServiceEnabled()) {
            showAccessibilityDialog()
        }
    }
    
    /**
     * 判断无障碍服务是否已开启
     */
    private fun isAccessibilityServiceEnabled(): Boolean {
        // 方法1：检查静态实例是否已初始化（服务已启动）
        val instanceConnected = GameAccessibilityService.isConnected()
        Log.d("GameAuto", "静态实例检测: $instanceConnected")
        
        if (instanceConnected) {
            return true
        }
        
        // 方法2：检查系统设置中的已启用服务列表
        val serviceCanonical = packageName + "/" + GameAccessibilityService::class.java.canonicalName
        val serviceFlat = packageName + "/" + GameAccessibilityService::class.java.name.replace(".", "/")
        
        Log.d("GameAuto", "检测类名 canonical: $serviceCanonical")
        Log.d("GameAuto", "检测类名 flat: $serviceFlat")
        
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        
        Log.d("GameAuto", "系统已启用服务列表: $enabledServices")
        
        if (enabledServices == null) {
            Log.d("GameAuto", "无已启用服务")
            return false
        }
        
        // 检查多种格式的类名
        val found = enabledServices.contains(serviceCanonical) || 
                    enabledServices.contains(serviceFlat) ||
                    enabledServices.contains(GameAccessibilityService::class.java.name)
        
        Log.d("GameAuto", "检测结果: $found")
        return found
    }
    
    /**
     * 显示引导开启无障碍服务的对话框
     */
    private fun showAccessibilityDialog() {
        AlertDialog.Builder(this)
            .setTitle("需要开启无障碍服务")
            .setMessage("本应用需要无障碍服务才能正常运行。\n\n请按照以下步骤开启：\n1. 点击\"去设置\"\n2. 找到\"GameAuto\"服务\n3. 开启服务并授权")
            .setPositiveButton("去设置") { _, _ ->
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            }
            .setNegativeButton("稍后") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }
    
    /**
     * 更新无障碍服务状态显示
     */
    private fun updateAccessibilityStatus() {
        val isConnected = isAccessibilityServiceEnabled()
        // 可以在这里更新 UI 显示服务状态
        if (isConnected) {
            Toast.makeText(this, "无障碍服务已连接", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_settings -> {
                // 打开设置页面
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    /**
     * 加载保存的数据
     */
    private fun loadData() {
        // 加载日常任务配置
        val savedDailyJson = configManager.getEnabledDailyTasks()
        dailyTasks = DailyTasks.ALL_TASKS.map { saved ->
            // 检查是否已保存过勾选状态
            val savedItem = savedDailyJson.find { it.id == saved.id }
            saved.copy(isEnabled = savedItem?.isEnabled ?: saved.isEnabled)
        }.toMutableList()
        
        // 加载活动任务配置
        val savedActivityJson = configManager.getEnabledActivityTasks()
        activityTasks = ActivityTasks.ALL_TASKS.map { saved ->
            val savedItem = savedActivityJson.find { it.id == saved.id }
            saved.copy(isEnabled = savedItem?.isEnabled ?: saved.isEnabled)
        }.toMutableList()
        
        // 加载副本挑战配置
        val savedDungeons = configManager.getDungeonTasks()
        dungeonTasks = DungeonTasks.ALL_DUNGEONS.map { predefined ->
            // 检查是否已保存过配置
            val savedItem = savedDungeons.find { it.id == predefined.id }
            if (savedItem != null) {
                predefined.copy(isEnabled = savedItem.isEnabled, count = savedItem.count)
            } else {
                predefined
            }
        }.toMutableList()
        
        // 加载账号组列表
        accountGroups = configManager.getAccountGroups().toMutableList()
        
        // 设置执行顺序
        val runOrder = configManager.getRunOrder()
        binding.rbDailyFirst.isChecked = runOrder == Constants.ORDER_DAILY_FIRST
        binding.rbActivityFirst.isChecked = runOrder == Constants.ORDER_ACTIVITY_FIRST
        
        // 加载循环运行配置
        isLoopRun = configManager.getLoopRun()
        loopInterval = configManager.getLoopInterval()
        binding.switchLoopRun.isChecked = isLoopRun
        binding.etLoopInterval.setText(loopInterval.toString())
        updateLoopIntervalVisibility()
    }

    /**
     * 设置 RecyclerView
     */
    private fun setupRecyclerViews() {
        // 日常任务列表 - 双列布局
        dailyTaskAdapter = TaskAdapter(dailyTasks, true) { task, isChecked ->
            onTaskChecked(task, isChecked)
        }
        binding.rvDailyTasks.layoutManager = GridLayoutManager(this, 2)
        binding.rvDailyTasks.adapter = dailyTaskAdapter
        
        // 活动任务列表 - 单列布局（带子选项）
        activityTaskAdapter = TaskAdapter(activityTasks, false) { task, isChecked ->
            onTaskChecked(task, isChecked)
        }
        // 注册每个活动的 subOptions 变化监听器
        activityTasks.forEachIndexed { idx, task ->
            activityTaskAdapter.setSubOptionsListener(task.id) { updatedTask ->
                activityTasks[idx] = updatedTask
                configManager.saveActivityTasks(activityTasks)
            }
        }
        binding.rvActivityTasks.layoutManager = LinearLayoutManager(this)
        binding.rvActivityTasks.adapter = activityTaskAdapter
        
        // 副本挑战列表 - 单列布局（带次数输入）
        dungeonAdapter = DungeonAdapter(dungeonTasks) { dungeon, isEnabled, count ->
            onDungeonConfigChange(dungeon, isEnabled, count)
        }
        binding.rvDungeonTasks.layoutManager = LinearLayoutManager(this)
        binding.rvDungeonTasks.adapter = dungeonAdapter
        
        // 账号组列表
        accountAdapter = AccountAdapter(
            groups = accountGroups,
            onToggle = { group, isEnabled -> configManager.updateAccountGroup(group) },
            onEdit = { group -> showEditAccountGroupDialog(group) },
            onDelete = { group -> showDeleteAccountGroupDialog(group) }
        )
        binding.rvAccounts.layoutManager = LinearLayoutManager(this)
        binding.rvAccounts.adapter = accountAdapter
        
        // 运行模式选择
        setupRunMode()
        
        // 执行顺序选项
        binding.rgRunOrder.setOnCheckedChangeListener { _, checkedId ->
            val order = when (checkedId) {
                R.id.rbDailyFirst -> Constants.ORDER_DAILY_FIRST
                R.id.rbActivityFirst -> Constants.ORDER_ACTIVITY_FIRST
                else -> Constants.ORDER_DAILY_FIRST
            }
            configManager.saveRunOrder(order)
        }
        
        // 全选按钮（日常任务）
        binding.btnSelectAllDaily.setOnClickListener {
            toggleSelectAllDaily()
        }
    }

    /**
     * 设置运行模式选择（Spinner 下拉）
     * 自由模式：隐藏多账号挂机 + 运行设置（循环对自由模式无意义）
     * 多号模式：显示多账号挂机 + 运行设置
     */
    private fun setupRunMode() {
        val savedMode = configManager.getRunMode()
        // Spinner: 0=自由模式, 1=多号模式
        val defaultIndex = if (savedMode == Constants.MODE_MULTI_ACCOUNT) 1 else 0
        binding.spinnerRunMode.setSelection(defaultIndex, false)
        updateRunModeVisibility(defaultIndex)

        binding.spinnerRunMode.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                updateRunModeVisibility(position)
                if (position == 1) {
                    configManager.saveRunMode(Constants.MODE_MULTI_ACCOUNT)
                    Toast.makeText(this@MainActivity, "已切换到多号模式", Toast.LENGTH_SHORT).show()
                } else {
                    configManager.saveRunMode(Constants.MODE_FREE)
                    Toast.makeText(this@MainActivity, "已切换到自由模式", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    /** 根据 Spinner 选择显隐账号卡片和运行设置 */
    private fun updateRunModeVisibility(spinnerIndex: Int) {
        val isMultiAccount = spinnerIndex == 1
        binding.cardMultiAccount.visibility = if (isMultiAccount) android.view.View.VISIBLE else android.view.View.GONE
        binding.cardRunSettings.visibility = if (isMultiAccount) android.view.View.VISIBLE else android.view.View.GONE
    }

    /**
     * 设置按钮点击事件
     */
    private fun setupButtons() {
        // 开启/关闭悬浮球按钮
        binding.btnFloatingWindow.setOnClickListener {
            toggleFloatingWindow()
        }

        // 运行脚本按钮（支持切换运行/停止）
        binding.btnRunScript.setOnClickListener {
            if (!checkAccessibilityPermission()) {
                showPermissionDialog(Constants.PERMISSION_ACCESSIBILITY)
            } else if (isRunning) {
                stopScript()
            } else {
                startScript()
            }
        }
        
        // 添加账号按钮
        binding.btnAddAccount.setOnClickListener {
            showAddAccountDialog()
        }
        
        // 循环运行开关
        binding.switchLoopRun.setOnCheckedChangeListener { _, isChecked ->
            isLoopRun = isChecked
            ConfigManager.getInstance().saveLoopRun(isChecked)
            updateLoopIntervalVisibility()
        }
        
        // 循环间隔时间
        binding.etLoopInterval.setOnEditorActionListener { _, _, _ ->
            val interval = binding.etLoopInterval.text.toString().toIntOrNull() ?: 60
            loopInterval = interval
            ConfigManager.getInstance().saveLoopInterval(interval)
            false
        }
    }

    /**
     * 切换悬浮球开关
     * 开启时同时提前请求截图权限（避免运行脚本时才弹窗）
     */
    private fun toggleFloatingWindow() {
        if (!isFloatingWindowShowing) {
            // ★ 前置检查：无障碍服务必须开启
            if (!checkAccessibilityPermission()) {
                showPermissionDialog(Constants.PERMISSION_ACCESSIBILITY)
                return
            }
            if (!checkFloatingWindowPermission()) {
                showPermissionDialog(Constants.PERMISSION_FLOATING_WINDOW)
                return
            }
            // 提前请求截图权限（如果还没就绪）
            val service = GameAccessibilityService.getInstance()
            if (service != null && !service.isScreenCaptureReady()) {
                Toast.makeText(this, "请先授权截图权限", Toast.LENGTH_SHORT).show()
                requestScreenCapturePermission()
                // 授权回调 onActivityResult 里再 startFloating
                return
            }
            startFloatingBallNow()
        } else {
            stopService(Intent(this, FloatingService::class.java))
            isFloatingWindowShowing = false
            binding.btnFloatingWindow.text = "开启悬浮球"
            Toast.makeText(this, "悬浮球已关闭", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startFloatingBallNow() {
        startService(Intent(this, FloatingService::class.java))
        isFloatingWindowShowing = true
        binding.btnFloatingWindow.text = "关闭悬浮球"
        Toast.makeText(this, "悬浮球已开启", Toast.LENGTH_SHORT).show()
    }

    /**
     * 任务勾选状态变化
     * 
     * 已移除互斥规则：日常/活动/副本可同时勾选，按 日常→活动→副本 顺序执行
     */
    private fun onTaskChecked(task: TaskItem, isChecked: Boolean) {
        val index = when (task.category) {
            TaskCategory.DAILY -> dailyTasks.indexOfFirst { it.id == task.id }
            TaskCategory.ACTIVITY -> activityTasks.indexOfFirst { it.id == task.id }
            else -> -1
        }
        
        if (index >= 0) {
            when (task.category) {
                TaskCategory.DAILY -> {
                    dailyTasks[index] = task.copy(isEnabled = isChecked)
                    configManager.saveDailyTasks(dailyTasks)
                }
                TaskCategory.ACTIVITY -> {
                    // 活动任务：主勾选 + 自动启用所有子选项（若用户未手动勾选过）
                    val updated = task.copy(isEnabled = isChecked)
                    activityTasks[index] = updated
                    configManager.saveActivityTasks(activityTasks)
                }
                TaskCategory.DUNGEON, TaskCategory.OTHER -> {}
            }
            
            val anySelected = dailyTasks.any { it.isEnabled } ||
                              activityTasks.any { it.isEnabled } ||
                              dungeonTasks.any { it.isEnabled }
            currentRunMode = if (anySelected) RunMode.ALL else RunMode.NONE
            
            updateCounts()
        }
    }
    
    /**
     * 副本挑战配置变化
     * 
     * 已移除互斥：可与日常/活动同时开启
     */
    private fun onDungeonConfigChange(dungeon: DungeonConfig, isEnabled: Boolean, count: Int) {
        val index = dungeonTasks.indexOfFirst { it.id == dungeon.id }
        if (index < 0) return
        
        dungeonTasks[index] = dungeon.copy(isEnabled = isEnabled, count = count)
        configManager.saveDungeonTasks(dungeonTasks)
        
        val anySelected = dailyTasks.any { it.isEnabled } ||
                          activityTasks.any { it.isEnabled } ||
                          dungeonTasks.any { it.isEnabled }
        currentRunMode = if (anySelected) RunMode.ALL else RunMode.NONE
        
        updateCounts()
    }

    // ==================== 权限检查 / 运行逻辑 ====================

    /**
     * 全选/取消全选日常任务
     */
    private fun toggleSelectAllDaily() {
        // ★ 动态判断当前是否"全选"，不依赖静态成员变量
        val allEnabled = dailyTasks.all { it.isEnabled }
        dailyTasks.forEach { task -> task.isEnabled = !allEnabled }
        dailyTaskAdapter.notifyDataSetChanged()

        configManager.saveDailyTasks(dailyTasks)
        updateCounts()
        updateSelectAllButton()
    }

    /**
     * 更新全选按钮显示状态（动态计算）
     */
    private fun updateSelectAllButton() {
        val allEnabled = dailyTasks.isNotEmpty() && dailyTasks.all { it.isEnabled }
        binding.btnSelectAllDaily.text = if (allEnabled) "取消全选" else "全选"
    }
    
    /**
     * 更新循环间隔输入框的显示状态
     */
    private fun updateLoopIntervalVisibility() {
        binding.etLoopInterval.visibility = if (isLoopRun) View.VISIBLE else View.GONE
    }

    /**
     * 设置 Tab 导航切换 ViewFlipper 页面
     */
    private fun setupTabLayout() {
        binding.tabLayout.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab?) {
                tab?.let { binding.viewFlipper.displayedChild = it.position }
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
        })
    }

    /**
     * 更新计数显示
     */
    private fun updateCounts() {
        val dailySelected = dailyTasks.count { it.isEnabled }
        binding.tvDailyCount.text = "(已选 $dailySelected/${dailyTasks.size})"
        
        val activitySelected = activityTasks.count { it.isEnabled }
        binding.tvActivityCount.text = "(已选 $activitySelected/${activityTasks.size})"
        
        val dungeonSelected = dungeonTasks.count { it.isEnabled }
        binding.tvDungeonCount.text = "(已选 $dungeonSelected/${dungeonTasks.size})"
        
        val enabledAccountCount = accountGroups.filter { it.isEnabled }.sumOf { it.accountCount() }
        binding.tvAccountCount.text = "(已添加 ${accountGroups.size}组 · $enabledAccountCount 个账号)"

        // 显示/隐藏账号列表提示
        binding.tvBatchAddHint.visibility = if (accountGroups.isEmpty()) View.VISIBLE else View.GONE

        // 同步更新全选按钮状态
        updateSelectAllButton()
    }

    /**
     * 检查悬浮窗权限
     */
    private fun checkFloatingWindowPermission(): Boolean {
        return Settings.canDrawOverlays(this)
    }

    /**
     * 检查无障碍服务权限
     */
    private fun checkAccessibilityPermission(): Boolean {
        return GameAccessibilityService.isConnected()
    }

    /**
     * 显示权限提示对话框
     */
    private fun showPermissionDialog(permissionType: String) {
        val (title, message, intent) = when (permissionType) {
            Constants.PERMISSION_FLOATING_WINDOW -> Triple(
                getString(R.string.permission_floating_title),
                getString(R.string.permission_floating_message),
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
            Constants.PERMISSION_ACCESSIBILITY -> Triple(
                getString(R.string.permission_accessibility_title),
                getString(R.string.permission_accessibility_message),
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            )
            else -> return
        }
        
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.permission_go_settings) { _, _ ->
                startActivity(intent)
            }
            .setNegativeButton(R.string.permission_cancel, null)
            .show()
    }

    /**
     * 启动脚本执行
     */
    private fun startScript() {
        // 0. 无障碍服务必须已连接
        val service = GameAccessibilityService.getInstance()
        if (service == null) {
            Toast.makeText(this, "无障碍服务未启动，请在系统设置中开启", Toast.LENGTH_LONG).show()
            return
        }

        // ★ 兜底保存所有配置（防止快速操作导致遗漏保存）
        configManager.saveDailyTasks(dailyTasks)
        configManager.saveActivityTasks(activityTasks)
        configManager.saveDungeonTasks(dungeonTasks)

        // 1. 检查是否有勾选的任务
        val hasDailyTasks = dailyTasks.any { it.isEnabled }
        val hasActivityTasks = activityTasks.any { it.isEnabled }
        val hasDungeonTasks = dungeonTasks.any { it.isEnabled }
        if (!hasDailyTasks && !hasActivityTasks && !hasDungeonTasks) {
            Toast.makeText(this, R.string.hint_select_tasks, Toast.LENGTH_SHORT).show()
            return
        }

        // 2. 获取当前运行模式
        val runMode = configManager.getRunMode()

        // 3. 多号模式下检查是否有账号
        if (runMode == Constants.MODE_MULTI_ACCOUNT) {
            val enabledAccounts = configManager.getEnabledAccounts()
            if (enabledAccounts.isEmpty()) {
                Toast.makeText(this, "多号模式需要至少一组启用的账号", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // ========== 先更新 UI（用户立即看到按钮变停止） ==========
        binding.cardStatus.visibility = View.VISIBLE
        binding.tvStatus.text = getString(R.string.status_running)
        binding.progressBar.visibility = View.VISIBLE
        binding.progressBar.progress = 0
        binding.btnRunScript.text = getString(R.string.btn_stop_script)
        isRunning = true

        // ========== 构建并发送启动广播 ==========
        val intent = Intent(Constants.ACTION_START_SCRIPT)
        intent.putExtra("daily_tasks", dailyTasks.filter { it.isEnabled }.map { it.id }.toTypedArray())
        intent.putExtra("activities", activityTasks.filter { it.isEnabled }.map { it.id }.toTypedArray())

        if (runMode == Constants.MODE_MULTI_ACCOUNT) {
            val enabledAccounts = configManager.getEnabledAccounts()
            val accountJsonList = enabledAccounts.map { account ->
                "{\"username\":\"${account.username}\",\"password\":\"${account.password}\"}"
            }
            intent.putExtra("accounts_json", accountJsonList.toTypedArray())
        } else {
            intent.putExtra("accounts_json", emptyArray<String>())
        }

        val dungeonConfigs = dungeonTasks.filter { it.isEnabled }.associate { it.id to it.count }
        intent.putExtra("dungeon_configs", HashMap(dungeonConfigs))

        // ✅ 活动子选项：activityId → List<subOptionId>
        val activityOptionsMap = activityTasks
            .filter { it.isEnabled && it.subOptions.isNotEmpty() }
            .associate { task ->
                task.id to task.subOptions.filter { it.isEnabled }.map { it.id }
            }
        // Gson 序列化（已 import com.google.gson.Gson）
        intent.putExtra("activity_options_json", com.google.gson.Gson().toJson(activityOptionsMap))

        // ★ 自由模式强制不循环，runOnce 完自动 kill 游戏进程；只有多号模式才受循环开关控制
        intent.putExtra("is_loop_run", runMode != Constants.MODE_FREE && isLoopRun)
        intent.putExtra("loop_interval", loopInterval)
        intent.putExtra("run_mode", runMode)

        sendBroadcast(intent)

        // ========== 截图：优先 Root 免弹窗 ==========
        if (!service.isScreenCaptureReady()) {
            val rootOk = service.quickInitScreenCapture()
            if (rootOk) {
                Log.d(TAG, "✅ Root 截图就绪，免弹窗启动")
            } else {
                Log.d(TAG, "无 root，请求 MediaProjection 权限")
                requestScreenCapturePermission()
            }
        }

        // ========== 切后台，让游戏成为前台 ==========
        val modeText = if (runMode == Constants.MODE_FREE) "自由模式" else "多号模式"
        Toast.makeText(this, "已启动脚本 ($modeText)", Toast.LENGTH_SHORT).show()
        moveTaskToBack(true)

        // ========== 最后：启动悬浮球 ==========
        if (!isFloatingWindowShowing) {
            if (checkFloatingWindowPermission()) {
                startService(Intent(this, FloatingService::class.java))
                isFloatingWindowShowing = true
            } else {
                // ★ 无权限时弹出权限请求（之前静默跳过了！）
                Log.w(TAG, "无悬浮窗权限，弹出请求")
                showPermissionDialog(Constants.PERMISSION_FLOATING_WINDOW)
            }
        }
    }

    /**
     * 将 UI 重置到"未运行"状态
     */
    private fun resetRunUI() {
        runOnUiThread {
            binding.tvStatus.text = getString(R.string.status_stopped)
            binding.progressBar.visibility = View.GONE
            binding.btnRunScript.text = getString(R.string.btn_run_script)
            isRunning = false
        }
    }

    /**
     * 停止脚本执行
     */
    /**
     * 请求截图权限
     */
    private fun requestScreenCapturePermission() {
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
                val service = GameAccessibilityService.getInstance()
                if (service != null) {
                    val success = service.initScreenCapture(resultCode, data)
                    if (success) {
                        Toast.makeText(this, "截图权限已授权", Toast.LENGTH_SHORT).show()
                        // 如果用户刚才点的是悬浮球按钮（悬浮球还没开），现在开
                        if (!isFloatingWindowShowing) {
                            startFloatingBallNow()
                        }
                        // 如果用户刚才点的是运行脚本（startScript 在 initScreenCapture 等待时已 return），重进
                        if (!isRunning) {
                            startScript()
                        }
                    } else {
                        Toast.makeText(this, "截图服务初始化失败", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Log.e(TAG, "GameAccessibilityService 实例为 null")
                    Toast.makeText(this, "无障碍服务未启动", Toast.LENGTH_SHORT).show()
                }
            } else {
                Log.w(TAG, "截图权限被拒绝")
                Toast.makeText(this, "截图权限被拒绝，图像识别功能将不可用", Toast.LENGTH_LONG).show()
                // 权限被拒绝后也尝试开悬浮球（没有截图也能运行）
                if (!isFloatingWindowShowing && checkFloatingWindowPermission()) {
                    startFloatingBallNow()
                }
            }
        }
    }
    
    /**
     * 停止脚本执行（彻底停止所有进程）
     */
    private fun stopScript() {
        Toast.makeText(this, "正在停止所有进程...", Toast.LENGTH_SHORT).show()

        // 1. 发送停止广播 → GameAccessibilityService.stopExecution()
        //    内部会停 TaskRunner + 截图服务 + 协程
        sendBroadcast(Intent(Constants.ACTION_STOP_SCRIPT))

        // 2. 停止悬浮窗服务
        try {
            stopService(Intent(this, FloatingService::class.java))
            Log.d(TAG, "悬浮窗服务已停止")
        } catch (e: Exception) {
            Log.w(TAG, "停止悬浮窗服务异常: ${e.message}")
        }

        // 3. 停止截图服务（双保险）
        try {
            stopService(Intent(this, ScreenCaptureForegroundService::class.java))
        } catch (_: Exception) {}

        // 4. 重置 UI
        resetRunUI()
    }

    /**
     * 添加账号组对话框（纯代码 AlertDialog，无需 XML layout）
     */
    private fun showAddAccountDialog() {
        val context = this
        val etBase = EditText(context).apply { hint = "基础账号名，如 test" }
        val etSuffix = EditText(context).apply { hint = "后缀模式，如 01-100 或 a,b,c" }
        val etPassword = EditText(context).apply { hint = "密码（可选）" }
        val etRemark = EditText(context).apply { hint = "备注（可选）" }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
            addView(etBase)
            addView(etSuffix)
            addView(etPassword)
            addView(etRemark)
        }

        AlertDialog.Builder(this)
            .setTitle("添加账号组")
            .setView(container as View)
            .setPositiveButton("保存") { _, _ ->
                val base = etBase.text.toString().trim()
                val suffix = etSuffix.text.toString().trim()
                val password = etPassword.text.toString().trim()
                val remark = etRemark.text.toString().trim()

                if (base.isEmpty()) {
                    Toast.makeText(this, "基础账号名不能为空", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val displayName = if (suffix.isNotEmpty()) "$base$suffix" else base
                val group = AccountGroup(
                    displayName = displayName,
                    baseUsername = base,
                    suffixPattern = suffix.ifBlank { "0" },
                    password = password,
                    remark = remark,
                    isEnabled = true
                )
                configManager.addAccountGroup(group)
                accountGroups.add(group)
                accountAdapter.updateData(accountGroups)
                updateCounts()
                Toast.makeText(this, "已添加账号组（约${group.accountCount()}个账号）", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 编辑账号组
     */
    private fun showEditAccountGroupDialog(group: AccountGroup) {
        val etBase = EditText(this).apply { hint = "基础账号名"; setText(group.baseUsername) }
        val etSuffix = EditText(this).apply { hint = "后缀模式"; setText(group.suffixPattern) }
        val etPassword = EditText(this).apply { hint = "密码"; setText(group.password) }
        val etRemark = EditText(this).apply { hint = "备注"; setText(group.remark) }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
            addView(etBase)
            addView(etSuffix)
            addView(etPassword)
            addView(etRemark)
        }

        AlertDialog.Builder(this)
            .setTitle("编辑账号组")
            .setView(container as View)
            .setPositiveButton("保存") { _, _ ->
                val base = etBase.text.toString().trim()
                val suffix = etSuffix.text.toString().trim()

                if (base.isEmpty()) {
                    Toast.makeText(this, "基础账号名不能为空", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val updated = group.copy(
                    displayName = if (suffix.isNotEmpty()) "$base$suffix" else base,
                    baseUsername = base,
                    suffixPattern = suffix.ifBlank { "0" },
                    password = etPassword.text.toString().trim(),
                    remark = etRemark.text.toString().trim()
                )
                configManager.updateAccountGroup(updated)
                val idx = accountGroups.indexOfFirst { it.id == group.id }
                if (idx >= 0) {
                    accountGroups[idx] = updated
                    accountAdapter.updateData(accountGroups)
                    updateCounts()
                }
                Toast.makeText(this, "✅ 账号组已更新", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 删除账号组（整组删除）
     */
    private fun showDeleteAccountGroupDialog(group: AccountGroup) {
        val count = group.accountCount()
        AlertDialog.Builder(this)
            .setTitle("删除账号组")
            .setMessage("确定要删除「${group.displayName}」吗？\n\n将同时删除组内的 $count 个账号。")
            .setPositiveButton("删除") { _, _ ->
                configManager.removeAccountGroup(group.id)
                accountGroups.removeAll { it.id == group.id }
                accountAdapter.updateData(accountGroups)
                updateCounts()
                Toast.makeText(this, "账号组已删除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // 监听脚本停止广播，同步重置 UI
    private val scriptStopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Constants.ACTION_SCRIPT_STOPPED -> resetRunUI()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateAccessibilityStatus()
        syncScriptRunningState()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(Constants.ACTION_SCRIPT_STOPPED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(scriptStopReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(scriptStopReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        try { unregisterReceiver(scriptStopReceiver) } catch (_: Exception) {}
    }
    
    /**
     * 同步脚本运行状态
     * 
     * 从 GameAccessibilityService 获取实际运行状态，更新 UI
     */
    private fun syncScriptRunningState() {
        val service = GameAccessibilityService.getInstance()
        val actuallyRunning = service?.isScriptRunning() ?: false
        
        if (actuallyRunning != isRunning) {
            isRunning = actuallyRunning
            if (isRunning) {
                // 脚本正在运行
                binding.cardStatus.visibility = View.VISIBLE
                binding.tvStatus.text = getString(R.string.status_running)
                binding.progressBar.visibility = View.VISIBLE
                binding.btnRunScript.text = getString(R.string.btn_stop_script)
            } else {
                // 脚本已停止
                binding.tvStatus.text = getString(R.string.status_stopped)
                binding.progressBar.visibility = View.GONE
                binding.btnRunScript.text = getString(R.string.btn_run_script)
            }
        }
    }


    // root权限 — 强制获取
    private fun checkAndRequestRoot() {
        // 已授权过 → 直接跳过，不弹窗 ✅
        if (RootUtils.isRootAuthorized()) {
            Log.d(TAG, "✅ Root 已授权过，跳过请求")
            return
        }

        GlobalScope.launch(Dispatchers.IO) {
            // 设备没 root 二进制 → 无法继续
            if (!RootUtils.isDeviceRooted()) {
                withContext(Dispatchers.Main) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("⚠️ 设备未 Root")
                        .setMessage("本应用需要 Root 权限才能正常运行。\n请先 root 设备后再使用。")
                        .setPositiveButton("退出") { _, _ -> finishAffinity() }
                        .setCancelable(false)
                        .show()
                }
                return@launch
            }

            // 触发 su 命令 → Magisk/SuperSU 弹系统授权框
            val granted = RootUtils.requestRootPermission()
            Log.d(TAG, "Root 授权结果: $granted")

            withContext(Dispatchers.Main) {
                if (granted) {
                    RootUtils.saveRootAuthorized()  // ← 持久化，下次不再请求
                    Toast.makeText(this@MainActivity, "✅ Root 授权成功", Toast.LENGTH_SHORT).show()
                } else {
                    // 拒绝授权 → 退出（下次打开继续请求）
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("❌ Root 授权失败")
                        .setMessage("Root 权限是本应用必要条件。\n\n请在 Magisk 中授权后重新打开 App。")
                        .setPositiveButton("退出应用") { _, _ -> finishAffinity() }
                        .setCancelable(false)
                        .show()
                }
            }
        }
    }


}

/**
 * 运行模式枚举（已简化：不再互斥，日常/活动/副本可同时配置）
 */
enum class RunMode {
    NONE,   // 未选择任何任务
    ALL     // 统一 ALL 模式，按 日常→活动→副本 顺序执行
}