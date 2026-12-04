package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Custom TactiCode waveform-into-Morse mark:
 * dot -> pulse bars (medium, tall, medium) -> dash -> dash -> dot.
 */
@Composable
fun TactiCodeLogo(
    modifier: Modifier = Modifier.size(width = 62.dp, height = 28.dp),
    tint: Color = MaterialTheme.colorScheme.onBackground
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f

        val dotRadius = h * 0.085f
        val barWidth = w * 0.055f
        val dashWidth = w * 0.115f
        val dashHeight = h * 0.14f
        val barCorner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val dashCorner = CornerRadius(dashHeight / 2f, dashHeight / 2f)

        // 1. Left dot
        drawCircle(
            color = tint,
            radius = dotRadius,
            center = Offset(x = w * 0.06f, y = cy)
        )

        // 2. Short-medium vertical bar
        val bar1H = h * 0.44f
        drawRoundRect(
            color = tint,
            topLeft = Offset(x = w * 0.16f, y = cy - bar1H / 2f),
            size = Size(width = barWidth, height = bar1H),
            cornerRadius = barCorner
        )

        // 3. Tall center vertical bar
        val bar2H = h * 0.94f
        drawRoundRect(
            color = tint,
            topLeft = Offset(x = w * 0.285f, y = cy - bar2H / 2f),
            size = Size(width = barWidth, height = bar2H),
            cornerRadius = barCorner
        )

        // 4. Medium vertical bar
        val bar3H = h * 0.50f
        drawRoundRect(
            color = tint,
            topLeft = Offset(x = w * 0.41f, y = cy - bar3H / 2f),
            size = Size(width = barWidth, height = bar3H),
            cornerRadius = barCorner
        )

        // 5. First Morse dash
        drawRoundRect(
            color = tint,
            topLeft = Offset(x = w * 0.54f, y = cy - dashHeight / 2f),
            size = Size(width = dashWidth, height = dashHeight),
            cornerRadius = dashCorner
        )

        // 6. Second Morse dash
        drawRoundRect(
            color = tint,
            topLeft = Offset(x = w * 0.72f, y = cy - dashHeight / 2f),
            size = Size(width = dashWidth, height = dashHeight),
            cornerRadius = dashCorner
        )

        // 7. Right dot
        drawCircle(
            color = tint,
            radius = dotRadius,
            center = Offset(x = w * 0.93f, y = cy)
        )
    }
}
