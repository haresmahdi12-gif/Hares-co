package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.CurrencyLedgerBalance
import com.example.data.model.InvoiceType
import com.example.data.model.LedgerAccount
import com.example.data.model.LedgerCurrency
import com.example.data.model.LedgerInvoice
import com.example.data.model.LedgerTransaction
import com.example.data.model.LedgerVoucher
import com.example.data.model.TransactionType
import com.example.data.model.computeAccountCurrencyBalances
import com.example.data.model.computeAllAccountsCurrencyBalances
import com.example.data.model.formatMoney
import com.example.i18n.AppStrings
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs

data class ExportedFile(
    val file: File,
    val uri: Uri,
    val mimeType: String,
    val fileName: String
)

object LedgerExportManager {

    private val dateTimeFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    private val dateOnlyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val fileStampFormatter = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun toFileProviderUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun copyFileToUri(context: Context, source: File, destinationUri: Uri) {
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            source.inputStream().use { input ->
                input.copyTo(out)
            }
        }
    }

    /**
     * Draws a crisp circular Hares-co emblem (double gold ring, deep violet badge, stylized "H" ledger monogram)
     * paired with bold "Hares-co" logo typography for high-res PNG banners.
     */
    private fun drawPngPurpleBrandLogo(
        canvas: Canvas,
        startX: Float,
        centerY: Float,
        radius: Float = 42f
    ): Float {
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                startX,
                centerY - radius,
                startX + radius * 2f,
                centerY + radius,
                Color.rgb(59, 7, 100),
                Color.rgb(124, 58, 237),
                Shader.TileMode.CLAMP
            )
        }
        val outerGoldRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 212, 130)
            style = Paint.Style.STROKE
            strokeWidth = 3.8f
        }
        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val cx = startX + radius
        canvas.drawCircle(cx, centerY, radius, badgeFill)
        canvas.drawCircle(cx, centerY, radius, outerGoldRing)
        canvas.drawCircle(cx, centerY, radius - 6f, innerRing)

        val monogramPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
        }
        val goldBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 212, 130)
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }
        val halfH = radius * 0.36f
        val halfW = radius * 0.28f
        canvas.drawLine(cx - halfW, centerY - halfH, cx - halfW, centerY + halfH, monogramPaint)
        canvas.drawLine(cx + halfW, centerY - halfH, cx + halfW, centerY + halfH, monogramPaint)
        canvas.drawLine(cx - halfW, centerY, cx + halfW, centerY, goldBarPaint)

        val textX = startX + (radius * 2f) + 20f
        val logoTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.02f
        }
        canvas.drawText("Hares-co", textX, centerY - 2f, logoTextPaint)
        return textX
    }

    /**
     * Draws a crisp scaled Hares-co circular emblem + wordmark for A4 PDF headers.
     */
    private fun drawPdfPurpleBrandLogo(
        canvas: Canvas,
        startX: Float,
        centerY: Float,
        radius: Float = 16f
    ) {
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                startX,
                centerY - radius,
                startX + radius * 2f,
                centerY + radius,
                Color.rgb(59, 7, 100),
                Color.rgb(124, 58, 237),
                Shader.TileMode.CLAMP
            )
        }
        val goldRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 212, 130)
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
        }
        val cx = startX + radius
        canvas.drawCircle(cx, centerY, radius, badgeFill)
        canvas.drawCircle(cx, centerY, radius, goldRing)

        val monogramPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            strokeCap = Paint.Cap.ROUND
        }
        val goldBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 212, 130)
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            strokeCap = Paint.Cap.ROUND
        }
        val halfH = radius * 0.38f
        val halfW = radius * 0.28f
        canvas.drawLine(cx - halfW, centerY - halfH, cx - halfW, centerY + halfH, monogramPaint)
        canvas.drawLine(cx + halfW, centerY - halfH, cx + halfW, centerY + halfH, monogramPaint)
        canvas.drawLine(cx - halfW, centerY, cx + halfW, centerY, goldBarPaint)

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.02f
        }
        canvas.drawText("Hares-co", startX + (radius * 2f) + 10f, centerY + 7f, brandPaint)
    }

    /**
     * Generates a crisp PNG Account Statement & Balance Card Image with a Royal Purple
     * gradient theme, soft lavender backdrop, prominent Hares-co top logo, and Hares-co seal.
     */
    fun exportBalanceCardImage(
        context: Context,
        account: LedgerAccount,
        transactions: List<LedgerTransaction>,
        strings: AppStrings,
        isRtl: Boolean
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeSlug = account.name.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(24)
        val fileName = "Hares-co_Statement_${safeSlug}_$stamp.png"
        val outFile = File(exportsDir(context), fileName)

        val scopedTx = transactions.filter { it.accountId == account.id }.take(6)
        val perCurrency = computeAccountCurrencyBalances(account.id, transactions)
        val width = 1080
        val rowHeight = 76
        val balanceSectionHeight = if (perCurrency.isEmpty()) 110 else (perCurrency.size * 238)
        val txSectionHeight = if (scopedTx.isEmpty()) 0 else (100 + scopedTx.size * rowHeight)
        val height = (495 + balanceSectionHeight + txSectionHeight + 240).coerceAtMost(8192)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Outer soft royal-lavender background with subtle decorative glow
        canvas.drawColor(Color.rgb(241, 234, 252))
        val softGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 167, 139, 250)
        }
        canvas.drawCircle(width - 90f, height * 0.48f, 240f, softGlowPaint)
        canvas.drawCircle(80f, height * 0.72f, 210f, softGlowPaint)

        val purpleBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                265f,
                intArrayOf(
                    Color.rgb(46, 16, 101),
                    Color.rgb(88, 28, 135),
                    Color.rgb(124, 58, 237)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val purpleFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                (height - 175).toFloat(),
                width.toFloat(),
                height.toFloat(),
                intArrayOf(
                    Color.rgb(46, 16, 101),
                    Color.rgb(91, 33, 182)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val purpleLightLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val purpleAccentDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, 255, 255, 255)
        }
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 168, 72)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val goldDivider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 184, 88)
            strokeWidth = 4f
        }
        val cardSurfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 251, 255) }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(214, 198, 245)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val greenPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 251, 244) }
        val redPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 241, 242) }
        val greenAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(21, 128, 61) }
        val redAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(185, 28, 28) }
        val lavenderChipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 232, 252) }
        val purpleHighlightBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(109, 40, 217) }

        val subWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 218, 255)
            textSize = 25f
        }
        val goldTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 212, 130)
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 20, 62)
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(104, 89, 134)
            textSize = 26f
        }
        val bodyDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 29, 71)
            textSize = 28f
        }
        val greenValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val redValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 28, 28)
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top Royal Purple Ornamental Banner + Hares-co Logo
        val headerHeight = 265f
        val headerRect = RectF(0f, 0f, width.toFloat(), headerHeight)
        canvas.save()
        canvas.clipRect(headerRect)
        canvas.drawRect(headerRect, purpleBannerPaint)
        for (i in -1..5) {
            canvas.drawCircle(185f * i, 130f, 155f, purpleLightLine)
        }
        canvas.drawCircle(width - 110f, 36f, 120f, purpleAccentDot)
        canvas.restore()
        canvas.drawLine(0f, headerHeight, width.toFloat(), headerHeight, goldDivider)

        val brandTextX = drawPngPurpleBrandLogo(canvas, startX = 56f, centerY = 92f, radius = 42f)
        drawAlignedText(
            canvas,
            strings.brandSubtitle,
            subWhitePaint,
            brandTextX,
            106f,
            (width - 395f - brandTextX).coerceAtLeast(240f),
            isRtl
        )

        // Badge pill
        val badgeRect = RectF(width - 372f, 56f, width - 54f, 122f)
        canvas.drawRoundRect(badgeRect, 33f, 33f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, 255, 255, 255)
        })
        canvas.drawRoundRect(badgeRect, 33f, 33f, goldStroke)
        drawCenteredText(canvas, strings.invoiceTitle, goldTextPaint, badgeRect)

        // Main Floating Card
        val cardRect = RectF(44f, 198f, width - 44f, (height - 200).toFloat())
        canvas.drawRoundRect(cardRect, 32f, 32f, cardSurfacePaint)
        canvas.drawRoundRect(cardRect, 32f, 32f, borderPaint)

        // Top purple accent strip inside card
        canvas.drawRoundRect(RectF(84f, 214f, 220f, 222f), 4f, 4f, purpleHighlightBar)

        var y = 236f
        drawAlignedText(canvas, strings.receiverAccountLabel, labelMutedPaint, 84f, y, width - 168f, isRtl)
        y += 42f
        drawAlignedText(canvas, account.name, titleDarkPaint, 84f, y, width - 168f, isRtl)
        y += 66f

        if (account.accountNumber.isNotBlank() || account.phone.isNotBlank()) {
            val info = listOfNotNull(
                account.accountNumber.takeIf { it.isNotBlank() }?.let { "${strings.accountNumberLabel}: $it" },
                account.phone.takeIf { it.isNotBlank() }?.let { "${strings.phoneLabel}: $it" }
            ).joinToString("  •  ")
            drawAlignedText(canvas, info, labelMutedPaint, 84f, y, width - 168f, isRtl)
            y += 42f
        }

        // Timestamp pill
        val dateChipRect = RectF(84f, y, width - 84f, y + 60f)
        canvas.drawRoundRect(dateChipRect, 16f, 16f, lavenderChipBg)
        drawAlignedText(
            canvas,
            "${strings.dateLabel}: ${dateTimeFormatter.format(Date())}",
            bodyDarkPaint,
            108f,
            y + 14f,
            width - 216f,
            isRtl
        )
        y += 84f

        if (perCurrency.isEmpty()) {
            val settledRect = RectF(84f, y, width - 84f, y + 84f)
            canvas.drawRoundRect(settledRect, 18f, 18f, lavenderChipBg)
            drawAlignedText(
                canvas,
                strings.noTransactionsYetLabel,
                bodyDarkPaint,
                108f,
                y + 24f,
                width - 216f,
                isRtl
            )
            y += 108f
        } else {
            val halfW = (width - 188f) / 2f
            perCurrency.forEach { bal ->
                val cur = bal.currency
                drawAlignedText(
                    canvas,
                    "${cur.code} (${cur.symbol})",
                    TextPaint(titleDarkPaint).apply { textSize = 28f },
                    84f,
                    y,
                    width - 168f,
                    isRtl
                )
                y += 38f

                // Credit (Green) left box & Debit (Red) right box
                val creditRect = RectF(84f, y, 84f + halfW, y + 86f)
                canvas.drawRoundRect(creditRect, 16f, 16f, greenPillBg)
                canvas.drawRect(84f + halfW - 12f, y + 12f, 84f + halfW - 6f, y + 74f, greenAccent)
                drawAlignedText(
                    canvas,
                    "● ${strings.creditLabel}",
                    TextPaint(labelMutedPaint).apply { textSize = 21f },
                    102f,
                    y + 10f,
                    halfW - 36f,
                    isRtl
                )
                canvas.drawText(formatMoney(bal.totalCredit, cur), 102f, y + 68f, greenValuePaint)

                val debitLeft = 84f + halfW + 20f
                val debitRect = RectF(debitLeft, y, width - 84f, y + 86f)
                canvas.drawRoundRect(debitRect, 16f, 16f, redPillBg)
                canvas.drawRect(width - 96f, y + 12f, width - 90f, y + 74f, redAccent)
                drawAlignedText(
                    canvas,
                    "● ${strings.debitLabel}",
                    TextPaint(labelMutedPaint).apply { textSize = 21f },
                    debitLeft + 18f,
                    y + 10f,
                    halfW - 36f,
                    isRtl
                )
                canvas.drawText(formatMoney(bal.totalDebit, cur), debitLeft + 18f, y + 68f, redValuePaint)
                y += 98f

                val net = bal.netBalance
                val netColor = when {
                    net > 0.005 -> redValuePaint
                    net < -0.005 -> greenValuePaint
                    else -> TextPaint(titleDarkPaint).apply { textSize = 32f }
                }
                val netDirection = when {
                    net > 0.005 -> strings.owesYouLabel
                    net < -0.005 -> strings.youOweLabel
                    else -> strings.settledLabel
                }
                val netBar = RectF(84f, y, width - 84f, y + 82f)
                canvas.drawRoundRect(netBar, 16f, 16f, lavenderChipBg)
                drawAlignedText(
                    canvas,
                    "${strings.netBalance} ($netDirection)",
                    TextPaint(bodyDarkPaint).apply { textSize = 23f },
                    108f,
                    y + 10f,
                    width - 220f,
                    isRtl
                )
                canvas.drawText(formatMoney(abs(net), cur), 108f, y + 68f, netColor)
                y += 102f
            }
        }

        // Recent Invoice / Ledger Items
        if (scopedTx.isNotEmpty()) {
            drawAlignedText(canvas, strings.transactionsCashbook, labelMutedPaint, 84f, y, width - 168f, isRtl)
            y += 44f
            scopedTx.forEach { tx ->
                val txRowRect = RectF(84f, y, width - 84f, y + rowHeight - 10f)
                canvas.drawRoundRect(txRowRect, 12f, 12f, lavenderChipBg)
                val desc = formatTxExportDescription(tx, strings)
                val txText = "${dateOnlyFormatter.format(Date(tx.entryDateMillis))}  •  $desc"
                drawAlignedText(
                    canvas,
                    txText.take(38),
                    TextPaint(bodyDarkPaint).apply { textSize = 24f },
                    280f,
                    y + 18f,
                    width - 380f,
                    isRtl
                )
                val amtPaint = TextPaint(if (tx.safeType == TransactionType.DEBIT) redValuePaint else greenValuePaint).apply {
                    textSize = 25f
                }
                canvas.drawText(formatMoney(tx.amount, tx.safeCurrency), 104f, y + 43f, amtPaint)
                y += rowHeight
            }
        }

        // Bottom Royal Purple Footer & Golden Circular Seal
        val footerTop = (height - 170).toFloat()
        canvas.drawRect(0f, footerTop, width.toFloat(), height.toFloat(), purpleFooterPaint)
        canvas.drawLine(0f, footerTop, width.toFloat(), footerTop, goldDivider)
        canvas.drawCircle(145f, footerTop + 85f, 64f, goldStroke)
        canvas.drawCircle(145f, footerTop + 85f, 54f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 212, 168, 72)
        })
        drawCenteredText(
            canvas,
            "Hares-co",
            TextPaint(goldTextPaint).apply { textSize = 22f },
            RectF(85f, footerTop + 55f, 205f, footerTop + 115f)
        )

        drawAlignedText(
            canvas,
            "Hares-co • ${dateTimeFormatter.format(Date())}",
            subWhitePaint,
            240f,
            footerTop + 62f,
            width - 300f,
            isRtl
        )

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "image/png",
            fileName = fileName
        )
    }

    /**
     * Generates a Totals-Only PNG card for the Balances ("باڵانس") screen with a Royal Purple
     * gradient theme, lavender backdrop, and prominent Hares-co top logo.
     */
    fun exportBalanceTotalsCardImage(
        context: Context,
        account: LedgerAccount,
        transactions: List<LedgerTransaction>,
        strings: AppStrings,
        isRtl: Boolean
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeSlug = account.name.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(24)
        val fileName = "Hares-co_Totals_${safeSlug}_$stamp.png"
        val outFile = File(exportsDir(context), fileName)

        val perCurrency = computeAccountCurrencyBalances(account.id, transactions)
        val width = 1080
        val balanceSectionHeight = if (perCurrency.isEmpty()) 120 else (perCurrency.size * 116)
        val height = (495 + balanceSectionHeight + 220).coerceAtMost(8192)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Outer soft royal-lavender background with subtle decorative glow
        canvas.drawColor(Color.rgb(241, 234, 252))
        val softGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 167, 139, 250)
        }
        canvas.drawCircle(width - 80f, height * 0.55f, 220f, softGlowPaint)
        canvas.drawCircle(75f, height * 0.75f, 190f, softGlowPaint)

        val purpleBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                255f,
                intArrayOf(
                    Color.rgb(46, 16, 101),
                    Color.rgb(88, 28, 135),
                    Color.rgb(124, 58, 237)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val purpleFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                (height - 170).toFloat(),
                width.toFloat(),
                height.toFloat(),
                intArrayOf(
                    Color.rgb(46, 16, 101),
                    Color.rgb(91, 33, 182)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val purpleLightLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val purpleAccentDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, 255, 255, 255)
        }
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 168, 72)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val goldDivider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 184, 88)
            strokeWidth = 4f
        }
        val cardSurfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 251, 255) }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(214, 198, 245)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val greenPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 251, 244) }
        val redPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 241, 242) }
        val lavenderChipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 232, 252) }
        val purpleHighlightBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(109, 40, 217) }

        val subWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 218, 255)
            textSize = 24f
        }
        val goldTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 212, 130)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 20, 62)
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(104, 89, 134)
            textSize = 24f
        }
        val bodyDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 29, 71)
            textSize = 26f
        }
        val greenValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val redValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 28, 28)
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top Royal Purple Banner + Hares-co Logo
        val headerHeight = 255f
        val headerRect = RectF(0f, 0f, width.toFloat(), headerHeight)
        canvas.save()
        canvas.clipRect(headerRect)
        canvas.drawRect(headerRect, purpleBannerPaint)
        for (i in -1..5) {
            canvas.drawCircle(185f * i, 125f, 155f, purpleLightLine)
        }
        canvas.drawCircle(width - 110f, 34f, 115f, purpleAccentDot)
        canvas.restore()
        canvas.drawLine(0f, headerHeight, width.toFloat(), headerHeight, goldDivider)

        val brandTextX = drawPngPurpleBrandLogo(canvas, startX = 56f, centerY = 90f, radius = 42f)
        drawAlignedText(
            canvas,
            "${strings.balancesTitle} • ${strings.finalNetBalanceLabel}",
            subWhitePaint,
            brandTextX,
            104f,
            (width - 395f - brandTextX).coerceAtLeast(240f),
            isRtl
        )

        val badgeRect = RectF(width - 372f, 54f, width - 54f, 120f)
        canvas.drawRoundRect(badgeRect, 33f, 33f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, 255, 255, 255)
        })
        canvas.drawRoundRect(badgeRect, 33f, 33f, goldStroke)
        drawCenteredText(canvas, strings.finalNetBalanceLabel, goldTextPaint, badgeRect)

        // Card
        val cardRect = RectF(44f, 192f, width - 44f, (height - 190).toFloat())
        canvas.drawRoundRect(cardRect, 32f, 32f, cardSurfacePaint)
        canvas.drawRoundRect(cardRect, 32f, 32f, borderPaint)

        canvas.drawRoundRect(RectF(84f, 208f, 220f, 216f), 4f, 4f, purpleHighlightBar)

        var y = 230f
        drawAlignedText(canvas, strings.receiverAccountLabel, labelMutedPaint, 84f, y, width - 168f, isRtl)
        y += 40f
        drawAlignedText(canvas, account.name, titleDarkPaint, 84f, y, width - 168f, isRtl)
        y += 62f

        if (account.phone.isNotBlank() || account.accountNumber.isNotBlank()) {
            val info = listOfNotNull(
                account.accountNumber.takeIf { it.isNotBlank() }?.let { "${strings.accountNumberLabel}: $it" },
                account.phone.takeIf { it.isNotBlank() }?.let { "${strings.phoneLabel}: $it" }
            ).joinToString("  •  ")
            drawAlignedText(canvas, info, labelMutedPaint, 84f, y, width - 168f, isRtl)
            y += 38f
        }

        val dateChipRect = RectF(84f, y, width - 84f, y + 56f)
        canvas.drawRoundRect(dateChipRect, 16f, 16f, lavenderChipBg)
        drawAlignedText(
            canvas,
            "${strings.dateLabel}: ${dateTimeFormatter.format(Date())}",
            bodyDarkPaint,
            108f,
            y + 12f,
            width - 216f,
            isRtl
        )
        y += 78f

        if (perCurrency.isEmpty()) {
            val settledRect = RectF(84f, y, width - 84f, y + 84f)
            canvas.drawRoundRect(settledRect, 18f, 18f, lavenderChipBg)
            drawAlignedText(
                canvas,
                strings.noTransactionsYetLabel,
                bodyDarkPaint,
                108f,
                y + 24f,
                width - 216f,
                isRtl
            )
        } else {
            perCurrency.forEach { bal ->
                val cur = bal.currency
                val net = bal.netBalance
                val isAsset = net > 0.005
                val isDebt = net < -0.005
                val bg = when {
                    isAsset -> greenPillBg
                    isDebt -> redPillBg
                    else -> lavenderChipBg
                }
                val valPaint = when {
                    isAsset -> greenValuePaint
                    isDebt -> redValuePaint
                    else -> TextPaint(titleDarkPaint).apply { textSize = 30f }
                }
                val dirLabel = when {
                    isAsset -> strings.owesYouLabel
                    isDebt -> strings.youOweLabel
                    else -> strings.settledLabel
                }

                val rowRect = RectF(84f, y, width - 84f, y + 96f)
                canvas.drawRoundRect(rowRect, 18f, 18f, bg)
                drawAlignedText(
                    canvas,
                    "${cur.code} (${cur.symbol})",
                    TextPaint(titleDarkPaint).apply { textSize = 28f },
                    width - 360f,
                    y + 16f,
                    250f,
                    isRtl
                )
                drawAlignedText(
                    canvas,
                    dirLabel,
                    TextPaint(valPaint).apply { textSize = 22f },
                    width - 360f,
                    y + 52f,
                    250f,
                    isRtl
                )
                canvas.drawText(formatMoney(abs(net), cur), 112f, y + 60f, valPaint)
                y += 112f
            }
        }

        // Royal Purple Footer
        val footerTop = (height - 165).toFloat()
        canvas.drawRect(0f, footerTop, width.toFloat(), height.toFloat(), purpleFooterPaint)
        canvas.drawLine(0f, footerTop, width.toFloat(), footerTop, goldDivider)
        canvas.drawCircle(145f, footerTop + 82f, 60f, goldStroke)
        canvas.drawCircle(145f, footerTop + 82f, 50f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 212, 168, 72)
        })
        drawCenteredText(
            canvas,
            "Hares-co",
            TextPaint(goldTextPaint).apply { textSize = 21f },
            RectF(85f, footerTop + 52f, 205f, footerTop + 112f)
        )
        drawAlignedText(
            canvas,
            "Hares-co • ${strings.balancesTotalsSubtitle}",
            subWhitePaint,
            236f,
            footerTop + 58f,
            width - 292f,
            isRtl
        )

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "image/png",
            fileName = fileName
        )
    }

    /**
     * Generates a Totals-Only PDF for Balances ("باڵانس") with Royal Purple header + Hares-co logo
     * and soft lavender-tinted background.
     */
    fun exportBalanceTotalsPdf(
        context: Context,
        accounts: List<LedgerAccount>,
        transactions: List<LedgerTransaction>,
        strings: AppStrings,
        isRtl: Boolean,
        focusedAccount: LedgerAccount? = null
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeSlug = focusedAccount?.name?.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")?.take(24) ?: "All_Totals"
        val fileName = "Hares-co_Totals_${safeSlug}_$stamp.pdf"
        val outFile = File(exportsDir(context), fileName)

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentWidth = pageWidth - (margin * 2)

        val pageBgPaint = Paint().apply { color = Color.rgb(247, 243, 255) }
        val headerBgPaint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                pageWidth.toFloat(),
                90f,
                intArrayOf(
                    Color.rgb(46, 16, 101),
                    Color.rgb(88, 28, 135),
                    Color.rgb(124, 58, 237)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val headerCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val accentLinePaint = Paint().apply {
            color = Color.rgb(212, 168, 72)
            strokeWidth = 2.5f
        }
        val zebraPaint = Paint().apply { color = Color.rgb(239, 232, 252) }
        val rowWhitePaint = Paint().apply { color = Color.rgb(253, 251, 255) }
        val tableHeaderPaint = Paint().apply { color = Color.rgb(225, 211, 250) }
        val borderPaint = Paint().apply {
            color = Color.rgb(206, 190, 240)
            strokeWidth = 0.8f
        }

        val subWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(232, 220, 255)
            textSize = 10.5f
        }
        val titleDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(46, 16, 101)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(38, 24, 66)
            textSize = 10f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(104, 89, 134)
            textSize = 9.5f
        }
        val assetPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val debtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 28, 28)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        fun drawHeader(c: Canvas): Float {
            c.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), pageBgPaint)
            c.save()
            c.clipRect(0f, 0f, pageWidth.toFloat(), 90f)
            c.drawRect(0f, 0f, pageWidth.toFloat(), 90f, headerBgPaint)
            c.drawCircle(pageWidth - 42f, 22f, 52f, headerCirclePaint)
            c.drawCircle(pageWidth - 90f, 70f, 44f, headerCirclePaint)
            c.restore()
            c.drawLine(0f, 90f, pageWidth.toFloat(), 90f, accentLinePaint)

            drawPdfPurpleBrandLogo(c, startX = margin, centerY = 30f, radius = 16f)
            val stampText = dateTimeFormatter.format(Date())
            c.drawText(stampText, pageWidth - margin - subWhitePaint.measureText(stampText), 34f, subWhitePaint)

            val title = if (focusedAccount != null) {
                "${strings.balancesTitle}: ${focusedAccount.name} (${strings.finalNetBalanceLabel})"
            } else {
                "${strings.balancesTitle} — ${strings.finalNetBalanceLabel}"
            }
            drawAlignedText(c, title, subWhitePaint, margin, 58f, contentWidth, isRtl)
            return 108f
        }

        fun drawTableHdr(topY: Float): Float {
            canvas.drawRect(margin, topY, pageWidth - margin, topY + 26f, tableHeaderPaint)
            val hdr = TextPaint(titleDarkPaint).apply { textSize = 9.5f }
            drawAlignedText(canvas, strings.receiverAccountLabel, hdr, pageWidth - margin - 185f, topY + 6f, 179f, isRtl)
            drawAlignedText(canvas, strings.currencyLabel, hdr, pageWidth - margin - 265f, topY + 6f, 72f, isRtl)
            drawAlignedText(canvas, strings.finalNetBalanceLabel, hdr, pageWidth - margin - 405f, topY + 6f, 132f, isRtl)
            drawAlignedText(canvas, strings.categoryLabel, hdr, margin + 6f, topY + 6f, 118f, isRtl)
            return topY + 26f
        }

        fun drawFooter(c: Canvas, p: Int) {
            c.drawLine(margin, pageHeight - 36f, pageWidth - margin, pageHeight - 36f, borderPaint)
            c.drawText("Hares-co • ${strings.finalNetBalanceLabel}", margin, pageHeight - 20f, mutedPaint)
            val pageStr = "Page $p"
            c.drawText(pageStr, pageWidth - margin - mutedPaint.measureText(pageStr), pageHeight - 20f, mutedPaint)
        }

        fun nextPage(): Float {
            drawFooter(canvas, pageNum)
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            val top = drawHeader(canvas)
            return drawTableHdr(top)
        }

        var y = drawHeader(canvas)
        y = drawTableHdr(y)

        val scopedAccounts = if (focusedAccount != null) listOf(focusedAccount) else accounts.filter { !it.archived }
        val balancesByAcc = computeAllAccountsCurrencyBalances(transactions)
        val rows = scopedAccounts.flatMap { acc ->
            val list = balancesByAcc[acc.id].orEmpty()
            if (list.isEmpty()) listOf(acc to null) else list.map { acc to it }
        }

        if (rows.isEmpty()) {
            drawAlignedText(canvas, strings.noRecordsFound, mutedPaint, margin + 8f, y + 10f, contentWidth - 16f, isRtl)
        } else {
            rows.forEachIndexed { idx, (acc, bal) ->
                if (y > pageHeight - 68f) {
                    y = nextPage()
                }
                canvas.drawRect(margin, y, pageWidth - margin, y + 28f, if (idx % 2 == 1) zebraPaint else rowWhitePaint)
                if (bal == null) {
                    drawAlignedText(canvas, acc.name, bodyDarkPaint, pageWidth - margin - 185f, y + 7f, 179f, isRtl)
                    drawAlignedText(canvas, "-", mutedPaint, pageWidth - margin - 265f, y + 7f, 72f, isRtl)
                    drawAlignedText(canvas, "0", mutedPaint, pageWidth - margin - 405f, y + 7f, 132f, isRtl)
                    drawAlignedText(canvas, strings.settledLabel, mutedPaint, margin + 6f, y + 7f, 118f, isRtl)
                } else {
                    val net = bal.netBalance
                    val valPaint = when {
                        net > 0.005 -> assetPaint
                        net < -0.005 -> debtPaint
                        else -> bodyDarkPaint
                    }
                    val statusText = when {
                        net > 0.005 -> strings.owesYouLabel
                        net < -0.005 -> strings.youOweLabel
                        else -> strings.settledLabel
                    }
                    drawAlignedText(canvas, acc.name, bodyDarkPaint, pageWidth - margin - 185f, y + 7f, 179f, isRtl)
                    drawAlignedText(canvas, bal.currency.code, bodyDarkPaint, pageWidth - margin - 265f, y + 7f, 72f, isRtl)
                    drawAlignedText(canvas, formatMoney(abs(net), bal.currency), valPaint, pageWidth - margin - 405f, y + 7f, 132f, isRtl)
                    drawAlignedText(canvas, statusText, valPaint, margin + 6f, y + 7f, 118f, isRtl)
                }
                canvas.drawLine(margin, y + 28f, pageWidth - margin, y + 28f, borderPaint)
                y += 28f
            }
        }

        drawFooter(canvas, pageNum)
        pdf.finishPage(page)

        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "application/pdf",
            fileName = fileName
        )
    }

    /**
     * Generates a clean shareable PNG receipt card for a specific Voucher/Slip.
     */
    fun exportVoucherImage(
        context: Context,
        voucher: LedgerVoucher,
        strings: AppStrings,
        isRtl: Boolean
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val fileName = "Hares-co_Voucher_${stamp}.png"
        val outFile = File(exportsDir(context), fileName)

        val width = 1080
        val height = 960
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(245, 243, 238))

        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 79, 68) }
        val whiteCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val chipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(242, 240, 235) }
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 28, 24)
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 108, 102)
            textSize = 26f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 36, 32)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val greenPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawRect(0f, 0f, width.toFloat(), 190f, emeraldPaint)
        canvas.drawText("Hares-co", 56f, 84f, brandPaint)
        drawAlignedText(canvas, strings.vouchersReceipts, labelPaint.apply { color = Color.rgb(215, 238, 230) }, 56f, 108f, width - 112f, isRtl)
        labelPaint.color = Color.rgb(100, 108, 102)

        canvas.drawRoundRect(RectF(44f, 150f, width - 44f, height - 130f), 28f, 28f, whiteCardPaint)

        var y = 190f
        val rows = listOf(
            strings.receiverAccountLabel to voucher.accountName,
            strings.depositorLabel to voucher.depositorName.ifBlank { "-" },
            strings.bankTagLabel to voucher.bankTag.ifBlank { "-" },
            strings.receiptCodeLabel to voucher.receiptCode.ifBlank { "-" },
            strings.dateLabel to dateTimeFormatter.format(Date(voucher.entryDateMillis))
        )
        rows.forEach { (k, v) ->
            canvas.drawRoundRect(RectF(76f, y, width - 76f, y + 84f), 16f, 16f, chipBg)
            drawAlignedText(canvas, "$k: $v", bodyPaint, 104f, y + 22f, width - 208f, isRtl)
            y += 100f
        }

        val cur = voucher.safeCurrency
        drawAlignedText(
            canvas,
            "${strings.amountLabel}: ${formatMoney(voucher.totalAmount, cur)}",
            titlePaint,
            84f,
            y + 10f,
            width - 168f,
            isRtl
        )
        y += 66f
        drawAlignedText(
            canvas,
            "${strings.paidAmountLabel}: ${formatMoney(voucher.paidAmount, cur)}  |  ${strings.remainingLabel}: ${formatMoney(voucher.remainingAmount, cur)}",
            greenPaint.apply { textSize = 28f },
            84f,
            y,
            width - 168f,
            isRtl
        )

        canvas.drawRect(0f, (height - 100).toFloat(), width.toFloat(), height.toFloat(), emeraldPaint)
        canvas.drawText("Hares-co • ${voucher.safeStatus.label(strings)}", 56f, height - 38f, labelPaint.apply { color = Color.WHITE })

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "image/png",
            fileName = fileName
        )
    }

    fun exportPdfReport(
        context: Context,
        accounts: List<LedgerAccount>,
        transactions: List<LedgerTransaction>,
        strings: AppStrings,
        isRtl: Boolean,
        focusedAccount: LedgerAccount? = null
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeSlug = focusedAccount?.name?.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")?.take(24) ?: "All"
        val fileName = "Hares-co_Report_${safeSlug}_$stamp.pdf"
        val outFile = File(exportsDir(context), fileName)

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentWidth = pageWidth - (margin * 2)

        val pageBgPaint = Paint().apply { color = Color.rgb(247, 243, 255) }
        val headerBgPaint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                pageWidth.toFloat(),
                88f,
                intArrayOf(
                    Color.rgb(46, 16, 101),
                    Color.rgb(88, 28, 135),
                    Color.rgb(124, 58, 237)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val headerCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val accentLinePaint = Paint().apply {
            color = Color.rgb(212, 168, 72)
            strokeWidth = 2.5f
        }
        val cardBgPaint = Paint().apply { color = Color.rgb(239, 232, 252) }
        val cardBorderPaint = Paint().apply {
            color = Color.rgb(206, 190, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val zebraPaint = Paint().apply { color = Color.rgb(239, 232, 252) }
        val rowWhitePaint = Paint().apply { color = Color.rgb(253, 251, 255) }
        val tableHeaderPaint = Paint().apply { color = Color.rgb(225, 211, 250) }
        val borderPaint = Paint().apply {
            color = Color.rgb(206, 190, 240)
            strokeWidth = 0.8f
        }

        val subtitleWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(232, 220, 255)
            textSize = 10.5f
        }
        val titleDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(46, 16, 101)
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(38, 24, 66)
            textSize = 10f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(104, 89, 134)
            textSize = 9.5f
        }
        val debitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 28, 28)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val creditPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        fun drawHeader(c: Canvas): Float {
            c.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), pageBgPaint)
            c.save()
            c.clipRect(0f, 0f, pageWidth.toFloat(), 88f)
            c.drawRect(0f, 0f, pageWidth.toFloat(), 88f, headerBgPaint)
            c.drawCircle(pageWidth - 42f, 22f, 52f, headerCirclePaint)
            c.drawCircle(pageWidth - 90f, 68f, 44f, headerCirclePaint)
            c.restore()
            c.drawLine(0f, 88f, pageWidth.toFloat(), 88f, accentLinePaint)

            drawPdfPurpleBrandLogo(c, startX = margin, centerY = 29f, radius = 16f)
            val stampText = dateTimeFormatter.format(Date())
            c.drawText(stampText, pageWidth - margin - subtitleWhitePaint.measureText(stampText), 33f, subtitleWhitePaint)

            val reportTitle = if (focusedAccount != null) {
                "${strings.invoiceTitle}: ${focusedAccount.name}"
            } else {
                strings.pdfExcelReports
            }
            drawAlignedText(c, reportTitle, subtitleWhitePaint, margin, 57f, contentWidth, isRtl)
            return 106f
        }

        fun drawFooter(c: Canvas, currentPage: Int) {
            c.drawLine(margin, pageHeight - 36f, pageWidth - margin, pageHeight - 36f, borderPaint)
            c.drawText("Hares-co", margin, pageHeight - 20f, mutedPaint)
            val pageStr = "Page $currentPage"
            c.drawText(pageStr, pageWidth - margin - mutedPaint.measureText(pageStr), pageHeight - 20f, mutedPaint)
        }

        fun startNextPage(): Float {
            drawFooter(canvas, pageNum)
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            return drawHeader(canvas)
        }

        var y = drawHeader(canvas)

        val scopedAccounts = if (focusedAccount != null) listOf(focusedAccount) else accounts
        val scopedTransactions = if (focusedAccount != null) {
            transactions.filter { it.accountId == focusedAccount.id }
        } else {
            transactions
        }

        if (focusedAccount != null) {
            val perCurrency = computeAccountCurrencyBalances(focusedAccount.id, scopedTransactions)
            val summaryHeight = maxOf(74f, 34f + perCurrency.size.coerceAtLeast(1) * 24f)
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + summaryHeight, 10f, 10f, cardBgPaint)
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + summaryHeight, 10f, 10f, cardBorderPaint)
            if (perCurrency.isEmpty()) {
                drawAlignedText(
                    canvas,
                    strings.noTransactionsYetLabel,
                    bodyDarkPaint,
                    margin + 12f,
                    y + 24f,
                    contentWidth - 24f,
                    isRtl
                )
            } else {
                var rowY = y + 14f
                perCurrency.forEach { bal ->
                    val cur = bal.currency
                    val line = "${cur.code}: ${strings.debitLabel} ${formatMoney(bal.totalDebit, cur)}  |  ${strings.creditLabel} ${formatMoney(bal.totalCredit, cur)}  |  ${strings.netBalance} ${formatMoney(bal.netBalance, cur)}"
                    drawAlignedText(canvas, line, bodyDarkPaint, margin + 12f, rowY, contentWidth - 24f, isRtl)
                    rowY += 22f
                }
            }
            y += summaryHeight + 18f
        } else {
            val activeIds = scopedAccounts.map { it.id }.toSet()
            val perCurrencyTotals = scopedTransactions
                .filter { it.accountId in activeIds }
                .groupBy { it.safeCurrency }
                .entries
                .sortedByDescending { it.value.size }
                .take(3)
            val summaryHeight = maxOf(84f, 46f + perCurrencyTotals.size.coerceAtLeast(1) * 20f)
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + summaryHeight, 10f, 10f, cardBgPaint)
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + summaryHeight, 10f, 10f, cardBorderPaint)
            if (perCurrencyTotals.isEmpty()) {
                drawAlignedText(
                    canvas,
                    "${LedgerCurrency.IRR.code} ${strings.netBalance}: ${formatMoney(0.0, LedgerCurrency.IRR)}",
                    bodyDarkPaint,
                    margin + 12f,
                    y + 16f,
                    contentWidth - 24f,
                    isRtl
                )
            } else {
                var rowY = y + 12f
                perCurrencyTotals.forEach { (cur, txs) ->
                    val debit = txs.filter { it.safeType == TransactionType.DEBIT }.sumOf { it.amount }
                    val credit = txs.filter { it.safeType == TransactionType.CREDIT }.sumOf { it.amount }
                    val line = "${cur.code}  •  ${strings.debitLabel}: ${formatMoney(debit, cur)}  |  ${strings.creditLabel}: ${formatMoney(credit, cur)}  |  ${strings.netBalance}: ${formatMoney(debit - credit, cur)}"
                    drawAlignedText(canvas, line, bodyDarkPaint, margin + 12f, rowY, contentWidth - 24f, isRtl)
                    rowY += 20f
                }
            }
            drawAlignedText(
                canvas,
                "${strings.peopleList}: ${scopedAccounts.size}   |   ${strings.transactionsCashbook}: ${scopedTransactions.size}",
                mutedPaint,
                margin + 12f,
                y + summaryHeight - 24f,
                contentWidth - 24f,
                isRtl
            )
            y += summaryHeight + 18f
        }

        if (focusedAccount == null && scopedAccounts.isNotEmpty()) {
            drawAlignedText(canvas, strings.peopleList, titleDarkPaint, margin, y, contentWidth, isRtl)
            y += 24f

            fun drawAccHdr(topY: Float): Float {
                canvas.drawRect(margin, topY, pageWidth - margin, topY + 24f, tableHeaderPaint)
                val hdr = TextPaint(titleDarkPaint).apply { textSize = 9.5f }
                drawAlignedText(canvas, strings.receiverAccountLabel, hdr, pageWidth - margin - 150f, topY + 5f, 144f, isRtl)
                drawAlignedText(canvas, strings.debitLabel, hdr, pageWidth - margin - 260f, topY + 5f, 102f, isRtl)
                drawAlignedText(canvas, strings.creditLabel, hdr, pageWidth - margin - 370f, topY + 5f, 102f, isRtl)
                drawAlignedText(canvas, strings.netBalance, hdr, margin + 6f, topY + 5f, 145f, isRtl)
                return topY + 24f
            }

            y = drawAccHdr(y)

            val balancesByAccount = computeAllAccountsCurrencyBalances(scopedTransactions)
            val rows = scopedAccounts.flatMap { acc ->
                val list = balancesByAccount[acc.id].orEmpty()
                if (list.isEmpty()) {
                    listOf(acc to null)
                } else {
                    list.map { bal -> acc to bal }
                }
            }

            rows.forEachIndexed { idx, (acc, bal) ->
                if (y > pageHeight - 72f) {
                    y = startNextPage()
                    y = drawAccHdr(y)
                }
                canvas.drawRect(margin, y, pageWidth - margin, y + 26f, if (idx % 2 == 1) zebraPaint else rowWhitePaint)
                if (bal == null) {
                    drawAlignedText(canvas, acc.name, bodyDarkPaint, pageWidth - margin - 150f, y + 6f, 144f, isRtl)
                    drawAlignedText(canvas, "-", mutedPaint, pageWidth - margin - 260f, y + 6f, 102f, isRtl)
                    drawAlignedText(canvas, "-", mutedPaint, pageWidth - margin - 370f, y + 6f, 102f, isRtl)
                    drawAlignedText(canvas, strings.settledLabel, mutedPaint, margin + 6f, y + 6f, 145f, isRtl)
                } else {
                    val cur = bal.currency
                    drawAlignedText(canvas, "${acc.name} (${cur.code})", bodyDarkPaint, pageWidth - margin - 150f, y + 6f, 144f, isRtl)
                    drawAlignedText(canvas, formatMoney(bal.totalDebit, cur), debitPaint, pageWidth - margin - 260f, y + 6f, 102f, isRtl)
                    drawAlignedText(canvas, formatMoney(bal.totalCredit, cur), creditPaint, pageWidth - margin - 370f, y + 6f, 102f, isRtl)
                    val balPaint = if (bal.netBalance >= 0) debitPaint else creditPaint
                    drawAlignedText(canvas, formatMoney(bal.netBalance, cur), balPaint, margin + 6f, y + 6f, 145f, isRtl)
                }
                canvas.drawLine(margin, y + 26f, pageWidth - margin, y + 26f, borderPaint)
                y += 26f
            }
            y += 18f
        }

        if (y > pageHeight - 100f) y = startNextPage()
        drawAlignedText(canvas, strings.transactionsCashbook, titleDarkPaint, margin, y, contentWidth, isRtl)
        y += 24f

        fun drawTxHdr(topY: Float): Float {
            canvas.drawRect(margin, topY, pageWidth - margin, topY + 24f, tableHeaderPaint)
            val hdr = TextPaint(titleDarkPaint).apply { textSize = 9.5f }
            drawAlignedText(canvas, strings.dateLabel, hdr, pageWidth - margin - 82f, topY + 5f, 76f, isRtl)
            drawAlignedText(canvas, strings.noteLabel, hdr, pageWidth - margin - 285f, topY + 5f, 195f, isRtl)
            drawAlignedText(canvas, strings.categoryLabel, hdr, pageWidth - margin - 385f, topY + 5f, 92f, isRtl)
            drawAlignedText(canvas, strings.amountLabel, hdr, margin + 6f, topY + 5f, 132f, isRtl)
            return topY + 24f
        }

        y = drawTxHdr(y)

        if (scopedTransactions.isEmpty()) {
            drawAlignedText(canvas, strings.noRecordsFound, mutedPaint, margin + 10f, y + 10f, contentWidth - 20f, isRtl)
        } else {
            scopedTransactions.forEachIndexed { idx, tx ->
                if (y > pageHeight - 72f) {
                    y = startNextPage()
                    y = drawTxHdr(y)
                }
                canvas.drawRect(margin, y, pageWidth - margin, y + 28f, if (idx % 2 == 1) zebraPaint else rowWhitePaint)
                val cur = tx.safeCurrency
                val dateText = dateOnlyFormatter.format(Date(tx.entryDateMillis))
                val desc = formatTxExportDescription(tx, strings)
                val label = "${tx.accountName} - $desc"
                val typePaint = if (tx.safeType == TransactionType.DEBIT) debitPaint else creditPaint

                canvas.drawText(dateText, pageWidth - margin - 78f, y + 17f, mutedPaint)
                drawAlignedText(canvas, label.take(36), bodyDarkPaint, pageWidth - margin - 285f, y + 7f, 195f, isRtl)
                drawAlignedText(canvas, tx.safeType.label(strings), typePaint, pageWidth - margin - 385f, y + 7f, 92f, isRtl)
                drawAlignedText(canvas, formatMoney(tx.amount, cur), typePaint, margin + 6f, y + 7f, 132f, isRtl)
                canvas.drawLine(margin, y + 28f, pageWidth - margin, y + 28f, borderPaint)
                y += 28f
            }
        }

        drawFooter(canvas, pageNum)
        pdf.finishPage(page)

        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "application/pdf",
            fileName = fileName
        )
    }

    fun exportExcelReport(
        context: Context,
        accounts: List<LedgerAccount>,
        transactions: List<LedgerTransaction>,
        vouchers: List<LedgerVoucher>,
        strings: AppStrings,
        isRtl: Boolean,
        focusedAccount: LedgerAccount? = null
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeSlug = focusedAccount?.name?.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")?.take(24) ?: "All"
        val fileName = "Hares-co_Ledger_${safeSlug}_$stamp.xlsx"
        val outFile = File(exportsDir(context), fileName)

        val scopedAccounts = if (focusedAccount != null) listOf(focusedAccount) else accounts
        val scopedTransactions = if (focusedAccount != null) {
            transactions.filter { it.accountId == focusedAccount.id }
        } else {
            transactions
        }
        val scopedVouchers = if (focusedAccount != null) {
            vouchers.filter { it.accountId == focusedAccount.id }
        } else {
            vouchers
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml())
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", accountsSheetXml(scopedAccounts, scopedTransactions, strings, isRtl))
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", transactionsSheetXml(scopedTransactions, strings, isRtl))
            writeZipEntry(zip, "xl/worksheets/sheet3.xml", vouchersSheetXml(scopedVouchers, strings, isRtl))
        }

        FileOutputStream(outFile).use { fos -> fos.write(baos.toByteArray()) }

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            fileName = fileName
        )
    }

    fun exportInvoiceImage(
        context: Context,
        invoice: LedgerInvoice,
        account: LedgerAccount?,
        strings: AppStrings,
        isRtl: Boolean
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeInv = invoice.invoiceNumber.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(20)
        val fileName = "Hares-co_Invoice_${safeInv}_$stamp.png"
        val outFile = File(exportsDir(context), fileName)

        val items = invoice.parsedItems
        val cur = invoice.safeCurrency
        val width = 1080
        val rowHeight = 76
        val itemsHeight = (items.size.coerceAtLeast(1) * rowHeight) + 90
        val height = (880 + itemsHeight).coerceAtMost(8192)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(245, 243, 238))

        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 79, 68) }
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 168, 72)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val whiteCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 216, 208)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val chipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(242, 240, 235) }
        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(225, 236, 230) }
        val greenPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(241, 250, 245) }
        val redPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 242, 242) }

        val brandWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 235, 228)
            textSize = 26f
        }
        val goldTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 212, 130)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 28, 24)
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 108, 102)
            textSize = 24f
        }
        val bodyDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(32, 38, 34)
            textSize = 26f
        }
        val greenPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val redPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 28, 28)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Banner
        canvas.drawRect(0f, 0f, width.toFloat(), 230f, emeraldPaint)
        canvas.drawText("Hares-co", 56f, 88f, brandWhitePaint)
        drawAlignedText(
            canvas,
            "${strings.invoicesTitle} • #${invoice.invoiceNumber}",
            subWhitePaint,
            56f,
            114f,
            600f,
            isRtl
        )

        val badgeRect = RectF(width - 340f, 52f, width - 52f, 118f)
        canvas.drawRoundRect(badgeRect, 28f, 28f, goldStroke)
        drawCenteredText(canvas, invoice.safeType.label(strings), goldTextPaint, badgeRect)

        // Card
        val cardRect = RectF(44f, 170f, width - 44f, (height - 170).toFloat())
        canvas.drawRoundRect(cardRect, 28f, 28f, whiteCardPaint)
        canvas.drawRoundRect(cardRect, 28f, 28f, borderPaint)

        var y = 205f
        drawAlignedText(canvas, "${strings.receiverAccountLabel}: ${invoice.accountName}", titleDarkPaint, 80f, y, width - 160f, isRtl)
        y += 56f

        val infoParts = listOfNotNull(
            account?.phone?.takeIf { it.isNotBlank() }?.let { "${strings.phoneLabel}: $it" },
            "${strings.dateLabel}: ${dateOnlyFormatter.format(Date(invoice.entryDateMillis))}"
        ).joinToString("   •   ")
        drawAlignedText(canvas, infoParts, labelMutedPaint, 80f, y, width - 160f, isRtl)
        y += 52f

        // Table Header
        canvas.drawRoundRect(RectF(80f, y, width - 80f, y + 58f), 12f, 12f, tableHeaderBg)
        val hdrPaint = TextPaint(bodyDarkPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        drawAlignedText(canvas, strings.itemNameLabel, hdrPaint, 460f, y + 14f, width - 560f, isRtl)
        canvas.drawText(strings.quantityLabel, 320f, y + 38f, hdrPaint)
        canvas.drawText(strings.amountLabel, 100f, y + 38f, hdrPaint)
        y += 70f

        items.forEach { item ->
            canvas.drawRoundRect(RectF(80f, y, width - 80f, y + rowHeight - 10f), 10f, 10f, chipBg)
            drawAlignedText(canvas, item.name.take(30), bodyDarkPaint, 460f, y + 18f, width - 560f, isRtl)
            val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toLong().toString() else item.quantity.toString()
            canvas.drawText("x$qtyStr", 320f, y + 42f, labelMutedPaint)
            canvas.drawText(formatMoney(item.lineTotal, cur), 100f, y + 42f, bodyDarkPaint)
            y += rowHeight
        }
        y += 24f

        // Totals Summary Box
        canvas.drawRoundRect(RectF(80f, y, width - 80f, y + 76f), 14f, 14f, chipBg)
        drawAlignedText(
            canvas,
            "${strings.subtotalLabel}: ${formatMoney(invoice.subtotal, cur)}   |   ${strings.discountLabel}: ${formatMoney(invoice.discount, cur)}",
            bodyDarkPaint,
            104f,
            y + 22f,
            width - 208f,
            isRtl
        )
        y += 92f

        val totalBg = if (invoice.safeType == InvoiceType.SALE) greenPillBg else redPillBg
        val totalTxt = if (invoice.safeType == InvoiceType.SALE) greenPaint else redPaint
        canvas.drawRoundRect(RectF(80f, y, width - 80f, y + 84f), 14f, 14f, totalBg)
        drawAlignedText(canvas, "${strings.amountLabel}: ${formatMoney(invoice.totalAmount, cur)}", totalTxt, 104f, y + 24f, width - 208f, isRtl)
        y += 98f

        canvas.drawRoundRect(RectF(80f, y, width - 80f, y + 78f), 14f, 14f, chipBg)
        drawAlignedText(
            canvas,
            "${strings.paidAmountLabel}: ${formatMoney(invoice.paidAmount, cur)}   |   ${strings.remainingLabel}: ${formatMoney(invoice.remainingAmount, cur)}",
            bodyDarkPaint,
            104f,
            y + 22f,
            width - 208f,
            isRtl
        )

        // Footer
        val footerTop = (height - 140).toFloat()
        canvas.drawRect(0f, footerTop, width.toFloat(), height.toFloat(), emeraldPaint)
        canvas.drawText("Hares-co • ${invoice.note.take(40)}", 56f, footerTop + 78f, subWhitePaint)

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "image/png",
            fileName = fileName
        )
    }

    fun exportInvoicePdf(
        context: Context,
        invoice: LedgerInvoice,
        account: LedgerAccount?,
        strings: AppStrings,
        isRtl: Boolean
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeInv = invoice.invoiceNumber.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(20)
        val fileName = "Hares-co_Invoice_${safeInv}_$stamp.pdf"
        val outFile = File(exportsDir(context), fileName)

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentWidth = pageWidth - (margin * 2)

        val headerBgPaint = Paint().apply { color = Color.rgb(15, 81, 50) }
        val cardBgPaint = Paint().apply { color = Color.rgb(244, 242, 236) }
        val tableHeaderPaint = Paint().apply { color = Color.rgb(225, 236, 230) }
        val zebraPaint = Paint().apply { color = Color.rgb(248, 248, 246) }
        val borderPaint = Paint().apply { color = Color.rgb(210, 206, 196); strokeWidth = 0.8f }

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 240, 228)
            textSize = 10.5f
        }
        val titleDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 26, 22)
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyDarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 40, 36)
            textSize = 10.5f
        }
        val greenPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val redPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 28, 28)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, headerBgPaint)
        canvas.drawText("Hares-co", margin, 32f, brandPaint)
        drawAlignedText(
            canvas,
            "${strings.invoicesTitle} #${invoice.invoiceNumber} • ${invoice.safeType.label(strings)}",
            subWhitePaint,
            margin,
            42f,
            contentWidth,
            isRtl
        )

        var y = 96f
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 66f, 10f, 10f, cardBgPaint)
        drawAlignedText(
            canvas,
            "${strings.receiverAccountLabel}: ${invoice.accountName}  ${account?.phone?.takeIf { it.isNotBlank() }?.let { "($it)" } ?: ""}",
            titleDarkPaint,
            margin + 12f,
            y + 12f,
            contentWidth - 24f,
            isRtl
        )
        drawAlignedText(
            canvas,
            "${strings.dateLabel}: ${dateTimeFormatter.format(Date(invoice.entryDateMillis))}",
            bodyDarkPaint,
            margin + 12f,
            y + 38f,
            contentWidth - 24f,
            isRtl
        )
        y += 84f

        // Items Table Header
        canvas.drawRect(margin, y, pageWidth - margin, y + 26f, tableHeaderPaint)
        val hdr = TextPaint(titleDarkPaint).apply { textSize = 9.5f }
        drawAlignedText(canvas, strings.itemNameLabel, hdr, pageWidth - margin - 230f, y + 6f, 224f, isRtl)
        drawAlignedText(canvas, strings.quantityLabel, hdr, pageWidth - margin - 310f, y + 6f, 70f, isRtl)
        drawAlignedText(canvas, strings.unitPriceLabel, hdr, pageWidth - margin - 420f, y + 6f, 100f, isRtl)
        drawAlignedText(canvas, strings.amountLabel, hdr, margin + 6f, y + 6f, 105f, isRtl)
        y += 26f

        val cur = invoice.safeCurrency
        invoice.parsedItems.forEachIndexed { idx, item ->
            if (y < pageHeight - 160f) {
                if (idx % 2 == 1) canvas.drawRect(margin, y, pageWidth - margin, y + 26f, zebraPaint)
                drawAlignedText(canvas, item.name.take(36), bodyDarkPaint, pageWidth - margin - 230f, y + 6f, 224f, isRtl)
                val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toLong().toString() else item.quantity.toString()
                drawAlignedText(canvas, qtyStr, bodyDarkPaint, pageWidth - margin - 310f, y + 6f, 70f, isRtl)
                drawAlignedText(canvas, formatMoney(item.unitPrice, cur), bodyDarkPaint, pageWidth - margin - 420f, y + 6f, 100f, isRtl)
                drawAlignedText(canvas, formatMoney(item.lineTotal, cur), bodyDarkPaint, margin + 6f, y + 6f, 105f, isRtl)
                canvas.drawLine(margin, y + 26f, pageWidth - margin, y + 26f, borderPaint)
                y += 26f
            }
        }

        y += 20f
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 96f, 10f, 10f, cardBgPaint)
        drawAlignedText(
            canvas,
            "${strings.subtotalLabel}: ${formatMoney(invoice.subtotal, cur)}   |   ${strings.discountLabel}: ${formatMoney(invoice.discount, cur)}",
            bodyDarkPaint,
            margin + 12f,
            y + 12f,
            contentWidth - 24f,
            isRtl
        )
        drawAlignedText(
            canvas,
            "${strings.amountLabel}: ${formatMoney(invoice.totalAmount, cur)}",
            if (invoice.safeType == InvoiceType.SALE) greenPaint else redPaint,
            margin + 12f,
            y + 38f,
            contentWidth - 24f,
            isRtl
        )
        drawAlignedText(
            canvas,
            "${strings.paidAmountLabel}: ${formatMoney(invoice.paidAmount, cur)}   |   ${strings.remainingLabel}: ${formatMoney(invoice.remainingAmount, cur)}",
            bodyDarkPaint,
            margin + 12f,
            y + 66f,
            contentWidth - 24f,
            isRtl
        )

        if (invoice.note.isNotBlank()) {
            y += 112f
            drawAlignedText(canvas, "${strings.noteLabel}: ${invoice.note}", bodyDarkPaint, margin, y, contentWidth, isRtl)
        }

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "application/pdf",
            fileName = fileName
        )
    }

    fun exportInvoiceExcel(
        context: Context,
        invoice: LedgerInvoice,
        strings: AppStrings,
        isRtl: Boolean
    ): ExportedFile {
        val stamp = fileStampFormatter.format(Date())
        val safeInv = invoice.invoiceNumber.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(20)
        val fileName = "Hares-co_Invoice_${safeInv}_$stamp.xlsx"
        val outFile = File(exportsDir(context), fileName)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", singleSheetContentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", singleSheetWorkbookXml("Invoice"))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", singleSheetWorkbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", singleInvoiceSheetXml(invoice, strings, isRtl))
        }
        FileOutputStream(outFile).use { fos -> fos.write(baos.toByteArray()) }

        return ExportedFile(
            file = outFile,
            uri = toFileProviderUri(context, outFile),
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            fileName = fileName
        )
    }

    private fun drawAlignedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Float,
        isRtl: Boolean
    ) {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(if (isRtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setMaxLines(1)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        bounds: RectF
    ) {
        val textWidth = paint.measureText(text)
        val x = bounds.centerX() - (textWidth / 2f)
        val y = bounds.centerY() - ((paint.descent() + paint.ascent()) / 2f)
        canvas.drawText(text, x, y, paint)
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch >= ' ' || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun colLetter(colIndex: Int): String {
        var idx = colIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    private fun strCell(row: Int, col: Int, value: String, style: Int = 0): String {
        val ref = "${colLetter(col)}$row"
        return """<c r="$ref" t="inlineStr" s="$style"><is><t>${escapeXml(value)}</t></is></c>"""
    }

    private fun numCell(row: Int, col: Int, value: Double, style: Int = 2): String {
        val ref = "${colLetter(col)}$row"
        return """<c r="$ref" s="$style"><v>$value</v></c>"""
    }

    private fun formatTxExportDescription(tx: LedgerTransaction, strings: AppStrings): String {
        val base = when {
            tx.isGoodsDeal -> {
                val qtyStr = if (tx.goodsQuantity % 1.0 == 0.0) {
                    tx.goodsQuantity.toLong().toString()
                } else tx.goodsQuantity.toString()
                val unitLbl = tx.safeGoodsUnit?.label(strings).orEmpty()
                "${tx.goodsName} ($qtyStr $unitLbl × ${formatMoney(tx.goodsUnitPrice, tx.safeCurrency)})"
            }
            tx.isFxDeal -> {
                val rateStr = if (tx.fxRate % 1.0 == 0.0) tx.fxRate.toLong().toString() else tx.fxRate.toString()
                "${strings.fxDealSectionTitle}: ${tx.safeCurrency.code} ↔ ${tx.fxCounterCurrency} @ $rateStr"
            }
            else -> ""
        }
        return listOf(base, tx.note).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { tx.safeType.label(strings) }
    }

    private fun accountsSheetXml(
        accounts: List<LedgerAccount>,
        transactions: List<LedgerTransaction>,
        s: AppStrings,
        isRtl: Boolean
    ): String {
        val rtlFlag = if (isRtl) "1" else "0"
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetViews><sheetView workbookViewId="0" rightToLeft="$rtlFlag"/></sheetViews>
<sheetData>"""
        )
        sb.append("<row r=\"1\">")
        sb.append(strCell(1, 0, "Hares-co - ${s.peopleList}", style = 1))
        sb.append(strCell(1, 1, dateTimeFormatter.format(Date()), style = 1))
        sb.append("</row>")

        val headers = listOf(
            s.receiverAccountLabel, s.accountNumberLabel, s.categoryLabel, s.phoneLabel,
            s.currencyLabel, s.debitLabel, s.creditLabel, s.netBalance, s.noteLabel
        )
        sb.append("<row r=\"2\">")
        headers.forEachIndexed { c, h -> sb.append(strCell(2, c, h, style = 1)) }
        sb.append("</row>")

        val balancesByAccount = computeAllAccountsCurrencyBalances(transactions)
        var r = 3
        accounts.forEach { acc ->
            val list = balancesByAccount[acc.id].orEmpty()
            if (list.isEmpty()) {
                sb.append("<row r=\"$r\">")
                sb.append(strCell(r, 0, acc.name))
                sb.append(strCell(r, 1, acc.accountNumber))
                sb.append(strCell(r, 2, acc.safeCategory.label(s)))
                sb.append(strCell(r, 3, acc.phone))
                sb.append(strCell(r, 4, "-"))
                sb.append(numCell(r, 5, 0.0))
                sb.append(numCell(r, 6, 0.0))
                sb.append(numCell(r, 7, 0.0))
                sb.append(strCell(r, 8, acc.note))
                sb.append("</row>")
                r++
            } else {
                list.forEach { bal ->
                    sb.append("<row r=\"$r\">")
                    sb.append(strCell(r, 0, acc.name))
                    sb.append(strCell(r, 1, acc.accountNumber))
                    sb.append(strCell(r, 2, acc.safeCategory.label(s)))
                    sb.append(strCell(r, 3, acc.phone))
                    sb.append(strCell(r, 4, bal.currency.code))
                    sb.append(numCell(r, 5, bal.totalDebit))
                    sb.append(numCell(r, 6, bal.totalCredit))
                    sb.append(numCell(r, 7, bal.netBalance))
                    sb.append(strCell(r, 8, acc.note))
                    sb.append("</row>")
                    r++
                }
            }
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun transactionsSheetXml(transactions: List<LedgerTransaction>, s: AppStrings, isRtl: Boolean): String {
        val rtlFlag = if (isRtl) "1" else "0"
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetViews><sheetView workbookViewId="0" rightToLeft="$rtlFlag"/></sheetViews>
<sheetData>"""
        )
        sb.append("<row r=\"1\">")
        sb.append(strCell(1, 0, "Hares-co - ${s.transactionsCashbook}", style = 1))
        sb.append(strCell(1, 1, dateTimeFormatter.format(Date()), style = 1))
        sb.append("</row>")

        val headers = listOf(s.dateLabel, s.receiverAccountLabel, s.categoryLabel, s.amountLabel, s.currencyLabel, s.noteLabel)
        sb.append("<row r=\"2\">")
        headers.forEachIndexed { c, h -> sb.append(strCell(2, c, h, style = 1)) }
        sb.append("</row>")

        transactions.forEachIndexed { idx, tx ->
            val r = idx + 3
            sb.append("<row r=\"$r\">")
            sb.append(strCell(r, 0, dateOnlyFormatter.format(Date(tx.entryDateMillis))))
            sb.append(strCell(r, 1, tx.accountName))
            sb.append(strCell(r, 2, tx.safeType.label(s)))
            sb.append(numCell(r, 3, tx.amount))
            sb.append(strCell(r, 4, tx.safeCurrency.code))
            sb.append(strCell(r, 5, formatTxExportDescription(tx, s)))
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun vouchersSheetXml(vouchers: List<LedgerVoucher>, s: AppStrings, isRtl: Boolean): String {
        val rtlFlag = if (isRtl) "1" else "0"
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetViews><sheetView workbookViewId="0" rightToLeft="$rtlFlag"/></sheetViews>
<sheetData>"""
        )
        sb.append("<row r=\"1\">")
        sb.append(strCell(1, 0, "Hares-co - ${s.vouchersReceipts}", style = 1))
        sb.append(strCell(1, 1, dateTimeFormatter.format(Date()), style = 1))
        sb.append("</row>")

        val headers = listOf(
            s.dateLabel, s.receiverAccountLabel, s.depositorLabel, s.bankTagLabel,
            s.receiptCodeLabel, s.amountLabel, s.paidAmountLabel, s.remainingLabel, s.currencyLabel, s.noteLabel
        )
        sb.append("<row r=\"2\">")
        headers.forEachIndexed { c, h -> sb.append(strCell(2, c, h, style = 1)) }
        sb.append("</row>")

        vouchers.forEachIndexed { idx, v ->
            val r = idx + 3
            sb.append("<row r=\"$r\">")
            sb.append(strCell(r, 0, dateOnlyFormatter.format(Date(v.entryDateMillis))))
            sb.append(strCell(r, 1, v.accountName))
            sb.append(strCell(r, 2, v.depositorName))
            sb.append(strCell(r, 3, v.bankTag))
            sb.append(strCell(r, 4, v.receiptCode))
            sb.append(numCell(r, 5, v.totalAmount))
            sb.append(numCell(r, 6, v.paidAmount))
            sb.append(numCell(r, 7, v.remainingAmount))
            sb.append(strCell(r, 8, v.safeCurrency.code))
            sb.append(strCell(r, 9, v.note))
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Accounts" sheetId="1" r:id="rId1"/>
    <sheet name="Transactions" sheetId="2" r:id="rId2"/>
    <sheet name="Vouchers" sheetId="3" r:id="rId3"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0.##"/>
  </numFmts>
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F5132"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
  </cellXfs>
</styleSheet>"""

    private fun singleInvoiceSheetXml(invoice: LedgerInvoice, s: AppStrings, isRtl: Boolean): String {
        val rtlFlag = if (isRtl) "1" else "0"
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetViews><sheetView workbookViewId="0" rightToLeft="$rtlFlag"/></sheetViews>
<sheetData>"""
        )
        sb.append("<row r=\"1\">")
        sb.append(strCell(1, 0, "Hares-co - ${s.invoicesTitle} #${invoice.invoiceNumber}", style = 1))
        sb.append(strCell(1, 1, invoice.accountName, style = 1))
        sb.append(strCell(1, 2, invoice.safeType.label(s), style = 1))
        sb.append(strCell(1, 3, dateOnlyFormatter.format(Date(invoice.entryDateMillis)), style = 1))
        sb.append("</row>")

        val headers = listOf(s.itemNameLabel, s.quantityLabel, s.unitPriceLabel, s.amountLabel, s.currencyLabel)
        sb.append("<row r=\"2\">")
        headers.forEachIndexed { c, h -> sb.append(strCell(2, c, h, style = 1)) }
        sb.append("</row>")

        var rowIdx = 3
        invoice.parsedItems.forEach { item ->
            sb.append("<row r=\"$rowIdx\">")
            sb.append(strCell(rowIdx, 0, item.name))
            sb.append(numCell(rowIdx, 1, item.quantity))
            sb.append(numCell(rowIdx, 2, item.unitPrice))
            sb.append(numCell(rowIdx, 3, item.lineTotal))
            sb.append(strCell(rowIdx, 4, invoice.safeCurrency.code))
            sb.append("</row>")
            rowIdx++
        }

        sb.append("<row r=\"$rowIdx\">")
        sb.append(strCell(rowIdx, 0, s.subtotalLabel, style = 1))
        sb.append(numCell(rowIdx, 1, invoice.subtotal))
        sb.append(strCell(rowIdx, 2, s.discountLabel, style = 1))
        sb.append(numCell(rowIdx, 3, invoice.discount))
        sb.append("</row>")
        rowIdx++

        sb.append("<row r=\"$rowIdx\">")
        sb.append(strCell(rowIdx, 0, s.amountLabel, style = 1))
        sb.append(numCell(rowIdx, 1, invoice.totalAmount))
        sb.append(strCell(rowIdx, 2, s.paidAmountLabel, style = 1))
        sb.append(numCell(rowIdx, 3, invoice.paidAmount))
        sb.append("</row>")
        rowIdx++

        sb.append("<row r=\"$rowIdx\">")
        sb.append(strCell(rowIdx, 0, s.remainingLabel, style = 1))
        sb.append(numCell(rowIdx, 1, invoice.remainingAmount))
        sb.append(strCell(rowIdx, 2, s.noteLabel))
        sb.append(strCell(rowIdx, 3, invoice.note))
        sb.append("</row>")

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun singleSheetContentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun singleSheetWorkbookXml(sheetName: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(sheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private fun singleSheetWorkbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
}
