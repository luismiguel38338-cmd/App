package com.example.whatsapp

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.BuildConfig
import com.example.data.db.AppDatabase
import com.example.data.db.StickerPackEntity
import java.io.File
import java.io.FileNotFoundException

/**
 * ContentProvider oficial compatible con el sistema de stickers de WhatsApp.
 * Expone los packs válidos (de 3 a 30 stickers WebP 512x512 y tray icon 96x96 PNG)
 * mediante las rutas estándar: metadata, metadata/<id>, stickers/<id> y stickers_asset/<id>/<archivo>.
 */
class StickerContentProvider : ContentProvider() {

    companion object {
        const val AUTHORITY = "${BuildConfig.APPLICATION_ID}.stickercontentprovider"

        const val STICKER_PACK_IDENTIFIER_IN_QUERY = "sticker_pack_identifier"
        const val STICKER_PACK_NAME_IN_QUERY = "sticker_pack_name"
        const val STICKER_PACK_PUBLISHER_IN_QUERY = "sticker_pack_publisher"
        const val STICKER_PACK_ICON_IN_QUERY = "sticker_pack_icon"
        const val ANDROID_APP_DOWNLOAD_LINK_IN_QUERY = "android_play_store_link"
        const val IOS_APP_DOWNLOAD_LINK_IN_QUERY = "ios_app_download_link"
        const val PUBLISHER_EMAIL = "sticker_pack_publisher_email"
        const val PUBLISHER_WEBSITE = "sticker_pack_publisher_website"
        const val PRIVACY_POLICY_WEBSITE = "sticker_pack_privacy_policy_website"
        const val LICENSE_AGREEMENT_WEBSITE = "sticker_pack_license_agreement_website"
        const val IMAGE_DATA_VERSION = "image_data_version"
        const val AVOID_CACHE = "whatsapp_will_not_cache_stickers"
        const val ANIMATED_STICKER_PACK = "animated_sticker_pack"

        const val STICKER_FILE_NAME_IN_QUERY = "sticker_file_name"
        const val STICKER_FILE_EMOJI_IN_QUERY = "sticker_emoji"

        private const val METADATA_CODE = 1
        private const val METADATA_CODE_FOR_SINGLE_PACK = 2
        private const val STICKERS_CODE = 3
        private const val STICKERS_ASSET_CODE = 4

        const val MIN_STICKERS_PER_PACK = 3
        const val MAX_STICKERS_PER_PACK = 30
    }

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, "metadata", METADATA_CODE)
        addURI(AUTHORITY, "metadata/*", METADATA_CODE_FOR_SINGLE_PACK)
        addURI(AUTHORITY, "stickers/*", STICKERS_CODE)
        addURI(AUTHORITY, "stickers_asset/*/*", STICKERS_ASSET_CODE)
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val ctx = context ?: return null
        val dao = AppDatabase.getInstance(ctx).stickerDao()

        return when (uriMatcher.match(uri)) {
            METADATA_CODE -> {
                val validPacks = dao.getAllPacksSync().filter { pack ->
                    val count = dao.getStickersForPackSync(pack.id)
                        .count { File(it.imagePath).exists() }
                    count in MIN_STICKERS_PER_PACK..MAX_STICKERS_PER_PACK
                }
                buildPackMetadataCursor(validPacks, uri)
            }

            METADATA_CODE_FOR_SINGLE_PACK -> {
                val packId = uri.lastPathSegment ?: return null
                val pack = dao.getPackByIdSync(packId)
                val packs = if (pack != null) listOf(pack) else emptyList()
                buildPackMetadataCursor(packs, uri)
            }

            STICKERS_CODE -> {
                val packId = uri.lastPathSegment ?: return null
                val stickers = dao.getStickersForPackSync(packId)
                    .filter { File(it.imagePath).exists() }
                    .take(MAX_STICKERS_PER_PACK)
                val cursor = MatrixCursor(
                    arrayOf(STICKER_FILE_NAME_IN_QUERY, STICKER_FILE_EMOJI_IN_QUERY)
                )
                stickers.forEach { sticker ->
                    val fileName = File(sticker.imagePath).name
                    cursor.addRow(arrayOf<Any>(fileName, sticker.emoji.ifBlank { "😂" }))
                }
                cursor.setNotificationUri(ctx.contentResolver, uri)
                cursor
            }

            else -> throw IllegalArgumentException("URI desconocida en StickerContentProvider: $uri")
        }
    }

    private fun buildPackMetadataCursor(
        packs: List<StickerPackEntity>,
        uri: Uri
    ): Cursor {
        val cursor = MatrixCursor(
            arrayOf(
                STICKER_PACK_IDENTIFIER_IN_QUERY,
                STICKER_PACK_NAME_IN_QUERY,
                STICKER_PACK_PUBLISHER_IN_QUERY,
                STICKER_PACK_ICON_IN_QUERY,
                ANDROID_APP_DOWNLOAD_LINK_IN_QUERY,
                IOS_APP_DOWNLOAD_LINK_IN_QUERY,
                PUBLISHER_EMAIL,
                PUBLISHER_WEBSITE,
                PRIVACY_POLICY_WEBSITE,
                LICENSE_AGREEMENT_WEBSITE,
                IMAGE_DATA_VERSION,
                AVOID_CACHE,
                ANIMATED_STICKER_PACK
            )
        )
        packs.forEach { pack ->
            val trayFileName = File(pack.trayImagePath).name
            cursor.addRow(
                arrayOf<Any>(
                    pack.id,
                    pack.name,
                    pack.publisher,
                    trayFileName,
                    "",
                    "",
                    "",
                    "",
                    "",
                    "",
                    (pack.updatedAt / 1000L).coerceAtLeast(1L).toString(),
                    1, // evitar caché obsoleto cuando el usuario actualiza su pack
                    0  // pack de stickers estáticos WebP
                )
            )
        }
        context?.contentResolver?.let { cursor.setNotificationUri(it, uri) }
        return cursor
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor? {
        val pfd = openFile(uri, mode) ?: return null
        return AssetFileDescriptor(pfd, 0, AssetFileDescriptor.UNKNOWN_LENGTH)
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val ctx = context ?: throw FileNotFoundException("Contexto no disponible")
        if (uriMatcher.match(uri) != STICKERS_ASSET_CODE) {
            throw FileNotFoundException("Asset no soportado: $uri")
        }

        val segments = uri.pathSegments
        if (segments.size < 3) throw FileNotFoundException("Ruta inválida: $uri")
        val fileName = segments[2]
        if (fileName.contains("..")) throw FileNotFoundException("Nombre inválido: $fileName")

        val candidate = if (fileName.endsWith(".png", ignoreCase = true)) {
            File(File(ctx.filesDir, "trays"), fileName)
        } else {
            File(File(ctx.filesDir, "stickers"), fileName)
        }

        if (!candidate.exists()) {
            throw FileNotFoundException("No existe el archivo de sticker: ${candidate.absolutePath}")
        }
        return ParcelFileDescriptor.open(candidate, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String? {
        return when (uriMatcher.match(uri)) {
            METADATA_CODE -> "vnd.android.cursor.dir/vnd.$AUTHORITY.metadata"
            METADATA_CODE_FOR_SINGLE_PACK -> "vnd.android.cursor.item/vnd.$AUTHORITY.metadata"
            STICKERS_CODE -> "vnd.android.cursor.dir/vnd.$AUTHORITY.stickers"
            STICKERS_ASSET_CODE -> {
                val name = uri.lastPathSegment ?: ""
                if (name.endsWith(".png", ignoreCase = true)) "image/png" else "image/webp"
            }
            else -> null
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
