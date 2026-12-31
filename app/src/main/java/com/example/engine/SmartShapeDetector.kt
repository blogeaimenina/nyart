package com.example.engine

import android.graphics.Canvas
import android.graphics.PointF
import com.example.model.BrushStyle
import com.example.model.ShapeType
import com.example.model.SymmetryMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Detector de Formas Inteligentes (QuickShape):
 * Quando a usuária desenha um traço à mão livre e segura a ponta parada por ~450ms,
 * reconhece automaticamente se o traço é uma Linha reta, Círculo/Elipse ou Retângulo
 * e converte numa forma geométrica perfeita com o pincel ativo.
 */
object SmartShapeDetector {

    enum class DetectedKind(val label: String) {
        LINE("Linha perfeita"),
        CIRCLE("Círculo perfeito"),
        ELLIPSE("Elipse perfeita"),
        RECTANGLE("Retângulo perfeito")
    }

    data class DetectedShape(
        val kind: DetectedKind,
        val start: PointF,
        val end: PointF
    )

    fun analyze(points: List<PointF>): DetectedShape? {
        if (points.size < 8) return null

        var pathLen = 0f
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        for (i in points.indices) {
            val p = points[i]
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
            if (i > 0) {
                pathLen += hypot((p.x - points[i - 1].x).toDouble(), (p.y - points[i - 1].y).toDouble()).toFloat()
            }
        }
        if (pathLen < 36f) return null

        val first = points.first()
        val last = points.last()
        val chord = hypot((last.x - first.x).toDouble(), (last.y - first.y).toDouble()).toFloat()
        val boxW = max(1f, maxX - minX)
        val boxH = max(1f, maxY - minY)
        val boxDiag = hypot(boxW.toDouble(), boxH.toDouble()).toFloat()

        // 1) Verifica Linha reta: traço aberto próximo do segmento início -> fim
        if (chord > 32f && chord / pathLen > 0.84f) {
            var maxDev = 0f
            val dx = last.x - first.x
            val dy = last.y - first.y
            for (p in points) {
                val dist = abs(dy * p.x - dx * p.y + last.x * first.y - last.y * first.x) / chord
                if (dist > maxDev) maxDev = dist
            }
            if (maxDev <= max(14f, chord * 0.11f)) {
                return DetectedShape(
                    kind = DetectedKind.LINE,
                    start = PointF(first.x, first.y),
                    end = PointF(last.x, last.y)
                )
            }
        }

        // 2) Verifica forma fechada (Círculo / Elipse / Retângulo)
        val endGap = chord
        val isClosed = boxDiag > 42f && endGap < max(42f, boxDiag * 0.34f) && boxW > 18f && boxH > 18f
        if (!isClosed) return null

        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val rx = boxW * 0.5f
        val ry = boxH * 0.5f

        var ellipseErrSum = 0f
        var rectErrSum = 0f
        for (p in points) {
            // Distância normalizada à elipse inscrita na bounding box
            val nx = (p.x - cx) / rx
            val ny = (p.y - cy) / ry
            val rNorm = sqrt(nx * nx + ny * ny)
            ellipseErrSum += abs(rNorm - 1f)

            // Distância normalizada à borda mais próxima do retângulo da bounding box
            val dLeft = abs(p.x - minX) / rx
            val dRight = abs(maxX - p.x) / rx
            val dTop = abs(p.y - minY) / ry
            val dBottom = abs(maxY - p.y) / ry
            rectErrSum += min(min(dLeft, dRight), min(dTop, dBottom))
        }
        val avgEllipseErr = ellipseErrSum / points.size
        val avgRectErr = rectErrSum / points.size

        // Também mede quantos pontos chegam perto dos 4 cantos (retângulos visitam cantos; círculos não)
        val corners = arrayOf(
            PointF(minX, minY),
            PointF(maxX, minY),
            PointF(maxX, maxY),
            PointF(minX, maxY)
        )
        var cornersHit = 0
        val cornerRadius = min(rx, ry) * 0.42f
        for (c in corners) {
            val hit = points.any { hypot((it.x - c.x).toDouble(), (it.y - c.y).toDouble()).toFloat() <= cornerRadius }
            if (hit) cornersHit++
        }

        return if (avgRectErr < avgEllipseErr * 0.92f || (cornersHit >= 3 && avgRectErr < 0.24f)) {
            DetectedShape(
                kind = DetectedKind.RECTANGLE,
                start = PointF(minX, minY),
                end = PointF(maxX, maxY)
            )
        } else if (avgEllipseErr < 0.34f) {
            val aspect = boxW / boxH
            if (aspect in 0.80f..1.25f) {
                val r = (rx + ry) * 0.5f
                DetectedShape(
                    kind = DetectedKind.CIRCLE,
                    start = PointF(cx - r, cy - r),
                    end = PointF(cx + r, cy + r)
                )
            } else {
                DetectedShape(
                    kind = DetectedKind.ELLIPSE,
                    start = PointF(minX, minY),
                    end = PointF(maxX, maxY)
                )
            }
        } else {
            // Se não casou bem, prefere retângulo se razoável
            if (avgRectErr < 0.34f) {
                DetectedShape(
                    kind = DetectedKind.RECTANGLE,
                    start = PointF(minX, minY),
                    end = PointF(maxX, maxY)
                )
            } else null
        }
    }

    /**
     * Renderiza a forma inteligente detectada usando a textura do pincel atual e simetria!
     */
    fun renderDetectedShape(
        canvas: Canvas,
        shape: DetectedShape,
        brush: BrushStyle,
        color: Int,
        brushSize: Float,
        symmetry: SymmetryMode,
        canvasWidth: Int,
        canvasHeight: Int
    ) {
        val polyPoints: List<PointF> = when (shape.kind) {
            DetectedKind.LINE -> listOf(shape.start, shape.end)
            DetectedKind.RECTANGLE -> listOf(
                PointF(shape.start.x, shape.start.y),
                PointF(shape.end.x, shape.start.y),
                PointF(shape.end.x, shape.end.y),
                PointF(shape.start.x, shape.end.y),
                PointF(shape.start.x, shape.start.y)
            )
            DetectedKind.CIRCLE, DetectedKind.ELLIPSE -> {
                val cx = (shape.start.x + shape.end.x) * 0.5f
                val cy = (shape.start.y + shape.end.y) * 0.5f
                val rx = abs(shape.end.x - shape.start.x) * 0.5f
                val ry = abs(shape.end.y - shape.start.y) * 0.5f
                val steps = 64
                List(steps + 1) { i ->
                    val a = 2.0 * PI * i / steps
                    PointF(cx + (cos(a) * rx).toFloat(), cy + (sin(a) * ry).toFloat())
                }
            }
        }

        // Para pincéis lisos, usa drawShape direto se sem simetria; com pincel texturizado ou simetria, traça segmentos
        val useDirectVector = symmetry == SymmetryMode.NONE &&
            (brush == BrushStyle.DIP_PEN || brush == BrushStyle.DIGITAL_PEN)
        if (useDirectVector) {
            val shapeType = when (shape.kind) {
                DetectedKind.LINE -> ShapeType.LINE
                DetectedKind.RECTANGLE -> ShapeType.RECTANGLE
                DetectedKind.CIRCLE, DetectedKind.ELLIPSE -> ShapeType.ELLIPSE
            }
            DrawingEngine.drawShape(
                canvas = canvas,
                shapeType = shapeType,
                start = shape.start,
                end = shape.end,
                color = color,
                strokeWidth = brushSize,
                opacity = 1f,
                filled = false
            )
            return
        }

        for (i in 0 until polyPoints.lastIndex) {
            val a = polyPoints[i]
            val b = polyPoints[i + 1]
            val mid = PointF((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
            DrawingEngine.drawBrushSegmentWithSymmetry(
                canvas = canvas,
                brush = brush,
                from = a,
                control = mid,
                to = b,
                color = color,
                baseSize = brushSize,
                opacity = 1f,
                pressure = 0.85f,
                strokeSeed = 1000 + i * 31,
                symmetry = symmetry,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight
            )
        }
    }
}
