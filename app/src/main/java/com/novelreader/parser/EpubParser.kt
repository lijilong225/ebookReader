package com.novelreader.parser

import android.net.Uri
import com.novelreader.data.BookFormat
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.ByteArrayInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

class EpubParser : ReaderParser {

    override fun supports(format: BookFormat): Boolean = format == BookFormat.EPUB

    override suspend fun parse(content: ByteArray, fileName: String): ParsedBook {
        return try {
            val tempFile = java.io.File.createTempFile("epub", ".epub")
            try {
                tempFile.writeBytes(content)
                ZipFile(tempFile).use { zip ->
                    parseZip(zip, fileName)
                }
            } finally {
                tempFile.delete()
            }
        } catch (e: Exception) {
            throw EpubParseException("EPUB 文件解析失败: ${e.message}")
        }
    }

    private fun parseZip(zip: ZipFile, fileName: String): ParsedBook {
        val containerEntry = zip.getEntry("META-INF/container.xml")
            ?: throw EpubParseException("缺少 container.xml")
        val containerDoc = parseXml(zip.getInputStream(containerEntry).readBytes())
        val rootfilePath = containerDoc.selectFirst("rootfile")?.attr("full-path")
            ?: throw EpubParseException("无法定位 OPF 文件")

        val opfEntry = zip.getEntry(rootfilePath)
            ?: throw EpubParseException("OPF 文件不存在")
        val opfDoc = parseXml(zip.getInputStream(opfEntry).readBytes())
        val baseDir = rootfilePath.substringBeforeLast('/', "")

        val title = findMetadataText(opfDoc, "title")
            ?: fileName.removeSuffix(".epub")
        val author = findMetadataText(opfDoc, "creator")
        val coverPath = resolveCoverPath(opfDoc, baseDir)

        val manifest = mutableMapOf<String, String>()
        for (item in opfDoc.select("manifest > item")) {
            val id = item.attr("id")
            val href = item.attr("href")
            manifest[id] = resolvePath(baseDir, href)
        }

        val spineIds = mutableListOf<String>()
        for (itemref in opfDoc.select("spine > itemref")) {
            spineIds.add(itemref.attr("idref"))
        }

        val chapters = mutableListOf<Chapter>()
        val toc = mutableListOf<TocEntry>()
        var chapterIndex = 0

        for (spineId in spineIds) {
            val href = manifest[spineId] ?: continue
            val entry = zip.getEntry(href) ?: continue
            val htmlDoc = Jsoup.parse(zip.getInputStream(entry), "UTF-8", "")
            val paragraphs = extractParagraphs(htmlDoc)
            val titleText = htmlDoc.selectFirst("h1, h2, h3, title")?.text()
                ?: "第 ${chapterIndex + 1} 章"
            if (paragraphs.isNotEmpty()) {
                chapters.add(Chapter(chapterIndex, titleText, paragraphs))
                toc.add(TocEntry(titleText, chapterIndex, 0))
                chapterIndex++
            }
        }

        if (chapters.isEmpty()) throw EpubParseException("EPUB 中无可读内容")

        val coverBytes = coverPath?.let { path ->
            zip.getEntry(path)?.let { zip.getInputStream(it).readBytes() }
        }

        return ParsedBook(
            title = title,
            author = author,
            coverBytes = coverBytes,
            chapters = chapters,
            toc = toc,
            format = BookFormat.EPUB
        )
    }

    private fun findMetadataText(opfDoc: Document, tagName: String): String? {
        val metadata = opfDoc.selectFirst("metadata") ?: return null
        for (child in metadata.children()) {
            val tag = child.tagName()
            if (tag == tagName || tag.endsWith(":$tagName")) {
                val text = child.text()
                if (text.isNotBlank()) return text
            }
        }
        return null
    }

    private fun resolveCoverPath(opfDoc: Document, baseDir: String): String? {
        val meta = opfDoc.selectFirst("metadata > meta[name='cover']")?.attr("content")
        if (meta != null) {
            val href = opfDoc.selectFirst("manifest > item[id='$meta']")?.attr("href")
            if (href != null) return resolvePath(baseDir, href)
        }
        opfDoc.select("manifest > item[media-type^='image/']").firstOrNull()?.let { item ->
            val id = item.attr("id")
            val lower = id.lowercase()
            if ("cover" in lower) return resolvePath(baseDir, item.attr("href"))
        }
        return null
    }

    private fun resolvePath(baseDir: String, href: String): String {
        if (href.startsWith("/")) return href.removePrefix("/")
        return if (baseDir.isEmpty()) href else "$baseDir/$href"
    }

    private fun extractParagraphs(doc: Document): List<String> {
        val paragraphs = mutableListOf<String>()
        for (element in doc.select("p, div, li, blockquote")) {
            if (element.tagName() == "div" && element.select("p, div, li, blockquote").isNotEmpty()) continue
            val text = element.wholeText().trim()
            if (text.isNotEmpty() && text.isNotBlank()) {
                paragraphs.add(text)
            }
        }
        return paragraphs
    }

    private fun parseXml(bytes: ByteArray): Document =
        Jsoup.parse(ByteArrayInputStream(bytes), "UTF-8", "", org.jsoup.parser.Parser.xmlParser())
}

class EpubParseException(message: String) : Exception(message)
