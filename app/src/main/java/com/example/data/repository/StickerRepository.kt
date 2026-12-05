package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.db.PackStickerCrossRef
import com.example.data.db.PackWithStickers
import com.example.data.db.StickerDao
import com.example.data.db.StickerEntity
import com.example.data.db.StickerPackEntity
import com.example.media.StickerImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Repositorio único de datos locales (Room + archivos propios de stickers, audios y backups).
 * No requiere internet ni servidores externos.
 */
class StickerRepository(
    private val context: Context,
    private val dao: StickerDao
) {
    private val stickersDir = File(context.filesDir, "stickers").apply { mkdirs() }
    private val audiosDir = File(context.filesDir, "audios").apply { mkdirs() }
    private val traysDir = File(context.filesDir, "trays").apply { mkdirs() }
    private val recentPhotosDir = File(context.filesDir, "recent_photos").apply { mkdirs() }

    val allStickers: Flow<List<StickerEntity>> = dao.getAllStickers()
    val allPacksWithStickers: Flow<List<PackWithStickers>> = dao.getAllPacksWithStickers()

    fun observeSticker(stickerId: String): Flow<StickerEntity?> = dao.getStickerById(stickerId)
    fun observePack(packId: String): Flow<PackWithStickers?> = dao.getPackWithStickers(packId)

    fun newStickerFile(stickerId: String): File = File(stickersDir, "$stickerId.webp")
    fun newAudioFile(stickerId: String): File = File(audiosDir, "$stickerId.m4a")
    fun newTrayFile(packId: String): File = File(traysDir, "$packId.png")

    /**
     * Crea un pack inicial si el usuario aún no tiene ninguno al abrir la app por primera vez.
     */
    suspend fun ensureDefaultPackExists() = withContext(Dispatchers.IO) {
        if (dao.getPackCount() == 0) {
            val packId = "pack_inicial"
            val trayFile = newTrayFile(packId)
            StickerImageProcessor.generateDefaultTrayIcon(trayFile)
            dao.insertPack(
                StickerPackEntity(
                    id = packId,
                    name = "Mi Primer Pack",
                    publisher = "LM Produce",
                    trayImagePath = trayFile.absolutePath
                )
            )
        }
    }

    /**
     * Guarda una foto reciente seleccionada o capturada para mostrarla en la cuadrícula «Recientes».
     */
    suspend fun saveRecentPhotoFromUri(uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            recentPhotosDir.mkdirs()
            val dest = File(recentPhotosDir, "foto_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            // Mantener como máximo las 18 fotos recientes para ahorrar espacio
            val sorted = recentPhotosDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
            sorted.drop(18).forEach { it.delete() }
            dest
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getRecentPhotoFiles(): List<File> = withContext(Dispatchers.IO) {
        recentPhotosDir.listFiles()
            ?.filter { it.isFile && it.length() > 0 }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    /**
     * Guarda un sticker y su audio emparejado, y lo añade al pack indicado (si hay espacio < 30).
     */
    suspend fun saveStickerAndAssignToPack(
        sticker: StickerEntity,
        targetPackId: String?
    ) = withContext(Dispatchers.IO) {
        dao.insertSticker(sticker)
        val packId = targetPackId ?: dao.getAllPacksSync().firstOrNull()?.id
        if (packId != null) {
            val count = dao.getStickerCountInPack(packId)
            if (count < 30) {
                dao.insertCrossRef(
                    PackStickerCrossRef(
                        packId = packId,
                        stickerId = sticker.id,
                        position = count
                    )
                )
                val pack = dao.getPackByIdSync(packId)
                if (pack != null) {
                    // Actualizar icono de bandeja con el primer sticker del pack si aún no se personalizó
                    val stickersInPack = dao.getStickersForPackSync(packId)
                    if (stickersInPack.size == 1) {
                        StickerImageProcessor.generateTrayIconFromSticker(
                            File(sticker.imagePath),
                            File(pack.trayImagePath)
                        )
                    }
                    dao.updatePack(pack.copy(updatedAt = System.currentTimeMillis()))
                }
            }
        }
    }

    suspend fun createPack(name: String): StickerPackEntity = withContext(Dispatchers.IO) {
        val packId = UUID.randomUUID().toString().replace("-", "").take(16)
        val trayFile = newTrayFile(packId)
        StickerImageProcessor.generateDefaultTrayIcon(trayFile)
        val pack = StickerPackEntity(
            id = packId,
            name = name.trim().ifEmpty { "Nuevo Pack" },
            publisher = "LM Produce",
            trayImagePath = trayFile.absolutePath
        )
        dao.insertPack(pack)
        pack
    }

    suspend fun renamePack(packId: String, newName: String) = withContext(Dispatchers.IO) {
        val existing = dao.getPackByIdSync(packId) ?: return@withContext
        dao.updatePack(
            existing.copy(
                name = newName.trim().ifEmpty { existing.name },
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePack(packId: String) = withContext(Dispatchers.IO) {
        val pack = dao.getPackByIdSync(packId)
        dao.deletePackById(packId)
        pack?.trayImagePath?.let { File(it).delete() }
    }

    suspend fun addStickerToPack(packId: String, stickerId: String): Boolean =
        withContext(Dispatchers.IO) {
            val count = dao.getStickerCountInPack(packId)
            if (count >= 30) return@withContext false
            dao.insertCrossRef(PackStickerCrossRef(packId = packId, stickerId = stickerId, position = count))
            val pack = dao.getPackByIdSync(packId)
            if (pack != null) {
                if (count == 0) {
                    dao.getStickerOnce(stickerId)?.let { st ->
                        StickerImageProcessor.generateTrayIconFromSticker(
                            File(st.imagePath),
                            File(pack.trayImagePath)
                        )
                    }
                }
                dao.updatePack(pack.copy(updatedAt = System.currentTimeMillis()))
            }
            true
        }

    suspend fun removeStickerFromPack(packId: String, stickerId: String) =
        withContext(Dispatchers.IO) {
            dao.removeStickerFromPack(packId, stickerId)
            val pack = dao.getPackByIdSync(packId)
            if (pack != null) {
                dao.updatePack(pack.copy(updatedAt = System.currentTimeMillis()))
            }
        }

    suspend fun deleteStickerPermanently(sticker: StickerEntity) = withContext(Dispatchers.IO) {
        dao.deleteStickerById(sticker.id)
        File(sticker.imagePath).delete()
        sticker.audioPath?.let { File(it).delete() }
    }

    /**
     * Borra archivos temporales de caché (capturas de cámara, audios sin guardar, exportaciones).
     * Devuelve los bytes liberados.
     */
    suspend fun clearTemporaryCache(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        fun cleanDir(dir: File) {
            dir.listFiles()?.forEach { f ->
                if (f.isDirectory) {
                    cleanDir(f)
                    f.delete()
                } else {
                    freed += f.length()
                    f.delete()
                }
            }
        }
        cleanDir(context.cacheDir)
        freed
    }

    /**
     * Crea un archivo ZIP con un pack (stickers WebP + audios emparejados) para compartirlo.
     */
    suspend fun createPackShareZip(packId: String): File? = withContext(Dispatchers.IO) {
        val pack = dao.getPackByIdSync(packId) ?: return@withContext null
        val stickers = dao.getStickersForPackSync(packId)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = pack.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
        val zipFile = File(exportDir, "${safeName}_StickersConAudio.zip")

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            stickers.forEachIndexed { idx, sticker ->
                val webp = File(sticker.imagePath)
                if (webp.exists()) {
                    zos.putNextEntry(ZipEntry("sticker_${idx + 1}.webp"))
                    FileInputStream(webp).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
                sticker.audioPath?.let { ap ->
                    val audioFile = File(ap)
                    if (audioFile.exists()) {
                        zos.putNextEntry(ZipEntry("audio_${idx + 1}.m4a"))
                        FileInputStream(audioFile).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
        }
        zipFile
    }

    /**
     * Exporta una copia de seguridad completa (.zip) con manifiesto JSON, stickers, audios y packs.
     */
    suspend fun exportBackupToUri(destUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val stickers = dao.getAllStickersSync()
            val packs = dao.getAllPacksSync()
            val crossRefs = dao.getAllCrossRefsSync()

            val manifest = JSONObject().apply {
                put("version", 1)
                put("brand", "LM Produce")
                put("stickers", JSONArray().apply {
                    stickers.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("caption", s.caption)
                            put("emoji", s.emoji)
                            put("audioDurationMs", s.audioDurationMs)
                            put("hasAudio", s.hasAudio)
                            put("createdAt", s.createdAt)
                        })
                    }
                })
                put("packs", JSONArray().apply {
                    packs.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("publisher", p.publisher)
                            put("createdAt", p.createdAt)
                            put("updatedAt", p.updatedAt)
                        })
                    }
                })
                put("crossRefs", JSONArray().apply {
                    crossRefs.forEach { c ->
                        put(JSONObject().apply {
                            put("packId", c.packId)
                            put("stickerId", c.stickerId)
                            put("position", c.position)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(destUri)?.use { out ->
                ZipOutputStream(BufferedOutputStream(out)).use { zos ->
                    zos.putNextEntry(ZipEntry("manifest.json"))
                    zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    stickers.forEach { s ->
                        val img = File(s.imagePath)
                        if (img.exists()) {
                            zos.putNextEntry(ZipEntry("stickers/${s.id}.webp"))
                            FileInputStream(img).use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                        s.audioPath?.let { ap ->
                            val aud = File(ap)
                            if (aud.exists()) {
                                zos.putNextEntry(ZipEntry("audios/${s.id}.m4a"))
                                FileInputStream(aud).use { it.copyTo(zos) }
                                zos.closeEntry()
                            }
                        }
                    }

                    packs.forEach { p ->
                        val tray = File(p.trayImagePath)
                        if (tray.exists()) {
                            zos.putNextEntry(ZipEntry("trays/${p.id}.png"))
                            FileInputStream(tray).use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("No se pudo escribir el archivo"))

            Result.success(packs.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Restaura una copia de seguridad (.zip) generada por la app.
     */
    suspend fun importBackupFromUri(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        try {
            var manifestJson: String? = null
            val tmpExtract = File(context.cacheDir, "restore_${System.currentTimeMillis()}").apply {
                mkdirs()
            }

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory && !name.contains("..")) {
                            if (name == "manifest.json") {
                                manifestJson = zis.readBytes().toString(Charsets.UTF_8)
                            } else {
                                val outFile = File(tmpExtract, name)
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    zis.copyTo(fos)
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            val jsonStr = manifestJson
                ?: return@withContext Result.failure(IllegalArgumentException("Copia de seguridad inválida"))
            val root = JSONObject(jsonStr)

            val stickerArr = root.optJSONArray("stickers") ?: JSONArray()
            val packArr = root.optJSONArray("packs") ?: JSONArray()
            val refArr = root.optJSONArray("crossRefs") ?: JSONArray()

            for (i in 0 until stickerArr.length()) {
                val obj = stickerArr.getJSONObject(i)
                val id = obj.getString("id")
                val srcImg = File(tmpExtract, "stickers/$id.webp")
                if (!srcImg.exists()) continue
                val destImg = newStickerFile(id)
                srcImg.copyTo(destImg, overwrite = true)

                val srcAud = File(tmpExtract, "audios/$id.m4a")
                val destAudPath = if (srcAud.exists()) {
                    val destAud = newAudioFile(id)
                    srcAud.copyTo(destAud, overwrite = true)
                    destAud.absolutePath
                } else null

                dao.insertSticker(
                    StickerEntity(
                        id = id,
                        imagePath = destImg.absolutePath,
                        audioPath = destAudPath,
                        audioDurationMs = obj.optLong("audioDurationMs", 0L),
                        caption = obj.optString("caption", ""),
                        emoji = obj.optString("emoji", "😂"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until packArr.length()) {
                val obj = packArr.getJSONObject(i)
                val id = obj.getString("id")
                val destTray = newTrayFile(id)
                val srcTray = File(tmpExtract, "trays/$id.png")
                if (srcTray.exists()) {
                    srcTray.copyTo(destTray, overwrite = true)
                } else {
                    StickerImageProcessor.generateDefaultTrayIcon(destTray)
                }
                dao.insertPack(
                    StickerPackEntity(
                        id = id,
                        name = obj.getString("name"),
                        publisher = obj.optString("publisher", "LM Produce"),
                        trayImagePath = destTray.absolutePath,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until refArr.length()) {
                val obj = refArr.getJSONObject(i)
                dao.insertCrossRef(
                    PackStickerCrossRef(
                        packId = obj.getString("packId"),
                        stickerId = obj.getString("stickerId"),
                        position = obj.optInt("position", 0)
                    )
                )
            }

            tmpExtract.deleteRecursively()
            Result.success(packArr.length())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
