package com.novelreader.parser

import com.novelreader.data.BookFormat
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class TxtParser : ReaderParser {

    override fun supports(format: BookFormat): Boolean = format == BookFormat.TXT

    override suspend fun parse(content: ByteArray, fileName: String): ParsedBook {
        val text = decodeText(content)
        val lines = text.split("\r\n", "\n")
        val chapters = buildChapters(lines)
        val toc = chapters.map { TocEntry(it.title, it.index, 0) }
        return ParsedBook(
            title = fileName.removeSuffix(".txt"),
            chapters = chapters,
            toc = toc,
            format = BookFormat.TXT
        )
    }

    private fun decodeText(bytes: ByteArray): String {
        detectEncoding(bytes).let { charset ->
            return try {
                charset.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
            } catch (e: Exception) {
                String(bytes, Charsets.ISO_8859_1)
            }
        }
    }

    internal fun detectEncoding(bytes: ByteArray): Charset {
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (bytes.size >= 3 && b0 == 0xEF && b1 == 0xBB && (bytes[2].toInt() and 0xFF) == 0xBF) return StandardCharsets.UTF_8
            if (b0 == 0xFF && b1 == 0xFE) return Charset.forName("UTF-16LE")
            if (b0 == 0xFE && b1 == 0xFF) return Charset.forName("UTF-16BE")
        }
        return if (isValidUtf8(bytes)) StandardCharsets.UTF_8 else Charset.forName("GBK")
    }

    private fun isValidUtf8(bytes: ByteArray): Boolean {
        var i = 0
        val len = bytes.size
        while (i < len) {
            val b0 = bytes[i].toInt() and 0xFF
            when {
                b0 < 0x80 -> i++
                b0 in 0xC2..0xDF -> {
                    if (i + 1 >= len || !isContinuation(bytes[i + 1])) return false
                    i += 2
                }
                b0 == 0xE0 -> {
                    if (i + 2 >= len) return false
                    val b1 = bytes[i + 1].toInt() and 0xFF
                    if (b1 !in 0xA0..0xBF || !isContinuation(bytes[i + 2])) return false
                    i += 3
                }
                b0 in 0xE1..0xEC -> {
                    if (i + 2 >= len) return false
                    if (!isContinuation(bytes[i + 1]) || !isContinuation(bytes[i + 2])) return false
                    i += 3
                }
                b0 == 0xED -> {
                    if (i + 2 >= len) return false
                    val b1 = bytes[i + 1].toInt() and 0xFF
                    if (b1 !in 0x80..0x9F || !isContinuation(bytes[i + 2])) return false
                    i += 3
                }
                b0 in 0xEE..0xEF -> {
                    if (i + 2 >= len) return false
                    if (!isContinuation(bytes[i + 1]) || !isContinuation(bytes[i + 2])) return false
                    i += 3
                }
                b0 in 0xF0..0xF4 -> {
                    if (i + 3 >= len) return false
                    val b1 = bytes[i + 1].toInt() and 0xFF
                    val validB1 = if (b0 == 0xF0) b1 in 0x90..0xBF
                    else if (b0 == 0xF4) b1 in 0x80..0x8F
                    else b1 in 0x80..0xBF
                    if (!validB1 || !isContinuation(bytes[i + 2]) || !isContinuation(bytes[i + 3])) return false
                    i += 4
                }
                else -> return false
            }
        }
        return true
    }

    private fun isContinuation(b: Byte): Boolean =
        (b.toInt() and 0xFF) in 0x80..0xBF

    internal fun buildChapters(lines: List<String>): List<Chapter> {
        val chapters = mutableListOf<Chapter>()
        var currentTitle = "正文"
        var currentParagraphs = mutableListOf<String>()
        var chapterIndex = 0

        fun flushChapter() {
            if (currentParagraphs.isNotEmpty()) {
                chapters.add(Chapter(chapterIndex, currentTitle, currentParagraphs))
                chapterIndex++
                currentParagraphs = mutableListOf()
            }
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (isChapterTitle(trimmed)) {
                flushChapter()
                currentTitle = trimmed
            } else {
                currentParagraphs.add(trimmed)
            }
        }
        flushChapter()
        if (chapters.isEmpty()) {
            chapters.add(Chapter(0, "正文", mutableListOf()))
        }
        return chapters
    }

    internal fun isChapterTitle(line: String): Boolean {
        if (line.length > 50) return false
        val trimmed = line.trim()
        // 第X章/节/回/卷/部/集/篇/话/幕/场 + 后续标题内容
        val cnPattern = Regex("^第\\s*[0-9零一二三四五六七八九十百千万两]+\\s*[章节回卷部集篇话幕场].*")
        // Chapter/Part/Section/Volume/Act X + 后续内容
        val enPattern = Regex("^\\s*(Chapter|Part|Section|Volume|Act)\\s*[0-9IVXLCDM]+.*")
        // 卷之X / 卷X / 上卷 / 中卷 / 下卷 / 第一卷 / 十二卷
        val volPattern = Regex("^(第\\s*[0-9零一二三四五六七八九十百千万两]+\\s*卷|[上中下前后]卷|卷\\s*[之]?\\s*[0-9零一二三四五六七八九十百千万]+|[零壹贰叁肆伍陆柒捌玖一二三四五六七八九十百千两]+卷).*")
        // 中文数字标题：一、二、三、... / （一）（二）/ 一. / 壹贰叁
        val cnNumTitle = Regex("^[（(]?[零壹贰叁肆伍陆柒捌玖一二三四五六七八九十百千]+[)）]?[、．.\\s].*")
        // 楔子/序章/序言/引子/序幕/尾声/后记/番外(篇)/终章/大结局/结语
        val specialPattern = Regex("^(楔子|序章|序言|引子|序幕|尾声|后记|番外篇?|终章|大结局|结语).*")
        return cnPattern.matches(trimmed) ||
            enPattern.matches(trimmed) ||
            volPattern.matches(trimmed) ||
            cnNumTitle.matches(trimmed) ||
            specialPattern.matches(trimmed)
    }
}
