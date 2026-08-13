package com.novelreader.parser

import com.novelreader.data.BookFormat

object ParserRegistry {

    private val parsers: List<ReaderParser> = listOf(
        TxtParser(),
        EpubParser()
    )

    suspend fun parse(format: BookFormat, content: ByteArray, fileName: String): ParsedBook {
        val parser = parsers.firstOrNull { it.supports(format) }
            ?: throw IllegalArgumentException("不支持的格式: $format")
        return when (format) {
            BookFormat.PDF -> throw IllegalArgumentException("PDF 请使用 PdfRenderer")
            else -> parser.parse(content, fileName)
        }
    }
}
