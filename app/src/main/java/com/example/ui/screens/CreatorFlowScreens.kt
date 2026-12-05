package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import com.example.data.db.PackWithStickers
import com.example.media.AudioUiState
import com.example.media.CropShape
import com.example.media.EraserStroke
import com.example.media.StickerEditConfig
import com.example.media.StickerTextFont
import com.example.ui.components.CheckerboardBackground
import com.example.ui.theme.BgCharcoal
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.OnWhatsAppGreen
import com.example.ui.theme.RecordRed
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenTint
import java.io.File
import java.util.Locale

/**
 * Pantalla 3: ELIGE TU FOTO
 * «Tomar foto» (cámara con permiso bajo demanda) o «Galería» (Photo Picker sin permisos amplios),
 * cuadrícula de fotos recientes y consejo visible: «Las fotos con caras salen mejor.»
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EligeTuFotoScreen(
    recentPhotos: List<File>,
    createCameraUri: () -> Uri,
    onPhotoSelected: (Uri, Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri, true)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        if (success && capturedUri != null) {
            onPhotoSelected(capturedUri, true)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraUri()
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            onShowMessage("Necesitas permitir la cámara para tomar una foto.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("screen_elige_foto"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "ELIGE TU FOTO",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("choose_photo_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Dos botones grandes: TOMAR FOTO y GALERÍA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PhotoSourceActionCard(
                    title = "TOMAR FOTO",
                    icon = Icons.Default.CameraAlt,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_take_photo"),
                    onClick = {
                        val hasCamera = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCamera) {
                            val uri = createCameraUri()
                            pendingCameraUri = uri
                            takePictureLauncher.launch(uri)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                )
                PhotoSourceActionCard(
                    title = "GALERÍA",
                    icon = Icons.Default.PhotoLibrary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_pick_gallery"),
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Recientes",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (recentPhotos.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    color = SurfaceDark,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Tus fotos usadas aparecerán aquí",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Toca «GALERÍA» para elegir cualquier foto sin conceder acceso completo al almacenamiento.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(recentPhotos, key = { it.absolutePath }) { file ->
                        Image(
                            painter = rememberAsyncImagePainter(model = file),
                            contentDescription = "Foto reciente",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(0.85f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceElevated)
                                .clickable { onPhotoSelected(Uri.fromFile(file), false) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Consejo visible del PDF
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF93CC89),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = Color(0xFF153412),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Las fotos con caras salen mejor.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF112A0E)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoSourceActionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(124.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = SurfaceDark,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, DividerSubtle, RoundedCornerShape(20.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = WhatsAppGreen,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

private enum class EditorTool {
    CROP, TEXT, BACKGROUND, BRIGHTNESS
}

/**
 * Pantalla 4: EDITOR DE STICKER
 * Vista previa sobre damero transparente con borde blanco grueso,
 * herramientas: Recortar, Texto, Fondo, Brillo, caja rápida de frase y botón «SIGUIENTE: PONER AUDIO».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditarStickerScreen(
    previewBitmap: Bitmap?,
    config: StickerEditConfig,
    onCropShapeChange: (CropShape) -> Unit,
    onScaleOffsetChange: (Float, Float, Float) -> Unit,
    onCaptionChange: (String) -> Unit,
    onTextFontChange: (StickerTextFont) -> Unit,
    onTextColorChange: (Int) -> Unit,
    onAutoBgStrengthChange: (Float) -> Unit,
    onAddEraserStroke: (EraserStroke) -> Unit,
    onUndoEraser: () -> Unit,
    onResetBg: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onNextAudio: () -> Unit,
    onBack: () -> Unit
) {
    var activeTool by remember { mutableStateOf(EditorTool.CROP) }
    var manualEraserEnabled by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val activeStrokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var currentOffsetX by remember(config.offsetX) { mutableFloatStateOf(config.offsetX) }
    var currentOffsetY by remember(config.offsetY) { mutableFloatStateOf(config.offsetY) }

    val colorSwatches = remember {
        listOf(
            AndroidColor.WHITE to Color.White,
            AndroidColor.parseColor("#FFD233") to Color(0xFFFFD233),
            AndroidColor.parseColor("#25D366") to Color(0xFF25D366),
            AndroidColor.parseColor("#FF5C8D") to Color(0xFFFF5C8D),
            AndroidColor.parseColor("#38BDF8") to Color(0xFF38BDF8)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("screen_editor"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "EDITAR STICKER",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        onScaleOffsetChange(1f, 0f, 0f)
                        onResetBg()
                        onBrightnessChange(0f)
                        onContrastChange(1f)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restablecer ajustes",
                        tint = TextSecondary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Lienzo 1:1 con fondo damero transparente y gestos táctiles
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, DividerSubtle, RoundedCornerShape(20.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(activeTool, manualEraserEnabled, config.scale) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                if (activeTool == EditorTool.BACKGROUND && manualEraserEnabled) {
                                    activeStrokePoints.clear()
                                    val nx = (startOffset.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (startOffset.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    activeStrokePoints.add(nx to ny)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (activeTool == EditorTool.BACKGROUND && manualEraserEnabled) {
                                    val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    activeStrokePoints.add(nx to ny)
                                } else {
                                    val dx = dragAmount.x / canvasSize.width.coerceAtLeast(1)
                                    val dy = dragAmount.y / canvasSize.height.coerceAtLeast(1)
                                    currentOffsetX = (currentOffsetX + dx).coerceIn(-0.8f, 0.8f)
                                    currentOffsetY = (currentOffsetY + dy).coerceIn(-0.8f, 0.8f)
                                    onScaleOffsetChange(config.scale, currentOffsetX, currentOffsetY)
                                }
                            },
                            onDragEnd = {
                                if (activeTool == EditorTool.BACKGROUND && manualEraserEnabled && activeStrokePoints.isNotEmpty()) {
                                    onAddEraserStroke(EraserStroke(points = activeStrokePoints.toList()))
                                    activeStrokePoints.clear()
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                CheckerboardBackground(modifier = Modifier.fillMaxSize())

                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Vista previa del sticker",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                if (activeTool == EditorTool.BACKGROUND && manualEraserEnabled) {
                    Surface(
                        color = BgCharcoal.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                    ) {
                        Text(
                            text = "Desliza el dedo para borrar fondo",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhatsAppGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Fila de las 4 herramientas del PDF: Recortar, Texto, Fondo, Brillo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorToolButton(
                    label = "Recortar",
                    icon = Icons.Default.ContentCut,
                    selected = activeTool == EditorTool.CROP,
                    modifier = Modifier.weight(1f).testTag("tool_crop"),
                    onClick = {
                        activeTool = EditorTool.CROP
                        manualEraserEnabled = false
                    }
                )
                EditorToolButton(
                    label = "Texto",
                    icon = Icons.Default.TextFields,
                    selected = activeTool == EditorTool.TEXT,
                    modifier = Modifier.weight(1f).testTag("tool_text"),
                    onClick = {
                        activeTool = EditorTool.TEXT
                        manualEraserEnabled = false
                    }
                )
                EditorToolButton(
                    label = "Fondo",
                    icon = Icons.Default.AutoFixHigh,
                    selected = activeTool == EditorTool.BACKGROUND,
                    modifier = Modifier.weight(1f).testTag("tool_bg"),
                    onClick = { activeTool = EditorTool.BACKGROUND }
                )
                EditorToolButton(
                    label = "Brillo",
                    icon = Icons.Default.WbSunny,
                    selected = activeTool == EditorTool.BRIGHTNESS,
                    modifier = Modifier.weight(1f).testTag("tool_brightness"),
                    onClick = {
                        activeTool = EditorTool.BRIGHTNESS
                        manualEraserEnabled = false
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Panel contextual según la herramienta activa
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceDark,
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    when (activeTool) {
                        EditorTool.CROP -> {
                            Text(
                                text = "Forma del recorte",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CropShape.entries.forEach { shape ->
                                    FilterChip(
                                        selected = config.cropShape == shape,
                                        onClick = { onCropShapeChange(shape) },
                                        label = { Text(shape.label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = WhatsAppGreenTint,
                                            selectedLabelColor = WhatsAppGreen
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Zoom (${String.format(Locale.US, "%.1fx", config.scale)}) — arrastra la foto para centrar la cara",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Slider(
                                value = config.scale,
                                onValueChange = { onScaleOffsetChange(it, config.offsetX, config.offsetY) },
                                valueRange = 0.7f..2.5f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WhatsAppGreen,
                                    activeTrackColor = WhatsAppGreen
                                )
                            )
                        }

                        EditorTool.TEXT -> {
                            Text(
                                text = "Fuente del sticker",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StickerTextFont.entries) { font ->
                                    FilterChip(
                                        selected = config.textFont == font,
                                        onClick = { onTextFontChange(font) },
                                        label = { Text(font.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = WhatsAppGreenTint,
                                            selectedLabelColor = WhatsAppGreen
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Color:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                colorSwatches.forEach { (argb, composeColor) ->
                                    val selected = config.textColorArgb == argb
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(composeColor)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) WhatsAppGreen else DividerSubtle,
                                                shape = CircleShape
                                            )
                                            .clickable { onTextColorChange(argb) }
                                    )
                                }
                            }
                        }

                        EditorTool.BACKGROUND -> {
                            Text(
                                text = "Quitar fondo (recorte asistido)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Slider(
                                value = config.autoRemoveBgStrength,
                                onValueChange = onAutoBgStrengthChange,
                                valueRange = 0f..0.9f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WhatsAppGreen,
                                    activeTrackColor = WhatsAppGreen
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = manualEraserEnabled,
                                    onClick = { manualEraserEnabled = !manualEraserEnabled },
                                    label = {
                                        Text(
                                            if (manualEraserEnabled) "Goma activa" else "Goma manual"
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = WhatsAppGreenTint,
                                        selectedLabelColor = WhatsAppGreen
                                    )
                                )
                                IconButton(
                                    onClick = onUndoEraser,
                                    enabled = config.eraserStrokes.isNotEmpty()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = "Deshacer trazo",
                                        tint = if (config.eraserStrokes.isNotEmpty()) TextPrimary else TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = onResetBg,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Restaurar", fontSize = 12.sp)
                                }
                            }
                        }

                        EditorTool.BRIGHTNESS -> {
                            Text(
                                text = "Brillo",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Slider(
                                value = config.brightness,
                                onValueChange = onBrightnessChange,
                                valueRange = -0.35f..0.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WhatsAppGreen,
                                    activeTrackColor = WhatsAppGreen
                                )
                            )
                            Text(
                                text = "Contraste",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Slider(
                                value = config.contrast,
                                onValueChange = onContrastChange,
                                valueRange = 0.6f..1.6f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WhatsAppGreen,
                                    activeTrackColor = WhatsAppGreen
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Campo de texto rápido estilo PDF Screen 4
            OutlinedTextField(
                value = config.caption,
                onValueChange = { if (it.length <= 40) onCaptionChange(it) },
                placeholder = { Text("Escribe la frase del sticker (ej. JAJAJA NO PUEDE SER)") },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark,
                    focusedBorderColor = WhatsAppGreen,
                    unfocusedBorderColor = DividerSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_caption_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onNextAudio,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("btn_next_audio"),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = OnWhatsAppGreen
                )
            ) {
                Text(
                    text = "SIGUIENTE: PONER AUDIO",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun EditorToolButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (selected) WhatsAppGreenTint else SurfaceDark,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.dp,
                    color = if (selected) WhatsAppGreen else DividerSubtle,
                    shape = RoundedCornerShape(14.dp)
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) WhatsAppGreen else TextPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) WhatsAppGreen else TextSecondary
            )
        }
    }
}

/**
 * Pantalla 5: EL AUDIO DE TU STICKER
 * Muestra el sticker terminado arriba, grabación con MediaRecorder (botón rojo grande, onda verde en vivo),
 * contador con máximo configurable, botones Escuchar, Borrar y «Usar un audio de mi teléfono».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElAudioDeTuStickerScreen(
    stickerBitmap: Bitmap?,
    stickerFile: File?,
    audioState: AudioUiState,
    hasRecordedAudio: Boolean,
    recordedDurationMs: Long,
    maxDurationSec: Int,
    packs: List<PackWithStickers>,
    selectedPackId: String?,
    onSelectPack: (String) -> Unit,
    onToggleRecord: () -> Unit,
    onPlayAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onClearAudio: () -> Unit,
    onImportAudioUri: (Uri) -> Unit,
    onSaveSticker: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleRecord()
        } else {
            onShowMessage("Necesitas permitir el micrófono para grabar el audio del sticker.")
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportAudioUri(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("screen_audio"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "EL AUDIO DE TU STICKER",
                    style = MaterialTheme.typography.titleLarge,
                    color = WhatsAppGreen
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("audio_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sticker terminado arriba
            Surface(
                modifier = Modifier.size(164.dp),
                color = SurfaceDark,
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (stickerBitmap != null) {
                        Image(
                            bitmap = stickerBitmap.asImageBitmap(),
                            contentDescription = "Sticker terminado",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else if (stickerFile != null && stickerFile.exists()) {
                        Image(
                            painter = rememberAsyncImagePainter(model = stickerFile),
                            contentDescription = "Sticker terminado",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when {
                    audioState.isRecording -> "Grabando audio para el sticker..."
                    audioState.isPlaying -> "Reproduciendo audio emparejado..."
                    hasRecordedAudio -> "Audio listo para emparejar con el sticker"
                    else -> "Toca el botón rojo para grabar o elige un audio"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Onda verde de audio en vivo
            LiveWaveformView(
                bars = audioState.waveform,
                isActive = audioState.isRecording || audioState.isPlaying,
                hasAudio = hasRecordedAudio,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Contador tiempo actual / máximo configurable
            val shownMs = when {
                audioState.isRecording -> audioState.elapsedMs
                audioState.isPlaying -> audioState.elapsedMs
                hasRecordedAudio -> recordedDurationMs
                else -> 0L
            }
            Text(
                text = "${formatSeconds(shownMs)} / ${formatSeconds(maxDurationSec * 1000L)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (audioState.isRecording) RecordRed else WhatsAppGreen
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Botón rojo grande de grabar / detener
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(if (audioState.isRecording) RecordRed else Color(0xFFD93838))
                    .border(4.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable {
                        if (audioState.isRecording) {
                            onToggleRecord()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onToggleRecord()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                    .testTag("btn_record_audio"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (audioState.isRecording) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (audioState.isRecording) "Detener grabación" else "Grabar audio",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (audioState.isRecording) "Toca para detener" else "Grabar voz",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Botones Escuchar, Borrar y Usar un audio de mi teléfono
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { if (audioState.isPlaying) onStopAudio() else onPlayAudio() },
                    enabled = hasRecordedAudio && !audioState.isRecording,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("btn_listen_audio"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Default.Stop else Icons.Default.Headphones,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (audioState.isPlaying) "PARAR" else "ESCUCHAR",
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onClearAudio,
                    enabled = hasRecordedAudio && !audioState.isRecording,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(0.9f).height(48.dp).testTag("btn_delete_audio"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BORRAR", fontSize = 11.sp, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    enabled = !audioState.isRecording,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("btn_import_audio"),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("MI TELÉFONO", fontSize = 11.sp, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Etiqueta de máximo configurable
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "Máximo $maxDurationSec segundos (se recorta si dura más)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // Selección rápida de pack destino
            AnimatedVisibility(visible = packs.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Text(
                        text = "Añadir al pack:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(packs, key = { it.pack.id }) { p ->
                            val isSelected = selectedPackId == p.pack.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectPack(p.pack.id) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = { Text("${p.pack.name} (${p.stickers.size}/30)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WhatsAppGreenTint,
                                    selectedLabelColor = WhatsAppGreen
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onSaveSticker,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("btn_save_sticker_with_audio"),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = OnWhatsAppGreen
                )
            ) {
                Text(
                    text = if (hasRecordedAudio) "GUARDAR STICKER CON AUDIO" else "GUARDAR STICKER",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun LiveWaveformView(
    bars: List<Float>,
    isActive: Boolean,
    hasAudio: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barCount = 40
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val amp = when {
                bars.isNotEmpty() && i < bars.size -> bars[i]
                hasAudio -> {
                    val wave = kotlin.math.sin(i * 0.55f) * 0.35f + 0.45f
                    wave.coerceIn(0.15f, 0.9f)
                }
                else -> 0.14f
            }
            val barH = (size.height * amp).coerceAtLeast(6f)
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = if (isActive || hasAudio) WhatsAppGreen else DividerSubtle,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

private fun formatSeconds(ms: Long): String {
    val totalSec = (ms / 1000L).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
