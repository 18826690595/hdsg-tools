# 脚本开发指南

## 项目架构

```
app/src/main/java/com/gameauto/
├── pages/                    # 页面对象（PO模式）
│   ├── BasePage.kt          # 基类：通用操作方法
│   ├── HomePage.kt          # 首页：导航中心
│   ├── EmailPage.kt         # 邮件页：领取邮件
│   ├── ArenaPage.kt         # 竞技场：PVP对战
│   ├── DungeonPage.kt       # 副本页：副本挑战
│   ├── ActivityPage.kt      # 活动页：活动奖励
│   └── LoginPage.kt         # 登录页：账号登录
│
├── scripts/                  # 脚本文件
│   ├── TaskRunner.kt        # 任务调度器
│   ├── DailyTasksScript.kt  # 日常任务脚本
│   ├── ActivityScript.kt    # 活动奖励脚本
│   └── DungeonScript.kt     # 副本挑战脚本
│
├── service/                  # 服务
│   ├── GameAccessibilityService.kt  # 无障碍服务（核心）
│   ├── FloatingService.kt           # 悬浮窗服务
│   └── ScreenCaptureService.kt      # 截图服务
│
├── utils/                    # 工具类
│   ├── ImageUtils.kt        # 图像识别工具
│   └── ConfigManager.kt     # 配置管理
│
├── model/                    # 数据模型
│   └── TaskItem.kt          # 任务项定义
│
├── adapter/                  # UI适配器
│   ├── TaskAdapter.kt       # 任务列表适配器
│   └── DungeonAdapter.kt    # 副本列表适配器
│
└── Constants.kt              # 常量定义
```

---

## 游戏启动与重启

### 游戏包名

```kotlin
// Constants.kt
const val GAME_PACKAGE_NAME = "com.wxbz_sgshjz.ks10"
```

### 自动处理流程（无需手动操作）

**脚本执行时会自动处理游戏启动，无需用户手动操作：**

```
用户点击"运行脚本"
        ↓
   TaskRunner.run()
        ↓
   prepareGame() 自动处理
        ↓
┌─────────────────────────────────────────────────────┐
│  1. 检查游戏是否安装                                │
│     └── 未安装 → Toast提示"游戏未安装" → 终止脚本   │
│                                                     │
│  2. 检查游戏是否在运行                              │
│     ├── 在运行 → 重启游戏（确保从登录页开始）       │
│     └── 未运行 → 直接启动游戏                       │
│                                                     │
│  3. 等待游戏就绪（进入登录页或主界面）              │
│     └── 超时 → Toast提示 → 终止脚本                 │
│                                                     │
│  4. 准备成功 → 开始执行任务脚本                     │
└─────────────────────────────────────────────────────┘
```

### 核心方法（TaskRunner.prepareGame）

```kotlin
// 在 TaskRunner.kt 中自动调用
private suspend fun prepareGame(): Boolean {
    // 1. 检查游戏是否已安装
    if (!service.isGameInstalled()) {
        service.showToast("游戏未安装，请先安装游戏")
        return false  // 终止脚本
    }
    
    // 2. 检查游戏是否在运行
    if (service.isGameRunning()) {
        // 在运行 → 重启（确保从登录页开始）
        service.restartGame()
    } else {
        // 未运行 → 直接启动
        service.launchGame()
        service.waitForGameReady()
    }
    
    return true
}
```

### 游戏控制方法（GameAccessibilityService）

| 方法 | 功能 | 使用场景 |
|------|------|----------|
| `launchGame()` | 启动游戏 | 游戏未运行时 |
| `forceStopGame()` | 强制关闭游戏 | 需要重置游戏状态 |
| `restartGame()` | 重启游戏（关闭+启动） | 确保从登录页开始 |
| `waitForGameReady()` | 等待游戏进入登录页或主界面 | 启动后等待 |
| `isGameRunning()` | 检查是否在运行（含后台） | 状态检测 |
| `isGameInForeground()` | 检查是否在前台 | 状态检测 |
| `isGameInstalled()` | 检查是否已安装 | 启动前检查 |
| `isAtLoginPage()` | 检测是否在登录页 | 页面判断 |
| `isAtHomePage()` | 检测是否在主页 | 页面判断 |
| `showToast()` | 显示提示信息 | 错误提示 |

### 为什么需要重启游戏？

**问题**：如果游戏已经在运行，无法判断当前在哪个页面，直接执行脚本可能失败。

**解决**：
1. 强制关闭游戏 → 清除所有页面状态
2. 重新启动 → 从登录页面开始
3. 执行登录 → 进入主界面
4. 开始脚本 → 确保从已知状态开始

---

## 模板图片目录

```
app/src/main/assets/templates/
├── btn_xxx.png              # 按钮图片
├── icon_xxx.png             # 图标图片
└── page_xxx.png             # 页面特征图片
```

---

## 开发流程

### 1. 截取模板图片

1. 运行调试工具（右上角菜单 → 调试工具）
2. 点击"截取当前屏幕"
3. 拖动选择要截取的按钮区域
4. 输入文件名（如 `btn_home_receive`）
5. 点击"保存选中区域"

### 2. 导出模板图片

从设备导出：
```
/Android/data/com.gameauto/files/Pictures/templates/
```

### 3. 放入项目

将图片复制到：
```
app/src/main/assets/templates/
```

### 4. 编写脚本

在对应的 Page 或 Script 文件中添加方法。

---

## 核心 API

### BasePage 通用方法

```kotlin
// ============ 点击操作 ============

// 点击坐标（像素）
tap(x: Int, y: Int)

// 点击坐标（百分比）
tapPercent(xPercent: Float, yPercent: Float)

// 点击图片（自动查找并点击）
clickByImage(templateFileName: String, threshold: Float = 0.8f): Boolean

// 点击模板文件
clickByTemplateFile(fileName: String, threshold: Float = 0.8f): Boolean

// 带重试点击图片
clickByImageWithRetry(templateFileName: String, maxRetries: Int = 3): Boolean

// 点击区域内图片
clickByImageInRegion(templateFileName: String, x: Float, y: Float, width: Float, height: Float): Boolean

// ============ 滑动操作 ============

// 滑动（像素）
swipe(startX: Int, startY: Int, endX: Int, endY: Int, durationMs: Long = 500)

// 滑动（百分比）
swipePercent(startXPercent: Float, startPercent: Float, endXPercent: Float, endPercent: Float)

// ============ 检测操作 ============

// 检测图片是否存在
hasImage(templateFileName: String, threshold: Float = 0.8f): Boolean

// 等待图片出现
waitForImage(templateFileName: String, timeoutMs: Long = 10000): Boolean

// 等待文本出现
waitForText(text: String, timeoutMs: Long = 10000): Boolean

// 检测区域颜色
checkRegionColor(x: Float, y: Float, width: Float, height: Float, color: Int, tolerance: Int = 30): Boolean

// ============ 输入操作 ============

// 输入文本
inputText(text: String)

// ============ 导航操作 ============

// 返回上一页
goBack(): Boolean

// 返回首页
goBackToHome(): Boolean

// ============ 重试机制 ============

// 带重试执行操作
executeWithSmartRetry(
    action: () -> Boolean,
    verify: (() -> Boolean)? = null,
    maxRetries: Int = 3,
    recoveryAction: (() -> Unit)? = null
): Boolean
```

### GameAccessibilityService 方法

```kotlin
// 获取服务实例
GameAccessibilityService.getInstance()

// 检查服务是否已连接
GameAccessibilityService.isConnected()

// 点击坐标
service.clickAt(x: Int, y: Int)
service.clickAtPercent(xPercent: Float, yPercent: Float)

// 滑动
service.swipe(startX: Int, startY: Int, endX: Int, endY: Int, durationMs: Long = 500)
service.swipePercent(startXPercent: Float, startPercent: Float, endXPercent: Float, endPercent: Float)

// 截图
service.captureScreen(): Bitmap?

// 查找节点
service.findNodeByText(text: String): AccessibilityNodeInfo?
service.findNodeByTextContains(text: String): AccessibilityNodeInfo?
service.findNodeByDesc(desc: String): AccessibilityNodeInfo?
service.findNodeById(id: String): AccessibilityNodeInfo?

// 点击节点
service.clickNode(node: AccessibilityNodeInfo): Boolean

// 输入文本
service.performInputText(text: String): Boolean

// 返回
service.goBack()
service.goBackToHome()

// 日志
service.log(message: String)
service.updateStatus(status: String)
```

---

## 编写示例

### 示例1：点击按钮

```kotlin
// 在 Page 文件中
fun clickReceiveButton(): Boolean {
    return clickByImage("btn_receive.png")
}

// 或使用坐标点击
fun clickReceiveButton(): Boolean {
    tapPercent(0.5f, 0.8f)  // 点击屏幕中间偏下位置
    return true
}
```

### 示例2：等待页面加载

```kotlin
fun waitForHomePage(): Boolean {
    return waitForImage("home_page_header.png", timeoutMs = 10000)
}
```

### 示例3：带重试的点击

```kotlin
fun clickWithRetry(): Boolean {
    return executeWithSmartRetry(
        action = { clickByImage("btn_xxx.png") },
        maxRetries = 3
    )
}
```

### 示例4：编写脚本

```kotlin
// 在 Script 文件中
fun runDailyTasks(): Boolean {
    // 1. 返回首页
    if (!homePage.goHome()) {
        service.log("返回首页失败")
        return false
    }
    
    // 2. 进入邮件页
    if (!homePage.enterEmail()) {
        service.log("进入邮件页失败")
        return false
    }
    
    // 3. 领取邮件
    if (!emailPage.claimAll()) {
        service.log("领取邮件失败")
        return false
    }
    
    // 4. 返回首页
    emailPage.backToHome()
    
    return true
}
```

---

## 注意事项

1. **模板图片命名**：使用有意义的英文命名，如 `btn_receive.png`
2. **阈值设置**：图像匹配阈值默认 0.8，可根据实际情况调整
3. **等待时间**：页面跳转后需要等待加载，使用 `waitForImage` 或 `delay`
4. **异常处理**：使用 `executeWithSmartRetry` 处理可能的失败情况
5. **日志记录**：使用 `service.log()` 记录关键操作，方便调试

---

## 调试技巧

1. 使用调试工具截取模板图片
2. 使用模板匹配测试功能验证图片匹配效果
3. 查看 Logcat 日志（过滤 `GameAuto`）
4. 使用悬浮窗的控制面板实时查看运行状态
