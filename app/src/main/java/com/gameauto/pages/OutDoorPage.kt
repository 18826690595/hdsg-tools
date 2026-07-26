// pages/OutDoorPage.kt
package com.gameauto.pages

import android.util.Log
import com.gameauto.service.GameAccessibilityService
import com.gameauto.utils.ImageUtils
import com.gameauto.utils.ImageUtilsOpencv
import kotlinx.coroutines.delay

/**
 * 游戏设置页面 PO
 *
 * 功能：
 * - 进入设置页面
 * - 调整画质/音效
 * - 切换账号/退出登录
 * - 其他设置操作
 */
class OutDoorPage(service: GameAccessibilityService) : BasePage(service) {

    companion object {



        private const val TAG = "OutDoorPage"

        // ==================== 模板常量 ====================
        // 博古通今
        private const val TEMPLATE_BO_GU = "templates/OutDoorPage/boGu.png"
        // 赤壁
        private const val TEMPLATE_CHI_BI = "templates/OutDoorPage/chibi.png"
        // 云梦泽
        private const val TEMPLATE_CLOUD_DREAM = "templates/OutDoorPage/cloudDream.png"
        // 副本
        private const val TEMPLATE_COPY = "templates/OutDoorPage/Copy.png"
        // 虎牢
        private const val TEMPLATE_HU_LAO = "templates/OutDoorPage/huLao.png"
        // 荆州
        private const val TEMPLATE_JING_ZHOU = "templates/OutDoorPage/Jingzhou.png"
        // 九州
        private const val TEMPLATE_KYUSHU = "templates/OutDoorPage/kyushu.png"
        // 单骑救主
        private const val TEMPLATE_SAVIOR = "templates/OutDoorPage/savior.png"
        // 七星遗迹
        private const val TEMPLATE_SEVEN_STARS = "templates/OutDoorPage/sevenStars.png"
        // 攻城
        private const val TEMPLATE_SIEGE = "templates/OutDoorPage/siege.png"
        // 万象
        private const val TEMPLATE_VIENTIANE = "templates/OutDoorPage/vientiane.png"

        // ==================== 区域常量 ====================

        private val INDICATOR_REGION = ImageUtilsOpencv.Region(
            x = 600,
            y = 900,
            width = 120,
            height = 300
        )

        private val LOGOUT_REGION = ImageUtilsOpencv.Region(
            x = 200,
            y = 700,
            width = 300,
            height = 190
        )
    }

    /**
     * 判断是否在设置页面
     */
    override suspend fun isCurrentPage(): Boolean {
        return hasImageOpencv(
            templateFileName = TEMPLATE_COPY,
            threshold = 0.8f
        ) || hasImageOpencv(
            templateFileName = TEMPLATE_SEVEN_STARS,
            threshold = 0.8f
        )
    }

    /**
     * 等待设置页面加载
     */
    suspend fun waitForPageLoad(timeout: Long = 5000L): Boolean {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < timeout) {
            if (isCurrentPage()) return true
            delay(300)
        }
        return false
    }




    /**
     * 进入副本
     */
    suspend fun goDungeonPage(): DungeonPage? {
        Log.d(TAG, "进入副本页。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_COPY,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 进入副本页")
            delay(1000)
            return DungeonPage(service)
        }

        Log.w(TAG, "进入副本失败")
        return null
    }


    /**
     * 进入博古通今
     */
    suspend fun goBoGu(): BoGuPage? {
        Log.d(TAG, "进入博古通今。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_BO_GU,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入博古通今页")
            delay(1000)
            return BoGuPage(service)
        }

        Log.w(TAG, "进入博古通今页失败")
        return null
    }


    /**
     * 进入赤壁
     */
    suspend fun goChiBi(): ChiBiPage? {
        Log.d(TAG, "进入赤壁。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_CHI_BI,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入赤壁")
            delay(1000)
            return ChiBiPage(service)
        }

        Log.w(TAG, "进入赤壁失败")
        return null
    }


    /**
     * 进入云梦泽
     */
    suspend fun goCloudDream(): CloudDreamPage? {
        Log.d(TAG, "进入云梦泽。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_CLOUD_DREAM,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入云梦泽")
            delay(1000)
            return CloudDreamPage(service)
        }

        Log.w(TAG, "进入云梦泽 失败")
        return null
    }


    /**
     * 进入激战虎牢
     */
    suspend fun goHuLao(): HuLaoPage? {
        Log.d(TAG, "进入激战虎牢。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_HU_LAO,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入激战虎牢")
            delay(1000)
            return HuLaoPage(service)
        }

        Log.w(TAG, "进入激战虎牢 失败")
        return null
    }


    /**
     * 进入守卫荆州
     */
    suspend fun goJingZhou(): JingZhouPage? {
        Log.d(TAG, "进入守卫荆州。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_JING_ZHOU,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入守卫荆州")
            delay(1000)
            return JingZhouPage(service)
        }

        Log.w(TAG, "进入守卫荆州 失败")
        return null
    }


    /**
     * 进入九州寰宇
     */
    suspend fun goKyushu(): KyushuPage? {
        Log.d(TAG, "进入九州寰宇。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_KYUSHU,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入九州寰宇")
            delay(1000)
            return KyushuPage(service)
        }

        Log.w(TAG, "进入九州寰宇 失败")
        return null
    }


    /**
     * 进入单骑救主
     */
    suspend fun goSavior(): SaviorPage? {
        Log.d(TAG, "进入单骑救主。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_SAVIOR,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入单骑救主")
            delay(1000)
            return SaviorPage(service)
        }

        Log.w(TAG, "进入单骑救主 失败")
        return null
    }


    /**
     * 进入七星遗迹
     */
    suspend fun goSevenStars(): SevenStarsPage? {
        Log.d(TAG, "进入七星遗迹。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_SEVEN_STARS,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入七星遗迹")
            delay(1000)
            return SevenStarsPage(service)
        }

        Log.w(TAG, "进入七星遗迹 失败")
        return null
    }


    /**
     * 进入攻城略地
     */
    suspend fun goSiege(): SiegePage? {
        Log.d(TAG, "进入攻城略地。。。")
        delay(500)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_SIEGE,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入攻城略地")
            delay(1000)
            return SiegePage(service)
        }

        Log.w(TAG, "进入攻城略地 失败")
        return null
    }


    /**
     * 进入万象古镜
     */
    suspend fun goVientiane(): VientianePage? {
        Log.d(TAG, "进入万象古镜。。。")
        delay(1000)

        // 点击切换账号按钮
        val confirm = clickImageOpencv(
            templateFileName = TEMPLATE_VIENTIANE,
            region = null,
            threshold = 0.8f
        )

        if (confirm) {
            Log.d(TAG, "✅ 成功 进入万象古镜")
            delay(1000)
            return VientianePage(service)
        }

        Log.w(TAG, "进入万象古镜 失败")
        return null
    }


    /**
     * 进入滑动到底部
     */
    suspend fun goSwipeBy(): Boolean {
        swipeBy(x = 360, y = 1080, deltaX = 1, deltaY = -800, duration = 300)
        delay(1000)
        return true
    }




    /**
     * 进入万象古镜
     */
    suspend fun backOutDoor(): Boolean {
        goOpencvBack()
        delay(10000)
        return true
    }



}