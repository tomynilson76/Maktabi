package com.maktabi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.max
import kotlin.math.roundToInt

internal object BackgroundImageSpec {
    const val CANVAS_WIDTH = 850
    const val CANVAS_HEIGHT = 1536
    const val USER_OVERLAY_FILE = "top_background_overlay.png"

    // At 72 dpi, 30 cm is about 850 px and 24 cm is about 680 px.
    const val TOP_SECTION_WIDTH = 850
    const val TOP_SECTION_HEIGHT = 680
}

internal class BackgroundImageCropView(
    context: Context,
    private val source: Bitmap,
    private val basePreview: Bitmap?
) : View(context) {
    var onPositionAdjusted: (() -> Unit)? = null
    var hasAdjustedPosition = false
        private set
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = context.resources.displayMetrics.density * 2f
    }
    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val oldScale = imageScale
            imageScale = (imageScale * detector.scaleFactor).coerceIn(minimumScale(), minimumScale() * 8f)
            if (imageScale == oldScale) return true
            val factor = imageScale / oldScale
            val frame = frameRect()
            val focusX = detector.focusX - frame.left
            val focusY = detector.focusY - frame.top
            offsetX = focusX - (focusX - offsetX) * factor
            offsetY = focusY - (focusY - offsetY) * factor
            clampOffsets()
            markPositionAdjusted()
            invalidate()
            return true
        }
    })
    private var imageScale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    init {
        isClickable = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = (width.toFloat() * BackgroundImageSpec.TOP_SECTION_HEIGHT / BackgroundImageSpec.CANVAS_WIDTH).roundToInt()
        setMeasuredDimension(width, resolveSize(desiredHeight, heightMeasureSpec))
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        if (width > 0 && height > 0) {
            fitImage()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)
        if (width <= 0 || height <= 0) return
        val frame = frameRect()
        canvas.save()
        canvas.translate(frame.left, frame.top)
        canvas.clipRect(0f, 0f, frame.width(), frame.height())
        canvas.drawBitmap(source, imageMatrix(), bitmapPaint)
        canvas.restore()
        basePreview?.let { canvas.drawBitmap(it, null, frame, bitmapPaint) }
        canvas.drawRect(frame, borderPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val frame = frameRect()
                lastTouchX = event.x - frame.left
                lastTouchY = event.y - frame.top
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount == 1 && !scaleDetector.isInProgress) {
                    val oldOffsetX = offsetX
                    val oldOffsetY = offsetY
                    val frame = frameRect()
                    val currentX = event.x - frame.left
                    val currentY = event.y - frame.top
                    offsetX += currentX - lastTouchX
                    offsetY += currentY - lastTouchY
                    clampOffsets()
                    if (offsetX != oldOffsetX || offsetY != oldOffsetY) markPositionAdjusted()
                    invalidate()
                }
                val frame = frameRect()
                lastTouchX = event.x - frame.left
                lastTouchY = event.y - frame.top
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remainingPointer = if (event.actionIndex == 0) 1 else 0
                val frame = frameRect()
                lastTouchX = event.getX(remainingPointer) - frame.left
                lastTouchY = event.getY(remainingPointer) - frame.top
                return true
            }
            MotionEvent.ACTION_UP -> {
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    fun createCroppedBitmap(): Bitmap {
        check(width > 0 && height > 0) { "Crop preview has no size" }
        val output = Bitmap.createBitmap(
            BackgroundImageSpec.TOP_SECTION_WIDTH,
            BackgroundImageSpec.TOP_SECTION_HEIGHT,
            Bitmap.Config.ARGB_8888
        )
        val frame = frameRect()
        Canvas(output).apply {
            scale(output.width.toFloat() / frame.width(), output.height.toFloat() / frame.height())
            drawBitmap(source, imageMatrix(), bitmapPaint)
        }
        return output
    }

    private fun fitImage() {
        val frame = frameRect()
        imageScale = minimumScale()
        offsetX = (frame.width() - source.width * imageScale) / 2f
        offsetY = (frame.height() - source.height * imageScale) / 2f
    }

    private fun minimumScale(): Float {
        val frame = frameRect()
        return max(frame.width() / source.width, frame.height() / source.height)
    }

    private fun clampOffsets() {
        val frame = frameRect()
        val scaledWidth = source.width * imageScale
        val scaledHeight = source.height * imageScale
        offsetX = offsetX.coerceIn(minOf(frame.width() - scaledWidth, 0f), 0f)
        offsetY = offsetY.coerceIn(minOf(frame.height() - scaledHeight, 0f), 0f)
    }

    private fun markPositionAdjusted() {
        if (hasAdjustedPosition) return
        hasAdjustedPosition = true
        onPositionAdjusted?.invoke()
    }

    private fun imageMatrix(): Matrix = Matrix().apply {
        setValues(floatArrayOf(
            imageScale, 0f, offsetX,
            0f, imageScale, offsetY,
            0f, 0f, 1f
        ))
    }

    private fun frameRect(): RectF {
        val frameWidth = width.toFloat() * BackgroundImageSpec.TOP_SECTION_WIDTH / BackgroundImageSpec.CANVAS_WIDTH
        val left = (width - frameWidth) / 2f
        return RectF(left, 0f, left + frameWidth, height.toFloat())
    }
}

internal class TopOverlayBackgroundDrawable(
    private val base: Drawable,
    private val overlay: Bitmap
) : Drawable() {
    private val backingPaint = Paint().apply { color = Color.rgb(245, 242, 243) }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        if (bounds.isEmpty) return
        canvas.drawRect(bounds, backingPaint)
        val overlayWidth = (bounds.width().toFloat() * BackgroundImageSpec.TOP_SECTION_WIDTH / BackgroundImageSpec.CANVAS_WIDTH)
            .roundToInt()
        val overlayHeight = (bounds.width().toFloat() * BackgroundImageSpec.TOP_SECTION_HEIGHT / BackgroundImageSpec.CANVAS_WIDTH)
            .roundToInt()
            .coerceAtMost(bounds.height())
        val left = bounds.left + (bounds.width() - overlayWidth) / 2
        val destination = RectF(left.toFloat(), bounds.top.toFloat(), (left + overlayWidth).toFloat(), (bounds.top + overlayHeight).toFloat())
        canvas.drawBitmap(overlay, null, destination, paint)
        base.bounds = bounds
        base.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        base.alpha = alpha
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        base.colorFilter = colorFilter
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
