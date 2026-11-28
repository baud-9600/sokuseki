package de.asdfghasdfgh.sokuseki

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text.TextMMD

/** The white screen under the Messages-style bar: title, heavy rule, then the content. */
@Composable
fun Screen(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                BarIcon(BarIcons.Back, onBack)
                Spacer(Modifier.width(4.dp))
            } else {
                Spacer(Modifier.width(16.dp))
            }
            TextMMD(
                title,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            actions()
        }
        HorizontalDividerMMD()
        content()
    }
}

/** A 72 dp row: a bold line, an optional second line, something at the end, a dotted rule below. */
@Composable
fun ListRow(
    title: String,
    detail: String? = null,
    bold: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(72.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            TextMMD(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
                TextMMD(detail, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing()
    }
    DottedDivider()
}

@Composable
fun DottedDivider() {
    Canvas(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp)) {
        drawLine(
            Color.Black,
            Offset(0f, size.height / 2),
            Offset(size.width, size.height / 2),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 3f)),
        )
    }
}

/** Top-bar glyphs in the stock line style: black, a 2.5 dp stroke, nothing filled. */
object BarIcons {
    val Back: DrawScope.() -> Unit = {
        val w = 2.5.dp.toPx()
        drawLine(Color.Black, Offset(size.width * 0.62f, size.height * 0.28f), Offset(size.width * 0.38f, size.height * 0.5f), w, StrokeCap.Round)
        drawLine(Color.Black, Offset(size.width * 0.38f, size.height * 0.5f), Offset(size.width * 0.62f, size.height * 0.72f), w, StrokeCap.Round)
    }

    val Plus: DrawScope.() -> Unit = {
        val w = 2.5.dp.toPx()
        drawLine(Color.Black, Offset(size.width * 0.5f, size.height * 0.25f), Offset(size.width * 0.5f, size.height * 0.75f), w, StrokeCap.Round)
        drawLine(Color.Black, Offset(size.width * 0.25f, size.height * 0.5f), Offset(size.width * 0.75f, size.height * 0.5f), w, StrokeCap.Round)
    }

    val More: DrawScope.() -> Unit = {
        val r = 2.dp.toPx()
        listOf(0.3f, 0.5f, 0.7f).forEach { y ->
            drawCircle(Color.Black, r, Offset(size.width * 0.5f, size.height * y))
        }
    }

    /** The triangle that starts the service. */
    val Play: DrawScope.() -> Unit = {
        val w = 2.5.dp.toPx()
        val triangle = Path().apply {
            moveTo(size.width * 0.38f, size.height * 0.24f)
            lineTo(size.width * 0.76f, size.height * 0.5f)
            lineTo(size.width * 0.38f, size.height * 0.76f)
            close()
        }
        drawPath(triangle, Color.Black, style = Stroke(w, join = StrokeJoin.Round))
    }

    /** The square that stops it. */
    val Stop: DrawScope.() -> Unit = {
        val w = 2.5.dp.toPx()
        val left = size.width * 0.28f
        val right = size.width * 0.72f
        val top = size.height * 0.28f
        val bottom = size.height * 0.72f
        drawLine(Color.Black, Offset(left, top), Offset(right, top), w, StrokeCap.Round)
        drawLine(Color.Black, Offset(right, top), Offset(right, bottom), w, StrokeCap.Round)
        drawLine(Color.Black, Offset(right, bottom), Offset(left, bottom), w, StrokeCap.Round)
        drawLine(Color.Black, Offset(left, bottom), Offset(left, top), w, StrokeCap.Round)
    }

    /** Still's settings glyph: three lines, each with a knob. */
    val Settings: DrawScope.() -> Unit = {
        val k = size.width / 24f
        val w = 2f * k
        listOf(6f to 15f, 12f to 7f, 18f to 13f).forEach { (y, knob) ->
            drawLine(Color.Black, Offset(3f * k, y * k), Offset((knob - 2f) * k, y * k), w, StrokeCap.Round)
            drawLine(Color.Black, Offset((knob + 2f) * k, y * k), Offset(21f * k, y * k), w, StrokeCap.Round)
            drawCircle(Color.Black, 2f * k, Offset(knob * k, y * k), style = Stroke(w))
        }
    }
}

/** A 48 dp target around a 24 dp glyph, as a top bar wants. */
@Composable
fun BarIcon(
    draw: DrawScope.() -> Unit,
    onClick: () -> Unit,
    contentDescription: String? = null,
) {
    Box(
        Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(30.dp), onDraw = draw)
    }
}
