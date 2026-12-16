package com.tokinote.app.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** 极简 DOCX 读写：只处理正文段落，足够整篇笔记的导入/导出。 */
object DocxCodec {

    fun read(file: File): String? = runCatching {
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("word/document.xml") ?: return null
            val xml = ByteArrayOutputStream()
            zip.getInputStream(entry).use { input -> input.copyLimitedTo(xml, 2L * 1024 * 1024) }
            parseDocumentXml(xml.toByteArray())
        }
    }.getOrNull()

    fun write(notes: List<Note>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Default Extension="xml" ContentType="application/xml"/>
                <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                </Types>""".trimIndent().toByteArray(),
            )
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                </Relationships>""".trimIndent().toByteArray(),
            )
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml(notes).toByteArray())
            zip.closeEntry()
        }
        return output.toByteArray()
    }

    private fun documentXml(notes: List<Note>): String {
        val body = buildString {
            notes.forEach { note ->
                append("<w:p><w:r><w:rPr><w:b/></w:rPr><w:t xml:space=\"preserve\">")
                append(escape(note.title.ifBlank { note.journalDate.toString() }))
                append("</w:t></w:r></w:p>")
                note.body.lines().forEach { line ->
                    append("<w:p><w:r><w:t xml:space=\"preserve\">")
                    append(escape(line))
                    append("</w:t></w:r></w:p>")
                }
                append("<w:p/>")
            }
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
            <w:body>$body<w:sectPr/></w:body></w:document>""".trimIndent()
    }

    private fun parseDocumentXml(xml: ByteArray): String {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            setInput(xml.inputStream(), null)
        }
        val wordNamespaces = setOf(
            "http://schemas.openxmlformats.org/wordprocessingml/2006/main",
            "http://purl.oclc.org/ooxml/wordprocessingml/main",
        )
        var bodyDepth = 0
        var foundBody = false
        val text = StringBuilder()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.namespace in wordNamespaces) {
                if (parser.eventType == XmlPullParser.START_TAG) when (parser.name) {
                    "body" -> { bodyDepth = parser.depth; foundBody = true }
                    "t" -> if (bodyDepth > 0) text.append(parser.nextText()) else Unit
                    "tab" -> if (bodyDepth > 0) text.append('\t') else Unit
                    "br", "cr" -> if (bodyDepth > 0) text.append('\n') else Unit
                }
                if (parser.eventType == XmlPullParser.END_TAG && bodyDepth > 0) when (parser.name) {
                    "p" -> text.append('\n')
                    "body" -> if (parser.depth == bodyDepth) bodyDepth = 0 else Unit
                }
            }
            if (text.length > 200_000) throw IOException("Document exceeds text preview limit")
            parser.next()
        }
        if (!foundBody) throw IOException("Word document has no body")
        return text.toString().trim()
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

}
