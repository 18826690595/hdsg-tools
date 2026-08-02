// OcrHelper.kt
package com.gameauto.utils

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

object OcrHelper {
    private const val TAG = "OcrHelper"
    private var tessApi: TessBaseAPI? = null
    private var isInitialized = false

    fun init(context: Context) {
        if (isInitialized) return
        synchronized(this) {
            if (isInitialized) return
            try {
                val tessDataPath = copyTessData(context)
                val api = TessBaseAPI()
                // 先初始化
                val initSuccess = try {
                    api.init(tessDataPath, "chi_sim")

                } catch (e: Exception) {
                    Log.e(TAG, "init exception", e)
                    false
                }
                if (initSuccess) {
                    api.setVariable("tessedit_char_whitelist", "0123456789/")  // 数字白名单
                    api.setVariable("tessedit_pageseg_mode", "6")  // PSM_SINGLE_BLOCK：把图片当一整块文字识别
                    api.setVariable("textord_min_linesize", "0.5")  // 提高小文字识别
                    api.setVariable("textord_old_xheight", "1.0")
                    tessApi = api
                    isInitialized = true
                    Log.d(TAG, "✅ Tesseract 初始化成功")
                } else {
                    Log.e(TAG, "❌ Tesseract init 失败")
                    api.recycle()
                }
            } catch (e: UnsatisfiedLinkError) {
                Log.e(TAG, "❌ Native 库加载失败", e)
            } catch (e: Exception) {
                Log.e(TAG, "❌ 初始化异常", e)
            }
        }
    }

    private fun copyTessData(context: Context): String {
        val tessDataPath = context.filesDir.absolutePath + "/tesseract/"
        val tessDataDir = File(tessDataPath, "tessdata")
        if (!tessDataDir.exists()) tessDataDir.mkdirs()

        val language = "chi_sim"
        val destFile = File(tessDataDir, "$language.traineddata")
        if (!destFile.exists()) {
            // 从 assets 复制
            try {
                context.assets.open("tessdata/$language.traineddata").use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                Log.d(TAG, "语言包复制成功，大小: ${destFile.length()} 字节")
            } catch (e: Exception) {
                Log.e(TAG, "语言包复制失败", e)
            }
        } else {
            Log.d(TAG, "语言包已存在，大小: ${destFile.length()} 字节")
        }
        return tessDataPath
    }


    fun recognizeText(bitmap: Bitmap): String {
        if (!isInitialized || tessApi == null) {
            Log.e(TAG, "Tesseract 未初始化")
            return ""
        }
        return try {
            tessApi?.setImage(bitmap)
            // 尝试方式1: 使用 getUTF8Text (推荐)
            val text1 = tessApi?.getUTF8Text()?.trim() ?: ""
            // 尝试方式2: 使用 utF8Text 属性 (备用)
            val text2 = tessApi?.utF8Text?.trim() ?: ""
            Log.d(TAG, "getUTF8Text: '$text1', utF8Text: '$text2'")
            if (text1.isNotEmpty()) text1 else text2
        } catch (e: Exception) {
            Log.e(TAG, "识别失败", e)
            ""
        } finally {
            tessApi?.clear()
        }
    }

    fun release() {
        tessApi?.recycle()
        tessApi = null
        isInitialized = false
    }
}