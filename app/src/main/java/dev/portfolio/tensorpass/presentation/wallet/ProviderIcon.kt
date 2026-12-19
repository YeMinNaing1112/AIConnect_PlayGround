package dev.portfolio.tensorpass.presentation.wallet

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.portfolio.tensorpass.R
import dev.portfolio.tensorpass.domain.wallet.AiProvider
import kotlin.math.PI
import kotlin.math.cos

private val cyan = Color(0xFF69DFFF)

private val AiProvider.mark get() = when (this) {
    AiProvider.ChatGPT -> R.drawable.provider_openai
    AiProvider.Claude -> R.drawable.provider_claude
    AiProvider.Gemini -> R.drawable.provider_gemini
    AiProvider.OpenRouter -> R.drawable.provider_openrouter
}

private val AiProvider.ink get() = when (this) {
    AiProvider.ChatGPT -> Color(0xFF101114)
    AiProvider.Claude -> Color(0xFFCA532A)
    AiProvider.Gemini -> Color(0xFF466DEF)
    AiProvider.OpenRouter -> Color(0xFF393158)
}

@Composable
internal fun ProviderIcon(provider: AiProvider, size: Dp) {
    Box(
        Modifier.size(size).background(Color.White, RoundedCornerShape(28)),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(provider.mark), null, Modifier.fillMaxSize(0.72f), tint = provider.ink)
    }
}

@Composable
internal fun ConnectionRings(provider: AiProvider?) {
    val phase = if (provider != null) {
        rememberInfiniteTransition(label = "Connection preview").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
            label = "Ring pulse"
        )
    } else null

    BoxWithConstraints(
        Modifier.widthIn(max = 370.dp).fillMaxWidth().aspectRatio(2.15f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            val width = size.width
            val radius = width * 0.193f
            // Read the animated value in draw, without recomposing the rest of the wallet.
            val time = phase?.value ?: 0f
            if (provider != null) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xB000B8F5), Color.Transparent),
                        center = center + Offset(0f, radius * 0.25f),
                        radius = radius * 1.42f
                    ),
                    radius * 1.72f
                )
            }
            repeat(3) { index ->
                val wave = (0.5 + 0.5 * cos(2 * PI * (time - index / 5.0))).toFloat()
                val r = width * (0.26f + index * 0.091f)
                val stroke = Stroke(width = width * 0.016f, cap = StrokeCap.Round)
                val color = if (provider == null) Color(0xFF30343D)
                    else Color(0xFF19CCFA).copy(alpha = 0.20f + wave * 0.36f)
                for (angle in listOf(0f, 180f)) {
                    drawArc(
                        color, startAngle = angle - 24f, sweepAngle = 48f, useCenter = false,
                        topLeft = center - Offset(r, r), size = Size(r * 2, r * 2), style = stroke
                    )
                }
            }
            drawCircle(if (provider == null) Color(0xFF20242D) else Color.White, radius)
            drawCircle(if (provider == null) Color(0xFF414859) else cyan, radius, style = Stroke(2.5.dp.toPx()))
        }
        if (provider == null) {
            Icon(painterResource(R.drawable.wallet), null, Modifier.size(maxWidth * 0.16f), Color(0xFFABB8CA))
        } else {
            Icon(painterResource(provider.mark), null, Modifier.size(maxWidth * 0.20f), provider.ink)
        }
    }
}
