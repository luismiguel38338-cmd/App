package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BgCharcoal
import com.example.ui.theme.CheckerDark
import com.example.ui.theme.CheckerLight
import com.example.ui.theme.LaughYellow
import com.example.ui.theme.OnWhatsAppGreen
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.WhatsAppGreen

/**
 * Logo oficial de la app: carita amarilla riéndose con borde blanco de sticker
 * y ondas verdes de sonido. Se usa en Bienvenida e Inicio.
 */
@Composable
fun AppLogoStickerGraphic(
    modifier: Modifier = Modifier,
    showLeftBubble: Boolean = true,
    animateWaves: Boolean = false
) {
    val pulse = if (animateWaves) {
        val transition = rememberInfiniteTransition(label = "waves")
        val v by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "waveScale"
        )
        v
    } else 1f

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Logotipo Stickers con Audio"
        }
    ) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)

        val faceCenterX = if (showLeftBubble) w * 0.45f else w * 0.43f
        val faceCenterY = h * 0.54f
        val faceRadius = unit * 0.28f

        // Globo verde izquierdo opcional (como en el icono del PDF)
        if (showLeftBubble) {
            val bx = w * 0.22f
            val by = h * 0.26f
            val br = unit * 0.11f
            drawCircle(color = Color.White, radius = br * 1.24f, center = Offset(bx, by))
            val tailWhite = Path().apply {
                moveTo(bx - br * 0.6f, by + br * 0.5f)
                lineTo(bx - br * 1.15f, by + br * 1.45f)
                lineTo(bx + br * 0.2f, by + br * 0.95f)
                close()
            }
            drawPath(tailWhite, Color.White)

            drawCircle(color = WhatsAppGreen, radius = br, center = Offset(bx, by))
            val tailGreen = Path().apply {
                moveTo(bx - br * 0.45f, by + br * 0.45f)
                lineTo(bx - br * 0.88f, by + br * 1.15f)
                lineTo(bx + br * 0.1f, by + br * 0.78f)
                close()
            }
            drawPath(tailGreen, WhatsAppGreen)
        }

        // Ondas verdes de sonido a la derecha con borde blanco
        val waveStrokeOuter = unit * 0.085f
        val waveStrokeInner = unit * 0.048f

        val wave1Size = unit * 0.30f * pulse
        val wave1TopLeft = Offset(faceCenterX + faceRadius * 0.68f, faceCenterY - wave1Size / 2f)
        drawArc(
            color = Color.White,
            startAngle = -48f,
            sweepAngle = 96f,
            useCenter = false,
            topLeft = wave1TopLeft,
            size = Size(wave1Size, wave1Size),
            style = Stroke(width = waveStrokeOuter, cap = StrokeCap.Round)
        )
        drawArc(
            color = WhatsAppGreen,
            startAngle = -48f,
            sweepAngle = 96f,
            useCenter = false,
            topLeft = wave1TopLeft,
            size = Size(wave1Size, wave1Size),
            style = Stroke(width = waveStrokeInner, cap = StrokeCap.Round)
        )

        val wave2Size = unit * 0.46f * pulse
        val wave2TopLeft = Offset(faceCenterX + faceRadius * 0.66f, faceCenterY - wave2Size / 2f)
        drawArc(
            color = Color.White,
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = wave2TopLeft,
            size = Size(wave2Size, wave2Size),
            style = Stroke(width = waveStrokeOuter, cap = StrokeCap.Round)
        )
        drawArc(
            color = WhatsAppGreen,
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = wave2TopLeft,
            size = Size(wave2Size, wave2Size),
            style = Stroke(width = waveStrokeInner, cap = StrokeCap.Round)
        )

        // Carita amarilla con borde blanco de sticker
        drawCircle(
            color = Color.White,
            radius = faceRadius * 1.14f,
            center = Offset(faceCenterX, faceCenterY)
        )
        drawCircle(
            color = LaughYellow,
            radius = faceRadius,
            center = Offset(faceCenterX, faceCenterY)
        )
        drawCircle(
            color = Color(0xFF2B2105),
            radius = faceRadius,
            center = Offset(faceCenterX, faceCenterY),
            style = Stroke(width = unit * 0.016f)
        )

        // Ojos arqueados felices
        val eyeW = faceRadius * 0.36f
        val eyeY = faceCenterY - faceRadius * 0.16f
        val eyeStroke = Stroke(width = unit * 0.032f, cap = StrokeCap.Round)
        val leftEyePath = Path().apply {
            moveTo(faceCenterX - faceRadius * 0.56f, eyeY)
            quadraticTo(
                faceCenterX - faceRadius * 0.38f,
                eyeY - faceRadius * 0.28f,
                faceCenterX - faceRadius * 0.20f,
                eyeY
            )
        }
        val rightEyePath = Path().apply {
            moveTo(faceCenterX + faceRadius * 0.20f, eyeY)
            quadraticTo(
                faceCenterX + faceRadius * 0.38f,
                eyeY - faceRadius * 0.28f,
                faceCenterX + faceRadius * 0.56f,
                eyeY
            )
        }
        drawPath(leftEyePath, Color(0xFF1B1608), style = eyeStroke)
        drawPath(rightEyePath, Color(0xFF1B1608), style = eyeStroke)

        // Boca riéndose y lengua rosa
        val mouthPath = Path().apply {
            moveTo(faceCenterX - faceRadius * 0.56f, faceCenterY + faceRadius * 0.08f)
            quadraticTo(
                faceCenterX,
                faceCenterY + faceRadius * 0.22f,
                faceCenterX + faceRadius * 0.56f,
                faceCenterY + faceRadius * 0.08f
            )
            cubicTo(
                faceCenterX + faceRadius * 0.54f,
                faceCenterY + faceRadius * 0.58f,
                faceCenterX + faceRadius * 0.28f,
                faceCenterY + faceRadius * 0.74f,
                faceCenterX,
                faceCenterY + faceRadius * 0.74f
            )
            cubicTo(
                faceCenterX - faceRadius * 0.28f,
                faceCenterY + faceRadius * 0.74f,
                faceCenterX - faceRadius * 0.54f,
                faceCenterY + faceRadius * 0.58f,
                faceCenterX - faceRadius * 0.56f,
                faceCenterY + faceRadius * 0.08f
            )
            close()
        }
        drawPath(mouthPath, Color(0xFF1B1608))

        val tonguePath = Path().apply {
            moveTo(faceCenterX - faceRadius * 0.28f, faceCenterY + faceRadius * 0.56f)
            quadraticTo(
                faceCenterX,
                faceCenterY + faceRadius * 0.34f,
                faceCenterX + faceRadius * 0.28f,
                faceCenterY + faceRadius * 0.56f
            )
            quadraticTo(
                faceCenterX,
                faceCenterY + faceRadius * 0.74f,
                faceCenterX - faceRadius * 0.28f,
                faceCenterY + faceRadius * 0.56f
            )
            close()
        }
        drawPath(tonguePath, Color(0xFFF06277))
    }
}

/**
 * Fondo de damero que indica transparencia real en el editor de stickers.
 */
@Composable
fun CheckerboardBackground(
    modifier: Modifier = Modifier,
    cellSize: Dp = 18.dp
) {
    Canvas(modifier = modifier) {
        val px = cellSize.toPx().coerceAtLeast(8f)
        val cols = (size.width / px).toInt() + 1
        val rows = (size.height / px).toInt() + 1
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val color = if ((r + c) % 2 == 0) CheckerDark else CheckerLight
                drawRect(
                    color = color,
                    topLeft = Offset(c * px, r * px),
                    size = Size(px, px)
                )
            }
        }
    }
}

/**
 * Bocinita verde que identifica los stickers que tienen audio emparejado.
 */
@Composable
fun SpeakerBadge(
    isPlaying: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scale = if (isPlaying) 1.12f else 1f
    Box(
        modifier = modifier
            .size(32.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(WhatsAppGreen)
            .border(1.5.dp, Color.White, CircleShape)
            .let { base ->
                if (onClick != null) base.clickable(onClick = onClick) else base
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = if (isPlaying) "Reproduciendo audio" else "Sticker con audio",
            tint = OnWhatsAppGreen,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Indicador de progreso modal durante tareas pesadas en corrutinas (WebP, audio, backup).
 */
@Composable
fun ProcessingOverlay(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCharcoal.copy(alpha = 0.78f))
            .testTag("processing_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = WhatsAppGreen)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
