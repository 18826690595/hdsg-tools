package com.gameauto.scripts

import com.gameauto.pages.HomePage
import com.gameauto.pages.ActivityPage
import com.gameauto.pages.BoGuPage
import com.gameauto.pages.ShenmoPage
import com.gameauto.service.GameAccessibilityService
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
     */
    suspend fun runActivities(
        activityIds: List<String>,
        subOptions: Map<String, List<String>>
    ): Map<String, Boolean> {
        val results = mutableMapOf<String, Boolean>()
        
        for (activityId in activityIds) {
            val options = subOptions[activityId] ?: listOf("free_reward")
            val success = runActivity(activityId, options)
            results[activityId] = success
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
//                    "dihun_dizun" -> runDihunDizunActivity(options)
//                    "huangbang" -> runHuangbangActivity(options)
                    "shenmo" -> runShenmoActivity(options)
//                    "zhulu" -> runZhuluActivity(options)
                    "bogu" -> runBoguActivity(options)
                    "shenshou" -> runShenshouActivity(options)
//                    "shengling" -> runShenglingActivity(options)
//                    "libinmoma" -> runLibinmomaActivity(options)
//                    "jingzhentu" -> runJingzhentuActivity(options)
//                    "zhenling" -> runZhenlingActivity(options)
//                    "lianmeng" -> runLianmengActivity(options)
                    
                    else -> {
                        service.log("未知活动ID: $activityId")
                        false
                    }
                }
            } catch (e: Exception) {
                service.log("活动执行失败: $activityId, ${e.message}")
                false
            }
        }
    }
    
    // ==================== 具体活动方法 ====================

    /**
     * 天降鸿运活动
     */
    private suspend fun runFortuneEvent(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val fortuneEventPage = homePage.enterFortuneEvent()
            if (fortuneEventPage == null){
                service.log("进入天降鸿运活动页面失败")
                return false
            }
            // 活动购买操作

            if (!fortuneEventPage.getGift()){
                return false
            }


            if (fortuneEventPage.getFree()){
                fortuneEventPage.goAcquire()
            }

            if (fortuneEventPage.goSyceeBuy()){
                fortuneEventPage.goYes()
                fortuneEventPage.goAcquire()

            }


            true
        } catch (e: Exception) {
            service.log("傲世神魔失败: ${e.message}")
            false
        }
    }
//
//    /**
//     * 帝魂帝尊活动
//     */
//    private suspend fun runDihunDizunActivity(options: List<String>): Boolean {
//        return try {
//            homePage.goHome()
//            val activityPage = homePage.enterActivity()
//            val success = activityPage.doActivityReward("dihun_dizun", options)
//            activityPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("帝魂帝尊失败: ${e.message}")
//            false
//        }
//    }
    
//    /**
//     * 奋揭皇榜活动
//     */
//    private suspend fun runHuangbangActivity(options: List<String>): Boolean {
//        return try {
//            homePage.goHome()
//            val activityPage = homePage.enterDemonActivity()
//            val success = activityPage.doActivityReward("huangbang", options)
//            activityPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("奋揭皇榜失败: ${e.message}")
//            false
//        }
//    }
    
    /**
     * 傲世神魔活动
     */
    private suspend fun runShenmoActivity(options: List<String>): Boolean {
        return try {
            homePage.goHomeFast()
            val shenmoPage = homePage.enterDemonActivity()
            if (shenmoPage == null){
                service.log("进入傲世神魔页面失败")
                return false
            }
            // 活动购买操作
            for (index in 0 until 2){
                // 第二次切换到傲世神魔页
                if (index == 1){
                    shenmoPage.goShenMo()
                }

                if (!shenmoPage.getGift()){
                    return false
                }


                if (shenmoPage.getFree()){
                    shenmoPage.goAcquire()
                }

                if (shenmoPage.getSycee()){
                    shenmoPage.goAcquire()

                }
                shenmoPage.goCloseBuy()



            }

            true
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
            // 滑动到底部
            outdoorPage.gobottom()
            // 进入博古通今
            val boGuPage = outdoorPage.goBoGu()
            if (boGuPage == null){
                service.log("进入博古通今失败: ${outdoorPage}")
                return false
            }
            // 进入寻经问道
            boGuPage.goReason()

            // 购买礼包操作
            if (!boGuPage.getGift()){
                return false
            }


            if (boGuPage.getFree()){
                boGuPage.goAcquire()
            }

            if (boGuPage.getSycee()){
                boGuPage.goAcquire()

            }


            true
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
                service.log("进入红颜游园页面失败: ")
                return false
            }
            mythicalPage.goDivineBeastArrival()
            // 购买礼包操作
            if (!mythicalPage.getGift()){
                return false
            }


            if (mythicalPage.getFree()){
                mythicalPage.goAcquire()
            }

            if (mythicalPage.getSycee()){
                mythicalPage.goAcquire()

            }
            true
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
//    /**
//     * 净世真灵活动
//     */
//    private suspend fun runZhenlingActivity(options: List<String>): Boolean {
//        return try {
//            homePage.goHome()
//            val activityPage = homePage.enterActivity()
//            val success = activityPage.doActivityReward("zhenling", options)
//            activityPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("净世真灵失败: ${e.message}")
//            false
//        }
//    }




}