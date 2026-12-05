package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.ProcessingOverlay
import com.example.ui.screens.AjustesScreen
import com.example.ui.screens.BienvenidaScreen
import com.example.ui.screens.CompartirConAudioScreen
import com.example.ui.screens.EditarStickerScreen
import com.example.ui.screens.ElAudioDeTuStickerScreen
import com.example.ui.screens.EligeTuFotoScreen
import com.example.ui.screens.InicioScreen
import com.example.ui.screens.MiPackDetalleScreen
import com.example.ui.screens.MisPacksScreen
import com.example.ui.theme.BgCharcoal
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenTint
import com.example.viewmodel.MainViewModel

object Routes {
    const val BIENVENIDA = "bienvenida"
    const val INICIO = "inicio"
    const val ELIGE_FOTO = "elige_foto"
    const val EDITOR = "editor"
    const val AUDIO = "audio"
    const val MIS_PACKS = "mis_packs"
    const val PACK_DETALLE = "pack_detalle/{packId}"
    const val COMPARTIR_AUDIO = "compartir_audio/{stickerId}"
    const val AJUSTES = "ajustes"

    fun packDetalle(packId: String) = "pack_detalle/$packId"
    fun compartirAudio(stickerId: String) = "compartir_audio/$stickerId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Grafo de navegación principal con las 8 pantallas de «Stickers con Audio».
 */
@Composable
fun StickersNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val stickers by viewModel.stickers.collectAsStateWithLifecycle()
    val packs by viewModel.packs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val recentPhotos by viewModel.recentPhotos.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val processingMessage by viewModel.processingMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val tabs = remember {
        listOf(
            BottomNavTab(
                route = Routes.INICIO,
                label = "Inicio",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "tab_inicio"
            ),
            BottomNavTab(
                route = Routes.ELIGE_FOTO,
                label = "Crear",
                selectedIcon = Icons.Filled.AddBox,
                unselectedIcon = Icons.Outlined.AddBox,
                testTag = "tab_crear"
            ),
            BottomNavTab(
                route = Routes.MIS_PACKS,
                label = "Mis Packs",
                selectedIcon = Icons.Filled.Layers,
                unselectedIcon = Icons.Outlined.Layers,
                testTag = "tab_packs"
            ),
            BottomNavTab(
                route = Routes.AJUSTES,
                label = "Ajustes",
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "tab_ajustes"
            )
        )
    }

    val showBottomBar = currentRoute in setOf(
        Routes.INICIO,
        Routes.MIS_PACKS,
        Routes.AJUSTES
    )

    val navigateTab: (String) -> Unit = { target ->
        viewModel.stopAudio()
        if (target == Routes.ELIGE_FOTO) {
            viewModel.refreshRecentPhotos()
            navController.navigate(Routes.ELIGE_FOTO)
        } else {
            navController.navigate(target) {
                popUpTo(Routes.INICIO) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp && showBottomBar

        Scaffold(
            containerColor = BgCharcoal,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar && !useRail) {
                    NavigationBar(
                        containerColor = SurfaceDark,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WhatsAppGreen,
                                    selectedTextColor = WhatsAppGreen,
                                    indicatorColor = WhatsAppGreenTint,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = SurfaceDark) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = WhatsAppGreen,
                                    selectedTextColor = WhatsAppGreen,
                                    indicatorColor = WhatsAppGreenTint,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.BIENVENIDA
                    ) {
                        // Pantalla 1: BIENVENIDA
                        composable(Routes.BIENVENIDA) {
                            BienvenidaScreen(
                                onFinished = {
                                    navController.navigate(Routes.INICIO) {
                                        popUpTo(Routes.BIENVENIDA) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // Pantalla 2: INICIO
                        composable(Routes.INICIO) {
                            InicioScreen(
                                stickers = stickers,
                                audioState = audioState,
                                onCreateStickerClick = {
                                    viewModel.stopAudio()
                                    viewModel.refreshRecentPhotos()
                                    navController.navigate(Routes.ELIGE_FOTO)
                                },
                                onStickerClick = { st ->
                                    viewModel.stopAudio()
                                    navController.navigate(Routes.compartirAudio(st.id))
                                },
                                onPlayStickerAudio = { st ->
                                    viewModel.togglePlayStickerAudio(st)
                                },
                                onDeleteSticker = { st ->
                                    viewModel.deleteSticker(st)
                                },
                                onSeeAllPacksClick = { navigateTab(Routes.MIS_PACKS) }
                            )
                        }

                        // Pantalla 3: ELIGE TU FOTO
                        composable(Routes.ELIGE_FOTO) {
                            EligeTuFotoScreen(
                                recentPhotos = recentPhotos,
                                createCameraUri = { viewModel.createCameraCaptureUri() },
                                onPhotoSelected = { uri, saveRecent ->
                                    viewModel.loadPhotoIntoEditor(uri, saveRecent) {
                                        navController.navigate(Routes.EDITOR)
                                    }
                                },
                                onShowMessage = { msg ->
                                    snackbarScope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Pantalla 4: EDITOR DE STICKER
                        composable(Routes.EDITOR) {
                            EditarStickerScreen(
                                previewBitmap = editorState.previewBitmap,
                                config = editorState.config,
                                onCropShapeChange = viewModel::setCropShape,
                                onScaleOffsetChange = viewModel::setScaleAndOffset,
                                onCaptionChange = viewModel::setCaption,
                                onTextFontChange = viewModel::setTextFont,
                                onTextColorChange = viewModel::setTextColor,
                                onAutoBgStrengthChange = viewModel::setAutoRemoveBgStrength,
                                onAddEraserStroke = viewModel::addEraserStroke,
                                onUndoEraser = viewModel::undoLastEraserStroke,
                                onResetBg = viewModel::clearBackgroundEdits,
                                onBrightnessChange = viewModel::setBrightness,
                                onContrastChange = viewModel::setContrast,
                                onNextAudio = {
                                    viewModel.exportStickerAndGoToAudio {
                                        navController.navigate(Routes.AUDIO)
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Pantalla 5: EL AUDIO DE TU STICKER
                        composable(Routes.AUDIO) {
                            ElAudioDeTuStickerScreen(
                                stickerBitmap = editorState.previewBitmap,
                                stickerFile = editorState.pendingStickerFile,
                                audioState = audioState,
                                hasRecordedAudio = editorState.pendingAudioFile != null,
                                recordedDurationMs = editorState.pendingAudioDurationMs,
                                maxDurationSec = settings.maxAudioDurationSec,
                                packs = packs,
                                selectedPackId = editorState.selectedTargetPackId,
                                onSelectPack = viewModel::selectTargetPack,
                                onToggleRecord = viewModel::toggleRecording,
                                onPlayAudio = viewModel::playPendingAudio,
                                onStopAudio = viewModel::stopAudio,
                                onClearAudio = viewModel::clearPendingAudio,
                                onImportAudioUri = viewModel::importAudioFromPhone,
                                onSaveSticker = {
                                    viewModel.saveCompletedSticker { savedStickerId ->
                                        navController.navigate(Routes.compartirAudio(savedStickerId)) {
                                            popUpTo(Routes.INICIO) { inclusive = false }
                                        }
                                    }
                                },
                                onShowMessage = { msg ->
                                    snackbarScope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onBack = {
                                    viewModel.stopAudio()
                                    navController.popBackStack()
                                }
                            )
                        }

                        // Pantalla 6A: MIS PACKS
                        composable(Routes.MIS_PACKS) {
                            MisPacksScreen(
                                packs = packs,
                                onOpenPack = { packId ->
                                    viewModel.stopAudio()
                                    navController.navigate(Routes.packDetalle(packId))
                                },
                                onCreatePack = { name ->
                                    viewModel.createPack(name)
                                }
                            )
                        }

                        // Pantalla 6B: MI PACK (Detalle)
                        composable(
                            route = Routes.PACK_DETALLE,
                            arguments = listOf(navArgument("packId") { type = NavType.StringType })
                        ) { entry ->
                            val packId = entry.arguments?.getString("packId") ?: ""
                            val packWithStickers by viewModel.observePack(packId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            MiPackDetalleScreen(
                                packWithStickers = packWithStickers,
                                allStickers = stickers,
                                audioState = audioState,
                                onPlaySticker = viewModel::togglePlayStickerAudio,
                                onShareStickerWithAudio = { st ->
                                    viewModel.stopAudio()
                                    navController.navigate(Routes.compartirAudio(st.id))
                                },
                                onAddStickerToPack = { stickerId ->
                                    viewModel.addStickerToPack(packId, stickerId)
                                },
                                onRemoveStickerFromPack = { stickerId ->
                                    viewModel.removeStickerFromPack(packId, stickerId)
                                },
                                onRenamePack = { newName ->
                                    viewModel.renamePack(packId, newName)
                                },
                                onDeletePack = {
                                    viewModel.deletePack(packId) {
                                        navController.popBackStack()
                                    }
                                },
                                onAddToWhatsApp = viewModel::addPackToWhatsApp,
                                onSharePack = viewModel::sharePackZip,
                                onCreateNewSticker = {
                                    viewModel.refreshRecentPhotos()
                                    navController.navigate(Routes.ELIGE_FOTO)
                                },
                                onBack = {
                                    viewModel.stopAudio()
                                    navController.popBackStack()
                                }
                            )
                        }

                        // Pantalla 7: COMPARTIR CON AUDIO
                        composable(
                            route = Routes.COMPARTIR_AUDIO,
                            arguments = listOf(navArgument("stickerId") { type = NavType.StringType })
                        ) { entry ->
                            val stickerId = entry.arguments?.getString("stickerId") ?: ""
                            val sticker by viewModel.observeSticker(stickerId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            CompartirConAudioScreen(
                                sticker = sticker,
                                audioState = audioState,
                                onPlayAudio = viewModel::togglePlayStickerAudio,
                                onStopAudio = viewModel::stopAudio,
                                onSendStep1Sticker = viewModel::shareStep1Sticker,
                                onSendStep2Audio = viewModel::shareStep2Audio,
                                onBack = {
                                    viewModel.stopAudio()
                                    navController.popBackStack()
                                }
                            )
                        }

                        // Pantalla 8: AJUSTES
                        composable(Routes.AJUSTES) {
                            AjustesScreen(
                                settings = settings,
                                onMaxQualityChange = viewModel::setMaxStickerQuality,
                                onSaveGalleryChange = viewModel::setSaveCopyToGallery,
                                onSoundOnShareChange = viewModel::setSoundOnShare,
                                onMaxDurationChange = viewModel::setMaxAudioDurationSec,
                                onExportBackup = viewModel::exportBackup,
                                onImportBackup = viewModel::importBackup,
                                onClearCache = viewModel::clearCache
                            )
                        }
                    }
                }
            }
        }

        processingMessage?.let { msg ->
            ProcessingOverlay(message = msg)
        }
    }
}
