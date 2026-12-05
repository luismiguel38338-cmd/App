package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.data.db.PackWithStickers
import com.example.data.db.StickerEntity
import com.example.data.prefs.AppSettings
import com.example.media.AudioUiState
import com.example.ui.components.SpeakerBadge
import com.example.ui.theme.BgCharcoal
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.OnWhatsAppGreen
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenTint
import java.io.File
import kotlin.math.roundToInt

/**
 * Pantalla 6A: Lista de Packs del usuario (pestaña «Mis Packs»).
 */
@Composable
fun MisPacksScreen(
    packs: List<PackWithStickers>,
    onOpenPack: (String) -> Unit,
    onCreatePack: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPackName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .testTag("screen_mis_packs"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MIS PACKS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Button(
                    onClick = {
                        newPackName = ""
                        showCreateDialog = true
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = OnWhatsAppGreen
                    ),
                    modifier = Modifier.testTag("btn_new_pack")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nuevo pack", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (packs.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp),
                    color = SurfaceDark,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = WhatsAppGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No hay packs todavía",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Crea un pack y agrupa de 3 a 30 stickers para enviarlos directo a WhatsApp.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(packs, key = { it.pack.id }) { item ->
                        val count = item.stickers.size
                        val audioCount = item.stickers.count { it.hasAudio }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPack(item.pack.id) }
                                .testTag("pack_card_${item.pack.id}"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = rememberAsyncImagePainter(model = File(item.pack.trayImagePath)),
                                    contentDescription = item.pack.name,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceElevated)
                                        .padding(4.dp),
                                    contentScale = ContentScale.Fit
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.pack.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "$count/30 stickers · $audioCount con audio",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val ready = count in 3..30
                                    Text(
                                        text = if (ready) "Listo para WhatsApp" else "Faltan ${3 - count} para WhatsApp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ready) WhatsAppGreen else Color(0xFFFFD233)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Abrir pack",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Crear nuevo pack", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newPackName,
                    onValueChange = { if (it.length <= 28) newPackName = it },
                    label = { Text("Nombre del pack") },
                    placeholder = { Text("Ej. Risas del grupo") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePack(newPackName.ifBlank { "Mi Pack" })
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = OnWhatsAppGreen
                    )
                ) {
                    Text("Crear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

/**
 * Pantalla 6B: MI PACK (detalle del pack)
 * Cuadrícula con bocinita verde, reproducción al tocar, «AÑADIR A WHATSAPP» y «COMPARTIR PACK».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiPackDetalleScreen(
    packWithStickers: PackWithStickers?,
    allStickers: List<StickerEntity>,
    audioState: AudioUiState,
    onPlaySticker: (StickerEntity) -> Unit,
    onShareStickerWithAudio: (StickerEntity) -> Unit,
    onAddStickerToPack: (String) -> Unit,
    onRemoveStickerFromPack: (String) -> Unit,
    onRenamePack: (String) -> Unit,
    onDeletePack: () -> Unit,
    onAddToWhatsApp: (PackWithStickers) -> Unit,
    onSharePack: (PackWithStickers) -> Unit,
    onCreateNewSticker: () -> Unit,
    onBack: () -> Unit
) {
    if (packWithStickers == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(BgCharcoal),
            contentAlignment = Alignment.Center
        ) {
            Text("Cargando pack...", color = TextSecondary)
        }
        return
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(packWithStickers.pack.name) { mutableStateOf(packWithStickers.pack.name) }
    var showAddStickersDialog by remember { mutableStateOf(false) }
    var selectedStickerForSheet by remember { mutableStateOf<StickerEntity?>(null) }

    val stickers = packWithStickers.stickers
    val audioCount = stickers.count { it.hasAudio }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("screen_pack_detalle"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "MI PACK: ${packWithStickers.pack.name.uppercase()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("pack_detail_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }
            },
            actions = {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Opciones del pack", tint = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(SurfaceElevated)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Añadir stickers creados", color = TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                showAddStickersDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Renombrar pack", color = TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                showRenameDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Borrar pack", color = Color(0xFFEF4444)) },
                            onClick = {
                                menuExpanded = false
                                onDeletePack()
                            }
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pack de stickers · ${packWithStickers.pack.publisher}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                TextButton(onClick = { showAddStickersDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Añadir", color = WhatsAppGreen)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (stickers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    color = SurfaceDark,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Pack vacío (necesitas entre 3 y 30 stickers)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onCreateNewSticker,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = OnWhatsAppGreen
                            )
                        ) {
                            Text("Crear sticker ahora", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 86.dp),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(stickers, key = { it.id }) { sticker ->
                        val isPlaying = audioState.isPlaying && audioState.playingStickerId == sticker.id
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.86f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceDark)
                                .border(
                                    width = if (isPlaying) 2.dp else 1.dp,
                                    color = if (isPlaying) WhatsAppGreen else DividerSubtle,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    // Tocar reproduce el audio si tiene y muestra opciones rápidas
                                    if (sticker.hasAudio) {
                                        onPlaySticker(sticker)
                                    }
                                    selectedStickerForSheet = sticker
                                }
                                .padding(6.dp)
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(model = File(sticker.imagePath)),
                                contentDescription = sticker.caption.ifBlank { "Sticker del pack" },
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                            if (sticker.hasAudio) {
                                SpeakerBadge(
                                    isPlaying = isPlaying,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .align(Alignment.BottomEnd)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Resumen: X stickers · bocinita Y con audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stickers.size} stickers",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text("  ·  ", color = TextSecondary)
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(WhatsAppGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = OnWhatsAppGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$audioCount con audio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WhatsAppGreen
                )
            }

            if (stickers.size < 3) {
                Text(
                    text = "WhatsApp requiere mínimo 3 stickers por pack (máximo 30).",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFD233),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { onAddToWhatsApp(packWithStickers) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("btn_add_to_whatsapp"),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = OnWhatsAppGreen
                )
            ) {
                Text(
                    text = "AÑADIR A WHATSAPP",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { onSharePack(packWithStickers) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_share_pack"),
                shape = RoundedCornerShape(25.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "COMPARTIR PACK",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    // Diálogo rápido al tocar un sticker del pack
    selectedStickerForSheet?.let { st ->
        AlertDialog(
            onDismissRequest = { selectedStickerForSheet = null },
            containerColor = SurfaceDark,
            title = {
                Text(
                    text = st.caption.ifBlank { "Sticker del pack" },
                    color = TextPrimary
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = rememberAsyncImagePainter(model = File(st.imagePath)),
                        contentDescription = null,
                        modifier = Modifier.size(120.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (st.hasAudio) "Tiene audio emparejado listo para enviar." else "Sticker sin audio guardado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedStickerForSheet = null
                        onShareStickerWithAudio(st)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = OnWhatsAppGreen
                    )
                ) {
                    Text("Compartir con audio", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedStickerForSheet = null
                        onRemoveStickerFromPack(st.id)
                    }
                ) {
                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Quitar", color = Color(0xFFEF4444))
                }
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Renombrar pack", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { if (it.length <= 28) renameText = it },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenamePack(renameText)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = OnWhatsAppGreen
                    )
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showAddStickersDialog) {
        val currentIds = stickers.map { it.id }.toSet()
        val available = allStickers.filter { it.id !in currentIds }
        AlertDialog(
            onDismissRequest = { showAddStickersDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Añadir stickers al pack", color = TextPrimary) },
            text = {
                if (available.isEmpty()) {
                    Text(
                        text = "Todos tus stickers ya están en este pack. Crea uno nuevo para añadirlo.",
                        color = TextSecondary
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.height(240.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(available, key = { it.id }) { st ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceElevated)
                                    .clickable {
                                        onAddStickerToPack(st.id)
                                        showAddStickersDialog = false
                                    }
                                    .padding(4.dp)
                            ) {
                                Image(
                                    painter = rememberAsyncImagePainter(model = File(st.imagePath)),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddStickersDialog = false }) {
                    Text("Cerrar", color = WhatsAppGreen)
                }
            }
        )
    }
}

/**
 * Pantalla 7: COMPARTIR CON AUDIO
 * Explica con honestidad el sistema sticker + audio emparejado y ofrece el flujo en 2 toques:
 * 1) Enviar sticker a WhatsApp
 * 2) Enviar enseguida el audio como nota de voz
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompartirConAudioScreen(
    sticker: StickerEntity?,
    audioState: AudioUiState,
    onPlayAudio: (StickerEntity) -> Unit,
    onStopAudio: () -> Unit,
    onSendStep1Sticker: (StickerEntity, Boolean) -> Boolean,
    onSendStep2Audio: (StickerEntity, Boolean) -> Boolean,
    onBack: () -> Unit
) {
    var step1Sent by remember { mutableStateOf(false) }
    var step2Sent by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("screen_compartir_audio"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "COMPARTIR CON AUDIO",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("share_audio_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
        )

        if (sticker == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sticker no encontrado", color = TextSecondary)
            }
            return@Column
        }

        val isPlaying = audioState.isPlaying && audioState.playingStickerId == sticker.id

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Vista previa del sticker + escuchar audio antes de enviar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceDark,
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.size(168.dp)) {
                        Image(
                            painter = rememberAsyncImagePainter(model = File(sticker.imagePath)),
                            contentDescription = "Sticker listo para compartir",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                        if (sticker.hasAudio) {
                            SpeakerBadge(
                                isPlaying = isPlaying,
                                onClick = { if (isPlaying) onStopAudio() else onPlayAudio(sticker) },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }

                    if (sticker.hasAudio) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { if (isPlaying) onStopAudio() else onPlayAudio(sticker) },
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = WhatsAppGreen
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPlaying) "Detener audio" else "Escuchar antes de enviar",
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Texto honesto corto explicando el flujo en 2 toques
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = WhatsAppGreenTint,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "WhatsApp solo admite stickers de imagen sin sonido interno. Envía el combo en 2 toques: primero el sticker y enseguida su audio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Toque 1: Enviar sticker
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceDark,
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (step1Sent) Icons.Default.CheckCircle else Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = WhatsAppGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Toque 1 · Enviar el sticker",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (onSendStep1Sticker(sticker, true)) step1Sent = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_share_step1"),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = OnWhatsAppGreen
                        )
                    ) {
                        Text("1. ENVIAR STICKER A WHATSAPP", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Toque 2: Enviar audio como nota de voz
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceDark,
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (step2Sent) Icons.Default.CheckCircle else Icons.Default.Mic,
                            contentDescription = null,
                            tint = if (sticker.hasAudio) WhatsAppGreen else TextSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Toque 2 · Enviar audio emparejado",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (onSendStep2Audio(sticker, true)) step2Sent = true
                        },
                        enabled = sticker.hasAudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_share_step2"),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (step1Sent) WhatsAppGreen else SurfaceElevated,
                            contentColor = if (step1Sent) OnWhatsAppGreen else TextPrimary
                        )
                    ) {
                        Text(
                            text = if (sticker.hasAudio) "2. ENVIAR AUDIO COMO VOZ" else "ESTE STICKER NO TIENE AUDIO",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { onSendStep1Sticker(sticker, false) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compartir sticker en otra app")
            }
        }
    }
}

/**
 * Pantalla 8: AJUSTES
 * Solo opciones útiles: Calidad máxima de sticker, Guardar copia en la galería,
 * Sonido al compartir, Duración máxima del audio (5-30 s), Copia de seguridad,
 * Borrar caché y Acerca de. Sin temas, sin colores de acento y sin pie con icono o versión.
 */
@Composable
fun AjustesScreen(
    settings: AppSettings,
    onMaxQualityChange: (Boolean) -> Unit,
    onSaveGalleryChange: (Boolean) -> Unit,
    onSoundOnShareChange: (Boolean) -> Unit,
    onMaxDurationChange: (Int) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onClearCache: () -> Unit
) {
    var showBackupDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .testTag("screen_ajustes"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "AJUSTES",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))

            SettingsSwitchItem(
                icon = Icons.Default.HighQuality,
                title = "Calidad máxima de sticker",
                checked = settings.maxStickerQuality,
                onCheckedChange = onMaxQualityChange,
                testTag = "switch_max_quality"
            )

            SettingsSwitchItem(
                icon = Icons.Default.PhotoLibrary,
                title = "Guardar copia en la galería",
                checked = settings.saveCopyToGallery,
                onCheckedChange = onSaveGalleryChange,
                testTag = "switch_save_gallery"
            )

            SettingsSwitchItem(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Sonido al compartir",
                checked = settings.soundOnShare,
                onCheckedChange = onSoundOnShareChange,
                testTag = "switch_sound_share"
            )

            // Control deslizable 5–30 segundos
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                color = SurfaceDark,
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(Icons.Default.GraphicEq)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Duración máxima del audio",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${settings.maxAudioDurationSec} segundos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WhatsAppGreen
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = settings.maxAudioDurationSec.toFloat(),
                        onValueChange = { onMaxDurationChange(it.roundToInt()) },
                        valueRange = 5f..30f,
                        steps = 24,
                        colors = SliderDefaults.colors(
                            thumbColor = WhatsAppGreen,
                            activeTrackColor = WhatsAppGreen
                        ),
                        modifier = Modifier.testTag("slider_max_duration")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("5s", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            "${settings.maxAudioDurationSec} segundos",
                            style = MaterialTheme.typography.labelSmall,
                            color = WhatsAppGreen
                        )
                        Text("30s", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            SettingsActionItem(
                icon = Icons.Default.Backup,
                title = "Copia de seguridad de mis packs",
                onClick = { showBackupDialog = true },
                testTag = "btn_backup"
            )

            SettingsActionItem(
                icon = Icons.Default.Delete,
                title = "Borrar caché",
                onClick = onClearCache,
                testTag = "btn_clear_cache"
            )

            SettingsActionItem(
                icon = Icons.Default.Info,
                title = "Acerca de",
                onClick = { showAboutDialog = true },
                testTag = "btn_about"
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Copia de seguridad de mis packs", color = TextPrimary) },
            text = {
                Text(
                    text = "Guarda todos tus stickers, audios y packs en un único archivo .zip o restaura una copia anterior.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackupDialog = false
                        exportBackupLauncher.launch("StickersConAudio_Copia.zip")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = OnWhatsAppGreen
                    )
                ) {
                    Text("Exportar archivo", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBackupDialog = false
                        importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                    }
                ) {
                    Text("Importar archivo", color = WhatsAppGreen)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Stickers con Audio", color = TextPrimary) },
            text = {
                Column {
                    Text(
                        text = "Creado por LM Produce.",
                        style = MaterialTheme.typography.titleMedium,
                        color = WhatsAppGreen
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "WhatsApp solo permite stickers de imagen (WebP 512×512). Por eso la app empareja cada sticker con su audio local y, al compartirlo, envía primero el sticker y enseguida el audio como nota de voz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Entendido", color = WhatsAppGreen)
                }
            }
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(WhatsAppGreenTint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = WhatsAppGreen,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        color = SurfaceDark,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconBadge(icon)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = WhatsAppGreen,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SurfaceElevated
                )
            )
        }
    }
}

@Composable
private fun SettingsActionItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = SurfaceDark,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconBadge(icon)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary
            )
        }
    }
}
