package com.gameauto.scripts
import com.gameauto.pages.HomePage
import com.gameauto.service.GameAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 日常任务脚本
 * 
 * 对应 UI 勾选：
 * - 试炼之塔挑战3次
 * - 军团副本挑战2次
 * - 守卫荆州挑战1次
 * - 任意商铺购买1次
 * - 领取挂机收益1次
 * - 领取每日福利礼包
 * - 领取VIP奖励
 * - 竞技场挑战3次
 * - ...
 */
class DailyTasksScript(private val service: GameAccessibilityService) {
    
    private val homePage = HomePage(service)


    /**
     * 执行日常任务列表（单线程串行执行）
     */
    suspend fun runTasks(taskIds: List<String>): Map<String, Boolean> {
        // ✅ 统一在 IO 线程执行所有任务
        return withContext(Dispatchers.IO) {
            val results = mutableMapOf<String, Boolean>()

            service.log("📋 收到任务列表: $taskIds")  // ✅ 添加这行

            for (taskId in taskIds) {
                service.log("开始执行任务: $taskId")
                val success = runTask(taskId)
                results[taskId] = success
                service.log("任务 $taskId 执行${if (success) "成功 ✅" else "失败 ❌"}")
            }

            results
        }
    }

    /**
     * 执行单个日常任务（IO 线程）
     */
    private suspend fun runTask(taskId: String): Boolean {
        return try {
            when (taskId) {
                "email" -> runEmailTask()
                "idle_reward" -> runIdleRewardTask()
                "daily_gift" -> runDailyGiftTask()
                "vip_reward" -> runVipTask()
                "arena" -> runArenaTask(3)
                "store" -> runStoreTask()
                "recruit" -> runRecruitTask()
                "explore" -> runExploreTask(3)
                "trials" -> runDungeonTask("trial_tower", 3)
                "legion_copy" -> runDungeonTask("legion_copy", 2)
                "guard_jingzhou" -> runDungeonTask("guard_jingzhou", 1)
                "yunmeng" -> runDungeonTask("yunmeng", 2)
                "chat" -> runChatTask()
                "friend_gift" -> runFriendGiftTask()
                "friendship_5" -> runFriendGiftTask()
                "legion_help_5" -> runLegionHelpTask()
                "alliance_help_5" -> runAllianceHelpTask()
                else -> {
                    service.log("未知任务ID: $taskId")
                    false
                }
            }
        } catch (e: Exception) {
            service.log("任务执行失败: $taskId, ${e.message}")
            false
        }
    }
    
    // ==================== 具体任务方法 ====================
    
    /**
     * 领取邮件任务
     */
    private suspend fun runEmailTask(): Boolean {
        return try {
            homePage.goHome()
            val emailPage = homePage.enterEmail()
            val success = emailPage.claimAll()
            emailPage.backToHome()
            success
        } catch (e: Exception) {
            service.log("领取邮件失败: ${e.message}")
            false
        }
    }
    
    /**
     * 领取挂机收益
     */
    private suspend fun runIdleRewardTask(): Boolean {
        return try {
            homePage.goHome()
            val emailPage = homePage.enterEmail()
            val success = emailPage.claimIdleReward()
            emailPage.backToHome()
            success
        } catch (e: Exception) {
            service.log("领取挂机收益失败: ${e.message}")
            false
        }
    }
    
    /**
     * 领取每日福利礼包
     */
    private suspend fun runDailyGiftTask(): Boolean {
        return try {
            homePage.goHome()
            // TODO: 实现领取每日福利礼包逻辑
            // homePage.enterGift().claimDailyGift().backToHome()
            service.log("领取每日福利礼包 - 待实现")
            false
        } catch (e: Exception) {
            service.log("领取每日福利礼包失败: ${e.message}")
            false
        }
    }
    
    /**
     * 领取VIP奖励
     */
    private suspend fun runVipTask(): Boolean {
        return try {
            // TODO: 实现领取VIP奖励逻辑
            service.log("领取VIP奖励")
            val vipPage = homePage.enterVip()
            if (vipPage == null) {
                service.log("❌ 进入vip页面失败")
                return false
            }
            val success = vipPage.tapClaimChest()
            service.log("领取VIP奖励成功")
            success
        } catch (e: Exception) {
            service.log("领取VIP奖励失败: ${e.message}")
            false
        }
    }
    
    /**
     * 竞技场挑战
     * @param count 挑战次数
     */
    private suspend fun runArenaTask(count: Int): Boolean {
        return try {
            homePage.goHome()
            val arenaPage = homePage.enterArena()
            val success = arenaPage.doChallenge(count)
            arenaPage.backToHome()
            success
        } catch (e: Exception) {
            service.log("竞技场挑战失败: ${e.message}")
            false
        }
    }
    
    /**
     * 商铺购买
     */
    private suspend fun runStoreTask(): Boolean {
        return try {
            homePage.goHome()
            // TODO: 实现商铺购买逻辑
            // homePage.enterStore().doPurchase().backToHome()
            service.log("商铺购买 - 待实现")
            false
        } catch (e: Exception) {
            service.log("商铺购买失败: ${e.message}")
            false
        }
    }
    
    /**
     * 招募
     */
    private suspend fun runRecruitTask(): Boolean {
        return try {
            homePage.goHome()
            // TODO: 实现招募逻辑
            // homePage.enterRecruit().doRecruit().backToHome()
            service.log("招募 - 待实现")
            false
        } catch (e: Exception) {
            service.log("招募失败: ${e.message}")
            false
        }
    }
    
    /**
     * 快速探索
     * @param count 探索次数
     */
    private suspend fun runExploreTask(count: Int): Boolean {
        return try {
            homePage.goHome()
            // TODO: 实现快速探索逻辑
            // homePage.enterExplore().doExplore(count).backToHome()
            service.log("快速探索 - 待实现")
            false
        } catch (e: Exception) {
            service.log("快速探索失败: ${e.message}")
            false
        }
    }
    
    /**
     * 副本挑战
     * @param dungeonType 副本类型
     * @param count 挑战次数
     */
    private suspend fun runDungeonTask(dungeonType: String, count: Int): Boolean {
        return try {
            homePage.goHome()
            val dungeonPage = homePage.enterDungeon()
            val entered = dungeonPage.enterDungeon(dungeonType)
            if (!entered) {
                service.log("进入副本失败: $dungeonType")
                dungeonPage.backToHome()
                return false
            }
            val success = dungeonPage.doChallenge(count)
            dungeonPage.backToHome()
            success
        } catch (e: Exception) {
            service.log("副本挑战失败: $dungeonType, ${e.message}")
            false
        }
    }
    
    /**
     * 发送世界聊天消息
     */
    private suspend fun runChatTask(): Boolean {
        return try {
            // TODO: 实现发送聊天消息逻辑
            service.log("执行发送聊天消息")
            val chatPage = homePage.enterChat()
            if (chatPage == null) {
                service.log("❌ 进入聊天页面失败")
                return false
            }
            val success = chatPage.sendEmoji()
            service.log(if (success) "✅ 聊天消息发送成功" else "❌ 聊天消息发送失败")
            success

        } catch (e: Exception) {
            service.log("执行发送聊天消息失败: ${e.message}")
            false
        }
    }
    
    /**
     * 赠送友情点
     */
    private suspend fun runFriendGiftTask(): Boolean {
        return try {
            // TODO: 实现赠送友情点逻辑
            service.log("一键赠送友情点")
            val friendPage = homePage.enterFriend()
            if (friendPage == null) {
                service.log("❌ 进入好友页面失败")
                return false
            }
            val success = friendPage.giftAllInOne()
            service.log(if (success) "✅ 一键赠礼成功" else "❌ 一键赠礼失败")
            success
        } catch (e: Exception) {
            service.log("赠送友情点失败: ${e.message}")
            false
        }
    }
    
    /**
     * 军团帮助
     */
    private suspend fun runLegionHelpTask(): Boolean {
        return try {
            // TODO: 实现军团帮助逻辑
            val chatPage = homePage.enterChat()
            if (chatPage == null) {
                service.log("❌ 进入聊天页面失败")
                return false
            }
            val successLegionHelp = chatPage.legionHelp()
            service.log(if (successLegionHelp) "✅ 军团援助成功" else "❌ 军团援助失败")
            successLegionHelp

        } catch (e: Exception) {
            service.log("军团帮助失败: ${e.message}")
            false
        }
    }

    private suspend fun runAllianceHelpTask(): Boolean {
        return try {
            // TODO: 实现军团帮助逻辑
            val chatPage = homePage.enterChat()
            if (chatPage == null) {
                service.log("❌ 进入聊天页面失败")
                return false
            }
            val successAllianceHelp = chatPage.allianceHelp()
            service.log(if (successAllianceHelp) "✅ 联盟援助成功" else "❌ 联盟援助失败")
            successAllianceHelp

        } catch (e: Exception) {
            service.log("联盟帮助失败: ${e.message}")
            false
        }
    }
}