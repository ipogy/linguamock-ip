package com.linguamock.jp.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linguamock.jp.domain.model.GraphicTableData
import com.linguamock.jp.ui.theme.AppColors
import com.linguamock.jp.ui.theme.TabularNumberStyle
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GraphicTableCard(table: GraphicTableData, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.2.dp, AppColors.PrimaryBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GraphicTableTitleRow(title = table.title, subtitle = table.subtitle)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(8.dp))
            ) {
                GraphicTableRow(cells = table.headers, isHeader = true, bgColor = AppColors.SurfaceAlt)
                table.rows.forEachIndexed { idx, row ->
                    HorizontalDivider(color = AppColors.Border, thickness = 0.8.dp)
                    val rowBg = if (idx % 2 == 0) AppColors.Surface else AppColors.Background
                    GraphicTableRow(cells = row, isHeader = false, bgColor = rowBg)
                }
            }
            if (table.footnote.isNotBlank()) {
                Text(text = table.footnote, fontSize = 12.sp, color = AppColors.TextMuted)
            }
        }
    }
}

@Composable
private fun GraphicTableTitleRow(title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = AppColors.PrimaryDark,
            modifier = Modifier.weight(1f)
        )
        if (subtitle.isNotBlank()) {
            StatusPill(text = subtitle, containerColor = AppColors.PrimaryBg, contentColor = AppColors.Primary)
        }
    }
}

@Composable
private fun GraphicTableRow(cells: List<String>, isHeader: Boolean, bgColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cells.forEachIndexed { colIdx, cell ->
            val weight = if (isHeader || colIdx == 0) FontWeight.Bold else FontWeight.Normal
            val color = when {
                isHeader -> AppColors.TextSecondary
                colIdx == 0 -> AppColors.TextPrimary
                else -> AppColors.TextSecondary
            }
            Text(text = cell, fontSize = 12.sp, fontWeight = weight, color = color, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun PhotoImageBox(photoPathOrAsset: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photoPathOrAsset) {
        value = if (photoPathOrAsset.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) { decodeSampledBitmap(context, photoPathOrAsset) }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(224.dp),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.SurfaceAlt,
        border = BorderStroke(1.2.dp, AppColors.Border)
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = "Part 1 写真",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(text = "写真を読み込み中...", color = AppColors.TextMuted, fontSize = 13.sp)
            }
        }
    }
}

private object PhotoDecodeConfig {
    const val MAX_WIDTH_PX = 800
    const val MAX_HEIGHT_PX = 600
    const val ASSETS_PREFIX = "assets/"
}

private fun decodeSampledBitmap(context: Context, source: String): ImageBitmap? {
    val openStream = {
        val file = File(source)
        when {
            source.startsWith(PhotoDecodeConfig.ASSETS_PREFIX) ->
                context.assets.open(source.removePrefix(PhotoDecodeConfig.ASSETS_PREFIX))
            file.exists() -> file.inputStream()
            else -> runCatching { context.assets.open(source) }.getOrNull()
        }
    }
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            val options = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(
                    bounds.outWidth,
                    bounds.outHeight,
                    PhotoDecodeConfig.MAX_WIDTH_PX,
                    PhotoDecodeConfig.MAX_HEIGHT_PX
                )
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            openStream()?.use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
        } else {
            null
        }
    }.getOrNull()
}

private fun computeInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
        val halfHeight = height / 2
        val halfWidth = width / 2
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize
}

@Composable
fun AccuracyProgressRow(partLabel: String, detailText: String, percent: Int, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = partLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
            Text(text = "$detailText ($percent%)", fontSize = 12.sp, color = barColor, style = TabularNumberStyle)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(AppColors.SurfaceAlt)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (percent / 100f).coerceIn(0.04f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun ScoreTrendCanvas(points: List<Pair<String, Int>>, targetScore: Int, modifier: Modifier = Modifier) {
    val safePoints = if (points.isEmpty()) listOf("初回" to 600) else points.takeLast(6)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.SurfaceAlt)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ScoreTrendPlot(safePoints = safePoints, targetScore = targetScore)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            safePoints.forEach { (dateLbl, scoreVal) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$scoreVal",
                        fontSize = 12.sp,
                        color = AppColors.PrimaryDark,
                        style = TabularNumberStyle
                    )
                    Text(text = dateLbl, fontSize = 12.sp, color = AppColors.TextMuted)
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun ScoreTrendPlot(safePoints: List<Pair<String, Int>>, targetScore: Int) {
    val minScore = 400f
    val maxScore = 990f
    Canvas(modifier = Modifier.fillMaxWidth().height(104.dp)) {
        val w = size.width
        val h = size.height
        fun scoreToY(score: Float): Float {
            val ratio = ((score - minScore) / (maxScore - minScore)).coerceIn(0f, 1f)
            return h - (ratio * (h - 16f)) - 8f
        }
        listOf(500f, 700f, 900f).forEach { gridVal ->
            val gy = scoreToY(gridVal)
            drawLine(color = AppColors.Border, start = Offset(0f, gy), end = Offset(w, gy), strokeWidth = 2f)
        }
        val targetY = scoreToY(targetScore.toFloat())
        drawLine(color = AppColors.TealBorder, start = Offset(0f, targetY), end = Offset(w, targetY), strokeWidth = 3f)

        val stepX = if (safePoints.size <= 1) 0f else (w - 24f) / (safePoints.size - 1)
        val offsets = safePoints.mapIndexed { idx, pair ->
            val x = if (safePoints.size == 1) w / 2f else 12f + (idx * stepX)
            Offset(x, scoreToY(pair.second.toFloat()))
        }
        if (offsets.size >= 2) {
            val path = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                offsets.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path = path, color = AppColors.Primary, style = Stroke(width = 5f, cap = StrokeCap.Round))
        }
        offsets.forEachIndexed { idx, center ->
            val isLast = idx == offsets.lastIndex
            drawCircle(color = AppColors.Primary, radius = if (isLast) 9f else 6f, center = center)
            if (!isLast) drawCircle(color = AppColors.Surface, radius = 3f, center = center)
        }
    }
}
