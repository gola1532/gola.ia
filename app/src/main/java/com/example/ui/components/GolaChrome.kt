package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import java.io.InputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun GolaOrbAvatar(
    size: Dp = 44.dp,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (pulsing) 1.09f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (pulsing) 850 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbScale"
    )
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_gola_orb_1798594337745)
    } else null

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .border(
                width = if (pulsing) 2.dp else 1.dp,
                brush = Brush.sweepGradient(listOf(ElectricBlue, CyberCyan, PureWhite.copy(alpha = 0.6f), ElectricBlue)),
                shape = CircleShape
            )
            .background(ObsidianVoid),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_gola_orb_1798594337745,
            contentDescription = "Avatar da inteligência GOLA.IA",
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun GolaGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ObsidianBorder.copy(alpha = 0.75f),
    containerColor: Color = ObsidianElevated.copy(alpha = 0.88f),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val baseModifier = modifier
        .clip(RoundedCornerShape(20.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    Surface(
        modifier = baseModifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun ModelStatusPill(
    modelLabel: String,
    isOnline: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = ObsidianGlass.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, if (isOnline) ElectricBlue.copy(alpha = 0.45f) else WarningAmber.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isOnline) SuccessEmerald else WarningAmber)
            )
            Text(
                text = modelLabel,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ConfidenceBadge(confidence: String, modifier: Modifier = Modifier) {
    val (label, color) = when (confidence.lowercase()) {
        "alta" -> "Confiança alta" to SuccessEmerald
        "media", "média" -> "Confiança média" to WarningAmber
        "baixa" -> "Confirmar dados" to WarningAmber
        else -> return
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Lightweight rich renderer supporting code blocks (with copy button), headings, and bullet lists.
 */
@Composable
fun RichGolaText(
    content: String,
    textColor: Color = PureWhite,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val segments = parseCodeSegments(content)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        segments.forEach { segment ->
            if (segment.isCode) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianGlass.copy(alpha = 0.7f))
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = segment.language.ifBlank { "código" },
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberCyan
                            )
                            IconButton(
                                onClick = { copyTextToClipboard(context, segment.body) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copiar código",
                                    tint = PureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = segment.body.trimEnd(),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.96f),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                val lines = segment.body.trim('\n').lines()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    lines.forEach { line ->
                        when {
                            line.startsWith("### ") -> Text(
                                text = line.removePrefix("### ").replace("**", ""),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CyberCyan,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            line.startsWith("## ") -> Text(
                                text = line.removePrefix("## ").replace("**", ""),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            line.startsWith("# ") -> Text(
                                text = line.removePrefix("# ").replace("**", ""),
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            line.isBlank() -> Spacer(modifier = Modifier.height(4.dp))
                            else -> Text(
                                text = line.replace("**", ""),
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class TextSegment(
    val body: String,
    val isCode: Boolean,
    val language: String = ""
)

private fun parseCodeSegments(input: String): List<TextSegment> {
    val result = mutableListOf<TextSegment>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > lastIndex) {
            result.add(TextSegment(input.substring(lastIndex, match.range.first), isCode = false))
        }
        result.add(
            TextSegment(
                body = match.groupValues[2],
                isCode = true,
                language = match.groupValues[1]
            )
        )
        lastIndex = match.range.last + 1
    }
    if (lastIndex < input.length) {
        result.add(TextSegment(input.substring(lastIndex), isCode = false))
    }
    return result.ifEmpty { listOf(TextSegment(input, isCode = false)) }
}

fun copyTextToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("GOLA.IA", text))
}

fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        var sample = 1
        while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}

fun readTextFromUri(context: Context, uri: Uri, maxBytes: Int = 60_000): String? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { input: InputStream ->
            val buffer = ByteArray(maxBytes)
            val read = input.read(buffer)
            if (read > 0) String(buffer, 0, read, Charsets.UTF_8) else ""
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
fun HeroBannerBackground(
    modifier: Modifier = Modifier,
    alpha: Float = 0.55f
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_gola_hero_1798594336472)
    } else null
    AsyncImage(
        model = R.drawable.img_gola_hero_1798594336472,
        contentDescription = null,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .alpha(alpha)
    )
}

/**
 * Ensures mouse-wheel scroll events always scroll LazyColumns cleanly (even when forwarded by
 * browser-based streaming emulators) without double-scrolling when LazyColumn already consumes them.
 */
@Composable
fun Modifier.golaMouseWheelScroll(
    listState: LazyListState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    onUserScrollUp: () -> Unit = {}
): Modifier {
    val stepPx = with(LocalDensity.current) { 88.dp.toPx() }
    val latestOnUserScrollUp by rememberUpdatedState(onUserScrollUp)
    return this
        .pointerInput(listState) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Scroll) {
                        val dy = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                        if (dy < 0f) latestOnUserScrollUp()
                    }
                }
            }
        }
        .pointerInput(listState, stepPx) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    if (event.type == PointerEventType.Scroll) {
                        val change = event.changes.firstOrNull() ?: continue
                        val dy = change.scrollDelta.y
                        if (dy != 0f && !change.isConsumed) {
                            coroutineScope.launch {
                                listState.scrollBy(dy * stepPx)
                            }
                            change.consume()
                        }
                    }
                }
            }
        }
}

/**
 * Interactive, high-contrast vertical scrollbar designed for both touch and mouse dragging/clicking.
 */
@Composable
fun GolaVerticalScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    onUserScrollUp: () -> Unit = {},
    onDragStateChange: (Boolean) -> Unit = {}
) {
    val isScrollable by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    if (!isScrollable) return

    val coroutineScope = rememberCoroutineScope()
    var isDraggingThumb by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(24.dp)
            .padding(vertical = 8.dp)
            .testTag("gola_vertical_scrollbar"),
        contentAlignment = Alignment.TopCenter
    ) {
        val density = LocalDensity.current
        val trackHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val scrollMetrics by remember(listState, trackHeightPx) {
            derivedStateOf {
                val info = listState.layoutInfo
                val totalItems = info.totalItemsCount.coerceAtLeast(1)
                val visibleItems = info.visibleItemsInfo
                val viewportPx = (info.viewportEndOffset - info.viewportStartOffset)
                    .toFloat()
                    .coerceAtLeast(1f)
                val avgItemPx = if (visibleItems.isNotEmpty()) {
                    visibleItems.map { it.size }.average().toFloat().coerceAtLeast(1f)
                } else {
                    viewportPx
                }
                val estimatedTotalPx = (avgItemPx * totalItems).coerceAtLeast(viewportPx)
                val maxScrollPx = (estimatedTotalPx - viewportPx).coerceAtLeast(1f)
                val estimatedOffsetPx = (
                    listState.firstVisibleItemIndex * avgItemPx +
                        listState.firstVisibleItemScrollOffset
                    ).coerceAtLeast(0f)
                val progress = when {
                    !listState.canScrollBackward -> 0f
                    !listState.canScrollForward -> 1f
                    else -> (estimatedOffsetPx / maxScrollPx).coerceIn(0f, 1f)
                }
                val thumbFraction = (viewportPx / estimatedTotalPx).coerceIn(0.14f, 0.72f)
                val thumbPx = (trackHeightPx * thumbFraction).coerceAtLeast(with(density) { 42.dp.toPx() })
                    .coerceAtMost(trackHeightPx)
                val maxThumbTravelPx = (trackHeightPx - thumbPx).coerceAtLeast(1f)
                Triple(thumbPx, maxThumbTravelPx * progress, maxScrollPx / maxThumbTravelPx)
            }
        }

        val (thumbHeightPx, thumbOffsetPx, scrollRatio) = scrollMetrics
        val thumbHeightDp = with(density) { thumbHeightPx.toDp() }
        val latestThumbOffsetPx by rememberUpdatedState(thumbOffsetPx)
        val latestThumbHeightPx by rememberUpdatedState(thumbHeightPx)
        val latestScrollRatio by rememberUpdatedState(scrollRatio)
        val latestOnUserScrollUp by rememberUpdatedState(onUserScrollUp)
        val latestOnDragStateChange by rememberUpdatedState(onDragStateChange)

        // Background track + tap-to-page + drag-to-scroll
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(24.dp)
                .clip(RoundedCornerShape(50.dp))
                .pointerInput(listState) {
                    detectTapGestures { offset ->
                        val viewportPx = (
                            listState.layoutInfo.viewportEndOffset -
                                listState.layoutInfo.viewportStartOffset
                            ).toFloat().coerceAtLeast(240f)
                        if (offset.y < latestThumbOffsetPx) {
                            latestOnUserScrollUp()
                            coroutineScope.launch {
                                listState.animateScrollBy(-viewportPx * 0.8f)
                            }
                        } else if (offset.y > latestThumbOffsetPx + latestThumbHeightPx) {
                            coroutineScope.launch {
                                listState.animateScrollBy(viewportPx * 0.8f)
                            }
                        }
                    }
                }
                .pointerInput(listState) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            isDraggingThumb = true
                            latestOnDragStateChange(true)
                        },
                        onDragEnd = {
                            isDraggingThumb = false
                            latestOnDragStateChange(false)
                        },
                        onDragCancel = {
                            isDraggingThumb = false
                            latestOnDragStateChange(false)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            if (dragAmount < 0f) latestOnUserScrollUp()
                            coroutineScope.launch {
                                listState.scrollBy(dragAmount * latestScrollRatio)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            // Track rail
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(8.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(ObsidianBorder.copy(alpha = 0.55f))
            )
            // Draggable thumb
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, thumbOffsetPx.roundToInt()) }
                    .width(if (isDraggingThumb) 12.dp else 10.dp)
                    .height(thumbHeightDp)
                    .clip(RoundedCornerShape(50.dp))
                    .background(
                        Brush.verticalGradient(
                            if (isDraggingThumb) listOf(CyberCyan, ElectricBlue)
                            else listOf(CyberCyan.copy(alpha = 0.9f), ElectricBlue.copy(alpha = 0.9f))
                        )
                    )
            )
        }
    }
}

/**
 * Mouse- and touch-friendly Up/Down page buttons for effortless scrolling on any input device.
 */
@Composable
fun GolaScrollStepButtons(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    onUserScrollUp: () -> Unit = {}
) {
    val canScrollUp by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val canScrollDown by remember(listState) { derivedStateOf { listState.canScrollForward } }
    if (!canScrollUp && !canScrollDown) return

    val coroutineScope = rememberCoroutineScope()

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = ObsidianGlass.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                enabled = canScrollUp,
                onClick = {
                    onUserScrollUp()
                    val step = (listState.layoutInfo.viewportEndOffset -
                        listState.layoutInfo.viewportStartOffset).toFloat().coerceAtLeast(240f)
                    coroutineScope.launch {
                        listState.animateScrollBy(-step * 0.8f)
                    }
                },
                modifier = Modifier.testTag("scroll_step_up_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "Rolar conversa para cima",
                    tint = if (canScrollUp) CyberCyan else ObsidianBorder,
                    modifier = Modifier.size(26.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp)
                    .background(ObsidianBorder.copy(alpha = 0.7f))
            )
            IconButton(
                enabled = canScrollDown,
                onClick = {
                    val step = (listState.layoutInfo.viewportEndOffset -
                        listState.layoutInfo.viewportStartOffset).toFloat().coerceAtLeast(240f)
                    coroutineScope.launch {
                        listState.animateScrollBy(step * 0.8f)
                    }
                },
                modifier = Modifier.testTag("scroll_step_down_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Rolar conversa para baixo",
                    tint = if (canScrollDown) CyberCyan else ObsidianBorder,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
