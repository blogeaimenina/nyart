package com.example.engine

import android.graphics.Bitmap
import android.graphics.BlendMode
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
import android.os.Build
import com.example.model.BackgroundType
import com.example.model.BrushStyle
import com.example.model.EraserStyle
import com.example.model.FrameStyle
import com.example.model.LayerBlendMode
import com.example.model.LayerData
import com.example.model.ShapeType
import com.example.model.SymmetryMode
import com.example.model.TextFontStyle
import com.example.model.TextStampConfig
import com.example.model.TransformDraft
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Motor de desenho ARGB_8888 otimizado para baixa latência no Redmi Pad 2.
 * Suporta 12 estilos de pincel, borracha dura/suave com opacidade, borrar/esfumar,
 * desfoque local, balde inteligente com referência à camada Linha, Alpha Lock,
 * Clipping Mask, modos de mistura, simetria/réguas, formas, texto com contorno e molduras.
 */
object DrawingEngine {

    fun createEmptyBitmap(width: Int, height: Int): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    fun createFilledBitmap(width: Int, height: Int, color: Int): Bitmap =
        createEmptyBitmap(width, height).apply { eraseColor(color) }

    // ==================== SIMETRIA / RÉGUAS ====================

    fun symmetryVariants(
        pt: PointF,
        mode: SymmetryMode,
        canvasWidth: Int,
        canvasHeight: Int
    ): List<PointF> {
        val w = canvasWidth.toFloat()
        val h = canvasHeight.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        return when (mode) {
            SymmetryMode.NONE, SymmetryMode.STRAIGHT -> listOf(pt)
            SymmetryMode.HORIZONTAL -> listOf(pt, PointF(w - pt.x, pt.y))
            SymmetryMode.VERTICAL -> listOf(pt, PointF(pt.x, h - pt.y))
            SymmetryMode.QUAD -> listOf(
                pt,
                PointF(w - pt.x, pt.y),
                PointF(pt.x, h - pt.y),
                PointF(w - pt.x, h - pt.y)
            )
            SymmetryMode.RADIAL_6 -> radialPoints(pt, cx, cy, 6)
            SymmetryMode.RADIAL_8 -> radialPoints(pt, cx, cy, 8)
        }
    }

    private fun radialPoints(pt: PointF, cx: Float, cy: Float, count: Int): List<PointF> {
        val dx = pt.x - cx
        val dy = pt.y - cy
        val r = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val baseAngle = atan2(dy.toDouble(), dx.toDouble())
        return List(count) { i ->
            val a = baseAngle + (2.0 * PI * i / count)
            PointF(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat())
        }
    }

    // ==================== PINCÉIS & BORRACHA ====================

    fun drawBrushSegmentWithSymmetry(
        canvas: Canvas,
        brush: BrushStyle,
        from: PointF,
        control: PointF,
        to: PointF,
        color: Int,
        baseSize: Float,
        opacity: Float,
        pressure: Float,
        strokeSeed: Int,
        symmetry: SymmetryMode,
        canvasWidth: Int,
        canvasHeight: Int
    ) {
        val fList = symmetryVariants(from, symmetry, canvasWidth, canvasHeight)
        val cList = symmetryVariants(control, symmetry, canvasWidth, canvasHeight)
        val tList = symmetryVariants(to, symmetry, canvasWidth, canvasHeight)
        for (i in fList.indices) {
            drawBrushSegment(canvas, brush, fList[i], cList[i], tList[i], color, baseSize, opacity, pressure, strokeSeed + i * 97)
        }
    }

    fun drawBrushSegment(
        canvas: Canvas,
        brush: BrushStyle,
        from: PointF,
        control: PointF,
        to: PointF,
        color: Int,
        baseSize: Float,
        opacity: Float,
        pressure: Float,
        strokeSeed: Int
    ) {
        val clampedPressure = pressure.coerceIn(0.22f, 1.35f)
        val effectiveSize = max(1.5f, baseSize * (0.62f + 0.52f * clampedPressure))
        val rgbColor = Color.rgb(Color.red(color), Color.green(color), Color.blue(color))
        val path = Path().apply {
            moveTo(from.x, from.y)
            quadTo(control.x, control.y, to.x, to.y)
        }

        when (brush) {
            BrushStyle.DIP_PEN -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = max(1.2f, baseSize * (0.35f + 0.85f * clampedPressure))
                    this.color = rgbColor
                    alpha = 255
                }
                canvas.drawPath(path, paint)
            }

            BrushStyle.DIGITAL_PEN -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = max(1.5f, baseSize)
                    this.color = rgbColor
                    alpha = 255
                }
                canvas.drawPath(path, paint)
            }

            BrushStyle.PENCIL -> {
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val steps = max(1, (dist / max(1.6f, effectiveSize * 0.24f)).toInt())
                val rng = Random(strokeSeed + control.x.toInt() * 31 + control.y.toInt() * 17)
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = max(1f, effectiveSize * 0.52f)
                    this.color = rgbColor
                    alpha = (165 * clampedPressure.coerceAtMost(1f)).toInt().coerceIn(55, 215)
                }
                canvas.drawPath(path, core)
                val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                }
                val radius = effectiveSize * 0.55f
                val count = max(3, (effectiveSize * 0.4f).toInt().coerceAtMost(16))
                for (i in 0..steps) {
                    val pt = evalQuad(from, control, to, i.toFloat() / steps)
                    for (g in 0 until count) {
                        val a = rng.nextFloat() * 2f * PI.toFloat()
                        val r = radius * sqrt(rng.nextFloat())
                        grain.alpha = rng.nextInt(45, 165)
                        canvas.drawCircle(pt.x + cos(a) * r, pt.y + sin(a) * r, max(0.8f, effectiveSize * 0.08f), grain)
                    }
                }
            }

            BrushStyle.SOFT_BRUSH -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = effectiveSize
                    this.color = rgbColor
                    alpha = 235
                    maskFilter = BlurMaskFilter(max(1.5f, effectiveSize * 0.45f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawPath(path, paint)
            }

            BrushStyle.OIL_BRUSH -> {
                // Múltiplas cerdas com variação sutil de luminosidade (estilo pincel a óleo)
                val bristles = 7
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = max(1.5f, effectiveSize * 0.28f)
                }
                val dx = to.x - from.x
                val dy = to.y - from.y
                val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                val nx = -dy / len
                val ny = dx / len
                val baseR = Color.red(rgbColor)
                val baseG = Color.green(rgbColor)
                val baseB = Color.blue(rgbColor)
                for (b in 0 until bristles) {
                    val offsetFrac = (b - (bristles - 1) / 2f) / (bristles / 2f)
                    val off = offsetFrac * effectiveSize * 0.42f
                    val shade = ((b % 3) - 1) * 14
                    paint.color = Color.rgb(
                        (baseR + shade).coerceIn(0, 255),
                        (baseG + shade).coerceIn(0, 255),
                        (baseB + shade).coerceIn(0, 255)
                    )
                    paint.alpha = if (b == bristles / 2) 245 else 190
                    val bp = Path().apply {
                        moveTo(from.x + nx * off, from.y + ny * off)
                        quadTo(control.x + nx * off, control.y + ny * off, to.x + nx * off, to.y + ny * off)
                    }
                    canvas.drawPath(bp, paint)
                }
            }

            BrushStyle.CHARCOAL -> {
                // Textura larga e granulada de carvão artístico
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val steps = max(1, (dist / max(2f, effectiveSize * 0.22f)).toInt())
                val rng = Random(strokeSeed + control.x.toInt() * 43 + to.y.toInt() * 19)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                }
                val rad = effectiveSize * 0.72f
                val dots = max(10, (effectiveSize * 0.85f).toInt().coerceAtMost(36))
                for (i in 0..steps) {
                    val pt = evalQuad(from, control, to, i.toFloat() / steps)
                    for (d in 0 until dots) {
                        val a = rng.nextFloat() * 2f * PI.toFloat()
                        val r = rad * sqrt(rng.nextFloat())
                        paint.alpha = rng.nextInt(35, 195)
                        val sz = max(1.1f, effectiveSize * (0.06f + rng.nextFloat() * 0.12f))
                        canvas.drawRect(pt.x + cos(a) * r, pt.y + sin(a) * r, pt.x + cos(a) * r + sz, pt.y + sin(a) * r + sz, paint)
                    }
                }
            }

            BrushStyle.CHALK -> {
                // Giz seco pastel com falhas pontilhadas
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val steps = max(1, (dist / max(2f, effectiveSize * 0.20f)).toInt())
                val rng = Random(strokeSeed + from.x.toInt() * 59 + to.y.toInt() * 37)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                }
                val half = effectiveSize * 0.58f
                val grains = max(10, (effectiveSize * 0.75f).toInt().coerceAtMost(30))
                for (i in 0..steps) {
                    val pt = evalQuad(from, control, to, i.toFloat() / steps)
                    for (g in 0 until grains) {
                        val ox = (rng.nextFloat() * 2f - 1f) * half
                        val oy = (rng.nextFloat() * 2f - 1f) * half * 0.75f
                        paint.alpha = rng.nextInt(55, 220)
                        val dotR = max(1f, effectiveSize * (0.05f + rng.nextFloat() * 0.08f))
                        canvas.drawCircle(pt.x + ox, pt.y + oy, dotR, paint)
                    }
                }
            }

            BrushStyle.MARKER -> {
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val steps = max(1, (dist / max(1f, effectiveSize * 0.14f)).toInt())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                    alpha = 255
                }
                val halfW = effectiveSize * 0.65f
                val halfH = max(2f, effectiveSize * 0.22f)
                val rect = RectF(-halfW, -halfH, halfW, halfH)
                for (i in 0..steps) {
                    val pt = evalQuad(from, control, to, i.toFloat() / steps)
                    canvas.save()
                    canvas.translate(pt.x, pt.y)
                    canvas.rotate(-38f)
                    canvas.drawRoundRect(rect, halfH * 0.6f, halfH * 0.6f, paint)
                    canvas.restore()
                }
            }

            BrushStyle.AIRBRUSH -> {
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val steps = max(1, (dist / max(2.2f, effectiveSize * 0.25f)).toInt())
                val rng = Random(strokeSeed + to.x.toInt() * 73 + to.y.toInt() * 29)
                val radius = max(7f, effectiveSize * 1.18f)
                val dots = max(8, (effectiveSize * 0.65f).toInt().coerceAtMost(36))
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                }
                for (i in 0..steps) {
                    val pt = evalQuad(from, control, to, i.toFloat() / steps)
                    for (d in 0 until dots) {
                        val rNorm = (rng.nextFloat() + rng.nextFloat()) * 0.5f
                        val r = radius * rNorm
                        val a = rng.nextFloat() * 2f * PI.toFloat()
                        val falloff = (1f - rNorm).coerceIn(0.15f, 1f)
                        dotPaint.alpha = (255f * opacity * falloff * 0.45f).toInt().coerceIn(8, 160)
                        canvas.drawCircle(pt.x + cos(a) * r, pt.y + sin(a) * r, max(0.8f, effectiveSize * 0.045f), dotPaint)
                    }
                }
            }

            BrushStyle.STAMP_HEART, BrushStyle.STAMP_STAR, BrushStyle.STAMP_FLOWER -> {
                val spacing = max(10f, effectiveSize * 1.1f)
                val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
                val count = max(1, (dist / spacing).toInt())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = rgbColor
                    alpha = 255
                }
                val r = max(4f, effectiveSize * 0.52f)
                for (i in 0..count) {
                    val pt = evalQuad(from, control, to, i.toFloat() / count)
                    drawMiniStamp(canvas, brush, pt.x, pt.y, r, paint)
                }
            }
        }
    }

    fun drawMiniStamp(canvas: Canvas, brush: BrushStyle, cx: Float, cy: Float, r: Float, paint: Paint) {
        when (brush) {
            BrushStyle.STAMP_HEART -> {
                val rect = RectF(cx - r, cy - r, cx + r, cy + r)
                val w = rect.width()
                val h = rect.height()
                val p = Path().apply {
                    moveTo(rect.left + w * 0.5f, rect.top + h * 0.28f)
                    cubicTo(rect.left + w * 0.5f, rect.top + h * 0.05f, rect.left, rect.top + h * 0.05f, rect.left, rect.top + h * 0.36f)
                    cubicTo(rect.left, rect.top + h * 0.62f, rect.left + w * 0.32f, rect.top + h * 0.78f, rect.left + w * 0.5f, rect.bottom)
                    cubicTo(rect.left + w * 0.68f, rect.top + h * 0.78f, rect.right, rect.top + h * 0.62f, rect.right, rect.top + h * 0.36f)
                    cubicTo(rect.right, rect.top + h * 0.05f, rect.left + w * 0.5f, rect.top + h * 0.05f, rect.left + w * 0.5f, rect.top + h * 0.28f)
                    close()
                }
                canvas.drawPath(p, paint)
            }
            BrushStyle.STAMP_STAR -> {
                val p = Path()
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) r else r * 0.44f
                    val a = -PI / 2.0 + i * PI / 5.0
                    val px = cx + (cos(a) * rad).toFloat()
                    val py = cy + (sin(a) * rad).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                canvas.drawPath(p, paint)
            }
            BrushStyle.STAMP_FLOWER -> {
                val petalR = r * 0.45f
                val dist = r * 0.48f
                for (i in 0 until 5) {
                    val a = -PI / 2.0 + i * 2.0 * PI / 5.0
                    canvas.drawCircle(cx + (cos(a) * dist).toFloat(), cy + (sin(a) * dist).toFloat(), petalR, paint)
                }
                val centerPaint = Paint(paint).apply { color = Color.WHITE; alpha = 220 }
                canvas.drawCircle(cx, cy, r * 0.26f, centerPaint)
            }
            else -> canvas.drawCircle(cx, cy, r, paint)
        }
    }

    fun drawEraserSegmentWithSymmetry(
        canvas: Canvas,
        eraserStyle: EraserStyle,
        from: PointF,
        control: PointF,
        to: PointF,
        baseSize: Float,
        symmetry: SymmetryMode,
        canvasWidth: Int,
        canvasHeight: Int
    ) {
        val fList = symmetryVariants(from, symmetry, canvasWidth, canvasHeight)
        val cList = symmetryVariants(control, symmetry, canvasWidth, canvasHeight)
        val tList = symmetryVariants(to, symmetry, canvasWidth, canvasHeight)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = max(2f, baseSize)
            color = Color.BLACK
            alpha = 255
            if (eraserStyle == EraserStyle.SOFT) {
                maskFilter = BlurMaskFilter(max(2f, baseSize * 0.35f), BlurMaskFilter.Blur.NORMAL)
            }
        }
        for (i in fList.indices) {
            val path = Path().apply {
                moveTo(fList[i].x, fList[i].y)
                quadTo(cList[i].x, cList[i].y, tList[i].x, tList[i].y)
            }
            canvas.drawPath(path, paint)
        }
    }

    /**
     * Ferramenta Borrar / Esfumar (Smudge): arrasta e mistura pixels da própria camada ao longo do traço.
     */
    fun smudgeSegment(
        targetBitmap: Bitmap,
        from: PointF,
        to: PointF,
        brushSize: Float,
        strength: Float,
        alphaLock: Boolean,
        selectionMask: BooleanArray?
    ) {
        val w = targetBitmap.width
        val h = targetBitmap.height
        val radius = max(3, (brushSize * 0.5f).roundToInt()).coerceAtMost(48)
        val dist = hypot((to.x - from.x).toDouble(), (to.y - from.y).toDouble()).toFloat()
        val steps = max(1, (dist / max(2f, radius * 0.35f)).toInt()).coerceAtMost(24)
        val mix = (0.28f + strength * 0.52f).coerceIn(0.15f, 0.85f)

        var prevX = from.x
        var prevY = from.y
        for (s in 1..steps) {
            val t = s.toFloat() / steps
            val cx = from.x + (to.x - from.x) * t
            val cy = from.y + (to.y - from.y) * t
            val sx0 = (prevX - radius).roundToInt().coerceIn(0, w - 1)
            val sy0 = (prevY - radius).roundToInt().coerceIn(0, h - 1)
            val dx0 = (cx - radius).roundToInt().coerceIn(0, w - 1)
            val dy0 = (cy - radius).roundToInt().coerceIn(0, h - 1)
            val bw = min(radius * 2, min(w - sx0, w - dx0))
            val bh = min(radius * 2, min(h - sy0, h - dy0))
            if (bw <= 1 || bh <= 1) {
                prevX = cx; prevY = cy; continue
            }

            val srcPatch = IntArray(bw * bh)
            val dstPatch = IntArray(bw * bh)
            targetBitmap.getPixels(srcPatch, 0, bw, sx0, sy0, bw, bh)
            targetBitmap.getPixels(dstPatch, 0, bw, dx0, dy0, bw, bh)

            val rSq = (radius * radius).toFloat()
            for (py in 0 until bh) {
                val ny = py - radius
                for (px in 0 until bw) {
                    val nx = px - radius
                    val dSq = (nx * nx + ny * ny).toFloat()
                    if (dSq > rSq) continue
                    val gx = dx0 + px
                    val gy = dy0 + py
                    if (selectionMask != null && !selectionMask[gy * w + gx]) continue
                    val idx = py * bw + px
                    val dc = dstPatch[idx]
                    val da = Color.alpha(dc)
                    if (alphaLock && da == 0) continue

                    val sc = srcPatch[idx]
                    val falloff = (1f - sqrt(dSq / rSq)) * mix
                    val inv = 1f - falloff
                    val sa = Color.alpha(sc)
                    val outA = if (alphaLock) da else (sa * falloff + da * inv).roundToInt().coerceIn(0, 255)
                    if (outA == 0) {
                        dstPatch[idx] = Color.TRANSPARENT
                    } else {
                        val rr = (Color.red(sc) * falloff + Color.red(dc) * inv).roundToInt().coerceIn(0, 255)
                        val gg = (Color.green(sc) * falloff + Color.green(dc) * inv).roundToInt().coerceIn(0, 255)
                        val bb = (Color.blue(sc) * falloff + Color.blue(dc) * inv).roundToInt().coerceIn(0, 255)
                        dstPatch[idx] = Color.argb(outA, rr, gg, bb)
                    }
                }
            }
            targetBitmap.setPixels(dstPatch, 0, bw, dx0, dy0, bw, bh)
            prevX = cx
            prevY = cy
        }
    }

    /**
     * Ferramenta Desfoque local (Blur Brush): suaviza pixels dentro do raio do pincel.
     */
    fun blurBrushPoint(
        targetBitmap: Bitmap,
        pt: PointF,
        brushSize: Float,
        strength: Float,
        alphaLock: Boolean,
        selectionMask: BooleanArray?
    ) {
        val w = targetBitmap.width
        val h = targetBitmap.height
        val radius = max(4, (brushSize * 0.5f).roundToInt()).coerceAtMost(42)
        val x0 = (pt.x - radius).roundToInt().coerceIn(1, w - 2)
        val y0 = (pt.y - radius).roundToInt().coerceIn(1, h - 2)
        val x1 = (pt.x + radius).roundToInt().coerceIn(1, w - 2)
        val y1 = (pt.y + radius).roundToInt().coerceIn(1, h - 2)
        val bw = x1 - x0 + 1
        val bh = y1 - y0 + 1
        if (bw < 3 || bh < 3) return

        val src = IntArray(bw * bh)
        val dst = IntArray(bw * bh)
        targetBitmap.getPixels(src, 0, bw, x0, y0, bw, bh)
        System.arraycopy(src, 0, dst, 0, src.size)

        val mix = (0.3f + strength * 0.6f).coerceIn(0.2f, 0.9f)
        val rSq = (radius * radius).toFloat()

        for (py in 1 until bh - 1) {
            for (px in 1 until bw - 1) {
                val gx = x0 + px
                val gy = y0 + py
                val dx = gx - pt.x
                val dy = gy - pt.y
                if (dx * dx + dy * dy > rSq) continue
                if (selectionMask != null && !selectionMask[gy * w + gx]) continue

                val idx = py * bw + px
                val center = src[idx]
                val origA = Color.alpha(center)
                if (alphaLock && origA == 0) continue

                var sa = 0; var sr = 0; var sg = 0; var sb = 0
                for (ky in -1..1) {
                    val row = (py + ky) * bw
                    for (kx in -1..1) {
                        val c = src[row + px + kx]
                        val a = Color.alpha(c)
                        sa += a
                        sr += Color.red(c) * a
                        sg += Color.green(c) * a
                        sb += Color.blue(c) * a
                    }
                }
                val avgA = sa / 9
                val outA = if (alphaLock) origA else (avgA * mix + origA * (1f - mix)).roundToInt().coerceIn(0, 255)
                if (sa == 0 || outA == 0) {
                    dst[idx] = if (alphaLock) center else Color.TRANSPARENT
                } else {
                    val avgR = sr / sa
                    val avgG = sg / sa
                    val avgB = sb / sa
                    val rr = (avgR * mix + Color.red(center) * (1f - mix)).roundToInt().coerceIn(0, 255)
                    val gg = (avgG * mix + Color.green(center) * (1f - mix)).roundToInt().coerceIn(0, 255)
                    val bb = (avgB * mix + Color.blue(center) * (1f - mix)).roundToInt().coerceIn(0, 255)
                    dst[idx] = Color.argb(outA, rr, gg, bb)
                }
            }
        }
        targetBitmap.setPixels(dst, 0, bw, x0, y0, bw, bh)
    }

    /**
     * Comita um traço de overlay para a camada ativa respeitando Opacidade, Alpha Lock,
     * Máscara de Seleção (Varinha/Laço) e modo Borracha (DST_OUT com opacidade!).
     */
    fun commitOverlayToLayer(
        layerBitmap: Bitmap,
        overlayBitmap: Bitmap,
        opacity: Float,
        alphaLock: Boolean,
        selectionMask: BooleanArray?,
        isEraser: Boolean
    ) {
        val w = layerBitmap.width
        val h = layerBitmap.height
        val effectiveAlpha = (opacity * 255f).roundToInt().coerceIn(1, 255)

        if (selectionMask == null) {
            val canvas = Canvas(layerBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = effectiveAlpha
                when {
                    isEraser -> xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                    alphaLock -> xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
            }
            canvas.drawBitmap(overlayBitmap, 0f, 0f, paint)
            return
        }

        // Quando há seleção ativa (Varinha/Laço), aplica pixel a pixel somente dentro da máscara
        val dstPixels = IntArray(w * h)
        val ovPixels = IntArray(w * h)
        layerBitmap.getPixels(dstPixels, 0, w, 0, 0, w, h)
        overlayBitmap.getPixels(ovPixels, 0, w, 0, 0, w, h)

        for (i in dstPixels.indices) {
            if (!selectionMask[i]) continue
            val oc = ovPixels[i]
            val oaRaw = Color.alpha(oc)
            if (oaRaw == 0) continue
            val oa = (oaRaw * opacity).coerceIn(0f, 255f) / 255f
            val dc = dstPixels[i]
            val da = Color.alpha(dc) / 255f

            if (isEraser) {
                val outA = (da * (1f - oa)).coerceIn(0f, 1f)
                dstPixels[i] = if (outA < 0.004f) Color.TRANSPARENT else Color.argb(
                    (outA * 255f).roundToInt(),
                    Color.red(dc),
                    Color.green(dc),
                    Color.blue(dc)
                )
            } else {
                if (alphaLock && da <= 0.004f) continue
                val outA = if (alphaLock) da else (oa + da * (1f - oa)).coerceIn(0f, 1f)
                if (outA <= 0.004f) continue
                val rr = if (alphaLock) {
                    Color.red(oc) * oa + Color.red(dc) * (1f - oa)
                } else {
                    (Color.red(oc) * oa + Color.red(dc) * da * (1f - oa)) / outA
                }
                val gg = if (alphaLock) {
                    Color.green(oc) * oa + Color.green(dc) * (1f - oa)
                } else {
                    (Color.green(oc) * oa + Color.green(dc) * da * (1f - oa)) / outA
                }
                val bb = if (alphaLock) {
                    Color.blue(oc) * oa + Color.blue(dc) * (1f - oa)
                } else {
                    (Color.blue(oc) * oa + Color.blue(dc) * da * (1f - oa)) / outA
                }
                dstPixels[i] = Color.argb(
                    (outA * 255f).roundToInt().coerceIn(0, 255),
                    rr.roundToInt().coerceIn(0, 255),
                    gg.roundToInt().coerceIn(0, 255),
                    bb.roundToInt().coerceIn(0, 255)
                )
            }
        }
        layerBitmap.setPixels(dstPixels, 0, w, 0, 0, w, h)
    }

    private fun evalQuad(p0: PointF, p1: PointF, p2: PointF, t: Float): PointF {
        val inv = 1f - t
        return PointF(
            inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x,
            inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
        )
    }

    // ==================== BALDE INTELIGENTE (REFERÊNCIA À CAMADA LINHA) ====================

    /**
     * Balde inteligente: lê limites da camada de referência (ex: camada "Linha" + camada ativa,
     * ou todas as camadas visíveis) e preenche na camada ativa, com expansão de 1px para
     * fechar bordas suaves da lineart sem halo branco, respeitando opacidade, Alpha Lock e seleção!
     */
    fun floodFillSmart(
        targetBitmap: Bitmap,
        referenceBitmap: Bitmap,
        startX: Int,
        startY: Int,
        fillColor: Int,
        opacity: Float = 1f,
        tolerance: Int = 34,
        expandGapPx: Boolean = true,
        alphaLock: Boolean = false,
        selectionMask: BooleanArray? = null
    ): Boolean {
        val w = targetBitmap.width
        val h = targetBitmap.height
        if (startX !in 0 until w || startY !in 0 until h) return false
        if (selectionMask != null && !selectionMask[startY * w + startX]) return false

        val refPixels = IntArray(w * h)
        referenceBitmap.getPixels(refPixels, 0, w, 0, 0, w, h)
        val dstPixels = IntArray(w * h)
        targetBitmap.getPixels(dstPixels, 0, w, 0, 0, w, h)

        val seedColor = refPixels[startY * w + startX]
        val sA = Color.alpha(seedColor)
        val sR = Color.red(seedColor)
        val sG = Color.green(seedColor)
        val sB = Color.blue(seedColor)

        fun matchesRef(idx: Int): Boolean {
            if (selectionMask != null && !selectionMask[idx]) return false
            val c = refPixels[idx]
            if (c == seedColor) return true
            val cA = Color.alpha(c)
            if (sA < 18 && cA < 18) return true
            return abs(cA - sA) <= tolerance &&
                abs(Color.red(c) - sR) <= tolerance &&
                abs(Color.green(c) - sG) <= tolerance &&
                abs(Color.blue(c) - sB) <= tolerance
        }

        val filled = BooleanArray(w * h)
        val stackX = IntArray(w * h)
        val stackY = IntArray(w * h)
        var top = 0
        stackX[top] = startX
        stackY[top] = startY
        top++
        var anyFilled = false

        while (top > 0) {
            top--
            val sx = stackX[top]
            val sy = stackY[top]
            val row = sy * w
            if (filled[row + sx] || !matchesRef(row + sx)) continue

            var left = sx
            while (left > 0 && !filled[row + left - 1] && matchesRef(row + left - 1)) left--
            var right = sx
            while (right < w - 1 && !filled[row + right + 1] && matchesRef(row + right + 1)) right++

            var spanUp = false
            var spanDown = false
            for (x in left..right) {
                val idx = row + x
                filled[idx] = true
                anyFilled = true
                if (sy > 0) {
                    val up = !filled[idx - w] && matchesRef(idx - w)
                    if (!spanUp && up) {
                        stackX[top] = x; stackY[top] = sy - 1; top++; spanUp = true
                    } else if (spanUp && !up) spanUp = false
                }
                if (sy < h - 1) {
                    val dn = !filled[idx + w] && matchesRef(idx + w)
                    if (!spanDown && dn) {
                        stackX[top] = x; stackY[top] = sy + 1; top++; spanDown = true
                    } else if (spanDown && !dn) spanDown = false
                }
            }
        }
        if (!anyFilled) return false

        // Expansão de 1px sob as bordas anti-aliased da linha (evita borda branca!)
        val finalMask = if (expandGapPx && referenceBitmap !== targetBitmap) {
            val exp = filled.copyOf()
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    if (!filled[idx] && (filled[idx - 1] || filled[idx + 1] || filled[idx - w] || filled[idx + w])) {
                        if (selectionMask == null || selectionMask[idx]) {
                            exp[idx] = true
                        }
                    }
                }
            }
            exp
        } else filled

        val fR = Color.red(fillColor)
        val fG = Color.green(fillColor)
        val fB = Color.blue(fillColor)
        val fA = opacity.coerceIn(0.01f, 1f)

        for (i in dstPixels.indices) {
            if (!finalMask[i]) continue
            val dc = dstPixels[i]
            val dA = Color.alpha(dc) / 255f
            if (alphaLock && dA <= 0.004f) continue

            if (fA >= 0.995f && !alphaLock) {
                dstPixels[i] = Color.argb(255, fR, fG, fB)
            } else {
                val outA = if (alphaLock) dA else (fA + dA * (1f - fA)).coerceIn(0f, 1f)
                if (outA <= 0.004f) continue
                val rr = if (alphaLock) fR * fA + Color.red(dc) * (1f - fA) else (fR * fA + Color.red(dc) * dA * (1f - fA)) / outA
                val gg = if (alphaLock) fG * fA + Color.green(dc) * (1f - fA) else (fG * fA + Color.green(dc) * dA * (1f - fA)) / outA
                val bb = if (alphaLock) fB * fA + Color.blue(dc) * (1f - fA) else (fB * fA + Color.blue(dc) * dA * (1f - fA)) / outA
                dstPixels[i] = Color.argb((outA * 255f).roundToInt().coerceIn(0, 255), rr.roundToInt(), gg.roundToInt(), bb.roundToInt())
            }
        }
        targetBitmap.setPixels(dstPixels, 0, w, 0, 0, w, h)
        return true
    }

    // ==================== CONTA-GOTAS ====================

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
        val single = createEmptyBitmap(1, 1)
        val full = compositeProject(layers, width, height, backgroundType, backgroundColor)
        val c = full.getPixel(px, py)
        full.recycle()
        single.recycle()
        return if (Color.alpha(c) < 10) Color.WHITE else Color.rgb(Color.red(c), Color.green(c), Color.blue(c))
    }

    // ==================== FORMAS, TEXTO COM CONTORNO, ADESIVOS E MOLDURAS ====================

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
            style = if (filled && shapeType != ShapeType.LINE && shapeType != ShapeType.ARROW) Paint.Style.FILL else Paint.Style.STROKE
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
            ShapeType.RECTANGLE -> canvas.drawRoundRect(rect, strokeWidth * 0.35f, strokeWidth * 0.35f, paint)
            ShapeType.ELLIPSE -> canvas.drawOval(rect, paint)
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
                    val a = (-PI / 2.0) + (i * PI / 5.0)
                    val rx = if (i % 2 == 0) outerRx else innerRx
                    val ry = if (i % 2 == 0) outerRy else innerRy
                    val px = cx + (cos(a) * rx).toFloat()
                    val py = cy + (sin(a) * ry).toFloat()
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
                    cubicTo(left + w * 0.5f, top + h * 0.05f, left, top + h * 0.05f, left, top + h * 0.36f)
                    cubicTo(left, top + h * 0.62f, left + w * 0.32f, top + h * 0.78f, left + w * 0.5f, bottom)
                    cubicTo(left + w * 0.68f, top + h * 0.78f, right, top + h * 0.62f, right, top + h * 0.36f)
                    cubicTo(right, top + h * 0.05f, left + w * 0.5f, top + h * 0.05f, left + w * 0.5f, top + h * 0.28f)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            ShapeType.ARROW -> {
                canvas.drawLine(start.x, start.y, end.x, end.y, paint)
                val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                val headLen = max(strokeWidth * 3f, hypot((end.x - start.x).toDouble(), (end.y - start.y).toDouble()).toFloat() * 0.22f)
                val a1 = angle - PI * 0.80
                val a2 = angle + PI * 0.80
                val head = Path().apply {
                    moveTo(end.x + (cos(a1) * headLen).toFloat(), end.y + (sin(a1) * headLen).toFloat())
                    lineTo(end.x, end.y)
                    lineTo(end.x + (cos(a2) * headLen).toFloat(), end.y + (sin(a2) * headLen).toFloat())
                }
                if (filled) {
                    head.close()
                    paint.style = Paint.Style.FILL_AND_STROKE
                }
                canvas.drawPath(head, paint)
            }
        }
    }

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
            TextFontStyle.SANS_THIN -> Typeface.create("sans-serif-light", styleBits)
        }
        val typeface = Typeface.create(baseFamily, styleBits)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.rgb(Color.red(color), Color.green(color), Color.blue(color))
            alpha = (opacity * 255f).roundToInt().coerceIn(1, 255)
            textSize = config.sizeSp
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val lines = config.text.split("\n")
        val lineHeight = fillPaint.fontSpacing
        val startY = y - ((lines.size - 1) * lineHeight) / 2f + (fillPaint.textSize * 0.35f)

        if (config.outlineEnabled && config.outlineWidth > 0.5f) {
            val strokePaint = Paint(fillPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = config.outlineWidth * 2f
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                this.color = Color.rgb(Color.red(config.outlineColor), Color.green(config.outlineColor), Color.blue(config.outlineColor))
                alpha = (opacity * 255f).roundToInt().coerceIn(1, 255)
            }
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, x, startY + idx * lineHeight, strokePaint)
            }
        }
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, x, startY + idx * lineHeight, fillPaint)
        }
    }

    fun drawStickerStamp(canvas: Canvas, emoji: String, x: Float, y: Float, sizePx: Float, opacity: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePx
            alpha = (opacity * 255f).roundToInt().coerceIn(1, 255)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(emoji, x, y + sizePx * 0.35f, paint)
    }

    /**
     * Ferramenta Moldura / Quadros (estilo quadrinhos / moldura fofa do ibisPaint).
     */
    fun drawFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        style: FrameStyle,
        color: Int,
        strokeWidth: Float,
        marginPx: Float,
        opacity: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.rgb(Color.red(color), Color.green(color), Color.blue(color))
            alpha = (opacity * 255f).roundToInt().coerceIn(1, 255)
            this.style = Paint.Style.STROKE
            this.strokeWidth = max(2f, strokeWidth)
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        val m = marginPx.coerceIn(8f, min(width, height) * 0.25f)
        val outer = RectF(m, m, width - m, height - m)
        val gutter = max(strokeWidth * 2.2f, min(width, height) * 0.025f)

        when (style) {
            FrameStyle.SIMPLE_BORDER -> canvas.drawRect(outer, paint)
            FrameStyle.ROUNDED_CUTE -> {
                val r = min(width, height) * 0.055f
                canvas.drawRoundRect(outer, r, r, paint)
                val inner = RectF(outer.left + strokeWidth * 1.8f, outer.top + strokeWidth * 1.8f, outer.right - strokeWidth * 1.8f, outer.bottom - strokeWidth * 1.8f)
                paint.strokeWidth = max(1.5f, strokeWidth * 0.45f)
                canvas.drawRoundRect(inner, r * 0.8f, r * 0.8f, paint)
            }
            FrameStyle.COMIC_2H -> {
                val midX = outer.centerX()
                canvas.drawRect(RectF(outer.left, outer.top, midX - gutter / 2f, outer.bottom), paint)
                canvas.drawRect(RectF(midX + gutter / 2f, outer.top, outer.right, outer.bottom), paint)
            }
            FrameStyle.COMIC_2X2 -> {
                val midX = outer.centerX()
                val midY = outer.centerY()
                canvas.drawRect(RectF(outer.left, outer.top, midX - gutter / 2f, midY - gutter / 2f), paint)
                canvas.drawRect(RectF(midX + gutter / 2f, outer.top, outer.right, midY - gutter / 2f), paint)
                canvas.drawRect(RectF(outer.left, midY + gutter / 2f, midX - gutter / 2f, outer.bottom), paint)
                canvas.drawRect(RectF(midX + gutter / 2f, midY + gutter / 2f, outer.right, outer.bottom), paint)
            }
            FrameStyle.COMIC_3V -> {
                val third = (outer.height() - gutter * 2f) / 3f
                for (i in 0 until 3) {
                    val t = outer.top + i * (third + gutter)
                    canvas.drawRect(RectF(outer.left, t, outer.right, t + third), paint)
                }
            }
        }
    }

    // ==================== TRANSFORMAÇÕES DE CAMADA E TELA ====================

    fun flipBitmap(source: Bitmap, horizontal: Boolean): Bitmap {
        val matrix = Matrix().apply {
            if (horizontal) postScale(-1f, 1f, source.width / 2f, source.height / 2f)
            else postScale(1f, -1f, source.width / 2f, source.height / 2f)
        }
        val out = createEmptyBitmap(source.width, source.height)
        Canvas(out).drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    fun transformBitmap(source: Bitmap, draft: TransformDraft): Bitmap {
        val out = createEmptyBitmap(source.width, source.height)
        val cx = source.width / 2f
        val cy = source.height / 2f
        val matrix = Matrix().apply {
            postTranslate(-cx, -cy)
            postScale(draft.scale, draft.scale)
            postRotate(draft.rotationDeg)
            postTranslate(cx + draft.offsetX, cy + draft.offsetY)
        }
        Canvas(out).drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    fun resizeCanvasBitmap(source: Bitmap, newWidth: Int, newHeight: Int, scaleContent: Boolean): Bitmap {
        val out = createEmptyBitmap(newWidth, newHeight)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (scaleContent) {
            val dst = RectF(0f, 0f, newWidth.toFloat(), newHeight.toFloat())
            canvas.drawBitmap(source, null, dst, paint)
        } else {
            val dx = (newWidth - source.width) / 2f
            val dy = (newHeight - source.height) / 2f
            canvas.drawBitmap(source, dx, dy, paint)
        }
        return out
    }

    fun rotateBitmap90(source: Bitmap, clockwise: Boolean): Bitmap {
        val matrix = Matrix().apply { postRotate(if (clockwise) 90f else -90f) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            .copy(Bitmap.Config.ARGB_8888, true)
    }

    fun fitBitmapToCanvas(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val result = createEmptyBitmap(targetWidth, targetHeight)
        val canvas = Canvas(result)
        val scale = min(targetWidth.toFloat() / source.width.toFloat(), targetHeight.toFloat() / source.height.toFloat())
        val dx = (targetWidth - source.width * scale) / 2f
        val dy = (targetHeight - source.height * scale) / 2f
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return result
    }

    // ==================== COMPOSITOR COM CLIPPING & MODOS DE MISTURA ====================

    fun applyLayerBlendMode(paint: Paint, mode: LayerBlendMode) {
        paint.xfermode = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            paint.blendMode = when (mode) {
                LayerBlendMode.NORMAL -> BlendMode.SRC_OVER
                LayerBlendMode.MULTIPLY -> BlendMode.MULTIPLY
                LayerBlendMode.SCREEN -> BlendMode.SCREEN
                LayerBlendMode.OVERLAY -> BlendMode.OVERLAY
                LayerBlendMode.DARKEN -> BlendMode.DARKEN
                LayerBlendMode.LIGHTEN -> BlendMode.LIGHTEN
            }
        } else {
            val pd = when (mode) {
                LayerBlendMode.NORMAL -> null
                LayerBlendMode.MULTIPLY -> PorterDuff.Mode.MULTIPLY
                LayerBlendMode.SCREEN -> PorterDuff.Mode.SCREEN
                LayerBlendMode.OVERLAY -> PorterDuff.Mode.OVERLAY
                LayerBlendMode.DARKEN -> PorterDuff.Mode.DARKEN
                LayerBlendMode.LIGHTEN -> PorterDuff.Mode.LIGHTEN
            }
            paint.xfermode = pd?.let { PorterDuffXfermode(it) }
        }
    }

    /**
     * Desenha uma lista de camadas respeitando visibilidade, opacidade, modos de mistura
     * e grupos de Clipping (Máscara de Recorte sobre a camada base imediatamente abaixo).
     */
    fun drawLayersWithClipping(
        canvas: Canvas,
        layers: List<LayerData>,
        width: Int,
        height: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        var i = 0
        while (i < layers.size) {
            val base = layers[i]
            // Verifica se existem camadas com clipping=true logo acima desta base
            var clipEnd = i + 1
            while (clipEnd < layers.size && layers[clipEnd].clipping) {
                clipEnd++
            }
            val hasClippedChildren = clipEnd > i + 1

            if (!base.visible || base.opacity <= 0f || base.bitmap.isRecycled) {
                // Se a base está oculta, suas camadas recortadas também não aparecem
                i = clipEnd
                continue
            }

            if (!hasClippedChildren) {
                applyLayerBlendMode(paint, base.blendMode)
                paint.alpha = (base.opacity * 255f).roundToInt().coerceIn(0, 255)
                canvas.drawBitmap(base.bitmap, 0f, 0f, paint)
            } else {
                // Compõe base + filhos recortados num saveLayer isolado e recorta pelo alpha da base!
                val groupSave = canvas.saveLayer(bounds, null)
                paint.xfermode = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) paint.blendMode = BlendMode.SRC_OVER
                paint.alpha = (base.opacity * 255f).roundToInt().coerceIn(0, 255)
                canvas.drawBitmap(base.bitmap, 0f, 0f, paint)

                for (cIdx in (i + 1) until clipEnd) {
                    val child = layers[cIdx]
                    if (!child.visible || child.opacity <= 0f || child.bitmap.isRecycled) continue
                    val childSave = canvas.saveLayer(bounds, null)
                    applyLayerBlendMode(paint, child.blendMode)
                    paint.alpha = (child.opacity * 255f).roundToInt().coerceIn(0, 255)
                    canvas.drawBitmap(child.bitmap, 0f, 0f, paint)
                    // Mantém apenas onde a camada base tem pixels
                    canvas.drawBitmap(base.bitmap, 0f, 0f, maskPaint)
                    canvas.restoreToCount(childSave)
                }
                canvas.restoreToCount(groupSave)
            }
            i = clipEnd
        }
    }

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
            forceOpaqueWhiteForJpg && backgroundType == BackgroundType.TRANSPARENT -> canvas.drawColor(Color.WHITE)
            backgroundType == BackgroundType.WHITE -> canvas.drawColor(Color.WHITE)
            backgroundType == BackgroundType.COLOR -> canvas.drawColor(backgroundColor)
            backgroundType == BackgroundType.TRANSPARENT -> Unit
        }
        drawLayersWithClipping(canvas, layers, width, height)
        return out
    }

    fun compressBitmapToPngBytes(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }
}

/**
 * Histórico leve e seguro contra OutOfMemory (até 16 estados compactados em PNG).
 */
data class HistoryLayerSnapshot(
    val id: String,
    val name: String,
    val visible: Boolean,
    val locked: Boolean,
    val alphaLock: Boolean,
    val clipping: Boolean,
    val blendMode: LayerBlendMode,
    val opacity: Float,
    val pngBytes: ByteArray
)

data class HistoryState(
    val layers: List<HistoryLayerSnapshot>,
    val activeLayerId: String,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val backgroundType: BackgroundType,
    val backgroundColor: Int
)

class CanvasHistoryManager(private val maxStates: Int = 16) {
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
        canvasWidth: Int,
        canvasHeight: Int,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ) {
        val snap = captureState(layers, activeLayerId, canvasWidth, canvasHeight, backgroundType, backgroundColor)
        undoStack.addLast(snap)
        while (undoStack.size > maxStates) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(
        currentLayers: List<LayerData>,
        activeLayerId: String,
        canvasWidth: Int,
        canvasHeight: Int,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ): HistoryState? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(captureState(currentLayers, activeLayerId, canvasWidth, canvasHeight, backgroundType, backgroundColor))
        while (redoStack.size > maxStates) redoStack.removeFirst()
        return undoStack.removeLast()
    }

    fun redo(
        currentLayers: List<LayerData>,
        activeLayerId: String,
        canvasWidth: Int,
        canvasHeight: Int,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ): HistoryState? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(captureState(currentLayers, activeLayerId, canvasWidth, canvasHeight, backgroundType, backgroundColor))
        while (undoStack.size > maxStates) undoStack.removeFirst()
        return redoStack.removeLast()
    }

    private fun captureState(
        layers: List<LayerData>,
        activeLayerId: String,
        canvasWidth: Int,
        canvasHeight: Int,
        backgroundType: BackgroundType,
        backgroundColor: Int
    ): HistoryState = HistoryState(
        layers = layers.map { layer ->
            HistoryLayerSnapshot(
                id = layer.id,
                name = layer.name,
                visible = layer.visible,
                locked = layer.locked,
                alphaLock = layer.alphaLock,
                clipping = layer.clipping,
                blendMode = layer.blendMode,
                opacity = layer.opacity,
                pngBytes = DrawingEngine.compressBitmapToPngBytes(layer.bitmap)
            )
        },
        activeLayerId = activeLayerId,
        canvasWidth = canvasWidth,
        canvasHeight = canvasHeight,
        backgroundType = backgroundType,
        backgroundColor = backgroundColor
    )
}
