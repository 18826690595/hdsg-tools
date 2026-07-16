# Android PO 模式架构说明

## 目录结构（与 Python PO 模式一致）

```
android-project/app/src/main/java/com/gameauto/
│
├── pages/                 ← 页面对象（Page Object）
│   ├── BasePage.kt        ← 基类（通用方法：点击、滑动、识别、等待）
│   ├── HomePage.kt        ← 首页导航中心（in_home + enter 各页面）
│   ├── EmailPage.kt       ← 领取邮件页面操作
│   ├── ArenaPage.kt       ← 竞技场页面操作
│   ├── DungeonPage.kt     ← 副本挑战页面操作
│   ├── ActivityPage.kt    ← 活动奖励页面操作
│   └── LoginPage.kt       ← 登录页面操作
│
├── scripts/               ← 脚本执行（Script Runner）← 分开目录！
│   ├── TaskRunner.kt      ← 脚本调度器（接收配置、协调执行）
│   ├── DailyTasksScript.kt ← 日常任务脚本
│   ├── ActivityScript.kt  ← 活动奖励脚本
│   └── DungeonScript.kt   ← 副本挑战脚本
│
├── service/               ← 核心服务
│   ├── GameAccessibilityService.kt  ← 无障碍服务（执行点击、滑动）
│   ├── FloatingService.kt           ← 悬浮窗服务
│   └── ScreenCaptureService.kt      ← 截图服务
│
├── utils/                 ← 工具类
│   ├── AccessibilityUtils.kt  ← 无障碍工具
│   ├── ImageUtils.kt          ← 图像识别工具
│   └── ConfigManager.kt       ← 配置管理
│
└── model/                 ← 数据模型
    ├── TaskItem.kt        ← 任务数据
    ├── Account.kt         ← 账号数据
    └── ...
```

---

## 调用流程

```
┌─────────────────────────────────────────────────────────────────┐
│  App UI（勾选任务）                                               │
│  MainActivity → 点击"运行脚本"                                    │
│  发送广播：daily_tasks=["email","arena"], activities=["hongyun"] │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│  GameAccessibilityService                                        │
│  接收广播 → 解析配置 → 调用 TaskRunner.run(config)                │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│  scripts/TaskRunner（脚本调度器）                                 │
│  根据配置选择脚本：                                               │
│  - DailyTasksScript.runTasks(["email","arena"])                  │
│  - ActivityScript.runActivities(["hongyun"])                     │
│  - DungeonScript.runDungeons({"trial_tower": 10})               │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│  pages/HomePage（导航中心）                                       │
│  - goHome() → 返回首页                                            │
│  - enterEmail() → 进入邮件页面 → EmailPage                        │
│  - enterArena() → 进入竞技场 → ArenaPage                          │
│  - enterDungeon() → 进入副本 → DungeonPage                        │
│  - enterActivity() → 进入活动 → ActivityPage                      │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│  pages/子页面（具体操作）                                         │
│  EmailPage.claimAll() → 点击领取按钮                              │
│  ArenaPage.doChallenge() → 点击挑战按钮                           │
│  DungeonPage.doChallenge() → 选择副本 + 点击挑战                   │
│  ActivityPage.doReward() → 点击领取奖励                           │
│  XxxPage.backToHome() → 返回首页                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 职责分工

### pages/ 目录 - 页面对象

| 文件 | 职责 | 写什么 |
|------|------|--------|
| `BasePage.kt` | 基类 | 通用方法：clickAtPercent、clickByTemplate、delay、goBack |
| `HomePage.kt` | 导航中心 | `in_home()` 检测首页、`enterEmail()` 进入邮件、`enterArena()` 进入竞技场 |
| `EmailPage.kt` | 邮件操作 | `claimAll()` 点击领取按钮、`backToHome()` 返回首页 |
| `ArenaPage.kt` | 竞技场操作 | `doChallenge(count)` 点击挑战、`backToHome()` 返回首页 |
| `DungeonPage.kt` | 副本操作 | `enterDungeon(id)` 选择副本、`doChallenge(count)` 挑战 |
| `ActivityPage.kt` | 活动操作 | `doReward(options)` 领取奖励、`backToHome()` 返回首页 |

**pages 不写脚本流程，只写页面操作！**

---

### scripts/ 目录 - 脚本组装

| 文件 | 职责 | 写什么 |
|------|------|--------|
| `TaskRunner.kt` | 脚本调度 | 接收配置、选择脚本、协调执行、暂停/继续/停止 |
| `DailyTasksScript.kt` | 日常任务脚本 | `runTasks(taskIds)` 组装流程：HomePage.enterEmail().claimAll().backToHome() |
| `ActivityScript.kt` | 活动奖励脚本 | `runActivities(activityIds, options)` 组装活动流程 |
| `DungeonScript.kt` | 副本挑战脚本 | `runDungeons(dungeonConfigs)` 组装副本流程 |

**scripts 只组装流程，调用 HomePage 和各 Page！**

---

## UI 配置 ↔ 脚本方法 对应关系

### 日常任务

| UI 勾选项 | TaskRunner 调用 | DailyTasksScript 方法 | HomePage 方法 | 子页面方法 |
|----------|-----------------|------------------------|---------------|-----------|
| 领取邮件 | → dailyTaskIds=["email"] | → runEmailTask() | → enterEmail() | → claimAll() |
| 竞技场挑战3次 | → dailyTaskIds=["arena"] | → runArenaTask(3) | → enterArena() | → doChallenge(3) |
| 试炼之塔挑战3次 | → dailyTaskIds=["trials"] | → runTrialTask(3) | → enterDungeon() | → doChallenge(3) |
| 快速探索3次 | → dailyTaskIds=["explore"] | → runExploreTask(3) | → enterExplore() | → doExplore(3) |

### 活动奖励

| UI 勾选项 | TaskRunner 调用 | ActivityScript 方法 | HomePage 方法 | 子页面方法 |
|----------|-----------------|---------------------|---------------|-----------|
| 天降鸿运（勾选免费奖励） | → activityIds=["hongyun"] | → runHongyun() | → enterActivity() | → doReward("hongyun") |
| 厉兵秣马（勾选每日礼包） | → activityIds=["libing"] | → runLibing() | → enterActivity() | → doReward("libing") |
| 奋揭皇榜（勾选免费奖励） | → activityIds=["huangbang"] | → runHuangbang() | → enterActivity() | → doReward("huangbang") |

### 副本挑战

| UI 勾选项 | TaskRunner 调用 | DungeonScript 方法 | HomePage 方法 | 子页面方法 |
|----------|-----------------|--------------------|---------------|-----------|
| 试炼之塔（次数=10） | → dungeonConfigs={"trial_tower":10} | → runTrialTower(10) | → enterDungeon() | → enterDungeon("trial_tower").doChallenge(10) |
| 恶梦之塔（次数=无限） | → dungeonConfigs={"nightmare":-1} | → runNightmareTower(-1) | → enterDungeon() | → enterDungeon("nightmare").doChallenge(-1) |
| 关卡推图（次数=无限） | → dungeonConfigs={"tutu":-1} | → runTutu(-1) | → enterDungeon() | → enterDungeon("tutu").doChallenge(-1) |

---

## 你需要写的代码

### 1. HomePage.kt（导航中心）

```kotlin
class HomePage(service: GameAccessibilityService) : BasePage(service) {
    
    // TODO: 实现首页识别逻辑（图像识别或元素定位）
    fun in_home(): Boolean {
        return clickByTemplate("home_icon.png")  // 根据首页图标识别
    }
    
    // TODO: 实现返回首页逻辑
    fun goHome(): HomePage {
        while (!in_home()) {
            service.goBack()
            delay(500)
        }
        return this
    }
    
    // TODO: 实现进入邮件页面逻辑
    fun enterEmail(): EmailPage {
        clickAtPercent(0.93f, 0.96f)  // 点击邮件图标（右下角）
        delay(1000)
        return EmailPage(service)
    }
    
    // TODO: 实现进入竞技场逻辑
    fun enterArena(): ArenaPage {
        clickByTemplate("arena_icon.png")  // 或坐标点击
        delay(1000)
        return ArenaPage(service)
    }
    
    // TODO: 实现进入副本逻辑
    fun enterDungeon(): DungeonPage {
        clickByTemplate("dungeon_icon.png")
        delay(1000)
        return DungeonPage(service)
    }
    
    // TODO: 实现进入活动逻辑
    fun enterActivity(): ActivityPage {
        clickByTemplate("activity_icon.png")
        delay(1000)
        return ActivityPage(service)
    }
}
```

### 2. EmailPage.kt（邮件操作）

```kotlin
class EmailPage(service: GameAccessibilityService) : BasePage(service) {
    
    // TODO: 实现领取邮件逻辑
    fun claimAll(): EmailPage {
        clickByTemplate("claim_all_btn.png")  // 点击"全部领取"
        delay(500)
        clickByTemplate("close_btn.png")      // 关闭弹窗
        return this
    }
    
    fun backToHome(): HomePage {
        service.goBack()
        return HomePage(service)
    }
}
```

### 3. DailyTasksScript.kt（脚本组装）

```kotlin
class DailyTasksScript(service: GameAccessibilityService) {
    
    private val homePage = HomePage(service)
    
    // 领取邮件脚本（只组装流程，不写具体操作）
    fun runEmailTask(): Boolean {
        return homePage.goHome()
            .enterEmail()      // 导航：进入邮件页面
            .claimAll()        // 操作：领取邮件
            .backToHome()      // 返回：回到首页
            .let { true }
    }
    
    // 竞技场挑战脚本
    fun runArenaTask(count: Int): Boolean {
        return homePage.goHome()
            .enterArena()
            .doChallenge(count)
            .backToHome()
            .let { true }
    }
}
```

---

## 模板图片存放位置

```
android-project/app/src/main/assets/templates/
│
├── home/                  ← 首页相关图标
│   ├── home_icon.png      ← 首页识别图标
│   ├── arena_icon.png     ← 竞技场入口图标
│   ├── dungeon_icon.png   ← 副本入口图标
│   └── ...
│
├── email/                 ← 邮件页面按钮
│   ├── claim_all_btn.png  ← 全部领取按钮
│   ├── close_btn.png      ← 关闭弹窗按钮
│   └── ...
│
├── arena/                 ← 竞技场按钮
│   ├── challenge_btn.png  ← 挑战按钮
│   ├── confirm_btn.png    ← 确认按钮
│   └── ...
│
├── dungeon/               ← 副本按钮
│   ├── trial_tower.png    ← 试炼之塔入口
│   ├── challenge_btn.png  ← 挑战按钮
│   └── ...
│
└── activity/              ← 活动按钮
    ├── hongyun_icon.png   ← 天降鸿运入口
    ├── free_reward.png    ← 免费奖励按钮
    └── ...
```

---

## 对比 Python PO 模式

| Python | Kotlin | 说明 |
|--------|--------|------|
| `pages/base_page.py` | `pages/BasePage.kt` | 基类 |
| `pages/home_page.py` | `pages/HomePage.kt` | 首页导航 |
| `pages/email_page.py` | `pages/EmailPage.kt` | 邮件操作 |
| `scripts/daily_tasks.py` | `scripts/DailyTasksScript.kt` | 脚本组装 |
| `run/test_daily.py` | `MainActivity → TaskRunner` | 入口 |

**Kotlin 和 Python 结构一致，方便你理解和维护！**