package com.gameauto.scripts

import com.gameauto.pages.HomePage
import com.gameauto.pages.DungeonPage
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.TaskNameMap
import com.gameauto.utils.TaskResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 副本挑战脚本
 * 
 * 对应 UI 勾选：
 * - 试炼之塔（可设置挑战次数）
 * - 恶梦之塔（可设置挑战次数）
 * - 烽火四海（可设置挑战次数）
 * - 试炼副本（可设置挑战次数）
 * - 守卫荆州（可设置挑战次数）
 * - 攻城略地（可设置挑战次数）
 * - 云梦神沼（可设置挑战次数）
 * - 万象古境（可设置挑战次数）
 * - 九州寰域（可设置挑战次数）
 * - 单骑救主（可设置挑战次数）
 * - 关卡推图（可设置挑战次数）
 * 
 * 注意：不再支持"无限"次数，以兼容循环运行模式
 */
class DungeonScript(private val service: GameAccessibilityService) {
    
    private val homePage = HomePage(service)
    
    /**
     * 副本类型常量（与 DungeonConfig id 一致）
     */
    object DungeonTypes {
        const val TOWER = "tower"              // 试炼之塔
        const val NIGHTMARE = "nightmare"      // 恶梦之塔
        const val FENGHUO = "fenghuo"          // 烽火四海
        const val TRIAL = "trial"              // 试炼副本
        const val JINGZHOU = "jingzhou"        // 守卫荆州
        const val GONGCHENG = "gongcheng"      // 攻城略地
        const val YUNMENG = "yunmeng"          // 云梦神沼
        const val WANXIANG = "wanxiang"        // 万象古境
        const val JIUZHOU = "jiuzhou"          // 九州寰域
        const val DANQI = "danqi"              // 单骑救主
        const val TUTU = "tutu"                // 关卡推图
    }
    
    /**
     * 执行副本挑战列表
     * @param dungeonConfigs 副本配置（副本ID + 挑战次数）
     * @return Map<dungeonId, TaskResult> 包含每个副本的执行状态和耗时
     */
    suspend fun runDungeons(dungeonConfigs: Map<String, Int>): Map<String, TaskResult> {
        val results = mutableMapOf<String, TaskResult>()
        service.log("收到副本配置: $dungeonConfigs")
        for ((dungeonId, count) in dungeonConfigs) {
            val validCount = count.coerceAtLeast(1)  // 确保次数至少为1
            val startMs = System.currentTimeMillis()
            val success = runDungeon(dungeonId, validCount)
            val durationMs = System.currentTimeMillis() - startMs
            val taskName = TaskNameMap.get(dungeonId)
            results[dungeonId] = TaskResult(dungeonId, taskName, success, durationMs)
        }

        return results
    }
    
    /**
     * 执行单个副本挑战
     * @param dungeonId 副本ID
     * @param count 挑战次数
     */
    private suspend fun runDungeon(dungeonId: String, count: Int): Boolean {
        return withContext(Dispatchers.IO) {
            try {

                when (dungeonId) {
//                    DungeonTypes.TOWER -> runTrialTower(count)
//                    DungeonTypes.NIGHTMARE -> runNightmareTower(count)
//                    DungeonTypes.FENGHUO -> runFenghuo(count)
//                    DungeonTypes.TRIAL -> runTrialCopy(count)
                    DungeonTypes.JINGZHOU -> runGuardJingzhou(count)
//                    DungeonTypes.GONGCHENG -> runGongcheng(count)
//                    DungeonTypes.YUNMENG -> runYunmeng(count)
//                    DungeonTypes.WANXIANG -> runWanxiang(count)
                    DungeonTypes.JIUZHOU -> runJiuzhou(count)
                    DungeonTypes.DANQI -> runDanqi(count)
//                    DungeonTypes.TUTU -> runTutu(count)

                    else -> {
                        service.log("未知副本ID: $dungeonId")
                        false
                    }
                }
            } catch (ce: CancellationException) {
                throw ce  // ← 协程取消必须 rethrow
            } catch (e: Exception) {
                service.log("副本挑战失败: $dungeonId, ${e.message}")
                false
            }
        }
    }
    
    // ==================== 具体副本方法 ====================
    
//    /**
//     * 试炼之塔挑战
//     */
//    private suspend fun runTrialTower(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.TOWER)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入试炼之塔失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("试炼之塔失败: ${e.message}")
//            false
//        }
//    }
    
//    /**
//     * 恶梦之塔挑战
//     */
//    private suspend fun runNightmareTower(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.NIGHTMARE)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入恶梦之塔失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("恶梦之塔失败: ${e.message}")
//            false
//        }
//    }
    
//    /**
//     * 烽火四海挑战
//     */
//    private suspend fun runFenghuo(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.FENGHUO)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入烽火四海失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("烽火四海失败: ${e.message}")
//            false
//        }
//    }
//
//    /**
//     * 试炼副本挑战
//     */
//    private suspend fun runTrialCopy(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.TRIAL)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入试炼副本失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("试炼副本失败: ${e.message}")
//            false
//        }
//    }
//
    /**
     * 守卫荆州挑战
     */
    private suspend fun runGuardJingzhou(count: Int): Boolean {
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
//    /**
//     * 攻城略地挑战
//     */
//    private suspend fun runGongcheng(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.GONGCHENG)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入攻城略地失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("攻城略地失败: ${e.message}")
//            false
//        }
//    }
//
//    /**
//     * 云梦神沼挑战
//     */
//    private suspend fun runYunmeng(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.YUNMENG)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入云梦神沼失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("云梦神沼失败: ${e.message}")
//            false
//        }
//    }
//
//    /**
//     * 万象古境挑战
//     */
//    private suspend fun runWanxiang(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.WANXIANG)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入万象古境失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("万象古境失败: ${e.message}")
//            false
//        }
//    }
//
    /**
     * 九州寰域挑战
     */
    private suspend fun runJiuzhou(count: Int): Boolean {
        return try {
            // 每次循环都从首页重新进入
            homePage.goHomeFast()
            val outdoorPage = homePage.enterOutdoor()
            if (outdoorPage == null) {
                service.log("进入野外页面失败，停止循环")
                return false
            }
            outdoorPage.gobottom()
            val kyushuPage = outdoorPage.goKyushu()
            if (kyushuPage == null) {
                service.log("进入九州页面失败，停止循环")
                return false
            }


            var successCount = 0
            for (i in 1..count) {
                service.log("九州寰域 第 $i/$count 次")


                val battlePage = kyushuPage.goPK()
                if (battlePage == null) {
                    service.log("进入战斗页面失败，停止循环")
                    break
                }
                battlePage.goDeployment()
                battlePage.waitForFightEnd()
                successCount++

            }
            service.log("九州寰域完成: 成功 $successCount/$count 次")
            successCount == count  // 全部成功返回true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("九州寰域失败: ${e.message}")
            false
        }
    }

    /**
     * 单骑救主挑战
     */
    private suspend fun runDanqi(count: Int): Boolean {
        return try {
            homePage.goHomeFast()
            val outDoorPage = homePage.enterOutdoor()
            if (outDoorPage == null) {
                service.log("进入野外失败")
                return false
            }
            val saviorPage = outDoorPage.goSavior()
            if (saviorPage == null) {
                service.log("进入救主失败")
                return false
            }
            saviorPage.goGames()

            for (index in 0 until count){
                val speed = if (index > 0) 1.8f else 1.9f
                saviorPage.play(speed=speed)
            }

            true
        } catch (ce: CancellationException) {
            throw ce  // ← 协程取消必须 rethrow
        } catch (e: Exception) {
            service.log("单骑救主失败: ${e.message}")
            false
        }
    }
//
//    /**
//     * 关卡推图挑战
//     */
//    private suspend fun runTutu(count: Int): Boolean {
//        return try {
//            homePage.goHome()
//            val dungeonPage = homePage.enterDungeon()
//            val dungeonType = DungeonPage.getDungeonTypeById(DungeonTypes.TUTU)!!
//            if (!dungeonPage.enterDungeon(dungeonType)) {
//                service.log("进入关卡推图失败")
//                return false
//            }
//            val success = dungeonPage.doChallenge(count)
//            dungeonPage.backToHome()
//            success
//        } catch (e: Exception) {
//            service.log("关卡推图失败: ${e.message}")
//            false
//        }
//    }
}