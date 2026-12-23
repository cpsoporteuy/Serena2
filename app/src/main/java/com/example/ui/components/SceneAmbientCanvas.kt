package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private class AmbientParticle(
  val seedX: Float,
  val seedY: Float,
  val vx: Float,
  val vy: Float,
  val sizeDp: Float,
  val alpha: Float,
  val phase: Float,
  val speed: Float,
)

/**
 * Lightweight, battery-friendly Compose Canvas ambient animation layer ported from Serena WebApp.
 * Automatically freezes when audio playback is paused.
 */
@Composable
fun SceneAmbientCanvas(
  sceneKey: String,
  isPlaying: Boolean,
  subtle: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val isRain = sceneKey == "cabana-lluvia" || sceneKey == "tormenta-lejana" || sceneKey == "conservatorio-lluvia"
  val isNoctilucas = sceneKey == "noctilucas" || sceneKey == "orquesta-nocturna"
  val isBeach = sceneKey == "atardecer-playa"
  val isMeadow = sceneKey == "atardecer-campo"
  val isStream = sceneKey == "arroyo-montana" || sceneKey == "claro-arpa"
  val isWaterfall = sceneKey == "cataratas-serenas"
  val isSunny = sceneKey == "manana-pajaros" ||
    sceneKey == "patio-escuela" ||
    sceneKey == "jardin-campanas" ||
    sceneKey == "estudio-calma" ||
    sceneKey == "canon-nocturno"

  val count = when {
    isRain -> 32
    isNoctilucas -> 28
    isWaterfall -> 26
    isBeach -> 14
    else -> 20
  }
  val scaleAlpha = if (subtle) 0.55f else 0.9f

  val particles = remember(sceneKey) {
    val rng = Random(sceneKey.hashCode())
    List(count) {
      AmbientParticle(
        seedX = rng.nextFloat(),
        seedY = rng.nextFloat(),
        vx = when {
          isRain -> -0.025f
          isStream -> 0.045f + rng.nextFloat() * 0.03f
          isWaterfall -> (rng.nextFloat() - 0.5f) * 0.015f
          else -> (rng.nextFloat() - 0.5f) * 0.018f
        },
        vy = when {
          isRain -> 0.42f + rng.nextFloat() * 0.25f
          isWaterfall -> -0.04f - rng.nextFloat() * 0.045f
          isMeadow || isSunny -> -0.018f - rng.nextFloat() * 0.022f
          else -> (rng.nextFloat() - 0.5f) * 0.014f
        },
        sizeDp = when {
          isRain -> 10f + rng.nextFloat() * 14f
          isWaterfall -> 2.0f + rng.nextFloat() * 3.5f
          isNoctilucas -> 1.4f + rng.nextFloat() * 2.5f
          isSunny -> 1.5f + rng.nextFloat() * 2.3f
          else -> 1.3f + rng.nextFloat() * 2.0f
        },
        alpha = if (isWaterfall) 0.16f + rng.nextFloat() * 0.25f else 0.26f + rng.nextFloat() * 0.52f,
        phase = rng.nextFloat() * (2f * PI.toFloat()),
        speed = 0.8f + rng.nextFloat() * 1.4f,
      )
    }
  }

  var frameTick by remember(sceneKey) { mutableLongStateOf(0L) }
  LaunchedEffect(isPlaying, sceneKey) {
    if (!isPlaying) return@LaunchedEffect
    var lastNs = withFrameNanos { it }
    while (true) {
      val nowNs = withFrameNanos { it }
      val dtMs = ((nowNs - lastNs) / 1_000_000L).coerceIn(1L, 100L)
      lastNs = nowNs
      frameTick += dtMs
    }
  }

  val timeSec = frameTick / 1000f

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return@Canvas

    if (isBeach) {
      val waveCycle = (sin(timeSec * 0.72f) + 1f) * 0.5f
      val bandTop = h * (0.48f + waveCycle * 0.08f)
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0xFFFFE0B2).copy(alpha = 0.11f * scaleAlpha * (0.6f + waveCycle * 0.5f)),
            Color.White.copy(alpha = 0.06f * scaleAlpha * waveCycle),
            Color.Transparent,
          ),
          startY = bandTop,
          endY = bandTop + h * 0.35f,
        ),
        topLeft = Offset(0f, bandTop),
        size = Size(w, h * 0.35f),
      )

      val shoreY = h * (0.68f + sin(timeSec * 0.6f) * 0.036f)
      val path = Path().apply {
        moveTo(0f, shoreY)
        var x = 0f
        while (x <= w + 24f) {
          val offset = sin(x * 0.014f + timeSec * 1.1f) * 4.dp.toPx()
          lineTo(x, shoreY + offset)
          x += 24f
        }
      }
      drawPath(
        path = path,
        color = Color(0xFFFFF5E1).copy(alpha = 0.28f * scaleAlpha * (0.55f + waveCycle * 0.45f)),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
      )
    }

    if (isNoctilucas) {
      val pulse = (sin(timeSec * 0.96f) + 1f) * 0.5f
      val glowY = h * (0.72f + sin(timeSec * 0.66f) * 0.025f)
      val halfBand = 28.dp.toPx()
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0xFF48CAD6).copy(alpha = 0f),
            Color(0xFF68D8E0).copy(alpha = 0.18f * scaleAlpha * (0.5f + pulse * 0.5f)),
            Color(0xFF48CAD6).copy(alpha = 0f),
          ),
          startY = glowY - halfBand,
          endY = glowY + halfBand,
        ),
        topLeft = Offset(0f, glowY - halfBand),
        size = Size(w, halfBand * 2f),
      )
    }

    if (isRain) {
      val rainColor = Color(0xFFD2E8F0).copy(alpha = 0.28f * scaleAlpha)
      particles.forEach { p ->
        val nx = ((p.seedX + p.vx * timeSec) % 1f + 1f) % 1f
        val ny = ((p.seedY + p.vy * timeSec) % 1f + 1f) % 1f
        val x = nx * w
        val y = ny * h
        val len = p.sizeDp.dp.toPx()
        drawLine(
          color = rainColor,
          start = Offset(x, y),
          end = Offset(x - 3.dp.toPx(), y + len),
          strokeWidth = 1.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      if (sceneKey == "tormenta-lejana" && isPlaying) {
        val cycle = timeSec % 7.0f
        if (cycle > 6.55f && cycle < 6.75f) {
          val flashAlpha = (1f - abs(cycle - 6.65f) / 0.1f).coerceIn(0f, 1f) * 0.15f
          drawRect(color = Color(0xFFDCEBFF).copy(alpha = flashAlpha))
        }
      }
    } else {
      particles.forEach { p ->
        val nx = ((p.seedX + p.vx * timeSec) % 1f + 1f) % 1f
        val ny = ((p.seedY + p.vy * timeSec) % 1f + 1f) % 1f
        val x = nx * w
        val y = ny * h
        val twinkle = (sin(timeSec * p.speed + p.phase) + 1f) * 0.5f
        val a = p.alpha * scaleAlpha * (0.35f + twinkle * 0.65f)

        val dotColor = when {
          isNoctilucas -> if (ny > 0.55f) Color(0xFF6EE7F0).copy(alpha = a) else Color(0xFFE8F4FF).copy(alpha = a * 0.72f)
          isMeadow || isSunny -> Color(0xFFFFE4A0).copy(alpha = a * 0.80f)
          isWaterfall -> Color(0xFFDCF5F8).copy(alpha = a * 0.72f)
          isBeach -> Color(0xFFFFEEC8).copy(alpha = a * 0.55f)
          isStream -> Color(0xFFB6E8EE).copy(alpha = a * 0.62f)
          else -> Color(0xFFD2E8F0).copy(alpha = a * 0.55f)
        }

        drawCircle(
          color = dotColor,
          radius = p.sizeDp.dp.toPx(),
          center = Offset(x, y),
        )
      }
    }
  }
}
