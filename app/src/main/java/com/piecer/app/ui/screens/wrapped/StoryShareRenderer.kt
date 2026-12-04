package com.piecer.app.ui.screens.wrapped

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.piecer.app.R
import com.piecer.app.ui.theme.Amber
import com.piecer.app.ui.theme.Charcoal
import com.piecer.app.ui.theme.Coral
import com.piecer.app.ui.theme.Lilac
import com.piecer.app.ui.theme.Mint
import com.piecer.app.ui.theme.PlusJakartaSans
import com.piecer.app.ui.theme.Sky
import com.piecer.app.ui.theme.Stone
import com.piecer.app.ui.theme.White
import com.piecer.app.util.DateUtils
import com.piecer.app.util.MoneyPersonalityType
import com.piecer.app.util.StoryTimeline
import com.piecer.app.util.WrappedCardKind
import com.piecer.app.util.WrappedCardShareContent
import com.piecer.app.util.WrappedPeriodMode
import com.piecer.app.util.WrappedShareHelper
import com.piecer.app.util.WrappedSummary
import com.piecer.app.util.formatRupiah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

object StoryShareRenderer {
    private const val WIDTH_PX = 1080
    private const val HEIGHT_PX = 1920
    private const val SHARE_DENSITY = 2.75f

    suspend fun shareSingleCard(
        context: Context,
        kind: WrappedCardKind,
        summary: WrappedSummary,
        hideAmounts: Boolean,
        chooserTitle: String
    ) {
        val uri = withContext(Dispatchers.Default) {
            val dir = prepareCacheDir(context)
            val file = File(dir, "piecer_story_${kind.name.lowercase()}.png")
            renderToFile(context, kind, summary, hideAmounts, file)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    suspend fun shareAllCards(
        context: Context,
        summary: WrappedSummary,
        hideAmounts: Boolean,
        chooserTitle: String,
        onProgress: (current: Int, total: Int) -> Unit
    ) {
        val pages = StoryTimeline.buildSharePages(summary)
        if (pages.isEmpty()) return

        val uris = withContext(Dispatchers.Default) {
            val dir = prepareCacheDir(context)
            val result = ArrayList<Uri>(pages.size)
            pages.forEachIndexed { index, spec ->
                withContext(Dispatchers.Main) {
                    onProgress(index + 1, pages.size)
                }
                val file = File(dir, "piecer_story_${index + 1}_${spec.kind.name.lowercase()}.png")
                renderToFile(context, spec.kind, summary, hideAmounts, file)
                result.add(
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                )
            }
            result
        }

        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun prepareCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "wrapped")
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        } else {
            dir.mkdirs()
        }
        return dir
    }

    private fun renderToFile(
        context: Context,
        kind: WrappedCardKind,
        summary: WrappedSummary,
        hideAmounts: Boolean,
        outFile: File
    ) {
        val rendered = runCatching {
            renderWithCanvasDrawScope(context, kind, summary, hideAmounts)
        }.getOrNull()

        val bitmap = rendered ?: WrappedShareHelper.renderCardBitmap(
            card = fallbackShareContent(context, kind, summary, hideAmounts),
            periodLabel = summary.periodLabel
        )
        try {
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun renderWithCanvasDrawScope(
        context: Context,
        kind: WrappedCardKind,
        summary: WrappedSummary,
        hideAmounts: Boolean
    ): Bitmap {
        val density = Density(SHARE_DENSITY)
        val fontFamilyResolver = createFontFamilyResolver(context)
        val textMeasurer = TextMeasurer(
            defaultFontFamilyResolver = fontFamilyResolver,
            defaultDensity = density,
            defaultLayoutDirection = LayoutDirection.Ltr
        )
        val imageBitmap = ImageBitmap(WIDTH_PX, HEIGHT_PX)
        val canvas = Canvas(imageBitmap)
        val drawScope = CanvasDrawScope()
        val accent = accentColorFor(kind)

        drawScope.draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(WIDTH_PX.toFloat(), HEIGHT_PX.toFloat())
        ) {
            drawAuroraPieStatic(accentColor = accent, strokeWidthPx = 1.25.dp.toPx())
            drawCardBody(
                context = context,
                kind = kind,
                summary = summary,
                accentColor = accent,
                hideAmounts = hideAmounts,
                textMeasurer = textMeasurer
            )
            // Tanda kecil PIECER di bawah tanpa data tambahan
            val watermark = textMeasurer.measure(
                text = context.getString(R.string.app_name),
                style = TextStyle(
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    letterSpacing = 2.sp,
                    color = White.copy(alpha = 0.5f)
                )
            )
            drawText(
                textLayoutResult = watermark,
                topLeft = Offset(
                    x = (size.width - watermark.size.width) / 2f,
                    y = size.height - 56.dp.toPx()
                )
            )
        }

        return imageBitmap.asAndroidBitmap()
    }

    private fun DrawScope.drawCardBody(
        context: Context,
        kind: WrappedCardKind,
        summary: WrappedSummary,
        accentColor: Color,
        hideAmounts: Boolean,
        textMeasurer: TextMeasurer
    ) {
        val marginX = 32.dp.toPx()
        val maxW = (size.width - marginX * 2f).toInt().coerceAtLeast(100)
        val masked = context.getString(R.string.wrapped_masked_amount)

        val eyebrowStyle = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            letterSpacing = 2.4.sp,
            color = accentColor
        )
        val headlineStyle = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            color = White
        )
        val bigNumberStyle = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 48.sp,
            color = accentColor
        )
        val bodyStyle = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            color = Stone
        )

        var y = 84.dp.toPx()
        val periodRes = textMeasurer.measure(
            text = summary.periodLabel,
            style = bodyStyle.copy(color = White.copy(alpha = 0.78f))
        )
        drawText(periodRes, topLeft = Offset(marginX, y))
        y += periodRes.size.height + 28.dp.toPx()

        val eyebrowText = eyebrowFor(context, kind)
        val eyebrowRes = textMeasurer.measure(eyebrowText, style = eyebrowStyle, constraints = Constraints(maxWidth = maxW))
        drawText(eyebrowRes, topLeft = Offset(marginX, y))
        y += eyebrowRes.size.height + 14.dp.toPx()

        when (kind) {
            WrappedCardKind.INTRO -> {
                val logoR = 54.dp.toPx()
                val cx = size.width / 2f - 0.07f * logoR
                val cy = y + logoR + 24.dp.toPx()
                drawArc(
                    color = White,
                    startAngle = 0f,
                    sweepAngle = 270f,
                    useCenter = true,
                    topLeft = Offset(cx - logoR, cy - logoR),
                    size = Size(logoR * 2f, logoR * 2f)
                )
                val sliceR = 0.94f * logoR
                drawArc(
                    color = White,
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = Offset(cx + 0.20f * logoR - sliceR, cy - 0.20f * logoR - sliceR),
                    size = Size(sliceR * 2f, sliceR * 2f)
                )
                y = cy + logoR + 36.dp.toPx()
                val titleRes = textMeasurer.measure(
                    text = context.getString(R.string.wrapped_intro_title, summary.periodLabel),
                    style = headlineStyle.copy(fontSize = 32.sp, lineHeight = 38.sp),
                    constraints = Constraints(maxWidth = maxW)
                )
                drawText(titleRes, topLeft = Offset(marginX, y))
            }
            WrappedCardKind.TOTAL_EXPENSE -> {
                val titleRes = textMeasurer.measure(
                    text = context.getString(R.string.wrapped_card_expense_title),
                    style = headlineStyle,
                    constraints = Constraints(maxWidth = maxW)
                )
                drawText(titleRes, topLeft = Offset(marginX, y))
                y += titleRes.size.height + 16.dp.toPx()

                val numText = if (hideAmounts) masked else formatRupiah(summary.totalExpense)
                val numRes = textMeasurer.measure(numText, style = bigNumberStyle, constraints = Constraints(maxWidth = maxW))
                drawText(numRes, topLeft = Offset(marginX, y))
                y += numRes.size.height + 14.dp.toPx()

                val avgText = if (hideAmounts) {
                    context.getString(R.string.wrapped_card_expense_avg_hidden, summary.periodDays)
                } else {
                    context.getString(R.string.wrapped_card_expense_avg_daily, formatRupiah(summary.averageDailyExpense))
                }
                val avgRes = textMeasurer.measure(avgText, style = bodyStyle, constraints = Constraints(maxWidth = maxW))
                drawText(avgRes, topLeft = Offset(marginX, y))
            }
            WrappedCardKind.TOP_CATEGORIES -> {
                val titleRes = textMeasurer.measure(
                    text = context.getString(R.string.wrapped_card_top_cat_headline),
                    style = headlineStyle,
                    constraints = Constraints(maxWidth = maxW)
                )
                drawText(titleRes, topLeft = Offset(marginX, y))
                y += titleRes.size.height + 22.dp.toPx()

                summary.topCategories.forEach { cat ->
                    val lineText = if (hideAmounts) {
                        "${cat.rank}. ${cat.categoryName} • ${cat.percent}%"
                    } else {
                        "${cat.rank}. ${cat.categoryName} • ${formatRupiah(cat.amount)} (${cat.percent}%)"
                    }
                    val rowRes = textMeasurer.measure(lineText, style = bodyStyle.copy(color = White), constraints = Constraints(maxWidth = maxW))
                    drawText(rowRes, topLeft = Offset(marginX, y))
                    y += rowRes.size.height + 6.dp.toPx()
                    drawRoundRect(
                        color = White.copy(alpha = 0.14f),
                        topLeft = Offset(marginX, y),
                        size = Size(maxW.toFloat(), 6.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(marginX, y),
                        size = Size(maxW * cat.ratio.coerceIn(0f, 1f), 6.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    y += 22.dp.toPx()
                }
            }
            WrappedCardKind.MONEY_DONUT -> {
                val titleRes = textMeasurer.measure(
                    text = context.getString(R.string.wrapped_card_donut_headline),
                    style = headlineStyle,
                    constraints = Constraints(maxWidth = maxW)
                )
                drawText(titleRes, topLeft = Offset(marginX, y))
                y += titleRes.size.height + 24.dp.toPx()

                val donutSize = 180.dp.toPx()
                val strokeW = 24.dp.toPx()
                val left = (size.width - donutSize) / 2f
                val palette = listOf(Sky, Mint, Amber, Coral, Lilac, Stone)
                summary.donutData.slices.forEachIndexed { idx, slice ->
                    drawArc(
                        color = palette[idx % palette.size],
                        startAngle = slice.startAngle,
                        sweepAngle = slice.sweepAngle,
                        useCenter = false,
                        topLeft = Offset(left, y),
                        size = Size(donutSize, donutSize),
                        style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                    )
                }
                y += donutSize + 28.dp.toPx()
                summary.donutData.slices.take(3).forEachIndexed { idx, slice ->
                    val legRes = textMeasurer.measure(
                        text = "${slice.categoryName} (${slice.percentageInt}%)",
                        style = bodyStyle.copy(color = palette[idx % palette.size]),
                        constraints = Constraints(maxWidth = maxW)
                    )
                    drawText(legRes, topLeft = Offset(marginX, y))
                    y += legRes.size.height + 8.dp.toPx()
                }
            }
            WrappedCardKind.PEAK_DAY_OF_WEEK -> {
                val peak = summary.dayOfWeekAverages.firstOrNull { it.isPeak }
                val totalAvg = summary.dayOfWeekAverages.sumOf { it.averageExpense }.coerceAtLeast(1L)
                val headline = if (peak != null) {
                    if (hideAmounts) {
                        val pct = ((peak.averageExpense * 100L) / totalAvg).toInt()
                        context.getString(R.string.wrapped_card_peak_day_headline_hidden, peak.fullName, pct)
                    } else {
                        context.getString(R.string.wrapped_card_peak_day_headline, peak.fullName, formatRupiah(peak.averageExpense))
                    }
                } else {
                    context.getString(R.string.wrapped_card_peak_day_sub)
                }
                val titleRes = textMeasurer.measure(headline, style = headlineStyle, constraints = Constraints(maxWidth = maxW))
                drawText(titleRes, topLeft = Offset(marginX, y))
                y += titleRes.size.height + 28.dp.toPx()

                val chartH = 140.dp.toPx()
                val maxAvg = summary.dayOfWeekAverages.maxOfOrNull { it.averageExpense }?.coerceAtLeast(1L) ?: 1L
                val colW = maxW / 7f
                summary.dayOfWeekAverages.forEachIndexed { idx, day ->
                    val ratio = (day.averageExpense.toFloat() / maxAvg.toFloat()).coerceIn(0.08f, 1f)
                    val barH = chartH * ratio
                    val barX = marginX + idx * colW + colW * 0.2f
                    drawRoundRect(
                        color = if (day.isPeak) accentColor else White.copy(alpha = 0.24f),
                        topLeft = Offset(barX, y + chartH - barH),
                        size = Size(colW * 0.6f, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
            WrappedCardKind.LARGEST_EXPENSE -> {
                val largest = summary.largestExpense
                if (largest != null) {
                    val numText = if (hideAmounts) masked else formatRupiah(largest.amount)
                    val numRes = textMeasurer.measure(numText, style = bigNumberStyle, constraints = Constraints(maxWidth = maxW))
                    drawText(numRes, topLeft = Offset(marginX, y))
                    y += numRes.size.height + 16.dp.toPx()

                    val catRes = textMeasurer.measure(largest.categoryName, style = headlineStyle, constraints = Constraints(maxWidth = maxW))
                    drawText(catRes, topLeft = Offset(marginX, y))
                    y += catRes.size.height + 10.dp.toPx()

                    val noteRes = textMeasurer.measure(
                        text = "${largest.note.ifBlank { context.getString(R.string.wrapped_card_largest_no_note) }} • ${DateUtils.formatDate(largest.dateMillis)}",
                        style = bodyStyle,
                        constraints = Constraints(maxWidth = maxW)
                    )
                    drawText(noteRes, topLeft = Offset(marginX, y))
                }
            }
            WrappedCardKind.INCOME_SAVINGS -> {
                val numRes = textMeasurer.measure("${summary.savingsRatioPercent}%", style = bigNumberStyle, constraints = Constraints(maxWidth = maxW))
                drawText(numRes, topLeft = Offset(marginX, y))
                y += numRes.size.height + 14.dp.toPx()

                val incText = "${context.getString(R.string.wrapped_label_income)}: ${if (hideAmounts) masked else formatRupiah(summary.totalIncome)}"
                val expText = "${context.getString(R.string.wrapped_label_expense)}: ${if (hideAmounts) masked else formatRupiah(summary.totalExpense)}"
                val incRes = textMeasurer.measure(incText, style = bodyStyle.copy(color = Mint), constraints = Constraints(maxWidth = maxW))
                drawText(incRes, topLeft = Offset(marginX, y))
                y += incRes.size.height + 8.dp.toPx()
                val expRes = textMeasurer.measure(expText, style = bodyStyle.copy(color = Coral), constraints = Constraints(maxWidth = maxW))
                drawText(expRes, topLeft = Offset(marginX, y))
            }
            WrappedCardKind.RECORDING_HABITS -> {
                val titleRes = textMeasurer.measure(
                    text = context.getString(R.string.wrapped_card_habit_headline),
                    style = headlineStyle,
                    constraints = Constraints(maxWidth = maxW)
                )
                drawText(titleRes, topLeft = Offset(marginX, y))
                y += titleRes.size.height + 18.dp.toPx()

                val statsText = "${summary.recordingDaysCount} hari mencatat • Streak ${summary.recordingStreakDays} hari • ${summary.transactionCount} transaksi"
                val statsRes = textMeasurer.measure(statsText, style = bodyStyle.copy(color = White), constraints = Constraints(maxWidth = maxW))
                drawText(statsRes, topLeft = Offset(marginX, y))
            }
            WrappedCardKind.ANNUAL_OVERVIEW -> {
                val annual = summary.annualOverview
                if (annual != null) {
                    val titleRes = textMeasurer.measure(
                        text = context.getString(R.string.wrapped_annual_headline, annual.year),
                        style = headlineStyle,
                        constraints = Constraints(maxWidth = maxW)
                    )
                    drawText(titleRes, topLeft = Offset(marginX, y))
                    y += titleRes.size.height + 18.dp.toPx()

                    val peakText = annual.mostExpensiveMonth?.let {
                        "${context.getString(R.string.wrapped_annual_peak_month)}: ${it.fullLabel} (${if (hideAmounts) masked else formatRupiah(it.totalExpense)})"
                    }.orEmpty()
                    val frugalText = annual.mostFrugalMonth?.let {
                        "${context.getString(R.string.wrapped_annual_frugal_month)}: ${it.fullLabel} (${if (hideAmounts) masked else formatRupiah(it.totalExpense)})"
                    }.orEmpty()
                    val peakRes = textMeasurer.measure("$peakText\n$frugalText", style = bodyStyle.copy(color = White), constraints = Constraints(maxWidth = maxW))
                    drawText(peakRes, topLeft = Offset(marginX, y))
                }
            }
            WrappedCardKind.MONEY_PERSONALITY -> {
                val personality = summary.moneyPersonality
                if (personality != null) {
                    val (titleResId, descResId) = personalityStringRes(personality.type)
                    val titleRes = textMeasurer.measure(context.getString(titleResId), style = headlineStyle.copy(fontSize = 30.sp), constraints = Constraints(maxWidth = maxW))
                    drawText(titleRes, topLeft = Offset(marginX, y))
                    y += titleRes.size.height + 12.dp.toPx()

                    val descRes = textMeasurer.measure(context.getString(descResId), style = bodyStyle, constraints = Constraints(maxWidth = maxW))
                    drawText(descRes, topLeft = Offset(marginX, y))
                }
            }
            WrappedCardKind.CLOSING -> {
                val logoR = 44.dp.toPx()
                val cx = size.width / 2f - 0.07f * logoR
                val cy = y + logoR + 12.dp.toPx()
                drawArc(
                    color = White,
                    startAngle = 0f,
                    sweepAngle = 270f,
                    useCenter = true,
                    topLeft = Offset(cx - logoR, cy - logoR),
                    size = Size(logoR * 2f, logoR * 2f)
                )
                val sliceR = 0.94f * logoR
                drawArc(
                    color = White,
                    startAngle = -90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = Offset(cx + 0.20f * logoR - sliceR, cy - 0.20f * logoR - sliceR),
                    size = Size(sliceR * 2f, sliceR * 2f)
                )
                y = cy + logoR + 28.dp.toPx()

                val titleId = if (summary.mode == WrappedPeriodMode.YEAR) {
                    R.string.wrapped_closing_next_year
                } else {
                    R.string.wrapped_closing_next_month
                }
                val titleRes = textMeasurer.measure(context.getString(titleId), style = headlineStyle, constraints = Constraints(maxWidth = maxW))
                drawText(titleRes, topLeft = Offset(marginX, y))
                y += titleRes.size.height + 20.dp.toPx()

                val expText = if (hideAmounts) masked else formatRupiah(summary.totalExpense)
                val summaryRes = textMeasurer.measure(
                    text = "$expText • Menabung ${summary.savingsRatioPercent}% • ${summary.recordingDaysCount} hari mencatat",
                    style = bodyStyle.copy(color = White),
                    constraints = Constraints(maxWidth = maxW)
                )
                drawText(summaryRes, topLeft = Offset(marginX, y))
            }
        }
    }

    private fun accentColorFor(kind: WrappedCardKind): Color = when (kind) {
        WrappedCardKind.INTRO, WrappedCardKind.INCOME_SAVINGS, WrappedCardKind.CLOSING -> Mint
        WrappedCardKind.TOTAL_EXPENSE -> Coral
        WrappedCardKind.TOP_CATEGORIES, WrappedCardKind.LARGEST_EXPENSE -> Amber
        WrappedCardKind.MONEY_DONUT, WrappedCardKind.RECORDING_HABITS, WrappedCardKind.ANNUAL_OVERVIEW -> Sky
        WrappedCardKind.PEAK_DAY_OF_WEEK, WrappedCardKind.MONEY_PERSONALITY -> Lilac
    }

    private fun eyebrowFor(context: Context, kind: WrappedCardKind): String = when (kind) {
        WrappedCardKind.INTRO -> context.getString(R.string.wrapped_intro_eyebrow)
        WrappedCardKind.ANNUAL_OVERVIEW -> context.getString(R.string.wrapped_annual_eyebrow)
        WrappedCardKind.TOTAL_EXPENSE -> context.getString(R.string.wrapped_card_expense_eyebrow)
        WrappedCardKind.TOP_CATEGORIES -> context.getString(R.string.wrapped_card_top_cat_eyebrow)
        WrappedCardKind.MONEY_DONUT -> context.getString(R.string.wrapped_card_donut_eyebrow)
        WrappedCardKind.PEAK_DAY_OF_WEEK -> context.getString(R.string.wrapped_card_peak_day_eyebrow)
        WrappedCardKind.LARGEST_EXPENSE -> context.getString(R.string.wrapped_card_largest_eyebrow)
        WrappedCardKind.INCOME_SAVINGS -> context.getString(R.string.wrapped_card_savings_eyebrow)
        WrappedCardKind.RECORDING_HABITS -> context.getString(R.string.wrapped_card_habit_eyebrow)
        WrappedCardKind.MONEY_PERSONALITY -> context.getString(R.string.wrapped_personality_eyebrow)
        WrappedCardKind.CLOSING -> context.getString(R.string.wrapped_closing_eyebrow)
    }

    private fun personalityStringRes(type: MoneyPersonalityType): Pair<Int, Int> = when (type) {
        MoneyPersonalityType.SI_HEMAT_RAPI -> R.string.wrapped_personality_si_hemat_rapi_title to R.string.wrapped_personality_si_hemat_rapi_desc
        MoneyPersonalityType.PENJAGA_ANGGARAN -> R.string.wrapped_personality_penjaga_anggaran_title to R.string.wrapped_personality_penjaga_anggaran_desc
        MoneyPersonalityType.PENCATAT_KONSISTEN -> R.string.wrapped_personality_pencatat_konsisten_title to R.string.wrapped_personality_pencatat_konsisten_desc
        MoneyPersonalityType.PEMBURU_JAJAN -> R.string.wrapped_personality_pemburu_jajan_title to R.string.wrapped_personality_pemburu_jajan_desc
        MoneyPersonalityType.SI_TAGIHAN_TERATUR -> R.string.wrapped_personality_si_tagihan_teratur_title to R.string.wrapped_personality_si_tagihan_teratur_desc
        MoneyPersonalityType.PENJELAJAH_RUPIAH -> R.string.wrapped_personality_penjelajah_rupiah_title to R.string.wrapped_personality_penjelajah_rupiah_desc
    }

    private fun fallbackShareContent(
        context: Context,
        kind: WrappedCardKind,
        summary: WrappedSummary,
        hideAmounts: Boolean
    ): WrappedCardShareContent {
        val masked = context.getString(R.string.wrapped_masked_amount)
        return WrappedCardShareContent(
            eyebrow = eyebrowFor(context, kind),
            title = summary.periodLabel,
            bigValue = if (hideAmounts) masked else formatRupiah(summary.totalExpense),
            subtitle = context.getString(R.string.wrapped_intro_sub),
            isClosingCard = kind == WrappedCardKind.CLOSING || kind == WrappedCardKind.INTRO
        )
    }
}
