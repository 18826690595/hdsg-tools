package com.gameauto

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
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
import com.gameauto.model.*
import com.gameauto.utils.RootUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.widget.EditText
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import org.opencv.android.OpenCVLoader

import com.gameauto.pages.BasePage
import com.gameauto.utils.OcrHelper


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
    private var accounts: MutableList<Account> = mutableListOf()
    
    // 状态
    private var isRunning = false
    private var isFloatingWindowShowing = false
    private var isAllDailySelected = true  // 默认全选状态
    
    // 循环运行设置
    private var isLoopRun = false          // 是否循环运行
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
        
        // 更新计数显示
        updateCounts()
        
        // 检查无障碍服务状态
        checkAccessibilityService()

        // 初始化文字识别库
        // 异步初始化 OCR
        lifecycleScope.launch(Dispatchers.IO) {
            OcrHelper.init(this@MainActivity)
        }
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
        
        // 加载账号列表
        accounts = configManager.getAccounts().toMutableList()
        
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
        binding.rvActivityTasks.layoutManager = LinearLayoutManager(this)
        binding.rvActivityTasks.adapter = activityTaskAdapter
        
        // 副本挑战列表 - 单列布局（带次数输入）
        dungeonAdapter = DungeonAdapter(dungeonTasks) { dungeon, isEnabled, count ->
            onDungeonConfigChange(dungeon, isEnabled, count)
        }
        binding.rvDungeonTasks.layoutManager = LinearLayoutManager(this)
        binding.rvDungeonTasks.adapter = dungeonAdapter
        
        // 账号列表
        accountAdapter = AccountAdapter(accounts) { account, action ->
            onAccountAction(account, action)
        }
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
     * 设置运行模式选择
     */
    private fun setupRunMode() {
        // 加载保存的模式
        val savedMode = configManager.getRunMode()
        if (savedMode == Constants.MODE_MULTI_ACCOUNT) {
            binding.rbMultiAccountMode.isChecked = true
            binding.cardMultiAccount.visibility = android.view.View.VISIBLE
        } else {
            binding.rbFreeMode.isChecked = true
            binding.cardMultiAccount.visibility = android.view.View.GONE
        }
        
        // 模式切换监听
        binding.rgRunMode.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbFreeMode -> {
                    // 自由模式：隐藏多账号卡片
                    binding.cardMultiAccount.visibility = android.view.View.GONE
                    configManager.saveRunMode(Constants.MODE_FREE)
                    Toast.makeText(this, "已切换到自由模式", Toast.LENGTH_SHORT).show()
                }
                R.id.rbMultiAccountMode -> {
                    // 多号模式：显示多账号卡片
                    binding.cardMultiAccount.visibility = android.view.View.VISIBLE
                    configManager.saveRunMode(Constants.MODE_MULTI_ACCOUNT)
                    Toast.makeText(this, "已切换到多号模式", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * 设置按钮点击事件
     */
    private fun setupButtons() {
        // 开启悬浮窗按钮
        binding.btnFloatingWindow.setOnClickListener {
            if (!checkFloatingWindowPermission()) {
                showPermissionDialog(Constants.PERMISSION_FLOATING_WINDOW)
            } else {
                startFloatingWindow()
            }
        }
        
        // 运行脚本按钮（支持切换运行/停止）
        binding.btnRunScript.setOnClickListener {
            if (!checkAccessibilityPermission()) {
                showPermissionDialog(Constants.PERMISSION_ACCESSIBILITY)
            } else if (isRunning) {
                // 正在运行，点击停止
                stopScript()
            } else {
                // 未运行，点击启动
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
     * 任务勾选状态变化
     * 
     * 互斥规则：
     * - 副本挑战与日常任务/活动配置不能同时开启
     * - 日常任务和活动配置可以同时开启
     * - 副本挑战与其他（除账号配置）互斥
     */
    private fun onTaskChecked(task: TaskItem, isChecked: Boolean) {
        val index = when (task.category) {
            TaskCategory.DAILY -> dailyTasks.indexOfFirst { it.id == task.id }
            TaskCategory.ACTIVITY -> activityTasks.indexOfFirst { it.id == task.id }
            else -> -1
        }
        
        if (index >= 0) {
            // 检查互斥规则：如果开启日常/活动，需要关闭副本挑战
            if (isChecked && currentRunMode == RunMode.DUNGEON) {
                showMutexWarning("副本挑战")
                return
            }
            
            when (task.category) {
                TaskCategory.DAILY -> {
                    dailyTasks[index] = task.copy(isEnabled = isChecked)
                    configManager.saveDailyTasks(dailyTasks)
                    
                    // 更新运行模式
                    val hasDailySelected = dailyTasks.any { it.isEnabled }
                    val hasActivitySelected = activityTasks.any { it.isEnabled }
                    if (hasDailySelected || hasActivitySelected) {
                        currentRunMode = RunMode.DAILY_ACTIVITY
                    } else {
                        currentRunMode = RunMode.NONE
                    }
                }
                TaskCategory.ACTIVITY -> {
                    activityTasks[index] = task.copy(isEnabled = isChecked)
                    configManager.saveActivityTasks(activityTasks)
                    
                    // 更新运行模式
                    val hasDailySelected = dailyTasks.any { it.isEnabled }
                    val hasActivitySelected = activityTasks.any { it.isEnabled }
                    if (hasDailySelected || hasActivitySelected) {
                        currentRunMode = RunMode.DAILY_ACTIVITY
                    } else {
                        currentRunMode = RunMode.NONE
                    }
                }
                TaskCategory.DUNGEON, TaskCategory.OTHER -> {
                    // 副本和扩展任务通过 onDungeonToggle 处理
                }
            }
            updateCounts()
            updateRunModeIndicator()
        }
    }
    
    /**
     * 副本挑战配置变化
     * 
     * 互斥规则：开启副本挑战时，自动关闭所有日常任务和活动配置
     * 
     * @param dungeon 副本配置
     * @param isEnabled 是否启用
     * @param count 挑战次数
     */
    private fun onDungeonConfigChange(dungeon: DungeonConfig, isEnabled: Boolean, count: Int) {
        val index = dungeonTasks.indexOfFirst { it.id == dungeon.id }
        if (index < 0) return
        
        if (isEnabled) {
            // 检查是否有日常/活动任务已开启
            val hasDailySelected = dailyTasks.any { it.isEnabled }
            val hasActivitySelected = activityTasks.any { it.isEnabled }
            
            if (hasDailySelected || hasActivitySelected) {
                showMutexWarning("日常任务/活动配置")
                // 回滚 UI 状态
                dungeonAdapter.updateData(dungeonTasks)
                return
            }
            
            // 开启副本挑战
            dungeonTasks[index] = dungeon.copy(isEnabled = true, count = count)
            currentRunMode = RunMode.DUNGEON
        } else {
            // 关闭副本挑战
            dungeonTasks[index] = dungeon.copy(isEnabled = false, count = count)
            
            // 检查是否还有其他副本开启
            val hasOtherDungeon = dungeonTasks.any { it.isEnabled }
            if (!hasOtherDungeon) {
                currentRunMode = RunMode.NONE
            }
        }
        
        configManager.saveDungeonTasks(dungeonTasks)
        updateCounts()
        updateRunModeIndicator()
    }
    
    /**
     * 显示互斥警告提示
     */
    private fun showMutexWarning(conflictType: String) {
        AlertDialog.Builder(this)
            .setTitle("互斥提示")
            .setMessage("副本挑战与${conflictType}不能同时开启\n\n请先关闭${conflictType}再开启副本挑战")
            .setPositiveButton("知道了", null)
            .show()
    }
    
    /**
     * 更新运行模式指示器
     */
    private fun updateRunModeIndicator() {
        val modeText = when (currentRunMode) {
            RunMode.NONE -> "未选择任务"
            RunMode.DAILY_ACTIVITY -> "日常任务 + 活动配置"
            RunMode.DUNGEON -> "副本挑战模式"
        }
        // 可以在 UI 上显示当前模式
        // binding.tvCurrentMode.text = modeText
    }

    /**
     * 账号操作
     */
    private fun onAccountAction(account: Account, action: AccountAdapter.Action) {
        when (action) {
            AccountAdapter.Action.EDIT -> showEditAccountDialog(account)
            AccountAdapter.Action.DELETE -> showDeleteAccountDialog(account)
            AccountAdapter.Action.ENABLE -> {
                val index = accounts.indexOfFirst { it.id == account.id }
                if (index >= 0) {
                    accounts[index] = account.copy(isEnabled = !account.isEnabled)
                    configManager.saveAccounts(accounts)
                    accountAdapter.updateData(accounts)
                    updateCounts()
                }
            }
        }
    }

    /**
     * 全选/取消全选日常任务
     */
    private fun toggleSelectAllDaily() {
        isAllDailySelected = !isAllDailySelected
        
        // 更新所有日常任务的勾选状态
        dailyTasks.forEach { task ->
            task.isEnabled = isAllDailySelected
        }
        dailyTaskAdapter.notifyDataSetChanged()
        
        // 保存配置
        configManager.saveDailyTasks(dailyTasks)
        
        // 更新全选按钮显示
        updateSelectAllButton()
        
        // 更新计数
        updateCounts()
    }
    
    /**
     * 更新全选按钮显示状态
     */
    private fun updateSelectAllButton() {
        // 更新全选按钮的文字显示
        binding.btnSelectAllDaily.text = if (isAllDailySelected) "取消全选" else "全选"
    }
    
    /**
     * 更新循环间隔输入框的显示状态
     */
    private fun updateLoopIntervalVisibility() {
        binding.etLoopInterval.visibility = if (isLoopRun) View.VISIBLE else View.GONE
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
        
        val accountCount = accounts.count { it.isEnabled }
        binding.tvAccountCount.text = "(已添加 $accountCount 个账号)"
        
        // 显示/隐藏账号列表提示
        binding.tvBatchAddHint.visibility = if (accounts.isEmpty()) View.VISIBLE else View.GONE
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
     * 启动悬浮窗
     */
    private fun startFloatingWindow() {
        if (!isFloatingWindowShowing) {
            startService(Intent(this, FloatingService::class.java))
            isFloatingWindowShowing = true
            binding.btnFloatingWindow.text = "关闭悬浮窗"
            Toast.makeText(this, "悬浮窗已开启", Toast.LENGTH_SHORT).show()
        } else {
            stopService(Intent(this, FloatingService::class.java))
            isFloatingWindowShowing = false
            binding.btnFloatingWindow.text = getString(R.string.btn_floating_window)
            Toast.makeText(this, "悬浮窗已关闭", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 启动脚本执行
     */
    private fun startScript() {
        // 检查是否有勾选的任务
        val hasDailyTasks = dailyTasks.any { it.isEnabled }
        val hasActivityTasks = activityTasks.any { it.isEnabled }
        val hasDungeonTasks = dungeonTasks.any { it.isEnabled }
        
        if (!hasDailyTasks && !hasActivityTasks && !hasDungeonTasks) {
            Toast.makeText(this, R.string.hint_select_tasks, Toast.LENGTH_SHORT).show()
            return
        }
        
        // 获取当前运行模式
        val runMode = configManager.getRunMode()
        
        // 多号模式下检查是否有账号
        if (runMode == Constants.MODE_MULTI_ACCOUNT) {
            val enabledAccounts = accounts.filter { it.isEnabled }
            if (enabledAccounts.isEmpty()) {
                Toast.makeText(this, "多号模式需要至少一个启用的账号", Toast.LENGTH_SHORT).show()
                return
            }
        }
        
        // 请求截图权限（用于图像识别）
        val service = GameAccessibilityService.getInstance()
        if (service?.isScreenCaptureReady() != true) {
            Log.d(TAG, "截图服务未初始化，请求权限...")
            requestScreenCapturePermission()
            // 等待用户授权后再启动脚本
            return
        }
        
        // 显示状态卡片
        binding.cardStatus.visibility = View.VISIBLE
        binding.tvStatus.text = getString(R.string.status_running)
        binding.progressBar.visibility = View.VISIBLE
        binding.progressBar.progress = 0
        
        // 更新按钮状态
        binding.btnRunScript.text = getString(R.string.btn_stop_script)
        isRunning = true
        
        // 发送启动脚本 Intent
        val intent = Intent(Constants.ACTION_START_SCRIPT)
        intent.putExtra("daily_tasks", dailyTasks.filter { it.isEnabled }.map { it.id }.toTypedArray())
        intent.putExtra("activities", activityTasks.filter { it.isEnabled }.map { it.id }.toTypedArray())
        
        // 根据运行模式传递账号
        if (runMode == Constants.MODE_MULTI_ACCOUNT) {
            // 将账号信息序列化为 JSON 传递
            val accountJsonList = accounts.filter { it.isEnabled }.map { account ->
                "{\"username\":\"${account.username}\",\"password\":\"${account.password}\"}"
            }
            intent.putExtra("accounts_json", accountJsonList.toTypedArray())
        } else {
            intent.putExtra("accounts_json", emptyArray<String>())
        }
        
        // 添加副本挑战配置（ID + 次数）
        val dungeonConfigs = dungeonTasks.filter { it.isEnabled }.associate { it.id to it.count }
        intent.putExtra("dungeon_configs", HashMap(dungeonConfigs))
        
        // 添加循环运行设置
        intent.putExtra("is_loop_run", isLoopRun)
        intent.putExtra("loop_interval", loopInterval)
        
        // 添加运行模式
        intent.putExtra("run_mode", runMode)
        
        sendBroadcast(intent)
        
        val modeText = if (runMode == Constants.MODE_FREE) "自由模式" else "多号模式"
        Toast.makeText(this, "已启动脚本 ($modeText)", Toast.LENGTH_SHORT).show()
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
                // 初始化截图服务
                val service = GameAccessibilityService.getInstance()
                if (service != null) {
                    val success = service.initScreenCapture(resultCode, data)
                    if (success) {
                        Toast.makeText(this, "截图服务初始化成功", Toast.LENGTH_SHORT).show()
                        // 自动启动脚本
                        startScript()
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
            }
        }
    }
    
    private fun stopScript() {
        // 发送停止脚本 Intent
        val intent = Intent(Constants.ACTION_STOP_SCRIPT)
        sendBroadcast(intent)
        
        // 更新 UI
        binding.tvStatus.text = getString(R.string.status_stopped)
        binding.progressBar.visibility = View.GONE
        binding.btnRunScript.text = getString(R.string.btn_run_script)
        isRunning = false
        
        Toast.makeText(this, R.string.msg_script_stopped, Toast.LENGTH_SHORT).show()
    }

    /**
     * 显示添加账号对话框
     */
    private fun showAddAccountDialog() {
        // TODO: 实现添加账号对话框
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_account, null)
        
        AlertDialog.Builder(this)
            .setTitle("添加账号")
            .setView(dialogView)
            .setPositiveButton(R.string.btn_save) { _, _ ->
                // 获取输入
                val username = dialogView.findViewById<android.widget.EditText>(R.id.etUsername)?.text?.toString() ?: ""
                val password = dialogView.findViewById<android.widget.EditText>(R.id.etPassword)?.text?.toString() ?: ""
                val suffix = dialogView.findViewById<android.widget.EditText>(R.id.etSuffix)?.text?.toString() ?: ""
                val remark = dialogView.findViewById<android.widget.EditText>(R.id.etRemark)?.text?.toString() ?: ""
                
                // 处理批量添加
                if (suffix.contains("-") || suffix.contains(",")) {
                    val config = BatchAccountConfig(
                        baseUsername = username,
                        suffixPattern = suffix,
                        password = password,
                        startOrder = accounts.size + 1
                    )
                    val newAccounts = config.generateAccounts()
                    accounts.addAll(newAccounts)
                } else {
                    // 单个账号
                    val account = Account(
                        username = "$username$suffix",
                        password = password,
                        suffix = suffix,
                        remark = remark,
                        order = accounts.size + 1
                    )
                    accounts.add(account)
                }
                
                configManager.saveAccounts(accounts)
                accountAdapter.updateData(accounts)
                updateCounts()
                Toast.makeText(this, "账号已添加", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    /**
     * 显示编辑账号对话框
     */
    private fun showEditAccountDialog(account: Account) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_account, null)

        val etUsername = dialogView.findViewById<EditText>(R.id.etUsername)
        val etSuffix = dialogView.findViewById<EditText>(R.id.etSuffix)
        val etPassword = dialogView.findViewById<EditText>(R.id.etPassword)
        val etRemark = dialogView.findViewById<EditText>(R.id.etRemark)

        // 隐藏批量添加提示（编辑时不需要）
        val tvHint = dialogView.findViewById<TextView>(R.id.tvBatchHint)
        tvHint?.visibility = View.GONE

        // 填充当前账号数据
        etUsername.setText(account.username)
        etSuffix.setText(account.suffix)
        etPassword.setText(account.password)
        etRemark.setText(account.remark)

        AlertDialog.Builder(this)
            .setTitle("编辑账号")
            .setView(dialogView)
            .setPositiveButton("保存") { _, _ ->
                val username = etUsername.text.toString().trim()
                val suffix = etSuffix.text.toString().trim()
                val password = etPassword.text.toString().trim()
                val remark = etRemark.text.toString().trim()

                if (username.isEmpty()) {
                    Toast.makeText(this, "用户名不能为空", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                // 更新账号
                val updatedAccount = account.copy(
                    username = username,
                    suffix = suffix,
                    password = password,
                    remark = remark
                )

                val index = accounts.indexOfFirst { it.id == updatedAccount.id }
                if (index >= 0) {
                    accounts[index] = updatedAccount
                    configManager.saveAccounts(accounts)
                    accountAdapter.updateData(accounts)
                    updateCounts()
                    Toast.makeText(this, "✅ 账号已更新", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    /**
     * 显示删除账号确认对话框
     */
    private fun showDeleteAccountDialog(account: Account) {
        AlertDialog.Builder(this)
            .setTitle("删除账号")
            .setMessage("确定要删除账号 ${account.username} 吗？")
            .setPositiveButton("删除") { _, _ ->
                accounts.removeAll { it.id == account.id }
                configManager.saveAccounts(accounts)
                accountAdapter.updateData(accounts)
                updateCounts()
                Toast.makeText(this, "账号已删除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        // 从设置返回后重新检查无障碍服务状态
        updateAccessibilityStatus()
        // 检查悬浮窗权限状态，更新按钮文字
        if (isFloatingWindowShowing && !checkFloatingWindowPermission()) {
            isFloatingWindowShowing = false
            binding.btnFloatingWindow.text = getString(R.string.btn_floating_window)
        }
        // 同步脚本运行状态
        syncScriptRunningState()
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


    // root权限
    // MainActivity.kt - 修改 checkAndRequestRoot 方法
    private fun checkAndRequestRoot() {
        if (!RootUtils.isDeviceRooted()) {
            AlertDialog.Builder(this)
                .setTitle("需要 Root 权限")
                .setMessage("部分功能（如 ADB 输入）需要 root 权限才能使用。\n\n如果您已 root，请允许授权。")
                .setPositiveButton("授权") { _, _ ->
                    GlobalScope.launch(Dispatchers.IO) {
                        val granted = RootUtils.requestRootPermission()
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@MainActivity,
                                if (granted) "✅ Root 授权成功" else "❌ Root 授权失败",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                .setNegativeButton("跳过", null)
                .show()
        }
    }


}

/**
 * 运行模式枚举
 * 
 * 互斥规则：
 * - NONE: 无任务选中
 * - DAILY_ACTIVITY: 日常任务 + 活动配置（可共存）
 * - DUNGEON: 副本挑战（与 DAILY_ACTIVITY 互斥）
 */
enum class RunMode {
    NONE,           // 未选择任何任务
    DAILY_ACTIVITY, // 日常任务/活动配置模式
    DUNGEON         // 副本挑战模式
}