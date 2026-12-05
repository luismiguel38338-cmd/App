package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.db.PackStickerCrossRef
import com.example.data.db.StickerEntity
import com.example.data.db.StickerPackEntity
import com.example.media.CropShape
import com.example.media.StickerEditConfig
import com.example.media.StickerImageProcessor
import com.example.whatsapp.StickerContentProvider
import com.example.whatsapp.WhatsAppBridge
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Pruebas unitarias y Robolectric para «Stickers con Audio» (LM Produce).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `nombre de la app coincide con Stickers con Audio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Stickers con Audio", context.getString(R.string.app_name))
        assertEquals("com.lmproduce.stickersaudio", context.packageName)
    }

    @Test
    fun `procesador genera sticker 512x512 transparente con borde blanco y WebP`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
        }
        val rendered = StickerImageProcessor.renderStickerBitmap(
            context = context,
            source = source,
            config = StickerEditConfig(
                cropShape = CropShape.CIRCLE,
                caption = "JAJAJA"
            )
        )
        assertEquals(512, rendered.width)
        assertEquals(512, rendered.height)
        // La esquina (0,0) debe ser transparente para cumplir el formato sticker
        assertEquals(0, Color.alpha(rendered.getPixel(0, 0)))

        val outFile = File(context.cacheDir, "test_sticker.webp")
        StickerImageProcessor.saveStickerWebP(rendered, outFile, highQuality = true)
        assertTrue(outFile.exists() && outFile.length() > 0L)

        val trayFile = File(context.cacheDir, "test_tray.png")
        StickerImageProcessor.generateDefaultTrayIcon(trayFile)
        assertTrue(trayFile.exists() && trayFile.length() > 0L)
    }

    @Test
    fun `whatsapp bridge exige minimo 3 stickers por pack`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = WhatsAppBridge.addPackToWhatsApp(
            context = context,
            packId = "pack_test",
            packName = "Risas",
            stickerCount = 2
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("3 stickers") == true)
    }

    @Test
    fun `base de datos Room guarda pareja sticker y audio en pack`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.stickerDao()

        val pack = StickerPackEntity(
            id = "p1",
            name = "Risas RD",
            publisher = "LM Produce",
            trayImagePath = "/tmp/tray.png"
        )
        dao.insertPack(pack)

        val stickerWithAudio = StickerEntity(
            id = "s1",
            imagePath = "/tmp/s1.webp",
            audioPath = "/tmp/s1.m4a",
            audioDurationMs = 3400L,
            caption = "NO PUEDE SER"
        )
        val stickerWithoutAudio = StickerEntity(
            id = "s2",
            imagePath = "/tmp/s2.webp",
            audioPath = null
        )
        dao.insertSticker(stickerWithAudio)
        dao.insertSticker(stickerWithoutAudio)
        dao.insertCrossRef(PackStickerCrossRef("p1", "s1", 0))
        dao.insertCrossRef(PackStickerCrossRef("p1", "s2", 1))

        val loaded = dao.getStickersForPackSync("p1")
        assertEquals(2, loaded.size)
        assertTrue(loaded[0].hasAudio)
        assertFalse(loaded[1].hasAudio)
        db.close()
    }

    @Test
    fun `sticker content provider expone mime types oficiales`() {
        val provider = Robolectric.setupContentProvider(
            StickerContentProvider::class.java,
            StickerContentProvider.AUTHORITY
        )
        assertNotNull(provider)
        val metadataType = provider.getType(
            Uri.parse("content://${StickerContentProvider.AUTHORITY}/metadata")
        )
        assertTrue(metadataType?.contains("metadata") == true)

        val assetType = provider.getType(
            Uri.parse("content://${StickerContentProvider.AUTHORITY}/stickers_asset/p1/s1.webp")
        )
        assertEquals("image/webp", assetType)
    }
}
