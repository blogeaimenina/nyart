package com.example.engine

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import com.example.model.BackgroundType
import com.example.model.LayerData
import com.example.model.ShapeType
import com.example.model.TextFontStyle
import com.example.model.TextStampConfig
import com.example.model.ToolType
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Motor de desenho ARGB_8888 de alta performance para o Nyart.
 * Implementa curvas quadráticas suaves, pincéis com texturas reais,
 * flood fill scanline, conta-gotas composto, formas vetoriais, texto,
 * adesivos, remoção de fundo por borda e extração de lineart.
 */
object DrawingEngine {

    fun createEmptyBitmap(width: Int, height: Int): Bitmap {
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    fun createFilledBitmap(width: Int, height: Int, color: Int): Bitmap {
        val bmp = createEmptyBitmap(width, height)
        bmp.eraseColor(color)
        return bmp
    }

    /**
     * Desenha um segmento quadrático suave (do ponto anterior ao ponto médio atual)
     * com suporte a pressão e comportamento específico de cada pincel.
     */
    fun drawStrokeSegment(
        canvas: Canvas,
        tool: ToolType,
        from: PointF,
        control: PointF,
        to: PointF,
        color: Int,
        baseSize: Float,
        opacity: Float,
        pressure: Float,
        strokeSeed: Int
    ) {
        val clampedPressure = pressure.coerceIn(0.25f, 1.35f)
        val effectiveSize = max(1.5f, baseSize * (0.65f + 0.5f * clampedPressure))
        val rgbColor = Color.rgb(Color.red(color), Color.green(color), Color.blue(color))

        when (tool) {
            ToolType.PEN -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = effectiveSize
                    this.color = rgbColor
                    alpha = 255
                }
                val path = Path().apply {
                    moveTo(from.x, from.y)
                    quadTo(control.x, control.y, to.x, to.y)
                }
                canvas.drawPath(path, paint)
            }

            ToolType.PENCIL -> {
                // Textura leve de grafite com granulação sutil ao longo da curva
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val steps = max(1, (dist / max(1.5f, effectiveSize * 0.22f)).toInt())
                val rng = Random(strokeSeed + (control.x.toInt() * 31) + (control.y.toInt() * 17))
                val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = max(1f, effectiveSize * 0.55f)
                    this.color = rgbColor
                    alpha = (165 * clampedPressure.coerceAtMost(1f)).toInt().coerceIn(55, 210)
                }
                val path = Path().apply {
                    moveTo(from.x, from.y)
                    quadTo(control.x, control.y, to.x, to.y)
                }
                canvas.drawPath(path, corePaint)

                val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                }
                val radius = effectiveSize * 0.55f
                val grainsPerStep = max(3, (effectiveSize * 0.45f).toInt().coerceAtMost(18))
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val pt = evalQuad(from, control, to, t)
                    for (g in 0 until grainsPerStep) {
                        val angle = rng.nextFloat() * 2f * PI.toFloat()
                        val r = radius * kotlin.math.sqrt(rng.nextFloat())
                        val gx = pt.x + cos(angle) * r
                        val gy = pt.y + sin(angle) * r
                        grainPaint.alpha = rng.nextInt(40, 150)
                        val dotSize = max(0.8f, effectiveSize * (0.07f + rng.nextFloat() * 0.08f))
                        canvas.drawCircle(gx, gy, dotSize, grainPaint)
                    }
                }
            }

            ToolType.SOFT_BRUSH -> {
                val blurRadius = max(1.5f, effectiveSize * 0.42f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = effectiveSize
                    this.color = rgbColor
                    alpha = 235
                    maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
                }
                val path = Path().apply {
                    moveTo(from.x, from.y)
                    quadTo(control.x, control.y, to.x, to.y)
                }
                canvas.drawPath(path, paint)
            }

            ToolType.MARKER -> {
                // Ponta chanfrada inclinada em 38° (estilo marcador artístico)
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val stepLen = max(1f, effectiveSize * 0.14f)
                val steps = max(1, (dist / stepLen).toInt())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                    alpha = 255
                }
                val halfW = effectiveSize * 0.65f
                val halfH = max(2f, effectiveSize * 0.22f)
                val rect = RectF(-halfW, -halfH, halfW, halfH)
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val pt = evalQuad(from, control, to, t)
                    canvas.save()
                    canvas.translate(pt.x, pt.y)
                    canvas.rotate(-38f)
                    canvas.drawRoundRect(rect, halfH * 0.6f, halfH * 0.6f, paint)
                    canvas.restore()
                }
            }

            ToolType.AIRBRUSH -> {
                // Spray com distribuição suave ao redor do ponto
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val steps = max(1, (dist / max(2f, effectiveSize * 0.25f)).toInt())
                val rng = Random(strokeSeed + (to.x.toInt() * 73) + (to.y.toInt() * 29))
                val radius = max(6f, effectiveSize * 1.15f)
                val dotsPerStep = max(8, (effectiveSize * 0.7f).toInt().coerceAtMost(42))
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                }
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val pt = evalQuad(from, control, to, t)
                    for (d in 0 until dotsPerStep) {
                        // Aproximação Gaussiana (soma de 2 uniformes) para centro mais denso
                        val rNorm = (rng.nextFloat() + rng.nextFloat()) * 0.5f
                        val r = radius * rNorm
                        val angle = rng.nextFloat() * 2f * PI.toFloat()
                        val dx = pt.x + cos(angle) * r
                        val dy = pt.y + sin(angle) * r
                        val falloff = (1f - rNorm).coerceIn(0.15f, 1f)
                        dotPaint.alpha = (255f * opacity * falloff * 0.45f).toInt().coerceIn(8, 160)
                        val dotRadius = max(0.8f, effectiveSize * 0.045f * (0.6f + rng.nextFloat()))
                        canvas.drawCircle(dx, dy, dotRadius, dotPaint)
                    }
                }
            }

            ToolType.ERASER -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = effectiveSize
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
                val path = Path().apply {
                    moveTo(from.x, from.y)
                    quadTo(control.x, control.y, to.x, to.y)
                }
                canvas.drawPath(path, paint)
            }

            else -> Unit
        }
    }

    fun drawDot(
        canvas: Canvas,
        tool: ToolType,
        point: PointF,
        color: Int,
        baseSize: Float,
        opacity: Float,
        pressure: Float,
        strokeSeed: Int
    ) {
        drawStrokeSegment(
            canvas = canvas,
            tool = tool,
            from = point,
            control = point,
            to = PointF(point.x + 0.1f, point.y + 0.1f),
            color = color,
            baseSize = baseSize,
            opacity = opacity,
            pressure = pressure,
            strokeSeed = strokeSeed
        )
    }

    private fun evalQuad(p0: PointF, p1: PointF, p2: PointF, t: Float): PointF {
        val inv = 1f - t
        val x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x
        val y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
        return PointF(x, y)
    }

    /**
     * Balde de tinta (Scanline Flood Fill iterativo, seguro contra StackOverflow).
     */
    fun floodFill(
        bitmap: Bitmap,
        startX: Int,
        startY: Int,
        fillColor: Int,
        opacity: Float = 1f,
        tolerance: Int = 28
    ): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (startX !in 0 until w || startY !in 0 until h) return false

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val targetColor = pixels[startY * w + startX]
        val finalColor = Color.argb(
            (Color.alpha(fillColor) * opacity).roundToInt().coerceIn(0, 255),
            Color.red(fillColor),
            Color.green(fillColor),
            Color.blue(fillColor)
        )
        if (targetColor == finalColor) return false

        val tA = Color.alpha(targetColor)
        val tR = Color.red(targetColor)
        val tG = Color.green(targetColor)
        val tB = Color.blue(targetColor)

        fun matches(c: Int): Boolean {
            if (c == targetColor) return true
            return abs(Color.alpha(c) - tA) <= tolerance &&
                abs(Color.red(c) - tR) <= tolerance &&
                abs(Color.green(c) - tG) <= tolerance &&
                abs(Color.blue(c) - tB) <= tolerance
        }

        val visited = BooleanArray(w * h)
        val stackX = IntArray(w * h)
        val stackY = IntArray(w * h)
        var top = 0
        stackX[top] = startX
        stackY[top] = startY
        top++

        while (top > 0) {
            top--
            val sx = stackX[top]
            val sy = stackY[top]
            val rowOffset = sy * w
            if (visited[rowOffset + sx] || !matches(pixels[rowOffset + sx])) continue

            var left = sx
            while (left > 0 && !visited[rowOffset + left - 1] && matches(pixels[rowOffset + left - 1])) {
                left--
            }
            var right = sx
            while (right < w - 1 && !visited[rowOffset + right + 1] && matches(pixels[rowOffset + right + 1])) {
                right++
            }

            var spanAbove = false
            var spanBelow = false
            for (x in left..right) {
                val idx = rowOffset + x
                pixels[idx] = finalColor
                visited[idx] = true

                if (sy > 0) {
                    val upIdx = idx - w
                    val upMatch = !visited[upIdx] && matches(pixels[upIdx])
                    if (!spanAbove && upMatch) {
                        stackX[top] = x
                        stackY[top] = sy - 1
                        top++
                        spanAbove = true
                    } else if (spanAbove && !upMatch) {
                        spanAbove = false
                    }
                }
                if (sy < h - 1) {
                    val dnIdx = idx + w
                    val dnMatch = !visited[dnIdx] && matches(pixels[dnIdx])
                    if (!spanBelow && dnMatch) {
                        stackX[top] = x
                        stackY[top] = sy + 1
                        top++
                        spanBelow = true
                    } else if (spanBelow && !dnMatch) {
                        spanBelow = false
                    }
                }
            }
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        return true
    }

    /**
     * Conta-gotas: amostra a cor final visível (camadas visíveis + fundo).
     */
    fun sampleCompositeColor(
        layers: List<LayerData>,
        backgroundType: BackgroundType,
        backgroundColor: Int,
        x: Int,
        y: Int,
        width: Int,
        height: Int
    ): Int {
        val px = x.coerceIn(0, width - 1)
        val py = y.coerceIn(0, height - 1)

        var r = when (backgroundType) {
            BackgroundType.WHITE -> 255f
            BackgroundType.COLOR -> Color.red(backgroundColor).toFloat()
            BackgroundType.TRANSPARENT -> 255f
        }
        var g = when (backgroundType) {
            BackgroundType.WHITE -> 255f
            BackgroundType.COLOR -> Color.green(backgroundColor).toFloat()
            BackgroundType.TRANSPARENT -> 255f
        }
        var b = when (backgroundType) {
            BackgroundType.WHITE -> 255f
            BackgroundType.COLOR -> Color.blue(backgroundColor).toFloat()
            BackgroundType.TRANSPARENT -> 255f
        }

        for (layer in layers) {
            if (!layer.visible || layer.opacity <= 0f) continue
            if (px !in 0 until layer.bitmap.width || py !in 0 until layer.bitmap.height) continue
            val c = layer.bitmap.getPixel(px, py)
            val a = (Color.alpha(c) / 255f) * layer.opacity
            if (a <= 0f) continue
            r = Color.red(c) * a + r * (1f - a)
            g = Color.green(c) * a + g * (1f - a)
            b = Color.blue(c) * a + b * (1f - a)
        }

        return Color.rgb(
            r.roundToInt().coerceIn(0, 255),
            g.roundToInt().coerceIn(0, 255),
            b.roundToInt().coerceIn(0, 255)
        )
    }

    /**
     * Formas geométricas e fofas (Linha, Retângulo, Círculo, Triângulo, Estrela, Coração).
     */
    fun drawShape(
        canvas: Canvas,
        shapeType: ShapeType,
        start: PointF,
        end: PointF,
        color: Int,
        strokeWidth: Float,
        opacity: Float,
        filled: Boolean
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.rgb(Color.red(color), Color.green(color), Color.blue(color))
            alpha = (opacity * 255f).roundToInt().coerceIn(1, 255)
            style = if (filled && shapeType != ShapeType.LINE) Paint.Style.FILL else Paint.Style.STROKE
            this.strokeWidth = max(2f, strokeWidth)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val left = min(start.x, end.x)
        val top = min(start.y, end.y)
        val right = max(start.x, end.x)
        val bottom = max(start.y, end.y)
        val rect = RectF(left, top, right, bottom)

        when (shapeType) {
            ShapeType.LINE -> canvas.drawLine(start.x, start.y, end.x, end.y, paint)
            ShapeType.RECTANGLE -> canvas.drawRoundRect(rect, strokeWidth * 0.4f, strokeWidth * 0.4f, paint)
            ShapeType.CIRCLE -> canvas.drawOval(rect, paint)
            ShapeType.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(rect.centerX(), rect.top)
                    lineTo(rect.right, rect.bottom)
                    lineTo(rect.left, rect.bottom)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            ShapeType.STAR -> {
                val cx = rect.centerX()
                val cy = rect.centerY()
                val outerRx = rect.width() / 2f
                val outerRy = rect.height() / 2f
                val innerRx = outerRx * 0.42f
                val innerRy = outerRy * 0.42f
                val path = Path()
                for (i in 0 until 10) {
                    val angle = (-PI / 2.0) + (i * PI / 5.0)
                    val rx = if (i % 2 == 0) outerRx else innerRx
                    val ry = if (i % 2 == 0) outerRy else innerRy
                    val px = cx + (cos(angle) * rx).toFloat()
                    val py = cy + (sin(angle) * ry).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, paint)
            }
            ShapeType.HEART -> {
                val w = rect.width()
                val h = rect.height()
                val path = Path().apply {
                    moveTo(left + w * 0.5f, top + h * 0.28f)
                    cubicTo(
                        left + w * 0.5f, top + h * 0.05f,
                        left, top + h * 0.05f,
                        left, top + h * 0.36f
                    )
                    cubicTo(
                        left, top + h * 0.62f,
                        left + w * 0.32f, top + h * 0.78f,
                        left + w * 0.5f, bottom
                    )
                    cubicTo(
                        left + w * 0.68f, top + h * 0.78f,
                        right, top + h * 0.62f,
                        right, top + h * 0.36f
                    )
                    cubicTo(
                        right, top + h * 0.05f,
                        left + w * 0.5f, top + h * 0.05f,
                        left + w * 0.5f, top + h * 0.28f
                    )
                    close()
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    /**
     * Carimba texto com fonte do sistema, estilo negrito/itálico, tamanho e cor.
     */
    fun drawTextStamp(
        canvas: Canvas,
        config: TextStampConfig,
        x: Float,
        y: Float,
        color: Int,
        opacity: Float
    ) {
        if (config.text.isBlank()) return
        val styleBits = when {
            config.bold && config.italic -> Typeface.BOLD_ITALIC
            config.bold -> Typeface.BOLD
            config.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val baseFamily = when (config.fontStyle) {
            TextFontStyle.DEFAULT -> Typeface.DEFAULT
            TextFontStyle.SERIF -> Typeface.SERIF
            TextFontStyle.MONOSPACE -> Typeface.MONOSPACE
            TextFontStyle.CURSIVE -> Typeface.create("cursive", styleBits)
        }
        val typeface = Typeface.create(baseFamily, styleBits)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.rgb(Color.red(color), Color.green(color), Color.blue(color))
            alpha = (opacity * 255f).roundToInt().coerceIn(1, 255)
            textSize = config.sizeSp
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val lines = config.text.split("\n")
        val lineHeight = paint.fontSpacing
        val startY = y - ((lines.size - 1) * lineHeight) / 2f + (paint.textSize * 0.35f)
        lines.forEachIndexed { index, line ->
            canvas.drawText(line, x, startY + index * lineHeight, paint)
        }
    }

    /**
     * Carimba adesivo/emoji na tela.
     */
    fun drawStickerStamp(
        canvas: Canvas,
        emoji: String,
        x: Float,
        y: Float,
        sizePx: Float,
        opacity: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePx
            alpha = (opacity * 255f).roundToInt().coerceIn(1, 255)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(emoji, x, y + sizePx * 0.35f, paint)
    }

    /**
     * Tirar fundo: flood fill a partir das 4 bordas com tolerância ajustável,
     * gerando transparência real (ARGB_8888).
     */
    fun removeBackgroundFromBorders(
        source: Bitmap,
        tolerance: Int,
        softEdge: Boolean = true
    ): Bitmap {
        val w = source.width
        val h = source.height
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(w * h)
        result.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(w * h)
        val removed = BooleanArray(w * h)

        // Estima cor de fundo dominante nas bordas (média dos cantos/bordas opacos)
        val borderSamples = ArrayList<Int>()
        val stepX = max(1, w / 24)
        val stepY = max(1, h / 24)
        for (x in 0 until w step stepX) {
            borderSamples.add(pixels[x])
            borderSamples.add(pixels[(h - 1) * w + x])
        }
        for (y in 0 until h step stepY) {
            borderSamples.add(pixels[y * w])
            borderSamples.add(pixels[y * w + (w - 1)])
        }

        // Usa a cor mais frequente quantizada nas bordas como referência principal
        val buckets = HashMap<Int, Int>()
        for (c in borderSamples) {
            if (Color.alpha(c) < 16) continue
            val key = ((Color.red(c) shr 4) shl 8) or ((Color.green(c) shr 4) shl 4) or (Color.blue(c) shr 4)
            buckets[key] = (buckets[key] ?: 0) + 1
        }
        val dominantKey = buckets.maxByOrNull { it.value }?.key
        val refR = if (dominantKey != null) ((dominantKey shr 8) and 0xF) * 16 + 8 else 255
        val refG = if (dominantKey != null) ((dominantKey shr 4) and 0xF) * 16 + 8 else 255
        val refB = if (dominantKey != null) (dominantKey and 0xF) * 16 + 8 else 255

        val tolSq = tolerance * tolerance * 3

        fun isBgPixel(c: Int): Boolean {
            if (Color.alpha(c) < 12) return true
            val dr = Color.red(c) - refR
            val dg = Color.green(c) - refG
            val db = Color.blue(c) - refB
            return (dr * dr + dg * dg + db * db) <= tolSq
        }

        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun enqueueIfBg(idx: Int) {
            if (!visited[idx] && isBgPixel(pixels[idx])) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueueIfBg(x)
            enqueueIfBg((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueueIfBg(y * w)
            enqueueIfBg(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            removed[idx] = true
            pixels[idx] = Color.TRANSPARENT

            val x = idx % w
            val y = idx / w
            if (x > 0) enqueueIfBg(idx - 1)
            if (x < w - 1) enqueueIfBg(idx + 1)
            if (y > 0) enqueueIfBg(idx - w)
            if (y < h - 1) enqueueIfBg(idx + w)
        }

        // Suavização leve na borda de recorte para evitar serrilhado
        if (softEdge) {
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    if (!removed[idx] && Color.alpha(pixels[idx]) > 0) {
                        var removedNeighbors = 0
                        if (removed[idx - 1]) removedNeighbors++
                        if (removed[idx + 1]) removedNeighbors++
                        if (removed[idx - w]) removedNeighbors++
                        if (removed[idx + w]) removedNeighbors++
                        if (removedNeighbors > 0) {
                            val c = pixels[idx]
                            val newAlpha = (Color.alpha(c) * (1f - removedNeighbors * 0.16f)).roundToInt().coerceIn(40, 255)
                            pixels[idx] = Color.argb(newAlpha, Color.red(c), Color.green(c), Color.blue(c))
                        }
                    }
                }
            }
        }

        result.setPixels(pixels, 0, w, 0, 0, w, h)
        return result
    }

    /**
     * Extrair linha (Lineart): extrai apenas traços/contornos escuros para uma
     * nova camada transparente (limiar de luminância ajustável + suavização).
     */
    fun extractLineart(
        source: Bitmap,
        luminanceThreshold: Int,
        smooth: Boolean = true,
        lineColor: Int = 0xFF1F1626.toInt()
    ): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val lum = FloatArray(w * h)
        val alphaArr = IntArray(w * h)
        for (i in srcPixels.indices) {
            val c = srcPixels[i]
            val a = Color.alpha(c)
            alphaArr[i] = a
            if (a < 8) {
                lum[i] = 255f
            } else {
                // Mistura pixel semi-transparente sobre fundo branco antes de calcular luminância
                val af = a / 255f
                val r = Color.red(c) * af + 255f * (1f - af)
                val g = Color.green(c) * af + 255f * (1f - af)
                val b = Color.blue(c) * af + 255f * (1f - af)
                lum[i] = 0.299f * r + 0.587f * g + 0.114f * b
            }
        }

        val workingLum = if (smooth) {
            val smoothed = FloatArray(w * h)
            for (y in 0 until h) {
                val y0 = max(0, y - 1)
                val y1 = min(h - 1, y + 1)
                for (x in 0 until w) {
                    val x0 = max(0, x - 1)
                    val x1 = min(w - 1, x + 1)
                    var sum = 0f
                    var count = 0
                    for (ny in y0..y1) {
                        val row = ny * w
                        for (nx in x0..x1) {
                            sum += lum[row + nx]
                            count++
                        }
                    }
                    smoothed[y * w + x] = sum / count
                }
            }
            smoothed
        } else {
            lum
        }

        val outPixels = IntArray(w * h)
        val lr = Color.red(lineColor)
        val lg = Color.green(lineColor)
        val lb = Color.blue(lineColor)
        val softBand = 28f
        val thresh = luminanceThreshold.coerceIn(20, 240).toFloat()

        for (i in outPixels.indices) {
            if (alphaArr[i] < 8) {
                outPixels[i] = Color.TRANSPARENT
                continue
            }
            val l = workingLum[i]
            if (l <= thresh) {
                val strength = ((thresh - l) / max(18f, softBand)).coerceIn(0f, 1f)
                // Deixa linhas bem escuras totalmente opacas e bordas suaves
                val outAlpha = (strength * 255f).roundToInt().coerceIn(0, 255)
                outPixels[i] = if (outAlpha > 10) Color.argb(outAlpha, lr, lg, lb) else Color.TRANSPARENT
            } else {
                outPixels[i] = Color.TRANSPARENT
            }
        }

        val outBitmap = createEmptyBitmap(w, h)
        outBitmap.setPixels(outPixels, 0, w, 0, 0, w, h)
        return outBitmap
    }

    /**
     * Ajusta uma foto importada proporcionalmente dentro do tamanho da tela.
     */
    fun fitBitmapToCanvas(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val result = createEmptyBitmap(targetWidth, targetHeight)
        val canvas = Canvas(result)
        val scale = min(
            targetWidth.toFloat() / source.width.toFloat(),
            targetHeight.toFloat() / source.height.toFloat()
        )
        val dx = (targetWidth - source.width * scale) / 2f
        val dy = (targetHeight - source.height * scale) / 2f
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)
        return result
    }

    /**
     * Compõe todas as camadas visíveis + fundo em um único Bitmap final.
     */
    fun compositeProject(
        layers: List<LayerData>,
        width: Int,
        height: Int,
        backgroundType: BackgroundType,
        backgroundColor: Int,
        forceOpaqueWhiteForJpg: Boolean = false
    ): Bitmap {
        val out = createEmptyBitmap(width, height)
        val canvas = Canvas(out)
        when {
            forceOpaqueWhiteForJpg && backgroundType == BackgroundType.TRANSPARENT -> {
                canvas.drawColor(Color.WHITE)
            }
            backgroundType == BackgroundType.WHITE -> canvas.drawColor(Color.WHITE)
            backgroundType == BackgroundType.COLOR -> canvas.drawColor(backgroundColor)
            backgroundType == BackgroundType.TRANSPARENT -> Unit
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        for (layer in layers) {
            if (!layer.visible || layer.opacity <= 0f) continue
            paint.alpha = (layer.opacity * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawBitmap(layer.bitmap, 0f, 0f, paint)
        }
        return out
    }

    fun compressBitmapToPngBytes(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }
}

/**
 * Histórico leve e seguro contra OutOfMemory:
 * guarda snapshots compactados em PNG para cada camada modificada (limite de 12 estados).
 */
data class HistoryLayerSnapshot(
    val id: String,
    val name: String,
    val visible: Boolean,
    val locked: Boolean,
    val opacity: Float,
    val pngBytes: ByteArray
)

data class HistoryState(
    val layers: List<HistoryLayerSnapshot>,
    val activeLayerId: String,
    val backgroundType: BackgroundType,
    val backgroundColor: Int
)

class CanvasHistoryManager(private val maxStates: Int = 12) {
    private val undoStack = ArrayDeque<HistoryState>()
    private val redoStack = ArrayDeque<HistoryState>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    fun pushUndo(
        layers: List<LayerData>,
        activeLayerId: String,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ) {
        val snapshot = captureState(layers, activeLayerId, backgroundType, backgroundColor)
        undoStack.addLast(snapshot)
        while (undoStack.size > maxStates) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(
        currentLayers: List<LayerData>,
        activeLayerId: String,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ): HistoryState? {
        if (undoStack.isEmpty()) return null
        val currentSnap = captureState(currentLayers, activeLayerId, backgroundType, backgroundColor)
        redoStack.addLast(currentSnap)
        while (redoStack.size > maxStates) {
            redoStack.removeFirst()
        }
        return undoStack.removeLast()
    }

    fun redo(
        currentLayers: List<LayerData>,
        activeLayerId: String,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ): HistoryState? {
        if (redoStack.isEmpty()) return null
        val currentSnap = captureState(currentLayers, activeLayerId, backgroundType, backgroundColor)
        undoStack.addLast(currentSnap)
        while (undoStack.size > maxStates) {
            undoStack.removeFirst()
        }
        return redoStack.removeLast()
    }

    private fun captureState(
        layers: List<LayerData>,
        activeLayerId: String,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ): HistoryState {
        return HistoryState(
            layers = layers.map { layer ->
                HistoryLayerSnapshot(
                    id = layer.id,
                    name = layer.name,
                    visible = layer.visible,
                    locked = layer.locked,
                    opacity = layer.opacity,
                    pngBytes = DrawingEngine.compressBitmapToPngBytes(layer.bitmap)
                )
            },
            activeLayerId = activeLayerId,
            backgroundType = backgroundType,
            backgroundColor = backgroundColor
        )
    }
}
