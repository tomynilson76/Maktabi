package com.maktabi.animation

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.animation.ValueAnimator
import kotlin.math.*

class SplashAnimationView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var wallpaperBitmap: Bitmap? = null
    private var logoBitmap: Bitmap? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var animationProgress = 0f
    private var animator: ValueAnimator? = null

    private val goldenColor = Color.rgb(197, 139, 42)
    private val goldenGlowColor = Color.argb(200, 255, 215, 0)
    private val whiteGlowColor = Color.argb(220, 255, 255, 255)

    private val logoPieces = mutableListOf<LogoPiece>()
    private val particles = mutableListOf<Particle>()

    private val pieceCount = 12

    data class LogoPiece(
        val pieceRect: RectF,
        val finalX: Float,
        val finalY: Float,
        var currentX: Float,
        var currentY: Float,
        var rotation: Float,
        val delay: Float,
        val speed: Float
    )

    data class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var alpha: Float, var size: Float, var color: Int)

    init {
        wallpaperBitmap = BitmapFactory.decodeResource(resources, R.drawable.wallpaper)
        logoBitmap = BitmapFactory.decodeResource(resources, R.drawable.maktabi_logo)
        textPaint.textSize = 60f
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.textAlign = Paint.Align.CENTER
    }

    fun startAnimation() {
        generateLogoPieces()
        generateParticles()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3000
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                animationProgress = it.animatedValue as Float
                updateParticles()
                invalidate()
            }
            start()
        }
    }

    private fun generateLogoPieces() {
        logoPieces.clear()
        val centerX = width / 2f
        val centerY = height * 0.4f
        val logoWidth = width * 0.5f
        val logoHeight = logoWidth * (logoBitmap!!.height.toFloat() / logoBitmap!!.width.toFloat())

        val pieceWidth = logoWidth / 3f
        val pieceHeight = logoHeight / 4f

        for (row in 0 until 4) {
            for (col in 0 until 3) {
                val pieceX = col * pieceWidth
                val pieceY = row * pieceHeight

                val startAngle = (Math.random() * 2 * PI).toFloat()
                val startDistance = (400 + Math.random() * 400).toFloat()
                val startX = centerX + cos(startAngle) * startDistance
                val startY = centerY + sin(startAngle) * startDistance

                logoPieces.add(
                    LogoPiece(
                        pieceRect = RectF(pieceX, pieceY, pieceX + pieceWidth, pieceY + pieceHeight),
                        finalX = centerX - logoWidth / 2 + pieceX,
                        finalY = centerY - logoHeight / 2 + pieceY,
                        currentX = startX,
                        currentY = startY,
                        rotation = ((Math.random() - 0.5) * 720).toFloat(),
                        delay = (Math.random() * 0.3f).toFloat(),
                        speed = (0.8f + Math.random().toFloat() * 0.4f)
                    )
                )
            }
        }
    }

    private fun generateParticles() {
        particles.clear()
        val centerX = width / 2f
        val centerY = height * 0.4f
        for (i in 0 until 50) {
            val angle = (Math.random() * 2 * PI).toFloat()
            val speed = (1f + Math.random().toFloat() * 3f)
            particles.add(
                Particle(
                    x = (centerX + (Math.random() * width - width / 2)).toFloat(),
                    y = (centerY + (Math.random() * height - height / 2)).toFloat(),
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    alpha = (100 + Math.random().toFloat() * 155).toFloat(),
                    size = (1f + Math.random().toFloat() * 3f),
                    color = if (Math.random() > 0.3) goldenGlowColor else whiteGlowColor
                )
            )
        }
    }

    private fun updateParticles() {
        val centerX = width / 2f
        val centerY = height * 0.4f
        particles.forEach { particle ->
            val dx = centerX - particle.x
            val dy = centerY - particle.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist > 10) {
                particle.x += (dx / dist) * 2f
                particle.y += (dy / dist) * 2f
            }
            particle.alpha = (particle.alpha * 0.99f).coerceIn(0f, 255f)
        }
    }

    private fun getPieceProgress(piece: LogoPiece): Float {
        val adjustedProgress = ((animationProgress - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
        val eased = 1f - (1f - adjustedProgress).pow(3f)
        return (eased * piece.speed).coerceIn(0f, 1f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        wallpaperBitmap?.let {
            val scale = max(width.toFloat() / it.width, height.toFloat() / it.height)
            val scaledWidth = it.width * scale
            val scaledHeight = it.height * scale
            val left = (width - scaledWidth) / 2
            val top = (height - scaledHeight) / 2
            canvas.drawBitmap(it, null, RectF(left, top, left + scaledWidth, top + scaledHeight), paint)
        }

        drawParticles(canvas)
        drawLogoAssembly(canvas)
        drawCompleteLogo(canvas)
        drawText(canvas)
    }

    private fun drawParticles(canvas: Canvas) {
        particles.forEach { particle ->
            paint.color = Color.argb(particle.alpha.toInt(), Color.red(particle.color), Color.green(particle.color), Color.blue(particle.color))
            canvas.drawCircle(particle.x, particle.y, particle.size, paint)
        }
    }

    private fun drawLogoAssembly(canvas: Canvas) {
        logoBitmap?.let { bitmap ->
            val centerX = width / 2f
            val centerY = height * 0.4f
            val logoWidth = width * 0.5f
            val logoHeight = logoWidth * (bitmap.height.toFloat() / bitmap.width.toFloat())

            val assemblyProgress = (animationProgress * 1.2f).coerceIn(0f, 1f)

            if (assemblyProgress < 1f) {
                logoPieces.forEach { piece ->
                    val progress = getPieceProgress(piece)
                    if (progress < 1f) {
                        val currentX = piece.finalX + (piece.currentX - piece.finalX) * (1f - progress)
                        val currentY = piece.finalY + (piece.currentY - piece.finalY) * (1f - progress)
                        val currentRotation = piece.rotation * (1f - progress)

                        canvas.save()
                        canvas.translate(currentX + piece.pieceRect.width() / 2, currentY + piece.pieceRect.height() / 2)
                        canvas.rotate(currentRotation)

                        val srcRect = Rect(
                            piece.pieceRect.left.toInt(),
                            piece.pieceRect.top.toInt(),
                            piece.pieceRect.right.toInt(),
                            piece.pieceRect.bottom.toInt()
                        )
                        val dstRect = RectF(
                            -piece.pieceRect.width() / 2,
                            -piece.pieceRect.height() / 2,
                            piece.pieceRect.width() / 2,
                            piece.pieceRect.height() / 2
                        )

                        paint.alpha = (255 * progress).toInt()
                        canvas.drawBitmap(bitmap, srcRect, dstRect, paint)
                        paint.alpha = 255

                        glowPaint.color = goldenGlowColor
                        glowPaint.maskFilter = BlurMaskFilter(15f, BlurMaskFilter.Blur.NORMAL)
                        canvas.drawRect(dstRect, glowPaint)
                        glowPaint.maskFilter = null

                        canvas.restore()
                    }
                }

                val glowRadius = 50 + (1f - assemblyProgress) * 100
                for (i in 3 downTo 1) {
                    paint.color = Color.argb((40 * (1f - assemblyProgress)).toInt(), 255, 215, 0)
                    paint.maskFilter = BlurMaskFilter(glowRadius * i, BlurMaskFilter.Blur.NORMAL)
                    canvas.drawCircle(centerX, centerY, glowRadius * i / 2, paint)
                }
                paint.maskFilter = null
            }
        }
    }

    private fun drawCompleteLogo(canvas: Canvas) {
        logoBitmap?.let { bitmap ->
            val centerX = width / 2f
            val centerY = height * 0.4f
            val logoWidth = width * 0.5f
            val logoHeight = logoWidth * (bitmap.height.toFloat() / bitmap.width.toFloat())

            val assemblyProgress = (animationProgress * 1.2f).coerceIn(0f, 1f)

            if (assemblyProgress >= 0.8f) {
                val completeAlpha = ((assemblyProgress - 0.8f) / 0.2f * 255).toInt().coerceIn(0, 255)

                for (i in 5 downTo 1) {
                    paint.color = Color.argb((30 * completeAlpha / 255).toInt(), 255, 215, 0)
                    paint.maskFilter = BlurMaskFilter(20f * i, BlurMaskFilter.Blur.NORMAL)
                    canvas.drawBitmap(bitmap, null, RectF(centerX - logoWidth / 2, centerY - logoHeight / 2, centerX + logoWidth / 2, centerY + logoHeight / 2), paint)
                }
                paint.maskFilter = null

                paint.alpha = completeAlpha
                canvas.drawBitmap(bitmap, null, RectF(centerX - logoWidth / 2, centerY - logoHeight / 2, centerX + logoWidth / 2, centerY + logoHeight / 2), paint)
                paint.alpha = 255
            }
        }
    }

    private fun drawText(canvas: Canvas) {
        val textStartProgress = 0.75f
        if (animationProgress < textStartProgress) return

        val textProgress = ((animationProgress - textStartProgress) / (1f - textStartProgress)).coerceIn(0f, 1f)
        val eased = 1f - (1f - textProgress).pow(2f)

        val centerX = width / 2f
        val textY = height * 0.4f + width * 0.25f + 60f

        for (i in 5 downTo 1) {
            textPaint.color = Color.argb((30 * eased).toInt(), 255, 255, 255)
            textPaint.maskFilter = BlurMaskFilter(20f * i, BlurMaskFilter.Blur.NORMAL)
            canvas.drawText("Maktabi", centerX, textY, textPaint)
        }
        textPaint.maskFilter = null

        val sweepWidth = width * eased
        val gradient = LinearGradient(0f, 0f, sweepWidth, 0f, Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        textPaint.shader = gradient
        textPaint.alpha = (200 + 55 * eased).toInt()
        canvas.drawText("Maktabi", centerX, textY, textPaint)
        textPaint.shader = null
        textPaint.alpha = 255
        textPaint.color = Color.argb((255 * eased).toInt(), 255, 255, 255)
        canvas.drawText("Maktabi", centerX, textY, textPaint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }
}
