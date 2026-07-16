package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService

/**
 * 竞技场页面对象
 */
class ArenaPage(
    service: GameAccessibilityService,
    private val homePage: HomePage
) : BasePage(service) {
    
    companion object {
        const val TAG = "ArenaPage"
        
        // 竞技场页面元素位置
        const val CHALLENGE_BTN_X = 0.50f
        const val CHALLENGE_BTN_Y = 0.85f
        
        const val BATTLE_BTN_X = 0.66f
        const val BATTLE_BTN_Y = 0.85f
        
        const val CLOSE_BTN_X = 0.95f
        const val CLOSE_BTN_Y = 0.05f
    }

    /**
     * 检测是否在竞技场页面
     */
    override suspend fun isCurrentPage(): Boolean {
        Log.d(TAG, "检测是否在竞技场页面")
        
        val title = findNodeByText("竞技场") ?: findNodeByText("竞技")
        if (title != null) {
            Log.d(TAG, "✅ 找到竞技场页面标题")
            return true
        }
        
        val challengeBtn = findNodeByText("挑战") ?: findNodeByText("出战")
        if (challengeBtn != null) {
            Log.d(TAG, "✅ 找到挑战按钮")
            return true
        }
        
        Log.d(TAG, "❌ 当前不在竞技场页面")
        return false
    }

    /**
     * 执行竞技场挑战
     * 
     * @param count 挑战次数
     * @return 是否成功完成所有挑战
     */
    suspend fun doChallenge(count: Int = 3): Boolean {
        Log.d(TAG, "执行竞技场挑战，次数：$count")
        
        // 确认在竞技场页面
        if (!isCurrentPage()) {
            Log.w(TAG, "不在竞技场页面，无法挑战")
            return false
        }
        
        var successCount = 0
        var retryCount = 0
        
        while (successCount < count && retryCount < count * 2) {
            // 执行单次挑战
            if (doSingleChallenge()) {
                successCount++
                Log.d(TAG, "挑战成功，已完成 $successCount/$count 次")
                
                // 等待战斗结束
                waitForBattleEnd()
            } else {
                retryCount++
                Log.w(TAG, "挑战失败，重试次数：$retryCount")
                
                // 智能恢复
                arenaRecovery()
            }
            
            delay(2000)
        }
        
        val success = successCount >= count
        Log.d(TAG, if (success) "✅ 竞技场挑战完成" else "⚠️ 竞技场挑战未完成")
        
        return success
    }

    /**
     * 执行单次挑战
     */
    private suspend fun doSingleChallenge(): Boolean {
        Log.d(TAG, "执行单次挑战")
        
        // 点击挑战按钮
        val challengeBtn = findNodeByText("挑战") ?: findNodeByText("挑战对手")
        if (challengeBtn == null) {
            // 图像识别或坐标点击
            if (!clickByTemplateFile("challenge_btn.png", 0.8f)) {
                tapPercent(CHALLENGE_BTN_X, CHALLENGE_BTN_Y)
            }
        } else {
            clickNodeSafe(challengeBtn)
        }
        
        delay(1000)
        
        // 点击出战按钮
        val battleBtn = findNodeByText("出战") ?: findNodeByText("确认")
        if (battleBtn != null && clickNodeSafe(battleBtn)) {
            return true
        }
        
        return tapPercent(BATTLE_BTN_X, BATTLE_BTN_Y)
    }

    /**
     * 等待战斗结束
     */
    private suspend fun waitForBattleEnd(): Boolean {
        Log.d(TAG, "等待战斗结束")
        
        // 等待战斗结算页面出现
        return waitForImage("battle_result.png", timeout = 30000) ||
               waitForText("结算", timeout = 30000) ||
               waitForText("完成", timeout = 30000)
    }

    /**
     * 智能恢复
     */
    private suspend fun arenaRecovery() {
        Log.d(TAG, "执行竞技场智能恢复")
        
        // 关闭可能的弹窗
        closePopup()
        
        // 如果不在竞技场页面，重新进入
        if (!isCurrentPage()) {
            homePage.goHome()
            homePage.enterArena()
        }
    }

    /**
     * 返回首页
     */
    suspend fun backToHome(): HomePage {
        Log.d(TAG, "返回首页")
        
        // 关闭可能的结果页面
        closePage()
        closePage()
        
        delay(1000)
        homePage.goHome()
        
        return homePage
    }

    /**
     * 关闭页面
     */
    private suspend fun closePage() {
        val closeBtn = findNodeByText("关闭") ?: findNodeByText("确定")
        if (closeBtn != null) {
            clickNodeSafe(closeBtn)
            delay(500)
            return
        }
        
        tapPercent(CLOSE_BTN_X, CLOSE_BTN_Y)
        goBack()
    }

    /**
     * 关闭弹窗
     */
    private suspend fun closePopup() {
        val confirmBtn = findNodeByText("确定") ?: findNodeByText("确认")
        if (confirmBtn != null) {
            clickNodeSafe(confirmBtn)
            delay(500)
        }
    }
}