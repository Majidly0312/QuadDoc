package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.core.model.DocFormat
import com.example.core.model.formatFileSize
import com.example.data.local.DocumentEntity
import com.example.data.local.FolderEntity
import com.example.ui.theme.EmeraldBrand
import com.example.ui.theme.EmeraldBrandDeep
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val PRESET_TAGS = listOf("Təcili", "İmzalı", "Qaralama", "Hesabat", "Müqavilə", "Rəsmi")
val FOLDER_COLORS = listOf("22C55E", "2563EB", "E05334", "E03A3A", "8B5CF6", "14B8A6")

fun parseHexSafe(hex: String, fallback: Color = EmeraldBrand): Color =
    runCatching { Color("#${hex.removePrefix("#")}".toColorInt()) }.getOrDefault(fallback)

fun formatIcon(format: DocFormat): ImageVector = when (format) {
    DocFormat.DOCX -> Icons.Outlined.Description
    DocFormat.XLSX -> Icons.Filled.GridOn
    DocFormat.PPTX -> Icons.Filled.Slideshow
    DocFormat.PDF -> Icons.Filled.PictureAsPdf
    DocFormat.TXT -> Icons.Outlined.Description
    DocFormat.CSV -> Icons.Outlined.TableChart
}

fun formatRelativeDate(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val min = diff / 60_000L
    val hour = diff / 3_600_000L
    val hm = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    return when {
        min < 1 -> "İndi"
        min < 60 -> "$min dəq əvvəl"
        hour < 24 -> "Bugün, $hm"
        hour < 48 -> "Dünən, $hm"
        else -> SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

/**
 * Pure geometric QuadDoc brand mark matching the showcase:
 * white folded page + emerald corner flap + bold emerald Q ring and tail.
 */
@Composable
fun QuadDocLogoMark(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Folded white document page path
        val foldX = w * 0.56f
        val foldY = h * 0.14f
        val docRight = w * 0.72f
        val docLeft = w * 0.12f
        val docBottom = h * 0.80f
        val docTop = h * 0.14f
        val r = w * 0.08f

        val docPath = Path().apply {
            moveTo(docLeft + r, docTop)
            lineTo(foldX, docTop)
            lineTo(docRight, docTop + (docRight - foldX))
            lineTo(docRight, docBottom - r)
            quadraticTo(docRight, docBottom, docRight - r, docBottom)
            lineTo(docLeft + r, docBottom)
            quadraticTo(docLeft, docBottom, docLeft, docBottom - r)
            lineTo(docLeft, docTop + r)
            quadraticTo(docLeft, docTop, docLeft + r, docTop)
            close()
        }
        drawPath(
            path = docPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFD9E3DF)),
                start = Offset(docLeft, docTop),
                end = Offset(docRight, docBottom),
            ),
        )
        if (!isDark) {
            drawPath(
                path = docPath,
                color = Color(0x220F1715),
                style = Stroke(width = w * 0.015f),
            )
        }

        // Emerald green top-right corner flap
        val flapPath = Path().apply {
            moveTo(foldX, foldY)
            lineTo(docRight, docTop + (docRight - foldX))
            lineTo(foldX + w * 0.03f, docTop + (docRight - foldX))
            quadraticTo(foldX, docTop + (docRight - foldX), foldX, docTop + (docRight - foldX) - w * 0.03f)
            close()
        }
        drawPath(path = flapPath, color = EmeraldBrand)

        // Minimal document lines
        val lineColor = Color(0xFF3E4B47)
        val lineH = h * 0.055f
        val lx = docLeft + w * 0.09f
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(lx, h * 0.30f),
            size = Size(w * 0.25f, lineH),
            cornerRadius = CornerRadius(lineH / 2f),
        )
        drawRoundRect(
            color = lineColor.copy(alpha = 0.85f),
            topLeft = Offset(lx, h * 0.41f),
            size = Size(w * 0.20f, lineH),
            cornerRadius = CornerRadius(lineH / 2f),
        )
        drawRoundRect(
            color = lineColor.copy(alpha = 0.7f),
            topLeft = Offset(lx, h * 0.52f),
            size = Size(w * 0.14f, lineH),
            cornerRadius = CornerRadius(lineH / 2f),
        )

        // Subtle cutout halo behind emerald Q ring for crisp depth
        val qCx = w * 0.63f
        val qCy = h * 0.62f
        val qOuterR = w * 0.26f
        val qInnerR = w * 0.135f
        drawCircle(
            color = if (isDark) Color(0xFF0D1211) else Color(0xFFF3F6F4),
            radius = qOuterR + w * 0.035f,
            center = Offset(qCx, qCy),
        )

        // Emerald Q outer ring (even-odd)
        val ringPath = Path().apply {
            fillType = PathFillType.EvenOdd
            addOval(androidx.compose.ui.geometry.Rect(qCx - qOuterR, qCy - qOuterR, qCx + qOuterR, qCy + qOuterR))
            addOval(androidx.compose.ui.geometry.Rect(qCx - qInnerR, qCy - qInnerR, qCx + qInnerR, qCy + qInnerR))
        }
        drawPath(
            path = ringPath,
            brush = Brush.linearGradient(
                colors = listOf(EmeraldGlow, EmeraldBrand, EmeraldBrandDeep),
                start = Offset(qCx - qOuterR, qCy - qOuterR),
                end = Offset(qCx + qOuterR, qCy + qOuterR),
            ),
        )

        // Diagonal Q tail stroke
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(EmeraldBrand, EmeraldBrandDeep),
                start = Offset(qCx + w * 0.05f, qCy + w * 0.07f),
                end = Offset(w * 0.89f, h * 0.88f),
            ),
            start = Offset(qCx + w * 0.05f, qCy + w * 0.07f),
            end = Offset(w * 0.89f, h * 0.88f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Two-tone QuadDoc wordmark ("Quad" white/ink + "Doc" emerald green).
 */
@Composable
fun QuadDocWordmark(
    fontSize: TextUnit = 22.sp,
    modifier: Modifier = Modifier,
) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold,
                ),
            ) {
                append("Quad")
            }
            withStyle(
                SpanStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                ),
            ) {
                append("Doc")
            }
        },
        fontSize = fontSize,
        letterSpacing = (-0.5).sp,
        modifier = modifier,
    )
}

/**
 * Microsoft Office-style glossy folded-corner rounded-square format badge (W / X / P / PDF / T / CSV).
 */
@Composable
fun FormatTileIcon(
    format: DocFormat,
    modifier: Modifier = Modifier,
    size: Int = 44,
) {
    val boxSize = size.dp
    Box(
        modifier = modifier.size(boxSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val padX = w * 0.07f
            val padY = h * 0.04f
            val right = w - padX
            val bottom = h - padY
            val fold = w * 0.27f
            val r = w * 0.16f

            val body = Path().apply {
                moveTo(padX + r, padY)
                lineTo(right - fold, padY)
                lineTo(right, padY + fold)
                lineTo(right, bottom - r)
                quadraticTo(right, bottom, right - r, bottom)
                lineTo(padX + r, bottom)
                quadraticTo(padX, bottom, padX, bottom - r)
                lineTo(padX, padY + r)
                quadraticTo(padX, padY, padX + r, padY)
                close()
            }
            drawPath(
                path = body,
                brush = Brush.verticalGradient(
                    colors = listOf(format.accent, format.accentDeep),
                    startY = padY,
                    endY = bottom,
                ),
            )

            // Crisp translucent folded corner flap
            val flap = Path().apply {
                moveTo(right - fold, padY)
                lineTo(right, padY + fold)
                lineTo(right - fold + w * 0.05f, padY + fold)
                quadraticTo(right - fold, padY + fold, right - fold, padY + fold - w * 0.05f)
                close()
            }
            drawPath(path = flap, color = Color.White.copy(alpha = 0.28f))
        }

        val isPdfOrCsv = format == DocFormat.PDF || format == DocFormat.CSV
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = (size * 0.06f).dp),
        ) {
            if (format == DocFormat.PDF) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = format.label,
                    tint = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size((size * 0.34f).dp),
                )
                Text(
                    text = "PDF",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size * 0.19f).sp,
                    lineHeight = (size * 0.20f).sp,
                    letterSpacing = 0.3.sp,
                )
            } else {
                Text(
                    text = format.shortGlyph,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size * (if (isPdfOrCsv) 0.24f else 0.44f)).sp,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun FormatPillBadge(format: DocFormat, modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val tintBg = if (isDark) format.darkTint else format.lightTint
    Surface(
        modifier = modifier,
        color = tintBg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = format.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isDark) format.accent.copy(alpha = 0.95f) else format.accentDeep,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun DocumentListCard(
    doc: DocumentEntity,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onConvertPdf: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit = {},
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onEditTags: () -> Unit = {},
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val format = DocFormat.fromExtension(doc.extension)
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("doc_card_${doc.id}")
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 11.dp, bottom = 11.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                FormatTileIcon(format = format, size = 44)
                if (doc.isEncrypted) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(17.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = "Parollu",
                            tint = Color.White,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (doc.title.endsWith(".${doc.extension}", ignoreCase = true)) doc.title
                    else "${doc.title}.${doc.extension.lowercase()}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${formatFileSize(doc.sizeBytes)} • ${formatRelativeDate(doc.lastOpenedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (doc.signatureCount > 0) {
                        Icon(
                            Icons.Outlined.Draw,
                            contentDescription = "İmzalı",
                            tint = SuccessGreen,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                val tags = doc.tagList()
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        tags.take(2).forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(5.dp),
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_btn_${doc.id}"),
            ) {
                Icon(
                    imageVector = if (doc.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (doc.isFavorite) "Seçilmişlərdən çıxar" else "Seçilmişlərə əlavə et",
                    tint = if (doc.isFavorite) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(19.dp),
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_btn_${doc.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Daha çox",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (format != DocFormat.PDF && !doc.isEncrypted) {
                        DropdownMenuItem(
                            text = { Text("PDF-ə çevir") },
                            leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                            onClick = { menuExpanded = false; onConvertPdf() },
                        )
                    }
                    if (!doc.isEncrypted) {
                        DropdownMenuItem(
                            text = { Text("Çap et") },
                            leadingIcon = { Icon(Icons.Outlined.Print, null) },
                            onClick = { menuExpanded = false; onPrint() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Paylaş") },
                        leadingIcon = { Icon(Icons.Outlined.Share, null) },
                        onClick = { menuExpanded = false; onShare() },
                    )
                    DropdownMenuItem(
                        text = { Text("Etiketlər") },
                        leadingIcon = { Icon(Icons.Outlined.Label, null) },
                        onClick = { menuExpanded = false; onEditTags() },
                    )
                    DropdownMenuItem(
                        text = { Text("Adını dəyiş") },
                        leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null) },
                        onClick = { menuExpanded = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("Qovluğa köçür") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.DriveFileMove, null) },
                        onClick = { menuExpanded = false; onMoveFolder() },
                    )
                    DropdownMenuItem(
                        text = { Text("Zibil qutusuna at", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onDelete() },
                    )
                }
            }
        }
    }
}

@Composable
fun TrashedDocumentCard(
    doc: DocumentEntity,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val format = DocFormat.fromExtension(doc.extension)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 11.dp, bottom = 11.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormatTileIcon(format = format, size = 42)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatFileSize(doc.sizeBytes)} • Silinib: ${doc.deletedAt?.let(::formatRelativeDate).orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRestore) {
                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Bərpa et", tint = SuccessGreen)
            }
            IconButton(onClick = onDeleteForever) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Birdəfəlik sil", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun DocumentGridCard(
    doc: DocumentEntity,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val format = DocFormat.fromExtension(doc.extension)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FormatTileIcon(format = format, size = 40)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (doc.isEncrypted) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = "Parollu",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (doc.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Seçilmiş",
                            tint = if (doc.isFavorite) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onMoreClick) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Seçimlər",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = doc.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FormatPillBadge(format = format)
                Text(
                    text = formatFileSize(doc.sizeBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun EmptyDocumentsState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun InlineBannerAdSlot(
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("banner_ad_slot"),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(4.dp),
                ) {
                    Text(
                        text = "AD",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "AdMob Banner • Maneəsiz yerləşdirmə",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onUpgradeClick) {
                Icon(Icons.Outlined.WorkspacePremium, null, modifier = Modifier.size(15.dp), tint = GoldAccent)
                Spacer(Modifier.width(4.dp))
                Text("Pro", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun RenameDocumentDialog(currentTitle: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember(currentTitle) { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sənədin adını dəyiş") },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Yeni ad") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { Button(onClick = { onConfirm(text) }, enabled = text.trim().isNotEmpty()) { Text("Yadda saxla") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}

@Composable
fun MoveFolderDialog(
    currentFolder: String,
    folders: List<FolderEntity>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val folderItems = folders.ifEmpty {
        listOf(
            FolderEntity(name = "Şəxsi", colorHex = "22C55E"),
            FolderEntity(name = "İş", colorHex = "2563EB"),
            FolderEntity(name = "Şablonlar", colorHex = "E05334"),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Qovluğa köçür") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                folderItems.forEach { folder ->
                    val selected = folder.name == currentFolder
                    val tint = parseHexSafe(folder.colorHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(folder.name) },
                        color = if (selected) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(tint))
                                Spacer(Modifier.width(10.dp))
                                Text(folder.name, style = MaterialTheme.typography.titleSmall)
                            }
                            if (selected) {
                                Text("Seçili", style = MaterialTheme.typography.labelSmall, color = tint)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Bağla") } },
    )
}

@Composable
fun CreateFolderDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf(FOLDER_COLORS.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni qovluq yarat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Qovluq adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Qovluq rəngi", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FOLDER_COLORS.forEach { hex ->
                        val c = parseHexSafe(hex)
                        val active = hex == colorHex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (active) 3.dp else 0.dp,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorHex = hex },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, colorHex) }, enabled = name.trim().isNotEmpty()) { Text("Yarat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEditorDialog(
    docTitle: String,
    initialTags: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val selected = remember(initialTags) { mutableStateListOf<String>().apply { addAll(initialTags) } }
    var custom by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Etiketlər: $docTitle", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (PRESET_TAGS + selected).distinct().forEach { tag ->
                        val isOn = selected.contains(tag)
                        FilterChip(
                            selected = isOn,
                            onClick = { if (isOn) selected.remove(tag) else selected.add(tag) },
                            label = { Text("#$tag") },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = custom,
                        onValueChange = { custom = it },
                        label = { Text("Xüsusi etiket") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val clean = custom.trim().removePrefix("#")
                            if (clean.isNotEmpty() && !selected.contains(clean)) selected.add(clean)
                            custom = ""
                        },
                    ) { Text("Əlavə et") }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(selected.toList()) }) { Text("Saxla") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}

@Composable
fun PasswordDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var pwd by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    label = { Text("Parol") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(pwd) }, enabled = pwd.length >= 4) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}

@Composable
fun DeleteConfirmDialog(
    title: String,
    message: String = "“$title” Zibil qutusuna köçürüləcək (istənilən vaxt bərpa edə bilərsiniz).",
    confirmLabel: String = "Zibil qutusuna at",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text(confirmLabel, color = Color.White) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}

@Composable
fun CreateDocumentDialog(
    onDismiss: () -> Unit,
    onCreate: (DocFormat, String) -> Unit,
) {
    var selected by remember { mutableStateOf(DocFormat.DOCX) }
    var title by remember { mutableStateOf("") }
    val options = listOf(DocFormat.DOCX, DocFormat.XLSX, DocFormat.PPTX, DocFormat.TXT, DocFormat.CSV)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni sənəd yarat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Sənəd adı (istəyə bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { fmt ->
                        val active = fmt == selected
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selected = fmt },
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (active) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FormatTileIcon(format = fmt, size = 34)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(fmt.label, style = MaterialTheme.typography.titleSmall)
                                    Text(fmt.descriptionAz, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(selected, title) }, modifier = Modifier.testTag("confirm_create_doc_btn")) { Text("Yarat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ləğv et") } },
    )
}
