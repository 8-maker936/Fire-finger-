package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.ShipId
import com.example.data.StarfighterSpec

@Composable
fun ShipPreviewCanvas(
  spec: StarfighterSpec,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = minOf(size.width, size.height) * 0.38f

    // Glow aura
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(spec.primaryColor.copy(alpha = 0.28f), Color.Transparent),
          center = Offset(cx, cy),
          radius = r * 1.45f,
        ),
      radius = r * 1.45f,
      center = Offset(cx, cy),
    )

    // Thruster flame
    drawCircle(
      color = spec.secondaryColor.copy(alpha = 0.7f),
      radius = r * 0.26f,
      center = Offset(cx, cy + r * 0.78f),
    )

    val hull =
      when (spec.shipId) {
        ShipId.VALKYRIE ->
          Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.85f, cy + r * 0.68f)
            lineTo(cx + r * 0.28f, cy + r * 0.42f)
            lineTo(cx, cy + r * 0.75f)
            lineTo(cx - r * 0.28f, cy + r * 0.42f)
            lineTo(cx - r * 0.85f, cy + r * 0.68f)
            close()
          }
        ShipId.PHANTOM ->
          Path().apply {
            moveTo(cx, cy - r * 1.08f)
            lineTo(cx + r * 0.95f, cy + r * 0.35f)
            lineTo(cx + r * 0.45f, cy + r * 0.8f)
            lineTo(cx, cy + r * 0.45f)
            lineTo(cx - r * 0.45f, cy + r * 0.8f)
            lineTo(cx - r * 0.95f, cy + r * 0.35f)
            close()
          }
        ShipId.TITAN ->
          Path().apply {
            moveTo(cx, cy - r * 0.85f)
            lineTo(cx + r * 0.55f, cy - r * 0.45f)
            lineTo(cx + r * 0.96f, cy + r * 0.45f)
            lineTo(cx + r * 0.62f, cy + r * 0.8f)
            lineTo(cx - r * 0.62f, cy + r * 0.8f)
            lineTo(cx - r * 0.96f, cy + r * 0.45f)
            lineTo(cx - r * 0.55f, cy - r * 0.45f)
            close()
          }
      }

    drawPath(hull, color = spec.primaryColor)
    drawPath(hull, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = 3f))
    drawCircle(color = spec.secondaryColor, radius = r * 0.16f, center = Offset(cx, cy - r * 0.08f))
  }
}
