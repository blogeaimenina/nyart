package com.example.model

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Ferramentas principais do estúdio Nyart v2.0.0 (inspiradas no fluxo do ibisPaint).
 */
enum class ToolType(val label: String) {
    BRUSH("Pincel"),
    ERASER("Borracha"),
    SMUDGE("Borrar"),
    BLUR("Desfoque"),
    BUCKET("Balde"),
    EYEDROPPER("Conta-gotas"),
    MAGIC_WAND("Varinha"),
    LASSO("Laço"),
    TRANSFORM("Transformar"),
    TEXT("Texto"),
    SHAPE("Formas"),
    STICKER("Adesivos"),
    FRAME("Moldura")
}

/**
 * Estilos de pincel com miniatura do traço desenhada de verdade na lista.
 */
enum class BrushStyle(val label: String, val category: String) {
    DIP_PEN("Caneta de pena", "Canetas"),
    DIGITAL_PEN("Caneta digital", "Canetas"),
    PENCIL("Lápis", "Desenho"),
    SOFT_BRUSH("Pincel macio", "Pintura"),
    OIL_BRUSH("Pincel de óleo", "Pintura"),
    CHARCOAL("Carvão", "Textura"),
    CHALK("Giz", "Textura"),
    MARKER("Marcador", "Pintura"),
    AIRBRUSH("Aerógrafo", "Spray"),
    STAMP_HEART("Carimbo Coração", "Carimbos"),
    STAMP_STAR("Carimbo Estrela", "Carimbos"),
    STAMP_FLOWER("Carimbo Flor", "Carimbos")
}

enum class EraserStyle(val label: String) {
    HARD("Borracha dura"),
    SOFT("Borracha suave")
}

enum class ShapeType(val label: String) {
    LINE("Linha"),
    RECTANGLE("Retângulo"),
    ELLIPSE("Elipse"),
    TRIANGLE("Triângulo"),
    STAR("Estrela"),
    HEART("Coração"),
    ARROW("Seta")
}

enum class FrameStyle(val label: String) {
    SIMPLE_BORDER("Borda simples"),
    ROUNDED_CUTE("Moldura fofa"),
    COMIC_2H("2 quadros"),
    COMIC_2X2("4 quadros"),
    COMIC_3V("3 faixas")
}

enum class TextFontStyle(val label: String) {
    DEFAULT("Padrão"),
    SERIF("Serifada"),
    MONOSPACE("Monoespaçada"),
    CURSIVE("Cursiva"),
    SANS_THIN("Fina")
}

enum class LayerBlendMode(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiplicar"),
    SCREEN("Clarear (Tela)"),
    OVERLAY("Sobrepor"),
    DARKEN("Escurecer"),
    LIGHTEN("Iluminar")
}

enum class SymmetryMode(val label: String) {
    NONE("Sem régua"),
    HORIZONTAL("Espelho H"),
    VERTICAL("Espelho V"),
    QUAD("Espelho 4×"),
    RADIAL_6("Radial 6×"),
    RADIAL_8("Radial 8×"),
    STRAIGHT("Régua reta")
}

enum class BucketReferenceMode(val label: String) {
    LINE_LAYER("Camada Linha como limite"),
    ALL_LAYERS("Todas as camadas"),
    ACTIVE_LAYER("Só camada atual")
}

enum class InputMode(val label: String, val description: String) {
    ALL("Caneta e dedo", "Aceita tanto dedo quanto caneta (com rejeição de palma)"),
    STYLUS_ONLY("Só caneta", "Aceita apenas caneta (TOOL_TYPE_STYLUS/ERASER) para desenhar"),
    FINGER_ONLY("Só dedo", "Aceita apenas toque de dedo (ignora caneta)")
}

enum class CanvasPreset(val label: String, val width: Int, val height: Int, val subtitle: String) {
    SQUARE_1080("Quadrado", 1080, 1080, "1080 × 1080"),
    PORTRAIT_1080_1350("Retrato 4:5", 1080, 1350, "1080 × 1350"),
    LANDSCAPE_HD("Paisagem HD", 1920, 1080, "1920 × 1080"),
    PORTRAIT_HD("Stories 9:16", 1080, 1920, "1080 × 1920"),
    TABLET_4_3("Tablet 4:3", 2048, 1536, "2048 × 1536"),
    A4("Folha A4", 1240, 1754, "1240 × 1754")
}

enum class BackgroundType(val label: String) {
    WHITE("Branco"),
    TRANSPARENT("Transparente"),
    COLOR("Colorido")
}

enum class ThemeMode(val label: String) {
    AUTO("Automático"),
    LIGHT("Claro"),
    DARK("Escuro")
}

data class LayerData(
    val id: String,
    val name: String,
    val bitmap: Bitmap,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val alphaLock: Boolean = false,
    val clipping: Boolean = false,
    val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    val opacity: Float = 1f,
    val revision: Long = 0L
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val inputMode: InputMode = InputMode.ALL,
    val palmRejection: Boolean = true,
    val palmSensitivity: Float = 0.55f,
    val lockZoomWhilePainting: Boolean = false,
    val defaultStabilizer: Int = 3
) {
    val stylusOnly: Boolean get() = inputMode == InputMode.STYLUS_ONLY
}

data class LocalProjectMeta(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val backgroundType: BackgroundType,
    val backgroundColor: Int,
    val layerCount: Int,
    val updatedAtMillis: Long,
    val createdAtMillis: Long,
    val thumbnailPath: String? = null,
    val pendingSync: Boolean = false,
    val syncedToCloud: Boolean = false,
    val cloudOnly: Boolean = false,
    val cloudThumbnailBase64: String? = null
)

data class TextStampConfig(
    val text: String = "Nyart!",
    val fontStyle: TextFontStyle = TextFontStyle.DEFAULT,
    val sizeSp: Float = 68f,
    val bold: Boolean = true,
    val italic: Boolean = false,
    val outlineEnabled: Boolean = false,
    val outlineWidth: Float = 6f,
    val outlineColor: Int = 0xFFFFFFFF.toInt()
)

data class TransformDraft(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f
)

enum class SyncStatus {
    LOCAL_ONLY,
    SYNCING,
    SYNCED,
    PENDING_OFFLINE,
    ERROR
}

@Keep
@IgnoreExtraProperties
data class CloudProjectDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val width: Long = 1080L,
    val height: Long = 1080L,
    val backgroundType: String = "WHITE",
    val backgroundColor: Long = 0xFFFFFFFFL,
    val layerCount: Long = 1L,
    val thumbnailBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLayerDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val name: String = "",
    val orderIndex: Long = 0L,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Double = 1.0,
    val imageBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object NyartPalettes {
    val cuteSwatches: List<Int> = listOf(
        0xFF1F1626.toInt(), 0xFFFFFFFF.toInt(), 0xFFE04C8A.toInt(), 0xFFFF80B5.toInt(),
        0xFFFFC1DC.toInt(), 0xFF7D5CE6.toInt(), 0xFFB59CFF.toInt(), 0xFFE5D9FF.toInt(),
        0xFF20A98E.toInt(), 0xFF63DFC5.toInt(), 0xFFC5F7EC.toInt(), 0xFFFFB74D.toInt(),
        0xFFFFE082.toInt(), 0xFFFF6E6E.toInt(), 0xFF5C9CE6.toInt(), 0xFF81D4FA.toInt(),
        0xFF8D6E63.toInt(), 0xFFFFCCBC.toInt(), 0xFF90A4AE.toInt(), 0xFF455A64.toInt(),
        0xFFFFD180.toInt(), 0xFFF48FB1.toInt(), 0xFFCE93D8.toInt(), 0xFF80CBC4.toInt()
    )

    val stickers: List<String> = listOf(
        "✨", "🌸", "💖", "🎀", "⭐", "🦋", "🍓", "🌙",
        "🎨", "☁️", "🐱", "🐰", "🐻", "🦄", "🌈", "🍀",
        "🎵", "💌", "👑", "💎", "🔥", "⚡", "🫧", "🧸",
        "🍰", "🍩", "🧋", "🐾", "🌷", "🌻", "🍒", "💫",
        "🫶", "🧁", "🍭", "🎈"
    )
}
