package com.tokinote.app.ui.notes

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.tokinote.app.R
import com.tokinote.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
internal fun NoteDocumentRow(document: JournalFile, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.Description, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(document.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(formatFileSize(document.size), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private sealed interface Preview {
    data object Loading : Preview
    data object Unavailable : Preview
    data object ExternalOnly : Preview
    data class Word(val paragraphs: List<String>) : Preview
    data class Pdf(val bitmap: Bitmap, val pageCount: Int) : Preview
}

@Composable
internal fun NoteDocumentViewer(document: JournalFile, onClose: () -> Unit) {
    val context = LocalContext.current
    val type = NoteDocumentType.identify(document.name, document.mime)
    var page by rememberSaveable(document.path) { mutableIntStateOf(0) }
    var pageCount by remember(document.path) { mutableIntStateOf(0) }
    var preview by remember(document.path) { mutableStateOf<Preview>(Preview.Loading) }
    LaunchedEffect(document, page) {
        preview = Preview.Loading
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val file = document.localDocument(context.filesDir) ?: return@runCatching Preview.Unavailable
                when (type) {
                    NoteDocumentType.Pdf -> renderPage(file, page)
                    NoteDocumentType.Docx -> DocxCodec.read(file)?.let { Preview.Word(it.lines()) } ?: Preview.Unavailable
                    NoteDocumentType.Doc -> Preview.ExternalOnly
                    null -> Preview.Unavailable
                }
            }.getOrDefault(Preview.Unavailable)
        }
        if (result is Preview.Pdf) pageCount = result.pageCount
        preview = result
    }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, stringResource(R.string.action_close))
                    }
                    Text(
                        document.name,
                        Modifier.weight(1f).padding(horizontal = 4.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = { openExternally(context, document, type) }) {
                        Text(stringResource(R.string.document_open_external))
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when (val content = preview) {
                        Preview.Loading -> CircularProgressIndicator()
                        Preview.Unavailable -> Text(
                            stringResource(R.string.document_cannot_preview), Modifier.padding(24.dp),
                        )
                        Preview.ExternalOnly -> Text(
                            stringResource(R.string.document_doc_external_only), Modifier.padding(24.dp),
                        )
                        is Preview.Word -> Column(Modifier.fillMaxSize()) {
                            Text(
                                stringResource(R.string.document_docx_text_preview),
                                Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (content.paragraphs.all(String::isBlank)) {
                                Text(stringResource(R.string.document_docx_no_text), Modifier.padding(24.dp))
                            } else {
                                LazyColumn(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
                                    items(content.paragraphs) {
                                        Text(it.ifEmpty { " " }, Modifier.padding(bottom = 8.dp))
                                    }
                                }
                            }
                        }
                        is Preview.Pdf -> Image(
                            bitmap = content.bitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.document_page_number, page + 1, content.pageCount),
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
                if (pageCount > 0) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { page-- }, enabled = page > 0 && preview !is Preview.Loading) {
                            Text(stringResource(R.string.document_previous_page))
                        }
                        Text(stringResource(R.string.document_page_number, page + 1, pageCount))
                        TextButton(onClick = { page++ }, enabled = page + 1 < pageCount && preview !is Preview.Loading) {
                            Text(stringResource(R.string.document_next_page))
                        }
                    }
                }
            }
        }
    }
}

private fun renderPage(file: File, requestedPage: Int): Preview {
    val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    val renderer = try {
        PdfRenderer(descriptor)
    } catch (failure: Exception) {
        descriptor.close()
        throw failure
    }
    renderer.use { pdf ->
        if (requestedPage !in 0 until pdf.pageCount) return Preview.Unavailable
        pdf.openPage(requestedPage).use { page ->
            val scale = minOf(2f, 2000f / maxOf(page.width, page.height, 1))
            val image = Bitmap.createBitmap(
                (page.width * scale).roundToInt().coerceAtLeast(1),
                (page.height * scale).roundToInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            image.eraseColor(Color.WHITE)
            page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return Preview.Pdf(image, pdf.pageCount)
        }
    }
}

private fun openExternally(context: Context, document: JournalFile, type: NoteDocumentType?) {
    val file = document.localDocument(context.filesDir)
    if (file == null) {
        Toast.makeText(context, R.string.document_cannot_preview, Toast.LENGTH_SHORT).show()
        return
    }
    val opened = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, type?.mime ?: "application/octet-stream")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri(document.name, uri)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }.isSuccess
    if (!opened) Toast.makeText(context, R.string.document_no_external, Toast.LENGTH_SHORT).show()
}
