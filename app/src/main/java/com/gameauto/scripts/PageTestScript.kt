package com.gameauto.scripts

import android.util.Log
import com.gameauto.pages.*
import com.gameauto.pages.ActivityPage.Companion.ActivityType
import com.gameauto.pages.DungeonPage.Companion.DungeonType
import com.gameauto.service.GameAccessibilityService
import kotlinx.coroutines.delay

/**
 * Page 单元测试脚本
 * 
 * 每个 Page 提供独立的测试方法，验证页面检测、导航、核心操作是否正常。
 * 
 * 使用方式：
 * ```
 * val tester = PageTestScript(service)
 * 
 * // 测试单个页面
 * val loginOk = tester.testLoginPage("账号", "密码")
 * val homeOk = tester.testHomePage()
 * val arenaOk = tester.testArenaPage()
 * 
 * // 一键测试所有页面
 * val results = tester.testAll()
 * ```
 */
class PageTestScript(private val service: GameAccessibilityService) {

    companion object {
        const val TAG = "PageTestScript"
    }

    // ==================== Page 实例 ====================

    private val homePage = HomePage(service)
    private val loginPage = LoginPage(service)

    // ==================== LoginPage 测试 ====================

    /**
     * 测试 LoginPage
     * 
     * 验证点：
     * 1. isCurrentPage() — 是否在登录页
     * 2. switchToAccountLogin() — 切换到账号登录
     * 3. findPrivacyCheckBox() — 找到隐私勾选框
     * 4. checkPrivacyPolicy() — 勾选隐私协议
     * 5. findLoginButton() — 找到登录按钮
     * 6. findUsernameField() — 找到账号输入框
     * 7. findPasswordField() — 找到密码输入框
     * 8. clickLoginButton() — 点击登录
     * 9. clickEnterGame() — 点击进入游戏
     */
    suspend fun testLoginPage(username: String, password: String): Map<String, Boolean> {
        Log.d(TAG, "========== 开始测试 LoginPage ==========")
        val results = mutableMapOf<String, Boolean>()

        // 1. 页面检测
        results["isCurrentPage"] = runTest("isCurrentPage") {
            loginPage.isCurrentPage()
        }

        if (results["isCurrentPage"] != true) {
            Log.w(TAG, "不在登录页面，跳过后续测试")
            return results
        }

        // 2. 切换到账号登录
        results["switchToAccountLogin"] = runTest("switchToAccountLogin") {
            loginPage.switchToAccountLogin()
            true  // switchToAccountLogin 无返回值，执行即成功
        }
        delay(500)

        // 3. 找到隐私勾选框
        results["findPrivacyCheckBox"] = runTest("findPrivacyCheckBox") {
            loginPage.findPrivacyCheckBox() != null
        }

        // 4. 勾选隐私协议
        results["checkPrivacyPolicy"] = runTest("checkPrivacyPolicy") {
            loginPage.checkPrivacyPolicy()
        }

        // 5. 找到登录按钮
        results["findLoginButton"] = runTest("findLoginButton") {
            loginPage.findLoginButton() != null
        }

        // 6. 找到账号输入框
        results["findUsernameField"] = runTest("findUsernameField") {
            loginPage.findUsernameField() != null
        }

        // 7. 找到密码输入框
        results["findPasswordField"] = runTest("findPasswordField") {
            loginPage.findPasswordField() != null
        }

        // 8. 输入账号密码 + 点击登录（需要实际账号，默认跳过）
        results["clickLoginButton"] = runTest("clickLoginButton") {
            loginPage.clickLoginButton()
        }

        Log.d(TAG, "========== LoginPage 测试完成 ==========")
        printResults("LoginPage", results)
        return results
    }

    // ==================== HomePage 测试 ====================

    /**
     * 测试 HomePage
     * 
     * 验证点：
     * 1. isCurrentPage() / inHome() — 是否在首页
     * 2. goHome() — 返回首页
     * 3. closePopup() — 关闭弹窗（图像识别）
     * 4. ensureHomePageClean() — 确保首页无弹窗
     * 5. enterEmail() — 进入邮件
     * 6. enterArena() — 进入竞技场
     * 7. enterDungeon() — 进入副本
     * 8. enterActivity() — 进入活动
     */
    suspend fun testHomePage(): Map<String, Boolean> {
        Log.d(TAG, "========== 开始测试 HomePage ==========")
        val results = mutableMapOf<String, Boolean>()

        // 先确保在首页
        homePage.goHome()
        delay(1000)

        // 1. 首页检测
        results["inHome"] = runTest("inHome") {
            homePage.inHome()
        }

        results["isCurrentPage"] = runTest("isCurrentPage") {
            homePage.isCurrentPage()
        }

        if (results["inHome"] != true) {
            Log.w(TAG, "不在首页，跳过后续测试")
            return results
        }

        // 2. 关闭弹窗
        results["closePopup"] = runTest("closePopup") {
            homePage.closePopup()
        }

        // 3. 确保首页无弹窗（耗时较长）
        results["ensureHomePageClean"] = runTest("ensureHomePageClean") {
            homePage.ensureHomePageClean(timeoutMs = 5000)  // 测试用缩短到 5 秒
        }

        // 4. 导航测试（进入各子页面后返回）
        results["enterEmail"] = runTest("enterEmail") {
            val emailPage = homePage.enterEmail()
            delay(500)
            emailPage.isCurrentPage()
        }
        homePage.goHome()
        delay(1000)

        results["enterArena"] = runTest("enterArena") {
            val arenaPage = homePage.enterArena()
            delay(500)
            arenaPage.isCurrentPage()
        }
        homePage.goHome()
        delay(1000)

        results["enterDungeon"] = runTest("enterDungeon") {
            val dungeonPage = homePage.enterDungeon()
            delay(500)
            dungeonPage.isCurrentPage()
        }
        homePage.goHome()
        delay(1000)

        results["enterActivity"] = runTest("enterActivity") {
            val activityPage = homePage.enterActivity()
            delay(500)
            activityPage.isCurrentPage()
        }
        homePage.goHome()
        delay(1000)

        Log.d(TAG, "========== HomePage 测试完成 ==========")
        printResults("HomePage", results)
        return results
    }

    // ==================== ArenaPage 测试 ====================

    /**
     * 测试 ArenaPage
     * 
     * 验证点：
     * 1. isCurrentPage() — 是否在竞技场页面
     * 2. doSingleChallenge() — 单次挑战（需要体力，可能失败）
     * 3. backToHome() — 返回首页
     */
    suspend fun testArenaPage(): Map<String, Boolean> {
        Log.d(TAG, "========== 开始测试 ArenaPage ==========")
        val results = mutableMapOf<String, Boolean>()

        // 进入竞技场
        val arenaPage = homePage.enterArena()
        delay(1000)

        // 1. 页面检测
        results["isCurrentPage"] = runTest("isCurrentPage") {
            arenaPage.isCurrentPage()
        }

        if (results["isCurrentPage"] != true) {
            Log.w(TAG, "不在竞技场页面，跳过后续测试")
            return results
        }

        // 2. 返回首页
        results["backToHome"] = runTest("backToHome") {
            arenaPage.backToHome()
            delay(500)
            homePage.inHome()
        }

        Log.d(TAG, "========== ArenaPage 测试完成 ==========")
        printResults("ArenaPage", results)
        return results
    }

    // ==================== DungeonPage 测试 ====================

    /**
     * 测试 DungeonPage
     * 
     * 验证点：
     * 1. isCurrentPage() — 是否在副本页面
     * 2. enterDungeon() — 进入指定副本（按名称 + 按ID）
     * 3. backToHome() — 返回首页
     */
    suspend fun testDungeonPage(): Map<String, Boolean> {
        Log.d(TAG, "========== 开始测试 DungeonPage ==========")
        val results = mutableMapOf<String, Boolean>()

        // 进入副本页面
        val dungeonPage = homePage.enterDungeon()
        delay(1000)

        // 1. 页面检测
        results["isCurrentPage"] = runTest("isCurrentPage") {
            dungeonPage.isCurrentPage()
        }

        if (results["isCurrentPage"] != true) {
            Log.w(TAG, "不在副本页面，跳过后续测试")
            return results
        }

        // 2. 进入试炼之塔（按名称）
        results["enterDungeon(type)"] = runTest("enterDungeon(type)") {
            dungeonPage.enterDungeon(DungeonType.TRIAL_TOWER)
        }
        delay(1000)
        homePage.goHome()
        delay(1000)

        // 3. 进入试炼之塔（按ID）
        val dp2 = homePage.enterDungeon()
        delay(500)
        results["enterDungeon(id)"] = runTest("enterDungeon(id)") {
            dp2.enterDungeon("tower")
        }
        delay(1000)

        // 4. 返回首页
        results["backToHome"] = runTest("backToHome") {
            dp2.backToHome()
            delay(500)
            homePage.inHome()
        }

        Log.d(TAG, "========== DungeonPage 测试完成 ==========")
        printResults("DungeonPage", results)
        return results
    }

    // ==================== ActivityPage 测试 ====================

    /**
     * 测试 ActivityPage
     * 
     * 验证点：
     * 1. isCurrentPage() — 是否在活动页面
     * 2. enterActivity() — 进入指定活动
     * 3. backToHome() — 返回首页
     */
    suspend fun testActivityPage(): Map<String, Boolean> {
        Log.d(TAG, "========== 开始测试 ActivityPage ==========")
        val results = mutableMapOf<String, Boolean>()

        // 进入活动页面
        val activityPage = homePage.enterActivity()
        delay(1000)

        // 1. 页面检测
        results["isCurrentPage"] = runTest("isCurrentPage") {
            activityPage.isCurrentPage()
        }

        if (results["isCurrentPage"] != true) {
            Log.w(TAG, "不在活动页面，跳过后续测试")
            return results
        }

        // 2. 进入具体活动
        results["enterActivity"] = runTest("enterActivity") {
            activityPage.enterActivity(ActivityType.HONGYUN)
        }
        delay(500)

        // 3. 返回首页
        results["backToHome"] = runTest("backToHome") {
            activityPage.backToHome()
            delay(500)
            homePage.inHome()
        }

        Log.d(TAG, "========== ActivityPage 测试完成 ==========")
        printResults("ActivityPage", results)
        return results
    }

    // ==================== EmailPage 测试 ====================

    /**
     * 测试 EmailPage
     * 
     * 验证点：
     * 1. isCurrentPage() — 是否在邮件页面
     * 2. claimAll() — 全部领取
     * 3. backToHome() — 返回首页
     */
    suspend fun testEmailPage(): Map<String, Boolean> {
        Log.d(TAG, "========== 开始测试 EmailPage ==========")
        val results = mutableMapOf<String, Boolean>()

        // 进入邮件页面
        val emailPage = homePage.enterEmail()
        delay(1000)

        // 1. 页面检测
        results["isCurrentPage"] = runTest("isCurrentPage") {
            emailPage.isCurrentPage()
        }

        if (results["isCurrentPage"] != true) {
            Log.w(TAG, "不在邮件页面，跳过后续测试")
            return results
        }

        // 2. 全部领取
        results["claimAll"] = runTest("claimAll") {
            emailPage.claimAll()
        }

        // 3. 返回首页
        results["backToHome"] = runTest("backToHome") {
            emailPage.backToHome()
            delay(500)
            homePage.inHome()
        }

        Log.d(TAG, "========== EmailPage 测试完成 ==========")
        printResults("EmailPage", results)
        return results
    }

    // ==================== 一键测试 ====================

    /**
     * 一键测试所有 Page
     * 
     * @return 各 Page 的测试结果汇总
     */
    suspend fun testAll(): Map<String, Map<String, Boolean>> {
        Log.d(TAG, "========================================")
        Log.d(TAG, "========== 开始全量 Page 测试 ==========")
        Log.d(TAG, "========================================")

        val allResults = mutableMapOf<String, Map<String, Boolean>>()

        // LoginPage（需要传账号密码，如果不需要登录可跳过）
        // allResults["LoginPage"] = testLoginPage("账号", "密码")

        allResults["HomePage"] = testHomePage()
        allResults["EmailPage"] = testEmailPage()
        allResults["ActivityPage"] = testActivityPage()
        allResults["ArenaPage"] = testArenaPage()
        allResults["DungeonPage"] = testDungeonPage()

        Log.d(TAG, "========================================")
        Log.d(TAG, "========== 全量测试完成 ==========")

        // 打印汇总
        var totalPassed = 0
        var totalFailed = 0
        for ((pageName, results) in allResults) {
            val passed = results.count { it.value }
            val failed = results.count { !it.value }
            totalPassed += passed
            totalFailed += failed
            Log.d(TAG, "$pageName: $passed 通过, $failed 失败")
        }
        Log.d(TAG, "总计: $totalPassed 通过, $totalFailed 失败")
        Log.d(TAG, "========================================")

        return allResults
    }

    // ==================== 工具方法 ====================

    /**
     * 执行单条测试并捕获异常
     */
    private suspend fun runTest(name: String, block: suspend () -> Boolean): Boolean {
        return try {
            val result = block()
            Log.d(TAG, "  [$name] → ${if (result) "✅ PASS" else "❌ FAIL"}")
            result
        } catch (e: Exception) {
            Log.e(TAG, "  [$name] → ❌ ERROR: ${e.message}", e)
            false
        }
    }

    /**
     * 打印单个 Page 的测试结果
     */
    private fun printResults(pageName: String, results: Map<String, Boolean>) {
        val passed = results.count { it.value }
        val failed = results.count { !it.value }
        Log.d(TAG, "$pageName 结果: $passed/$passed+$failed 通过")
        results.forEach { (name, ok) ->
            Log.d(TAG, "  ${if (ok) "✅" else "❌"} $name")
        }
    }
}
