// utils/OcrHelperGoogle.kt
package com.gameauto.utils

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Google ML Kit OCR 文字识别
 * 准确率高，不需要额外下载训练数据
 * 支持中文、英文、数字
 */
object OcrHelperGoogle {

    private const val TAG = "OcrHelperGoogle"

    // 使用中文识别器（支持中文、英文、数字）
    private val recognizer by lazy {
        TextRecognition.getClient(
            ChineseTextRecognizerOptions.Builder().build()
        )
    }

    /**
     * 识别图片中的文字（支持中文、英文、数字）
     */
    suspend fun recognizeText(bitmap: Bitmap): String {
        if (bitmap.isRecycled) {
            Log.w(TAG, "Bitmap 已回收")
            return ""
        }

        return suspendCancellableCoroutine { continuation ->
            val image = InputImage.fromBitmap(bitmap, 0)

            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val result = visionText.text.trim()
                    Log.d(TAG, "✅ ML Kit 识别结果: '$result'")
                    continuation.resume(result)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "❌ ML Kit 识别失败", e)
                    continuation.resume("")
                }
        }
    }

    /**
     * 只识别数字（自动过滤非数字字符）
     */
    suspend fun recognizeDigits(bitmap: Bitmap): String {
        val text = recognizeText(bitmap)
        val digits = text.replace(Regex("[^0-9]"), "")
        Log.d(TAG, "数字提取结果: '$digits'")
        return digits
    }

    /**
     * 识别数字并转为 Int
     */
    suspend fun recognizeDigitsToInt(bitmap: Bitmap): Int? {
        val digits = recognizeDigits(bitmap)
        return digits.toIntOrNull()
    }

    /**
     * 识别图片中的文字块，并返回每个块的文字内容 + 中心坐标
     *
     * 用途：定位屏幕上包含特定文字的按钮位置（如找"领取"按钮在哪）
     *
     * @return 文字块列表，按从上到下、从左到右排序
     */
    suspend fun findTextBlocks(bitmap: Bitmap): List<TextBlockResult> {
        if (bitmap.isRecycled) {
            Log.w(TAG, "Bitmap 已回收")
            return emptyList()
        }

        return suspendCancellableCoroutine { continuation ->
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val blocks = visionText.textBlocks.mapNotNull { block ->
                        val rect = block.boundingBox ?: return@mapNotNull null
                        TextBlockResult(
                            text = block.text.trim(),
                            centerX = rect.centerX(),
                            centerY = rect.centerY(),
                            rect = rect
                        )
                    }
                    Log.d(TAG, "✅ ML Kit findTextBlocks: ${blocks.size} 个文字块")
                    blocks.forEachIndexed { i, b ->
                        Log.d(TAG, "  [$i] \"${b.text}\" → (${b.centerX}, ${b.centerY}), rect=${b.rect}")
                    }
                    continuation.resume(blocks)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "❌ ML Kit findTextBlocks 失败", e)
                    continuation.resume(emptyList())
                }
        }
    }
}

/**
 * 带坐标的 OCR 文字块结果
 */
data class TextBlockResult(
    val text: String,
    val centerX: Int,
    val centerY: Int,
    val rect: Rect
)