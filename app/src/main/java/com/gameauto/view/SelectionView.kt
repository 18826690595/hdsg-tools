package com.gameauto.view

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min

/**
 * 区域选择视图
 * 用于在截图预览上选择要裁剪的区域
 */
class SelectionView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    // 选择区域的矩形
    private var selectionRect = RectF()
    
    // 是否正在选择
    private var isSelecting = false
    
    // 拖动起点
    private var startX = 0f
    private var startY = 0f
    
    // 绘制相关
    private val borderPaint = Paint()
    private val fillPaint = Paint()
    private val cornerPaint = Paint()
    
    // 画布尺寸（用于计算相对于图片的比例）
    private var canvasWidth = 0f
    private var canvasHeight = 0f
    
    // 图片实际尺寸
    private var imageWidth = 0f
    private var imageHeight = 0f
    
    // 选区相对于图片的比例（用于裁剪原图）
    var selectionPercent: RectF = RectF()
    
    // 回调
    var onSelectionChanged: ((RectF) -> Unit)? = null
    
    // 是否有有效选区
    val hasSelection: Boolean
        get() = selectionRect.width() > 20 && selectionRect.height() > 20

    init {
        // 边框画笔
        borderPaint.color = Color.parseColor("#00E5FF")  // 亮蓝色边框
        borderPaint.style = Paint.Style.STROKE
        borderPaint.strokeWidth = 3f
        borderPaint.isAntiAlias = true
        
        // 半透明填充
        fillPaint.color = Color.parseColor("#4000E5FF")
        fillPaint.style = Paint.Style.FILL
        fillPaint.isAntiAlias = true
        
        // 角点画笔
        cornerPaint.color = Color.parseColor("#00E5FF")
        cornerPaint.style = Paint.Style.FILL
        cornerPaint.isAntiAlias = true
        
        // 设置可触摸
        isClickable = true
    }

    /**
     * 设置图片尺寸（用于计算裁剪比例）
     */
    fun setImageSize(width: Float, height: Float) {
        imageWidth = width
        imageHeight = height
    }

    /**
     * 清除选区
     */
    fun clearSelection() {
        selectionRect = RectF()
        selectionPercent = RectF()
        isSelecting = false
        invalidate()
        onSelectionChanged?.invoke(selectionRect)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        canvasWidth = w.toFloat()
        canvasHeight = h.toFloat()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                selectionRect = RectF(startX, startY, startX, startY)
                isSelecting = true
                invalidate()
                return true
            }
            
            MotionEvent.ACTION_MOVE -> {
                if (isSelecting) {
                    val currentX = event.x
                    val currentY = event.y
                    
                    // 更新选区（支持任意方向拖动）
                    val left = min(startX, currentX)
                    val right = max(startX, currentX)
                    val top = min(startY, currentY)
                    val bottom = max(startY, currentY)
                    
                    // 限制在画布范围内
                    selectionRect = RectF(
                        max(0f, left),
                        max(0f, top),
                        min(canvasWidth, right),
                        min(canvasHeight, bottom)
                    )
                    
                    // 计算相对于图片的比例
                    if (canvasWidth > 0 && canvasHeight > 0) {
                        selectionPercent = RectF(
                            selectionRect.left / canvasWidth,
                            selectionRect.top / canvasHeight,
                            selectionRect.right / canvasWidth,
                            selectionRect.bottom / canvasHeight
                        )
                    }
                    
                    invalidate()
                    onSelectionChanged?.invoke(selectionRect)
                }
                return true
            }
            
            MotionEvent.ACTION_UP -> {
                isSelecting = false
                if (hasSelection) {
                    onSelectionChanged?.invoke(selectionRect)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        if (hasSelection) {
            // 绘制半透明填充
            canvas.drawRect(selectionRect, fillPaint)
            
            // 绘制边框
            canvas.drawRect(selectionRect, borderPaint)
            
            // 绘制四个角点（便于看清边界）
            val cornerSize = 12f
            val corners = floatArrayOf(
                // 左上角
                selectionRect.left, selectionRect.top,
                selectionRect.left + cornerSize, selectionRect.top,
                selectionRect.left, selectionRect.top + cornerSize,
                
                // 右上角
                selectionRect.right - cornerSize, selectionRect.top,
                selectionRect.right, selectionRect.top,
                selectionRect.right, selectionRect.top + cornerSize,
                
                // 左下角
                selectionRect.left, selectionRect.bottom - cornerSize,
                selectionRect.left + cornerSize, selectionRect.bottom,
                selectionRect.left, selectionRect.bottom,
                
                // 右下角
                selectionRect.right - cornerSize, selectionRect.bottom,
                selectionRect.right, selectionRect.bottom - cornerSize,
                selectionRect.right, selectionRect.bottom
            )
            
            // 绘制角点三角形
            for (i in corners.indices step 6) {
                val path = Path()
                path.moveTo(corners[i], corners[i + 1])
                path.lineTo(corners[i + 2], corners[i + 3])
                path.lineTo(corners[i + 4], corners[i + 5])
                path.close()
                canvas.drawPath(path, cornerPaint)
            }
            
            // 绘制尺寸信息
            val widthPx = selectionRect.width().toInt()
            val heightPx = selectionRect.height().toInt()
            
            // 计算实际像素尺寸（相对于原图）
            val realWidth = if (canvasWidth > 0 && imageWidth > 0) 
                (selectionRect.width() / canvasWidth * imageWidth).toInt() else widthPx
            val realHeight = if (canvasHeight > 0 && imageHeight > 0)
                (selectionRect.height() / canvasHeight * imageHeight).toInt() else heightPx
            
            // 显示尺寸文本
            val textSize = 14f
            val textPaint = Paint()
            textPaint.color = Color.WHITE
            textPaint.textSize = textSize
            textPaint.isAntiAlias = true
            
            val sizeText = "$realWidth x $realHeight"
            val textBounds = Rect()
            textPaint.getTextBounds(sizeText, 0, sizeText.length, textBounds)
            
            // 在选区底部显示尺寸
            val textX = selectionRect.centerX() - textBounds.width() / 2f
            val textY = selectionRect.bottom + 20f
            
            // 背景
            val bgPaint = Paint()
            bgPaint.color = Color.parseColor("#80000000")
            bgPaint.style = Paint.Style.FILL
            canvas.drawRect(
                textX - 4f, textY - textBounds.height() - 2f,
                textX + textBounds.width() + 4f, textY + 2f,
                bgPaint
            )
            
            canvas.drawText(sizeText, textX, textY, textPaint)
        }
    }
}