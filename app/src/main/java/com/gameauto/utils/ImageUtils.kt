package com.gameauto.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Log
import kotlin.math.abs
import android.graphics.Point

/**
 * 图像识别工具类
 * 
 * 功能：
 * - 模板匹配（简化版，不依赖 OpenCV）
 * - 图像相似度计算
 * - 区域颜色检测
 * 
 * 注意：如果需要更精确的图像识别，建议集成 OpenCV
 * OpenCV Android SDK: https://opencv.org/releases/
 */
object ImageUtils {

    private const val TAG = "ImageUtils"
    private const val MATCH_THRESHOLD = 0.8f  // 匹配阈值（80%相似度）

    /**
     * 从文件加载 Bitmap
     * 
     * @param filePath 图片文件路径
     * @return Bitmap 或 null（加载失败）
     */
    fun loadBitmapFromFile(filePath: String): Bitmap? {
        return try {
            BitmapFactory.decodeFile(filePath)
        } catch (e: Exception) {
            Log.e(TAG, "加载图片失败: $filePath", e)
            null
        }
    }

    /**
     * 在大图中查找小图（模板匹配）
     * 如果尺寸相同，直接比较；否则使用滑动窗口
     * 
     * @param source 大图（屏幕截图或截取的区域）
     * @param template 小图（要查找的按钮图片）
     * @param threshold 匹配阈值（0.0-1.0）
     * @return 匹配位置（x, y）或 null（未找到）
     */
    fun findTemplate(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        if (template.width > source.width || template.height > source.height) {
            Log.w(TAG, "模板图片大于源图片: template=${template.width}x${template.height}, source=${source.width}x${source.height}")
            return null
        }

        // 如果尺寸相同，直接比较（最快）
        if (source.width == template.width && source.height == template.height) {
            val score = compareBitmaps(source, template)
            Log.d(TAG, "尺寸相同，直接比较: score=$score")
            if (score >= threshold) {
                return MatchResult(
                    x = template.width / 2,
                    y = template.height / 2,
                    score = score,
                    width = template.width,
                    height = template.height
                )
            }
            return null
        }

        // 尺寸不同，使用滑动窗口（粗搜索 + 精细搜索）
        var bestX = 0
        var bestY = 0
        var bestScore = -1f

        // 粗搜索：步长 8
        val coarseStep = 8
        for (y in 0..(source.height - template.height) step coarseStep) {
            for (x in 0..(source.width - template.width) step coarseStep) {
                val score = calculateSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        // 精细搜索：在最佳位置附近
        val fineStep = 1
        val searchRange = coarseStep
        for (y in (bestY - searchRange).coerceAtLeast(0)..(bestY + searchRange).coerceAtMost(source.height - template.height) step fineStep) {
            for (x in (bestX - searchRange).coerceAtLeast(0)..(bestX + searchRange).coerceAtMost(source.width - template.width) step fineStep) {
                val score = calculateSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        Log.d(TAG, "滑动窗口匹配: x=$bestX, y=$bestY, score=$bestScore")

        if (bestScore >= threshold) {
            return MatchResult(
                x = bestX + template.width / 2,
                y = bestY + template.height / 2,
                score = bestScore,
                width = template.width,
                height = template.height
            )
        }

        return null
    }

    /**
     * 直接比较两个相同尺寸的 Bitmap
     * 使用采样比较，性能最优
     */
    private fun compareBitmaps(b1: Bitmap, b2: Bitmap): Float {
        if (b1.width != b2.width || b1.height != b2.height) {
            return 0f
        }

        // 使用采样步长，每隔几个像素比较一次
        val step = 4
        var matchCount = 0
        var totalCount = 0

        for (y in 0 until b1.height step step) {
            for (x in 0 until b1.width step step) {
                val color1 = b1.getPixel(x, y)
                val color2 = b2.getPixel(x, y)

                val gray1 = (android.graphics.Color.red(color1) * 0.299 +
                            android.graphics.Color.green(color1) * 0.587 +
                            android.graphics.Color.blue(color1) * 0.114).toInt()
                val gray2 = (android.graphics.Color.red(color2) * 0.299 +
                            android.graphics.Color.green(color2) * 0.587 +
                            android.graphics.Color.blue(color2) * 0.114).toInt()

                val diff = abs(gray1 - gray2)
                if (diff < 30) {
                    matchCount++
                }
                totalCount++
            }
        }

        return if (totalCount > 0) matchCount.toFloat() / totalCount else 0f
    }

    /**
     * 数据类：表示屏幕上的一个矩形区域
     */
    data class Region(
        val x: Int,      // 左上角 X 坐标
        val y: Int,      // 左上角 Y 坐标
        val width: Int,  // 宽度
        val height: Int  // 高度
    ) {
        /**
         * 从百分比创建区域（相对于屏幕尺寸）
         * @param screenW 屏幕宽度
         * @param screenH 屏幕高度
         */
        companion object {
            fun fromPercent(
                xPercent: Float,
                yPercent: Float,
                widthPercent: Float,
                heightPercent: Float,
                screenW: Int,
                screenH: Int
            ): Region {
                return Region(
                    x = (xPercent * screenW).toInt(),
                    y = (yPercent * screenH).toInt(),
                    width = (widthPercent * screenW).toInt(),
                    height = (heightPercent * screenH).toInt()
                )
            }
            
            /**
             * 从像素值创建区域（类似 Python 的 region=(x, y, width, height)）
             * @param x 左上角 X 坐标（像素）
             * @param y 左上角 Y 坐标（像素）
             * @param width 宽度（像素）
             * @param height 高度（像素）
             */
            fun fromPixels(x: Int, y: Int, width: Int, height: Int): Region {
                return Region(x, y, width, height)
            }
        }
    }

    /**
     * 在指定区域内查找模板（先截取区域，再与模板对比）
     * 
     * @param source 大图（屏幕截图）
     * @param template 小图（要查找的按钮图片）
     * @param region 指定搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值（0.0-1.0）
     * @return 匹配位置（x, y）或 null（未找到）
     */
    fun findTemplateInRegion(
        source: Bitmap,
        template: Bitmap,
        region: Region? = null,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        try {
            // 确定搜索范围
            val searchX = region?.x ?: 0
            val searchY = region?.y ?: 0
            val searchW = minOf(region?.width ?: source.width, source.width - searchX)
            val searchH = minOf(region?.height ?: source.height, source.height - searchY)

            // 边界检查
            if (searchW <= 0 || searchH <= 0) {
                Log.w(TAG, "搜索区域无效: region=$region, source=${source.width}x${source.height}")
                return null
            }

            Log.d(TAG, "截取区域: ($searchX,$searchY,$searchW,$searchH), 模板=${template.width}x${template.height}")

            // 先截取指定区域
            val regionBitmap = try {
                Bitmap.createBitmap(source, searchX, searchY, searchW, searchH)
            } catch (e: Exception) {
                Log.e(TAG, "截取区域失败: ${e.message}")
                return null
            }

            // 检查区域是否比模板小
            if (regionBitmap.width < template.width || regionBitmap.height < template.height) {
                Log.w(TAG, "区域尺寸(${regionBitmap.width}x${regionBitmap.height})小于模板(${template.width}x${template.height})")
                regionBitmap.recycle()
                return null
            }

            Log.d(TAG, "开始模板匹配...")

            // 在截取的区域内进行模板匹配
            val result = findTemplate(regionBitmap, template, threshold)

            Log.d(TAG, "模板匹配完成: result=${result != null}")

            // 回收区域 Bitmap
            regionBitmap.recycle()

            // 如果找到匹配，调整坐标为原图坐标
            if (result != null) {
                return MatchResult(
                    x = result.x + searchX,
                    y = result.y + searchY,
                    score = result.score,
                    width = result.width,
                    height = result.height
                )
            }

            return null
        } catch (e: Exception) {
            Log.e(TAG, "findTemplateInRegion 异常: ${e.message}", e)
            return null
        }
    }

    /**
     * 区域模板匹配（返回分数版本）
     * 与 findTemplateInRegion 相同，但返回 Pair<MatchResult?, Float>
     * 即使低于阈值也会返回最高分数，用于调试
     */
    fun findTemplateInRegionWithScore(
        source: Bitmap,
        template: Bitmap,
        region: Region? = null,
        threshold: Float = MATCH_THRESHOLD
    ): Pair<MatchResult?, Float> {
        try {
            val searchX = region?.x ?: 0
            val searchY = region?.y ?: 0
            val searchW = minOf(region?.width ?: source.width, source.width - searchX)
            val searchH = minOf(region?.height ?: source.height, source.height - searchY)

            if (searchW <= 0 || searchH <= 0) return Pair(null, 0f)

            val regionBitmap = try {
                Bitmap.createBitmap(source, searchX, searchY, searchW, searchH)
            } catch (e: Exception) {
                return Pair(null, 0f)
            }

            if (regionBitmap.width < template.width || regionBitmap.height < template.height) {
                regionBitmap.recycle()
                return Pair(null, 0f)
            }

            val (match, score) = findTemplateWithScore(regionBitmap, template, threshold)
            regionBitmap.recycle()

            if (match != null) {
                return Pair(MatchResult(
                    x = match.x + searchX,
                    y = match.y + searchY,
                    score = match.score,
                    width = match.width,
                    height = match.height
                ), score)
            }

            return Pair(null, score)
        } catch (e: Exception) {
            Log.e(TAG, "findTemplateInRegionWithScore 异常: ${e.message}", e)
            return Pair(null, 0f)
        }
    }

    /**
     * 模板匹配（返回分数版本）
     * 始终返回最高分数，即使低于阈值
     */
    fun findTemplateWithScore(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD
    ): Pair<MatchResult?, Float> {
        if (template.width > source.width || template.height > source.height) {
            return Pair(null, 0f)
        }

        if (source.width == template.width && source.height == template.height) {
            val score = compareBitmaps(source, template)
            if (score >= threshold) {
                return Pair(MatchResult(
                    x = template.width / 2,
                    y = template.height / 2,
                    score = score,
                    width = template.width,
                    height = template.height
                ), score)
            }
            return Pair(null, score)
        }

        var bestX = 0
        var bestY = 0
        var bestScore = -1f

        val coarseStep = 8
        for (y in 0..(source.height - template.height) step coarseStep) {
            for (x in 0..(source.width - template.width) step coarseStep) {
                val score = calculateSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        val fineStep = 1
        val searchRange = coarseStep
        for (y in (bestY - searchRange).coerceAtLeast(0)..(bestY + searchRange).coerceAtMost(source.height - template.height) step fineStep) {
            for (x in (bestX - searchRange).coerceAtLeast(0)..(bestX + searchRange).coerceAtMost(source.width - template.width) step fineStep) {
                val score = calculateSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        if (bestScore >= threshold) {
            return Pair(MatchResult(
                x = bestX + template.width / 2,
                y = bestY + template.height / 2,
                score = bestScore,
                width = template.width,
                height = template.height
            ), bestScore)
        }

        return Pair(null, bestScore)
    }

    /**
     * 多尺度模板匹配（处理不同分辨率）
     * 在不同缩放比例下尝试匹配模板
     * 
     * @param source 大图（屏幕截图）
     * @param template 小图（要查找的按钮图片）
     * @param scales 缩放比例列表（如 [0.8f, 1.0f, 1.2f]）
     * @param threshold 匹配阈值
     * @return 最佳匹配结果
     */
    fun findTemplateMultiScale(
        source: Bitmap,
        template: Bitmap,
        scales: FloatArray = floatArrayOf(0.8f, 0.9f, 1.0f, 1.1f, 1.2f),
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        var bestResult: MatchResult? = null
        var bestScore = -1f

        for (scale in scales) {
            // 缩放模板
            val scaledWidth = (template.width * scale).toInt()
            val scaledHeight = (template.height * scale).toInt()
            
            if (scaledWidth <= 0 || scaledHeight <= 0) continue
            if (scaledWidth > source.width || scaledHeight > source.height) continue

            val scaledTemplate = Bitmap.createScaledBitmap(template, scaledWidth, scaledHeight, true)
            
            // 在缩放后的模板上执行匹配
            val result = findTemplate(source, scaledTemplate, threshold)
            
            if (result != null && result.score > bestScore) {
                bestScore = result.score
                bestResult = result
            }
            
            scaledTemplate.recycle()
        }

        Log.d(TAG, "多尺度匹配结果: 最佳置信度=$bestScore, 阈值=$threshold")
        return bestResult
    }

    /**
     * 计算模板在某位置的相似度（使用归一化相关系数 NCC）
     * 与 OpenCV 的 TM_CCOEFF_NORMED 算法类似
     */
    fun calculateSimilarity(
        source: Bitmap,
        template: Bitmap,
        startX: Int,
        startY: Int
    ): Float {
        try {
            // 边界检查
            if (startX < 0 || startY < 0 || 
                startX + template.width > source.width || 
                startY + template.height > source.height) {
                return 0f
            }

            // 使用采样步长，每隔几个像素比较一次（提高性能）
            val step = 4
            
            var matchCount = 0
            var totalCount = 0
            
            for (ty in 0 until template.height step step) {
                for (tx in 0 until template.width step step) {
                    val sx = startX + tx
                    val sy = startY + ty
                    
                    val sourceColor = source.getPixel(sx, sy)
                    val templateColor = template.getPixel(tx, ty)
                    
                    // 计算灰度差值
                    val sourceGray = (Color.red(sourceColor) * 0.299 + 
                                      Color.green(sourceColor) * 0.587 + 
                                      Color.blue(sourceColor) * 0.114).toInt()
                    val templateGray = (Color.red(templateColor) * 0.299 + 
                                        Color.green(templateColor) * 0.587 + 
                                        Color.blue(templateColor) * 0.114).toInt()
                    
                    val diff = abs(sourceGray - templateGray)
                    
                    // 如果差值小于阈值，认为匹配
                    if (diff < 30) {
                        matchCount++
                    }
                    
                    totalCount++
                }
            }
            
            if (totalCount == 0) return 0f
            
            // 返回匹配比例
            return matchCount.toFloat() / totalCount
        } catch (e: Exception) {
            Log.e(TAG, "计算相似度异常: ${e.message}")
            return 0f
        }
    }

    /**
     * 判断两个颜色是否相似
     */
    private fun isColorSimilar(color1: Int, color2: Int, tolerance: Int): Boolean {
        val r1 = Color.red(color1)
        val g1 = Color.green(color1)
        val b1 = Color.blue(color1)

        val r2 = Color.red(color2)
        val g2 = Color.green(color2)
        val b2 = Color.blue(color2)

        return abs(r1 - r2) <= tolerance &&
               abs(g1 - g2) <= tolerance &&
               abs(b1 - b2) <= tolerance
    }

    /**
     * 检测区域颜色是否匹配
     * 
     * @param bitmap 截图
     * @param x 区域起始X
     * @param y 区域起始Y
     * @param width 区域宽度
     * @param height 区域高度
     * @param targetColor 目标颜色
     * @param tolerance 颜色容差
     * @return 是否匹配
     */
    fun checkRegionColor(
        bitmap: Bitmap,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        targetColor: Int,
        tolerance: Int = 30
    ): Boolean {
        var matchCount = 0
        var totalCount = 0

        for (py in y until (y + height)) {
            for (px in x until (x + width)) {
                if (px < bitmap.width && py < bitmap.height) {
                    val color = bitmap.getPixel(px, py)
                    if (isColorSimilar(color, targetColor, tolerance)) {
                        matchCount++
                    }
                    totalCount++
                }
            }
        }

        // 80% 以上像素匹配则认为成功
        return totalCount > 0 && matchCount.toFloat() / totalCount >= 0.8f
    }

    /**
     * 检测屏幕是否包含特定颜色（用于检测弹窗、状态等）
     */
    fun hasColor(bitmap: Bitmap, targetColor: Int, tolerance: Int = 30): Boolean {
        // 采样检测，每隔 50 像素检测一次
        for (y in 0 until bitmap.height step 50) {
            for (x in 0 until bitmap.width step 50) {
                val color = bitmap.getPixel(x, y)
                if (isColorSimilar(color, targetColor, tolerance)) {
                    return true
                }
            }
        }
        return false
    }
    
    /**
     * 检测特定区域是否包含目标颜色
     */
    fun hasColorInRegion(
        bitmap: Bitmap,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        targetColor: Int,
        tolerance: Int = 30
    ): Boolean {
        // 确保坐标在有效范围内
        val safeX = maxOf(0, minOf(x, bitmap.width - 1))
        val safeY = maxOf(0, minOf(y, bitmap.height - 1))
        val safeWidth = minOf(width, bitmap.width - safeX)
        val safeHeight = minOf(height, bitmap.height - safeY)
        
        if (safeWidth <= 0 || safeHeight <= 0) return false
        
        // 采样检测区域内的颜色
        for (py in safeY until safeY + safeHeight step 10) {
            for (px in safeX until safeX + safeWidth step 10) {
                val color = bitmap.getPixel(px, py)
                if (isColorSimilar(color, targetColor, tolerance)) {
                    return true
                }
            }
        }
        return false
    }
    
    /**
     * 按比例检测区域颜色
     */
    fun checkRegionColorByPercent(
        bitmap: Bitmap,
        xPercent: Float,
        yPercent: Float,
        widthPercent: Float,
        heightPercent: Float,
        targetColor: Int,
        tolerance: Int = 30
    ): Boolean {
        val x = (xPercent * bitmap.width).toInt()
        val y = (yPercent * bitmap.height).toInt()
        val width = (widthPercent * bitmap.width).toInt()
        val height = (heightPercent * bitmap.height).toInt()
        return checkRegionColor(bitmap, x, y, width, height, targetColor, tolerance)
    }

    // ==================== 多尺度匹配（解决分辨率差异） ====================

    /**
     * 多尺度模板匹配
     * 
     * 解决分辨率差异问题：
     * - 截图分辨率：1920x1080
     * - 模板分辨率：1280x720（按钮20x20）
     * - 自动缩放模板进行匹配
     * 
     * @param source 大图（屏幕截图）
     * @param template 小图（按钮模板）
     * @param threshold 匹配阈值
     * @param scales 缩放比例列表（默认 0.5-2.0）
     * @return 匹配结果
     */
    fun findTemplateMultiScale(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD,
        scales: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    ): MatchResult? {
        var bestResult: MatchResult? = null
        var bestScore = 0f

        for (scale in scales) {
            // 缩放模板
            val scaledWidth = (template.width * scale).toInt()
            val scaledHeight = (template.height * scale).toInt()

            if (scaledWidth <= 0 || scaledHeight <= 0) continue
            if (scaledWidth > source.width || scaledHeight > source.height) continue

            val scaledTemplate = scaleBitmap(template, scaledWidth, scaledHeight)
            
            // 在全屏搜索
            val result = findTemplate(source, scaledTemplate, threshold * 0.9f)  // 略降低阈值
            
            if (result != null && result.score > bestScore) {
                bestScore = result.score
                bestResult = MatchResult(
                    x = result.x,
                    y = result.y,
                    score = result.score,
                    width = scaledWidth,
                    height = scaledHeight,
                    scale = scale
                )
            }
        }

        Log.d(TAG, "多尺度匹配结果: ${bestResult?.x},${bestResult?.y} score=${bestResult?.score} scale=${bestResult?.scale}")
        return if (bestScore >= threshold) bestResult else null
    }

    /**
     * 多尺度 + 区域匹配
     * 
     * 在指定区域进行多尺度匹配，提高效率和精度
     * 
     * @param source 大图（屏幕截图）
     * @param template 小图（按钮模板）
     * @param regionX 区域起始X（像素）
     * @param regionY 区域起始Y（像素）
     * @param regionWidth 区域宽度（像素）
     * @param regionHeight 区域高度（像素）
     * @param threshold 匹配阈值
     * @param scales 缩放比例列表
     * @return 匹配结果（坐标为原图坐标）
     */
    fun findTemplateInRegionMultiScale(
        source: Bitmap,
        template: Bitmap,
        regionX: Int,
        regionY: Int,
        regionWidth: Int,
        regionHeight: Int,
        threshold: Float = MATCH_THRESHOLD,
        scales: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    ): MatchResult? {
        // 1. 截取指定区域
        val regionBitmap = cropRegion(source, regionX, regionY, regionWidth, regionHeight)
        
        // 2. 在区域内进行多尺度匹配
        val regionResult = findTemplateMultiScale(regionBitmap, template, threshold, scales)
        
        if (regionResult != null) {
            // 3. 转换为原图坐标
            return MatchResult(
                x = regionX + regionResult.x,  // 加上区域偏移
                y = regionY + regionResult.y,
                score = regionResult.score,
                width = regionResult.width,
                height = regionResult.height,
                scale = regionResult.scale
            )
        }
        
        return null
    }

    /**
     * 多尺度 + 按比例区域匹配
     * 
     * 使用百分比坐标指定区域，适配不同分辨率
     * 
     * @param source 大图（屏幕截图）
     * @param template 小图（按钮模板）
     * @param regionXPercent 区域起始X百分比（0.0-1.0）
     * @param regionYPercent 区域起始Y百分比（0.0-1.0）
     * @param regionWidthPercent 区域宽度百分比（0.0-1.0）
     * @param regionHeightPercent 区域高度百分比（0.0-1.0）
     * @param threshold 匹配阈值
     * @return 匹配结果
     */
    fun findTemplateInRegionByPercent(
        source: Bitmap,
        template: Bitmap,
        regionXPercent: Float,
        regionYPercent: Float,
        regionWidthPercent: Float,
        regionHeightPercent: Float,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        // 转换百分比到像素
        val regionX = (source.width * regionXPercent).toInt()
        val regionY = (source.height * regionYPercent).toInt()
        val regionWidth = (source.width * regionWidthPercent).toInt()
        val regionHeight = (source.height * regionHeightPercent).toInt()

        Log.d(TAG, "按比例区域: x=$regionX, y=$regionY, w=$regionWidth, h=$regionHeight (屏幕${source.width}x${source.height})")

        return findTemplateInRegionMultiScale(
            source, template,
            regionX, regionY, regionWidth, regionHeight,
            threshold
        )
    }

    // ==================== 辅助方法 ====================

    /**
     * 缩放 Bitmap
     */
    private fun scaleBitmap(bitmap: Bitmap, newWidth: Int, newHeight: Int): Bitmap {
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /**
     * 截取指定区域
     */
    private fun cropRegion(bitmap: Bitmap, x: Int, y: Int, width: Int, height: Int): Bitmap {
        // 确保不超出边界
        val safeX = maxOf(0, x)
        val safeY = maxOf(0, y)
        val safeWidth = minOf(width, bitmap.width - safeX)
        val safeHeight = minOf(height, bitmap.height - safeY)

        if (safeWidth <= 0 || safeHeight <= 0) {
            Log.w(TAG, "区域超出边界")
            return bitmap  // 返回原图
        }

        return Bitmap.createBitmap(bitmap, safeX, safeY, safeWidth, safeHeight)
    }

    /**
     * 匹配结果（扩展版，包含缩放信息）
     */
    data class MatchResult(
        val x: Int,       // 匹配位置X（中心点）
        val y: Int,       // 匹配位置Y（中心点）
        val score: Float, // 匹配分数（0.0-1.0）
        val width: Int,   // 匹配到的模板宽度
        val height: Int,  // 匹配到的模板高度
        val scale: Float = 1.0f  // 缩放比例（多尺度匹配时使用）
    )

    // ==================== 高级匹配方法 ====================

    /**
     * 查找所有匹配位置（多个相同按钮）
     * 
     * 用于查找屏幕上所有相同的按钮（如多个领取按钮）
     * 
     * @param source 大图
     * @param template 小图
     * @param threshold 匹配阈值
     * @return 所有匹配位置列表
     */
    fun findAllTemplates(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD
    ): List<MatchResult> {
        val results = mutableListOf<MatchResult>()
        
        // 滑动窗口搜索
        val stepX = template.width / 2
        val stepY = template.height / 2
        
        for (y in 0..(source.height - template.height) step stepY) {
            for (x in 0..(source.width - template.width) step stepX) {
                val score = calculateSimilarity(source, template, x, y)
                if (score >= threshold) {
                    results.add(MatchResult(
                        x = x + template.width / 2,
                        y = y + template.height / 2,
                        score = score,
                        width = template.width,
                        height = template.height
                    ))
                }
            }
        }
        
        Log.d(TAG, "找到 ${results.size} 个匹配位置")
        return results
    }

    /**
     * 灰度模板匹配（更鲁棒，不受颜色变化影响）
     * 
     * 将图片转为灰度后比较，对颜色变化、亮度变化更鲁棒
     * 
     * @param source 大图
     * @param template 小图
     * @param threshold 匹配阈值
     * @return 匹配结果
     */
    fun findTemplateGrayscale(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        // 转为灰度比较
        var bestX = 0
        var bestY = 0
        var bestScore = 0f
        
        val stepX = template.width / 4
        val stepY = template.height / 4
        
        for (y in 0..(source.height - template.height) step stepY) {
            for (x in 0..(source.width - template.width) step stepX) {
                val score = calculateGrayscaleSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }
        
        if (bestScore >= threshold) {
            return MatchResult(
                x = bestX + template.width / 2,
                y = bestY + template.height / 2,
                score = bestScore,
                width = template.width,
                height = template.height
            )
        }
        
        return null
    }

    /**
     * 计算灰度相似度
     */
    private fun calculateGrayscaleSimilarity(
        source: Bitmap,
        template: Bitmap,
        startX: Int,
        startY: Int
    ): Float {
        var matchCount = 0
        var totalCount = 0
        val sampleStep = 3
        
        for (y in 0 until template.height step sampleStep) {
            for (x in 0 until template.width step sampleStep) {
                val sourceX = startX + x
                val sourceY = startY + y
                
                if (sourceX < source.width && sourceY < source.height) {
                    // 转为灰度值
                    val sourceGray = toGrayscale(source.getPixel(sourceX, sourceY))
                    val templateGray = toGrayscale(template.getPixel(x, y))
                    
                    // 比较灰度差
                    if (abs(sourceGray - templateGray) <= 20) {
                        matchCount++
                    }
                    totalCount++
                }
            }
        }
        
        return if (totalCount > 0) matchCount.toFloat() / totalCount else 0f
    }

    /**
     * 转为灰度值
     */
    private fun toGrayscale(color: Int): Int {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        return (r * 0.299 + g * 0.587 + b * 0.114).toInt()  // 标准灰度转换公式
    }

    /**
     * 边缘检测匹配（更精确，适合有明显轮廓的按钮）
     * 
     * 检测图片边缘特征，适合识别有明显轮廓的按钮
     * 
     * @param source 大图
     * @param template 小图
     * @param threshold 匹配阈值
     * @return 匹配结果
     */
    fun findTemplateByEdge(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        // 简化的边缘检测：比较相邻像素的差值
        var bestX = 0
        var bestY = 0
        var bestScore = 0f
        
        val stepX = template.width / 4
        val stepY = template.height / 4
        
        for (y in 0..(source.height - template.height) step stepY) {
            for (x in 0..(source.width - template.width) step stepX) {
                val score = calculateEdgeSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }
        
        if (bestScore >= threshold) {
            return MatchResult(
                x = bestX + template.width / 2,
                y = bestY + template.height / 2,
                score = bestScore,
                width = template.width,
                height = template.height
            )
        }
        
        return null
    }

    /**
     * 计算边缘相似度
     */
    private fun calculateEdgeSimilarity(
        source: Bitmap,
        template: Bitmap,
        startX: Int,
        startY: Int
    ): Float {
        var matchCount = 0
        var totalCount = 0
        
        // 检测边缘点（相邻像素差值大）
        for (y in 1 until template.height - 1) {
            for (x in 1 until template.width - 1) {
                val sourceX = startX + x
                val sourceY = startY + y
                
                if (sourceX < source.width - 1 && sourceY < source.height - 1) {
                    // 计算边缘强度（相邻像素差值）
                    val templateEdge = getEdgeStrength(template, x, y)
                    val sourceEdge = getEdgeStrength(source, sourceX, sourceY)
                    
                    // 比较边缘强度
                    if (abs(templateEdge - sourceEdge) <= 30) {
                        matchCount++
                    }
                    totalCount++
                }
            }
        }
        
        return if (totalCount > 0) matchCount.toFloat() / totalCount else 0f
    }

    /**
     * 获取边缘强度（简化版）
     */
    private fun getEdgeStrength(bitmap: Bitmap, x: Int, y: Int): Int {
        val center = toGrayscale(bitmap.getPixel(x, y))
        val right = toGrayscale(bitmap.getPixel(x + 1, y))
        val bottom = toGrayscale(bitmap.getPixel(x, y + 1))
        
        // 边缘强度 = 与相邻像素的差值
        return abs(center - right) + abs(center - bottom)
    }

    /**
     * 智能匹配（自动选择最佳匹配方式）
     * 
     * 根据模板特征自动选择：灰度匹配、边缘匹配、普通匹配
     * 
     * @param source 大图
     * @param template 小图
     * @param threshold 匹配阈值
     * @return 匹配结果
     */
    fun findTemplateSmart(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD
    ): MatchResult? {
        // 先尝试普通匹配
        val normalResult = findTemplate(source, template, threshold)
        if (normalResult != null && normalResult.score >= threshold) {
            return normalResult
        }
        
        // 尝试灰度匹配
        val grayscaleResult = findTemplateGrayscale(source, template, threshold)
        if (grayscaleResult != null && grayscaleResult.score >= threshold) {
            Log.d(TAG, "使用灰度匹配成功")
            return grayscaleResult
        }
        
        // 尝试边缘匹配
        val edgeResult = findTemplateByEdge(source, template, threshold)
        if (edgeResult != null && edgeResult.score >= threshold) {
            Log.d(TAG, "使用边缘匹配成功")
            return edgeResult
        }
        
        // 尝试多尺度匹配
        val multiScaleResult = findTemplateMultiScale(source, template, threshold * 0.9f)
        if (multiScaleResult != null) {
            Log.d(TAG, "使用多尺度匹配成功")
            return multiScaleResult
        }
        
        return null
    }

    /**
     * 检测按钮是否存在（快速检测）
     * 
     * 在指定区域快速检测是否有按钮特征
     * 
     * @param source 截图
     * @param xPercent 区域X百分比
     * @param yPercent 区域Y百分比
     * @param widthPercent 区域宽度百分比
     * @param heightPercent 区域高度百分比
     * @return 是否存在按钮特征（有明显颜色变化）
     */
    fun hasButtonInRegion(
        source: Bitmap,
        xPercent: Float,
        yPercent: Float,
        widthPercent: Float,
        heightPercent: Float
    ): Boolean {
        val x = (source.width * xPercent).toInt()
        val y = (source.height * yPercent).toInt()
        val width = (source.width * widthPercent).toInt()
        val height = (source.height * heightPercent).toInt()
        
        // 检测区域内是否有明显的颜色变化（按钮特征）
        var colorVariance = 0
        var prevColor = 0
        
        for (py in y until (y + height) step 5) {
            for (px in x until (x + width) step 5) {
                if (px < source.width && py < source.height) {
                    val color = source.getPixel(px, py)
                    if (prevColor != 0) {
                        colorVariance += colorDiff(color, prevColor)
                    }
                    prevColor = color
                }
            }
        }
        
        // 颜色变化大说明有按钮
        return colorVariance > 500
    }

    /**
     * 计算颜色差异
     */
    private fun colorDiff(color1: Int, color2: Int): Int {
        return abs(Color.red(color1) - Color.red(color2)) +
               abs(Color.green(color1) - Color.green(color2)) +
               abs(Color.blue(color1) - Color.blue(color2))
    }

    // ==================== 图像预处理（提高识别精度） ====================

    /**
     * 对图片进行预处理，提高模板匹配的准确率
     * 
     * 处理步骤：
     * 1. 灰度化 — 将彩色图片转为灰度，消除颜色差异干扰
     * 2. 高斯模糊 — 去除噪点，让边缘更平滑
     * 3. 对比度增强 — 拉开明暗差距，让特征更明显
     * 
     * 为什么需要预处理？
     * - 不同设备屏幕色温不同，直接匹配容易失败
     * - 游戏画面可能有动态噪点
     * - 预处理后相同的UI元素更容易被识别
     * 
     * @param source 原始彩色图片
     * @return 预处理后的灰度图片（新Bitmap，调用方需 recycle）
     */
    fun preprocessForMatching(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        
        // 创建灰度图
        val grayBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        
        // 步骤1：灰度化 + 对比度增强
        // 使用加权平均法：Gray = R*0.299 + G*0.587 + B*0.114
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        
        // 先计算平均灰度（用于对比度增强）
        var sumGray = 0L
        val grayValues = IntArray(pixels.size)
        for (i in pixels.indices) {
            val pixel = pixels[i]
            val gray = (Color.red(pixel) * 0.299 + 
                       Color.green(pixel) * 0.587 + 
                       Color.blue(pixel) * 0.114).toInt()
            grayValues[i] = gray
            sumGray += gray
        }
        val avgGray = (sumGray / pixels.size).toInt()
        
        // 步骤2：对比度增强 + 写入灰度值
        // 让亮的更亮、暗的更暗，拉开层次
        for (i in pixels.indices) {
            var gray = grayValues[i]
            // 对比度拉伸：偏离平均值越多，拉伸越强
            gray = avgGray + ((gray - avgGray) * 1.3).toInt()
            gray = gray.coerceIn(0, 255)
            pixels[i] = Color.rgb(gray, gray, gray)
        }
        grayBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        
        // 步骤3：简单去噪（3x3 中值滤波）
        // 每个像素取周围3x3区域的中值，去除孤立噪点
        val denoised = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val denoisedPixels = IntArray(width * height)
        grayBitmap.getPixels(denoisedPixels, 0, width, 0, 0, width, height)
        
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                // 收集 3x3 区域的灰度值
                val neighbors = IntArray(9)
                var idx = 0
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val px = denoisedPixels[(y + dy) * width + (x + dx)]
                        neighbors[idx] = Color.red(px) // 灰度图 RGB 三通道相同
                        idx++
                    }
                }
                // 取中值（排序后取第5个）
                neighbors.sort()
                val median = neighbors[4]
                denoisedPixels[y * width + x] = Color.rgb(median, median, median)
            }
        }
        denoised.setPixels(denoisedPixels, 0, width, 0, 0, width, height)
        
        grayBitmap.recycle()
        return denoised
    }


    // ImageUtils.kt

    /**
     * 灰度匹配在指定区域内查找模板（忽略颜色变化）
     *
     * @param source 大图（屏幕截图）
     * @param template 小图（模板）
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值
     * @return 匹配结果
     */
    fun findTemplateGrayscaleInRegion(
        source: Bitmap,
        template: Bitmap,
        region: Region? = null,
        threshold: Float = 0.7f
    ): MatchResult? {
        try {
            val searchX = region?.x ?: 0
            val searchY = region?.y ?: 0
            val searchW = minOf(region?.width ?: source.width, source.width - searchX)
            val searchH = minOf(region?.height ?: source.height, source.height - searchY)

            if (searchW <= 0 || searchH <= 0) {
                Log.w(TAG, "搜索区域无效")
                return null
            }

            // 截取区域
            val regionBitmap = try {
                Bitmap.createBitmap(source, searchX, searchY, searchW, searchH)
            } catch (e: Exception) {
                Log.e(TAG, "截取区域失败: ${e.message}")
                return null
            }

            if (regionBitmap.width < template.width || regionBitmap.height < template.height) {
                regionBitmap.recycle()
                return null
            }

            // ✅ 在区域内进行灰度匹配
            val result = findTemplateGrayscale(regionBitmap, template, threshold)
            regionBitmap.recycle()

            if (result != null) {
                return MatchResult(
                    x = result.x + searchX,
                    y = result.y + searchY,
                    score = result.score,
                    width = result.width,
                    height = result.height
                )
            }

            return null
        } catch (e: Exception) {
            Log.e(TAG, "findTemplateGrayscaleInRegion 异常: ${e.message}", e)
            return null
        }
    }

    /**
     * 在指定区域内进行灰度模板匹配，返回匹配点及置信度
     *
     * @param screen 屏幕截图
     * @param template 模板图片
     * @param region 搜索区域（null 表示全图搜索）
     * @param threshold 匹配阈值
     * @return Pair<匹配点中心坐标?, 最高置信度>
     */
    fun findTemplateGrayscaleInRegionWithScore(
        screen: Bitmap,
        template: Bitmap,
        region: Region?,
        threshold: Float
    ): Pair<Point?, Float> {
        try {
            val searchX = region?.x ?: 0
            val searchY = region?.y ?: 0
            val searchW = minOf(region?.width ?: screen.width, screen.width - searchX)
            val searchH = minOf(region?.height ?: screen.height, screen.height - searchY)

            if (searchW <= 0 || searchH <= 0) {
                return Pair(null, 0f)
            }

            // 截取区域
            val regionBitmap = try {
                Bitmap.createBitmap(screen, searchX, searchY, searchW, searchH)
            } catch (e: Exception) {
                Log.e(TAG, "截取区域失败: ${e.message}")
                return Pair(null, 0f)
            }

            if (regionBitmap.width < template.width || regionBitmap.height < template.height) {
                regionBitmap.recycle()
                return Pair(null, 0f)
            }

            // ✅ 使用带置信度返回的灰度匹配方法
            val (match, score) = findTemplateGrayscaleWithScore(regionBitmap, template, threshold)
            regionBitmap.recycle()

            if (match != null) {
                // MatchResult 的 x,y 是中心点坐标
                return Pair(
                    Point(match.x + searchX, match.y + searchY),
                    score
                )
            }

            return Pair(null, score)
        } catch (e: Exception) {
            Log.e(TAG, "findTemplateGrayscaleInRegionWithScore 异常: ${e.message}", e)
            return Pair(null, 0f)
        }
    }

    /**
     * 灰度模板匹配（返回置信度版本）
     *
     * @param source 大图
     * @param template 小图
     * @param threshold 匹配阈值
     * @return Pair<匹配结果?, 最高置信度>
     */
    fun findTemplateGrayscaleWithScore(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = MATCH_THRESHOLD
    ): Pair<MatchResult?, Float> {
        var bestX = 0
        var bestY = 0
        var bestScore = 0f

        val stepX = maxOf(1, template.width / 4)
        val stepY = maxOf(1, template.height / 4)

        for (y in 0..(source.height - template.height) step stepY) {
            for (x in 0..(source.width - template.width) step stepX) {
                val score = calculateGrayscaleSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        // 精细搜索：在最佳位置附近微调
        val fineStep = 1
        val searchRange = stepX
        for (y in (bestY - searchRange).coerceAtLeast(0)..(bestY + searchRange).coerceAtMost(source.height - template.height) step fineStep) {
            for (x in (bestX - searchRange).coerceAtLeast(0)..(bestX + searchRange).coerceAtMost(source.width - template.width) step fineStep) {
                val score = calculateGrayscaleSimilarity(source, template, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        Log.d(TAG, "灰度匹配: 最佳位置($bestX, $bestY), 置信度=$bestScore, 阈值=$threshold")

        if (bestScore >= threshold) {
            return Pair(
                MatchResult(
                    x = bestX + template.width / 2,
                    y = bestY + template.height / 2,
                    score = bestScore,
                    width = template.width,
                    height = template.height
                ),
                bestScore
            )
        }

        return Pair(null, bestScore)
    }


    // ==================== ORB 特征匹配（纯 Java 实现，不依赖 OpenCV） ====================

    /**
     * ORB 特征点数据类
     */
    private data class OrbFeature(
        val x: Int,
        val y: Int,
        val descriptor: IntArray  // 简化的特征描述子（32位）
    )

    /**
     * 提取 ORB 特征点（简化版）
     *
     * 使用 FAST 角点检测 + BRIEF 描述子（简化版）
     * 对旋转、缩放、亮度变化有一定鲁棒性
     */
    private fun extractOrbFeatures(bitmap: Bitmap, maxFeatures: Int = 100): List<OrbFeature> {
        val width = bitmap.width
        val height = bitmap.height

        // 转为灰度图
        val grayPixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                grayPixels[y * width + x] = toGrayscale(bitmap.getPixel(x, y))
            }
        }

        val features = mutableListOf<OrbFeature>()

        // 1. FAST 角点检测
        val fastThreshold = 20
        for (y in 3 until height - 3) {
            for (x in 3 until width - 3) {
                val center = grayPixels[y * width + x]
                var darkerCount = 0
                var brighterCount = 0

                // FAST 检测：检查周围 16 个点
                val offsets = listOf(
                    Pair(0, -3), Pair(1, -3), Pair(2, -2), Pair(3, -1),
                    Pair(3, 0), Pair(3, 1), Pair(2, 2), Pair(1, 3),
                    Pair(0, 3), Pair(-1, 3), Pair(-2, 2), Pair(-3, 1),
                    Pair(-3, 0), Pair(-3, -1), Pair(-2, -2), Pair(-1, -3)
                )

                for ((dx, dy) in offsets) {
                    val px = x + dx
                    val py = y + dy
                    if (px in 0 until width && py in 0 until height) {
                        val value = grayPixels[py * width + px]
                        if (value < center - fastThreshold) darkerCount++
                        if (value > center + fastThreshold) brighterCount++
                    }
                }

                // FAST 条件：连续 9 个点更暗或更亮
                if (darkerCount >= 9 || brighterCount >= 9) {
                    // 计算简化的 BRIEF 描述子
                    val descriptor = computeBRIEFDescriptor(grayPixels, width, height, x, y)
                    features.add(OrbFeature(x, y, descriptor))
                }
            }
        }

        // 2. 按响应强度排序，取前 maxFeatures 个
        // 使用角点强度（darkerCount + brighterCount）作为响应
        val sortedFeatures = features.sortedByDescending {
            // 计算角点强度（近似响应值）
            var strength = 0
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val px = it.x + dx
                    val py = it.y + dy
                    if (px in 0 until width && py in 0 until height) {
                        strength += abs(grayPixels[py * width + px] - grayPixels[it.y * width + it.x])
                    }
                }
            }
            strength
        }

        // 去重：距离太近的特征点合并
        val mergedFeatures = mutableListOf<OrbFeature>()
        for (feature in sortedFeatures) {
            var isDuplicate = false
            for (existing in mergedFeatures) {
                val dx = feature.x - existing.x
                val dy = feature.y - existing.y
                if (dx * dx + dy * dy < 16) {  // 距离 < 4 像素
                    isDuplicate = true
                    break
                }
            }
            if (!isDuplicate) {
                mergedFeatures.add(feature)
                if (mergedFeatures.size >= maxFeatures) break
            }
        }

        Log.d(TAG, "ORB 特征提取: 找到 ${mergedFeatures.size} 个特征点")
        return mergedFeatures
    }

    /**
     * 计算简化的 BRIEF 描述子
     *
     * BRIEF 描述子：在特征点周围随机选取 N 对像素，比较它们的大小，
     * 生成一个二进制描述子
     */
    private fun computeBRIEFDescriptor(
        grayPixels: IntArray,
        width: Int,
        height: Int,
        cx: Int,
        cy: Int
    ): IntArray {
        // 使用 32 对随机点（生成 32 位描述子）
        val descriptor = IntArray(32)
        // ✅ 修复：使用 Long 类型，避免溢出
        val random = java.util.Random(cx * 1000L + cy)  // 确定性随机

        // 预定义随机偏移（相对于特征点）
        val offsets = listOf(
            Pair(-3, -2), Pair(-2, -3), Pair(-1, -4), Pair(1, -4),
            Pair(2, -3), Pair(3, -2), Pair(4, -1), Pair(4, 1),
            Pair(3, 2), Pair(2, 3), Pair(1, 4), Pair(-1, 4),
            Pair(-2, 3), Pair(-3, 2), Pair(-4, 1), Pair(-4, -1),
            Pair(-3, -4), Pair(-4, -3), Pair(0, -5), Pair(0, 5),
            Pair(-5, 0), Pair(5, 0), Pair(-3, 3), Pair(3, -3),
            Pair(-3, -3), Pair(3, 3), Pair(-2, -4), Pair(2, -4),
            Pair(-4, -2), Pair(4, -2), Pair(-2, 4), Pair(2, 4)
        )

        // 随机选择 32 对点进行比较
        for (i in 0 until 32) {
            // 使用特征点坐标作为种子，生成确定的随机偏移
            val idx1 = abs(random.nextInt()) % offsets.size
            var idx2 = abs(random.nextInt()) % offsets.size
            while (idx2 == idx1) {
                idx2 = abs(random.nextInt()) % offsets.size
            }

            val (dx1, dy1) = offsets[idx1]
            val (dx2, dy2) = offsets[idx2]

            val px1 = cx + dx1
            val py1 = cy + dy1
            val px2 = cx + dx2
            val py2 = cy + dy2

            var value1 = 0
            var value2 = 0
            if (px1 in 0 until width && py1 in 0 until height) {
                value1 = grayPixels[py1 * width + px1]
            }
            if (px2 in 0 until width && py2 in 0 until height) {
                value2 = grayPixels[py2 * width + px2]
            }

            // 比较两个像素值，生成二进制位
            descriptor[i] = if (value1 < value2) 1 else 0
        }

        return descriptor
    }

    /**
     * 计算两个特征描述子的汉明距离
     *
     * 汉明距离 = 不同位的数量
     * 值越小，特征越相似
     */
    private fun hammingDistance(desc1: IntArray, desc2: IntArray): Int {
        var distance = 0
        val minLen = minOf(desc1.size, desc2.size)
        for (i in 0 until minLen) {
            if (desc1[i] != desc2[i]) {
                distance++
            }
        }
        // 如果长度不同，剩余部分也算不同
        distance += abs(desc1.size - desc2.size)
        return distance
    }

    /**
     * ORB 特征匹配（简化版）
     *
     * 使用 ORB 特征进行模板匹配，对背景变化、颜色变化、亮度变化有很好的鲁棒性
     *
     * @param source 大图（屏幕截图）
     * @param template 小图（按钮模板）
     * @param threshold 匹配阈值（0.0-1.0），建议 0.4-0.6
     * @return 匹配结果
     */
    fun findTemplateOrb(
        source: Bitmap,
        template: Bitmap,
        threshold: Float = 0.5f
    ): MatchResult? {
        // 提取特征
        val sourceFeatures = extractOrbFeatures(source)
        val templateFeatures = extractOrbFeatures(template)

        if (sourceFeatures.isEmpty() || templateFeatures.isEmpty()) {
            Log.w(TAG, "ORB 特征提取失败，回退到灰度匹配")
            return findTemplateGrayscale(source, template, threshold)
        }

        Log.d(TAG, "ORB 匹配: 源图特征=${sourceFeatures.size}, 模板特征=${templateFeatures.size}")

        // 滑动窗口匹配
        var bestX = 0
        var bestY = 0
        var bestScore = 0f

        val stepX = maxOf(1, template.width / 6)
        val stepY = maxOf(1, template.height / 6)

        for (y in 0..(source.height - template.height) step stepY) {
            for (x in 0..(source.width - template.width) step stepX) {
                // 计算该位置的特征匹配度
                val score = calculateOrbSimilarity(sourceFeatures, templateFeatures, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        // 精细搜索
        val fineStep = 1
        val searchRange = stepX
        for (y in (bestY - searchRange).coerceAtLeast(0)..(bestY + searchRange).coerceAtMost(source.height - template.height) step fineStep) {
            for (x in (bestX - searchRange).coerceAtLeast(0)..(bestX + searchRange).coerceAtMost(source.width - template.width) step fineStep) {
                val score = calculateOrbSimilarity(sourceFeatures, templateFeatures, x, y)
                if (score > bestScore) {
                    bestScore = score
                    bestX = x
                    bestY = y
                }
            }
        }

        Log.d(TAG, "ORB 匹配: 位置($bestX, $bestY), 置信度=${"%.2f".format(bestScore)}")

        if (bestScore >= threshold) {
            return MatchResult(
                x = bestX + template.width / 2,
                y = bestY + template.height / 2,
                score = bestScore,
                width = template.width,
                height = template.height
            )
        }

        return null
    }

    /**
     * 计算 ORB 特征相似度
     *
     * 对于模板的每个特征点，在源图对应位置搜索最近的特征点，
     * 如果汉明距离小于阈值，则认为匹配
     */
    private fun calculateOrbSimilarity(
        sourceFeatures: List<OrbFeature>,
        templateFeatures: List<OrbFeature>,
        offsetX: Int,
        offsetY: Int
    ): Float {
        if (templateFeatures.isEmpty()) return 0f

        var matchCount = 0
        var totalCount = 0

        // 采样比较（特征点太多时采样）
        val step = maxOf(1, templateFeatures.size / 30)  // 最多比较 30 个点

        for (i in templateFeatures.indices step step) {
            val tf = templateFeatures[i]
            // 模板特征点在源图中的对应位置
            val sx = tf.x + offsetX
            val sy = tf.y + offsetY

            // 在源图特征点中搜索最近邻
            var minDistance = Int.MAX_VALUE
            var foundMatch = false

            for (sf in sourceFeatures) {
                val dx = sf.x - sx
                val dy = sf.y - sy
                // 空间距离必须 < 5 像素
                if (dx * dx + dy * dy < 25) {
                    // 计算描述子汉明距离
                    val dist = hammingDistance(tf.descriptor, sf.descriptor)
                    if (dist < minDistance) {
                        minDistance = dist
                    }
                    // 汉明距离 < 10 认为匹配（32位描述子）
                    if (dist < 10) {
                        foundMatch = true
                        break
                    }
                }
            }

            // 如果找到匹配，或者在空间距离内找到最近邻且距离足够小
            if (foundMatch || (minDistance < 12 && minDistance < Int.MAX_VALUE)) {
                matchCount++
            }
            totalCount++
        }

        return if (totalCount > 0) matchCount.toFloat() / totalCount else 0f
    }

    /**
     * ORB 匹配 + 区域搜索 + 置信度返回
     */
    fun findTemplateOrbInRegionWithScore(
        screen: Bitmap,
        template: Bitmap,
        region: Region?,
        threshold: Float
    ): Pair<Point?, Float> {
        try {
            val searchX = region?.x ?: 0
            val searchY = region?.y ?: 0
            val searchW = minOf(region?.width ?: screen.width, screen.width - searchX)
            val searchH = minOf(region?.height ?: screen.height, screen.height - searchY)

            if (searchW <= 0 || searchH <= 0) {
                return Pair(null, 0f)
            }

            val regionBitmap = try {
                Bitmap.createBitmap(screen, searchX, searchY, searchW, searchH)
            } catch (e: Exception) {
                Log.e(TAG, "截取区域失败: ${e.message}")
                return Pair(null, 0f)
            }

            if (regionBitmap.width < template.width || regionBitmap.height < template.height) {
                regionBitmap.recycle()
                return Pair(null, 0f)
            }

            val match = findTemplateOrb(regionBitmap, template, threshold)
            regionBitmap.recycle()

            if (match != null) {
                return Pair(
                    Point(match.x + searchX, match.y + searchY),
                    match.score
                )
            }

            return Pair(null, 0f)
        } catch (e: Exception) {
            Log.e(TAG, "findTemplateOrbInRegionWithScore 异常: ${e.message}", e)
            return Pair(null, 0f)
        }
    }
}