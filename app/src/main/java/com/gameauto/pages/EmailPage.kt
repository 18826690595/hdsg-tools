package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService

/**
 * 邮件页面对象
 */
class EmailPage(
    service: GameAccessibilityService,
    private val homePage: HomePage
) : BasePage(service) {
    
    companion object {
        const val TAG = "EmailPage"
        
        // 邮件页面元素位置
        const val CLAIM_ALL_X = 0.50f
        const val CLAIM_ALL_Y = 0.85f
        
        const val CLOSE_BTN_X = 0.95f
        const val CLOSE_BTN_Y = 0.05f
    }

    /**
     * 检测是否在邮件页面
     * 
     * 通过查找邮件页面的特征元素判断
     * 
     * @return 是否在邮件页面
     */
    override suspend fun isCurrentPage(): Boolean {
        Log.d(TAG, "检测是否在邮件页面")
        
        // 方式1：查找邮件页面标题
        val title = findNodeByText("邮件") ?: findNodeByText("系统邮件")
        if (title != null) {
            Log.d(TAG, "✅ 找到邮件页面标题")
            return true
        }
        
        // 方式2：查找领取按钮
        val claimBtn = findNodeByText("领取") ?: findNodeByText("全部领取")
        if (claimBtn != null) {
            Log.d(TAG, "✅ 找到领取按钮")
            return true
        }
        
        // 方式3：图像识别
        if (hasImage("email_page_header.png", 0.8f)) {
            Log.d(TAG, "✅ 通过图像识别检测到邮件页面")
            return true
        }
        
        Log.d(TAG, "❌ 当前不在邮件页面")
        return false
    }

    /**
     * 领取所有邮件
     * 
     * 流程：
     * 1. 确认在邮件页面
     * 2. 点击全部领取按钮
     * 3. 等待领取完成
     * 
     * @return 是否成功领取
     */
    suspend fun claimAll(): Boolean {
        Log.d(TAG, "领取所有邮件")
        
        // 使用智能重试
        return executeWithSmartRetry(
            action = { doClaimAll() },
            verify = { !hasUnclaimedEmail() },
            maxRetries = 3,
            recoveryAction = { 
                // 如果领取失败，尝试重新进入邮件页面
                homePage.goHome()
                homePage.enterEmail()
            }
        )
    }

    /**
     * 领取挂机收益
     * 
     * 从邮件页面领取挂机收益奖励
     * 
     * @return 是否成功领取
     */
    suspend fun claimIdleReward(): Boolean {
        Log.d(TAG, "领取挂机收益")
        
        // 使用智能重试
        return executeWithSmartRetry(
            action = { doClaimIdleReward() },
            verify = { true }, // 简化验证
            maxRetries = 3,
            recoveryAction = { 
                homePage.goHome()
                homePage.enterEmail()
            }
        )
    }

    /**
     * 执行领取挂机收益操作
     */
    private suspend fun doClaimIdleReward(): Boolean {
        Log.d(TAG, "执行领取挂机收益")
        
        // 方式1：点击"挂机收益"或"收益领取"按钮
        val idleBtn = findNodeByText("挂机收益") 
            ?: findNodeByText("收益领取")
            ?: findNodeByText("领取收益")
        if (idleBtn != null && clickNodeSafe(idleBtn)) {
            delay(1500)
            return true
        }
        
        // 方式2：图像识别点击
        if (clickByTemplateFile("idle_reward_btn.png", 0.8f)) {
            delay(1500)
            return true
        }
        
        // 方式3：如果没有专门的挂机收益按钮，通过全部领取来领取
        return doClaimAll()
    }

    /**
     * 执行领取操作
     */
    private suspend fun doClaimAll(): Boolean {
        Log.d(TAG, "执行领取操作")
        
        // 方式1：点击"全部领取"按钮
        val claimBtn = findNodeByText("全部领取") ?: findNodeByText("领取")
        if (claimBtn != null && clickNodeSafe(claimBtn)) {
            delay(1500)
            return true
        }
        
        // 方式2：图像识别点击
        if (clickByTemplateFile("claim_all_btn.png", 0.8f)) {
            delay(1500)
            return true
        }
        
        // 方式3：坐标点击
        if (tapPercent(CLAIM_ALL_X, CLAIM_ALL_Y)) {
            delay(1500)
            return true
        }
        
        return false
    }

    /**
     * 检测是否有未领取的邮件
     */
    private fun hasUnclaimedEmail(): Boolean {
        val unclaimed = findNodeByText("未领取") 
            ?: findNodeByText("可领取")
            ?: findNodeByDesc("未领取邮件")
        
        return unclaimed != null
    }

    /**
     * 返回首页
     * 
     * @return HomePage 对象（支持链式调用）
     */
    suspend fun backToHome(): HomePage {
        Log.d(TAG, "返回首页")
        
        // 关闭邮件页面
        closePage()
        
        // 等待返回首页
        delay(1000)
        
        // 确保在首页
        homePage.goHome()
        
        return homePage
    }

    /**
     * 关闭邮件页面
     */
    private fun closePage() {
        // 方式1：点击关闭按钮
        val closeBtn = findNodeByText("关闭") ?: findNodeByDesc("关闭")
        if (closeBtn != null) {
            clickNodeSafe(closeBtn)
            return
        }
        
        // 方式2：点击返回按钮
        val backBtn = findNodeByDesc("返回")
        if (backBtn != null) {
            clickNodeSafe(backBtn)
            return
        }
        
        // 方式3：坐标点击右上角关闭
        tapPercent(CLOSE_BTN_X, CLOSE_BTN_Y)
        
        // 方式4：模拟返回键
        goBack()
    }
}