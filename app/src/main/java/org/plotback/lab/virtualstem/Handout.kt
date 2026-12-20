package org.plotback.lab.virtualstem

import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.graphics.withTranslation
import java.io.OutputStream
import kotlinx.coroutines.*
import org.plotback.lab.*
import org.plotback.lab.R

internal data class Handout(val topic: Int, val figure: Figure, val lines: List<String>) {
    fun plain() = (listOf(figure.title) + lines).joinToString("\n\n")

    fun print(out: OutputStream) {
        val pdf = PdfDocument()
        var active: PdfDocument.Page? = null
        try {
            render { n ->
                active?.let { pdf.finishPage(it) }
                pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, n).create())
                    .also { active = it }
                    .canvas
            }
            active?.let { pdf.finishPage(it) }
            active = null
            pdf.writeTo(out)
        } finally {
            active?.let { pdf.finishPage(it) }
            pdf.close()
        }
    }

    // The same pagination is used for platform PDF output and native bitmap probes.
    fun render(page: (Int) -> android.graphics.Canvas) {
        var num = 1
        var sheet = page(num++)
        var y = 36
        fun paragraph(text: String, size: Float = 19f) {
            val paint =
                TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = size
                    color = Color.BLACK
                }
            val block =
                StaticLayout.Builder.obtain(text, 0, text.length, paint, 515)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(3f, 1f)
                    .build()
            require(block.height <= 750)
            if (y + block.height > 803) {
                sheet = page(num++)
                y = 36
            }
            sheet.withTranslation(40f, y.toFloat()) { block.draw(this) }
            y += block.height + 13
        }
        paragraph("PlotBack Lab   /   " + figure.title, 26f)
        sheet.withTranslation(40f, y.toFloat()) {
            scale(1.6f, 1.6f)
            Ink(this, Color.BLACK, Color.BLACK, Color.BLACK, Color.WHITE)
                .drawFigure(topic, figure, -1)
        }
        y += 310
        for (text in lines) paragraph(text)
    }
}

internal fun Studio.handout(index: Int): Handout {
    val fig = atlas()[index]
    val text = mutableListOf(fig.overview)
    fig.regions.forEachIndexed { i, r ->
        val related = fig.adjacent(i).map { it + 1 }
        text.add(
            listOfNotNull(
                    "${i+1}. " + r.label + " · " + position(r) + ". " + r.detail,
                    r.parent?.let { s(R.string.vstem_inside) + " " + (it + 1) },
                    if (related.isNotEmpty())
                        s(R.string.vstem_connected) + " " + related.joinToString()
                    else null,
                )
                .joinToString("  ")
        )
    }
    if (fig.process.isNotEmpty())
        text.add(
            s(R.string.vstem_follow_process) +
                "   " +
                fig.process.joinToString(" → ") { (it + 1).toString() }
        )
    text.add(fig.question)
    text.add(
        s(R.string.vstem_my_answer_and_evidence) +
            "\n\n__________________________________\n\n__________________________________"
    )
    text.add(s(R.string.vstem_teacher_preparation_ordinary_printing_is_flat_add_rais))
    text.add(fig.source)
    return Handout(index, fig, text)
}

@Composable
internal fun Studio.ExportButton(
    label: String,
    mime: String,
    file: String,
    enabled: Boolean = true,
    output: (OutputStream) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val launch =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) { uri ->
            if (uri != null)
                scope.launch {
                    busy = true
                    try {
                        withContext(Dispatchers.IO) {
                            requireNotNull(context.contentResolver.openOutputStream(uri, "wt"))
                                .use(output)
                        }
                        message = s(R.string.vstem_document_saved)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        message = s(R.string.vstem_could_not_write_choose_another_folder)
                    } finally {
                        busy = false
                    }
                }
        }
    Action(label, false, enabled && !busy) {
        try {
            launch.launch(file)
        } catch (_: android.content.ActivityNotFoundException) {
            message = s(R.string.vstem_document_picker_unavailable_use_the_on_screen_text)
        }
    }
}

@Composable
internal fun Studio.PrintOptions() {
    val sheet = remember(id) { handout(id) }
    Label(s(R.string.vstem_classroom_materials))
    Body(s(R.string.vstem_print_is_flat_the_preparation_guide_explains_how_to_ad))
    ExportButton(s(R.string.vstem_large_print_pdf), "application/pdf", "PlotBack-$id.pdf") {
        sheet.print(it)
    }
    ExportButton(s(R.string.vstem_text_alternative), "text/plain", "PlotBack-$id.txt") {
        it.write(sheet.plain().toByteArray())
    }
}
