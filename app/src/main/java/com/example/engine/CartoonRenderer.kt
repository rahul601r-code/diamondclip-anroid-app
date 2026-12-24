package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/**
 * Shared 720x1280 portrait cartoon renderer used by both the live Jetpack Compose preview
 * and the MediaCodec hardware MP4 video encoder so preview and exported video match pixel-for-pixel.
 */
class CartoonRenderer(
    private val captionTypeface: Typeface? = null
) {
    companion object {
        const val WIDTH = 720f
        const val HEIGHT = 1280f
        const val WIDTH_INT = 720
        const val HEIGHT_INT = 1280
        const val SCENE_DURATION_SEC = 8f

        private val SKY_COLORS = intArrayOf(
            Color.parseColor("#7EC8FF"), // Morning sky
            Color.parseColor("#FFB36B"), // Sunset sky
            Color.parseColor("#3B4A8C")  // Evening sky
        )

        private val COLOR_SUN = Color.parseColor("#FFD83D")
        private val COLOR_CLOUD = Color.parseColor("#F4F8FF")
        private val COLOR_GRASS = Color.parseColor("#4CAF50")
        private val COLOR_GRASS_3D_BOTTOM = Color.parseColor("#2E7D32")
        private val COLOR_GRID = Color.parseColor("#2E7D32")
        private val COLOR_SHADOW = Color.parseColor("#44000000")
        private val COLOR_LIMB = Color.parseColor("#222222")
        private val COLOR_TORSO = Color.parseColor("#C21F45")
        private val COLOR_HEAD = Color.parseColor("#D99A6C")
        private val COLOR_DARK_RIM = Color.parseColor("#222222")
        private val COLOR_SUBTITLE_BG = Color.parseColor("#B00B1222")
        private val COLOR_SUBTITLE_BORDER = Color.parseColor("#55FFB03A")
        private val COLOR_AMBER = Color.parseColor("#FFB03A")
        private val COLOR_STAR = Color.parseColor("#DDFFF6D1")
        private val COLOR_EYE = Color.parseColor("#111111")

        private val STAR_COORDS = floatArrayOf(
            90f, 110f, 180f, 240f, 290f, 95f, 410f, 155f,
            490f, 80f, 650f, 140f, 120f, 340f, 620f, 310f,
            245f, 165f, 520f, 260f, 355f, 225f, 680f, 250f
        )
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
        textAlign = Paint.Align.CENTER
        typeface = captionTypeface ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_AMBER
        textSize = 24f
        textAlign = Paint.Align.LEFT
        typeface = captionTypeface ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    private val srcRect = Rect()
    private val dstRect = RectF()
    private val shadowRect = RectF()
    private val mouthRect = RectF()
    private val subtitleRect = RectF(30f, 1020f, 690f, 1245f)

    fun drawFrame(
        canvas: Canvas,
        timeSec: Float,
        lines: List<String>,
        is3D: Boolean,
        backgroundBitmap: Bitmap? = null,
        targetWidth: Float = WIDTH,
        targetHeight: Float = HEIGHT
    ) {
        val safeLines = if (lines.isEmpty()) listOf("") else lines
        val sceneIndex = floor(timeSec / SCENE_DURATION_SEC).toInt().coerceAtLeast(0)
        val skyPhase = sceneIndex % SKY_COLORS.size
        val activeLine = safeLines[sceneIndex % safeLines.size]

        val saveCount = canvas.save()
        val scale = max(targetWidth / WIDTH, targetHeight / HEIGHT)
        val dx = (targetWidth - WIDTH * scale) / 2f
        val dy = (targetHeight - HEIGHT * scale) / 2f
        canvas.translate(dx, dy)
        canvas.scale(scale, scale)

        // 1. Sky
        fillPaint.shader = null
        fillPaint.color = SKY_COLORS[skyPhase]
        canvas.drawRect(0f, 0f, WIDTH, HEIGHT, fillPaint)

        // 2. Background image OR procedural sky/sun/clouds/ground
        if (backgroundBitmap != null && !backgroundBitmap.isRecycled) {
            drawCoverBitmap(canvas, backgroundBitmap)
        } else {
            // Subtle twinkling stars on the evening sky
            if (skyPhase == 2) {
                fillPaint.shader = null
                for (i in STAR_COORDS.indices step 2) {
                    val twinkle = 0.55f + 0.45f * sin(timeSec * 3.0 + i).toFloat()
                    fillPaint.color = COLOR_STAR
                    fillPaint.alpha = (twinkle * 230).toInt().coerceIn(80, 255)
                    canvas.drawCircle(
                        STAR_COORDS[i],
                        STAR_COORDS[i + 1],
                        if (i % 4 == 0) 4.5f else 3f,
                        fillPaint
                    )
                }
                fillPaint.alpha = 255
            }

            // Sun halo + sun (moon-tinted slightly warmer at evening)
            if (is3D) {
                fillPaint.shader = RadialGradient(
                    580f, 200f, 125f,
                    Color.parseColor("#55FFD83D"),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(580f, 200f, 125f, fillPaint)
            }
            drawBall(
                canvas,
                580f,
                200f,
                70f,
                if (skyPhase == 2) Color.parseColor("#FFF2B8") else COLOR_SUN,
                is3D
            )

            // Drifting clouds (3 rows of 3 overlapping puffs matching HTML geometry)
            val cloudColor = if (skyPhase == 2) Color.parseColor("#8A9AC4") else COLOR_CLOUD
            for (i in 0 until 3) {
                for (j in 0 until 3) {
                    val cx = ((i * 300f + timeSec * 20f + j * 55f) % 900f) - 90f
                    val cy = 200f + i * 90f
                    drawBall(canvas, cx, cy, 45f, cloudColor, is3D)
                }
            }

            // Grass ground
            if (is3D) {
                fillPaint.shader = LinearGradient(
                    0f, 820f, 0f, HEIGHT,
                    COLOR_GRASS,
                    COLOR_GRASS_3D_BOTTOM,
                    Shader.TileMode.CLAMP
                )
            } else {
                fillPaint.shader = null
                fillPaint.color = COLOR_GRASS
            }
            canvas.drawRect(0f, 820f, WIDTH, HEIGHT, fillPaint)
            fillPaint.shader = null

            // 3D perspective lines on ground
            if (is3D) {
                strokePaint.color = COLOR_GRID
                strokePaint.strokeWidth = 3f
                for (i in -8..8) {
                    canvas.drawLine(360f, 820f, 360f + i * 200f, HEIGHT, strokePaint)
                }
                // Subtle horizontal depth bands
                for (row in 1..4) {
                    val ry = 820f + row * row * 28f
                    if (ry < HEIGHT) {
                        strokePaint.alpha = 90
                        canvas.drawLine(0f, ry, WIDTH, ry, strokePaint)
                    }
                }
                strokePaint.alpha = 255
            }
        }

        // 3. Walking cartoon character (Raju)
        val charX = (360.0 + sin(timeSec * 0.6) * 200.0).toFloat()
        val charY = (780.0 - abs(sin(timeSec * 4.0)) * 30.0).toFloat()
        val legSwing = (sin(timeSec * 6.0) * 35.0).toFloat()

        // Ground shadow ellipse
        fillPaint.shader = null
        fillPaint.color = COLOR_SHADOW
        shadowRect.set(charX - 90f, 955f, charX + 90f, 995f)
        canvas.drawOval(shadowRect, fillPaint)

        // Arms & legs
        strokePaint.color = COLOR_LIMB
        strokePaint.strokeWidth = 26f
        for (side in intArrayOf(-1, 1)) {
            canvas.drawLine(
                charX + side * 30f,
                charY + 80f,
                charX + side * 30f + side * legSwing,
                965f,
                strokePaint
            )
            canvas.drawLine(
                charX + side * 70f,
                charY + 20f,
                charX + side * 130f,
                charY + 50f - side * legSwing,
                strokePaint
            )
        }

        // Torso & head
        drawBall(canvas, charX, charY + 40f, 90f, COLOR_TORSO, is3D)
        drawBall(canvas, charX, charY - 100f, 75f, COLOR_HEAD, is3D)

        // Eyes & smile
        drawBall(canvas, charX - 25f, charY - 110f, 10f, COLOR_EYE, false)
        drawBall(canvas, charX + 25f, charY - 110f, 10f, COLOR_EYE, false)

        // Subtle eye sparkles for warmth
        drawBall(canvas, charX - 22f, charY - 113f, 3f, Color.WHITE, false)
        drawBall(canvas, charX + 28f, charY - 113f, 3f, Color.WHITE, false)

        strokePaint.color = COLOR_EYE
        strokePaint.strokeWidth = 7f
        mouthRect.set(charX - 28f, charY - 113f, charX + 28f, charY - 57f)
        canvas.drawArc(mouthRect, 17f, 146f, false, strokePaint)

        // 4. Rounded Subtitle Box
        fillPaint.shader = null
        fillPaint.color = COLOR_SUBTITLE_BG
        canvas.drawRoundRect(subtitleRect, 26f, 26f, fillPaint)

        strokePaint.color = COLOR_SUBTITLE_BORDER
        strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(subtitleRect, 26f, 26f, strokePaint)

        // Small scene number tag inside subtitle panel
        val displayIndex = (sceneIndex % safeLines.size) + 1
        val tagText = "${toBn(displayIndex)}/${toBn(safeLines.size)}"
        canvas.drawText(tagText, 58f, 1058f, badgePaint)

        // Wrap and draw Bengali subtitle line centered inside box
        drawWrappedText(canvas, activeLine, 360f, 1118f, 595f, 54f, 3)

        canvas.restoreToCount(saveCount)
    }

    private fun drawBall(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        color: Int,
        is3D: Boolean
    ) {
        if (is3D) {
            fillPaint.shader = RadialGradient(
                cx - radius / 3f,
                cy - radius / 3f,
                radius * 1.2f,
                intArrayOf(Color.WHITE, color, COLOR_DARK_RIM),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            fillPaint.shader = null
            fillPaint.color = color
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)
        fillPaint.shader = null
    }

    private fun drawCoverBitmap(canvas: Canvas, bitmap: Bitmap) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        if (bw <= 0f || bh <= 0f) return
        val k = max(WIDTH / bw, HEIGHT / bh)
        val drawW = bw * k
        val drawH = bh * k
        val left = (WIDTH - drawW) / 2f
        val top = (HEIGHT - drawH) / 2f
        srcRect.set(0, 0, bitmap.width, bitmap.height)
        dstRect.set(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(bitmap, srcRect, dstRect, bitmapPaint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        maxLines: Int
    ) {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return

        val wrapped = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (current.isNotEmpty() && textPaint.measureText(candidate) > maxWidth) {
                wrapped.add(current.toString())
                current = StringBuilder(word)
                if (wrapped.size >= maxLines) break
            } else {
                current = StringBuilder(candidate)
            }
        }
        if (wrapped.size < maxLines && current.isNotEmpty()) {
            wrapped.add(current.toString())
        }

        // Vertically balance 1–3 lines inside the box
        val baselineOffset = when (wrapped.size) {
            1 -> 28f
            2 -> 6f
            else -> -12f
        }
        var y = startY + baselineOffset
        for (line in wrapped) {
            canvas.drawText(line, centerX, y, textPaint)
            y += lineHeight
        }
    }

    private fun toBn(value: Int): String {
        val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        return value.toString().map { ch ->
            if (ch in '0'..'9') map[ch - '0'] else ch
        }.joinToString("")
    }
}
