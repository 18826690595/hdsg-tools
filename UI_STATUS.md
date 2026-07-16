# UI 功能实现状态一览

> 本文档说明哪些 UI 功能已经实现，哪些需要你开发脚本逻辑。

---

## 📊 实现状态总览

| 模块 | UI 部分 | 脚本逻辑部分 | 状态 |
|------|---------|-------------|------|
| 任务勾选 | ✅ 已实现 | ❌ 需开发 | UI 可点击勾选，但执行逻辑是空方法 |
| 活动勾选 | ✅ 已实现 | ❌ 需开发 | 同上 |
| 多账号配置 | ✅ 已实现 | ❌ 需开发 | 可添加账号，但账号切换逻辑未实现 |
| 开启悬浮窗 | ✅ 已实现 | ✅ 已实现 | 权限检测 + 悬浮球显示 |
| 运行脚本 | ✅ 已实现 | ⚠️ 框架完成 | 广播发送/接收完成，执行方法是空 |
| 设置页面 | ✅ 已实现 | - | 关于作者显示完成 |

---

## 📁 res 目录需要动吗？

### ❌ 一般不需要修改
以下文件已定义好 UI 结构，**不需要修改**：

| 文件 | 作用 | 是否需要改 |
|------|------|-----------|
| `activity_main.xml` | 主界面布局 | ❌ 不需要（布局已固定） |
| `item_task.xml` | 任务项布局 | ❌ 不需要（勾选框+文字已固定） |
| `item_account.xml` | 账号项布局 | ❌ 不需要（账号名+按钮已固定） |
| `floating_button.xml` | 悬浮球布局 | ❌ 不需要 |
| `floating_control_panel.xml` | 控制面板布局 | ❌ 不需要 |
| `colors.xml` | 颜色定义 | ❌ 不需要 |
| `strings.xml` | 文字定义 | ⚠️ 可能需要（添加新提示文字） |
| `drawable/*.xml` | 图标资源 | ❌ 不需要 |

### ⚠️ 可能需要修改
| 文件 | 可能需要改的情况 |
|------|----------------|
| `strings.xml` | 添加新的提示文字、错误消息 |
| `dialog_add_account.xml` | 如果账号添加逻辑需要更多字段 |

---

## ✅ 已实现的功能示例

### 1. 任务勾选 + 保存状态（MainActivity.kt）

```kotlin
// ✅ 已实现：勾选状态回调
private fun onTaskChecked(task: TaskItem, isChecked: Boolean) {
    // 更新数据
    dailyTasks[index] = task.copy(isEnabled = isChecked)
    // 保存到 SharedPreferences
    configManager.saveDailyTasks(dailyTasks)
    // 更新计数显示
    updateCounts()
}
```

### 2. 权限检测 + 弹窗提示（MainActivity.kt）

```kotlin
// ✅ 已实现：检查悬浮窗权限
private fun checkFloatingWindowPermission(): Boolean {
    return Settings.canDrawOverlays(this)
}

// ✅ 已实现：检查无障碍权限
private fun checkAccessibilityPermission(): Boolean {
    val service = AccessibilityUtils.getAccessibilityService()
    return service?.isConnected() ?: false
}

// ✅ 已实现：显示权限弹窗
private fun showPermissionDialog(permissionType: String) {
    AlertDialog.Builder(this)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton("去设置") { _, _ -> startActivity(intent) }
        .setNegativeButton("取消", null)
        .show()
}
```

### 3. 发送广播启动脚本（MainActivity.kt）

```kotlin
// ✅ 已实现：发送启动命令
private fun startScript() {
    // 发送广播给 AccessibilityService
    val intent = Intent(Constants.ACTION_START_SCRIPT)
    intent.putExtra("daily_tasks", dailyTasks.filter { it.isEnabled }.map { it.id }.toTypedArray())
    intent.putExtra("activities", activityTasks.filter { it.isEnabled }.map { it.id }.toTypedArray())
    sendBroadcast(intent)
}
```

### 4. 接收广播并执行（GameAccessibilityService.kt）

```kotlin
// ✅ 已实现：广播接收器
private val commandReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
            Constants.ACTION_START_SCRIPT -> {
                val dailyTasks = intent.getStringArrayExtra("daily_tasks") ?: emptyArray()
                startExecution(dailyTasks, activities)
            }
            Constants.ACTION_STOP_SCRIPT -> {
                stopExecution()
            }
        }
    }
}
```

### 5. 完整的脚本执行示例（GameAccessibilityService.kt）

```kotlin
// ✅ 已实现：领取邮件任务（完整示例）
private suspend fun executeEmailTask(): Boolean {
    // 1. 找到邮件图标并点击
    val emailIcon = findNodeByText("邮件") ?: findNodeByDesc("邮件")
    if (emailIcon != null) {
        clickNode(emailIcon)
        delay(Constants.PAGE_LOAD_DELAY_MS)
        
        // 2. 点击领取按钮
        val claimBtn = findNodeByText("领取") ?: findNodeByText("全部领取")
        if (claimBtn != null) {
            clickNode(claimBtn)
            delay(Constants.CLICK_DELAY_MS)
            
            // 3. 关闭邮件页面
            goBackToHome()
            return true
        }
    }
    return false
}
```

---

## ❌ 需要你开发的脚本逻辑

### 1. GameAccessibilityService.kt - 任务执行方法

你需要修改的文件：`service/GameAccessibilityService.kt`

```kotlin
// ❌ 空方法，需要你实现
private suspend fun executeDailyTask(): Boolean {
    // TODO: 实现日常任务逻辑
    return performGenericTask("日常任务")  // ← 这是空实现
}

private suspend fun executeArenaTask(): Boolean {
    // TODO: 实现竞技场逻辑
    return performGenericTask("竞技场")  // ← 这是空实现
}

// ⚠️ 你需要根据 Python 脚本，填充这些方法的实现
private suspend fun executeTrialTowerTask(): Boolean {
    // Python 对照:
    // self.tap_by_percent(width=0.5, height=0.8)  # 点击挑战
    // self.tap_by_percent(width=0.6, height=0.85) # 点击出战
    
    // Kotlin 实现:
    tapPercent(0.5f, 0.8f)  // 点击挑战
    delay(1000)
    tapPercent(0.6f, 0.85f) // 点击出战
    delay(2000)
    return true
}
```

### 2. model/TaskItem.kt - 任务定义

你需要修改的文件：`model/TaskItem.kt`

```kotlin
// ❌ 任务 ID 和名称需要根据你的需求修改
enum class TaskType {
    // ⚠️ 添加你的任务类型
    DAILY_TRIAL_TOWER,    // 试炼之塔挑战3次
    DAILY_ARMY_COPY,      // 军团副本挑战2次
    DAILY_JINGZHOU,       // 守卫荆州挑战1次
    // ...
}
```

---

## 🔄 Python → Kotlin 开发对照

### 你需要修改的核心流程

```
┌─────────────────────────────────────────────────────────┐
│                   UI 触发流程                            │
├─────────────────────────────────────────────────────────┤
│  MainActivity.kt                                        │
│  ├─ btnRunScript.setOnClickListener {                  │
│  │   ├─ checkAccessibilityPermission()  ✅ 已实现      │
│  │   └─ sendBroadcast(START_SCRIPT)     ✅ 已实现      │
│  │   }                                                  │
│  ↓                                                      │
│  GameAccessibilityService.kt                            │
│  ├─ commandReceiver.onReceive()         ✅ 已实现      │
│  ├─ startExecution()                    ✅ 已实现      │
│  ├─ executeTasks()                      ✅ 已实现      │
│  ├─ executeSingleTask(task)             ✅ 已实现      │
│  │   └─ when (task.id) {                               │
│  │       "trial_tower" -> executeTrialTowerTask()      │
│  │       "arena" -> executeArenaTask()                 │
│  │       // ⚠️ 这里调用你实现的方法                     │
│  │       }                                              │
│  └                                                       │
│  ❌ executeTrialTowerTask() ← 你需要在这里写脚本逻辑    │
│  ❌ executeArenaTask()      ← 你需要在这里写脚本逻辑    │
│  ❌ ...其他任务方法...     ← 你需要在这里写脚本逻辑    │
└─────────────────────────────────────────────────────────┘
```

---

## 📝 你只需要修改这两个文件

| 文件 | 你需要做什么 |
|------|-------------|
| `GameAccessibilityService.kt` | 填充 `executeXxxTask()` 方法，写脚本执行逻辑 |
| `TaskItem.kt` | 添加任务类型定义（TaskType enum） |

---

## 🛠️ 基础操作方法（已封装，可直接调用）

```kotlin
// ✅ 这些方法已实现，你可以直接调用：

// 点击坐标
tap(x: Int, y: Int)

// 按比例点击（类似 Python 的 tap_by_percent）
tapPercent(widthPercent: Float, heightPercent: Float)

// 滑动
swipe(startX: Int, startY: Int, endX: Int, endY: Int, duration: Long = 500)

// 查找文字节点
findNodeByText(text: String): AccessibilityNodeInfo?

// 点击节点
clickNode(node: AccessibilityNodeInfo): Boolean

// 等待
delay(milliseconds: Long)  // 注意：Kotlin 用毫秒，Python 用秒

// 返回首页
goBackToHome(): Boolean

// 截图
getScreenshot(): Bitmap?
```

---

## 📌 总结

### ✅ 已实现（不需要改）
- UI 布局（res 目录）
- 任务勾选状态保存
- 权限检测弹窗
- 悬浮窗显示
- 广播通信机制
- 任务执行框架

### ❌ 需要你开发
- `GameAccessibilityService.kt` 中的 `executeXxxTask()` 方法
- `TaskItem.kt` 中的任务类型定义

### 📖 开发步骤
1. 在 `TaskItem.kt` 添加你的任务类型
2. 在 `GameAccessibilityService.kt` 添加 `executeXxxTask()` 方法
3. 在 `executeSingleTask()` 的 `when` 分支中调用你的方法