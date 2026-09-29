package com.gameauto.scripts

import com.gameauto.pages.CampPage
import com.gameauto.pages.HomePage
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.TaskNameMap
import com.gameauto.utils.TaskResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 活动奖励脚本
 * 
 * 对应 UI 勾选：
 * - 天降鸿运（免费奖励、元宝奖励）
 * - 帝魂帝尊（免费奖励、元宝奖励）
 * - 奋揭皇榜（免费奖励）
 * - 圣灵神殿（免费奖励、元宝奖励）
 * - 博古通今（免费奖励、元宝奖励、挂机收益）
 * - 神兽降世（免费奖励、元宝奖励）
 * - 厉兵秣马（每日礼包、领取挑战奖励、领取每日奖励）
 * - ...
 */
class ActivityScript(private val service: GameAccessibilityService) {
    
    private val homePage = HomePage(service)


    
    /**
     * 执行活动奖励列表
     * @param activityIds 勾选的活动ID列表
     * @param subOptions 每个活动的子选项（免费奖励、元宝奖励等）
     * @return Map<activityId, TaskResult> 包含每个活动的执行状态和耗时
     */
    suspend fun runActivities(
        activityIds: List<String>,
        subOptions: Map<String, List<String>>
    ): Map<String, TaskResult> {
        val results = mutableMapOf<String, TaskResult>()
        
        for (activityId in activityIds) {
            val options = subOptions[activityId] ?: listOf("free_reward")
            val startMs = System.currentTimeMillis()
            val success = runActivity(activityId, options)
            val durationMs = System.currentTimeMillis() - startMs
            val taskName = TaskNameMap.get(activityId)
            results[activityId] = TaskResult(activityId, taskName, success, durationMs)
        }
        
        return results
    }
    
    /**
     * 执行单个活动
     * @param activityId 活动ID
     * @param options 子选项（free_reward, yuanbao_reward, etc.）
     */
    private suspend fun runActivity(activityId: String, options: List<String>): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                when (activityId) {
                    "hongyun" -> runFortuneEvent(options)
                    "DiHun" -> runDihunActivity(options)
                    "RoyalDecree" -> runRoyalDecreeActivity(options)
                    "shenmo" -> runShenmoActivity(options)
//                    "zhulu" -> runZhuluActivity(options)
                    "bogu" -> runBoguActivity(options)
                    "shenshou" -> runShenshouActivity(options)
                    "camp" -> runCampActivity(options)
//                    "shengling" -> runShenglingActivity(options)
//                    "libinmoma" -> runLibinmomaActivity(options)
//                    "jingzhentu" -> runJingzhentuActivity(options)
                    "zhenling" -> runZhenlingActivity(options)
//                    "lianmeng" -> runLianmengActivity(options)
                    
                    else -> {
                        service.log("未知活动ID: $activityId")
                        false
                    }
                }
            } catch (ce: CancellationException) {
                throw ce  // ← 协程取消必须 rethrow
            } catch (e: Exception) {
                service.log("活动执行失败: $activityId, ${e.message}")
                false
            }
        }
    }
    
    // ==================== 具体活动方法 ====================

    /**
     * 判断子选项是否启用（没选任何子选项 → 默认全部启用，向后兼容）
     */
    private fun hasSubOption(options: List<String>, vararg ids: String): Boolean {
        if (options.isEmpty()) return true
        return ids.any { it in options }
    }

    /**
     * 天降鸿运活动
     */
    private suspend fun runFortuneEvent(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val activityPage = homePage.enterFortuneEvent()
            if (activityPage == null){
                service.log("进入天降鸿运活动页面失败")
                return false
            }
            // 活动购买操作

            if (!activityPage.getGift()){
                return false
            }

            // ✅ 根据用户选择决定是否领取免费奖励
            if (hasSubOption(options, "free")) {
                if (activityPage.getFree()){
                    activityPage.goAcquire()
                }
            }

            // ✅ 根据用户选择决定是否领取元宝奖励
            if (hasSubOption(options, "yuanbao")) {
                if (activityPage.goSyceeBuy()){
                    activityPage.goYes()
                    activityPage.goAcquire()
                }
            }

            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            service.log("鸿运任务失败 失败: ${e.message}")
            false
        }
    }

    /**
     * 帝魂帝尊活动
     */
    private suspend fun runDihunActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val activityPage = homePage.enterDiHunActivity()
            if (activityPage == null){
                service.log("进入帝魂帝尊活动页面失败")
                return false
            }
            // 活动购买操作
            for (index in 0 until 2){
                if (index == 1){
                    activityPage.goDiHun()
                }

                if (!activityPage.getGift()){
                    return false
                }

                if (hasSubOption(options, "free")) {
                    if (activityPage.getFree()){
                        activityPage.goAcquire()
                    }
                }

                if (hasSubOption(options, "yuanbao")) {
                    if (activityPage.getSycee()){
                        activityPage.goAcquire()
                    }
                }
                activityPage.goCloseBuy()
            }

            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            service.log("帝魂帝尊活动失败: ${e.message}")
            false
        }
    }
    
    /**
     * 奋揭皇榜活动
     */
    private suspend fun runRoyalDecreeActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val royalDecreePage = homePage.enterRoyalDecree()
            if (royalDecreePage == null){
                service.log("❌ 进入奋揭皇榜活动失败")
                return false
            }
            royalDecreePage.goRoyalDecree()
            if(royalDecreePage.goRoyalDecree()) {
                service.log("奋揭皇榜任务完成")

                royalDecreePage.goAcquire()
                return true
            }
            false
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("奋揭皇榜失败: ${e.message}")
            false
        }
    }


    /**
     * 阵营夺魁活动
     */
    private suspend fun runCampActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val CampPage = homePage.enterCamp()
            if (CampPage == null){
                service.log("❌ 进入阵营夺魁活动失败")
                return false
            }
            CampPage.goRegistration()
            if(CampPage.goRegistration()) {
                service.log("阵营夺魁报名任务完成")
                CampPage.goOpencvBack()
                return true
            }
            false
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("阵营夺魁失败: ${e.message}")
            false
        }
    }

    
    /**
     * 傲世神魔活动
     */
    private suspend fun runShenmoActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val activityPage = homePage.enterDemonActivity()
            if (activityPage == null){
                service.log("进入傲世神魔页面失败")
                return false
            }
            for (index in 0 until 2){
                if (index == 1){
                    activityPage.goShenMo()
                }

                if (!activityPage.getGift()){
                    return false
                }

                if (hasSubOption(options, "free")) {
                    if (activityPage.getFree()){
                        activityPage.goAcquire()
                    }
                }

                if (hasSubOption(options, "yuanbao")) {
                    if (activityPage.getSycee()){
                        activityPage.goAcquire()
                    }
                }
                activityPage.goCloseBuy()
            }

            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            service.log("傲世神魔失败: ${e.message}")
            false
        }
    }
    
//    /**
//     * 逐鹿中原活动
//     */
//    private suspend fun runZhuluActivity(options: List<String>): Boolean {
//        return try {
//            homePage.goHome()
//            val activityPage = homePage.enterDemonActivity()
//            val success = activityPage.doActivityReward("zhulu", options)
//            activityPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("逐鹿中原失败: ${e.message}")
//            false
//        }
//    }
//
    /**
     * 博古通今活动
     */
    private suspend fun runBoguActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val outdoorPage = homePage.enterOutdoor()
            if (outdoorPage == null){
                service.log("进入野外失败: ${outdoorPage}")
                return false
            }
            outdoorPage.gobottom()
            val boGuPage = outdoorPage.goBoGu()
            if (boGuPage == null){
                service.log("进入博古通今失败: ${boGuPage}")
                return false
            }
            val activityPage = boGuPage.goReason()
            if (activityPage == null){
                service.log("进入活动购买页面失败: ${activityPage}")
                return false
            }

            if (!activityPage.getGift()){
                return false
            }

            if (hasSubOption(options, "free")) {
                if (activityPage.getFree()){
                    activityPage.goAcquire()
                }
            }

            if (hasSubOption(options, "yuanbao")) {
                if (activityPage.getSycee()){
                    activityPage.goAcquire()
                }
            }

            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            service.log("博古通今失败: ${e.message}")
            false
        }
    }

    /**
     * 神兽降世活动
     */
    private suspend fun runShenshouActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val supportPage = homePage.enterSupport()
            if (supportPage == null){
                service.log("❌ 进入助战页面失败")
                return false
            }
            supportPage.gotop()
            val mythicalPage = supportPage.goMythical()
            if (mythicalPage == null) {
                service.log("进入神兽页面失败: ")
                return false
            }
            val activityPage = mythicalPage.goDivineBeastArrival()
            if (activityPage == null) {
                service.log("进入神兽页面失败: ")
                return false
            }

            if (!activityPage.getGift()){
                return false
            }

            if (hasSubOption(options, "free")) {
                if (activityPage.getFree()){
                    activityPage.goAcquire()
                }
            }

            if (hasSubOption(options, "yuanbao")) {
                if (activityPage.getSycee()){
                    activityPage.goAcquire()
                }
            }
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            service.log("神兽降世失败: ${e.message}")
            false
        }
    }

//    /**
//     * 圣灵神殿活动
//     */
//    private suspend fun runShenglingActivity(options: List<String>): Boolean {
//        return try {
//            homePage.goHome()
//            val activityPage = homePage.enterActivity()
//            val success = activityPage.doActivityReward("shengling", options)
//            activityPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("圣灵神殿失败: ${e.message}")
//            false
//        }
//    }
//
//    /**
//     * 厉兵秣马活动
//     */
//    private suspend fun runLibinmomaActivity(options: List<String>): Boolean {
//        return try {
//            homePage.goHome()
//            val activityPage = homePage.enterActivity()
//            val success = activityPage.doActivityReward("libinmoma", options)
//            activityPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("厉兵秣马失败: ${e.message}")
//            false
//        }
//    }
//
//    /**
//     * 八阵奇图活动
//     */
//    private suspend fun runJingzhentuActivity(options: List<String>): Boolean {
//        return try {
//            homePage.goHome()
//            val activityPage = homePage.enterActivity()
//            val success = activityPage.doActivityReward("jingzhentu", options)
//            activityPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("八阵奇图失败: ${e.message}")
//            false
//        }
//    }
//


    /**
     * 净世真灵活动
     */
    private suspend fun runZhenlingActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val activityPage = homePage.enterSpiritActivity()
            if (activityPage == null){
                service.log("进入 净世真灵活动 页面失败")
                return false
            }
            for (index in 0 until 2){
                if (index == 1){
                    activityPage.goBeiMing()
                }

                if (!activityPage.getGift()){
                    return false
                }

                if (hasSubOption(options, "free")) {
                    if (activityPage.getFree()){
                        activityPage.goAcquire()
                    }
                }

                if (hasSubOption(options, "yuanbao")) {
                    if (activityPage.getSycee()){
                        activityPage.goAcquire()
                    }
                }
                activityPage.goCloseBuy()
            }

            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            service.log("净世真灵活动失败: ${e.message}")
            false
        }
    }




}