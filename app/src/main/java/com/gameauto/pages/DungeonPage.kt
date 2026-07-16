package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService

/**
 * 副本挑战页面对象
 */
class DungeonPage(
    service: GameAccessibilityService,
    private val homePage: HomePage
) : BasePage(service) {
    
    companion object {
        const val TAG = "DungeonPage"
        
        // 副本类型枚举
        enum class DungeonType(
            val id: String,           // 副本ID（与 DungeonConfig id 一致）
            val displayName: String,
            val imageTemplate: String,
            val positionX: Float,
            val positionY: Float
        ) {
            TRIAL_TOWER("tower", "试炼之塔", "trial_tower.png", 0.25f, 0.30f),
            NIGHTMARE_TOWER("nightmare", "恶梦之塔", "nightmare_tower.png", 0.50f, 0.30f),
            FIRE_SEAS("fenghuo", "烽火四海", "fire_seas.png", 0.75f, 0.30f),
            TRIAL_DUNGEON("trial", "试炼副本", "trial_dungeon.png", 0.25f, 0.50f),
            GUARD_JINGZHOU("jingzhou", "守卫荆州", "guard_jingzhou.png", 0.50f, 0.50f),
            ATTACK_CITY("gongcheng", "攻城略地", "attack_city.png", 0.75f, 0.50f),
            YUNMENG_SWAMP("yunmeng", "云梦神沼", "yunmeng_swamp.png", 0.25f, 0.70f),
            WANXIANG_REALM("wanxiang", "万象古境", "wanxiang_realm.png", 0.50f, 0.70f),
            NINE_PROVINCES("jiuzhou", "九州寰域", "nine_provinces.png", 0.75f, 0.70f),
            SINGLE_RIDE("danqi", "单骑救主", "single_ride.png", 0.25f, 0.85f),
            PUSH_MAP("tutu", "关卡推图", "push_map.png", 0.50f, 0.85f)
        }
        
        /**
         * 根据 ID 获取 DungeonType
         */
        fun getDungeonTypeById(id: String): DungeonType? {
            return DungeonType.values().find { it.id == id }
        }
        
        // 副本页面元素位置
        const val CHALLENGE_BTN_X = 0.50f
        const val CHALLENGE_BTN_Y = 0.85f
        
        const val CLOSE_BTN_X = 0.95f
        const val CLOSE_BTN_Y = 0.05f
    }
    
    // 当前进入的副本类型
    private var currentDungeon: DungeonType? = null

    /**
     * 检测是否在副本页面
     */
    override suspend fun isCurrentPage(): Boolean {
        Log.d(TAG, "检测是否在副本页面")
        
        val title = findNodeByText("副本") ?: findNodeByText("挑战")
        if (title != null) {
            Log.d(TAG, "✅ 找到副本页面标题")
            return true
        }
        
        Log.d(TAG, "❌ 当前不在副本页面")
        return false
    }

    /**
     * 检测是否在指定副本的战斗页面
     */
    fun isInDungeon(dungeonType: DungeonType): Boolean {
        Log.d(TAG, "检测是否在 ${dungeonType.displayName} 副本")
        
        val title = findNodeByText(dungeonType.displayName)
        if (title != null) {
            Log.d(TAG, "✅ 找到 ${dungeonType.displayName} 副本标题")
            return true
        }
        
        return false
    }

    /**
     * 进入指定副本
     * 
     * @param dungeonType 副本类型
     * @return 是否成功进入
     */
    suspend fun enterDungeon(dungeonType: DungeonType): Boolean {
        Log.d(TAG, "进入 ${dungeonType.displayName} 副本")
        currentDungeon = dungeonType
        
        // 确认在副本页面
        if (!isCurrentPage()) {
            Log.w(TAG, "不在副本页面")
            return false
        }
        
        // 方式1：通过名称点击
        val dungeonNode = findNodeByText(dungeonType.displayName)
        if (dungeonNode != null && clickNodeSafe(dungeonNode)) {
            delay(1000)
            return true
        }
        
        // 方式2：图像识别点击
        if (clickByTemplateFile(dungeonType.imageTemplate, 0.8f)) {
            delay(1000)
            return true
        }
        
        // 方式3：坐标点击
        if (tapPercent(dungeonType.positionX, dungeonType.positionY)) {
            delay(1000)
            return true
        }
        
        Log.w(TAG, "进入副本失败")
        return false
    }

    /**
     * 进入指定副本（通过副本ID）
     * 
     * @param dungeonId 副本ID字符串（如 "trial_tower", "legion_copy"）
     * @return 是否成功进入
     */
    suspend fun enterDungeon(dungeonId: String): Boolean {
        val dungeonType = getDungeonTypeById(dungeonId)
        if (dungeonType == null) {
            Log.w(TAG, "未知副本ID: $dungeonId")
            return false
        }
        return enterDungeon(dungeonType)
    }

    /**
     * 执行副本挑战
     * 
     * @param count 挑战次数，-1 表示无限
     * @return 是否成功完成
     */
    suspend fun doChallenge(count: Int = 3): Boolean {
        Log.d(TAG, "执行副本挑战，次数：$count")
        
        val dungeon = currentDungeon
        if (dungeon == null) {
            Log.w(TAG, "未进入任何副本")
            return false
        }
        
        // 确认在副本战斗页面
        if (!isInDungeon(dungeon)) {
            Log.w(TAG, "不在 ${dungeon.displayName} 副本战斗页面")
            return false
        }
        
        var successCount = 0
        var retryCount = 0
        val maxRetry = if (count == -1) 100 else count * 3
        
        while ((count == -1 || successCount < count) && retryCount < maxRetry) {
            if (doSingleChallenge()) {
                successCount++
                Log.d(TAG, "挑战成功，已完成 $successCount 次")
                
                waitForBattleEnd()
                
                // 继续挑战按钮
                continueChallenge()
            } else {
                retryCount++
                Log.w(TAG, "挑战失败，重试 $retryCount")
                
                dungeonRecovery()
            }
            
            delay(2000)
        }
        
        Log.d(TAG, "副本挑战完成，成功 $successCount 次")
        return successCount > 0
    }

    /**
     * 执行单次挑战
     */
    private suspend fun doSingleChallenge(): Boolean {
        Log.d(TAG, "执行单次挑战")
        
        // 点击挑战按钮
        val challengeBtn = findNodeByText("挑战") ?: findNodeByText("出战")
        if (challengeBtn != null && clickNodeSafe(challengeBtn)) {
            delay(500)
            
            // 点击确认/出战
            val confirmBtn = findNodeByText("出战") ?: findNodeByText("确认")
            if (confirmBtn != null && clickNodeSafe(confirmBtn)) {
                return true
            }
            
            // 坐标点击
            tapPercent(0.66f, 0.85f)
            return true
        }
        
        return false
    }

    /**
     * 等待战斗结束
     */
    private suspend fun waitForBattleEnd(): Boolean {
        return waitForText("结算", timeout = 60000) ||
               waitForText("完成", timeout = 60000) ||
               waitForImage("battle_result.png", timeout = 60000)
    }

    /**
     * 继续挑战
     */
    private suspend fun continueChallenge(): Boolean {
        delay(1000)
        
        val continueBtn = findNodeByText("继续") ?: findNodeByText("再次挑战")
        if (continueBtn != null && clickNodeSafe(continueBtn)) {
            return true
        }
        
        return false
    }

    /**
     * 智能恢复
     */
    private suspend fun dungeonRecovery() {
        closePopup()
        
        if (currentDungeon != null && !isInDungeon(currentDungeon!!)) {
            homePage.goHome()
            homePage.enterDungeon()
            enterDungeon(currentDungeon!!)
        }
    }

    /**
     * 返回首页
     */
    suspend fun backToHome(): HomePage {
        Log.d(TAG, "返回首页")
        
        // 关闭所有可能打开的页面
        closePage()
        closePage()
        closePage()
        
        delay(1000)
        homePage.goHome()
        
        return homePage
    }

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

    private suspend fun closePopup() {
        val confirmBtn = findNodeByText("确定") ?: findNodeByText("确认")
        if (confirmBtn != null) {
            clickNodeSafe(confirmBtn)
            delay(500)
        }
    }
}