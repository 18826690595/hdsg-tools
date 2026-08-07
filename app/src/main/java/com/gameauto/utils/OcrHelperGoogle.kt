// utils/OcrHelperGoogle.kt
package com.gameauto.utils

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.vision.common.InputImage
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
}