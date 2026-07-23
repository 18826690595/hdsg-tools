// ImageUtilsOpencv.kt
package com.gameauto.utils

import android.graphics.Bitmap
import android.graphics.Point
import android.util.Log
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc

/**
 * 基于 OpenCV 的图像识别工具类
 * 使用 OpenCV 的模板匹配（TM_CCOEFF_NORMED），精度远高于纯 Kotlin 实现
 */
object ImageUtilsOpencv {

    private const val TAG = "ImageUtilsOpencv"
    private const val MATCH_THRESHOLD = 0.8f

    /**
     * 匹配结果
     */
    data class MatchResult(
        val x: Int,          // 匹配区域中心 X（原始图片坐标）
        val y: Int,          // 匹配区域中心 Y
        val score: Float,    // 匹配分数（0~1）
        val width: Int,      // 匹配到的模板宽度
        val height: Int      // 匹配到的模板高度
    )

    /**
     * 区域定义（与 ImageUtils.Region 兼容）
     */
    data class Region(
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int
    )

    /**
     * 在源图中查找模板（支持全图和区域匹配）
     *
     * @param source 源图（屏幕截图）
     * @param template 模板图片
     * @param region 搜索区域（null 表示全图）
     * @param threshold 匹配阈值（0.0~1.0）
     * @return 匹配结果，未找到返回 null
     */
    fun findTemplate(
        source: Bitmap,
        template: Bitmap,
        region: Region? = null,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        var srcMat: Mat? = null
        var tmplMat: Mat? = null
        var searchMat: Mat? = null
        var resultMat: Mat? = null

        try {
            // 先校验模板和源图是否有效
            if (source.isRecycled || template.isRecycled) {
                Log.w(TAG, "Bitmap 已回收")
                return null
            }

            srcMat = Mat()
            tmplMat = Mat()
            Utils.bitmapToMat(source, srcMat)
            Utils.bitmapToMat(template, tmplMat)

            // 如果指定了区域，克隆一份独立数据；否则使用原始 Mat
            if (region != null) {
                val rect = Rect(region.x, region.y, region.width, region.height)
                // 边界检查
                if (rect.x + rect.width > srcMat.cols()) rect.width = srcMat.cols() - rect.x
                if (rect.y + rect.height > srcMat.rows()) rect.height = srcMat.rows() - rect.y
                if (rect.width <= 0 || rect.height <= 0) {
                    Log.w(TAG, "无效区域")
                    return null
                }
                searchMat = Mat(srcMat, rect).clone()
            } else {
                searchMat = srcMat
            }

            // ✅ 空安全：searchMat 此时不应为 null，但为了编译器，加一个空检查
            if (searchMat == null) {
                Log.e(TAG, "searchMat 为 null")
                return null
            }

            // 检查模板尺寸
            if (tmplMat.cols() > searchMat.cols() || tmplMat.rows() > searchMat.rows()) {
                Log.w(TAG, "模板大于源图/区域")
                return null
            }

            resultMat = Mat()
            Imgproc.matchTemplate(searchMat, tmplMat, resultMat, Imgproc.TM_CCOEFF_NORMED)

            val minMaxLoc = Core.minMaxLoc(resultMat)
            val maxVal = minMaxLoc.maxVal
            val maxLoc = minMaxLoc.maxLoc

            if (maxVal >= threshold) {
                val offsetX = region?.x ?: 0
                val offsetY = region?.y ?: 0
                val centerX = (maxLoc.x + tmplMat.cols() / 2).toInt() + offsetX
                val centerY = (maxLoc.y + tmplMat.rows() / 2).toInt() + offsetY

                Log.d(TAG, "✅ OpenCV 匹配成功: 位置($centerX, $centerY), 置信度=${"%.2f".format(maxVal)}")
                return MatchResult(
                    x = centerX,
                    y = centerY,
                    score = maxVal.toFloat(),
                    width = tmplMat.cols(),
                    height = tmplMat.rows()
                )
            } else {
                Log.d(TAG, "❌ OpenCV 匹配失败，最佳置信度=${"%.2f".format(maxVal)}")
                return null
            }

        } catch (e: Exception) {
            Log.e(TAG, "OpenCV 匹配异常: ${e.message}", e)
            return null
        } finally {
            srcMat?.release()
            tmplMat?.release()
            // ✅ 安全释放：只有当 searchMat 不等于 srcMat 时才释放（因为如果是同一个对象，srcMat 已经释放）
            if (searchMat != null && searchMat !== srcMat) {
                searchMat.release()
            }
            resultMat?.release()
        }
    }

    /**
     * 带置信度返回的匹配（用于调试）
     */
    fun findTemplateWithScore(
        source: Bitmap,
        template: Bitmap,
        region: Region? = null,
        threshold: Float = MATCH_THRESHOLD
    ): Pair<MatchResult?, Float> {
        val result = findTemplate(source, template, region, threshold)
        return Pair(result, result?.score ?: 0f)
    }

    /**
     * 多尺度匹配（自动缩放模板以适应不同分辨率）
     * 由于 OpenCV 匹配本身对缩放敏感，当模板与实际大小不一致时需要缩放。
     */
    fun findTemplateMultiScale(
        source: Bitmap,
        template: Bitmap,
        scales: FloatArray = floatArrayOf(0.8f, 0.9f, 1.0f, 1.1f, 1.2f),
        region: Region? = null,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        var bestResult: MatchResult? = null
        var bestScore = 0f

        for (scale in scales) {
            val w = (template.width * scale).toInt()
            val h = (template.height * scale).toInt()
            if (w <= 0 || h <= 0) continue
            if (w > source.width || h > source.height) continue

            val scaledTemplate = Bitmap.createScaledBitmap(template, w, h, true)
            val result = findTemplate(source, scaledTemplate, region, threshold)
            scaledTemplate.recycle()

            if (result != null && result.score > bestScore) {
                bestScore = result.score
                bestResult = result
            }
        }

        Log.d(TAG, "多尺度匹配最佳置信度=$bestScore")
        return if (bestScore >= threshold) bestResult else null
    }
}