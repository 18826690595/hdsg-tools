package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService

/**
 * 活动奖励页面对象
 */
class ActivityPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {
        const val TAG = "ActivityPage"



        // 切换到傲世神魔
        private const val TEMPLATE_SHEN_MO = "templates/ActivityPage/Shenmo.png"
        // 切换到帝魂
        private const val TEMPLATE_DI_HUN = "templates/ActivityPage/diHun.png"
        // 切换到北冥真灵
        private const val TEMPLATE_SPIRIT_SWITCH = "templates/ActivityPage/spiritSwitch.png"
        // 关闭购买弹窗
        private const val TEMPLATE_SHEN_MO_CLOSE = "templates/ActivityPage/Close.png"

        // 元宝购买
        private const val TEMPLATE_SYCEE_BUY = "templates/ActivityPage/syceeBuy.png"


        // 免费购买
        private const val TEMPLATE_FREE = "templates/ActivityPage/free.png"
        // 礼包
        private const val TEMPLATE_GIFT = "templates/ActivityPage/gift.png"
        // 元宝购买
        private const val TEMPLATE_SYCEE = "templates/ActivityPage/sycee.png"



        // 活动类型枚举
        enum class ActivityType(
            val displayName: String,
            val imageTemplate: String,
            val dayOfWeek: IntArray // 活动可参与的周几，空数组表示每天
        ) {
            HONGYUN("天降鸿运", "hongyun.png", intArrayOf()),
            DIHUN("帝魂帝尊", "dihun.png", intArrayOf()),
            SHENMO("傲世神魔", "shenmo.png", intArrayOf()),
            JINGSHI("净世真灵", "jingshi.png", intArrayOf()),
            BAZHEN("八阵奇图", "bazhen.png", intArrayOf()),
            GUANDU("决战官渡", "guandu.png", intArrayOf()), // 暂未开发
            ZHULU("逐鹿中原", "zhulu.png", intArrayOf()),
            LIBING("厉兵秣马", "libing.png", intArrayOf()),
            HUANGBANG("奋揭皇榜", "huangbang.png", intArrayOf()),
            SHENLING("圣灵神殿", "shenling.png", intArrayOf()),
            BOGU("博古通今", "bogu.png", intArrayOf()),
            SHENSHOU("神兽降世", "shenshou.png", intArrayOf())
        }

        // 活动页面元素位置
        const val CLAIM_BTN_X = 0.50f
        const val CLAIM_BTN_Y = 0.85f

        const val CLOSE_BTN_X = 0.95f
        const val CLOSE_BTN_Y = 0.05f
    }

    // 当前进入的活动类型
    private var currentActivity: ActivityType? = null

    /**
     * 检测是否在活动页面
     */
    override suspend fun isCurrentPage(): Boolean {
        Log.d(TAG, "检测是否在活动页面")

        val title = findNodeByText("活动") ?: findNodeByText("福利")
        if (title != null) {
            Log.d(TAG, "✅ 找到活动页面标题")
            return true
        }

        Log.d(TAG, "❌ 当前不在活动页面")
        return false
    }

    /**
     * 检测是否在指定活动页面
     */
    fun isInActivity(activityType: ActivityType): Boolean {
        Log.d(TAG, "检测是否在 ${activityType.displayName} 活动")

        val title = findNodeByText(activityType.displayName)
        if (title != null) {
            Log.d(TAG, "✅ 找到 ${activityType.displayName} 活动标题")
            return true
        }

        return false
    }

    /**
     * 检测今天是否可参与该活动
     */
    fun isActivityAvailableToday(activityType: ActivityType): Boolean {
        val days = activityType.dayOfWeek
        if (days.isEmpty()) {
            return true // 每天都可参与
        }

        val today = getTodayOfWeek()
        return days.contains(today)
    }

    /**
     * 进入指定活动
     */
    suspend fun enterActivity(activityType: ActivityType): Boolean {
        Log.d(TAG, "进入 ${activityType.displayName} 活动")

        // 特殊处理：决战官渡暂未开发
        if (activityType == ActivityType.GUANDU) {
            Log.w(TAG, "决战官渡暂未开发")
            return false
        }

        // 检测今天是否可参与
        if (!isActivityAvailableToday(activityType)) {
            Log.w(TAG, "${activityType.displayName} 今天不可参与")
            return false
        }

        currentActivity = activityType

        // 确认在活动页面
        if (!isCurrentPage()) {
            Log.w(TAG, "不在活动页面")
            return false
        }

        // 方式1：通过名称点击
        val activityNode = findNodeByText(activityType.displayName)
        if (activityNode != null && clickNodeSafe(activityNode)) {
            return true
        }

        // 方式2：图像识别点击
        if (clickByTemplateFile(activityType.imageTemplate, 0.8f)) {
            return true
        }

        Log.w(TAG, "进入活动失败")
        return false
    }

    /**
     * 领取奖励
     * 
     * @param claimFree 是否领取免费奖励
     * @param claimPaid 是否领取付费奖励（元宝）
     * @return 是否成功领取
     */
    suspend fun claimReward(claimFree: Boolean = true, claimPaid: Boolean = false): Boolean {
        Log.d(TAG, "领取奖励：免费=$claimFree, 付费=$claimPaid")

        val activity = currentActivity
        if (activity == null) {
            Log.w(TAG, "未进入任何活动")
            return false
        }

        var success = false

        // 领取免费奖励
        if (claimFree) {
            val freeBtn = findNodeByText("免费领取") ?: findNodeByText("领取")
            if (freeBtn != null && clickNodeSafe(freeBtn)) {
                Log.d(TAG, "领取免费奖励成功")
                success = true
            }
        }

        // 领取付费奖励
        if (claimPaid) {
            val paidBtn = findNodeByText("元宝领取") ?: findNodeByText("领取")
            if (paidBtn != null && clickNodeSafe(paidBtn)) {
                Log.d(TAG, "领取付费奖励成功")
                success = true
            }
        }

        return success
    }

    /**
     * 执行完整的活动奖励领取流程
     */
    suspend fun doActivityReward(
        activityType: ActivityType,
        claimFree: Boolean = true,
        claimPaid: Boolean = false
    ): Boolean {
        Log.d(TAG, "执行 ${activityType.displayName} 活动奖励领取")

        return executeWithSmartRetry(
            action = {
                // 使用 return@executeWithSmartRetry（隐式标签是函数名而非参数名）
                if (!enterActivity(activityType)) return@executeWithSmartRetry false
                if (!claimReward(claimFree, claimPaid)) return@executeWithSmartRetry false
                true
            },
            verify = {
                true
            },
            maxRetries = 3,
            recoveryAction = {
                Log.d(TAG, "执行恢复操作：返回首页 → 重新进入活动")
                enterActivity(activityType)
            }
        )
    }


    /**
     * 执行活动奖励领取流程（通过活动ID）
     * 
     * @param activityId 活动ID字符串（如 "hongyun", "dihun_dizun"）
     * @param options 子选项列表（如 ["free_reward", "yuanbao_reward"]）
     * @return 是否成功
     */
    suspend fun doActivityReward(activityId: String, options: List<String>): Boolean {
        val activityType = getActivityTypeById(activityId)
        if (activityType == null) {
            Log.w(TAG, "未知活动ID: $activityId")
            return false
        }
        
        val claimFree = options.contains("free_reward")
        val claimPaid = options.contains("yuanbao_reward")
        
        return doActivityReward(activityType, claimFree, claimPaid)
    }
    
    /**
     * 通过活动ID获取活动类型
     */
    private fun getActivityTypeById(activityId: String): ActivityType? {
        return when (activityId) {
            "hongyun" -> ActivityType.HONGYUN
            "dihun_dizun" -> ActivityType.DIHUN
            "shenmo" -> ActivityType.SHENMO
            "jingzhentu" -> ActivityType.JINGSHI
            "bazhen" -> ActivityType.BAZHEN
            "zhulu" -> ActivityType.ZHULU
            "libinmoma" -> ActivityType.LIBING
            "huangbang" -> ActivityType.HUANGBANG
            "shengling" -> ActivityType.SHENLING
            "bogu" -> ActivityType.BOGU
            "shenshou" -> ActivityType.SHENSHOU
            "zhenling" -> ActivityType.JINGSHI // 净世真灵
            else -> null
        }
    }



    private suspend fun closePage() {
        val closeBtn = findNodeByText("关闭") ?: findNodeByText("确定")
        if (closeBtn != null) {
            clickNodeSafe(closeBtn)
            return
        }
        
        tapPercent(CLOSE_BTN_X, CLOSE_BTN_Y)
        goBack()
    }

    /**
     * 获取今天是周几（1=周一，7=周日）
     */
    private fun getTodayOfWeek(): Int {
        val calendar = java.util.Calendar.getInstance()
        return calendar.get(java.util.Calendar.DAY_OF_WEEK)
    }


    /**
     * 点击礼包
     */
    suspend fun getGift(): Boolean {
        Log.d(ActivityPage.TAG, "点击礼包")

        // 点击礼包
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_GIFT,
            region = null,
            threshold = 0.7f
        )
        if (clicked) {
            Log.d(ActivityPage.TAG, "✅ 点击礼包 成功")
            return true
        }
        Log.d(ActivityPage.TAG, "❌ 点击礼包 失败")
        return false
    }


    /**
     * 免费购买
     */
    suspend fun getFree(): Boolean {
        Log.d(TAG, "免费购买")

        // 点击礼包
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_FREE,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 免费购买 成功")
            return true
        }
        Log.d(TAG, "❌ 免费购买 失败")
        return false
    }

    /**
     * 元宝购买
     */
    suspend fun getSycee(): Boolean {
        Log.d(ActivityPage.TAG, "元宝购买")

        // 点击礼包
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SYCEE,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(ActivityPage.TAG, "✅ 元宝购买 成功")
            return true
        }
        Log.d(ActivityPage.TAG, "❌ 免费购买 失败")
        return false
    }




    /**
     * 鸿运元宝购买
     */
    suspend fun goSyceeBuy(): Boolean {
        Log.d(TAG, "鸿运元宝购买")

        // 点击鸿运元宝购买
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SYCEE_BUY,
            region = null,
            threshold = 0.8f
        )
        if (clicked) {
            Log.d(TAG, "✅ 鸿运元宝购买 成功")
            return true

        }
        Log.w(TAG, "鸿运元宝购买 失败")
        return false
    }




    /**
     * 切换到傲世神魔
     */
    suspend fun goShenMo(): Boolean {
        Log.d(TAG, "切换到傲世神魔")

        // 点击傲世神魔
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SHEN_MO,
            region = null,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 切换到傲世神魔 成功")
            return true
        }
        Log.w(TAG, "切换到傲世神魔 失败")
        return false
    }


    /**
     * 切换到帝魂
     */
    suspend fun goDiHun(): Boolean {
        Log.d(TAG, "切换到帝魂")

        // 点击帝魂
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_DI_HUN,
            region = null,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 切换到帝魂 成功")
            return true
        }
        Log.w(TAG, "切换到帝魂 失败")
        return false
    }

    /**
     * 切换到北冥真灵
     */
    suspend fun goBeiMing(): Boolean {
        Log.d(TAG, "切换到北冥真灵")

        // 点击帝魂
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SPIRIT_SWITCH,
            region = null,
            threshold = 0.9f
        )
        if (clicked) {
            Log.d(TAG, "✅ 切换到北冥真灵 成功")
            return true
        }
        Log.w(TAG, "切换到北冥真灵 失败")
        return false
    }


    /**
     * 关闭购买弹窗
     */
    suspend fun goCloseBuy(): Boolean {
        Log.d(TAG, "关闭购买弹窗")

        // 点击关闭购买弹窗
        val clicked = clickImageOpencv(
            templateFileName = TEMPLATE_SHEN_MO_CLOSE,
            region = null,
            threshold = 0.9f,
            verifyDisappear = true
        )
        if (clicked) {
            Log.d(TAG, "✅ 关闭购买弹窗 成功")
            return true

        }
        Log.w(TAG, "关闭购买弹窗 失败")
        return false
    }



}