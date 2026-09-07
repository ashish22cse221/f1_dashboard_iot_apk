package com.apexdash.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.apexdash.app.R
import com.apexdash.app.data.DashboardState
import com.apexdash.app.data.PodiumFinish
import com.apexdash.app.data.RacePodium
import java.io.File
import java.io.FileOutputStream

object StoryExporter {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920
    private var appTypeface: Typeface? = null

    fun export(context: Context, data: DashboardState): Result<Unit> = export(
        context,
        RacePodium(
            round = "",
            raceName = data.winner.raceName,
            date = data.winner.date,
            finishers = data.podium,
        )
    )

    fun export(context: Context, race: RacePodium): Result<Unit> = runCatching {
        require(race.finishers.size >= 3) { "Podium data is not available yet. Refresh and try again." }
        appTypeface = ResourcesCompat.getFont(context, R.font.top_show)

        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val background = BitmapFactory.decodeResource(context.resources, R.drawable.fg)
        val secondaryBackground = BitmapFactory.decodeResource(context.resources, R.drawable.bg)
        drawCenterCrop(canvas, secondaryBackground)
        drawCenterCrop(canvas, background, alpha = 118)
        drawOverlay(canvas)
        drawLogo(canvas, background)
        drawHeader(canvas, race)
        race.finishers.take(3).forEachIndexed { index, finish ->
            drawPodiumCard(canvas, finish, 650f + index * 295f, index)
        }
        drawFooter(canvas)

        val directory = File(context.cacheDir, "story_exports").apply { mkdirs() }
        val raceSlug = race.raceName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val output = File(directory, "apexdash-$raceSlug-podium.png")
        FileOutputStream(output).use { stream ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
        }
        bitmap.recycle()
        background.recycle()
        secondaryBackground.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            output
        )
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, race.raceName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Share podium story"))
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, alpha: Int = 255) {
        val targetRatio = WIDTH.toFloat() / HEIGHT
        val sourceRatio = bitmap.width.toFloat() / bitmap.height
        val source = if (sourceRatio > targetRatio) {
            val cropWidth = (bitmap.height * targetRatio).toInt()
            val left = (bitmap.width - cropWidth) / 2
            Rect(left, 0, left + cropWidth, bitmap.height)
        } else {
            val cropHeight = (bitmap.width / targetRatio).toInt()
            val top = (bitmap.height - cropHeight) / 2
            Rect(0, top, bitmap.width, top + cropHeight)
        }
        canvas.drawBitmap(
            bitmap,
            source,
            Rect(0, 0, WIDTH, HEIGHT),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha }
        )
    }

    private fun drawOverlay(canvas: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                HEIGHT.toFloat(),
                intArrayOf(Color.argb(185, 0, 0, 0), Color.argb(105, 0, 0, 0), Color.argb(225, 0, 0, 0)),
                floatArrayOf(0f, .48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), paint)
        canvas.drawRect(0f, 0f, 18f, HEIGHT.toFloat(), Paint().apply { color = Color.rgb(225, 6, 0) })
    }

    private fun drawLogo(canvas: Canvas, bitmap: Bitmap) {
        val sx = bitmap.width / 1536f
        val sy = bitmap.height / 1024f
        val source = Rect(
            (470 * sx).toInt(),
            (205 * sy).toInt(),
            (1065 * sx).toInt(),
            (455 * sy).toInt()
        )
        canvas.drawBitmap(
            bitmap,
            source,
            RectF(215f, 65f, 865f, 338f),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
    }

    private fun drawHeader(canvas: Canvas, race: RacePodium) {
        text(canvas, "FIA FORMULA 1 // RACE RESULT", 540f, 405f, 24f, Color.rgb(255, 67, 55), center = true, bold = true, spacing = .12f)
        fittedText(canvas, race.raceName.uppercase(), 540f, 500f, 70f, 880f)
        val round = race.round.takeIf { it.isNotBlank() }?.let { "ROUND $it  •  " }.orEmpty()
        text(canvas, "$round${race.date.ifBlank { "OFFICIAL RESULT" }}", 540f, 558f, 23f, Color.LTGRAY, center = true, spacing = .1f)
        canvas.drawRect(92f, 598f, 988f, 604f, Paint().apply { color = Color.rgb(225, 6, 0) })
    }

    private fun drawPodiumCard(canvas: Canvas, finish: PodiumFinish, top: Float, index: Int) {
        val card = RectF(72f, top, 1008f, top + 245f)
        val medalColor = listOf(Color.rgb(255, 184, 28), Color.rgb(194, 204, 214), Color.rgb(205, 127, 50))[index]
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(226, 8, 8, 11)
        }
        canvas.drawRoundRect(card, 24f, 24f, cardPaint)
        canvas.drawRoundRect(
            card,
            24f,
            24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.argb(90, 255, 255, 255)
            }
        )

        val positionTab = Path().apply {
            moveTo(72f, top)
            lineTo(252f, top)
            lineTo(218f, top + 245f)
            lineTo(72f, top + 245f)
            close()
        }
        canvas.drawPath(positionTab, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = medalColor })
        canvas.drawRect(252f, top, 1008f, top + 7f, Paint().apply { color = medalColor })
        text(canvas, "P${finish.position}", 151f, top + 151f, 82f, Color.BLACK, center = true, bold = true)
        text(canvas, "PODIUM", 151f, top + 195f, 19f, Color.BLACK, center = true, bold = true, spacing = .09f)

        text(canvas, finish.code.ifBlank { finish.driver.take(3).uppercase() }, 275f, top + 82f, 60f, Color.WHITE, bold = true, spacing = .04f)
        fittedText(canvas, finish.driver.uppercase(), 275f, top + 132f, 32f, 440f, center = false)
        fittedText(canvas, finish.team.uppercase(), 275f, top + 179f, 22f, 440f, center = false, color = Color.LTGRAY)

        val timingTab = RectF(755f, top + 47f, 955f, top + 111f)
        canvas.drawRoundRect(timingTab, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(52, 0, 227, 253) })
        text(canvas, finish.time, 855f, top + 88f, 24f, Color.rgb(0, 227, 253), center = true, bold = true)
        text(canvas, "RACE TIME / GAP", 855f, top + 142f, 15f, Color.LTGRAY, center = true, bold = true, spacing = .06f)
        text(canvas, "${finish.points} POINTS", 955f, top + 190f, 22f, Color.WHITE, alignRight = true, bold = true)
    }

    private fun drawFooter(canvas: Canvas) {
        canvas.drawRect(92f, 1620f, 988f, 1624f, Paint().apply { color = Color.argb(120, 255, 255, 255) })
        text(canvas, "APEX DASH", 92f, 1712f, 44f, Color.WHITE, bold = true, spacing = .08f)
        text(canvas, "LIGHTS OUT. STORY ON.", 92f, 1762f, 23f, Color.rgb(255, 67, 55), spacing = .12f)
        text(canvas, "1080 × 1920  •  OFFICIAL JOLPICA DATA", 988f, 1810f, 18f, Color.LTGRAY, alignRight = true, spacing = .05f)
    }

    private fun fittedText(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        initialSize: Float,
        maxWidth: Float,
        center: Boolean = true,
        color: Int = Color.WHITE
    ) {
        val paint = basePaint(initialSize, color, true).apply {
            textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
            textSkewX = -.1f
        }
        while (paint.measureText(value) > maxWidth && paint.textSize > 18f) paint.textSize -= 2f
        canvas.drawText(value, x, y, paint)
    }

    private fun text(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        center: Boolean = false,
        alignRight: Boolean = false,
        bold: Boolean = false,
        spacing: Float = 0f
    ) {
        val paint = basePaint(size, color, bold).apply {
            textAlign = when {
                center -> Paint.Align.CENTER
                alignRight -> Paint.Align.RIGHT
                else -> Paint.Align.LEFT
            }
            letterSpacing = spacing
        }
        canvas.drawText(value, x, y, paint)
    }

    private fun basePaint(size: Float, color: Int, bold: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = appTypeface ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isFakeBoldText = bold
    }
}
