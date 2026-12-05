package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.PackWithStickers
import com.example.data.db.StickerEntity
import com.example.data.prefs.AppSettings
import com.example.data.prefs.SettingsRepository
import com.example.data.repository.StickerRepository
import com.example.media.AudioEngine
import com.example.media.AudioUiState
import com.example.media.CropShape
import com.example.media.EraserStroke
import com.example.media.StickerEditConfig
import com.example.media.StickerImageProcessor
import com.example.media.StickerTextFont
import com.example.whatsapp.WhatsAppBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Estado del editor de stickers (Pantalla 4) y borrador hacia la pantalla de audio (Pantalla 5).
 */
data class StickerEditorState(
    val sourceUri: Uri? = null,
    val sourceBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val config: StickerEditConfig = StickerEditConfig(),
    val pendingStickerId: String = "",
    val pendingStickerFile: File? = null,
    val pendingAudioFile: File? = null,
    val pendingAudioDurationMs: Long = 0L,
    val selectedTargetPackId: String? = null
)

/**
 * ViewModel central de Stickers con Audio (LM Produce).
 * Coordina Room, DataStore, procesamiento WebP en corrutinas, AudioEngine y WhatsAppBridge.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val ctx = application.applicationContext
    private val db = AppDatabase.getInstance(ctx)
    private val repository = StickerRepository(ctx, db.stickerDao())
    private val settingsRepository = SettingsRepository(ctx)
    val audioEngine = AudioEngine(ctx)

    val stickers: StateFlow<List<StickerEntity>> = repository.allStickers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val packs: StateFlow<List<PackWithStickers>> = repository.allPacksWithStickers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val audioState: StateFlow<AudioUiState> = audioEngine.state

    private val _recentPhotos = MutableStateFlow<List<File>>(emptyList())
    val recentPhotos: StateFlow<List<File>> = _recentPhotos.asStateFlow()

    private val _editorState = MutableStateFlow(StickerEditorState())
    val editorState: StateFlow<StickerEditorState> = _editorState.asStateFlow()

    private val _processingMessage = MutableStateFlow<String?>(null)
    val processingMessage: StateFlow<String?> = _processingMessage.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var previewRenderJob: Job? = null

    init {
        preloadData()
    }

    fun preloadData() {
        viewModelScope.launch {
            repository.ensureDefaultPackExists()
            _recentPhotos.value = repository.getRecentPhotoFiles()
        }
    }

    fun refreshRecentPhotos() {
        viewModelScope.launch {
            _recentPhotos.value = repository.getRecentPhotoFiles()
        }
    }

    fun observeSticker(stickerId: String): Flow<StickerEntity?> = repository.observeSticker(stickerId)
    fun observePack(packId: String): Flow<PackWithStickers?> = repository.observePack(packId)

    /**
     * Carga la foto seleccionada desde cámara, galería o recientes y prepara el editor.
     */
    fun loadPhotoIntoEditor(uri: Uri, saveAsRecent: Boolean = true, onLoaded: () -> Unit) {
        viewModelScope.launch {
            _processingMessage.value = "Preparando foto..."
            try {
                if (saveAsRecent) {
                    repository.saveRecentPhotoFromUri(uri)
                    _recentPhotos.value = repository.getRecentPhotoFiles()
                }
                val bmp = StickerImageProcessor.loadSourceBitmap(ctx, uri)
                if (bmp == null) {
                    _snackbarEvents.emit("No se pudo abrir la foto seleccionada.")
                    return@launch
                }
                val initialConfig = StickerEditConfig()
                val preview = StickerImageProcessor.renderStickerBitmap(ctx, bmp, initialConfig)
                val firstPackId = packs.value.firstOrNull()?.pack?.id

                _editorState.value = StickerEditorState(
                    sourceUri = uri,
                    sourceBitmap = bmp,
                    previewBitmap = preview,
                    config = initialConfig,
                    selectedTargetPackId = firstPackId
                )
                onLoaded()
            } catch (_: Exception) {
                _snackbarEvents.emit("Error al cargar la imagen.")
            } finally {
                _processingMessage.value = null
            }
        }
    }

    fun updateEditConfig(transform: (StickerEditConfig) -> StickerEditConfig) {
        val current = _editorState.value
        val newConfig = transform(current.config)
        _editorState.value = current.copy(config = newConfig)
        schedulePreviewRefresh()
    }

    fun setCropShape(shape: CropShape) = updateEditConfig { it.copy(cropShape = shape) }
    fun setCaption(text: String) = updateEditConfig { it.copy(caption = text) }
    fun setTextFont(font: StickerTextFont) = updateEditConfig { it.copy(textFont = font) }
    fun setTextColor(colorArgb: Int) = updateEditConfig { it.copy(textColorArgb = colorArgb) }
    fun setBrightness(value: Float) = updateEditConfig { it.copy(brightness = value) }
    fun setContrast(value: Float) = updateEditConfig { it.copy(contrast = value) }
    fun setAutoRemoveBgStrength(value: Float) = updateEditConfig { it.copy(autoRemoveBgStrength = value) }
    fun setScaleAndOffset(scale: Float, offsetX: Float, offsetY: Float) =
        updateEditConfig { it.copy(scale = scale, offsetX = offsetX, offsetY = offsetY) }

    fun addEraserStroke(stroke: EraserStroke) {
        updateEditConfig { it.copy(eraserStrokes = it.eraserStrokes + stroke) }
    }

    fun undoLastEraserStroke() {
        updateEditConfig {
            if (it.eraserStrokes.isEmpty()) it
            else it.copy(eraserStrokes = it.eraserStrokes.dropLast(1))
        }
    }

    fun clearBackgroundEdits() {
        updateEditConfig { it.copy(autoRemoveBgStrength = 0f, eraserStrokes = emptyList()) }
    }

    private fun schedulePreviewRefresh() {
        val source = _editorState.value.sourceBitmap ?: return
        val config = _editorState.value.config
        previewRenderJob?.cancel()
        previewRenderJob = viewModelScope.launch {
            delay(50L)
            val rendered = StickerImageProcessor.renderStickerBitmap(ctx, source, config)
            _editorState.value = _editorState.value.copy(previewBitmap = rendered)
        }
    }

    /**
     * Genera el archivo WebP 512x512 definitivo en segundo plano y pasa a la pantalla de audio.
     */
    fun exportStickerAndGoToAudio(onReady: () -> Unit) {
        val state = _editorState.value
        val source = state.sourceBitmap ?: return
        viewModelScope.launch {
            _processingMessage.value = "Creando sticker WebP 512×512..."
            try {
                audioEngine.stopPlayback()
                val stickerId = UUID.randomUUID().toString().replace("-", "").take(16)
                val finalBitmap = StickerImageProcessor.renderStickerBitmap(ctx, source, state.config)
                val destFile = repository.newStickerFile(stickerId)
                StickerImageProcessor.saveStickerWebP(
                    bitmap = finalBitmap,
                    destFile = destFile,
                    highQuality = settings.value.maxStickerQuality
                )
                if (settings.value.saveCopyToGallery) {
                    StickerImageProcessor.saveStickerCopyToGallery(ctx, destFile)
                }
                _editorState.value = state.copy(
                    previewBitmap = finalBitmap,
                    pendingStickerId = stickerId,
                    pendingStickerFile = destFile,
                    pendingAudioFile = null,
                    pendingAudioDurationMs = 0L
                )
                onReady()
            } catch (_: Exception) {
                _snackbarEvents.emit("No se pudo generar el sticker.")
            } finally {
                _processingMessage.value = null
            }
        }
    }

    // --- Grabación, escucha e importación de audio (Pantalla 5) ---

    fun toggleRecording() {
        if (audioState.value.isRecording) {
            val result = audioEngine.stopRecording()
            if (result != null) {
                _editorState.value = _editorState.value.copy(
                    pendingAudioFile = result.first,
                    pendingAudioDurationMs = result.second
                )
            }
            return
        }

        val stickerId = _editorState.value.pendingStickerId.ifBlank {
            UUID.randomUUID().toString().replace("-", "").take(12)
        }
        val audioFile = repository.newAudioFile(stickerId)
        val maxSec = settings.value.maxAudioDurationSec
        audioEngine.startRecording(
            scope = viewModelScope,
            destFile = audioFile,
            maxDurationSec = maxSec,
            onAutoStopped = { file, durationMs ->
                _editorState.value = _editorState.value.copy(
                    pendingAudioFile = file,
                    pendingAudioDurationMs = durationMs
                )
                viewModelScope.launch {
                    _snackbarEvents.emit("Grabación completada ($maxSec s máx.)")
                }
            },
            onError = { msg ->
                viewModelScope.launch { _snackbarEvents.emit(msg) }
            }
        )
    }

    fun playPendingAudio() {
        val file = _editorState.value.pendingAudioFile ?: return
        audioEngine.playAudio(
            scope = viewModelScope,
            audioFile = file,
            stickerId = "pending",
            maxDurationMs = settings.value.maxAudioDurationSec * 1000L,
            onError = { msg -> viewModelScope.launch { _snackbarEvents.emit(msg) } }
        )
    }

    fun clearPendingAudio() {
        audioEngine.stopPlayback()
        _editorState.value.pendingAudioFile?.delete()
        _editorState.value = _editorState.value.copy(
            pendingAudioFile = null,
            pendingAudioDurationMs = 0L
        )
    }

    fun importAudioFromPhone(uri: Uri) {
        val stickerId = _editorState.value.pendingStickerId.ifBlank {
            UUID.randomUUID().toString().replace("-", "").take(12)
        }
        val destFile = repository.newAudioFile(stickerId)
        val maxSec = settings.value.maxAudioDurationSec

        viewModelScope.launch {
            _processingMessage.value = "Preparando audio (máx. $maxSec s)..."
            val res = audioEngine.importAndTrimAudio(uri, destFile, maxSec)
            _processingMessage.value = null
            res.onSuccess { (file, durationMs) ->
                _editorState.value = _editorState.value.copy(
                    pendingAudioFile = file,
                    pendingAudioDurationMs = durationMs
                )
                _snackbarEvents.emit("Audio cargado (${(durationMs / 1000.0).let { String.format("%.1f", it) }} s)")
            }.onFailure {
                _snackbarEvents.emit("No se pudo importar el archivo de audio.")
            }
        }
    }

    fun selectTargetPack(packId: String) {
        _editorState.value = _editorState.value.copy(selectedTargetPackId = packId)
    }

    fun saveCompletedSticker(onSaved: (stickerId: String) -> Unit) {
        val state = _editorState.value
        val stickerFile = state.pendingStickerFile ?: return
        val stickerId = state.pendingStickerId.ifBlank { return }

        viewModelScope.launch {
            if (audioState.value.isRecording) {
                val res = audioEngine.stopRecording()
                if (res != null) {
                    _editorState.value = _editorState.value.copy(
                        pendingAudioFile = res.first,
                        pendingAudioDurationMs = res.second
                    )
                }
            }
            audioEngine.stopPlayback()
            _processingMessage.value = "Guardando sticker con audio..."

            val currentAudio = _editorState.value.pendingAudioFile
            val currentDuration = _editorState.value.pendingAudioDurationMs

            val entity = StickerEntity(
                id = stickerId,
                imagePath = stickerFile.absolutePath,
                audioPath = currentAudio?.takeIf { it.exists() }?.absolutePath,
                audioDurationMs = if (currentAudio != null) currentDuration else 0L,
                caption = state.config.caption.trim(),
                emoji = "😂"
            )
            repository.saveStickerAndAssignToPack(entity, state.selectedTargetPackId)
            _processingMessage.value = null
            _snackbarEvents.emit(
                if (entity.hasAudio) "Sticker con audio guardado" else "Sticker guardado"
            )
            onSaved(stickerId)
        }
    }

    // --- Reproducción rápida y acciones de Packs ---

    fun togglePlayStickerAudio(sticker: StickerEntity) {
        val path = sticker.audioPath ?: return
        audioEngine.playAudio(
            scope = viewModelScope,
            audioFile = File(path),
            stickerId = sticker.id,
            maxDurationMs = settings.value.maxAudioDurationSec * 1000L,
            onError = { msg -> viewModelScope.launch { _snackbarEvents.emit(msg) } }
        )
    }

    fun stopAudio() = audioEngine.stopPlayback()

    fun deleteSticker(sticker: StickerEntity) {
        viewModelScope.launch {
            if (audioState.value.playingStickerId == sticker.id) {
                audioEngine.stopPlayback()
            }
            repository.deleteStickerPermanently(sticker)
            _snackbarEvents.emit("Sticker eliminado")
        }
    }

    fun createPack(name: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val pack = repository.createPack(name)
            _snackbarEvents.emit("Pack «${pack.name}» creado")
            onCreated(pack.id)
        }
    }

    fun renamePack(packId: String, newName: String) {
        viewModelScope.launch {
            repository.renamePack(packId, newName)
            _snackbarEvents.emit("Nombre del pack actualizado")
        }
    }

    fun deletePack(packId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePack(packId)
            _snackbarEvents.emit("Pack eliminado")
            onDeleted()
        }
    }

    fun addStickerToPack(packId: String, stickerId: String) {
        viewModelScope.launch {
            val added = repository.addStickerToPack(packId, stickerId)
            if (added) {
                _snackbarEvents.emit("Sticker añadido al pack")
            } else {
                _snackbarEvents.emit("El pack ya tiene el máximo de 30 stickers")
            }
        }
    }

    fun removeStickerFromPack(packId: String, stickerId: String) {
        viewModelScope.launch {
            repository.removeStickerFromPack(packId, stickerId)
            _snackbarEvents.emit("Sticker quitado del pack")
        }
    }

    fun addPackToWhatsApp(packWithStickers: PackWithStickers) {
        val result = WhatsAppBridge.addPackToWhatsApp(
            context = ctx,
            packId = packWithStickers.pack.id,
            packName = packWithStickers.pack.name,
            stickerCount = packWithStickers.stickers.size
        )
        result.onFailure { err ->
            viewModelScope.launch {
                _snackbarEvents.emit(err.message ?: "No se pudo añadir el pack a WhatsApp")
            }
        }
    }

    fun sharePackZip(packWithStickers: PackWithStickers) {
        if (packWithStickers.stickers.isEmpty()) {
            viewModelScope.launch {
                _snackbarEvents.emit("El pack está vacío. Añade al menos un sticker.")
            }
            return
        }
        viewModelScope.launch {
            _processingMessage.value = "Empaquetando pack..."
            val zip = repository.createPackShareZip(packWithStickers.pack.id)
            _processingMessage.value = null
            if (zip == null) {
                _snackbarEvents.emit("No se pudo preparar el pack para compartir.")
                return@launch
            }
            if (settings.value.soundOnShare) audioEngine.playShareCueSound()
            WhatsAppBridge.sharePackZip(ctx, zip, packWithStickers.pack.name)
                .onFailure { err ->
                    _snackbarEvents.emit(err.message ?: "Error al compartir el pack")
                }
        }
    }

    // --- Compartir con audio (Pantalla 7: flujo en 2 toques) ---

    fun shareStep1Sticker(sticker: StickerEntity, preferWhatsApp: Boolean = true): Boolean {
        if (settings.value.soundOnShare) audioEngine.playShareCueSound()
        val result = WhatsAppBridge.shareStickerImage(
            context = ctx,
            stickerFile = File(sticker.imagePath),
            preferWhatsApp = preferWhatsApp
        )
        result.onFailure { err ->
            viewModelScope.launch {
                _snackbarEvents.emit(err.message ?: "No se pudo enviar el sticker")
            }
        }
        return result.isSuccess
    }

    fun shareStep2Audio(sticker: StickerEntity, preferWhatsApp: Boolean = true): Boolean {
        val path = sticker.audioPath ?: return false
        if (settings.value.soundOnShare) audioEngine.playShareCueSound()
        val result = WhatsAppBridge.sharePairedAudio(
            context = ctx,
            audioFile = File(path),
            preferWhatsApp = preferWhatsApp
        )
        result.onFailure { err ->
            viewModelScope.launch {
                _snackbarEvents.emit(err.message ?: "No se pudo enviar el audio")
            }
        }
        return result.isSuccess
    }

    // --- Ajustes (Pantalla 8) ---

    fun setMaxStickerQuality(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMaxStickerQuality(enabled) }
    }

    fun setSaveCopyToGallery(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSaveCopyToGallery(enabled) }
    }

    fun setSoundOnShare(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundOnShare(enabled) }
    }

    fun setMaxAudioDurationSec(seconds: Int) {
        viewModelScope.launch { settingsRepository.setMaxAudioDurationSec(seconds) }
    }

    fun clearCache() {
        viewModelScope.launch {
            val bytes = repository.clearTemporaryCache()
            val kb = (bytes / 1024L).coerceAtLeast(0L)
            _snackbarEvents.emit("Caché borrada ($kb KB liberados)")
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _processingMessage.value = "Exportando copia de seguridad..."
            val res = repository.exportBackupToUri(uri)
            _processingMessage.value = null
            res.onSuccess { count ->
                _snackbarEvents.emit("Copia guardada ($count packs respaldados)")
            }.onFailure {
                _snackbarEvents.emit("No se pudo exportar la copia de seguridad")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            _processingMessage.value = "Restaurando copia de seguridad..."
            val res = repository.importBackupFromUri(uri)
            _processingMessage.value = null
            res.onSuccess { count ->
                _snackbarEvents.emit("Copia restaurada ($count packs importados)")
            }.onFailure {
                _snackbarEvents.emit("El archivo no es una copia de seguridad válida")
            }
        }
    }

    /**
     * Crea un archivo temporal para capturar foto con la cámara y devuelve su Uri de FileProvider.
     */
    fun createCameraCaptureUri(): Uri {
        val camDir = File(ctx.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(camDir, "captura_${System.currentTimeMillis()}.jpg")
        return WhatsAppBridge.fileProviderUri(ctx, photoFile)
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
