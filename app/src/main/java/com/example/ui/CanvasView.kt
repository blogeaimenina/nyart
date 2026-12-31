package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.DrawingEngine
import com.example.engine.SmartShapeDetector
import com.example.model.AppSettings
import com.example.model.BackgroundType
import com.example.model.BrushStyle
import com.example.model.EraserStyle
import com.example.model.InputMode
import com.example.model.LayerData
import com.example.model.ShapeType
import com.example.model.SymmetryMode
import com.example.model.ToolType
import com.example.model.TransformDraft
import com.example.viewmodel.EditorUiState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun NyartCanvasHost(
    editorState: EditorUiState,
    settings: AppSettings,
    selectionMask: BooleanArray?,
    onRequestUndoSnapshot: () -> Unit,
    onCheckCanDraw: () -> Boolean,
    onStrokeCompleted: () -> Unit,
    onSmartShapeSnapped: (String) -> Unit,
    onApplyBucket: (Float, Float) -> Unit,
    onApplyEyedropper: (Float, Float) -> Unit,
    onApplyShape: (PointF, PointF) -> Unit,
    onApplyText: (Float, Float) -> Unit,
    onApplySticker: (Float, Float) -> Unit,
    onApplyMagicWand: (Float, Float) -> Unit,
    onLassoCompleted: (List<PointF>) -> Unit,
    onUpdateTransformDraft: ((TransformDraft) -> TransformDraft) -> Unit,
    onZoomPanChanged: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx -> NyartDrawingSurfaceView(ctx) },
        update = { view ->
            view.bindState(
                state = editorState,
                settings = settings,
                selectionMask = selectionMask,
                onRequestUndoSnapshot = onRequestUndoSnapshot,
                onCheckCanDraw = onCheckCanDraw,
                onStrokeCompleted = onStrokeCompleted,
                onSmartShapeSnapped = onSmartShapeSnapped,
                onApplyBucket = onApplyBucket,
                onApplyEyedropper = onApplyEyedropper,
                onApplyShape = onApplyShape,
                onApplyText = onApplyText,
                onApplySticker = onApplySticker,
                onApplyMagicWand = onApplyMagicWand,
                onLassoCompleted = onLassoCompleted,
                onUpdateTransformDraft = onUpdateTransformDraft,
                onZoomPanChanged = onZoomPanChanged
            )
        }
    )
}

/**
 * View nativa de alta fluidez para desenho no Redmi Pad 2:
 * - Cache separado de camadas (belowCache + camada ativa/overlay + aboveCache) para traços sem lag
 * - Estabilizador de traço ajustável (0..10)
 * - Formas Inteligentes (segurar o traço parado por ~440ms -> Linha, Círculo, Elipse ou Retângulo perfeito!)
 * - 12 estilos de pincel, borracha dura/suave com opacidade, borrar, desfoque, réguas/simetria, laço e transformar
 * - Modos de entrada (Caneta e dedo / Só caneta / Só dedo) + rejeição de palma + trava de zoom
 */
@SuppressLint("ViewConstructor")
class NyartDrawingSurfaceView(context: Context) : View(context) {

    private var layers: List<LayerData> = emptyList()
    private var activeLayerId: String = ""
    private var canvasWidth: Int = 1080
    private var canvasHeight: Int = 1080
    private var backgroundType: BackgroundType = BackgroundType.WHITE
    private var backgroundColor: Int = Color.WHITE
    private var selectedTool: ToolType = ToolType.BRUSH
    private var selectedBrush: BrushStyle = BrushStyle.DIP_PEN
    private var eraserStyle: EraserStyle = EraserStyle.HARD
    private var selectedColor: Int = 0xFFE04C8A.toInt()
    private var brushSize: Float = 14f
    private var brushOpacity: Float = 1f
    private var eraserSize: Float = 28f
    private var eraserOpacity: Float = 1f
    private var stabilizerLevel: Int = 3
    private var smartShapesEnabled: Boolean = true
    private var symmetryMode: SymmetryMode = SymmetryMode.NONE
    private var selectedShape: ShapeType = ShapeType.HEART
    private var shapeFilled: Boolean = false
    private var selectionMask: BooleanArray? = null
    private var selectionOverlayBitmap: Bitmap? = null
    private var transformDraft: TransformDraft? = null

    private var zoomScale: Float = 1f
    private var panOffsetX: Float = 0f
    private var panOffsetY: Float = 0f
    private var isZoomLocked: Boolean = false
    private var inputMode: InputMode = InputMode.ALL
    private var palmRejection: Boolean = true
    private var palmSensitivity: Float = 0.55f
    private var lastRevision: Long = -1L

    private var onRequestUndoSnapshot: () -> Unit = {}
    private var onCheckCanDraw: () -> Boolean = { true }
    private var onStrokeCompleted: () -> Unit = {}
    private var onSmartShapeSnapped: (String) -> Unit = {}
    private var onApplyBucket: (Float, Float) -> Unit = { _, _ -> }
    private var onApplyEyedropper: (Float, Float) -> Unit = { _, _ -> }
    private var onApplyShape: (PointF, PointF) -> Unit = { _, _ -> }
    private var onApplyText: (Float, Float) -> Unit = { _, _ -> }
    private var onApplySticker: (Float, Float) -> Unit = { _, _ -> }
    private var onApplyMagicWand: (Float, Float) -> Unit = { _, _ -> }
    private var onLassoCompleted: (List<PointF>) -> Unit = {}
    private var onUpdateTransformDraft: ((TransformDraft) -> TransformDraft) -> Unit = {}
    private var onZoomPanChanged: (Float, Float, Float) -> Unit = { _, _, _ -> }

    // Caches para desenho sem lag
    private var belowCache: Bitmap? = null
    private var aboveCache: Bitmap? = null
    private var splitCacheReady: Boolean = false
    private var strokeOverlay: Bitmap? = null
    private var strokeOverlayCanvas: Canvas? = null
    private var activeStrokeBackup: Bitmap? = null

    // Estado de desenho atual
    private var isDrawingStroke = false
    private var isDirectLayerStroke = false
    private var isStraightRulerPreview = false
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var strokeDownTime = 0L
    private var strokeSeed = 1
    private var prevPoint = PointF()
    private var lastMid = PointF()
    private var smoothPoint = PointF()
    private var straightStart = PointF()
    private var straightEnd = PointF()

    // Formas inteligentes (segurar parado para encaixar)
    private val smartPoints = ArrayList<PointF>(256)
    private var lastRawScreenX = 0f
    private var lastRawScreenY = 0f
    private var snappedSmartShape: SmartShapeDetector.DetectedShape? = null
    private val smartHoldRunnable = Runnable { trySnapSmartShape() }

    // Forma manual (ToolType.SHAPE)
    private var isDraggingShape = false
    private var shapeStart = PointF()
    private var shapeEnd = PointF()

    // Laço (ToolType.LASSO)
    private var isDraggingLasso = false
    private val lassoPoints = ArrayList<PointF>(256)

    // Transformar camada (ToolType.TRANSFORM)
    private var isDraggingTransform = false
    private var transformLastX = 0f
    private var transformLastY = 0f
    private var isMultiTouchTransform = false
    private var transformPrevDist = 1f
    private var transformPrevAngle = 0f

    // Gestos 2 dedos (pinça/pan do canvas)
    private var isPinchingCanvas = false
    private var prevPinchDist = 1f
    private var prevPinchMidX = 0f
    private var prevPinchMidY = 0f

    // Pincéis/paints reutilizáveis (zero alocação em onDraw!)
    private val checkerPaint = Paint().apply { isAntiAlias = false }
    private val bgFillPaint = Paint()
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(65, 110, 90, 140)
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(30, 30, 20, 50)
    }
    private val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val eraserPreviewPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }
    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = Color.argb(175, 224, 76, 138)
        pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
    }
    private val lassoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(230, 125, 92, 230)
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }
    private val transformBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(220, 32, 169, 142)
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }

    private val drawMatrix = Matrix()
    private val inverseMatrix = Matrix()
    private val tempPoint = FloatArray(2)
    private val canvasRectF = RectF()

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        buildCheckerShader()
    }

    private fun buildCheckerShader() {
        val tile = 24
        val bmp = Bitmap.createBitmap(tile * 2, tile * 2, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p1 = Paint().apply { color = Color.rgb(246, 243, 250) }
        val p2 = Paint().apply { color = Color.rgb(220, 214, 232) }
        c.drawRect(0f, 0f, tile.toFloat(), tile.toFloat(), p1)
        c.drawRect(tile.toFloat(), tile.toFloat(), (tile * 2).toFloat(), (tile * 2).toFloat(), p1)
        c.drawRect(tile.toFloat(), 0f, (tile * 2).toFloat(), tile.toFloat(), p2)
        c.drawRect(0f, tile.toFloat(), tile.toFloat(), (tile * 2).toFloat(), p2)
        checkerPaint.shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    fun bindState(
        state: EditorUiState,
        settings: AppSettings,
        selectionMask: BooleanArray?,
        onRequestUndoSnapshot: () -> Unit,
        onCheckCanDraw: () -> Boolean,
        onStrokeCompleted: () -> Unit,
        onSmartShapeSnapped: (String) -> Unit,
        onApplyBucket: (Float, Float) -> Unit,
        onApplyEyedropper: (Float, Float) -> Unit,
        onApplyShape: (PointF, PointF) -> Unit,
        onApplyText: (Float, Float) -> Unit,
        onApplySticker: (Float, Float) -> Unit,
        onApplyMagicWand: (Float, Float) -> Unit,
        onLassoCompleted: (List<PointF>) -> Unit,
        onUpdateTransformDraft: ((TransformDraft) -> TransformDraft) -> Unit,
        onZoomPanChanged: (Float, Float, Float) -> Unit
    ) {
        val sizeChanged = state.canvasWidth != canvasWidth || state.canvasHeight != canvasHeight
        val needsRedraw = sizeChanged ||
            state.canvasRevision != lastRevision ||
            state.activeLayerId != activeLayerId ||
            state.backgroundType != backgroundType ||
            state.backgroundColor != backgroundColor ||
            state.zoomScale != zoomScale ||
            state.panOffsetX != panOffsetX ||
            state.panOffsetY != panOffsetY ||
            state.symmetryMode != symmetryMode ||
            state.transformDraft != transformDraft ||
            state.selectionOverlayBitmap !== selectionOverlayBitmap

        this.layers = state.layers
        this.activeLayerId = state.activeLayerId
        this.canvasWidth = state.canvasWidth
        this.canvasHeight = state.canvasHeight
        this.backgroundType = state.backgroundType
        this.backgroundColor = state.backgroundColor
        this.selectedTool = state.selectedTool
        this.selectedBrush = state.selectedBrush
        this.eraserStyle = state.eraserStyle
        this.selectedColor = state.selectedColor
        this.brushSize = state.brushSize
        this.brushOpacity = state.brushOpacity
        this.eraserSize = state.eraserSize
        this.eraserOpacity = state.eraserOpacity
        this.stabilizerLevel = state.stabilizerLevel
        this.smartShapesEnabled = state.smartShapesEnabled
        this.symmetryMode = state.symmetryMode
        this.selectedShape = state.selectedShape
        this.shapeFilled = state.shapeFilled
        this.selectionMask = selectionMask
        this.selectionOverlayBitmap = state.selectionOverlayBitmap
        this.transformDraft = state.transformDraft
        this.zoomScale = state.zoomScale
        this.panOffsetX = state.panOffsetX
        this.panOffsetY = state.panOffsetY
        this.isZoomLocked = state.isZoomLocked
        this.inputMode = settings.inputMode
        this.palmRejection = settings.palmRejection
        this.palmSensitivity = settings.palmSensitivity
        this.lastRevision = state.canvasRevision

        this.onRequestUndoSnapshot = onRequestUndoSnapshot
        this.onCheckCanDraw = onCheckCanDraw
        this.onStrokeCompleted = onStrokeCompleted
        this.onSmartShapeSnapped = onSmartShapeSnapped
        this.onApplyBucket = onApplyBucket
        this.onApplyEyedropper = onApplyEyedropper
        this.onApplyShape = onApplyShape
        this.onApplyText = onApplyText
        this.onApplySticker = onApplySticker
        this.onApplyMagicWand = onApplyMagicWand
        this.onLassoCompleted = onLassoCompleted
        this.onUpdateTransformDraft = onUpdateTransformDraft
        this.onZoomPanChanged = onZoomPanChanged

        if (sizeChanged) {
            releaseCaches()
        }
        if (needsRedraw) {
            invalidate()
        }
    }

    private fun releaseCaches() {
        belowCache?.recycle(); belowCache = null
        aboveCache?.recycle(); aboveCache = null
        strokeOverlay?.recycle(); strokeOverlay = null
        strokeOverlayCanvas = null
        activeStrokeBackup?.recycle(); activeStrokeBackup = null
        splitCacheReady = false
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(smartHoldRunnable)
        releaseCaches()
        super.onDetachedFromWindow()
    }

    private fun ensureStrokeOverlay(): Canvas {
        val ov = strokeOverlay
        if (ov == null || ov.isRecycled || ov.width != canvasWidth || ov.height != canvasHeight) {
            ov?.recycle()
            val fresh = DrawingEngine.createEmptyBitmap(canvasWidth, canvasHeight)
            strokeOverlay = fresh
            strokeOverlayCanvas = Canvas(fresh)
        } else {
            ov.eraseColor(Color.TRANSPARENT)
        }
        return strokeOverlayCanvas!!
    }

    /**
     * Prepara cache dividido (belowCache + aboveCache) no início do traço.
     * Assim o onDraw durante ACTION_MOVE faz apenas 3 blits em vez de compor todas as camadas!
     */
    private fun prepareSplitLayerCache() {
        splitCacheReady = false
        val activeIdx = layers.indexOfFirst { it.id == activeLayerId }
        if (activeIdx < 0) return
        val active = layers[activeIdx]
        // Se a camada ativa faz parte de um grupo de Clipping, fazemos renderização completa exata
        val hasClippedChild = activeIdx + 1 < layers.size && layers[activeIdx + 1].clipping
        if (active.clipping || hasClippedChild) return

        if (belowCache == null || belowCache!!.isRecycled || belowCache!!.width != canvasWidth || belowCache!!.height != canvasHeight) {
            belowCache?.recycle()
            belowCache = DrawingEngine.createEmptyBitmap(canvasWidth, canvasHeight)
        } else {
            belowCache!!.eraseColor(Color.TRANSPARENT)
        }
        if (aboveCache == null || aboveCache!!.isRecycled || aboveCache!!.width != canvasWidth || aboveCache!!.height != canvasHeight) {
            aboveCache?.recycle()
            aboveCache = DrawingEngine.createEmptyBitmap(canvasWidth, canvasHeight)
        } else {
            aboveCache!!.eraseColor(Color.TRANSPARENT)
        }

        val belowLayers = layers.subList(0, activeIdx)
        val aboveLayers = if (activeIdx + 1 < layers.size) layers.subList(activeIdx + 1, layers.size) else emptyList()
        if (belowLayers.isNotEmpty()) {
            DrawingEngine.drawLayersWithClipping(Canvas(belowCache!!), belowLayers, canvasWidth, canvasHeight)
        }
        if (aboveLayers.isNotEmpty()) {
            DrawingEngine.drawLayersWithClipping(Canvas(aboveCache!!), aboveLayers, canvasWidth, canvasHeight)
        }
        splitCacheReady = true
    }

    private fun computeCanvasMatrix() {
        drawMatrix.reset()
        if (width <= 0 || height <= 0 || canvasWidth <= 0 || canvasHeight <= 0) return
        val padding = 28f * resources.displayMetrics.density
        val availW = max(64f, width - padding * 2f)
        val availH = max(64f, height - padding * 2f)
        val fitScale = min(availW / canvasWidth.toFloat(), availH / canvasHeight.toFloat())
        val finalScale = fitScale * zoomScale
        val cx = width * 0.5f + panOffsetX
        val cy = height * 0.5f + panOffsetY
        drawMatrix.postTranslate(-canvasWidth * 0.5f, -canvasHeight * 0.5f)
        drawMatrix.postScale(finalScale, finalScale)
        drawMatrix.postTranslate(cx, cy)
        drawMatrix.invert(inverseMatrix)
    }

    private fun viewToCanvas(vx: Float, vy: Float): PointF {
        tempPoint[0] = vx
        tempPoint[1] = vy
        inverseMatrix.mapPoints(tempPoint)
        return PointF(tempPoint[0], tempPoint[1])
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (canvasWidth <= 0 || canvasHeight <= 0) return
        computeCanvasMatrix()

        canvas.save()
        canvas.concat(drawMatrix)

        canvasRectF.set(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat())
        canvas.drawRect(8f, 10f, canvasWidth + 8f, canvasHeight + 10f, shadowPaint)

        // Fundo (Transparente xadrez, Branco ou Colorido)
        when (backgroundType) {
            BackgroundType.TRANSPARENT -> canvas.drawRect(canvasRectF, checkerPaint)
            BackgroundType.WHITE -> {
                bgFillPaint.color = Color.WHITE
                canvas.drawRect(canvasRectF, bgFillPaint)
            }
            BackgroundType.COLOR -> {
                bgFillPaint.color = backgroundColor
                canvas.drawRect(canvasRectF, bgFillPaint)
            }
        }

        // Camadas (caminho ultrarrápido com splitCache durante traços, ou pilha completa)
        val activeLayer = layers.firstOrNull { it.id == activeLayerId }
        val activeDraft = transformDraft
        if ((isDrawingStroke || isStraightRulerPreview) && splitCacheReady && activeLayer != null) {
            belowCache?.let { canvas.drawBitmap(it, 0f, 0f, null) }
            drawActiveLayerWithOverlay(canvas, activeLayer)
            aboveCache?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        } else if (activeDraft != null && activeLayer != null) {
            // Prévia ao vivo da ferramenta Transformar (mover/escalar/girar)
            val previewLayers = layers.map { layer ->
                if (layer.id == activeLayer.id) {
                    layer.copy(bitmap = DrawingEngine.transformBitmap(layer.bitmap, activeDraft))
                } else layer
            }
            DrawingEngine.drawLayersWithClipping(canvas, previewLayers, canvasWidth, canvasHeight)
            previewLayers.firstOrNull { it.id == activeLayer.id }?.bitmap?.let {
                if (it !== activeLayer.bitmap) it.recycle()
            }
            // Caixa pontilhada indicando modo Transformar
            canvas.save()
            canvas.translate(canvasWidth * 0.5f + activeDraft.offsetX, canvasHeight * 0.5f + activeDraft.offsetY)
            canvas.rotate(activeDraft.rotationDeg)
            canvas.scale(activeDraft.scale, activeDraft.scale)
            canvas.drawRect(
                -canvasWidth * 0.45f, -canvasHeight * 0.45f,
                canvasWidth * 0.45f, canvasHeight * 0.45f,
                transformBoxPaint
            )
            canvas.restore()
        } else {
            DrawingEngine.drawLayersWithClipping(canvas, layers, canvasWidth, canvasHeight)
            if ((isDrawingStroke || isStraightRulerPreview) && activeLayer != null && !isDirectLayerStroke) {
                drawOverlayPreviewSimple(canvas)
            }
        }

        // Prévia de forma manual (ToolType.SHAPE)
        if (isDraggingShape && selectedTool == ToolType.SHAPE) {
            DrawingEngine.drawShape(
                canvas = canvas,
                shapeType = selectedShape,
                start = shapeStart,
                end = shapeEnd,
                color = selectedColor,
                strokeWidth = brushSize,
                opacity = brushOpacity,
                filled = shapeFilled
            )
        }

        // Prévia de Régua Reta
        if (isStraightRulerPreview) {
            val previewColor = if (selectedTool == ToolType.ERASER) Color.argb(180, 224, 76, 138) else selectedColor
            DrawingEngine.drawShape(
                canvas = canvas,
                shapeType = ShapeType.LINE,
                start = straightStart,
                end = straightEnd,
                color = previewColor,
                strokeWidth = if (selectedTool == ToolType.ERASER) eraserSize else brushSize,
                opacity = if (selectedTool == ToolType.ERASER) 0.55f else brushOpacity,
                filled = false
            )
        }

        // Overlay de seleção ativa (Varinha / Laço)
        selectionOverlayBitmap?.let { selBmp ->
            if (!selBmp.isRecycled) canvas.drawBitmap(selBmp, 0f, 0f, null)
        }

        // Polígono do Laço enquanto arrasta
        if (isDraggingLasso && lassoPoints.size >= 2) {
            val path = Path().apply {
                moveTo(lassoPoints[0].x, lassoPoints[0].y)
                for (i in 1 until lassoPoints.size) lineTo(lassoPoints[i].x, lassoPoints[i].y)
            }
            canvas.drawPath(path, lassoPaint)
        }

        // Guias de Simetria / Régua
        drawSymmetryGuides(canvas)

        canvas.drawRect(canvasRectF, borderPaint)
        canvas.restore()
    }

    private fun drawActiveLayerWithOverlay(canvas: Canvas, activeLayer: LayerData) {
        if (!activeLayer.visible || activeLayer.opacity <= 0f) return
        val ov = strokeOverlay
        val hasOverlay = !isDirectLayerStroke && ov != null && !ov.isRecycled

        if (!hasOverlay) {
            DrawingEngine.applyLayerBlendMode(layerPaint, activeLayer.blendMode)
            layerPaint.alpha = (activeLayer.opacity * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawBitmap(activeLayer.bitmap, 0f, 0f, layerPaint)
            return
        }

        val groupSave = canvas.saveLayer(canvasRectF, null)
        layerPaint.xfermode = null
        layerPaint.alpha = 255
        canvas.drawBitmap(activeLayer.bitmap, 0f, 0f, layerPaint)

        if (selectedTool == ToolType.ERASER) {
            eraserPreviewPaint.alpha = (eraserOpacity * 255f).roundToInt().coerceIn(1, 255)
            canvas.drawBitmap(ov!!, 0f, 0f, eraserPreviewPaint)
        } else {
            val ovPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (brushOpacity * 255f).roundToInt().coerceIn(1, 255)
                if (activeLayer.alphaLock) {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
            }
            canvas.drawBitmap(ov!!, 0f, 0f, ovPaint)
        }
        canvas.restoreToCount(groupSave)
    }

    private fun drawOverlayPreviewSimple(canvas: Canvas) {
        val ov = strokeOverlay ?: return
        if (ov.isRecycled) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = ((if (selectedTool == ToolType.ERASER) 0.45f else brushOpacity) * 255f).roundToInt()
        }
        canvas.drawBitmap(ov, 0f, 0f, p)
    }

    private fun drawSymmetryGuides(canvas: Canvas) {
        val w = canvasWidth.toFloat()
        val h = canvasHeight.toFloat()
        val cx = w * 0.5f
        val cy = h * 0.5f
        when (symmetryMode) {
            SymmetryMode.NONE, SymmetryMode.STRAIGHT -> Unit
            SymmetryMode.HORIZONTAL -> canvas.drawLine(cx, 0f, cx, h, guidePaint)
            SymmetryMode.VERTICAL -> canvas.drawLine(0f, cy, w, cy, guidePaint)
            SymmetryMode.QUAD -> {
                canvas.drawLine(cx, 0f, cx, h, guidePaint)
                canvas.drawLine(0f, cy, w, cy, guidePaint)
            }
            SymmetryMode.RADIAL_6, SymmetryMode.RADIAL_8 -> {
                val count = if (symmetryMode == SymmetryMode.RADIAL_6) 6 else 8
                val r = hypot(cx.toDouble(), cy.toDouble()).toFloat()
                for (i in 0 until count) {
                    val a = 2.0 * PI * i / count
                    canvas.drawLine(cx, cy, cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat(), guidePaint)
                }
            }
        }
    }

    private fun isLikelyPalmTouch(event: MotionEvent, pointerIndex: Int): Boolean {
        if (!palmRejection) return false
        val toolType = event.getToolType(pointerIndex)
        if (toolType == MotionEvent.TOOL_TYPE_STYLUS || toolType == MotionEvent.TOOL_TYPE_ERASER) return false
        val sizeThreshold = 0.52f - (palmSensitivity * 0.30f)
        val majorThreshold = 130f - (palmSensitivity * 75f)
        return event.getSize(pointerIndex) > sizeThreshold || event.getTouchMajor(pointerIndex) > majorThreshold
    }

    private fun isInputAllowedForDrawing(event: MotionEvent, pointerIndex: Int): Boolean {
        val tt = event.getToolType(pointerIndex)
        val isStylus = tt == MotionEvent.TOOL_TYPE_STYLUS || tt == MotionEvent.TOOL_TYPE_ERASER
        return when (inputMode) {
            InputMode.ALL -> true
            InputMode.STYLUS_ONLY -> isStylus
            InputMode.FINGER_ONLY -> !isStylus
        }
    }

    private fun isStylusEraser(event: MotionEvent, pointerIndex: Int): Boolean {
        return event.getToolType(pointerIndex) == MotionEvent.TOOL_TYPE_ERASER
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (canvasWidth <= 0 || canvasHeight <= 0) return false
        computeCanvasMatrix()

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                if (selectedTool == ToolType.TRANSFORM) {
                    isDraggingTransform = true
                    isMultiTouchTransform = false
                    transformLastX = event.x
                    transformLastY = event.y
                    return true
                }

                if (!isInputAllowedForDrawing(event, 0) || isLikelyPalmTouch(event, 0)) {
                    return true
                }

                activePointerId = event.getPointerId(0)
                val pt = viewToCanvas(event.x, event.y)
                lastRawScreenX = event.x
                lastRawScreenY = event.y

                when (selectedTool) {
                    ToolType.BUCKET -> onApplyBucket(pt.x, pt.y)
                    ToolType.EYEDROPPER -> onApplyEyedropper(pt.x, pt.y)
                    ToolType.TEXT -> onApplyText(pt.x, pt.y)
                    ToolType.STICKER -> onApplySticker(pt.x, pt.y)
                    ToolType.MAGIC_WAND -> onApplyMagicWand(pt.x, pt.y)
                    ToolType.FRAME -> Unit
                    ToolType.SHAPE -> {
                        if (!onCheckCanDraw()) return true
                        isDraggingShape = true
                        shapeStart.set(pt.x, pt.y)
                        shapeEnd.set(pt.x, pt.y)
                        invalidate()
                    }
                    ToolType.LASSO -> {
                        isDraggingLasso = true
                        lassoPoints.clear()
                        lassoPoints.add(pt)
                        invalidate()
                    }
                    ToolType.BRUSH, ToolType.ERASER, ToolType.SMUDGE, ToolType.BLUR -> {
                        if (!onCheckCanDraw()) return true
                        val active = layers.firstOrNull { it.id == activeLayerId } ?: return true

                        // Régua Reta para Pincel ou Borracha
                        if (symmetryMode == SymmetryMode.STRAIGHT &&
                            (selectedTool == ToolType.BRUSH || selectedTool == ToolType.ERASER)
                        ) {
                            isStraightRulerPreview = true
                            straightStart.set(pt.x, pt.y)
                            straightEnd.set(pt.x, pt.y)
                            prepareSplitLayerCache()
                            invalidate()
                            return true
                        }

                        activeStrokeBackup?.recycle()
                        activeStrokeBackup = active.bitmap.copy(Bitmap.Config.ARGB_8888, true)
                        onRequestUndoSnapshot()

                        isDrawingStroke = true
                        isDirectLayerStroke = selectedTool == ToolType.SMUDGE || selectedTool == ToolType.BLUR
                        strokeDownTime = System.currentTimeMillis()
                        strokeSeed = (System.nanoTime() and 0x7FFFFFFF).toInt()
                        prevPoint.set(pt.x, pt.y)
                        lastMid.set(pt.x, pt.y)
                        smoothPoint.set(pt.x, pt.y)
                        snappedSmartShape = null
                        smartPoints.clear()
                        smartPoints.add(PointF(pt.x, pt.y))
                        removeCallbacks(smartHoldRunnable)

                        prepareSplitLayerCache()

                        val pressure = event.pressure.coerceIn(0.25f, 1.0f)
                        if (isDirectLayerStroke) {
                            if (selectedTool == ToolType.BLUR) {
                                DrawingEngine.blurBrushPoint(
                                    targetBitmap = active.bitmap,
                                    pt = pt,
                                    brushSize = brushSize,
                                    strength = brushOpacity,
                                    alphaLock = active.alphaLock,
                                    selectionMask = selectionMask
                                )
                            }
                        } else {
                            val ovCanvas = ensureStrokeOverlay()
                            val useEraser = selectedTool == ToolType.ERASER || isStylusEraser(event, 0)
                            if (useEraser) {
                                DrawingEngine.drawEraserSegmentWithSymmetry(
                                    canvas = ovCanvas,
                                    eraserStyle = eraserStyle,
                                    from = pt,
                                    control = pt,
                                    to = PointF(pt.x + 0.1f, pt.y + 0.1f),
                                    baseSize = eraserSize,
                                    symmetry = symmetryMode,
                                    canvasWidth = canvasWidth,
                                    canvasHeight = canvasHeight
                                )
                            } else {
                                DrawingEngine.drawBrushSegmentWithSymmetry(
                                    canvas = ovCanvas,
                                    brush = selectedBrush,
                                    from = pt,
                                    control = pt,
                                    to = PointF(pt.x + 0.1f, pt.y + 0.1f),
                                    color = selectedColor,
                                    baseSize = brushSize,
                                    opacity = 1f,
                                    pressure = pressure,
                                    strokeSeed = strokeSeed,
                                    symmetry = symmetryMode,
                                    canvasWidth = canvasWidth,
                                    canvasHeight = canvasHeight
                                )
                            }
                        }
                        invalidate()
                    }
                    ToolType.TRANSFORM -> Unit
                }
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                removeCallbacks(smartHoldRunnable)
                if (selectedTool == ToolType.TRANSFORM && event.pointerCount >= 2) {
                    isMultiTouchTransform = true
                    isDraggingTransform = false
                    transformPrevDist = pointerDistance(event)
                    transformPrevAngle = pointerAngle(event)
                    return true
                }

                // Se 2º dedo encostou logo no início (<150ms), cancela o pingo acidental e ativa zoom/pan
                if (isDrawingStroke && System.currentTimeMillis() - strokeDownTime < 150L) {
                    cancelActiveStroke()
                }
                if (isDraggingShape) isDraggingShape = false
                if (isStraightRulerPreview) isStraightRulerPreview = false
                if (isDraggingLasso) { isDraggingLasso = false; lassoPoints.clear() }

                if (!isZoomLocked && event.pointerCount >= 2) {
                    isPinchingCanvas = true
                    prevPinchDist = pointerDistance(event)
                    prevPinchMidX = (event.getX(0) + event.getX(1)) * 0.5f
                    prevPinchMidY = (event.getY(0) + event.getY(1)) * 0.5f
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (selectedTool == ToolType.TRANSFORM) {
                    if (isMultiTouchTransform && event.pointerCount >= 2) {
                        val dist = pointerDistance(event)
                        val angle = pointerAngle(event)
                        if (transformPrevDist > 12f && dist > 12f) {
                            val scaleFactor = dist / transformPrevDist
                            val angleDelta = ((angle - transformPrevAngle) * 180.0 / PI).toFloat()
                            onUpdateTransformDraft { d ->
                                d.copy(
                                    scale = (d.scale * scaleFactor).coerceIn(0.15f, 5f),
                                    rotationDeg = d.rotationDeg + angleDelta
                                )
                            }
                            transformPrevDist = dist
                            transformPrevAngle = angle
                        }
                    } else if (isDraggingTransform) {
                        val p0 = viewToCanvas(transformLastX, transformLastY)
                        val p1 = viewToCanvas(event.x, event.y)
                        onUpdateTransformDraft { d ->
                            d.copy(offsetX = d.offsetX + (p1.x - p0.x), offsetY = d.offsetY + (p1.y - p0.y))
                        }
                        transformLastX = event.x
                        transformLastY = event.y
                    }
                    return true
                }

                if (isPinchingCanvas && event.pointerCount >= 2 && !isZoomLocked) {
                    val dist = pointerDistance(event)
                    val midX = (event.getX(0) + event.getX(1)) * 0.5f
                    val midY = (event.getY(0) + event.getY(1)) * 0.5f
                    if (prevPinchDist > 10f && dist > 10f) {
                        val factor = dist / prevPinchDist
                        val nextScale = (zoomScale * factor).coerceIn(0.25f, 8f)
                        val nextPanX = panOffsetX + (midX - prevPinchMidX)
                        val nextPanY = panOffsetY + (midY - prevPinchMidY)
                        zoomScale = nextScale
                        panOffsetX = nextPanX
                        panOffsetY = nextPanY
                        onZoomPanChanged(nextScale, nextPanX, nextPanY)
                        prevPinchDist = dist
                        prevPinchMidX = midX
                        prevPinchMidY = midY
                        invalidate()
                    }
                    return true
                }

                val idx = event.findPointerIndex(activePointerId)
                if (idx < 0) return true
                if (isLikelyPalmTouch(event, idx)) return true

                val rawPt = viewToCanvas(event.getX(idx), event.getY(idx))

                if (isDraggingShape) {
                    shapeEnd.set(rawPt.x, rawPt.y)
                    invalidate()
                    return true
                }
                if (isStraightRulerPreview) {
                    straightEnd.set(rawPt.x, rawPt.y)
                    invalidate()
                    return true
                }
                if (isDraggingLasso) {
                    val last = lassoPoints.lastOrNull()
                    if (last == null || hypot((rawPt.x - last.x).toDouble(), (rawPt.y - last.y).toDouble()) > 6.0) {
                        lassoPoints.add(rawPt)
                        invalidate()
                    }
                    return true
                }
                if (!isDrawingStroke) return true

                // Se já encaixou numa Forma Inteligente, permite ajustar ponta final da linha ou mantém estável
                if (snappedSmartShape != null) {
                    if (snappedSmartShape!!.kind == SmartShapeDetector.DetectedKind.LINE) {
                        val updated = snappedSmartShape!!.copy(end = PointF(rawPt.x, rawPt.y))
                        snappedSmartShape = updated
                        val ovCanvas = ensureStrokeOverlay()
                        SmartShapeDetector.renderDetectedShape(
                            canvas = ovCanvas,
                            shape = updated,
                            brush = selectedBrush,
                            color = selectedColor,
                            brushSize = brushSize,
                            symmetry = symmetryMode,
                            canvasWidth = canvasWidth,
                            canvasHeight = canvasHeight
                        )
                        invalidate()
                    }
                    return true
                }

                val active = layers.firstOrNull { it.id == activeLayerId } ?: return true

                // Processa pontos históricos com suavização do Estabilizador (0..10)
                val alpha = 1f - (stabilizerLevel.coerceIn(0, 10) * 0.082f)
                val histCount = event.historySize
                for (h in 0 until histCount) {
                    val hp = viewToCanvas(event.getHistoricalX(idx, h), event.getHistoricalY(idx, h))
                    val pr = event.getHistoricalPressure(idx, h).coerceIn(0.25f, 1.0f)
                    advanceStrokeTo(active, hp, pr, alpha, isStylusEraser(event, idx))
                }
                advanceStrokeTo(active, rawPt, event.pressure.coerceIn(0.25f, 1.0f), alpha, isStylusEraser(event, idx))

                // Verifica se a ponta parou para acionar Forma Inteligente (segurar ~440ms)
                if (smartShapesEnabled && selectedTool == ToolType.BRUSH && !isStylusEraser(event, idx)) {
                    val movePx = hypot((event.getX(idx) - lastRawScreenX).toDouble(), (event.getY(idx) - lastRawScreenY).toDouble())
                    if (movePx > 9.0) {
                        lastRawScreenX = event.getX(idx)
                        lastRawScreenY = event.getY(idx)
                        removeCallbacks(smartHoldRunnable)
                        postDelayed(smartHoldRunnable, 440L)
                    }
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (isMultiTouchTransform && event.pointerCount <= 2) {
                    isMultiTouchTransform = false
                }
                if (isPinchingCanvas && event.pointerCount <= 2) {
                    isPinchingCanvas = false
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(smartHoldRunnable)
                isDraggingTransform = false
                isMultiTouchTransform = false
                isPinchingCanvas = false

                if (isDraggingShape) {
                    isDraggingShape = false
                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        onApplyShape(PointF(shapeStart.x, shapeStart.y), PointF(shapeEnd.x, shapeEnd.y))
                    }
                    invalidate()
                }
                if (isStraightRulerPreview) {
                    isStraightRulerPreview = false
                    if (event.actionMasked == MotionEvent.ACTION_UP) {
                        commitStraightRulerStroke()
                    }
                    invalidate()
                }
                if (isDraggingLasso) {
                    isDraggingLasso = false
                    if (event.actionMasked == MotionEvent.ACTION_UP && lassoPoints.size >= 3) {
                        onLassoCompleted(lassoPoints.toList())
                    }
                    lassoPoints.clear()
                    invalidate()
                }
                if (isDrawingStroke) {
                    val cancelled = event.actionMasked == MotionEvent.ACTION_CANCEL
                    if (cancelled) {
                        cancelActiveStroke()
                    } else {
                        finishActiveStroke()
                    }
                }
                activePointerId = MotionEvent.INVALID_POINTER_ID
                splitCacheReady = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun advanceStrokeTo(
        active: LayerData,
        rawTarget: PointF,
        pressure: Float,
        smoothAlpha: Float,
        stylusEraser: Boolean
    ) {
        smoothPoint.x += (rawTarget.x - smoothPoint.x) * smoothAlpha
        smoothPoint.y += (rawTarget.y - smoothPoint.y) * smoothAlpha

        val dx = smoothPoint.x - prevPoint.x
        val dy = smoothPoint.y - prevPoint.y
        if (dx * dx + dy * dy < 1.2f) return

        val mid = PointF((prevPoint.x + smoothPoint.x) * 0.5f, (prevPoint.y + smoothPoint.y) * 0.5f)
        strokeSeed += 17

        if (smartPoints.size < 420) {
            val lastSmart = smartPoints.lastOrNull()
            if (lastSmart == null || hypot((smoothPoint.x - lastSmart.x).toDouble(), (smoothPoint.y - lastSmart.y).toDouble()) > 4.0) {
                smartPoints.add(PointF(smoothPoint.x, smoothPoint.y))
            }
        }

        if (isDirectLayerStroke) {
            when (selectedTool) {
                ToolType.SMUDGE -> DrawingEngine.smudgeSegment(
                    targetBitmap = active.bitmap,
                    from = prevPoint,
                    to = smoothPoint,
                    brushSize = brushSize,
                    strength = brushOpacity,
                    alphaLock = active.alphaLock,
                    selectionMask = selectionMask
                )
                ToolType.BLUR -> DrawingEngine.blurBrushPoint(
                    targetBitmap = active.bitmap,
                    pt = smoothPoint,
                    brushSize = brushSize,
                    strength = brushOpacity,
                    alphaLock = active.alphaLock,
                    selectionMask = selectionMask
                )
                else -> Unit
            }
        } else {
            val ovCanvas = strokeOverlayCanvas ?: return
            if (selectedTool == ToolType.ERASER || stylusEraser) {
                DrawingEngine.drawEraserSegmentWithSymmetry(
                    canvas = ovCanvas,
                    eraserStyle = eraserStyle,
                    from = lastMid,
                    control = prevPoint,
                    to = mid,
                    baseSize = eraserSize,
                    symmetry = symmetryMode,
                    canvasWidth = canvasWidth,
                    canvasHeight = canvasHeight
                )
            } else {
                DrawingEngine.drawBrushSegmentWithSymmetry(
                    canvas = ovCanvas,
                    brush = selectedBrush,
                    from = lastMid,
                    control = prevPoint,
                    to = mid,
                    color = selectedColor,
                    baseSize = brushSize,
                    opacity = 1f,
                    pressure = pressure,
                    strokeSeed = strokeSeed,
                    symmetry = symmetryMode,
                    canvasWidth = canvasWidth,
                    canvasHeight = canvasHeight
                )
            }
        }

        prevPoint.set(smoothPoint.x, smoothPoint.y)
        lastMid.set(mid.x, mid.y)
    }

    private fun trySnapSmartShape() {
        if (!isDrawingStroke || !smartShapesEnabled || selectedTool != ToolType.BRUSH) return
        val detected = SmartShapeDetector.analyze(smartPoints) ?: return
        snappedSmartShape = detected
        val ovCanvas = ensureStrokeOverlay()
        SmartShapeDetector.renderDetectedShape(
            canvas = ovCanvas,
            shape = detected,
            brush = selectedBrush,
            color = selectedColor,
            brushSize = brushSize,
            symmetry = symmetryMode,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        onSmartShapeSnapped("Forma inteligente: ${detected.kind.label}!")
        invalidate()
    }

    private fun commitStraightRulerStroke() {
        val active = layers.firstOrNull { it.id == activeLayerId } ?: return
        onRequestUndoSnapshot()
        val ovCanvas = ensureStrokeOverlay()
        val isEraser = selectedTool == ToolType.ERASER
        val mid = PointF((straightStart.x + straightEnd.x) * 0.5f, (straightStart.y + straightEnd.y) * 0.5f)
        if (isEraser) {
            DrawingEngine.drawEraserSegmentWithSymmetry(
                canvas = ovCanvas,
                eraserStyle = eraserStyle,
                from = straightStart,
                control = mid,
                to = straightEnd,
                baseSize = eraserSize,
                symmetry = SymmetryMode.NONE,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight
            )
        } else {
            DrawingEngine.drawBrushSegmentWithSymmetry(
                canvas = ovCanvas,
                brush = selectedBrush,
                from = straightStart,
                control = mid,
                to = straightEnd,
                color = selectedColor,
                baseSize = brushSize,
                opacity = 1f,
                pressure = 0.85f,
                strokeSeed = (System.nanoTime() and 0xFFFF).toInt(),
                symmetry = SymmetryMode.NONE,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight
            )
        }
        DrawingEngine.commitOverlayToLayer(
            layerBitmap = active.bitmap,
            overlayBitmap = strokeOverlay!!,
            opacity = if (isEraser) eraserOpacity else brushOpacity,
            alphaLock = active.alphaLock,
            selectionMask = selectionMask,
            isEraser = isEraser
        )
        strokeOverlay?.eraseColor(Color.TRANSPARENT)
        onStrokeCompleted()
    }

    private fun finishActiveStroke() {
        isDrawingStroke = false
        val active = layers.firstOrNull { it.id == activeLayerId }
        if (active != null && !isDirectLayerStroke && strokeOverlay != null) {
            val isEraser = selectedTool == ToolType.ERASER
            DrawingEngine.commitOverlayToLayer(
                layerBitmap = active.bitmap,
                overlayBitmap = strokeOverlay!!,
                opacity = if (isEraser) eraserOpacity else brushOpacity,
                alphaLock = active.alphaLock,
                selectionMask = selectionMask,
                isEraser = isEraser
            )
            strokeOverlay?.eraseColor(Color.TRANSPARENT)
        }
        activeStrokeBackup?.recycle()
        activeStrokeBackup = null
        snappedSmartShape = null
        smartPoints.clear()
        onStrokeCompleted()
        invalidate()
    }

    private fun cancelActiveStroke() {
        isDrawingStroke = false
        val backup = activeStrokeBackup
        val active = layers.firstOrNull { it.id == activeLayerId }
        if (backup != null && active != null && !backup.isRecycled && !active.bitmap.isRecycled) {
            active.bitmap.eraseColor(Color.TRANSPARENT)
            Canvas(active.bitmap).drawBitmap(backup, 0f, 0f, null)
        }
        backup?.recycle()
        activeStrokeBackup = null
        strokeOverlay?.eraseColor(Color.TRANSPARENT)
        snappedSmartShape = null
        smartPoints.clear()
        invalidate()
    }

    private fun pointerDistance(event: MotionEvent): Float {
        val dx = event.getX(0) - event.getX(1)
        val dy = event.getY(0) - event.getY(1)
        return hypot(dx.toDouble(), dy.toDouble()).toFloat()
    }

    private fun pointerAngle(event: MotionEvent): Float {
        return atan2((event.getY(1) - event.getY(0)).toDouble(), (event.getX(1) - event.getX(0)).toDouble()).toFloat()
    }
}
