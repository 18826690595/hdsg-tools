package com.gameauto.scripts
import com.gameauto.pages.BasePage
import com.gameauto.pages.BattlePage
import com.gameauto.pages.ChiBiPage
import com.gameauto.pages.HomePage
import com.gameauto.pages.LegionPage
import com.gameauto.pages.PopupResult
import com.gameauto.pages.SiegePage
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.TaskNameMap
import com.gameauto.utils.TaskResult
import kotlinx.coroutines.CancellationException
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
     * @return Map<taskId, TaskResult> 包含每个任务的执行状态和耗时
     */
    suspend fun runTasks(taskIds: List<String>): Map<String, TaskResult> {
        // ✅ 统一在 IO 线程执行所有任务
        return withContext(Dispatchers.IO) {
            val results = mutableMapOf<String, TaskResult>()

            service.log("📋 收到任务列表: $taskIds")  // ✅ 添加这行

            for (taskId in taskIds) {
                service.log("开始执行任务: $taskId")
                val startMs = System.currentTimeMillis()
                val success = runTask(taskId)
                val durationMs = System.currentTimeMillis() - startMs
                val taskName = TaskNameMap.get(taskId)
                results[taskId] = TaskResult(taskId, taskName, success, durationMs)
                service.log("任务 $taskName 执行${if (success) "成功 ✅" else "失败 ❌"}, 耗时 ${durationMs}ms")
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
                "daily_gift" -> runWelfareTask()
                "weekly_gift" -> runRechargeTask()
                "vip_reward" -> runVipTask()
                "arena_3" -> runArenaTask(5)
                "shop_1" -> runStoreTask()
                "recruit_1" -> runRecruitTask()
                "explore" -> runExploreTask(3)
                "jingzhou_1" -> runJingzhouTask( 1)
                "yunmeng_2" -> runCloudDreamTask("yunmeng", 2)
                "Vientiane_1" -> runDungeonTask("Vientiane", 1)
                "chat" -> runChatTask()
                "friendship" -> runFriendGiftTask()
                "allianceTask" -> runAllianceHelpTask()
                "tower_3" -> runTowerTask(3)
                "free_tax" -> runTax()
                "legionTask" -> runLegionTask(2)
                "levy_1" -> runLevyTask()
                "bogu_1" -> runBoGuTask()
                "chibi_1" -> runSweepingTask()
                "dungeon" -> runDungeonTask()
                "hulao" -> runHuLaoTask()
                "sevenStars" -> runSevenStarsTask()
                "VisitPark" -> runVisitParkTask()
                "doneTask" -> runDoneTask()

                else -> {
                    service.log("未知任务ID: $taskId")
                    false
                }
            }
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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
            homePage.returnToHome()
            val emailPage = homePage.enterEmail()
            val success = emailPage.claimAll()
            emailPage.backToHome()
            success
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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
            homePage.returnToHome()
            val legionPage = homePage.enterLegion()
            if (legionPage == null){
                service.log("进入军团页面失败")
                return false
            }
            val success = legionPage.goLegion()
            if (success){

                if (!legionPage.goRaid()){
                    service.log("进入副本页面失败")
                    return false
                }
                repeat(count) { index ->
                    val battlePage =  legionPage.goChallenge()
                    if (battlePage == null){
                        service.log("进入战斗页面失败")
                        return false
                    }
                    battlePage.waitForFightEnd()
                }

            }
            true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("领取税收成功: ${e.message}")
            false
        }
    }

    /**
     * 征战领取挂机收益
     */
    private suspend fun runIdleRewardTask(): Boolean {
        return try {
            val ConquestPage = homePage.enterConquest()
            if (ConquestPage == null) {
                service.log("❌ 进入vip页面失败")
                return false
            }

            // 领取挂机收益

            ConquestPage.doRevenue()


            // 任务派遣
            ConquestPage.doDispatch()




            true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("领取挂机收益失败: ${e.message}")
            false
        }
    }
    
    /**
     * 领取每日福利礼包
     */
    private suspend fun runWelfareTask(): Boolean {
        return try {
            homePage.goHomeFast()
            // TODO: 实现领取每日福利礼包逻辑
            val welfarePage = homePage.enterWelfarePage()
            if (welfarePage == null){
                service.log("进入福利页面失败")
                return false
            }
            val success = welfarePage.goWelfare()
            service.log("领取每日奖励成功")
            success

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("领取每日福利礼包失败: ${e.message}")
            false
        }
    }

    /**
     * 领取每周每月福利礼包
     */
    private suspend fun runRechargeTask(): Boolean {
        return try {
            homePage.goHomeFast()
            // TODO: 实现领取每日福利礼包逻辑
            val rechargePage = homePage.enterRechargePage()
            if (rechargePage == null){
                service.log("进入福利页面失败")
                return false
            }

            for (index in 0 until 2){
                // 第二次领取月奖励
                if (index == 1){
                    rechargePage.goMonthly()
                }
                // 领取免费
                rechargePage.goFree()
                rechargePage.goAcquire()
                service.log("领取每日奖励成功")
            }

            true

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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


        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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
            homePage.returnToHome()
            // TODO: 实现快速探索逻辑
            // homePage.enterExplore().doExplore(count).backToHome()
            service.log("快速探索 - 待实现")
            false
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("快速探索失败: ${e.message}")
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

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("军团帮助失败: ${e.message}")
            false
        }
    }


    /**
     * 联盟任务
     */
    private suspend fun runAllianceHelpTask(): Boolean {
//        return try {
//            // TODO: 实现联盟逻辑
//            val chatPage = homePage.enterChat()
//            if (chatPage == null) {
//                service.log("❌ 进入聊天页面失败")
//                return false
//            }
//            val successAllianceHelp = chatPage.allianceHelp()
//            service.log(if (successAllianceHelp) "✅ 联盟援助成功" else "❌ 联盟援助失败")
//            successAllianceHelp
//
//        } catch (e: Exception) {
//            service.log("联盟帮助失败: ${e.message}")
//            false
//        }
        return true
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

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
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
            // 领取试炼塔奖励
            if (towerPage.doClaim()) service.log("领取成功") else service.log("领取失败")
            allSuccess

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("试炼塔任务执行异常: ${e.message}")
            false
        }
    }

    /**
     * 副本挑战
     * @param dungeonType 副本类型
     * @param count 挑战次数
     *
     * 万象奖励
     */
    private suspend fun runDungeonTask(dungeonType: String, count: Int): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            outDoorPage.gobottom()
            val vientianePage = outDoorPage.goVientiane()
            if (vientianePage == null) {
                service.log("进入副本失败: $dungeonType")
                return false
            }
            val success = vientianePage.goSacrifice()
            outDoorPage.goOpencvBack()
            success
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("副本挑战失败: $dungeonType, ${e.message}")
            false
        }
    }


    /**
     *
     *
     * 云梦泽挑战两次
     */
    private suspend fun runCloudDreamTask(dungeonType: String, count: Int): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            outDoorPage.gotop()
            val cloudDreamPage = outDoorPage.goCloudDream()
            if (cloudDreamPage == null) {
                service.log("进入云梦泽失败: $dungeonType")
                return false
            }
            for (index in 0 until count){
                val battlePage = cloudDreamPage.goHunt()
                if (battlePage == null){
                    service.log("进入战斗失败: $dungeonType")
                    return false
                }
                battlePage.waitForFightEnd()
            }


            outDoorPage.goOpencvBack()
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("云梦泽挑战失败: $dungeonType, ${e.message}")
            false
        }
    }



    /**
     * 攻城奖励
     */
    private suspend fun runLevyTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            outDoorPage.gotop()
            val siegePage = outDoorPage.goSiege()
            if (siegePage == null) {
                service.log("攻城页面失败: ")
                return false
            }
            val success = siegePage.goLevy()
            outDoorPage.goOpencvBack()
            success
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("攻城任务失败: , ${e.message}")
            false
        }
    }


    /**
     * 博古通今收益
     */
    private suspend fun runBoGuTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            outDoorPage.gobottom()
            val boGuPage = outDoorPage.goBoGu()
            if (boGuPage == null) {
                service.log("进入博古通今页面失败: ")
                return false
            }
            val success = boGuPage.goRevenue()
            outDoorPage.goOpencvBack()
            success
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("博古通今任务失败: , ${e.message}")
            false
        }
    }

    /**
     * 赤壁扫荡
     */
    private suspend fun runSweepingTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            outDoorPage.gotop()
            val chiBiPage = outDoorPage.goChiBi()
            if (chiBiPage == null) {
                service.log("进入博古通今页面失败: ")
                return false
            }
            val success = chiBiPage.goSweeping()
            outDoorPage.goOpencvBack()
            success
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("博古通今任务失败: , ${e.message}")
            false
        }
    }


    /**
     * 副本扫荡
     */
    private suspend fun runDungeonTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            outDoorPage.gotop()
            val dungeonPage = outDoorPage.goDungeonPage()
            if (dungeonPage == null) {
                service.log("进入副本扫荡页面失败: ")
                return false
            }
            val success = dungeonPage.goDungeon()
            outDoorPage.goOpencvBack()
            success
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("副本扫荡任务失败: , ${e.message}")
            false
        }
    }


    /**
     * 虎牢日常
     */
    private suspend fun runHuLaoTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入野外页面失败")
                return false
            }
            // 滑动到顶部
            outDoorPage.gotop()
            val huLaoPage = outDoorPage.goHuLao()
            if (huLaoPage == null) {
                service.log("进入博古通今页面失败: ")
                return false
            }

            huLaoPage.goHuLaoReceiveRewards()

            for (index in 0 until 2){
                // 虎牢挑战
                val battlePage = huLaoPage.goHuLaoPk()
                if (battlePage == null) {
                    service.log("进入战斗页面失败: ")
                    return false
                }
                if(battlePage.waitForFightEnd()){
                    // 关闭弹窗
                    huLaoPage.goClose()
                }

            }
            outDoorPage.goOpencvBack()
            true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("虎牢任务失败: , ${e.message}")
            false
        }
    }


    /**
     * 七星遗迹日常
     */
    private suspend fun runSevenStarsTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null){
                service.log("❌ 进入七星遗迹 页面失败")
                return false
            }
            outDoorPage.gobottom()
            val sevenStarsPage = outDoorPage.goSevenStars()
            if (sevenStarsPage == null) {
                service.log("进入七星遗迹页面失败: ")
                return false
            }
            for (index in 0 until 12) {


                // 摇骰子
                if (sevenStarsPage.goStart()){
                    if (index == 3){
                        sevenStarsPage.goCheckSure()
                    }

                    outDoorPage.goOpencvBack()
                    outDoorPage.goSevenStars()
                }else{
                    // 没有骰子结束循环
                    break
                }
            }

            true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("七星遗迹任务失败: , ${e.message}")
            false
        }
    }



    /**
     * 红颜游园
     */
    private suspend fun runVisitParkTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val supportPage = homePage.enterSupport()
            if (supportPage == null){
                service.log("❌ 进入助战页面失败")
                return false
            }
            supportPage.gobottom()
            val visitParkPage = supportPage.goVisitPark()
            if (visitParkPage == null) {
                service.log("进入红颜游园页面失败: ")
                return false
            }


            // 进入游园页
            if (visitParkPage.goVisitPark()){
                var totalNum = 0
                for (index in 1 until 13){
                    // 点击游园
                    if(!visitParkPage.goVisitParkBtt()){
                        break
                    }

                    // 统一识别奖励弹窗按钮（确定/打开/挑战）
                    when (val result = visitParkPage.clickPopupButton()) {
                        is PopupResult.Acquire -> {
                            visitParkPage.goAcquire()
                            continue
                        }
                        is PopupResult.Fight -> {
                            service.log("进入战斗页面成功: ")
                            result.battlePage.waitForFightEnd()
                            totalNum ++
                        }
                        is PopupResult.None -> {
                            service.log("⚠️ clickPopupButton 未命中任何按钮")
                        }
                    }

                    // 挑战3次后退出循环
                    if (totalNum >= 3){
                        break
                    }


                }



            }

            visitParkPage.goOpencvBack()
            true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("红颜游园任务失败: , ${e.message}")
            false
        }
    }

    /**
     * 守卫荆州挑战
     */
    private suspend fun runJingzhouTask(count: Int): Boolean {
        return try {
            service.log("守卫荆州 传入次数: $count")
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null) {
                service.log("进入野外失败")
                return false
            }
            val jingZhouPage = outDoorPage.goJingZhou()
            if (jingZhouPage == null) {
                service.log("进入守卫荆州失败")
                return false
            }

            for (index in 0 until count){
                val battlePage = jingZhouPage.goChallenge()
                if (battlePage == null) {
                    service.log("进入战斗失败")
                    return false
                }
                battlePage.jingZhouPK()
                service.log("守卫荆州次数: ${index}")
            }

            true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("守卫荆州失败: ${e.message}")
            false
        }
    }


    // 一键领取任务奖励
    private suspend fun runDoneTask(): Boolean {
        return try {
            homePage.goHomeFast()
            val taskPage = homePage.enterTaskDoor()
            if (taskPage == null){
                service.log("❌ 一键领取任务奖励失败")
                return false
            }
            val success = taskPage.goOneReceive()
            // 恭喜获得弹窗
            taskPage.goAcquire()
            taskPage.goOpencvBack()
            success

        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("一键领取任务奖励失败: , ${e.message}")
            false
        }
    }




}