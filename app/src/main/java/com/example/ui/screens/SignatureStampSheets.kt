package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.components.parseHexSafe

private data class DrawStroke(val points: List<Offset>, val colorHex: String, val widthPx: Float)

private val INK_COLORS = listOf("0F172A", "1D4ED8", "DC2626", "059669")

/**
 * Finger-drawing Digital Signature Pad + Official Stamp Builder modal sheet!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureAndStampSheet(
    totalPages: Int = 1,
    showPlacementOptions: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (
        bitmap: Bitmap,
        name: String,
        kind: String,
        saveToLibrary: Boolean,
        pageIndex: Int,
        xFrac: Float,
        yFrac: Float,
        wFrac: Float,
    ) -> Unit,
) {
    var mode by remember { mutableStateOf("SIGNATURE") } // SIGNATURE or STAMP
    var inkHex by remember { mutableStateOf("1D4ED8") }
    var strokeWidth by remember { mutableFloatStateOf(6f) }
    var stampTitle by remember { mutableStateOf("TƏSDİQ EDİLDİ") }
    var stampSub by remember { mutableStateOf("QuadDoc • Rəsmi") }
    var stampCircular by remember { mutableStateOf(true) }
    var saveToLibrary by remember { mutableStateOf(true) }

    var pageIndex by remember { mutableIntStateOf(0) }
    var xFrac by remember { mutableFloatStateOf(0.70f) }
    var yFrac by remember { mutableFloatStateOf(0.82f) }
    var wFrac by remember { mutableFloatStateOf(0.28f) }

    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize(600, 260)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("İmza və Möhür", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "SIGNATURE",
                    onClick = { mode = "SIGNATURE" },
                    label = { Text("Barmaqla imza") },
                )
                FilterChip(
                    selected = mode == "STAMP",
                    onClick = { mode = "STAMP" },
                    label = { Text("Rəsmi möhür") },
                )
            }

            // Ink Color picker
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Rəng:", style = MaterialTheme.typography.labelLarge)
                INK_COLORS.forEach { hex ->
                    val c = parseHexSafe(hex)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (inkHex == hex) 3.dp else 0.dp,
                                color = if (inkHex == hex) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { inkHex = hex },
                    )
                }
            }

            if (mode == "SIGNATURE") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Box {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .onSizeChanged { padSize = it }
                                .pointerInput(inkHex, strokeWidth) {
                                    detectDragGestures(
                                        onDragStart = { offset -> currentPoints = listOf(offset) },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            currentPoints = currentPoints + change.position
                                        },
                                        onDragEnd = {
                                            if (currentPoints.size > 1) {
                                                strokes.add(DrawStroke(currentPoints, inkHex, strokeWidth))
                                            }
                                            currentPoints = emptyList()
                                        },
                                    )
                                },
                        ) {
                            (strokes + listOfNotNull(
                                currentPoints.takeIf { it.size > 1 }?.let { DrawStroke(it, inkHex, strokeWidth) }
                            )).forEach { stroke ->
                                val path = Path()
                                path.moveTo(stroke.points.first().x, stroke.points.first().y)
                                for (i in 1 until stroke.points.size) {
                                    path.lineTo(stroke.points[i].x, stroke.points[i].y)
                                }
                                drawPath(
                                    path = path,
                                    color = parseHexSafe(stroke.colorHex),
                                    style = Stroke(width = stroke.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                        if (strokes.isEmpty() && currentPoints.isEmpty()) {
                            Text(
                                "Barmağınızla buraya imza çəkin",
                                color = Color(0xFF94A3B8),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text("Qalınlıq", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(8.dp))
                        Slider(value = strokeWidth, onValueChange = { strokeWidth = it }, valueRange = 3f..12f, modifier = Modifier.weight(1f))
                    }
                    TextButton(onClick = { strokes.clear() }) { Text("Təmizlə") }
                }
            } else {
                OutlinedTextField(
                    value = stampTitle,
                    onValueChange = { stampTitle = it },
                    label = { Text("Əsas mətn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = stampSub,
                    onValueChange = { stampSub = it },
                    label = { Text("Alt mətn / Tarix / VÖEN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = stampCircular, onClick = { stampCircular = true }, label = { Text("Dairəvi") })
                    FilterChip(selected = !stampCircular, onClick = { stampCircular = false }, label = { Text("Düzbucaqlı") })
                }
                // Live Stamp Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(Color.White, RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val col = parseHexSafe(inkHex)
                    Box(
                        modifier = Modifier
                            .then(
                                if (stampCircular) Modifier.size(90.dp).border(3.dp, col, CircleShape)
                                else Modifier.padding(horizontal = 16.dp).border(3.dp, col, RoundedCornerShape(8.dp)).padding(horizontal = 14.dp, vertical = 10.dp)
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stampTitle.take(18), color = col, style = MaterialTheme.typography.labelSmall)
                            Text(stampSub.take(18), color = col.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (showPlacementOptions) {
                Text("PDF səhifəsində mövqe", style = MaterialTheme.typography.labelLarge)
                if (totalPages > 1) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Səhifə: ${pageIndex + 1}/$totalPages", style = MaterialTheme.typography.labelMedium)
                        TextButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) { Text("Əvvəlki") }
                        TextButton(onClick = { if (pageIndex < totalPages - 1) pageIndex++ }, enabled = pageIndex < totalPages - 1) { Text("Növbəti") }
                    }
                }
                Text("Üfüqi (X): ${(xFrac * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = xFrac, onValueChange = { xFrac = it }, valueRange = 0.15f..0.85f)
                Text("Şaquli (Y): ${(yFrac * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = yFrac, onValueChange = { yFrac = it }, valueRange = 0.12f..0.90f)
                Text("Ölçü: ${(wFrac * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = wFrac, onValueChange = { wFrac = it }, valueRange = 0.15f..0.55f)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = saveToLibrary, onCheckedChange = { saveToLibrary = it })
                Text("Təkrar istifadə üçün yadda saxla", style = MaterialTheme.typography.bodySmall)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("Ləğv et") }
                Button(
                    onClick = {
                        val bmp = if (mode == "SIGNATURE") {
                            renderSignatureBitmap(strokes.toList(), padSize.width.coerceAtLeast(300), padSize.height.coerceAtLeast(160))
                        } else {
                            renderStampBitmap(stampTitle, stampSub, inkHex, stampCircular)
                        }
                        onConfirm(
                            bmp,
                            if (mode == "SIGNATURE") "İmza" else stampTitle.ifBlank { "Möhür" },
                            mode,
                            saveToLibrary,
                            pageIndex,
                            xFrac,
                            yFrac,
                            wFrac,
                        )
                    },
                    enabled = (mode == "STAMP" && stampTitle.isNotBlank()) || (mode == "SIGNATURE" && strokes.isNotEmpty()),
                    modifier = Modifier.weight(1.4f).height(48.dp),
                ) {
                    Text(if (showPlacementOptions) "PDF-ə vur" else "Yadda saxla")
                }
            }
        }
    }
}

private fun renderSignatureBitmap(strokes: List<DrawStroke>, w: Int, h: Int): Bitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(AndroidColor.TRANSPARENT)
    strokes.forEach { s ->
        if (s.points.size < 2) return@forEach
        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#${s.colorHex.removePrefix("#")}")
            style = AndroidPaint.Style.STROKE
            strokeWidth = s.widthPx * 1.4f
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val path = AndroidPath()
        path.moveTo(s.points.first().x, s.points.first().y)
        for (i in 1 until s.points.size) path.lineTo(s.points[i].x, s.points[i].y)
        canvas.drawPath(path, p)
    }
    return bmp
}

private fun renderStampBitmap(title: String, sub: String, colorHex: String, circular: Boolean): Bitmap {
    val w = if (circular) 360 else 440
    val h = if (circular) 360 else 190
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val col = AndroidColor.parseColor("#${colorHex.removePrefix("#")}")
    val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = col
        style = AndroidPaint.Style.STROKE
        strokeWidth = 10f
    }
    val innerPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = col
        style = AndroidPaint.Style.STROKE
        strokeWidth = 3f
    }
    val titlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = col
        textSize = if (circular) 28f else 32f
        textAlign = AndroidPaint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = col
        textSize = 20f
        textAlign = AndroidPaint.Align.CENTER
    }
    if (circular) {
        canvas.drawCircle(w / 2f, h / 2f, 160f, strokePaint)
        canvas.drawCircle(w / 2f, h / 2f, 144f, innerPaint)
        canvas.drawText(title.take(16), w / 2f, h / 2f - 8f, titlePaint)
        canvas.drawText(sub.take(20), w / 2f, h / 2f + 26f, subPaint)
    } else {
        canvas.drawRoundRect(RectF(12f, 12f, w - 12f, h - 12f), 16f, 16f, strokePaint)
        canvas.drawRoundRect(RectF(24f, 24f, w - 24f, h - 24f), 10f, 10f, innerPaint)
        canvas.drawText(title.take(22), w / 2f, h / 2f - 6f, titlePaint)
        canvas.drawText(sub.take(26), w / 2f, h / 2f + 28f, subPaint)
    }
    return bmp
}
