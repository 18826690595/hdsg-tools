// ImageUtilsOpencv.kt
package com.gameauto.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import org.opencv.android.Utils
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import org.opencv.core.Core


/**
 * 基于 OpenCV 的图像识别工具类
 * 使用 OpenCV 的模板匹配（TM_CCOEFF_NORMED），精度远高于纯 Kotlin 实现
 */
object ImageUtilsOpencv {

    private const val TAG = "ImageUtilsOpencv"
    private const val MATCH_THRESHOLD = 0.8f

    // ⭐ 模板缓存：避免每次 clickImageOpencv 都 assets.open + decodeStream
    // LruCache 只管容量和驱逐策略，**entryRemoved 不手动 recycle**：
    //   原因：模板 Bitmap 可能被 clickImageOpencv/clickImage 循环中仍在使用，
    //   如果 entryRemoved 立即 recycle，会导致 "Can't call getPixels() on a recycled bitmap" 崩溃。
    //   模板图片通常很小（几十 KB），64 个缓存 ≈ 6MB，让 GC 管理生命周期即可。
    private val templateCache = android.util.LruCache<String, Bitmap>(64)

    /**
     * 获取模板 Bitmap（带 LRU 缓存）
     *
     * ⭐ 缓存策略：LruCache 存**原始 Bitmap**，对外返回 **copy() 副本**。
     *   调用方可以放心 recycle 副本，绝不会影响缓存。
     *
     *   为什么不直接返回缓存引用？因为多账号/多协程并发场景下，
     *   某个调用方 recycle 了它以为的"副本"，实际上杀了缓存里的原始对象。
     *
     *   copy() 的成本（~0.5ms for small template）远低于 GC 压力或崩溃风险。
     */
    fun getTemplate(context: Context, fileName: String): Bitmap? {
        // 1. 命中缓存
        templateCache.get(fileName)?.let { cached ->
            if (!cached.isRecycled) {
                // 返回副本 — 调用方可以安全 recycle
                return cached.copy(cached.config ?: Bitmap.Config.ARGB_8888, false)
            }
            // 缓存对象已回收，移除重新加载
            Log.w(TAG, "缓存模板已被回收，重新加载: $fileName")
            templateCache.remove(fileName)
        }

        // 2. 未命中 → 从 assets 加载 + 存入缓存
        return try {
            val inputStream = context.assets.open(fileName)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (bitmap != null) {
                templateCache.put(fileName, bitmap)
                // 同样返回副本
                bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, false)
            } else null
        } catch (e: Exception) {
            Log.w(TAG, "加载模板失败 $fileName: ${e.message}")
            null
        }
    }

    /**
     * 清除模板缓存（低内存时可手动调用）
     */
    fun clearTemplateCache() {
        templateCache.evictAll()
    }

    /**
     * 预加载常用模板到缓存（启动时调用一次，避免运行时卡顿）
     * 可选：在 GameAccessibilityService.onCreate 时调用
     */
    fun preloadTemplates(context: Context, fileNames: List<String>) {
        for (name in fileNames) {
            getTemplate(context, name)
        }
    }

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
    // ImageUtilsOpencv.kt

    // ImageUtilsOpencv.kt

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
        return if (bestScore >= threshold) bestResult else null  // ✅ 可能返回 null
    }


// ==================== 多模板匹配 ====================



    // ==================== 多模板匹配 ====================

    data class TemplateMatchResult(
        val templateName: String = "",
        val x: Int,
        val y: Int,
        val score: Float,
        val width: Int,
        val height: Int
    )

// ImageUtilsOpencv.kt

    /**
     * 全图匹配所有模板，返回所有匹配结果
     * 支持同一个模板匹配到多个位置（如页面有多个相同奖励）
     *
     * @param deduplicateMode 去重模式: "y" 按Y坐标去重, "x" 按X坐标去重, null 不去重
     */
    fun findAllTemplateMatches(
        source: Bitmap,
        templates: List<Bitmap>,
        threshold: Float = 0.8f,
        deduplicateMode: String? = "y"  // "y" 或 "x" 或 null
    ): List<TemplateMatchResult> {
        val results = mutableListOf<TemplateMatchResult>()

        for (template in templates) {
            if (template.isRecycled) continue

            val matches = findAllMatchesForTemplate(
                source = source,
                template = template,
                threshold = threshold
            )

            for (match in matches) {
                results.add(
                    TemplateMatchResult(
                        templateName = template.toString(),
                        x = match.x,
                        y = match.y,
                        score = match.score,
                        width = match.width,
                        height = match.height
                    )
                )
            }
        }

        return when (deduplicateMode) {
            "y" -> deduplicateByY(results, tolerance = 30)
            "x" -> deduplicateByX(results, tolerance = 30)
            else -> results
        }
    }

    /**
     * 查找单个模板的所有匹配位置（非最大值抑制）
     * 使用多次匹配 + 掩码覆盖已匹配区域
     */
    private fun findAllMatchesForTemplate(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = 0.8f,
        maxMatches: Int = 10
    ): List<MatchResult> {
        val matches = mutableListOf<MatchResult>()
        var srcMat: Mat? = null
        var tmplMat: Mat? = null
        var resultMat: Mat? = null

        try {
            srcMat = Mat()
            tmplMat = Mat()
            Utils.bitmapToMat(source, srcMat)
            Utils.bitmapToMat(template, tmplMat)

            // 如果模板大于源图，直接返回空
            if (tmplMat.cols() > srcMat.cols() || tmplMat.rows() > srcMat.rows()) {
                return emptyList()
            }

            // 转为灰度图提高匹配精度
            val srcGray = Mat()
            val tmplGray = Mat()
            Imgproc.cvtColor(srcMat, srcGray, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.cvtColor(tmplMat, tmplGray, Imgproc.COLOR_RGBA2GRAY)

            val resultCols = srcGray.cols() - tmplGray.cols() + 1
            val resultRows = srcGray.rows() - tmplGray.rows() + 1

            // 创建与 resultMat 相同尺寸的掩码
            val mask = Mat(resultRows, resultCols, CvType.CV_8U, Scalar(255.0))

            for (i in 0 until maxMatches) {
                resultMat = Mat()
                Imgproc.matchTemplate(srcGray, tmplGray, resultMat, Imgproc.TM_CCOEFF_NORMED)

                // 在掩码区域内找最大值
                val minMaxLoc = Core.minMaxLoc(resultMat, mask)
                val maxVal = minMaxLoc.maxVal

                if (maxVal < threshold) break

                val maxLoc = minMaxLoc.maxLoc
                val centerX = (maxLoc.x + tmplMat.cols() / 2).toInt()
                val centerY = (maxLoc.y + tmplMat.rows() / 2).toInt()

                matches.add(
                    MatchResult(
                        x = centerX,
                        y = centerY,
                        score = maxVal.toFloat(),
                        width = tmplMat.cols(),
                        height = tmplMat.rows()
                    )
                )

                // 在掩码中标记已匹配区域
                val expand = 30
                val rectX = (maxLoc.x.toInt() - expand).coerceAtLeast(0)
                val rectY = (maxLoc.y.toInt() - expand).coerceAtLeast(0)
                val rectW = (tmplMat.cols() + expand * 2).coerceAtMost(mask.cols() - rectX)
                val rectH = (tmplMat.rows() + expand * 2).coerceAtMost(mask.rows() - rectY)

                // ✅ 确保宽高大于 0
                if (rectW > 0 && rectH > 0) {
                    val expandedRect = Rect(rectX, rectY, rectW, rectH)
                    // ✅ 使用 Imgproc.rectangle 替代 Core.rectangle
                    Imgproc.rectangle(mask, expandedRect, Scalar(0.0), -1)
                }

                resultMat.release()
                resultMat = null
            }

            srcGray.release()
            tmplGray.release()
            mask.release()

            return matches

        } catch (e: Exception) {
            Log.e(TAG, "findAllMatchesForTemplate 异常", e)
            return emptyList()
        } finally {
            srcMat?.release()
            tmplMat?.release()
            resultMat?.release()
        }
    }

    /**
     * 按 Y 坐标去重（同一 Y 位置只保留置信度最高的）
     * @param results 原始匹配结果列表
     * @param tolerance Y 坐标容差（像素）
     * @return 去重后的结果列表
     */
    private fun deduplicateByY(
        results: List<TemplateMatchResult>,
        tolerance: Int = 30
    ): List<TemplateMatchResult> {
        if (results.size <= 1) return results

        // 按 Y 坐标排序
        val sorted = results.sortedBy { it.y }
        val deduplicated = mutableListOf<TemplateMatchResult>()
        var currentGroup = mutableListOf<TemplateMatchResult>()

        for (result in sorted) {
            if (currentGroup.isEmpty()) {
                currentGroup.add(result)
                continue
            }

            // 检查是否属于同一组（Y 坐标接近）
            val lastY = currentGroup.last().y
            if (abs(result.y - lastY) <= tolerance) {
                currentGroup.add(result)
            } else {
                // 当前组结束，保留置信度最高的
                val best = currentGroup.maxByOrNull { it.score }
                if (best != null) {
                    deduplicated.add(best)
                }
                currentGroup = mutableListOf(result)
            }
        }

        // 处理最后一组
        if (currentGroup.isNotEmpty()) {
            val best = currentGroup.maxByOrNull { it.score }
            if (best != null) {
                deduplicated.add(best)
            }
        }

        Log.d(TAG, "去重前: ${results.size} 个匹配，去重后: ${deduplicated.size} 个匹配")
        return deduplicated
    }



// ==================== OCR 图像预处理方法 ====================

    /**
     * OCR 图像预处理选项
     */
    data class OcrPreprocessOptions(
        val grayscale: Boolean = true,           // 灰度化
        val binary: Boolean = true,              // 二值化
        val denoise: Boolean = true,             // 降噪
        val invert: Boolean = false,             // 反转（黑底白字 → 白底黑字）
        val enhanceContrast: Boolean = false,    // 增强对比度
        val dilate: Boolean = false,             // 膨胀（让文字变粗）
        val erode: Boolean = false               // 腐蚀（去毛刺）
    )

    /**
     * OCR 图像预处理：灰度化 + 二值化 + 降噪
     *
     * @param bitmap 原始 Bitmap
     * @param options 预处理选项
     * @return 预处理后的 Bitmap（需要调用方回收）
     */
    fun preprocessForOcr(
        bitmap: Bitmap,
        options: OcrPreprocessOptions = OcrPreprocessOptions()
    ): Bitmap? {
        if (bitmap.isRecycled) {
            Log.e(TAG, "preprocessForOcr: Bitmap 已回收")
            return null
        }

        var srcMat: Mat? = null
        var resultMat: Mat? = null
        var grayMat: Mat? = null
        var binaryMat: Mat? = null
        var denoisedMat: Mat? = null

        try {
            // 1. 转 Mat
            srcMat = Mat()
            Utils.bitmapToMat(bitmap, srcMat)

            // 2. 灰度化
            grayMat = if (options.grayscale) {
                val gray = Mat()
                Imgproc.cvtColor(srcMat, gray, Imgproc.COLOR_RGBA2GRAY)
                gray
            } else {
                srcMat?.clone() ?: Mat()
            }

            // 3. 降噪（中值滤波）
            denoisedMat = if (options.denoise) {
                val denoised = Mat()
                Imgproc.medianBlur(grayMat, denoised, 3)
                denoised
            } else {
                grayMat?.clone() ?: Mat()
            }

            // 4. 二值化（自适应阈值，对光照不均更鲁棒）
            binaryMat = if (options.binary) {
                val binary = Mat()
                Imgproc.adaptiveThreshold(
                    denoisedMat, binary,
                    255.0,
                    Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
                    Imgproc.THRESH_BINARY,
                    15,    // 块大小（奇数）
                    3.0    // 常量
                )
                binary
            } else {
                denoisedMat?.clone() ?: Mat()

            }

            // 5. 反转（如果指定）
            val finalMat = if (options.invert) {
                val inverted = Mat()
                Core.bitwise_not(binaryMat, inverted)
                inverted
            } else {
                binaryMat.clone()
            }

            // 6. 形态学操作（可选）
            val processedMat = when {
                options.dilate -> {
                    val dilated = Mat()
                    val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, org.opencv.core.Size(3.0, 3.0))
                    Imgproc.dilate(finalMat, dilated, kernel)
                    dilated
                }
                options.erode -> {
                    val eroded = Mat()
                    val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, org.opencv.core.Size(3.0, 3.0))
                    Imgproc.erode(finalMat, eroded, kernel)
                    eroded
                }
                else -> finalMat
            }

            // 7. 转回 Bitmap
            resultMat = processedMat
            val resultBitmap = Bitmap.createBitmap(resultMat.cols(), resultMat.rows(), Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(resultMat, resultBitmap)

            Log.d(TAG, "preprocessForOcr: 预处理完成，尺寸=${resultBitmap.width}x${resultBitmap.height}")
            return resultBitmap

        } catch (e: Exception) {
            Log.e(TAG, "preprocessForOcr: 预处理失败", e)
            return null
        } finally {
            srcMat?.release()
            grayMat?.release()
            binaryMat?.release()
            denoisedMat?.release()
            resultMat?.release()
        }
    }

    /**
     * 快速预处理：灰度 + 二值化 + 降噪（最常用配置）
     */
    fun preprocessForOcrFast(bitmap: Bitmap): Bitmap? {
        return preprocessForOcr(
            bitmap,
            OcrPreprocessOptions(
                grayscale = true,
                binary = true,
                denoise = true,
                invert = false
            )
        )
    }

    /**
     * 针对深色背景浅色文字的预处理（反转）
     */
    fun preprocessForOcrDarkBackground(bitmap: Bitmap): Bitmap? {
        return preprocessForOcr(
            bitmap,
            OcrPreprocessOptions(
                grayscale = true,
                binary = true,
                denoise = true,
                invert = true
            )
        )
    }


    /**
     * 按 X 坐标去重（同一 X 位置只保留置信度最高的）
     * 适用于同一水平线上有多个目标的场景（如左右建筑）
     */
    private fun deduplicateByX(
        results: List<TemplateMatchResult>,
        tolerance: Int = 30
    ): List<TemplateMatchResult> {
        if (results.size <= 1) return results

        val sorted = results.sortedBy { it.x }
        val deduplicated = mutableListOf<TemplateMatchResult>()
        var currentGroup = mutableListOf<TemplateMatchResult>()

        for (result in sorted) {
            if (currentGroup.isEmpty()) {
                currentGroup.add(result)
                continue
            }

            val lastX = currentGroup.last().x
            if (abs(result.x - lastX) <= tolerance) {
                currentGroup.add(result)
            } else {
                val best = currentGroup.maxByOrNull { it.score }
                if (best != null) {
                    deduplicated.add(best)
                }
                currentGroup = mutableListOf(result)
            }
        }

        if (currentGroup.isNotEmpty()) {
            val best = currentGroup.maxByOrNull { it.score }
            if (best != null) {
                deduplicated.add(best)
            }
        }

        Log.d(TAG, "按X去重前: ${results.size} 个匹配，去重后: ${deduplicated.size} 个匹配")
        return deduplicated
    }

}