package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Formas de recorte disponibles en el editor de stickers.
 */
enum class CropShape(val label: String) {
    FREE("Libre"),
    SQUARE("Cuadrada"),
    CIRCLE("Círculo"),
    HEART("Corazón")
}

/**
 * Fuentes tipográficas disponibles para el texto del sticker.
 */
enum class StickerTextFont(val label: String, val fontRes: Int) {
    BANGERS("Cómic", R.font.bangers),
    FREDOKA("Redonda", R.font.fredoka),
    OUTFIT("Moderna", R.font.outfit),
    MONTSERRAT("Negrita", R.font.montserrat)
}

/**
 * Trazo manual del borrador de fondo en coordenadas normalizadas (0f..1f).
 */
data class EraserStroke(
    val points: List<Pair<Float, Float>>,
    val radiusNormalized: Float = 0.045f
)

/**
 * Parámetros completos de edición del sticker antes de exportar a WebP 512x512.
 */
data class StickerEditConfig(
    val cropShape: CropShape = CropShape.FREE,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val brightness: Float = 0f,        // -0.4f .. +0.4f
    val contrast: Float = 1f,          // 0.6f .. 1.6f
    val autoRemoveBgStrength: Float = 0f, // 0f = desactivado, 0.05f..1f = tolerancia
    val eraserStrokes: List<EraserStroke> = emptyList(),
    val caption: String = "",
    val textFont: StickerTextFont = StickerTextFont.BANGERS,
    val textColorArgb: Int = Color.WHITE,
    val whiteBorderWidthPx: Float = 13f
)

/**
 * Procesador de imágenes en segundo plano para generar stickers WebP 512x512
 * con fondo transparente, borde blanco grueso, texto y tray icon 96x96.
 */
object StickerImageProcessor {

    const val STICKER_SIZE = 512
    const val TRAY_ICON_SIZE = 96
    private const val WHATSAPP_MAX_BYTES = 100 * 1024

    /**
     * Decodifica una imagen desde Uri aplicando orientación EXIF y escalándola
     * a un tamaño seguro de trabajo (~1024px) para no saturar la memoria.
     */
    suspend fun loadSourceBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

        var sampleSize = 1
        val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxSide / sampleSize > 1024) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
            try {
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } catch (_: Exception) {
                0f
            }
        } ?: 0f

        if (rotationDegrees == 0f) {
            rawBitmap
        } else {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            val rotated = Bitmap.createBitmap(
                rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
            )
            if (rotated != rawBitmap) rawBitmap.recycle()
            rotated
        }
    }

    /**
     * Renderiza el bitmap final 512x512 transparente (con borde blanco de sticker,
     * eliminación opcional de fondo, brillo/contraste y texto).
     */
    suspend fun renderStickerBitmap(
        context: Context,
        source: Bitmap,
        config: StickerEditConfig
    ): Bitmap = withContext(Dispatchers.Default) {
        val size = STICKER_SIZE
        val margin = 24f
        val innerSize = size - margin * 2f

        // 1. Lienzo intermedio para recortar el sujeto con forma + brillo/contraste
        val subjectBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val subjectCanvas = Canvas(subjectBitmap)

        val clipPath = buildCropPath(config.cropShape, margin, margin, innerSize, innerSize)
        subjectCanvas.save()
        subjectCanvas.clipPath(clipPath)

        // Escalado estilo center-crop + zoom/desplazamiento del usuario
        val baseScale = maxOf(
            innerSize / source.width.toFloat(),
            innerSize / source.height.toFloat()
        )
        val totalScale = baseScale * config.scale.coerceIn(0.6f, 3.0f)
        val drawW = source.width * totalScale
        val drawH = source.height * totalScale
        val left = (size - drawW) / 2f + config.offsetX * size * 0.45f
        val top = (size - drawH) / 2f + config.offsetY * size * 0.45f

        val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = buildBrightnessContrastFilter(config.brightness, config.contrast)
        }
        subjectCanvas.drawBitmap(
            source,
            null,
            RectF(left, top, left + drawW, top + drawH),
            colorPaint
        )
        subjectCanvas.restore()

        // 2. Eliminación de fondo asistida desde los bordes (flood-fill por similitud de color)
        if (config.autoRemoveBgStrength > 0.02f) {
            removeEdgeBackground(subjectBitmap, config.autoRemoveBgStrength)
        }

        // 3. Trazos manuales de borrador (goma transparente)
        if (config.eraserStrokes.isNotEmpty()) {
            val erasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            for (stroke in config.eraserStrokes) {
                if (stroke.points.isEmpty()) continue
                erasePaint.strokeWidth = stroke.radiusNormalized * size * 2f
                if (stroke.points.size == 1) {
                    val p = stroke.points.first()
                    erasePaint.style = Paint.Style.FILL
                    subjectCanvas.drawCircle(
                        p.first * size,
                        p.second * size,
                        stroke.radiusNormalized * size,
                        erasePaint
                    )
                    erasePaint.style = Paint.Style.STROKE
                } else {
                    val p = Path()
                    val first = stroke.points.first()
                    p.moveTo(first.first * size, first.second * size)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        p.lineTo(pt.first * size, pt.second * size)
                    }
                    subjectCanvas.drawPath(p, erasePaint)
                }
            }
        }

        // 4. Componer resultado final con borde blanco grueso alrededor de la silueta
        val outputBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(outputBitmap)

        val borderRadius = config.whiteBorderWidthPx.coerceIn(4f, 22f)
        val alphaMask = subjectBitmap.extractAlpha()
        val whiteBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
        }
        val ringSteps = 20
        for (ring in listOf(borderRadius, borderRadius * 0.55f)) {
            for (i in 0 until ringSteps) {
                val angle = (2.0 * Math.PI * i) / ringSteps
                val dx = (cos(angle) * ring).toFloat()
                val dy = (sin(angle) * ring).toFloat()
                outCanvas.drawBitmap(alphaMask, dx, dy, whiteBorderPaint)
            }
        }
        alphaMask.recycle()

        // Dibujar el sujeto recortado encima del borde blanco
        outCanvas.drawBitmap(subjectBitmap, 0f, 0f, null)
        subjectBitmap.recycle()

        // 5. Texto estilo sticker (con contorno negro + borde blanco suave para legibilidad)
        val trimmedCaption = config.caption.trim()
        if (trimmedCaption.isNotEmpty()) {
            drawStickerCaption(
                context = context,
                canvas = outCanvas,
                caption = trimmedCaption,
                font = config.textFont,
                textColorArgb = config.textColorArgb,
                canvasSize = size
            )
        }

        outputBitmap
    }

    /**
     * Codifica un Bitmap 512x512 en archivo WebP con fondo transparente,
     * respetando el límite de tamaño de WhatsApp (< 100 KB) cuando es posible.
     */
    suspend fun saveStickerWebP(
        bitmap: Bitmap,
        destFile: File,
        highQuality: Boolean
    ): File = withContext(Dispatchers.IO) {
        destFile.parentFile?.mkdirs()

        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        var quality = if (highQuality) 94 else 78
        var encodedBytes: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            bitmap.compress(format, quality, baos)
            encodedBytes = baos.toByteArray()
            quality -= 8
        } while (encodedBytes.size > WHATSAPP_MAX_BYTES && quality >= 38)

        FileOutputStream(destFile).use { fos ->
            fos.write(encodedBytes)
            fos.flush()
        }
        destFile
    }

    /**
     * Genera el icono del pack (96x96 PNG) a partir de un sticker existente.
     */
    suspend fun generateTrayIconFromSticker(stickerFile: File, destFile: File): File =
        withContext(Dispatchers.IO) {
            destFile.parentFile?.mkdirs()
            val decoded = BitmapFactory.decodeFile(stickerFile.absolutePath)
            if (decoded != null) {
                val scaled = Bitmap.createScaledBitmap(decoded, TRAY_ICON_SIZE, TRAY_ICON_SIZE, true)
                FileOutputStream(destFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (scaled != decoded) scaled.recycle()
                decoded.recycle()
            } else {
                generateDefaultTrayIcon(destFile)
            }
            destFile
        }

    /**
     * Dibuja un icono 96x96 PNG por defecto con la carita riéndose y ondas verdes
     * para los packs recién creados.
     */
    fun generateDefaultTrayIcon(destFile: File): File {
        destFile.parentFile?.mkdirs()
        val s = TRAY_ICON_SIZE.toFloat()
        val bmp = Bitmap.createBitmap(TRAY_ICON_SIZE, TRAY_ICON_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Borde blanco de la carita
        p.color = Color.WHITE
        c.drawCircle(s * 0.43f, s * 0.52f, s * 0.34f, p)
        // Cara amarilla
        p.color = Color.parseColor("#FFD233")
        c.drawCircle(s * 0.43f, s * 0.52f, s * 0.29f, p)

        // Ojos arqueados
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.045f
        p.strokeCap = Paint.Cap.ROUND
        p.color = Color.parseColor("#1B1608")
        c.drawArc(RectF(s * 0.25f, s * 0.37f, s * 0.37f, s * 0.49f), 190f, 160f, false, p)
        c.drawArc(RectF(s * 0.47f, s * 0.37f, s * 0.59f, s * 0.49f), 190f, 160f, false, p)

        // Boca
        p.style = Paint.Style.FILL
        c.drawArc(RectF(s * 0.26f, s * 0.43f, s * 0.59f, s * 0.72f), 0f, 180f, true, p)

        // Ondas verdes de audio
        p.style = Paint.Style.STROKE
        p.color = Color.parseColor("#25D366")
        p.strokeWidth = s * 0.06f
        c.drawArc(RectF(s * 0.62f, s * 0.35f, s * 0.80f, s * 0.69f), -50f, 100f, false, p)
        c.drawArc(RectF(s * 0.68f, s * 0.24f, s * 0.92f, s * 0.80f), -50f, 100f, false, p)

        FileOutputStream(destFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return destFile
    }

    /**
     * Guarda una copia PNG en la galería del teléfono usando MediaStore (sin permisos invasivos en Android 10+).
     */
    suspend fun saveStickerCopyToGallery(context: Context, stickerFile: File): Boolean =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
            return@withContext try {
                val bmp = BitmapFactory.decodeFile(stickerFile.absolutePath) ?: return@withContext false
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "sticker_${System.currentTimeMillis()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/Stickers con Audio"
                    )
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    bmp.recycle()
                    true
                } else {
                    bmp.recycle()
                    false
                }
            } catch (_: Exception) {
                false
            }
        }

    fun buildCropPath(
        shape: CropShape,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ): Path {
        val path = Path()
        val rect = RectF(left, top, left + width, top + height)
        when (shape) {
            CropShape.FREE -> {
                // Silueta ovalada orgánica pensada para retratos/caras
                val insetX = width * 0.08f
                path.addOval(
                    RectF(left + insetX, top, left + width - insetX, top + height),
                    Path.Direction.CW
                )
            }
            CropShape.SQUARE -> {
                val radius = width * 0.14f
                path.addRoundRect(rect, radius, radius, Path.Direction.CW)
            }
            CropShape.CIRCLE -> {
                path.addOval(rect, Path.Direction.CW)
            }
            CropShape.HEART -> {
                val cx = left + width / 2f
                val bottomY = top + height * 0.94f
                val topDipY = top + height * 0.28f
                path.moveTo(cx, bottomY)
                path.cubicTo(
                    left - width * 0.04f, top + height * 0.62f,
                    left + width * 0.02f, top + height * 0.08f,
                    cx, topDipY
                )
                path.cubicTo(
                    left + width * 0.98f, top + height * 0.08f,
                    left + width * 1.04f, top + height * 0.62f,
                    cx, bottomY
                )
                path.close()
            }
        }
        return path
    }

    private fun buildBrightnessContrastFilter(brightness: Float, contrast: Float): ColorMatrixColorFilter {
        val b = brightness.coerceIn(-0.45f, 0.45f) * 255f
        val c = contrast.coerceIn(0.5f, 1.8f)
        val translate = (-0.5f * c + 0.5f) * 255f + b
        val matrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorMatrixColorFilter(matrix)
    }

    /**
     * Recorte manual asistido de fondo: muestrea píxeles cercanos al borde del recorte
     * y ejecuta un flood-fill BFS para volver transparente el fondo uniforme.
     */
    private fun removeEdgeBackground(bitmap: Bitmap, strength: Float) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(w * h)
        val queue = ArrayDeque<Int>()

        // Semillas: píxeles opacos inmediatamente adyacentes a los bordes transparentes del recorte
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                if (Color.alpha(pixels[idx]) > 200) {
                    val hasTransparentNeighbor =
                        Color.alpha(pixels[idx - 1]) < 40 ||
                            Color.alpha(pixels[idx + 1]) < 40 ||
                            Color.alpha(pixels[idx - w]) < 40 ||
                            Color.alpha(pixels[idx + w]) < 40
                    if (hasTransparentNeighbor) {
                        // Solo sembramos cerca del perímetro exterior para proteger el centro (cara/sujeto)
                        val nx = (x - w / 2f) / (w / 2f)
                        val ny = (y - h / 2f) / (h / 2f)
                        if (nx * nx + ny * ny > 0.35f) {
                            visited[idx] = true
                            queue.add(idx)
                        }
                    }
                }
            }
        }

        val maxColorDist = 28f + strength.coerceIn(0f, 1f) * 140f
        val dirs = intArrayOf(-1, 1, -w, w)

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            val cPixel = pixels[curr]
            val cr = Color.red(cPixel)
            val cg = Color.green(cPixel)
            val cb = Color.blue(cPixel)

            pixels[curr] = Color.TRANSPARENT

            val cx = curr % w
            val cy = curr / w
            for (d in dirs) {
                val next = curr + d
                if (next < 0 || next >= pixels.size || visited[next]) continue
                val nx = next % w
                val ny = next / w
                if (abs(nx - cx) + abs(ny - cy) != 1) continue

                val nPixel = pixels[next]
                if (Color.alpha(nPixel) < 40) continue

                val dr = Color.red(nPixel) - cr
                val dg = Color.green(nPixel) - cg
                val db = Color.blue(nPixel) - cb
                val dist = sqrt((dr * dr + dg * dg + db * db).toFloat())
                if (dist <= maxColorDist) {
                    visited[next] = true
                    queue.add(next)
                }
            }
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawStickerCaption(
        context: Context,
        canvas: Canvas,
        caption: String,
        font: StickerTextFont,
        textColorArgb: Int,
        canvasSize: Int
    ) {
        val typeface = try {
            ResourcesCompat.getFont(context, font.fontRes) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }

        val upperText = caption.uppercase()
        val lines = wrapCaptionLines(upperText, maxCharsPerLine = 15)
        var textSize = when {
            lines.size >= 2 -> 48f
            upperText.length > 12 -> 50f
            else -> 58f
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = textColorArgb
            textAlign = Paint.Align.CENTER
            this.textSize = textSize
        }

        val maxAllowedWidth = canvasSize * 0.84f
        val widestLine = lines.maxOf { fillPaint.measureText(it) }
        if (widestLine > maxAllowedWidth && widestLine > 0f) {
            textSize *= (maxAllowedWidth / widestLine)
            fillPaint.textSize = textSize
        }

        val whiteHaloPaint = Paint(fillPaint).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeWidth = textSize * 0.24f
            color = Color.WHITE
        }
        val blackStrokePaint = Paint(fillPaint).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeWidth = textSize * 0.13f
            color = Color.parseColor("#111315")
        }

        val lineHeight = textSize * 1.05f
        val startY = canvasSize - 32f - (lines.size - 1) * lineHeight
        val centerX = canvasSize / 2f

        lines.forEachIndexed { index, line ->
            val y = startY + index * lineHeight
            canvas.drawText(line, centerX, y, whiteHaloPaint)
            canvas.drawText(line, centerX, y, blackStrokePaint)
            canvas.drawText(line, centerX, y, fillPaint)
        }
    }

    private fun wrapCaptionLines(text: String, maxCharsPerLine: Int): List<String> {
        if (text.length <= maxCharsPerLine) return listOf(text)
        val words = text.split(" ").filter { it.isNotBlank() }
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxCharsPerLine) {
                current.append(' ').append(word)
            } else {
                lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines.take(2)
    }
}
