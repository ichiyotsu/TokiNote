package com.tokinote.app.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

internal enum class NoteDocumentType(val mime: String, val extension: String) {
    Pdf("application/pdf", "pdf"),
    Docx("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx"),
    Doc("application/msword", "doc");

    companion object {
        fun identify(name: String, mime: String?): NoteDocumentType? =
            entries.firstOrNull { name.substringAfterLast('.', "").equals(it.extension, ignoreCase = true) }
                ?: entries.firstOrNull { mime?.substringBefore(';')?.trim().equals(it.mime, ignoreCase = true) }
    }
}

internal fun InputStream.copyLimitedTo(output: OutputStream, limit: Long): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var size = 0L
    while (true) {
        val read = read(buffer)
        if (read < 0) return size
        if (size + read > limit) throw IOException("Document exceeds import limit")
        output.write(buffer, 0, read)
        size += read
    }
}

internal fun JournalFile.localDocument(filesDir: File): File? = runCatching {
    val directory = File(filesDir, "files").canonicalFile
    File(path).canonicalFile.takeIf { it.parentFile == directory && it.isFile }
}.getOrNull()

internal fun File.hasDocumentHeader(type: NoteDocumentType): Boolean = inputStream().use { input ->
    val buffer = ByteArray(if (type == NoteDocumentType.Pdf) 1024 else 8)
    var size = 0
    while (size < buffer.size) {
        val count = input.read(buffer, size, buffer.size - size)
        if (count < 0) break
        size += count
    }
    val header = buffer.copyOf(size)
    when (type) {
        NoteDocumentType.Pdf -> header.toString(Charsets.ISO_8859_1).contains("%PDF-")
        NoteDocumentType.Docx -> header.take(4) == listOf<Byte>(0x50, 0x4b, 0x03, 0x04)
        NoteDocumentType.Doc -> header.contentEquals(byteArrayOf(
            0xd0.toByte(), 0xcf.toByte(), 0x11, 0xe0.toByte(), 0xa1.toByte(), 0xb1.toByte(),
            0x1a, 0xe1.toByte(),
        ))
    }
}
