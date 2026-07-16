# Android 项目打包指南

## 项目结构

```
android-project/
├── settings.gradle.kts          # Gradle 设置
├── build.gradle.kts             # 根项目配置
├── app/
│   ├── build.gradle.kts         # 应用配置（纯 Kotlin）
│   └── src/main/
│       ├── AndroidManifest.xml  # 应用配置
│       ├── java/com/gameauto/
│       │   ├── GameAutoApp.kt          # Application 入口
│       │   ├── MainActivity.kt         # 主界面（任务配置、悬浮窗、运行）
│       │   ├── SettingsActivity.kt     # 设置页面（关于作者）
│       │   ├── ConfigManager.kt        # 配置管理（SharedPreferences）
│       │   ├── Constants.kt            # 常量定义
│       │   ├── AccessibilityUtils.kt   # 无障碍工具类
│       │   ├── adapter/
│       │   │   ├── TaskAdapter.kt      # 任务列表适配器
│       │   │   └── AccountAdapter.kt   # 账号列表适配器
│       │   ├── model/
│       │   │   ├── TaskItem.kt         # 任务模型 + DailyTasks + ActivityTasks
│       │   │   └── Account.kt          # 账号模型
│       │   └── service/
│       │   │   ├── GameAccessibilityService.kt  # 无障碍服务（点击/滑动/截图）
│       │   │   └── FloatingService.kt           # 悬浮窗服务（悬浮球+控制面板）
│       └── res/
│           ├── layout/
│           │   ├── activity_main.xml        # 主界面布局
│           │   ├── activity_settings.xml    # 设置页面布局
│           │   ├── floating_button.xml      # 悬浮球布局
│           │   ├── floating_control_panel.xml  # 控制面板布局
│           │   ├── item_task.xml            # 任务列表项
│           │   ├── item_account.xml         # 账号列表项
│           │   └── dialog_add_account.xml   # 添加账号对话框
│           ├── drawable/        # 图标资源
│           ├── menu/menu_main.xml  # 菜单
│           ├── xml/accessibility_service_config.xml  # 无障碍服务配置
│           └── values/{strings,colors,themes}.xml
```

## 步骤1：在 Android Studio 打开项目

1. 下载整个 `android-project` 目录到本地电脑
2. 打开 Android Studio
3. 选择 **Open an existing project**
4. 选择 `android-project` 目录
5. 等待 Gradle 同步完成

## 步骤2：同步 Gradle

在 Android Studio 中：
1. 点击 **File → Sync Project with Gradle Files**
2. 等待同步完成

项目使用纯 Kotlin，无需 Python 环境。

## 步骤3：添加应用图标

在 `app/src/main/res/` 下创建图标：

```
mipmap-hdpi/ic_launcher.png    (72x72)
mipmap-mdpi/ic_launcher.png    (48x48)
mipmap-xhdpi/ic_launcher.png   (96x96)
mipmap-xxhdpi/ic_launcher.png  (144x144)
mipmap-xxxhdpi/ic_launcher.png (192x192)
```

或使用 Android Studio 的 **Image Asset Studio**：
1. 右键 `res` 目录
2. 选择 **New → Image Asset**
3. 配置图标

## 步骤4：编译项目

### 编译 APK

```bash
# 命令行编译
cd android-project
./gradlew assembleDebug
```

或在 Android Studio：
1. 点击 **Build → Make Project** (Ctrl+F9)
2. 等待编译完成

### 编译 Release APK

```bash
./gradlew assembleRelease
```

生成的 APK 位于：
```
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

## 步骤5：安装测试

### 在模拟器测试

1. 创建 Android 模拟器（API 24+）
2. 点击 **Run → Run 'app'** (Shift+F10)
3. 应用会自动安装到模拟器

### 在真机测试

1. 连接 Android 手机（开启 USB 调试）
2. 点击 **Run → Run 'app'**
3. 应用会安装到手机

## 步骤6：配置权限

安装后需要手动开启两项权限：

### 无障碍服务
1. 打开手机 **设置**
2. 进入 **无障碍**（或 **辅助功能**）
3. 找到 **游戏自动化助手**
4. 开启服务

### 悬浮窗权限
1. 打开手机 **设置**
2. 进入 **应用管理** → **游戏自动化助手**
3. 找到 **悬浮窗**（或 **显示在其他应用上层**）
4. 开启权限

应用会在点击相应按钮时自动检测并弹窗提示开启权限。

## 步骤7：签名发布

### 创建签名密钥

```bash
keytool -genkey -v -keystore gameauto.keystore \
  -alias gameauto -keyalg RSA -keysize 2048 -validity 10000
```

### 配置签名

在 `app/build.gradle.kts` 中添加：

```kotlin
signingConfigs {
    create("release") {
        storeFile = file("gameauto.keystore")
        storePassword = "your_password"
        keyAlias = "gameauto"
        keyPassword = "your_password"
    }
}

buildTypes {
    release {
        signingConfig = signingConfigs.getByName("release")
    }
}
```

### 生成签名 APK

```bash
./gradlew assembleRelease
```

## 功能说明

### 主界面
- **日常任务**：勾选配置项，勾选则执行，不勾选跳过
- **活动奖励**：勾选配置项，勾选则执行，不勾选跳过
- **多账号挂机**：
  - 添加账号（支持后缀批量添加：账号1~账号10）
  - 账号列表显示执行顺序
  - 支持编辑、删除、调整顺序

### 吸底按钮
- **开启悬浮窗**：
  - 点击后变成悬浮球，可悬浮在其他应用上
  - 未开启权限 → 弹窗提示前往开启
- **运行脚本**：
  - 点击直接运行脚本
  - 未开启权限 → 弹窗提示前往开启

### 悬浮控制面板
- **运行按钮**：开始/暂停脚本
- **停止按钮**：停止脚本，返回首页
- **返回按钮**：隐藏控制面板，只显示悬浮球
- **账号切换**：显示当前账号，点击切换下一个

### 设置页面
- **关于作者**：点击显示「作者qq：1272010499」

## 常见问题

### Q1: 无障碍服务不工作

```
原因：需要用户手动开启
解决：在应用点击「运行脚本」时会弹窗提示开启
```

### Q2: 悬浮窗不显示

```
原因：悬浮窗权限未开启
解决：在应用点击「开启悬浮窗」时会弹窗提示开启
```

### Q3: 任务执行失败

```
原因：网络异常或人工干扰
解决：应用内置智能重试机制，会自动恢复
```

### Q4: 多账号批量添加

```
格式：账号1~账号10
会自动生成：账号1、账号2、...、账号10
```