package com.example.model

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ToolType(val label: String) {
    PEN("Caneta"),
    PENCIL("Lápis"),
    SOFT_BRUSH("Pincel"),
    MARKER("Marcador"),
    AIRBRUSH("Aerógrafo"),
    ERASER("Borracha"),
    BUCKET("Balde"),
    EYEDROPPER("Conta-gotas"),
    SHAPE("Formas"),
    TEXT("Texto"),
    STICKER("Adesivos")
}

enum class ShapeType(val label: String) {
    LINE("Linha"),
    RECTANGLE("Retângulo"),
    CIRCLE("Círculo"),
    TRIANGLE("Triângulo"),
    STAR("Estrela"),
    HEART("Coração")
}

enum class TextFontStyle(val label: String) {
    DEFAULT("Padrão"),
    SERIF("Serifada"),
    MONOSPACE("Monoespaçada"),
    CURSIVE("Cursiva")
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
    val opacity: Float = 1f,
    val revision: Long = 0L
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val stylusOnly: Boolean = false,
    val palmRejection: Boolean = true,
    val palmSensitivity: Float = 0.55f,
    val lockZoomWhilePainting: Boolean = false
)

data class SavedLayerMeta(
    val id: String,
    val name: String,
    val visible: Boolean,
    val locked: Boolean,
    val opacity: Float,
    val fileName: String
)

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
    val sizeSp: Float = 64f,
    val bold: Boolean = true,
    val italic: Boolean = false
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
        0xFF2B1E2C.toInt(), 0xFFFFFFFF.toInt(), 0xFFE04C8A.toInt(), 0xFFFF80B5.toInt(),
        0xFFFFC1DC.toInt(), 0xFF7D5CE6.toInt(), 0xFFB59CFF.toInt(), 0xFFE5D9FF.toInt(),
        0xFF20A98E.toInt(), 0xFF63DFC5.toInt(), 0xFFC5F7EC.toInt(), 0xFFFFB74D.toInt(),
        0xFFFFE082.toInt(), 0xFFFF6E6E.toInt(), 0xFF5C9CE6.toInt(), 0xFF81D4FA.toInt(),
        0xFF8D6E63.toInt(), 0xFFFFCCBC.toInt(), 0xFF90A4AE.toInt(), 0xFF455A64.toInt()
    )

    val stickers: List<String> = listOf(
        "✨", "🌸", "💖", "🎀", "⭐", "🦋", "🍓", "🌙",
        "🎨", "☁️", "🐱", "🐰", "🐻", "🦄", "🌈", "🍀",
        "🎵", "💌", "👑", "💎", "🔥", "⚡", "🫧", "🧸",
        "🍰", "🍩", "🧋", "🐾", "🌷", "🌻", "🍓", "🍒",
        "💫", "🫶", "🎨", "🧁"
    )
}
