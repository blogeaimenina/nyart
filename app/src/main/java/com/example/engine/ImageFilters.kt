package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PointF
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Processamento de imagem e filtros fora da thread principal (Dispatchers.Default) para o Nyart v2.0.0.
 * Inclui extração de desenho de linha com 3 controles (Branco / Preto / Médio estilo ibisPaint),
 * remoção de fundo, ajustes de cor HSL, desfoque rápido, contorno, pixelizar, inverter,
 * varinha mágica e seleção por laço.
 */
object ImageFilters {

    /**
     * Extração de desenho de linha estilo ibisPaint com 3 controles deslizantes:
     * - whitePercent (10..100): tudo acima vira branco puro -> 100% transparente (remove o papel!)
     * - blackPercent (0..85): tudo abaixo vira preto puro (reforça linhas fracas!)
     * - midPercent (5..95, padrão 50): controla a curva média entre preto e branco.
     * Resultado: APENAS linhas pretas suaves sobre fundo totalmente transparente.
     */
    fun extractLineartLevels(
        source: Bitmap,
        whitePercent: Float,
        blackPercent: Float,
        midPercent: Float,
        lineColor: Int = 0xFF14101A.toInt()
    ): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val b = (blackPercent / 100f).coerceIn(0f, 0.90f)
        val wPt = (whitePercent / 100f).coerceIn(b + 0.03f, 1.0f)
        val span = max(0.03f, wPt - b)
        val midNorm = (midPercent / 100f).coerceIn(0.05f, 0.95f)
        // Curva gama: midNorm = 0.5 -> gamma = 1.0 (linear); >0.5 escurece linhas; <0.5 clareia
        val gamma = (ln(0.5) / ln((1f - midNorm).coerceIn(0.05f, 0.95f).toDouble())).toFloat().coerceIn(0.2f, 5.0f)

        val lr = Color.red(lineColor)
        val lg = Color.green(lineColor)
        val lb = Color.blue(lineColor)
        val outPixels = IntArray(w * h)

        // Pré-calcula tabela LUT de 256 níveis de luminância -> alpha (extremamente rápido!)
        val lutAlpha = IntArray(256)
        for (v in 0..255) {
            val norm = v / 255f
            val level = when {
                norm <= b -> 0f
                norm >= wPt -> 1f
                else -> ((norm - b) / span).pow(gamma)
            }
            val alpha = ((1f - level) * 255f).roundToInt().coerceIn(0, 255)
            lutAlpha[v] = if (alpha < 10) 0 else alpha
        }

        for (i in srcPixels.indices) {
            val c = srcPixels[i]
            val a = Color.alpha(c)
            if (a < 8) {
                outPixels[i] = Color.TRANSPARENT
                continue
            }
            val lum = if (a == 255) {
                (77 * Color.red(c) + 150 * Color.green(c) + 29 * Color.blue(c)) shr 8
            } else {
                val af = a / 255f
                val r = Color.red(c) * af + 255f * (1f - af)
                val g = Color.green(c) * af + 255f * (1f - af)
                val bl = Color.blue(c) * af + 255f * (1f - af)
                (0.299f * r + 0.587f * g + 0.114f * bl).roundToInt().coerceIn(0, 255)
            }
            val outA = lutAlpha[lum]
            outPixels[i] = if (outA == 0) Color.TRANSPARENT else Color.argb(outA, lr, lg, lb)
        }

        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBitmap.setPixels(outPixels, 0, w, 0, 0, w, h)
        return outBitmap
    }

    /**
     * Remover fundo a partir das bordas com tolerância ajustável e suavização de bordas.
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
     * Filtro de Brilho (-100..100), Contraste (-100..100), Saturação (-100..100) e Matiz (-180..180).
     */
    fun adjustColorHsl(
        source: Bitmap,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        hueShift: Float
    ): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val brightAdd = brightness * 2.55f
        val cFactor = ((100f + contrast) / 100f).let { it * it }
        val satFactor = (100f + saturation) / 100f
        val hsv = FloatArray(3)
        val hasHsvChange = abs(hueShift) > 0.5f || abs(saturation) > 0.5f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) continue

            var r = ((Color.red(c) - 128f) * cFactor + 128f + brightAdd).coerceIn(0f, 255f)
            var g = ((Color.green(c) - 128f) * cFactor + 128f + brightAdd).coerceIn(0f, 255f)
            var b = ((Color.blue(c) - 128f) * cFactor + 128f + brightAdd).coerceIn(0f, 255f)

            if (hasHsvChange) {
                Color.RGBToHSV(r.roundToInt(), g.roundToInt(), b.roundToInt(), hsv)
                hsv[0] = (hsv[0] + hueShift + 360f) % 360f
                hsv[1] = (hsv[1] * satFactor).coerceIn(0f, 1f)
                val outRgb = Color.HSVToColor(a, hsv)
                pixels[i] = outRgb
            } else {
                pixels[i] = Color.argb(a, r.roundToInt(), g.roundToInt(), b.roundToInt())
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Desfoque rápido O(W*H) em 2 passagens separáveis (horizontal + vertical).
     */
    fun applyBoxBlur(source: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 32)
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val dst = IntArray(w * h)
        val div = r * 2 + 1

        // Passagem horizontal
        for (y in 0 until h) {
            val row = y * w
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (k in -r..r) {
                val c = src[row + k.coerceIn(0, w - 1)]
                val a = Color.alpha(c)
                sa += a
                sr += Color.red(c) * a
                sg += Color.green(c) * a
                sb += Color.blue(c) * a
            }
            for (x in 0 until w) {
                val outA = sa / div
                tmp[row + x] = if (outA <= 0) 0 else Color.argb(outA, (sr / sa).coerceIn(0, 255), (sg / sa).coerceIn(0, 255), (sb / sa).coerceIn(0, 255))
                val cOut = src[row + (x - r).coerceIn(0, w - 1)]
                val cIn = src[row + (x + r + 1).coerceIn(0, w - 1)]
                val aOut = Color.alpha(cOut)
                val aIn = Color.alpha(cIn)
                sa += aIn - aOut
                sr += Color.red(cIn) * aIn - Color.red(cOut) * aOut
                sg += Color.green(cIn) * aIn - Color.green(cOut) * aOut
                sb += Color.blue(cIn) * aIn - Color.blue(cOut) * aOut
            }
        }

        // Passagem vertical
        for (x in 0 until w) {
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (k in -r..r) {
                val c = tmp[k.coerceIn(0, h - 1) * w + x]
                val a = Color.alpha(c)
                sa += a
                sr += Color.red(c) * a
                sg += Color.green(c) * a
                sb += Color.blue(c) * a
            }
            for (y in 0 until h) {
                val outA = sa / div
                dst[y * w + x] = if (outA <= 0) 0 else Color.argb(outA, (sr / sa).coerceIn(0, 255), (sg / sa).coerceIn(0, 255), (sb / sa).coerceIn(0, 255))
                val cOut = tmp[(y - r).coerceIn(0, h - 1) * w + x]
                val cIn = tmp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                val aOut = Color.alpha(cOut)
                val aIn = Color.alpha(cIn)
                sa += aIn - aOut
                sr += Color.red(cIn) * aIn - Color.red(cOut) * aOut
                sg += Color.green(cIn) * aIn - Color.green(cOut) * aOut
                sb += Color.blue(cIn) * aIn - Color.blue(cOut) * aOut
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dst, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Filtro Contorno (Traço externo ao redor do conteúdo opaco da camada).
     */
    fun applyOutlineFilter(source: Bitmap, outlineColor: Int, thicknessPx: Int): Bitmap {
        val r = thicknessPx.coerceIn(1, 24)
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)

        val alphaMap = IntArray(w * h) { Color.alpha(src[it]) }
        val dilatedH = IntArray(w * h)
        val dilated = IntArray(w * h)

        // Dilatação horizontal rápida
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var maxA = 0
                val x0 = max(0, x - r)
                val x1 = min(w - 1, x + r)
                for (nx in x0..x1) {
                    val a = alphaMap[row + nx]
                    if (a > maxA) maxA = a
                    if (maxA == 255) break
                }
                dilatedH[row + x] = maxA
            }
        }
        // Dilatação vertical
        for (x in 0 until w) {
            for (y in 0 until h) {
                var maxA = 0
                val y0 = max(0, y - r)
                val y1 = min(h - 1, y + r)
                for (ny in y0..y1) {
                    val a = dilatedH[ny * w + x]
                    if (a > maxA) maxA = a
                    if (maxA == 255) break
                }
                dilated[y * w + x] = maxA
            }
        }

        val or = Color.red(outlineColor)
        val og = Color.green(outlineColor)
        val ob = Color.blue(outlineColor)
        val outPixels = IntArray(w * h)

        for (i in src.indices) {
            val origA = alphaMap[i]
            val dilA = dilated[i]
            if (origA >= 240) {
                outPixels[i] = src[i]
            } else if (dilA > 16) {
                if (origA == 0) {
                    outPixels[i] = Color.argb(dilA, or, og, ob)
                } else {
                    val af = origA / 255f
                    val inv = 1f - af
                    val rr = (Color.red(src[i]) * af + or * inv).roundToInt().coerceIn(0, 255)
                    val gg = (Color.green(src[i]) * af + og * inv).roundToInt().coerceIn(0, 255)
                    val bb = (Color.blue(src[i]) * af + ob * inv).roundToInt().coerceIn(0, 255)
                    outPixels[i] = Color.argb(max(origA, dilA), rr, gg, bb)
                }
            } else {
                outPixels[i] = Color.TRANSPARENT
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Filtro Pixelizar.
     */
    fun applyPixelate(source: Bitmap, blockSize: Int): Bitmap {
        val b = blockSize.coerceIn(2, 64)
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var by = 0
        while (by < h) {
            val bh = min(b, h - by)
            var bx = 0
            while (bx < w) {
                val bw = min(b, w - bx)
                var sa = 0L; var sr = 0L; var sg = 0L; var sb = 0L
                val count = bw * bh
                for (y in by until by + bh) {
                    val row = y * w
                    for (x in bx until bx + bw) {
                        val c = pixels[row + x]
                        val a = Color.alpha(c)
                        sa += a
                        sr += Color.red(c) * a
                        sg += Color.green(c) * a
                        sb += Color.blue(c) * a
                    }
                }
                val avgA = (sa / count).toInt().coerceIn(0, 255)
                val fill = if (sa == 0L) Color.TRANSPARENT else Color.argb(
                    avgA,
                    (sr / sa).toInt().coerceIn(0, 255),
                    (sg / sa).toInt().coerceIn(0, 255),
                    (sb / sa).toInt().coerceIn(0, 255)
                )
                for (y in by until by + bh) {
                    val row = y * w
                    for (x in bx until bx + bw) {
                        pixels[row + x] = fill
                    }
                }
                bx += b
            }
            by += b
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Inverte cores RGB mantendo a transparência da camada.
     */
    fun invertColors(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) continue
            pixels[i] = Color.argb(a, 255 - Color.red(c), 255 - Color.green(c), 255 - Color.blue(c))
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Varinha Mágica: seleciona região conectada por cor com tolerância ajustável.
     */
    fun magicWandSelect(
        reference: Bitmap,
        startX: Int,
        startY: Int,
        tolerance: Int = 32
    ): BooleanArray {
        val w = reference.width
        val h = reference.height
        val mask = BooleanArray(w * h)
        if (startX !in 0 until w || startY !in 0 until h) return mask

        val pixels = IntArray(w * h)
        reference.getPixels(pixels, 0, w, 0, 0, w, h)
        val target = pixels[startY * w + startX]
        val tA = Color.alpha(target)
        val tR = Color.red(target)
        val tG = Color.green(target)
        val tB = Color.blue(target)

        fun matches(c: Int): Boolean {
            if (c == target) return true
            val cA = Color.alpha(c)
            if (tA < 15 && cA < 15) return true
            return abs(cA - tA) <= tolerance &&
                abs(Color.red(c) - tR) <= tolerance &&
                abs(Color.green(c) - tG) <= tolerance &&
                abs(Color.blue(c) - tB) <= tolerance
        }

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
            val row = sy * w
            if (mask[row + sx] || !matches(pixels[row + sx])) continue

            var left = sx
            while (left > 0 && !mask[row + left - 1] && matches(pixels[row + left - 1])) left--
            var right = sx
            while (right < w - 1 && !mask[row + right + 1] && matches(pixels[row + right + 1])) right++

            var spanUp = false
            var spanDown = false
            for (x in left..right) {
                val idx = row + x
                mask[idx] = true
                if (sy > 0) {
                    val up = !mask[idx - w] && matches(pixels[idx - w])
                    if (!spanUp && up) {
                        stackX[top] = x; stackY[top] = sy - 1; top++; spanUp = true
                    } else if (spanUp && !up) spanUp = false
                }
                if (sy < h - 1) {
                    val dn = !mask[idx + w] && matches(pixels[idx + w])
                    if (!spanDown && dn) {
                        stackX[top] = x; stackY[top] = sy + 1; top++; spanDown = true
                    } else if (spanDown && !dn) spanDown = false
                }
            }
        }
        return mask
    }

    /**
     * Laço: preenche polígono livre em uma máscara booleana (scanline polygon rasterization).
     */
    fun lassoPolygonSelect(width: Int, height: Int, polygon: List<PointF>): BooleanArray {
        val mask = BooleanArray(width * height)
        if (polygon.size < 3) return mask

        var minY = height - 1
        var maxY = 0
        for (p in polygon) {
            minY = min(minY, p.y.toInt().coerceIn(0, height - 1))
            maxY = max(maxY, p.y.toInt().coerceIn(0, height - 1))
        }

        val nodes = FloatArray(polygon.size)
        val n = polygon.size
        for (y in minY..maxY) {
            var count = 0
            val yf = y + 0.5f
            var j = n - 1
            for (i in 0 until n) {
                val pi = polygon[i]
                val pj = polygon[j]
                if ((pi.y < yf && pj.y >= yf) || (pj.y < yf && pi.y >= yf)) {
                    nodes[count++] = pi.x + (yf - pi.y) / (pj.y - pi.y) * (pj.x - pi.x)
                }
                j = i
            }
            if (count < 2) continue
            nodes.sort(0, count)
            val row = y * width
            var k = 0
            while (k + 1 < count) {
                val x0 = nodes[k].roundToInt().coerceIn(0, width - 1)
                val x1 = nodes[k + 1].roundToInt().coerceIn(0, width - 1)
                for (x in x0..x1) mask[row + x] = true
                k += 2
            }
        }
        return mask
    }

    /**
     * Constrói um Bitmap leve de visualização da seleção (borda rosa/branca + véu sutil fora da área).
     */
    fun buildSelectionOverlayBitmap(mask: BooleanArray, width: Int, height: Int): Bitmap {
        val pixels = IntArray(width * height)
        val edgeA = 0xFFE04C8A.toInt()
        val edgeB = 0xFFFFFFFF.toInt()
        val outsideTint = 0x262B1E2C

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (mask[idx]) {
                    val isEdge = x == 0 || x == width - 1 || y == 0 || y == height - 1 ||
                        !mask[idx - 1] || !mask[idx + 1] || !mask[idx - width] || !mask[idx + width]
                    if (isEdge) {
                        pixels[idx] = if (((x + y) / 6) % 2 == 0) edgeA else edgeB
                    }
                } else {
                    pixels[idx] = outsideTint
                }
            }
        }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        return bmp
    }
}
