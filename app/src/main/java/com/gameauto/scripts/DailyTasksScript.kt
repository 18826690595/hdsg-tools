package com.gameauto.scripts
import com.gameauto.pages.BasePage
import com.gameauto.pages.BattlePage
import com.gameauto.pages.HomePage
import com.gameauto.pages.LegionPage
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
                "hang_profit" -> runIdleRewardTask()
                "daily_gift" -> runDailyGiftTask()
                "vip_reward" -> runVipTask()
                "arena_3" -> runArenaTask(5)
                "shop_1" -> runStoreTask()
                "recruit_1" -> runRecruitTask()
                "explore" -> runExploreTask(3)
                "trials_3" -> runDungeonTask("trial_tower", 3)
                "legion_copy" -> runDungeonTask("legion_copy", 2)
                "guard_jingzhou" -> runDungeonTask("guard_jingzhou", 1)
                "yunmeng" -> runDungeonTask("yunmeng", 2)
                "Vientiane_1" -> runDungeonTask("Vientiane", 1)
                "chat" -> runChatTask()
                "friend_gift" -> runFriendGiftTask()
                "friendship_5" -> runFriendGiftTask()
                "legion_help_5" -> runLegionHelpTask()
                "alliance_help_5" -> runAllianceHelpTask()
                "tower_3" -> runTowerTask(3)
                "free_tax" -> runTax()
                "guild_sacrifice_5" -> runLegionTask(2)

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
     * 军团任务
     */
    private suspend fun runLegionTask(count: Int): Boolean {
        return try {
            homePage.goHome()
            val legionPage = homePage.enterLegion()
            if (legionPage == null){
                service.log("进入军团页面失败")
                return false
            }
            val success = legionPage.goLegion()
            if (success){
                val battlePage =  legionPage.goRaid()
                if (battlePage == null){
                    service.log("进入战斗页面失败")
                    return false
                }
                repeat(count) { index ->
                    battlePage.waitForFightEnd()
                }

            }
            true
        } catch (e: Exception) {
            service.log("领取邮件失败: ${e.message}")
            false
        }
    }


    /**
     * 领取税收
     */
    private suspend fun runTax(): Boolean {
        return try {

            val success = homePage.enterTax()
            success
        } catch (e: Exception) {
            service.log("领取税收成功: ${e.message}")
            false
        }
    }
    
    /**
     * 领取挂机收益
     */
    private suspend fun runIdleRewardTask(): Boolean {
        return try {
            val ConquestPage = homePage.enterConquest()
            if (ConquestPage == null) {
                service.log("❌ 进入vip页面失败")
                return false
            }
            ConquestPage.doDispatch()


            true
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
            val success = vipPage.claimChest()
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
            val arenaPage = homePage.enterArena()
            if (arenaPage == null) {
                service.log("❌ 进入擂台页面失败")
                return false
            }
            val success = arenaPage.doChallenge(count)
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
            val storePage = homePage.enterStore()
            if (storePage == null) {
                service.log("❌ 进入商店页面失败")
                return false
            }

            if (storePage.doBuy()) {
                service.log("商铺购买完成")
            }
            true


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
           val recruitPage = homePage.enterRecruit()
            // TODO: 实现招募逻辑
            // homePage.enterRecruit().doRecruit().backToHome()
            service.log("招募")
            if (recruitPage == null) {
                service.log("❌ 进入将军府页面失败")
                return false
            }

            if (recruitPage.doRecruit()) {
                service.log("招募完成")
            }
            true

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
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            outDoorPage.goSwipeBy()
            val vientianePage = outDoorPage.goVientiane()
            if (vientianePage == null) {
                service.log("进入副本失败: $dungeonType")
                return false
            }
            val success = vientianePage.goSacrifice()
            outDoorPage.backOutDoor()
            success
        } catch (e: Exception) {
            service.log("副本挑战失败: $dungeonType, ${e.message}")
            false
        }
    }
    
    /**
     * 发送世界聊天消息、军团、联盟帮助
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
            val successLegionHelp = chatPage.legionHelp()
            service.log(if (successLegionHelp) "✅ 军团援助成功" else "❌ 军团援助失败")
            val successAllianceHelp = chatPage.allianceHelp()
            service.log(if (successAllianceHelp) "✅ 联盟援助成功" else "❌ 联盟援助失败")
            true

        } catch (e: Exception) {
            service.log("聊天任务执行失败: ${e.message}")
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


    /**
     * 联盟帮助
     */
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

    /**
     * 赠送友情点、切磋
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
            // 好友切磋
            val battlePage = friendPage.spar()
            if (battlePage == null) {
                service.log("❌ 进入战斗页面失败")
                return false
            }
            val successBattle = battlePage.waitForFightEnd()
            // 兜底关闭弹窗
            friendPage.clickFriend()
            service.log(if (successBattle) "✅ 战斗操作成功" else "❌ 战斗操作成功")
            true

        } catch (e: Exception) {
            service.log("赠送友情点失败: ${e.message}")
            false
        }
    }



    // 试炼塔（挑战3次，不返回首页）
    private suspend fun runTowerTask(count: Int = 1): Boolean {
        return try {
            // 1. 只进入试炼塔一次（从首页进入）
            val towerPage = homePage.enterTower()
            if (towerPage == null) {
                service.log("❌ 进入试炼塔页面失败")
                return false
            }

            // 领取试炼塔奖励
            if (towerPage.doClaim()) service.log("领取成功") else service.log("领取失败")

            var allSuccess = true
            // 2. 循环挑战 3 次（业务流程由脚本控制）
            repeat(count) { index ->
                service.log("⏳ 开始试炼塔第 ${index + 1} 次挑战...")

                // 点击战斗，进入战斗页面
                val battlePage = towerPage.doFight()
                if (battlePage == null) {
                    service.log("❌ 第 ${index + 1} 次进入战斗失败")
                    allSuccess = false
                    return@repeat
                }

                // 等待战斗结束（内部包含自动战斗和结算等待）
                val fightSuccess = battlePage.waitForFightEnd()
                if (!fightSuccess) {
                    service.log("❌ 第 ${index + 1} 次战斗失败")
                    allSuccess = false
                    return@repeat
                }
                service.log("✅ 第 ${index + 1} 次挑战完成")
            }

            service.log(if (allSuccess) "✅ 试炼塔3次挑战全部成功" else "⚠️ 试炼塔部分挑战失败")
            allSuccess

        } catch (e: Exception) {
            service.log("试炼塔任务执行异常: ${e.message}")
            false
        }
    }

}