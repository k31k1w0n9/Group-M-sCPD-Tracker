package com.example.scpd_tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.scpd_tracker.ScpdApplication
import com.example.scpd_tracker.model.Event
import com.example.scpd_tracker.model.StageStatus
import com.example.scpd_tracker.ui.theme.ScpdPalette
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val HourMinute = DateTimeFormatter.ofPattern("HH:mm")
private const val CHECKPOINT_START = 2f / 3f

/** Seat grids stay readable up to this many places; bigger events keep the plain bar. */
const val SEAT_GRID_MAX = 60

/** When the checkpoint part of the event begins: the last third, as the Part 1 design promised. */
fun checkpointStart(event: Event): ZonedDateTime =
    event.start.plusSeconds((Duration.between(event.start, event.end).seconds * CHECKPOINT_START).toLong())

fun checkpointStartLabel(event: Event): String = checkpointStart(event).format(HourMinute)

/** "Now" from the app clock (the demo clock in debug builds). */
@Composable
private fun rememberNow(key: Any): Instant {
    val clock = (LocalContext.current.applicationContext as? ScpdApplication)?.container?.clock
    // shortcut: read once per event, not ticking; screens recompose on each data change, enough for the demo.
    return remember(key) { clock?.now() ?: Instant.now() }
}

/**
 * The event as one bar: arrival at the start, the checkpoint in the last third, a pin per scan and a "now" tick.
 * With [arrival] null it is a plain explainer (event details): arrival and checkpoint zones, no pins or tick.
 */
@Composable
fun ScanTimeline(
    event: Event,
    modifier: Modifier = Modifier,
    arrival: StageStatus? = null,
    checkpoint: StageStatus? = null,
    track: Color = ScpdPalette.Navy100,
) {
    val now = rememberNow(event.id)
    val explainer = arrival == null
    val total = Duration.between(event.start, event.end).seconds.coerceAtLeast(1)
    val elapsed = (Duration.between(event.start.toInstant(), now).seconds / total.toFloat()).coerceIn(0f, 1f)
    val ended = !now.isBefore(event.end.toInstant())
    val start = event.start.format(HourMinute)
    val end = event.end.format(HourMinute)
    val left = if (explainer || !event.requiresCheckpoint) "arrival $start" else start
    val right = when {
        !event.requiresCheckpoint -> end
        !explainer && event.state == com.example.scpd_tracker.model.EventState.CheckInClosed -> "check-in closed"
        event.checkpointOpen -> "checkpoint open until $end"
        else -> "checkpoint ${checkpointStartLabel(event)}–$end"
    }
    val summary = buildString {
        append("Event $start to $end. ")
        if (event.requiresCheckpoint) append("Arrival scan at the start, checkpoint scan from ${checkpointStartLabel(event)}. ")
        arrival?.let { append("Arrival: ${it.label}. ") }
        if (event.requiresCheckpoint) checkpoint?.let { append("Checkpoint: ${it.label}. ") }
        if (event.checkpointOpen) append("The checkpoint is open now.")
    }
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = summary }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(if (explainer) 24.dp else 36.dp)) {
            val h = if (explainer) 10.dp.toPx() else 12.dp.toPx()
            val y = (size.height - h) / 2
            val r = CornerRadius(h / 2)
            val zoneX = size.width * CHECKPOINT_START
            drawRoundRect(track, Offset(0f, y), Size(size.width, h), r)
            if (explainer) {
                drawRoundRect(ScpdPalette.Teal500, Offset(0f, y), Size(size.width * 0.1f, h), r)
            } else {
                val done = if (ended) 1f else elapsed
                if (done > 0f) drawRoundRect(ScpdPalette.Navy200, Offset(0f, y), Size(size.width * done, h), r)
            }
            if (event.requiresCheckpoint) {
                when {
                    explainer -> drawRoundRect(ScpdPalette.Gold500, Offset(zoneX, y), Size(size.width - zoneX, h), r)
                    event.checkpointOpen || ended -> {
                        drawRoundRect(ScpdPalette.Gold50, Offset(zoneX, y), Size(size.width - zoneX, h), r)
                        if (event.checkpointOpen) {
                            drawRoundRect(ScpdPalette.Gold500, Offset(zoneX, y - 4.dp.toPx()), Size(size.width * 0.07f, h + 8.dp.toPx()), CornerRadius(4.dp.toPx()))
                        }
                    }
                    else -> {
                        val sw = 2.dp.toPx()
                        drawRoundRect(Color.White, Offset(zoneX, y), Size(size.width - zoneX, h), r)
                        drawRoundRect(
                            ScpdPalette.Gold500, Offset(zoneX + sw / 2, y + sw / 2), Size(size.width - zoneX - sw, h - sw), r,
                            style = Stroke(sw, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                        )
                    }
                }
            }
            if (!explainer) {
                drawPin(arrival, Offset(size.width * 0.09f, size.height / 2))
                if (event.requiresCheckpoint) drawPin(checkpoint, Offset(size.width * 0.8f, size.height / 2))
                if (!ended && elapsed > 0f) {
                    drawRoundRect(ScpdPalette.Navy900, Offset(size.width * elapsed - 1.5.dp.toPx(), 0f), Size(3.dp.toPx(), size.height), CornerRadius(2.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val label = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp)
            Text(left, style = label, color = if (explainer) ScpdPalette.Gold800 else ScpdPalette.Navy800)
            Text(right, style = label.copy(fontWeight = FontWeight.Bold), color = ScpdPalette.Gold800)
        }
    }
}

/** Filled teal = verified, dashed ring = saved on this phone, red ring = rejected, nothing = not scanned yet. */
private fun DrawScope.drawPin(status: StageStatus?, center: Offset) {
    val radius = 11.dp.toPx()
    when (status) {
        StageStatus.VERIFIED -> {
            drawCircle(ScpdPalette.Teal700, radius, center)
            val s = radius * 0.5f
            val w = 2.5.dp.toPx()
            drawLine(Color.White, Offset(center.x - s, center.y), Offset(center.x - s * 0.2f, center.y + s * 0.7f), w, StrokeCap.Round)
            drawLine(Color.White, Offset(center.x - s * 0.2f, center.y + s * 0.7f), Offset(center.x + s, center.y - s * 0.6f), w, StrokeCap.Round)
        }
        StageStatus.PENDING_SYNC -> {
            drawCircle(ScpdPalette.Teal50, radius, center)
            drawCircle(
                ScpdPalette.Teal700, radius - 1.dp.toPx(), center,
                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))),
            )
        }
        StageStatus.REJECTED -> {
            drawCircle(ScpdPalette.Red50, radius, center)
            drawCircle(ScpdPalette.Red700, radius - 1.dp.toPx(), center, style = Stroke(2.dp.toPx()))
        }
        else -> Unit
    }
}

/** A ticket tear line: dashes across, with a half-circle notch at each card edge (the card's shape clips them). */
@Composable
fun TicketPerforation(cardPadding: Dp, modifier: Modifier = Modifier, notchColor: Color = MaterialTheme.colorScheme.background) {
    Canvas(modifier.fillMaxWidth().height(18.dp)) {
        val mid = size.height / 2
        drawLine(
            ScpdPalette.Navy200, Offset(0f, mid), Offset(size.width, mid), 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
        )
        val pad = cardPadding.toPx()
        drawCircle(notchColor, 9.dp.toPx(), Offset(-pad, mid))
        drawCircle(notchColor, 9.dp.toPx(), Offset(size.width + pad, mid))
    }
}

/** One block per place: navy = taken, outlined teal = free. Only for events up to [SEAT_GRID_MAX] places. */
@Composable
fun SeatGrid(taken: Int, capacity: Int, modifier: Modifier = Modifier, compact: Boolean = false) {
    val perRow = if (compact) 20 else 10
    val rows = ((capacity + perRow - 1) / perRow).coerceAtLeast(1)
    val gap = if (compact) 4.dp else 6.dp
    val seatH = if (compact) 10.dp else 14.dp
    val free = (capacity - taken).coerceAtLeast(0)
    Canvas(
        modifier.fillMaxWidth().height(seatH * rows + gap * (rows - 1))
            .semantics { contentDescription = "$taken of $capacity places taken, $free free" },
    ) {
        val g = gap.toPx()
        val w = (size.width - g * (perRow - 1)) / perRow
        val h = seatH.toPx()
        val r = CornerRadius(if (compact) 3.dp.toPx() else 5.dp.toPx())
        val sw = if (compact) 1.5.dp.toPx() else 2.dp.toPx()
        for (i in 0 until capacity) {
            val x = (i % perRow) * (w + g)
            val y = (i / perRow) * (h + g)
            if (i < taken) {
                drawRoundRect(ScpdPalette.Navy900, Offset(x, y), Size(w, h), r)
            } else {
                drawRoundRect(ScpdPalette.Teal50, Offset(x, y), Size(w, h), r)
                drawRoundRect(ScpdPalette.Teal500, Offset(x + sw / 2, y + sw / 2), Size(w - sw, h - sw), r, style = Stroke(sw))
            }
        }
    }
}
