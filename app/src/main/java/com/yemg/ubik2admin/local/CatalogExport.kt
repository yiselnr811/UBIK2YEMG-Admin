package com.yemg.ubik2admin.local

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 100 % sin Internet. Excluye desactivados y agotados. */
object CatalogExport {
    fun price(v: Double, cur: String) =
        (if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(Locale.US, v)) + " $cur"

    fun today(): String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

    fun grouped(all: List<LProduct>): List<Pair<String, List<LProduct>>> =
        all.filter { it.visible }
            .groupBy { it.category?.uppercase() ?: "SIN CATEGORÍA" }
            .toSortedMap().map { (k, v) -> k to v.sortedBy { it.name.lowercase() } }

    fun text(business: String, currency: String, all: List<LProduct>, date: String = today()): String = buildString {
        appendLine("CATÁLOGO — ${business.uppercase()}"); appendLine()
        val g = grouped(all)
        if (g.isEmpty()) { appendLine("(Sin productos disponibles)"); appendLine() }
        g.forEach { (cat, items) ->
            appendLine(cat); appendLine()
            items.forEach { appendLine("${it.name} — ${price(it.price, currency)} — Existencia: ${it.stock}") }
            appendLine()
        }
        append("Actualizado: $date")
    }

    fun pdf(ctx: Context, business: String, currency: String, all: List<LProduct>, hasPending: Boolean): File {
        val dir = File(ctx.cacheDir, "catalogs").apply { mkdirs() }
        val file = File(dir, "catalogo.pdf")
        val doc = PdfDocument()
        val w = 595; val h = 842; val m = 40f
        val title = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD }
        val head = Paint().apply { textSize = 14f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF1B5E20.toInt() }
        val body = Paint().apply { textSize = 11f }
        val small = Paint().apply { textSize = 9f; color = 0xFF666666.toInt() }
        var no = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, no).create())
        var c = page.canvas; var y = m + 20
        fun next() {
            doc.finishPage(page); no++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, no).create()); c = page.canvas; y = m + 10
        }
        c.drawText("Catálogo — $business", m, y, title); y += 20
        c.drawText("Generado: ${today()}", m, y, small); y += 12
        c.drawText(if (hasPending) "Contiene cambios locales pendientes de sincronizar" else "Sin cambios pendientes", m, y, small)
        y += 24
        grouped(all).forEach { (cat, items) ->
            if (y > h - 90) next()
            c.drawText(cat, m, y, head); y += 18
            items.forEach { p ->
                val lines = wrap(p.name, body, 320f)
                if (y + lines.size * 14 > h - m) next()
                lines.forEachIndexed { i, l -> c.drawText(l, m, y + i * 14, body) }
                c.drawText(price(p.price, currency), 380f, y, body)
                c.drawText("Existencia: ${p.stock}", 470f, y, body)
                y += lines.size * 14 + 4
            }
            y += 10
        }
        doc.finishPage(page)
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun wrap(t: String, p: Paint, maxW: Float): List<String> {
        val out = mutableListOf<String>(); var s = t
        while (s.isNotEmpty()) {
            val n = p.breakText(s, true, maxW, null).coerceAtLeast(1)
            out += s.take(n).trim(); s = s.drop(n)
        }
        return out.ifEmpty { listOf("") }
    }

    /** Menú nativo de Android: el usuario elige destinatario. Nada se envía automáticamente. */
    fun shareText(ctx: Context, text: String) = ctx.startActivity(
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) },
            "Compartir catálogo"
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun sharePdf(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        ctx.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }, "Compartir catálogo PDF"
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
