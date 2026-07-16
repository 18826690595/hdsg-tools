# APK 打包配置指南

## 问题：Module not specified

这个错误说明 Gradle 同步未完成，需要先同步项目。

---

## 步骤 1：同步 Gradle

在 Android Studio 中：

1. **点击右上角大象图标** 🐘 或菜单：
   ```
   File → Sync Project with Gradle Files
   ```

2. 等待底部进度条完成（首次同步可能需要 5-10 分钟）

3. 如果提示下载 SDK，点击下载即可

---

## 步骤 2：配置运行项

同步完成后，打开 `Run/Debug Configurations`：

1. **Module**：选择 `app`（同步后会显示）
2. **Deploy**：选择 `Default APK`
3. **Launch**：选择 `Default Activity`

---

## 步骤 3：打包 APK

### 方式 A：直接运行（调试版）
点击绿色运行按钮 ▶️，选择设备即可安装调试版 APK

### 方式 B：生成签名 APK（正式版）
```
菜单：Build → Generate Signed Bundle / APK
```

选择：
- **APK** → Next
- 创建或选择密钥库（Keystore）
- 选择 `release` 构建类型
- 点击 Finish

APK 输出路径：
```
android-project/app/release/app-release.apk
```

---

## 步骤 4：生成未签名 APK（快速测试）

```
菜单：Build → Build Bundle(s) / APK(s) → Build APK(s)
```

APK 输出路径：
```
android-project/app/build/outputs/apk/debug/app-debug.apk
```

---

## 常见问题

### 1. Gradle 同步失败
检查 `gradle-wrapper.properties`：
```
distributionUrl=https\://services.gradle.org/distributions/gradle-8.2-bin.zip
```

### 2. SDK 未安装
```
File → Project Structure → SDK Location
```
设置 Android SDK 路径（通常在 `C:\Users\你的用户名\AppData\Local\Android\Sdk`）

### 3. Kotlin 版本不匹配
确保 `build.gradle.kts` 中 Kotlin 版本与 Gradle 插件兼容：
```kotlin
kotlin("android") version "1.9.0"  // 适配 AGP 8.2.0
```

### 4. Java 版本问题
确保 JDK 17 已安装：
```
File → Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK
```
选择 JDK 17

---

## 项目结构确认

确保以下文件存在：

```
android-project/
├── build.gradle.kts          ✅ 根构建文件
├── settings.gradle.kts       ✅ 项目设置
├── gradle.properties         ✅ Gradle 属性
├── app/
│   ├── build.gradle.kts      ✅ App 模块构建文件
│   └── src/main/
│       ├── AndroidManifest.xml ✅ 清单文件
│       ├── java/com/gameauto/  ✅ Kotlin 代码
│       └── res/                ✅ 资源文件
```

---

## 快速打包命令（命令行）

```bash
# 进入项目目录
cd E:\projects\sgmj\android-project

# 清理项目
gradlew clean

# 构建 Debug APK
gradlew assembleDebug

# 构建 Release APK（需先配置签名）
gradlew assembleRelease
```

APK 输出：
```
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

---

## 下一步

1. 完成 Gradle 同步
2. 选择 `app` 模块
3. 点击运行按钮测试
4. 生成正式版 APK 安装到手机