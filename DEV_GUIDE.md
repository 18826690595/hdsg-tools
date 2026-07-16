# Android 项目开发指引（面向 Python 开发者）

> 本文档专为 Python 开发者设计，帮助你理解 Android 项目结构并找到需要修改的文件。

---

## 📁 项目目录结构

```
android-project/
├── app/
│   ├── build.gradle.kts          # 🔧 构建配置（依赖、版本）
│   └── src/main/
│       ├── AndroidManifest.xml   # 📋 应用清单（权限、服务声明）
│       ├── java/com/gameauto/
│       │   │
│       │   │── 🎯 核心脚本逻辑（你需要重点关注的文件）
│       │   │   ├── service/
│       │   │   │   ├── GameAccessibilityService.kt  # ⭐ 核心：无障碍服务，执行点击/滑动/截图
│       │   │   │   └── FloatingService.kt           # 悬浮窗服务（一般不需要改）
│       │   │   │
│       │   │── 📊 数据模型（根据脚本修改）
│       │   │   ├── model/
│       │   │   │   ├── TaskItem.kt      # ⭐ 任务数据模型（日常任务、活动配置）
│       │   │   │   └── Account.kt       # 账号数据模型
│       │   │   │
│       │   │── 🖥️ UI 相关（界面逻辑）
│       │   │   ├── MainActivity.kt      # ⭐ 主界面逻辑（启动脚本、处理按钮点击）
│       │   │   ├── SettingsActivity.kt # 设置页面（一般不需要改）
│       │   │   ├── adapter/
│       │   │   │   ├── TaskAdapter.kt   # 任务列表适配器（任务勾选回调）
│       │   │   │   └── AccountAdapter.kt# 账号列表适配器
│       │   │   │
│       │   │── 🔧 工具/配置
│       │   │   ├── ConfigManager.kt    # SharedPreferences 配置管理
│       │   │   ├── Constants.kt        # 常量定义（超时时间、阈值等）
│       │   │   ├── AccessibilityUtils.kt# 无障碍工具类（点击、滑动封装）
│       │   │   └── GameAutoApp.kt       # Application 入口（初始化）
│       │   │
│       │   │── 📝 布局文件（XML）
│       │   │   ├── res/layout/
│       │   │   │   ├── activity_main.xml        # ⭐ 主界面布局
│       │   │   │   ├── activity_settings.xml   # 设置页面布局
│       │   │   │   ├── floating_button.xml     # 悬浮球布局
│       │   │   │   ├── floating_control_panel.xml # 控制面板布局
│       │   │   │   ├── item_task.xml           # 任务项布局
│       │   │   │   ├── item_account.xml        # 账号项布局
│       │   │   │   └── dialog_add_account.xml  # 添加账号对话框
│       │   │   │
│       │   │   ├── res/drawable/               # 图标资源
│       │   │   ├── res/values/
│       │   │   │   ├── colors.xml              # 颜色定义
│       │   │   │   └── strings.xml             # 文字定义
│       │   │   │
│       │   │   ├── res/xml/
│       │   │   │   └── accessibility_service_config.xml # 无障碍服务配置
│       │   │
│       └── build.gradle.kts (project level)    # 项目级构建配置
│
└── BUILD_GUIDE.md               # 构建指南（如何编译 APK）
```

---

## 🎯 你需要修改的文件（按优先级）

### 1. ⭐⭐⭐ 核心脚本逻辑

| 文件 | 作用 | 你需要做什么 |
|------|------|-------------|
| `GameAccessibilityService.kt` | 无障碍服务核心 | 实现 `executeTask()` 方法，编写每个任务的执行逻辑 |
| `TaskItem.kt` | 任务数据模型 | 添加/修改任务定义，定义 `TaskCategory`、`TaskType` |
| `MainActivity.kt` | 主界面逻辑 | 修改 `startScript()` 方法，调用任务执行 |

### 2. ⭐⭐ 数据与配置

| 文件 | 作用 | 你需要做什么 |
|------|------|-------------|
| `ConfigManager.kt` | 配置管理 | 添加新的配置项（如任务勾选状态存储） |
| `Constants.kt` | 常量定义 | 修改超时时间、等待时间、阈值等 |
| `AccessibilityUtils.kt` | 无障碍工具类 | 添加新的操作方法（如 `tapByImage()`） |

### 3. ⭐ UI 相关（可选）

| 文件 | 作用 | 你需要做什么 |
|------|------|-------------|
| `TaskAdapter.kt` | 任务列表适配器 | 处理勾选回调，保存勾选状态 |
| `activity_main.xml` | 主界面布局 | 修改 UI 布局（如添加新按钮） |

---

## 🔧 开发流程对照（Python → Kotlin）

### Python 代码对照

```python
# Python 原项目结构
sgmjl/
├── core/
│   ├── adb_client.py        → GameAccessibilityService.kt (点击/滑动/截图)
│   ├── opencv_utils.py      → 需在 Kotlin 中用 OpenCV SDK 实现
│   ├── logger.py            → Android Log + SharedPreferences
│   └── config.py            → ConfigManager.kt + Constants.kt
│
├── pages/
│   ├── home_page.py         → GameAccessibilityService.executeTask()
│   ├── tap_by_arena.py      → 同上，封装为 executeArenaTask()
│   └── ...                  → 每个页面任务封装为独立方法
│
├── data/
│   ├── accounts.csv         → Account.kt + SharedPreferences
│   └── task_config.yaml     → TaskItem.kt + ConfigManager.kt
```

---

## 📝 关键文件详解

### 1. GameAccessibilityService.kt（核心）

```kotlin
class GameAccessibilityService : AccessibilityService() {
    
    // ⭐ 你需要在这里实现脚本逻辑
    fun executeTask(taskType: TaskType) {
        when (taskType) {
            TaskType.DAILY_TRIAL_TOWER -> executeTrialTower()    // 试炼之塔
            TaskType.DAILY_ARMY_COPY -> executeArmyCopy()        // 军团副本
            TaskType.DAILY_JINGZHOU -> executeJingzhou()         // 守卫荆州
            // ... 添加更多任务执行方法
        }
    }
    
    // 基础操作方法（已封装）
    fun tap(x: Int, y: Int)                    // 点击坐标
    fun tapPercent(width: Float, height: Float) // 按比例点击
    fun swipe(startX: Int, startY: Int, endX: Int, endY: Int) // 滑动
    fun getScreenshot(): Bitmap?               // 截图
    fun findNodeByText(text: String): AccessibilityNodeInfo? // 查找文字节点
}
```

### 2. TaskItem.kt（数据模型）

```kotlin
// ⭐ 你需要在这里定义任务类型
enum class TaskType {
    // 日常任务
    DAILY_TRIAL_TOWER,      // 试炼之塔挑战3次
    DAILY_ARMY_COPY,        // 军团副本挑战2次
    DAILY_JINGZHOU,         // 守卫荆州挑战1次
    // ... 添加更多
    
    // 活动配置
    ACTIVITY_HONGYUN_FREE,  // 天降鸿运-免费奖励
    ACTIVITY_HONGYUN_PAID,  // 天降鸿运-元宝奖励
    // ... 添加更多
    
    // 副本挑战
    DUNGEON_TRIAL_TOWER,    // 试炼之塔
    DUNGEON_NIGHTMARE,      // 恶梦之塔
    // ... 添加更多
}
```

### 3. MainActivity.kt（主界面）

```kotlin
class MainActivity : AppCompatActivity() {
    
    // ⭐ 运行脚本按钮点击
    private fun startScript() {
        val enabledTasks = configManager.getEnabledTasks()  // 获取勾选的任务
        val service = GameAccessibilityService.getInstance()
        
        // 在协程中执行
        CoroutineScope(Dispatchers.Main).launch {
            for (task in enabledTasks) {
                service.executeTask(task.type)  // ⭐ 调用任务执行
                updateProgress(task.name)       // 更新进度显示
            }
        }
    }
}
```

---

## 🚀 快速开始

### Step 1: 修改任务定义
编辑 `model/TaskItem.kt`，添加你的任务类型：

```kotlin
enum class TaskType {
    // 根据你的 Python 脚本，添加对应的任务类型
    DAILY_TRIAL_TOWER,    // 对应 Python: pages/tap_by_trial.py
    DAILY_ARENA,          // 对应 Python: pages/tap_by_arena.py
    // ...
}
```

### Step 2: 实现任务执行逻辑
编辑 `service/GameAccessibilityService.kt`，添加执行方法：

```kotlin
private fun executeTrialTower() {
    // 1. 点击进入试炼之塔（类似 Python 的 self.tap_by_percent()）
    tapPercent(0.5f, 0.8f)
    Thread.sleep(1000)
    
    // 2. 执行挑战
    tapPercent(0.6f, 0.85f)
    Thread.sleep(2000)
    
    // 3. 返回首页
    goBackHome()
}
```

### Step 3: 处理勾选状态
编辑 `adapter/TaskAdapter.kt`，保存勾选状态：

```kotlin
// 在 CheckBox 点击回调中
checkBox.setOnCheckedChangeListener { _, isChecked ->
    task.isEnabled = isChecked
    configManager.saveTaskState(task.type, isChecked)  // 保存到 SharedPreferences
}
```

---

## 📚 Kotlin 快速语法对照

| Python | Kotlin | 说明 |
|--------|--------|------|
| `def func():` | `fun func():` | 函数定义 |
| `self.xxx` | `this.xxx` 或直接 `xxx` | 成员变量访问 |
| `True/False` | `true/false` | 布尔值 |
| `None` | `null` | 空值 |
| `time.sleep(1)` | `Thread.sleep(1000)` | 等待（毫秒） |
| `try: ... except:` | `try { ... } catch (e: Exception) { ... }` | 异常处理 |
| `if x == 1:` | `if (x == 1) { ... }` | 条件判断 |
| `for item in list:` | `for (item in list) { ... }` | 循环 |
| `class MyClass:` | `class MyClass { ... }` | 类定义 |
| `class MyClass(Base):` | `class MyClass : Base { ... }` | 继承 |
| `import xxx` | `import xxx` 或 `import com.xxx.*` | 导入 |

---

## 🛠️ 常用操作示例

### 点击坐标
```kotlin
// Python: self.tap_by_percent(width=0.5, height=0.8)
// Kotlin:
tapPercent(0.5f, 0.8f)  // 按比例点击

// 或直接点击坐标
tap(500, 800)  // 点击屏幕坐标 (500, 800)
```

### 查找并点击文字
```kotlin
// Python: self.find_element_by_text("挑战").click()
// Kotlin:
val node = findNodeByText("挑战")
if (node != null) {
    node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
}
```

### 截图并识别
```kotlin
// Python: screenshot = self.get_screenshot()
// Kotlin:
val bitmap = getScreenshot()
if (bitmap != null) {
    // 使用 OpenCV 进行图像识别（需要额外配置）
    // 或使用 Android ML Kit 进行文字识别
}
```

### 循环执行
```kotlin
// Python: for i in range(3): ...
// Kotlin:
for (i in 0 until 3) {
    // 执行3次
}
```

---

## 🔗 Python 脚本迁移对照表

| Python 文件 | Kotlin 文件 | 迁移内容 |
|------------|------------|----------|
| `core/adb_client.py` | `AccessibilityUtils.kt` | 点击、滑动、截图 |
| `core/opencv_utils.py` | 需用 OpenCV SDK | 图像识别、模板匹配 |
| `pages/home_page.py` | `GameAccessibilityService.kt` | 进入各页面逻辑 |
| `pages/tap_by_arena.py` | 同上 | 竞技场挑战逻辑 |
| `pages/tap_by_activity.py` | 同上 | 活动任务逻辑 |
| `data/accounts.csv` | `Account.kt` + SharedPreferences | 账号数据 |

---

## ⚠️ 注意事项

1. **OpenCV 需要额外配置**：Android 原生不支持 Python 的 opencv-python，需要使用 OpenCV Android SDK
2. **协程代替多线程**：Android 推荐使用 Kotlin 协程（`CoroutineScope`）处理异步任务
3. **权限必须在 AndroidManifest.xml 声明**：无障碍服务、悬浮窗权限都需要在清单文件中声明
4. **Log 输出**：使用 `Log.d("TAG", "message")` 或 `Log.e("TAG", "error")` 输出日志

---

## 📞 下一步

1. 在 Android Studio 打开 `android-project/` 目录
2. 先熟悉 Kotlin 语法（与 Python 很相似）
3. 从 `GameAccessibilityService.kt` 开始，实现一个简单任务
4. 测试运行，查看日志输出

如有问题，可以查看 `BUILD_GUIDE.md` 了解如何编译和测试 APK。