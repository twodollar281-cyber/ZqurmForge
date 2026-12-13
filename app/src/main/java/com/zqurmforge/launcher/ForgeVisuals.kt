package com.zqurmforge.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object ForgePalette {
    val background = Color(0xFF090C0B)
    val surface = Color(0xFF121815)
    val surfaceRaised = Color(0xFF1B241F)
    val surfaceSoft = Color(0xFF202B25)
    val lime = Color(0xFFD2F36B)
    val limeDim = Color(0xFF9CB84F)
    val jade = Color(0xFF73D6B2)
    val amber = Color(0xFFFFB86B)
    val text = Color(0xFFF2F5EC)
    val muted = Color(0xFFA0AA9F)
    val faint = Color(0xFF68746B)
    val danger = Color(0xFFFF8585)
}

@Composable
internal fun ForgeMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension
        drawRoundRect(
            color = ForgePalette.lime.copy(alpha = .12f),
            size = size,
            cornerRadius = CornerRadius(s * .28f)
        )
        drawRoundRect(
            color = ForgePalette.lime.copy(alpha = .65f),
            size = size,
            cornerRadius = CornerRadius(s * .28f),
            style = Stroke(width = s * .045f)
        )
        val cx = size.width / 2f
        val cy = size.height / 2f
        val glyph = Path().apply {
            moveTo(cx, s * .19f)
            lineTo(s * .78f, s * .38f)
            lineTo(s * .62f, s * .38f)
            lineTo(cx, s * .57f)
            lineTo(s * .38f, s * .43f)
            lineTo(s * .38f, s * .68f)
            lineTo(cx, s * .82f)
            lineTo(s * .22f, s * .64f)
            lineTo(s * .22f, s * .34f)
            close()
        }
        drawPath(glyph, ForgePalette.lime)
        drawLine(
            color = ForgePalette.jade,
            start = Offset(cx, s * .58f),
            end = Offset(s * .76f, s * .78f),
            strokeWidth = s * .055f
        )
    }
}

@Composable
internal fun ForgeLandscape(modifier: Modifier = Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(30.dp))) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF263B32), Color(0xFF172B2A), Color(0xFF101A19), Color(0xFF111612)),
                startY = 0f,
                endY = h
            ),
            size = size
        )

        // Quiet stars and a distant moon give the world its own atmosphere.
        for (i in 0..34) {
            val x = ((i * 83 + 29) % 997) / 997f * w
            val y = ((i * 47 + 13) % 463) / 700f * h
            val r = if (i % 6 == 0) 2.1f else 1.1f
            drawCircle(Color(0xFFE7F2D5).copy(alpha = if (i % 4 == 0) .72f else .34f), r, Offset(x, y))
        }
        val moon = Offset(w * .79f, h * .25f)
        drawCircle(Color(0xFFD2F36B).copy(alpha = .07f), h * .16f, moon)
        drawCircle(Color(0xFFE2EDC7).copy(alpha = .82f), h * .075f, moon)
        drawCircle(Color(0xFF263B32), h * .067f, Offset(moon.x + h * .025f, moon.y - h * .012f))

        // Far mountains.
        val far = Path().apply {
            moveTo(0f, h * .65f)
            lineTo(w * .14f, h * .48f)
            lineTo(w * .24f, h * .56f)
            lineTo(w * .43f, h * .31f)
            lineTo(w * .56f, h * .48f)
            lineTo(w * .71f, h * .39f)
            lineTo(w, h * .58f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(far, Color(0xFF263B34))
        val near = Path().apply {
            moveTo(0f, h * .73f)
            lineTo(w * .22f, h * .61f)
            lineTo(w * .39f, h * .72f)
            lineTo(w * .64f, h * .54f)
            lineTo(w * .79f, h * .66f)
            lineTo(w, h * .55f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(near, Color(0xFF1A2C25))

        // A faint forge-ring behind the ridge.
        drawCircle(
            color = ForgePalette.lime.copy(alpha = .11f),
            radius = h * .205f,
            center = Offset(w * .82f, h * .62f),
            style = Stroke(width = h * .006f)
        )
        drawCircle(
            color = ForgePalette.jade.copy(alpha = .08f),
            radius = h * .225f,
            center = Offset(w * .82f, h * .62f),
            style = Stroke(width = h * .003f)
        )

        // Voxel cliffs at the bottom edge.
        drawRect(Color(0xFF243C2A), Offset(0f, h * .79f), Size(w, h * .21f))
        for (i in 0..18) {
            val x = i * (w / 18f)
            val blockW = w / 18f + 1f
            val rise = ((i * 37 + 19) % 49) / 100f * h
            val top = h * .89f - rise * .48f
            val color = when (i % 4) {
                0 -> Color(0xFF314B32)
                1 -> Color(0xFF263F2D)
                2 -> Color(0xFF3B5535)
                else -> Color(0xFF1E382B)
            }
            drawRect(color, Offset(x, top), Size(blockW, h - top))
            drawRect(color.copy(alpha = .5f), Offset(x, top), Size(blockW, h * .018f))
        }

        // Small blocky trees, kept behind the text-safe zone.
        val treeXs = listOf(.08f, .18f, .71f, .91f)
        treeXs.forEachIndexed { index, fraction ->
            val x = w * fraction
            val baseY = h * (.87f + (index % 2) * .035f)
            val trunkW = w * .018f
            drawRect(Color(0xFF493C2C), Offset(x, baseY - h * .15f), Size(trunkW, h * .15f))
            drawRect(Color(0xFF36563A), Offset(x - w * .035f, baseY - h * .23f), Size(w * .085f, h * .09f))
            drawRect(Color(0xFF456A42), Offset(x - w * .023f, baseY - h * .30f), Size(w * .061f, h * .085f))
            drawRect(Color(0xFF567B48), Offset(x - w * .009f, baseY - h * .35f), Size(w * .033f, h * .06f))
        }

        // A few lit windows make the silhouette feel inhabited.
        for (i in 0..5) {
            val x = w * (.34f + i * .055f)
            val y = h * (.83f + (i % 2) * .045f)
            drawRect(Color(0xFFD2F36B).copy(alpha = .72f), Offset(x, y), Size(w * .012f, h * .018f))
        }
    }
}

@Composable
internal fun ForgeEyebrow(text: String, color: Color = ForgePalette.lime) {
    Text(
        text = text,
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.65.sp
    )
}

@Composable
internal fun ForgePill(
    text: String,
    color: Color = ForgePalette.lime,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = .12f),
        shape = CircleShape,
        contentColor = color
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = .85.sp
        )
    }
}

@Composable
internal fun ForgeCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        color = ForgePalette.surface,
        shape = RoundedCornerShape(21.dp),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
internal fun ForgeDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f)))
}
