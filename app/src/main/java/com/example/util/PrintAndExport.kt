package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.File
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.R
import com.example.domain.BusinessInfo
import com.example.domain.OverdueRetailer
import com.example.domain.ProductStockRow
import com.example.domain.ReceiptItemLine
import com.example.domain.RetailerLedgerEntry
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
        paid: Double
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
              <tr><td>${esc(t(StrKey.total))}</td><td class="num"><strong>${esc(Formatters.money(total))}</strong></td></tr>
              <tr><td>${esc(t(StrKey.paid))}</td><td class="num">${esc(Formatters.money(paid))}</td></tr>
              <tr><td>${esc(t(StrKey.due))}</td><td class="num"><strong>${esc(Formatters.money(total - paid))}</strong></td></tr>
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
            val kind = if (e.entryType == "sale") t(StrKey.sales) else t(StrKey.collectPayment)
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
            val kind = if (e.entryType == "receipt") {
                "${e.productName ?: t(StrKey.receiveStock)} (x${e.quantity ?: 0})"
            } else t(StrKey.paySupplier)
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
        // Clean previous temporary backup exports to keep cache tidy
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
}
