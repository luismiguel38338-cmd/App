package com.example.whatsapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.BuildConfig
import java.io.File

/**
 * Puente de integración oficial con WhatsApp:
 * 1) Añade packs completos (3 a 30 stickers) mediante ENABLE_STICKER_PACK.
 * 2) Ejecuta el flujo honesto de «Compartir con audio» en 2 toques (sticker + nota de voz).
 */
object WhatsAppBridge {

    private const val ACTION_ENABLE_STICKER_PACK = "com.whatsapp.intent.action.ENABLE_STICKER_PACK"
    private const val EXTRA_STICKER_PACK_ID = "sticker_pack_id"
    private const val EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority"
    private const val EXTRA_STICKER_PACK_NAME = "sticker_pack_name"

    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    fun fileProviderUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
    }

    fun isWhatsAppInstalled(context: Context): Boolean {
        return resolveWhatsAppPackage(context) != null
    }

    private fun resolveWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        for (pkg in listOf(WHATSAPP_PACKAGE, WHATSAPP_BUSINESS_PACKAGE)) {
            try {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                return pkg
            } catch (_: Exception) {
                // Intentar compatibilidad con APIs anteriores
                try {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                    return pkg
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    /**
     * Lanza el intent oficial de WhatsApp para importar un pack de 3 a 30 stickers.
     */
    fun addPackToWhatsApp(
        context: Context,
        packId: String,
        packName: String,
        stickerCount: Int
    ): Result<Unit> {
        if (stickerCount < StickerContentProvider.MIN_STICKERS_PER_PACK) {
            val missing = StickerContentProvider.MIN_STICKERS_PER_PACK - stickerCount
            return Result.failure(
                IllegalStateException(
                    "WhatsApp exige mínimo 3 stickers por pack. Añade $missing más."
                )
            )
        }
        if (stickerCount > StickerContentProvider.MAX_STICKERS_PER_PACK) {
            return Result.failure(
                IllegalStateException("WhatsApp admite máximo 30 stickers por pack.")
            )
        }

        val intent = Intent(ACTION_ENABLE_STICKER_PACK).apply {
            putExtra(EXTRA_STICKER_PACK_ID, packId)
            putExtra(EXTRA_STICKER_PACK_AUTHORITY, StickerContentProvider.AUTHORITY)
            putExtra(EXTRA_STICKER_PACK_NAME, packName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(
                Intent.createChooser(intent, "Añadir pack a WhatsApp").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(
                IllegalStateException(
                    "No se encontró WhatsApp instalado en este teléfono. Puedes usar «Compartir pack»."
                )
            )
        }
    }

    /**
     * Paso 1 del flujo «Compartir con audio»: envía la imagen del sticker a WhatsApp (o selector).
     */
    fun shareStickerImage(
        context: Context,
        stickerFile: File,
        preferWhatsApp: Boolean = true
    ): Result<Unit> {
        if (!stickerFile.exists()) {
            return Result.failure(IllegalStateException("No se encontró la imagen del sticker."))
        }
        val uri = fileProviderUri(context, stickerFile)
        val waPkg = if (preferWhatsApp) resolveWhatsAppPackage(context) else null

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/webp"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (waPkg != null) setPackage(waPkg)
        }

        return try {
            val launchIntent = if (waPkg != null) {
                intent
            } else {
                Intent.createChooser(intent, "Enviar sticker")
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("No se pudo abrir la app para compartir el sticker."))
        }
    }

    /**
     * Paso 2 del flujo «Compartir con audio»: envía el archivo de audio emparejado como nota de voz/audio.
     */
    fun sharePairedAudio(
        context: Context,
        audioFile: File,
        preferWhatsApp: Boolean = true
    ): Result<Unit> {
        if (!audioFile.exists()) {
            return Result.failure(IllegalStateException("Este sticker no tiene un audio guardado."))
        }
        val uri = fileProviderUri(context, audioFile)
        val waPkg = if (preferWhatsApp) resolveWhatsAppPackage(context) else null

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (waPkg != null) setPackage(waPkg)
        }

        return try {
            val launchIntent = if (waPkg != null) {
                intent
            } else {
                Intent.createChooser(intent, "Enviar audio del sticker")
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("No se pudo abrir la app para enviar el audio."))
        }
    }

    /**
     * Comparte un pack completo empaquetado en ZIP mediante el selector del sistema.
     */
    fun sharePackZip(context: Context, zipFile: File, packName: String): Result<Unit> {
        if (!zipFile.exists()) {
            return Result.failure(IllegalStateException("No se pudo preparar el archivo del pack."))
        }
        val uri = fileProviderUri(context, zipFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Pack $packName — Stickers con Audio")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(
                Intent.createChooser(intent, "Compartir pack «$packName»").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            Result.success(Unit)
        } catch (_: Exception) {
            Result.failure(IllegalStateException("No se encontró ninguna aplicación para compartir."))
        }
    }
}
