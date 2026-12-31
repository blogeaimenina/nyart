package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.DrawingEngine
import com.example.model.AppSettings
import com.example.model.BackgroundType
import com.example.model.LayerData
import com.example.model.ShapeType
import com.example.model.ToolType
import com.example.viewmodel.EditorUiState
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Composable que hospeda o motor visual de pintura de alta taxa de quadros.
 */
@Composable
fun NyartDrawingSurface(
    editorState: EditorUiState,
    settings: AppSettings,
    isDarkTheme: Boolean,
    onPushUndo: () -> Unit,
    onStrokeCommitted: () -> Unit,
    onZoomPanChanged: (scale: Float, panX: Float, panY: Float) -> Unit,
    onBucketTap: (Float, Float) -> Unit,
    onEyedropperTap: (Float, Float) -> Unit,
    onShapeCommitted: (PointF, PointF) -> Unit,
    onTextTap: (Float, Float) -> Unit,
    onStickerTap: (Float, Float) -> Unit,
    onLayerBlocked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier
            .fillMaxSize()
            .testTag("drawing_canvas"),
        factory = { ctx ->
            NyartCanvasView(ctx)
        },
        update = { view ->
            view.syncState(
                state = editorState,
                settings = settings,
                isDarkTheme = isDarkTheme,
                onPushUndo = onPushUndo,
                onStrokeCommitted = onStrokeCommitted,
                onZoomPanChanged = onZoomPanChanged,
                onBucketTap = onBucketTap,
                onEyedropperTap = onEyedropperTap,
                onShapeCommitted = onShapeCommitted,
                onTextTap = onTextTap,
                onStickerTap = onStickerTap,
                onLayerBlocked = onLayerBlocked
            )
        }
    )
}

/**
 * View nativa otimizada para pintura com curvas quadráticas suaves,
 * camada temporária de traço (para marcador/pincel translúcido sem emendas),
 * zoom/pan com 2 dedos, trava de zoom e rejeição de palma para caneta genérica.
 */
private class NyartCanvasView(context: Context) : View(context) {

    private var state: EditorUiState = EditorUiState()
    private var settings: AppSettings = AppSettings()
    private var isDarkTheme: Boolean = false

    private var onPushUndo: () -> Unit = {}
    private var onStrokeCommitted: () -> Unit = {}
    private var onZoomPanChanged: (Float, Float, Float) -> Unit = { _, _, _ -> }
    private var onBucketTap: (Float, Float) -> Unit = { _, _ -> }
    private var onEyedropperTap: (Float, Float) -> Unit = { _, _ -> }
    private var onShapeCommitted: (PointF, PointF) -> Unit = { _, _ -> }
    private var onTextTap: (Float, Float) -> Unit = { _, _ -> }
    private var onStickerTap: (Float, Float) -> Unit = { _, _ -> }
    private var onLayerBlocked: (String) -> Unit = {}

    // Buffer temporário para traço translúcido/suave sem sobreposição escura nos pontos
    private var strokeOverlayBitmap: Bitmap? = null
    private var strokeOverlayCanvas: Canvas? = null
    private var useStrokeOverlay: Boolean = false

    // Estado da interação de traço
    private var activeStrokePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var isDrawingStroke: Boolean = false
    private var isDraggingShape: Boolean = false
    private var shapeStartCanvas: PointF? = null
    private var shapeEndCanvas: PointF? = null
    private var lastRawPoint: PointF? = null
    private var lastMidPoint: PointF? = null
    private var strokeSeed: Int = 0
    private var activeToolForStroke: ToolType = ToolType.PEN

    // Estado do gesto de 2 dedos (pinça + arrastar)
    private var isTwoFingerGesturing: Boolean = false
    private var prevSpan: Float = 0f
    private var prevMidX: Float = 0f
    private var prevMidY: Float = 0f
    private var localZoom: Float = 1f
    private var localPanX: Float = 0f
    private var localPanY: Float = 0f

    // Transformação tela <-> canvas
    private val displayMatrix = Matrix()
    private val inverseMatrix = Matrix()

    // Paints reutilizáveis
    private val bgWorkspacePaint = Paint()
    private val sheetShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x2A000000
    }
    private val sheetBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val solidBgPaint = Paint()
    private val checkerLightPaint = Paint().apply { color = 0xFFFFFFFF.toInt() }
    private val checkerDarkPaint = Paint().apply { color = 0xFFE6DFE8.toInt() }
    private val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun syncState(
        state: EditorUiState,
        settings: AppSettings,
        isDarkTheme: Boolean,
        onPushUndo: () -> Unit,
        onStrokeCommitted: () -> Unit,
        onZoomPanChanged: (Float, Float, Float) -> Unit,
        onBucketTap: (Float, Float) -> Unit,
        onEyedropperTap: (Float, Float) -> Unit,
        onShapeCommitted: (PointF, PointF) -> Unit,
        onTextTap: (Float, Float) -> Unit,
        onStickerTap: (Float, Float) -> Unit,
        onLayerBlocked: (String) -> Unit
    ) {
        val sizeChanged = this.state.canvasWidth != state.canvasWidth || this.state.canvasHeight != state.canvasHeight
        this.state = state
        this.settings = settings
        this.isDarkTheme = isDarkTheme
        this.onPushUndo = onPushUndo
        this.onStrokeCommitted = onStrokeCommitted
        this.onZoomPanChanged = onZoomPanChanged
        this.onBucketTap = onBucketTap
        this.onEyedropperTap = onEyedropperTap
        this.onShapeCommitted = onShapeCommitted
        this.onTextTap = onTextTap
        this.onStickerTap = onStickerTap
        this.onLayerBlocked = onLayerBlocked

        if (!isTwoFingerGesturing) {
            localZoom = state.zoomScale
            localPanX = state.panOffsetX
            localPanY = state.panOffsetY
        }
        if (sizeChanged) {
            strokeOverlayBitmap?.recycle()
            strokeOverlayBitmap = null
            strokeOverlayCanvas = null
        }
        invalidate()
    }

    private fun ensureStrokeOverlay(): Canvas? {
        val w = state.canvasWidth
        val h = state.canvasHeight
        if (w <= 0 || h <= 0) return null
        val existing = strokeOverlayBitmap
        if (existing == null || existing.isRecycled || existing.width != w || existing.height != h) {
            strokeOverlayBitmap = DrawingEngine.createEmptyBitmap(w, h)
            strokeOverlayCanvas = Canvas(strokeOverlayBitmap!!)
        }
        return strokeOverlayCanvas
    }

    private fun computeDisplayMatrix() {
        val vw = width.toFloat().coerceAtLeast(1f)
        val vh = height.toFloat().coerceAtLeast(1f)
        val cw = state.canvasWidth.toFloat().coerceAtLeast(1f)
        val ch = state.canvasHeight.toFloat().coerceAtLeast(1f)

        val padding = 28f * resources.displayMetrics.density
        val availW = max(64f, vw - padding * 2f)
        val availH = max(64f, vh - padding * 2f)
        val fitScale = min(availW / cw, availH / ch)
        val totalScale = fitScale * localZoom

        val scaledW = cw * totalScale
        val scaledH = ch * totalScale
        val left = (vw - scaledW) / 2f + localPanX
        val top = (vh - scaledH) / 2f + localPanY

        displayMatrix.reset()
        displayMatrix.postScale(totalScale, totalScale)
        displayMatrix.postTranslate(left, top)
        displayMatrix.invert(inverseMatrix)
    }

    private fun screenToCanvas(sx: Float, sy: Float): PointF {
        computeDisplayMatrix()
        val pts = floatArrayOf(sx, sy)
        inverseMatrix.mapPoints(pts)
        return PointF(pts[0], pts[1])
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bgWorkspacePaint.color = if (isDarkTheme) 0xFF120D18.toInt() else 0xFFEEE3EE.toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgWorkspacePaint)

        if (state.canvasWidth <= 0 || state.canvasHeight <= 0) return
        computeDisplayMatrix()

        val sheetRect = RectF(0f, 0f, state.canvasWidth.toFloat(), state.canvasHeight.toFloat())
        val mappedRect = RectF()
        displayMatrix.mapRect(mappedRect, sheetRect)

        // Sombra suave sob a folha de desenho
        val shadowOffset = 4f * resources.displayMetrics.density
        canvas.drawRoundRect(
            mappedRect.left + shadowOffset,
            mappedRect.top + shadowOffset,
            mappedRect.right + shadowOffset,
            mappedRect.bottom + shadowOffset,
            8f,
            8f,
            sheetShadowPaint
        )

        // Recorta na área do papel para renderizar fundo + camadas
        canvas.save()
        canvas.clipRect(mappedRect)

        when (state.backgroundType) {
            BackgroundType.WHITE -> {
                solidBgPaint.color = Color.WHITE
                canvas.drawRect(mappedRect, solidBgPaint)
            }
            BackgroundType.COLOR -> {
                solidBgPaint.color = state.backgroundColor
                canvas.drawRect(mappedRect, solidBgPaint)
            }
            BackgroundType.TRANSPARENT -> {
                drawCheckerboard(canvas, mappedRect)
            }
        }

        // Desenha todas as camadas visíveis em ordem
        canvas.save()
        canvas.concat(displayMatrix)
        val activeId = state.activeLayerId
        for (layer in state.layers) {
            if (!layer.visible || layer.opacity <= 0f || layer.bitmap.isRecycled) continue
            layerPaint.alpha = (layer.opacity * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawBitmap(layer.bitmap, 0f, 0f, layerPaint)

            // Se houver traço temporário ativo nesta camada, desenha logo acima dela
            if (isDrawingStroke && useStrokeOverlay && layer.id == activeId) {
                val overlay = strokeOverlayBitmap
                if (overlay != null && !overlay.isRecycled) {
                    val effectiveAlpha = when (activeToolForStroke) {
                        ToolType.MARKER -> (state.brushOpacity * 0.55f * layer.opacity * 255f)
                        else -> (state.brushOpacity * layer.opacity * 255f)
                    }
                    overlayPaint.alpha = effectiveAlpha.roundToInt().coerceIn(1, 255)
                    canvas.drawBitmap(overlay, 0f, 0f, overlayPaint)
                }
            }
        }

        // Prévia ao vivo ao arrastar uma Forma
        if (isDraggingShape && shapeStartCanvas != null && shapeEndCanvas != null) {
            DrawingEngine.drawShape(
                canvas = canvas,
                shapeType = state.selectedShape,
                start = shapeStartCanvas!!,
                end = shapeEndCanvas!!,
                color = state.selectedColor,
                strokeWidth = state.brushSize,
                opacity = state.brushOpacity,
                filled = state.shapeFilled
            )
        }
        canvas.restore()
        canvas.restore()

        // Borda fina ao redor do papel
        sheetBorderPaint.color = if (isDarkTheme) 0xFF4F3E61.toInt() else 0xFFD9C3D8.toInt()
        canvas.drawRect(mappedRect, sheetBorderPaint)
    }

    private fun drawCheckerboard(canvas: Canvas, rect: RectF) {
        val tile = (12f * resources.displayMetrics.density).coerceAtLeast(10f)
        var y = rect.top
        var row = 0
        while (y < rect.bottom) {
            var x = rect.left
            var col = row % 2
            while (x < rect.right) {
                canvas.drawRect(
                    x,
                    y,
                    min(x + tile, rect.right),
                    min(y + tile, rect.bottom),
                    if (col % 2 == 0) checkerLightPaint else checkerDarkPaint
                )
                x += tile
                col++
            }
            y += tile
            row++
        }
    }

    // ==================== REJEIÇÃO DE PALMA & CANETA ====================

    private fun isStylusPointer(event: MotionEvent, pointerIndex: Int): Boolean {
        val toolType = event.getToolType(pointerIndex)
        return toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER
    }

    private fun isPalmContact(event: MotionEvent, pointerIndex: Int): Boolean {
        if (!settings.palmRejection) return false
        if (isStylusPointer(event, pointerIndex)) return false
        val sensitivity = settings.palmSensitivity.coerceIn(0f, 1f)
        val density = resources.displayMetrics.density
        // Quanto maior a sensibilidade, menor o limiar de área aceito
        val maxTouchMajorPx = (68f - sensitivity * 42f) * density // ~26dp (alta) até ~68dp (baixa)
        val maxSizeNorm = 0.24f - sensitivity * 0.14f // ~0.10 (alta) até ~0.24 (baixa)

        val touchMajor = event.getTouchMajor(pointerIndex)
        val touchSize = event.getSize(pointerIndex)

        if (touchMajor > 0f && touchMajor > maxTouchMajorPx) return true
        if (touchSize > 0f && touchSize > maxSizeNorm) return true
        return false
    }

    private fun isPointerAllowedForDrawing(event: MotionEvent, pointerIndex: Int): Boolean {
        val toolType = event.getToolType(pointerIndex)
        if (settings.stylusOnly) {
            return toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER
        }
        if (isPalmContact(event, pointerIndex)) return false
        return true
    }

    private fun extractPressure(event: MotionEvent, pointerIndex: Int): Float {
        val p = event.getPressure(pointerIndex)
        if (isStylusPointer(event, pointerIndex)) {
            return p.coerceIn(0.15f, 1.3f)
        }
        // Alguns tablets/dedos retornam sempre 1.0 ou 0.0; mantém peso natural
        return if (p > 0.01f && p < 0.99f) p.coerceIn(0.35f, 1.15f) else 0.85f
    }

    // ==================== GESTOS & TOQUES ====================

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val idx = event.actionIndex
                if (!isPointerAllowedForDrawing(event, idx)) {
                    // Ignora palma ou dedo no modo Só Caneta
                    return true
                }
                startPrimaryAction(event, idx)
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                // Regra crítica de rejeição de palma:
                // Se já estamos pintando um traço com dedo/caneta, IGNORA qualquer toque secundário
                // (ex: palma encostando na tela durante o desenho) e NUNCA move a página!
                if (isDrawingStroke || isDraggingShape) {
                    if (settings.palmRejection || state.isZoomLocked || settings.lockZoomWhilePainting) {
                        return true
                    }
                }

                // Se zoom estiver travado, ignora gesto de 2 dedos
                if (state.isZoomLocked) return true

                // Inicia pinça de 2 dedos (somente se não estamos no meio de um traço ativo)
                if (event.pointerCount == 2 && !isDrawingStroke && !isDraggingShape) {
                    beginTwoFingerGesture(event)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isTwoFingerGesturing) {
                    if (!state.isZoomLocked && event.pointerCount >= 2) {
                        updateTwoFingerGesture(event)
                    }
                    return true
                }

                val activeIdx = event.findPointerIndex(activeStrokePointerId)
                if (activeIdx < 0) return true

                // Se a área do toque expandir abruptamente para palma (sem ser caneta), cancela/ignora movimento
                if (isPalmContact(event, activeIdx)) return true

                if (isDraggingShape) {
                    shapeEndCanvas = screenToCanvas(event.getX(activeIdx), event.getY(activeIdx))
                    invalidate()
                    return true
                }

                if (isDrawingStroke) {
                    processStrokeMove(event, activeIdx)
                    return true
                }
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val pointerId = event.getPointerId(event.actionIndex)
                if (isTwoFingerGesturing) {
                    if (event.pointerCount <= 2) {
                        isTwoFingerGesturing = false
                        onZoomPanChanged(localZoom, localPanX, localPanY)
                    }
                    return true
                }
                if (pointerId == activeStrokePointerId) {
                    finishPrimaryAction()
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isTwoFingerGesturing) {
                    isTwoFingerGesturing = false
                    onZoomPanChanged(localZoom, localPanX, localPanY)
                    return true
                }
                finishPrimaryAction()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun beginTwoFingerGesture(event: MotionEvent) {
        isTwoFingerGesturing = true
        val x0 = event.getX(0)
        val y0 = event.getY(0)
        val x1 = event.getX(1)
        val y1 = event.getY(1)
        prevSpan = hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat().coerceAtLeast(10f)
        prevMidX = (x0 + x1) / 2f
        prevMidY = (y0 + y1) / 2f
    }

    private fun updateTwoFingerGesture(event: MotionEvent) {
        val x0 = event.getX(0)
        val y0 = event.getY(0)
        val x1 = event.getX(1)
        val y1 = event.getY(1)
        val currSpan = hypot((x1 - x0).toDouble(), (y1 - y0).toDouble()).toFloat().coerceAtLeast(10f)
        val currMidX = (x0 + x1) / 2f
        val currMidY = (y0 + y1) / 2f

        val factor = currSpan / prevSpan
        val newZoom = (localZoom * factor).coerceIn(0.25f, 8f)
        val actualFactor = newZoom / localZoom

        // Mantém o ponto focal entre os 2 dedos estável durante a pinça
        val cx = width / 2f
        val cy = height / 2f
        val dx = currMidX - prevMidX
        val dy = currMidY - prevMidY
        localPanX = (localPanX - (prevMidX - cx)) * actualFactor + (prevMidX - cx) + dx
        localPanY = (localPanY - (prevMidY - cy)) * actualFactor + (prevMidY - cy) + dy
        localZoom = newZoom

        prevSpan = currSpan
        prevMidX = currMidX
        prevMidY = currMidY
        invalidate()
    }

    private fun startPrimaryAction(event: MotionEvent, pointerIndex: Int) {
        val canvasPt = screenToCanvas(event.getX(pointerIndex), event.getY(pointerIndex))
        val isEraserTip = event.getToolType(pointerIndex) == MotionEvent.TOOL_TYPE_ERASER
        val effectiveTool = if (isEraserTip) ToolType.ERASER else state.selectedTool

        // Ferramenta Conta-gotas não precisa de camada destravada
        if (effectiveTool == ToolType.EYEDROPPER) {
            onEyedropperTap(canvasPt.x, canvasPt.y)
            return
        }

        val activeLayer = state.layers.firstOrNull { it.id == state.activeLayerId } ?: return
        if (activeLayer.locked) {
            onLayerBlocked("Camada \"${activeLayer.name}\" está travada.")
            return
        }
        if (!activeLayer.visible) {
            onLayerBlocked("Camada \"${activeLayer.name}\" está oculta.")
            return
        }

        when (effectiveTool) {
            ToolType.BUCKET -> {
                onBucketTap(canvasPt.x, canvasPt.y)
                return
            }
            ToolType.TEXT -> {
                onTextTap(canvasPt.x, canvasPt.y)
                return
            }
            ToolType.STICKER -> {
                onStickerTap(canvasPt.x, canvasPt.y)
                return
            }
            ToolType.SHAPE -> {
                activeStrokePointerId = event.getPointerId(pointerIndex)
                isDraggingShape = true
                shapeStartCanvas = canvasPt
                shapeEndCanvas = canvasPt
                invalidate()
                return
            }
            else -> Unit
        }

        // Ferramentas de traço contínuo (Caneta, Lápis, Pincel, Marcador, Aerógrafo, Borracha)
        onPushUndo()
        activeStrokePointerId = event.getPointerId(pointerIndex)
        activeToolForStroke = effectiveTool
        isDrawingStroke = true
        lastRawPoint = canvasPt
        lastMidPoint = canvasPt
        strokeSeed = System.nanoTime().toInt()

        // Usa overlay para traços translúcidos/suaves (evita manchas escuras sobrepostas no mesmo traço)
        useStrokeOverlay = effectiveTool == ToolType.MARKER ||
            effectiveTool == ToolType.SOFT_BRUSH ||
            (effectiveTool == ToolType.PEN && state.brushOpacity < 0.99f)

        val targetCanvas = if (useStrokeOverlay) {
            ensureStrokeOverlay()?.also { strokeOverlayBitmap?.eraseColor(Color.TRANSPARENT) }
        } else {
            Canvas(activeLayer.bitmap)
        } ?: return

        val pressure = extractPressure(event, pointerIndex)
        DrawingEngine.drawDot(
            canvas = targetCanvas,
            tool = effectiveTool,
            point = canvasPt,
            color = state.selectedColor,
            baseSize = state.brushSize,
            opacity = state.brushOpacity,
            pressure = pressure,
            strokeSeed = strokeSeed
        )
        invalidate()
    }

    private fun processStrokeMove(event: MotionEvent, pointerIndex: Int) {
        val activeLayer = state.layers.firstOrNull { it.id == state.activeLayerId } ?: return
        val targetCanvas = if (useStrokeOverlay) {
            strokeOverlayCanvas ?: return
        } else {
            Canvas(activeLayer.bitmap)
        }

        // Processa pontos históricos do hardware (120Hz/240Hz em tablets como Redmi Pad 2)
        val historySize = event.historySize
        for (h in 0 until historySize) {
            val pt = screenToCanvas(event.getHistoricalX(pointerIndex, h), event.getHistoricalY(pointerIndex, h))
            val histPressure = event.getHistoricalPressure(pointerIndex, h).let { p ->
                if (isStylusPointer(event, pointerIndex)) p.coerceIn(0.15f, 1.3f)
                else if (p > 0.01f && p < 0.99f) p.coerceIn(0.35f, 1.15f)
                else 0.85f
            }
            appendQuadPoint(targetCanvas, pt, histPressure)
        }

        val currentPt = screenToCanvas(event.getX(pointerIndex), event.getY(pointerIndex))
        val pressure = extractPressure(event, pointerIndex)
        appendQuadPoint(targetCanvas, currentPt, pressure)
        invalidate()
    }

    private fun appendQuadPoint(canvas: Canvas, nextRaw: PointF, pressure: Float) {
        val prevRaw = lastRawPoint ?: nextRaw
        val prevMid = lastMidPoint ?: prevRaw
        val dist = hypot((nextRaw.x - prevRaw.x).toDouble(), (nextRaw.y - prevRaw.y).toDouble()).toFloat()
        if (dist < 0.8f) return

        val currMid = PointF((prevRaw.x + nextRaw.x) / 2f, (prevRaw.y + nextRaw.y) / 2f)
        DrawingEngine.drawStrokeSegment(
            canvas = canvas,
            tool = activeToolForStroke,
            from = prevMid,
            control = prevRaw,
            to = currMid,
            color = state.selectedColor,
            baseSize = state.brushSize,
            opacity = state.brushOpacity,
            pressure = pressure,
            strokeSeed = strokeSeed
        )
        lastRawPoint = nextRaw
        lastMidPoint = currMid
    }

    private fun finishPrimaryAction() {
        if (isDraggingShape) {
            val s = shapeStartCanvas
            val e = shapeEndCanvas
            isDraggingShape = false
            shapeStartCanvas = null
            shapeEndCanvas = null
            activeStrokePointerId = MotionEvent.INVALID_POINTER_ID
            if (s != null && e != null) {
                onShapeCommitted(s, e)
            }
            invalidate()
            return
        }

        if (isDrawingStroke) {
            if (useStrokeOverlay) {
                val activeLayer = state.layers.firstOrNull { it.id == state.activeLayerId }
                val overlay = strokeOverlayBitmap
                if (activeLayer != null && overlay != null && !overlay.isRecycled) {
                    val commitCanvas = Canvas(activeLayer.bitmap)
                    val commitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        val effectiveAlpha = when (activeToolForStroke) {
                            ToolType.MARKER -> state.brushOpacity * 0.55f * 255f
                            else -> state.brushOpacity * 255f
                        }
                        alpha = effectiveAlpha.roundToInt().coerceIn(1, 255)
                    }
                    commitCanvas.drawBitmap(overlay, 0f, 0f, commitPaint)
                    overlay.eraseColor(Color.TRANSPARENT)
                }
            }
            isDrawingStroke = false
            useStrokeOverlay = false
            activeStrokePointerId = MotionEvent.INVALID_POINTER_ID
            lastRawPoint = null
            lastMidPoint = null
            onStrokeCommitted()
            invalidate()
        }
    }
}
