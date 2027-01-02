package org.clairsante.app

import java.io.ByteArrayOutputStream
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.text.DateFormat
import java.util.Date

/** One paragraph of a report. */
data class Block(val text: String, val size: Float = 11f, val bold: Boolean = false)

/** A confirmed visit as a PDF on A4 pages. */
object Report {
    private const val WIDTH = 595
    private const val HEIGHT = 842
    private const val MARGIN = 48

    private fun folder(context: Context) = File(context.cacheDir, "reports")

    /** Reports hold patient details, so old ones do not stay on the phone. */
    fun clear(context: Context) {
        folder(context).deleteRecursively()
    }

    fun blocks(
        context: Context,
        record: PatientRecord,
        visit: SavedVisit,
        profiles: List<Profile>,
        language: String,
    ): List<Block> = buildList {
        add(Block(context.getString(R.string.report_title), 18f, true))
        add(Block(context.getString(R.string.report_demo), 9f))
        add(Block("${record.patient.name} · #${record.patient.id}", 13f, true))
        add(Block(record.patient.birthDate.ifBlank { context.getString(R.string.birth_unknown) }))
        add(Block(DateFormat.getDateTimeInstance().format(Date(visit.savedAt))))
        add(Block(context.getString(if (visit.recordingAgreed) R.string.agreed_noted else R.string.no_agreement)))
        if (visit.author.isNotBlank()) add(Block(context.getString(R.string.approved_by, visit.author)))
        if (Engines.SPEECH_ID in visit.engine) add(Block(context.getString(R.string.ai_mention), 9f))
        val sections = profiles.flatMap { it.sections }.associateBy { it.id }
        visit.note.groupBy { sections[it.section]?.name(language) ?: context.getString(R.string.unsorted) }
            .forEach { (title, lines) ->
                add(Block(title, 12f, true))
                lines.forEach { add(Block(it.text)) }
            }
        Kind.entries.forEach { kind ->
            val items = visit.items.filter { it.kind == kind }
            if (items.isNotEmpty()) {
                add(Block(context.getString(kind.title), 12f, true))
                items.forEach { add(Block(describe(context, it))) }
            }
        }
    }

    fun write(file: File, blocks: List<Block>) = file.writeBytes(bytes(blocks))

    fun bytes(blocks: List<Block>): ByteArray {
        val document = PdfDocument()
        var number = 1
        fun start() = document.startPage(PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, number++).create())
        var page = start()
        var y = MARGIN.toFloat()
        blocks.forEach { block ->
            val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
                textSize = block.size
                if (block.bold) typeface = Typeface.DEFAULT_BOLD
            }
            val layout = StaticLayout.Builder
                .obtain(block.text, 0, block.text.length, paint, WIDTH - 2 * MARGIN).build()
            // Line by line, so that a long paragraph can continue on the next page.
            for (line in 0 until layout.lineCount) {
                val top = layout.getLineTop(line)
                val height = layout.getLineBottom(line) - top
                if (y + height > HEIGHT - MARGIN) {
                    document.finishPage(page)
                    page = start()
                    y = MARGIN.toFloat()
                }
                val canvas: Canvas = page.canvas
                canvas.save()
                canvas.translate(MARGIN.toFloat(), y - top)
                canvas.clipRect(0, top, WIDTH - 2 * MARGIN, top + height)
                layout.draw(canvas)
                canvas.restore()
                y += height
            }
            y += 6f
        }
        document.finishPage(page)
        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    fun share(context: Context, data: ByteArray) {
        clear(context)
        // No patient name in the file name.
        val file = File(folder(context).apply { mkdirs() }, "visit-report-${System.currentTimeMillis()}.pdf")
        file.writeBytes(data)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.reports", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        context.startActivity(Intent.createChooser(send, context.getString(R.string.share_pdf)))
    }
}
