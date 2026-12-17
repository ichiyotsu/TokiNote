package com.tokinote.app.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NoteDocumentsTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun identifiesWordAndPdfWhenProvidersSupplyGenericMime() {
        assertEquals(NoteDocumentType.Pdf, NoteDocumentType.identify("lecture.PDF", "application/octet-stream"))
        assertEquals(NoteDocumentType.Docx, NoteDocumentType.identify("lecture.docx", null))
        assertEquals(NoteDocumentType.Doc, NoteDocumentType.identify("lecture.doc", null))
        assertEquals(NoteDocumentType.Pdf, NoteDocumentType.identify("noExtension", "application/pdf"))
        assertNull(NoteDocumentType.identify("report.txt", "text/plain"))
    }

    @Test fun validatesFileSignaturesRatherThanTrustingExtension() {
        val file = temp.newFile("test.pdf")
        file.writeText("%PDF-1.4\n")
        assertTrue(file.hasDocumentHeader(NoteDocumentType.Pdf))
        assertFalse(file.hasDocumentHeader(NoteDocumentType.Docx))
        file.writeText("not a document")
        assertFalse(file.hasDocumentHeader(NoteDocumentType.Pdf))
        file.writeBytes(byteArrayOf(0x50, 0x4b, 3, 4))
        assertTrue(file.hasDocumentHeader(NoteDocumentType.Docx))
    }

    @Test fun copyRejectsOversizedInputBeforeWritingBeyondLimit() {
        val data = ByteArray(12_000)
        val output = ByteArrayOutputStream()
        assertThrows(IOException::class.java) { data.inputStream().copyLimitedTo(output, 9_000) }
        assertTrue(output.size() <= 9_000)
        assertEquals(12_000L, data.inputStream().copyLimitedTo(ByteArrayOutputStream(), 12_000))
    }

    @Test fun isolatedTestBuildDoesNotQueryTheStableFeed() {
        assertNull(UpdateChecker.latest(UpdateChecker.Track.Unsupported))
    }

    @Test fun restoredAttachmentCannotOpenFilesOutsideDocumentDirectory() {
        val documentDirectory = temp.newFolder("files")
        val allowed = File(documentDirectory, "test.pdf").apply { writeText("%PDF-1.4") }
        val blocked = temp.newFile("other.pdf")
        val attachment = JournalFile("test.pdf", allowed.path, "application/pdf", 8L)
        assertEquals(allowed.canonicalFile, attachment.localDocument(temp.root))
        assertNull(attachment.copy(path = File(documentDirectory, "../other.pdf").path).localDocument(temp.root))
        assertNull(attachment.copy(path = blocked.path).localDocument(temp.root))
    }
}
