package com.example.todolockscreen.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import com.example.todolockscreen.alarm.ScheduleResolution
import com.example.todolockscreen.data.TodoEntity
import kotlin.math.max
import kotlin.math.min
import java.io.File
import kotlin.math.sqrt

class TodoWallpaperRenderer(
    context: Context
) {
    private val appContext = context.applicationContext
    private val metrics = context.resources.displayMetrics

    fun render(
        todos: List<TodoEntity>,
        schedule: ScheduleResolution
    ): Bitmap {
        val width = max(metrics.widthPixels, 1080)
        val height = max(metrics.heightPixels, 1920)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val appearance = WallpaperAppearancePreferences(appContext)
        val background = loadBackground(appearance, width, height)
        drawBackground(canvas, background, width, height)

        val layout = analyzeLayout(background, width, height)
        drawReadabilityOverlay(canvas, width, height, layout)
        drawContent(canvas, width, height, todos, schedule, layout)
        background?.recycle()
        return bitmap
    }

    private fun drawContent(
        canvas: Canvas,
        width: Int,
        height: Int,
        todos: List<TodoEntity>,
        schedule: ScheduleResolution,
        layout: WallpaperLayout
    ) {
        val margin = max(dp(34f), width * 0.082f)
        val maxTextWidth = width - margin * 2
        var y = height * layout.contentTop
        val incomplete = todos.filterNot { it.isDone }

        val eyebrowPaint = paint(
            color = layout.secondaryTextColor,
            textSize = responsiveSp(width, 17f),
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        )
        val metaPaint = paint(
            color = layout.secondaryTextColor,
            textSize = responsiveSp(width, 16f)
        )
        val bodyPaint = paint(
            color = layout.primaryTextColor,
            textSize = responsiveSp(width, 18f)
        )
        val accentPaint = paint(color = layout.accentColor)

        val current = schedule.current
        val currentLabel = current?.timeLabel ?: schedule.dayType.displayName
        val currentTitle = current?.title ?: "空闲时间"
        val titleSize = when {
            currentTitle.length > 18 -> 27f
            currentTitle.length > 10 -> 30f
            else -> 34f
        }
        val titlePaint = paint(
            color = layout.primaryTextColor,
            textSize = responsiveSp(width, titleSize),
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        )

        canvas.drawText("现在 · $currentLabel", margin, y, eyebrowPaint)
        y += dp(44f)
        y = drawWrappedText(
            canvas = canvas,
            text = currentTitle,
            x = margin,
            y = y,
            maxWidth = maxTextWidth,
            paint = titlePaint,
            lineHeight = titlePaint.fontSpacing * 1.08f,
            maxLines = 2
        )
        y += dp(12f)

        val dividerPaint = paint(color = Color.argb(190, Color.red(layout.accentColor), Color.green(layout.accentColor), Color.blue(layout.accentColor))).apply {
            strokeWidth = dp(2f)
        }
        canvas.drawLine(margin, y, width - margin, y, dividerPaint)
        y += dp(32f)

        schedule.next?.let { next ->
            val nextPrefix = if (schedule.nextDate == schedule.date) {
                "接下来 ${next.timeLabel}"
            } else {
                "下一${next.type.displayName} ${next.timeLabel}"
            }
            canvas.drawText(nextPrefix, margin, y, metaPaint)
            y += dp(30f)
            y = drawWrappedText(
                canvas = canvas,
                text = next.title,
                x = margin,
                y = y,
                maxWidth = maxTextWidth,
                paint = bodyPaint,
                lineHeight = bodyPaint.fontSpacing * 1.06f,
                maxLines = 1
            )
        }

        // Continue after the schedule block. Never pull ToDo upward into the previous content.
        val todoTop = max(y + dp(36f), height * 0.72f)
        drawTodos(
            canvas = canvas,
            todos = incomplete,
            x = margin,
            startY = todoTop,
            maxBottom = height * 0.88f,
            maxWidth = maxTextWidth,
            headingPaint = metaPaint,
            bodyPaint = bodyPaint,
            accentPaint = accentPaint
        )
    }

    private fun drawTodos(
        canvas: Canvas,
        todos: List<TodoEntity>,
        x: Float,
        startY: Float,
        maxBottom: Float,
        maxWidth: Float,
        headingPaint: Paint,
        bodyPaint: Paint,
        accentPaint: Paint
    ) {
        var y = startY
        if (todos.isEmpty()) {
            canvas.drawText("今日 ToDo 已完成", x, y, headingPaint)
            return
        }

        canvas.drawText("今日未完成 · ${todos.size}", x, y, headingPaint)
        y += dp(34f)
        val rowHeight = bodyPaint.fontSpacing * 1.06f + dp(8f)
        val availableRows = ((maxBottom - y) / rowHeight)
            .toInt()
            .coerceIn(0, 4)
        todos.take(availableRows).forEach { todo ->
            canvas.drawCircle(x + dp(5f), y - dp(7f), dp(4f), accentPaint)
            y = drawWrappedText(
                canvas = canvas,
                text = todo.title,
                x = x + dp(23f),
                y = y,
                maxWidth = maxWidth - dp(23f),
                paint = bodyPaint,
                lineHeight = bodyPaint.fontSpacing * 1.06f,
                maxLines = 1
            )
            y += dp(8f)
        }
        if (todos.size > availableRows && y <= maxBottom) {
            canvas.drawText("+ ${todos.size - availableRows} 项", x + dp(23f), y, headingPaint)
        }
    }

    private fun loadBackground(
        appearance: WallpaperAppearancePreferences,
        width: Int,
        height: Int
    ): Bitmap? {
        val source = when (val theme = appearance.selectedTheme()) {
            WallpaperTheme.CUSTOM -> appearance.customImage()?.let {
                decodeCustomImage(it, width, height)
            }
            else -> theme.drawableRes?.let {
                BitmapFactory.decodeResource(appContext.resources, it)
            }
        } ?: return null

        val target = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(target)
        val sourceAspect = source.width.toFloat() / source.height
        val targetAspect = width.toFloat() / height
        val sourceRect = if (sourceAspect > targetAspect) {
            val cropWidth = (source.height * targetAspect).toInt()
            val left = (source.width - cropWidth) / 2
            Rect(left, 0, left + cropWidth, source.height)
        } else {
            val cropHeight = (source.width / targetAspect).toInt()
            val top = (source.height - cropHeight) / 2
            Rect(0, top, source.width, top + cropHeight)
        }
        canvas.drawBitmap(
            source,
            sourceRect,
            Rect(0, 0, width, height),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        source.recycle()
        return target
    }

    @Suppress("DEPRECATION")
    private fun decodeCustomImage(file: File, targetWidth: Int, targetHeight: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                    decoder.setCrop(
                        centerCropRect(
                            sourceWidth = info.size.width,
                            sourceHeight = info.size.height,
                            targetWidth = targetWidth,
                            targetHeight = targetHeight
                        )
                    )
                    decoder.setTargetSize(targetWidth, targetHeight)
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull()
        }

        return runCatching {
            val decoder = BitmapRegionDecoder.newInstance(file.absolutePath, false)
                ?: return@runCatching null
            try {
                val crop = centerCropRect(
                    sourceWidth = decoder.width,
                    sourceHeight = decoder.height,
                    targetWidth = targetWidth,
                    targetHeight = targetHeight
                )
                decoder.decodeRegion(
                    crop,
                    BitmapFactory.Options().apply {
                        inSampleSize = calculateSampleSize(crop, targetWidth, targetHeight)
                    }
                )
            } finally {
                decoder.recycle()
            }
        }.getOrNull()
    }

    private fun centerCropRect(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): Rect {
        require(sourceWidth > 0 && sourceHeight > 0)
        val sourceAspect = sourceWidth.toFloat() / sourceHeight
        val targetAspect = targetWidth.toFloat() / targetHeight
        return if (sourceAspect > targetAspect) {
            val cropWidth = max(1, (sourceHeight * targetAspect).toInt())
            val left = (sourceWidth - cropWidth) / 2
            Rect(left, 0, left + cropWidth, sourceHeight)
        } else {
            val cropHeight = max(1, (sourceWidth / targetAspect).toInt())
            val top = (sourceHeight - cropHeight) / 2
            Rect(0, top, sourceWidth, top + cropHeight)
        }
    }

    private fun calculateSampleSize(
        source: Rect,
        targetWidth: Int,
        targetHeight: Int
    ): Int {
        var sampleSize = 1
        while (
            source.width() / (sampleSize * 2) >= targetWidth &&
            source.height() / (sampleSize * 2) >= targetHeight
        ) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun drawBackground(
        canvas: Canvas,
        background: Bitmap?,
        width: Int,
        height: Int
    ) {
        if (background != null) {
            canvas.drawBitmap(background, 0f, 0f, null)
            return
        }
        val fallback = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                intArrayOf(Color.rgb(7, 23, 38), Color.rgb(24, 43, 62), Color.rgb(8, 18, 31)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fallback)
    }

    private fun analyzeLayout(
        background: Bitmap?,
        width: Int,
        height: Int
    ): WallpaperLayout {
        if (background == null) {
            return WallpaperLayout(
                contentTop = 0.47f,
                primaryTextColor = Color.WHITE,
                secondaryTextColor = Color.rgb(203, 213, 225),
                accentColor = Color.rgb(49, 196, 141),
                overlayColor = Color.BLACK,
                overlayAlpha = 118
            )
        }

        val candidates = listOf(0.46f, 0.54f)
        val analyses = candidates.map { top ->
            top to analyzeRegion(
                bitmap = background,
                left = (width * 0.05f).toInt(),
                top = (height * top).toInt(),
                right = (width * 0.95f).toInt(),
                bottom = (height * min(top + 0.35f, 0.88f)).toInt()
            )
        }
        val selected = analyses.minBy { (_, analysis) ->
            analysis.standardDeviation + if (analysis.average in 0.38..0.68) 0.05 else 0.0
        }
        val useDarkText = selected.second.average > 0.64
        return WallpaperLayout(
            contentTop = selected.first,
            primaryTextColor = if (useDarkText) Color.rgb(17, 24, 39) else Color.WHITE,
            secondaryTextColor = if (useDarkText) Color.rgb(55, 65, 81) else Color.rgb(226, 232, 240),
            accentColor = if (useDarkText) Color.rgb(5, 122, 85) else Color.rgb(110, 231, 183),
            overlayColor = if (useDarkText) Color.WHITE else Color.BLACK,
            overlayAlpha = if (selected.second.standardDeviation > 0.22) 165 else 118
        )
    }

    private fun drawReadabilityOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        layout: WallpaperLayout
    ) {
        val base = layout.overlayColor
        val alpha = layout.overlayAlpha
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                height * (layout.contentTop - 0.035f),
                0f,
                height * 0.90f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(alpha, Color.red(base), Color.green(base), Color.blue(base)),
                    Color.argb((alpha * 0.84f).toInt(), Color.red(base), Color.green(base), Color.blue(base)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.16f, 0.82f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(
            RectF(0f, height * (layout.contentTop - 0.04f), width.toFloat(), height * 0.91f),
            paint
        )
    }

    private fun analyzeRegion(
        bitmap: Bitmap,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int
    ): RegionAnalysis {
        val stepX = max(1, (right - left) / 24)
        val stepY = max(1, (bottom - top) / 30)
        var sum = 0.0
        var sumSquares = 0.0
        var count = 0
        var y = top
        while (y < bottom) {
            var x = left
            while (x < right) {
                val color = bitmap.getPixel(x.coerceIn(0, bitmap.width - 1), y.coerceIn(0, bitmap.height - 1))
                val luminance = (
                    0.2126 * Color.red(color) +
                        0.7152 * Color.green(color) +
                        0.0722 * Color.blue(color)
                    ) / 255.0
                sum += luminance
                sumSquares += luminance * luminance
                count += 1
                x += stepX
            }
            y += stepY
        }
        val average = if (count == 0) 0.0 else sum / count
        val variance = if (count == 0) 0.0 else max(0.0, sumSquares / count - average * average)
        return RegionAnalysis(average, sqrt(variance))
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float,
        maxLines: Int
    ): Float {
        var rest = text.trim()
        var currentY = y
        var lineIndex = 0
        while (rest.isNotEmpty() && lineIndex < maxLines) {
            val measured = paint.breakText(rest, true, maxWidth, null).coerceAtLeast(1)
            val isLastLine = lineIndex == maxLines - 1 && measured < rest.length
            val line = if (isLastLine) {
                rest.take(measured).trimEnd().trimEnd('.', '…') + "..."
            } else {
                rest.take(measured)
            }
            canvas.drawText(line, x, currentY, paint)
            rest = rest.drop(measured).trimStart()
            currentY += lineHeight
            lineIndex += 1
        }
        return currentY
    }

    private fun paint(
        color: Int,
        textSize: Float = 16f,
        typeface: Typeface = Typeface.DEFAULT
    ): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            this.typeface = typeface
        }
    }

    private fun responsiveSp(width: Int, base: Float): Float {
        val widthScale = (width / 1080f).coerceIn(0.9f, 1.18f)
        return sp(base * widthScale)
    }

    private fun dp(value: Float): Float = value * metrics.density

    private fun sp(value: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        value,
        metrics
    )

    private data class RegionAnalysis(
        val average: Double,
        val standardDeviation: Double
    )

    private data class WallpaperLayout(
        val contentTop: Float,
        val primaryTextColor: Int,
        val secondaryTextColor: Int,
        val accentColor: Int,
        val overlayColor: Int,
        val overlayAlpha: Int
    )
}
