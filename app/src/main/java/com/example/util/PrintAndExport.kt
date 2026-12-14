package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.R
import com.example.domain.BusinessInfo
import com.example.domain.OverdueRetailer
import com.example.domain.ProductStockRow
import com.example.domain.ReceiptItemLine
import com.example.domain.RetailerClosingBalanceRow
import com.example.domain.RetailerLedgerEntry
import com.example.domain.SalesReturnHistoryRow
import com.example.domain.SalesmanSummaryData
import com.example.domain.SupplierBalanceRow
import com.example.domain.SupplierLedgerEntry
import com.example.i18n.AppLang
import com.example.i18n.I18nDict
import com.example.i18n.StrKey
import java.io.ByteArrayOutputStream

object PrintAndExport {

    fun buildCsvBytes(headers: List<String>, rows: List<List<String>>): ByteArray {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel Bengali compatibility
        sb.append(headers.joinToString(",") { escapeCsv(it) }).append("\r\n")
        for (r in rows) {
            sb.append(r.joinToString(",") { escapeCsv(it) }).append("\r\n")
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    private fun escapeCsv(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        val doubled = raw.replace("\"", "\"\"")
        return if (needsQuotes) "\"$doubled\"" else doubled
    }

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
        }
    }

    fun readTextFromUri(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: ""
    }

    private fun esc(text: String?): String {
        if (text == null) return ""
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun logoDataUri(context: Context): String {
        return try {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.firoza_logo)
            val scaled = Bitmap.createScaledBitmap(bmp, 120, 120, true)
            val bos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 90, bos)
            val b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
            "data:image/png;base64,$b64"
        } catch (_: Exception) {
            ""
        }
    }

    private fun wrapHtmlDocument(
        context: Context,
        business: BusinessInfo,
        title: String,
        bodyHtml: String
    ): String {
        val logo = logoDataUri(context)
        val logoHtml = if (logo.isNotEmpty()) {
            """<img src="$logo" style="width:56px;height:56px;border-radius:8px;object-fit:contain;" />"""
        } else ""
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8" />
              <style>
                body { font-family: sans-serif; color: #182c2e; margin: 20px; font-size: 12px; }
                .header { display: flex; align-items: center; gap: 12px; border-bottom: 2px solid #0f766e; padding-bottom: 10px; margin-bottom: 14px; }
                .company { font-size: 18px; font-weight: 700; color: #0f766e; margin: 0; }
                .sub { font-size: 11px; color: #566b6e; margin: 2px 0 0 0; }
                h2 { font-size: 14px; margin: 8px 0 10px 0; color: #0f766e; }
                .meta { display: flex; justify-content: space-between; margin-bottom: 10px; font-size: 11px; }
                table { width: 100%; border-collapse: collapse; margin-top: 8px; }
                th, td { border: 1px solid #d5cfc0; padding: 6px 8px; text-align: left; vertical-align: top; }
                th { background: #f1ede3; font-weight: 700; }
                .num { text-align: right; font-variant-numeric: tabular-nums; }
                .totals { margin-top: 10px; width: 260px; margin-left: auto; }
                .sig { margin-top: 36px; display: flex; justify-content: space-between; font-size: 11px; }
                .sig div { border-top: 1px solid #566b6e; padding-top: 4px; width: 150px; text-align: center; }
              </style>
            </head>
            <body>
              <div class="header">
                $logoHtml
                <div>
                  <p class="company">${esc(business.name)}</p>
                  <p class="sub">${esc(business.address)} • ${esc(business.phone)}</p>
                </div>
              </div>
              <h2>${esc(title)}</h2>
              $bodyHtml
            </body>
            </html>
        """.trimIndent()
    }

    fun printHtml(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun printSaleInvoice(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        invoiceId: String,
        dateMillis: Long,
        retailerName: String,
        retailerPhone: String?,
        salesmanName: String,
        items: List<ReceiptItemLine>,
        total: Double,
        paid: Double,
        subtotal: Double = total,
        discount: Double = 0.0,
        deliveryCharge: Double = 0.0
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val rowsHtml = items.joinToString("") { item ->
            val imeisHtml = if (item.imeis.isNotEmpty()) {
                "<br/><small>IMEI: ${item.imeis.joinToString(", ") { esc(it) }}</small>"
            } else ""
            """
                <tr>
                  <td>${esc(item.name)}$imeisHtml</td>
                  <td class="num">${item.qty}</td>
                  <td class="num">${esc(Formatters.money(item.unitPrice))}</td>
                  <td class="num">${esc(Formatters.money(item.qty * item.unitPrice))}</td>
                </tr>
            """.trimIndent()
        }
        val adjustmentsHtml = buildString {
            if (discount > 0.005 || deliveryCharge > 0.005) {
                append("<tr><td>${esc(t(StrKey.subtotal))}</td><td class=\"num\">${esc(Formatters.money(subtotal))}</td></tr>")
            }
            if (discount > 0.005) {
                append("<tr><td>${esc(t(StrKey.discount))}</td><td class=\"num\">-${esc(Formatters.money(discount))}</td></tr>")
            }
            if (deliveryCharge > 0.005) {
                append("<tr><td>${esc(t(StrKey.deliveryCharge))}</td><td class=\"num\">+${esc(Formatters.money(deliveryCharge))}</td></tr>")
            }
        }
        val body = """
            <div class="meta">
              <div>
                <strong>${esc(t(StrKey.retailers))}:</strong> ${esc(retailerName)} ${if (!retailerPhone.isNullOrBlank()) "(${esc(retailerPhone)})" else ""}<br/>
                <strong>${esc(t(StrKey.salesmen))}:</strong> ${esc(salesmanName)}
              </div>
              <div style="text-align:right;">
                <strong>${esc(t(StrKey.date))}:</strong> ${esc(Formatters.formatDateTime(dateMillis))}<br/>
                <strong>ID:</strong> ${esc(invoiceId.take(8))}
              </div>
            </div>
            <table>
              <thead>
                <tr>
                  <th>${esc(t(StrKey.items))}</th>
                  <th class="num">${esc(t(StrKey.qty))}</th>
                  <th class="num">${esc(t(StrKey.price))}</th>
                  <th class="num">${esc(t(StrKey.total))}</th>
                </tr>
              </thead>
              <tbody>$rowsHtml</tbody>
            </table>
            <table class="totals">
              $adjustmentsHtml
              <tr><td>${esc(t(StrKey.total))}</td><td class="num"><strong>${esc(Formatters.money(total))}</strong></td></tr>
              <tr><td>${esc(t(StrKey.paid))}</td><td class="num">${esc(Formatters.money(paid))}</td></tr>
              <tr><td>${esc(t(StrKey.due))}</td><td class="num"><strong>${esc(Formatters.money((total - paid).coerceAtLeast(0.0)))}</strong></td></tr>
            </table>
            <div class="sig">
              <div>${esc(t(StrKey.salesmen))}</div>
              <div>${esc(t(StrKey.retailers))}</div>
            </div>
        """.trimIndent()
        printHtml(context, "Firoza_Invoice_${invoiceId.take(8)}", wrapHtmlDocument(context, business, t(StrKey.saleInvoice), body))
    }

    fun printMoneyReceipt(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        receiptId: String,
        dateMillis: Long,
        receivedFrom: String,
        receivedBy: String,
        amount: Double,
        note: String?
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val body = """
            <div class="meta">
              <div><strong>${esc(t(StrKey.date))}:</strong> ${esc(Formatters.formatDateTime(dateMillis))}</div>
              <div><strong>ID:</strong> ${esc(receiptId.take(8))}</div>
            </div>
            <table>
              <tr><th>${esc(t(StrKey.receivedFrom))}</th><td>${esc(receivedFrom)}</td></tr>
              <tr><th>${esc(t(StrKey.amount))}</th><td><strong>${esc(Formatters.money(amount))}</strong></td></tr>
              <tr><th>${esc(t(StrKey.receivedBy))}</th><td>${esc(receivedBy)}</td></tr>
              ${if (!note.isNullOrBlank()) "<tr><th>${esc(t(StrKey.note))}</th><td>${esc(note)}</td></tr>" else ""}
            </table>
            <div class="sig">
              <div>${esc(t(StrKey.receivedFrom))}</div>
              <div>${esc(t(StrKey.businessOwner))}</div>
            </div>
        """.trimIndent()
        printHtml(context, "Firoza_Receipt_${receiptId.take(8)}", wrapHtmlDocument(context, business, t(StrKey.moneyReceipt), body))
    }

    fun printPaymentVoucher(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        voucherId: String,
        dateMillis: Long,
        supplier: String,
        paidBy: String,
        amount: Double,
        note: String?
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val body = """
            <div class="meta">
              <div><strong>${esc(t(StrKey.date))}:</strong> ${esc(Formatters.formatDateTime(dateMillis))}</div>
              <div><strong>ID:</strong> ${esc(voucherId.take(8))}</div>
            </div>
            <table>
              <tr><th>${esc(t(StrKey.paidTo))}</th><td>${esc(supplier)}</td></tr>
              <tr><th>${esc(t(StrKey.amount))}</th><td><strong>${esc(Formatters.money(amount))}</strong></td></tr>
              <tr><th>${esc(t(StrKey.paidBy))}</th><td>${esc(paidBy)}</td></tr>
              ${if (!note.isNullOrBlank()) "<tr><th>${esc(t(StrKey.note))}</th><td>${esc(note)}</td></tr>" else ""}
            </table>
            <div class="sig">
              <div>${esc(t(StrKey.paidTo))}</div>
              <div>${esc(t(StrKey.paidBy))}</div>
            </div>
        """.trimIndent()
        printHtml(context, "Firoza_Voucher_${voucherId.take(8)}", wrapHtmlDocument(context, business, t(StrKey.paymentVoucher), body))
    }

    fun printRetailerLedger(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        retailerName: String,
        phone: String?,
        totalSales: Double,
        totalPaid: Double,
        due: Double,
        entries: List<RetailerLedgerEntry>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val rowsHtml = entries.joinToString("") { e ->
            val kind = when (e.entryType) {
                "sale" -> t(StrKey.sales)
                "return" -> t(StrKey.customerReturn)
                else -> t(StrKey.collectPayment)
            }
            val amt = if (e.entryType == "sale") e.total ?: 0.0 else e.amount ?: 0.0
            val extra = if (e.entryType == "sale") "${t(StrKey.paid)}: ${Formatters.money(e.paid)}" else e.note.orEmpty()
            """
                <tr>
                  <td>${esc(Formatters.formatDate(e.createdAt))}</td>
                  <td>${esc(kind)}</td>
                  <td class="num">${esc(Formatters.money(amt))}</td>
                  <td>${esc(extra)}</td>
                </tr>
            """.trimIndent()
        }
        val body = """
            <div class="meta">
              <div><strong>${esc(retailerName)}</strong> ${if (!phone.isNullOrBlank()) "• ${esc(phone)}" else ""}</div>
              <div>${esc(t(StrKey.total))}: ${esc(Formatters.money(totalSales))} | ${esc(t(StrKey.paid))}: ${esc(Formatters.money(totalPaid))} | <strong>${esc(t(StrKey.due))}: ${esc(Formatters.money(due))}</strong></div>
            </div>
            <table>
              <thead>
                <tr>
                  <th>${esc(t(StrKey.date))}</th>
                  <th>${esc(t(StrKey.items))}</th>
                  <th class="num">${esc(t(StrKey.amount))}</th>
                  <th>${esc(t(StrKey.note))}</th>
                </tr>
              </thead>
              <tbody>$rowsHtml</tbody>
            </table>
        """.trimIndent()
        printHtml(context, "Firoza_Ledger_${retailerName.take(12)}", wrapHtmlDocument(context, business, "${t(StrKey.ledger)} - $retailerName", body))
    }

    fun printSettlementReport(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        salesmanName: String,
        summary: SalesmanSummaryData
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val rowsHtml = summary.products.joinToString("") { p ->
            """
                <tr>
                  <td>${esc(p.name)}</td>
                  <td class="num">${p.issued}</td>
                  <td class="num">${p.sold}</td>
                  <td class="num">${p.returned}</td>
                  <td class="num">${p.damaged}</td>
                  <td class="num"><strong>${p.hand}</strong></td>
                  <td class="num">${esc(Formatters.money(p.value))}</td>
                </tr>
            """.trimIndent()
        }
        val body = """
            <p><strong>${esc(t(StrKey.salesmen))}:</strong> ${esc(salesmanName)}</p>
            <table>
              <tr>
                <td>${esc(t(StrKey.sales))}: <strong>${esc(Formatters.money(summary.salesTotal))}</strong></td>
                <td>${esc(t(StrKey.cashInHand))}: <strong>${esc(Formatters.money(summary.cashInHand))}</strong></td>
                <td>${esc(t(StrKey.deposited))}: <strong>${esc(Formatters.money(summary.deposited))}</strong></td>
                <td>${esc(t(StrKey.retailerDue))}: <strong>${esc(Formatters.money(summary.retailerDue))}</strong></td>
              </tr>
            </table>
            <table>
              <thead>
                <tr>
                  <th>${esc(t(StrKey.products))}</th>
                  <th class="num">${esc(t(StrKey.issued))}</th>
                  <th class="num">${esc(t(StrKey.sold))}</th>
                  <th class="num">${esc(t(StrKey.returned))}</th>
                  <th class="num">${esc(t(StrKey.damaged))}</th>
                  <th class="num">${esc(t(StrKey.inHand))}</th>
                  <th class="num">${esc(t(StrKey.knownCostValue))}</th>
                </tr>
              </thead>
              <tbody>$rowsHtml</tbody>
            </table>
        """.trimIndent()
        printHtml(context, "Firoza_Settlement_${salesmanName.take(12)}", wrapHtmlDocument(context, business, t(StrKey.settlementReport), body))
    }

    fun printOverdueRetailers(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        overdue: List<OverdueRetailer>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val rowsHtml = overdue.joinToString("") { r ->
            """
                <tr>
                  <td>${esc(r.name)}</td>
                  <td>${esc(r.phone ?: "-")}</td>
                  <td>${esc(r.salesmanName ?: "-")}</td>
                  <td class="num">${r.ageDays} ${esc(t(StrKey.days))}</td>
                  <td class="num">${esc(Formatters.money(r.overdueAmount))}</td>
                  <td class="num">${esc(Formatters.money(r.totalDue))}</td>
                </tr>
            """.trimIndent()
        }
        val body = """
            <table>
              <thead>
                <tr>
                  <th>${esc(t(StrKey.retailers))}</th>
                  <th>${esc(t(StrKey.phone))}</th>
                  <th>${esc(t(StrKey.salesmen))}</th>
                  <th class="num">${esc(t(StrKey.days))}</th>
                  <th class="num">${esc(t(StrKey.overdueBalance))}</th>
                  <th class="num">${esc(t(StrKey.totalDue))}</th>
                </tr>
              </thead>
              <tbody>$rowsHtml</tbody>
            </table>
        """.trimIndent()
        printHtml(context, "Firoza_Overdue", wrapHtmlDocument(context, business, t(StrKey.overdueRetailers), body))
    }

    fun printStockReport(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        products: List<ProductStockRow>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val rowsHtml = products.joinToString("") { p ->
            val kind = if (p.isSmartphone) t(StrKey.smartphone) else t(StrKey.buttonPhone)
            """
                <tr>
                  <td>${esc(p.name)}${if (!p.model.isNullOrBlank()) " (${esc(p.model)})" else ""}</td>
                  <td>${esc(kind)}</td>
                  <td class="num"><strong>${p.stockQty}</strong></td>
                  <td class="num">${esc(Formatters.money(p.sellingPrice))}</td>
                  <td class="num">${if (p.costPrice != null) esc(Formatters.money(p.costPrice)) else esc(t(StrKey.unknownCost))}</td>
                </tr>
            """.trimIndent()
        }
        val body = """
            <p><strong>${esc(t(StrKey.date))}:</strong> ${esc(Formatters.formatDateTime(System.currentTimeMillis()))}</p>
            <table>
              <thead>
                <tr>
                  <th>${esc(t(StrKey.labelName))}</th>
                  <th>${esc(t(StrKey.items))}</th>
                  <th class="num">${esc(t(StrKey.stock))}</th>
                  <th class="num">${esc(t(StrKey.sellingPrice))}</th>
                  <th class="num">${esc(t(StrKey.latestPurchaseCost))}</th>
                </tr>
              </thead>
              <tbody>$rowsHtml</tbody>
            </table>
        """.trimIndent()
        printHtml(context, "Firoza_Stock_Report", wrapHtmlDocument(context, business, t(StrKey.stockReport), body))
    }

    fun printSupplierLedger(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        balance: SupplierBalanceRow,
        entries: List<SupplierLedgerEntry>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val rowsHtml = entries.joinToString("") { e ->
            val kind = when (e.entryType) {
                "receipt" -> "${e.productName ?: t(StrKey.receiveStock)} (x${e.quantity ?: 0})"
                "return" -> "${t(StrKey.purchaseReturn)} ${e.productName?.let { "($it)" }.orEmpty()}"
                else -> t(StrKey.paySupplier)
            }
            val details = listOfNotNull(e.reference, e.note).joinToString(" • ")
            """
                <tr>
                  <td>${esc(Formatters.formatDate(e.createdAt))}</td>
                  <td>${esc(kind)}</td>
                  <td class="num">${esc(Formatters.money(e.amount))}</td>
                  <td>${esc(details)}</td>
                </tr>
            """.trimIndent()
        }
        val body = """
            <div class="meta">
              <div><strong>${esc(t(StrKey.supplier))}:</strong> ${esc(balance.supplier)}</div>
              <div>${esc(t(StrKey.purchases))}: ${esc(Formatters.money(balance.purchaseTotal))} | ${esc(t(StrKey.paidToSupplier))}: ${esc(Formatters.money(balance.paidTotal))} | <strong>${esc(t(StrKey.supplierDue))}: ${esc(Formatters.money(balance.due))}</strong></div>
            </div>
            <table>
              <thead>
                <tr>
                  <th>${esc(t(StrKey.date))}</th>
                  <th>${esc(t(StrKey.items))}</th>
                  <th class="num">${esc(t(StrKey.amount))}</th>
                  <th>${esc(t(StrKey.note))}</th>
                </tr>
              </thead>
              <tbody>$rowsHtml</tbody>
            </table>
        """.trimIndent()
        printHtml(context, "Firoza_Supplier_${balance.supplier.take(12)}", wrapHtmlDocument(context, business, "${t(StrKey.supplierLedger)} - ${balance.supplier}", body))
    }

    fun shareBackupJson(context: Context, fileName: String, jsonText: String) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        dir.listFiles()?.forEach { old -> old.delete() }
        val file = File(dir, fileName)
        file.writeText(jsonText, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, fileName))
    }

    fun shareOverdueReminder(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        retailerName: String,
        phone: String?,
        totalDue: Double,
        overdueAmount: Double,
        ageDays: Int
    ) {
        val message = if (lang == AppLang.BN) {
            buildString {
                append("${business.name}\n")
                append("সম্মানিত $retailerName,\n")
                append("আপনার বর্তমান মোট বাকি: ${Formatters.money(totalDue)}।")
                if (overdueAmount > 0.01 && ageDays > 0) {
                    append("\nএর মধ্যে ${Formatters.money(overdueAmount)} টাকা $ageDays দিন ধরে বকেয়া রয়েছে।")
                }
                append("\nঅনুগ্রহ করে সুবিধামতো সময়ে বকেয়া পরিশোধ করার অনুরোধ রইল।\n")
                append("ধন্যবাদ — ${business.phone}")
            }
        } else {
            buildString {
                append("${business.name}\n")
                append("Dear $retailerName,\n")
                append("Your current outstanding balance is ${Formatters.money(totalDue)}.")
                if (overdueAmount > 0.01 && ageDays > 0) {
                    append("\nOf this, ${Formatters.money(overdueAmount)} is overdue by $ageDays days.")
                }
                append("\nKindly arrange settlement at your earliest convenience.\n")
                append("Thank you — ${business.phone}")
            }
        }
        shareText(context, "$retailerName Due Reminder", message, phone)
    }

    fun shareText(context: Context, subject: String, text: String, phoneHint: String? = null) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            if (!phoneHint.isNullOrBlank()) {
                putExtra("address", phoneHint)
            }
        }
        context.startActivity(Intent.createChooser(sendIntent, subject))
    }

    fun shareSaleInvoicePdf(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        invoiceId: String,
        dateMillis: Long,
        retailerName: String,
        retailerPhone: String?,
        salesmanName: String,
        items: List<ReceiptItemLine>,
        subtotal: Double,
        discount: Double,
        deliveryCharge: Double,
        total: Double,
        paid: Double
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val lines = mutableListOf<String>()
        lines += "${t(StrKey.saleInvoice)}  #${invoiceId.take(8)}"
        lines += "${t(StrKey.date)}: ${Formatters.formatDateTime(dateMillis)}"
        lines += "${t(StrKey.retailers)}: $retailerName ${retailerPhone?.let { "($it)" }.orEmpty()}"
        lines += "${t(StrKey.salesmen)}: $salesmanName"
        lines += "------------------------------------------------------------"
        for (item in items) {
            lines += "${item.name}  x${item.qty}  @ ${Formatters.money(item.unitPrice)}  = ${Formatters.money(item.qty * item.unitPrice)}"
            if (item.imeis.isNotEmpty()) {
                item.imeis.chunked(2).forEach { chunk ->
                    lines += "   IMEI: ${chunk.joinToString(", ")}"
                }
            }
        }
        lines += "------------------------------------------------------------"
        if (discount > 0.005 || deliveryCharge > 0.005) {
            lines += "${t(StrKey.subtotal)}: ${Formatters.money(subtotal)}"
        }
        if (discount > 0.005) lines += "${t(StrKey.discount)}: -${Formatters.money(discount)}"
        if (deliveryCharge > 0.005) lines += "${t(StrKey.deliveryCharge)}: +${Formatters.money(deliveryCharge)}"
        lines += "${t(StrKey.total)}: ${Formatters.money(total)}"
        lines += "${t(StrKey.paid)}: ${Formatters.money(paid)}"
        lines += "${t(StrKey.due)}: ${Formatters.money((total - paid).coerceAtLeast(0.0))}"

        val fileName = "Firoza_Invoice_${invoiceId.take(8)}.pdf"
        val file = renderA4LinesToPdf(context, business, t(StrKey.saleInvoice), lines, fileName)
        sharePdfFile(context, file, t(StrKey.saleInvoice))
    }

    fun shareMoneyReceiptPdf(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        receiptId: String,
        dateMillis: Long,
        receivedFrom: String,
        receivedBy: String,
        amount: Double,
        note: String?
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val lines = mutableListOf(
            "${t(StrKey.moneyReceipt)}  #${receiptId.take(8)}",
            "${t(StrKey.date)}: ${Formatters.formatDateTime(dateMillis)}",
            "${t(StrKey.receivedFrom)}: $receivedFrom",
            "${t(StrKey.amount)}: ${Formatters.money(amount)}",
            "${t(StrKey.receivedBy)}: $receivedBy"
        )
        if (!note.isNullOrBlank()) lines += "${t(StrKey.note)}: $note"
        val file = renderA4LinesToPdf(context, business, t(StrKey.moneyReceipt), lines, "Firoza_Receipt_${receiptId.take(8)}.pdf")
        sharePdfFile(context, file, t(StrKey.moneyReceipt))
    }

    fun sharePaymentVoucherPdf(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        voucherId: String,
        dateMillis: Long,
        supplier: String,
        paidBy: String,
        amount: Double,
        note: String?
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val lines = mutableListOf(
            "${t(StrKey.paymentVoucher)}  #${voucherId.take(8)}",
            "${t(StrKey.date)}: ${Formatters.formatDateTime(dateMillis)}",
            "${t(StrKey.paidTo)}: $supplier",
            "${t(StrKey.amount)}: ${Formatters.money(amount)}",
            "${t(StrKey.paidBy)}: $paidBy"
        )
        if (!note.isNullOrBlank()) lines += "${t(StrKey.note)}: $note"
        val file = renderA4LinesToPdf(context, business, t(StrKey.paymentVoucher), lines, "Firoza_Voucher_${voucherId.take(8)}.pdf")
        sharePdfFile(context, file, t(StrKey.paymentVoucher))
    }

    fun shareRetailerLedgerPdf(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        retailerName: String,
        phone: String?,
        totalSales: Double,
        totalPaid: Double,
        due: Double,
        entries: List<RetailerLedgerEntry>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val lines = mutableListOf(
            "${t(StrKey.retailers)}: $retailerName ${phone?.let { "($it)" }.orEmpty()}",
            "${t(StrKey.total)}: ${Formatters.money(totalSales)}  |  ${t(StrKey.paid)}: ${Formatters.money(totalPaid)}  |  ${t(StrKey.due)}: ${Formatters.money(due)}",
            "------------------------------------------------------------"
        )
        for (e in entries) {
            val kind = when (e.entryType) {
                "sale" -> t(StrKey.sales)
                "return" -> t(StrKey.customerReturn)
                else -> t(StrKey.collectPayment)
            }
            val amt = if (e.entryType == "sale") e.total ?: 0.0 else e.amount ?: 0.0
            val extra = if (e.entryType == "sale") "${t(StrKey.paid)}: ${Formatters.money(e.paid)}" else e.note.orEmpty()
            lines += "${Formatters.formatDate(e.createdAt)} | $kind | ${Formatters.money(amt)} | $extra"
        }
        val safeName = retailerName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(14).ifBlank { "Retailer" }
        val file = renderA4LinesToPdf(context, business, "${t(StrKey.ledger)} - $retailerName", lines, "Firoza_Ledger_$safeName.pdf")
        sharePdfFile(context, file, t(StrKey.ledger))
    }

    fun shareSupplierLedgerPdf(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        balance: SupplierBalanceRow,
        entries: List<SupplierLedgerEntry>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val lines = mutableListOf(
            "${t(StrKey.supplier)}: ${balance.supplier}",
            "${t(StrKey.purchases)}: ${Formatters.money(balance.purchaseTotal)}  |  ${t(StrKey.paidToSupplier)}: ${Formatters.money(balance.paidTotal)}  |  ${t(StrKey.supplierDue)}: ${Formatters.money(balance.due)}",
            "------------------------------------------------------------"
        )
        for (e in entries) {
            val kind = when (e.entryType) {
                "receipt" -> "${e.productName ?: t(StrKey.receiveStock)} x${e.quantity ?: 0}"
                "return" -> "${t(StrKey.purchaseReturn)} ${e.productName?.let { "($it)" }.orEmpty()}"
                else -> t(StrKey.paySupplier)
            }
            val extra = listOfNotNull(e.reference, e.note).joinToString(" • ")
            lines += "${Formatters.formatDate(e.createdAt)} | $kind | ${Formatters.money(e.amount)} | $extra"
        }
        val safeName = balance.supplier.replace(Regex("[^A-Za-z0-9_-]"), "_").take(14).ifBlank { "Supplier" }
        val file = renderA4LinesToPdf(context, business, "${t(StrKey.supplierLedger)} - ${balance.supplier}", lines, "Firoza_Supplier_$safeName.pdf")
        sharePdfFile(context, file, t(StrKey.supplierLedger))
    }

    fun printClosingBalanceReport(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        title: String,
        subtitle: String,
        rows: List<RetailerClosingBalanceRow>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val totalSales = rows.sumOf { it.salesTotal }
        val totalPaid = rows.sumOf { it.paidTotal }
        val totalReturns = rows.sumOf { it.returnsTotal }
        val totalClosing = rows.sumOf { it.closingBalance }
        val rowsHtml = rows.joinToString("") { r ->
            """
                <tr>
                  <td>${esc(r.retailerName)}${if (!r.phone.isNullOrBlank()) "<br/><small>${esc(r.phone)}</small>" else ""}</td>
                  <td>${esc(r.salesmanSummary.ifBlank { "-" })}</td>
                  <td class="num">${esc(Formatters.money(r.salesTotal))}</td>
                  <td class="num">${esc(Formatters.money(r.paidTotal))}</td>
                  <td class="num">${esc(Formatters.money(r.returnsTotal))}</td>
                  <td class="num"><strong>${esc(Formatters.money(r.closingBalance))}</strong></td>
                  <td class="num">${r.paymentDueDays} ${esc(t(StrKey.days))} / ${Formatters.percent(r.discountPercent)}%</td>
                </tr>
            """.trimIndent()
        }
        val body = """
            <p>${esc(subtitle)}</p>
            <table>
              <thead>
                <tr>
                  <th>${esc(t(StrKey.retailers))}</th>
                  <th>${esc(t(StrKey.assignedSrAndBrand))}</th>
                  <th class="num">${esc(t(StrKey.sales))}</th>
                  <th class="num">${esc(t(StrKey.paid))}</th>
                  <th class="num">${esc(t(StrKey.returned))}</th>
                  <th class="num">${esc(t(StrKey.closingBalance))}</th>
                  <th class="num">${esc(t(StrKey.creditTerms))}</th>
                </tr>
              </thead>
              <tbody>$rowsHtml</tbody>
              <tfoot>
                <tr>
                  <th colspan="2">${esc(t(StrKey.total))} (${rows.size})</th>
                  <th class="num">${esc(Formatters.money(totalSales))}</th>
                  <th class="num">${esc(Formatters.money(totalPaid))}</th>
                  <th class="num">${esc(Formatters.money(totalReturns))}</th>
                  <th class="num">${esc(Formatters.money(totalClosing))}</th>
                  <th></th>
                </tr>
              </tfoot>
            </table>
        """.trimIndent()
        printHtml(context, "Firoza_Closing_Balance", wrapHtmlDocument(context, business, title, body))
    }

    fun shareClosingBalancePdf(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        title: String,
        subtitle: String,
        rows: List<RetailerClosingBalanceRow>
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val lines = mutableListOf(
            subtitle,
            "${t(StrKey.retailers)}: ${rows.size} | ${t(StrKey.closingBalance)}: ${Formatters.money(rows.sumOf { it.closingBalance })}",
            "------------------------------------------------------------"
        )
        rows.forEach { r ->
            lines += "${r.retailerName} (${r.phone ?: "-"}) | ${r.salesmanSummary}"
            lines += "  ${t(StrKey.sales)}: ${Formatters.money(r.salesTotal)} | ${t(StrKey.paid)}: ${Formatters.money(r.paidTotal)} | ${t(StrKey.returned)}: ${Formatters.money(r.returnsTotal)} | ${t(StrKey.closingBalance)}: ${Formatters.money(r.closingBalance)}"
        }
        val file = renderA4LinesToPdf(context, business, title, lines, "Firoza_Closing_Balances.pdf")
        sharePdfFile(context, file, title)
    }

    fun buildClosingBalanceCsvBytes(
        lang: AppLang,
        rows: List<RetailerClosingBalanceRow>
    ): ByteArray {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val headers = listOf(
            t(StrKey.retailers),
            t(StrKey.phone),
            t(StrKey.assignedSrAndBrand),
            t(StrKey.sales),
            t(StrKey.paid),
            t(StrKey.returned),
            t(StrKey.closingBalance),
            t(StrKey.creditLimit),
            t(StrKey.discountPercent),
            t(StrKey.paymentDueDays),
            t(StrKey.due)
        )
        val data = rows.map { r ->
            listOf(
                r.retailerName,
                r.phone ?: "",
                r.salesmanSummary,
                r.salesTotal.toString(),
                r.paidTotal.toString(),
                r.returnsTotal.toString(),
                r.closingBalance.toString(),
                r.creditLimit.toString(),
                r.discountPercent.toString(),
                r.paymentDueDays.toString(),
                if (r.blocked) t(StrKey.blocked) else if (r.closingBalance > 0.01) t(StrKey.currentDueStatus) else t(StrKey.settledStatus)
            )
        }
        return buildCsvBytes(headers, data)
    }

    fun printReturnCreditNote(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        row: SalesReturnHistoryRow
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val resLabel = when (row.resolution) {
            "refund_stock" -> t(StrKey.refundToStock)
            "damaged_rma" -> t(StrKey.damagedRma)
            else -> t(StrKey.warrantyReplace)
        }
        val body = """
            <div class="meta">
              <div><strong>${esc(t(StrKey.date))}:</strong> ${esc(Formatters.formatDateTime(row.createdAt))}</div>
              <div><strong>ID:</strong> ${esc(row.id.take(8))} • <strong>Invoice:</strong> ${esc(row.saleId.take(8))}</div>
            </div>
            <table>
              <tr><th>${esc(t(StrKey.retailers))}</th><td>${esc(row.retailerName)}</td></tr>
              <tr><th>${esc(t(StrKey.salesman))}</th><td>${esc(row.salesmanName)}</td></tr>
              <tr><th>${esc(t(StrKey.products))}</th><td>${esc(row.productName)}${if (!row.imei.isNullOrBlank()) " (IMEI: ${esc(row.imei)})" else ""}</td></tr>
              <tr><th>${esc(t(StrKey.qty))}</th><td>${row.qty}</td></tr>
              <tr><th>${esc(t(StrKey.returnResolution))}</th><td>${esc(resLabel)}${if (!row.replacementImei.isNullOrBlank()) " → ${esc(row.replacementImei)}" else ""}</td></tr>
              <tr><th>${esc(t(StrKey.returnAmountLabel))}</th><td><strong>${esc(Formatters.money(row.refundAmount))}</strong></td></tr>
              ${if (!row.note.isNullOrBlank()) "<tr><th>${esc(t(StrKey.note))}</th><td>${esc(row.note)}</td></tr>" else ""}
            </table>
            <div class="sig">
              <div>${esc(t(StrKey.salesmen))}</div>
              <div>${esc(t(StrKey.retailers))}</div>
            </div>
        """.trimIndent()
        printHtml(context, "Firoza_Return_${row.id.take(8)}", wrapHtmlDocument(context, business, t(StrKey.returnCreditNote), body))
    }

    fun shareReturnCreditNotePdf(
        context: Context,
        lang: AppLang,
        business: BusinessInfo,
        row: SalesReturnHistoryRow
    ) {
        val t = { k: StrKey -> I18nDict.get(k, lang) }
        val resLabel = when (row.resolution) {
            "refund_stock" -> t(StrKey.refundToStock)
            "damaged_rma" -> t(StrKey.damagedRma)
            else -> t(StrKey.warrantyReplace)
        }
        val lines = mutableListOf(
            "${t(StrKey.date)}: ${Formatters.formatDateTime(row.createdAt)}",
            "${t(StrKey.retailers)}: ${row.retailerName}",
            "${t(StrKey.salesman)}: ${row.salesmanName}",
            "${t(StrKey.products)}: ${row.productName} x${row.qty}",
            "${t(StrKey.returnResolution)}: $resLabel",
            "${t(StrKey.returnAmountLabel)}: ${Formatters.money(row.refundAmount)}"
        )
        if (!row.imei.isNullOrBlank()) lines += "IMEI: ${row.imei}"
        if (!row.replacementImei.isNullOrBlank()) lines += "${t(StrKey.replacementImei)}: ${row.replacementImei}"
        if (!row.note.isNullOrBlank()) lines += "${t(StrKey.note)}: ${row.note}"
        val file = renderA4LinesToPdf(context, business, t(StrKey.returnCreditNote), lines, "Firoza_Return_${row.id.take(8)}.pdf")
        sharePdfFile(context, file, t(StrKey.returnCreditNote))
    }

    private fun renderA4LinesToPdf(
        context: Context,
        business: BusinessInfo,
        title: String,
        lines: List<String>,
        fileName: String
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName)

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val marginX = 40f
        var pageNum = 1

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }

        fun startPage(): Pair<PdfDocument.Page, Float> {
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum++).create()
            val page = doc.startPage(info)
            val c: Canvas = page.canvas
            var y = 46f
            c.drawText(business.name, marginX, y, brandPaint)
            y += 16f
            c.drawText("${business.address} • ${business.phone}", marginX, y, subPaint)
            y += 18f
            c.drawText(title, marginX, y, titlePaint)
            y += 18f
            return page to y
        }

        var (page, y) = startPage()
        for (rawLine in lines) {
            val wrapped = wrapLine(rawLine, 82)
            for (line in wrapped) {
                if (y > pageHeight - 48f) {
                    doc.finishPage(page)
                    val next = startPage()
                    page = next.first
                    y = next.second
                }
                page.canvas.drawText(line, marginX, y, bodyPaint)
                y += 15f
            }
        }
        doc.finishPage(page)

        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    private fun wrapLine(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val out = mutableListOf<String>()
        var idx = 0
        while (idx < text.length) {
            val end = (idx + maxChars).coerceAtMost(text.length)
            out.add(text.substring(idx, end))
            idx = end
        }
        return out
    }

    private fun sharePdfFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
