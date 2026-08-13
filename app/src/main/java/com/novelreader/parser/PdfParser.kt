package com.novelreader.parser

import com.novelreader.data.BookFormat

object PdfParser : ReaderParser {

    override fun supports(format: BookFormat): Boolean = format == BookFormat.PDF

    override suspend fun parse(content: ByteArray, fileName: String): ParsedBook {
        throw UnsupportedOperationException(
            "PDF 解析通过 PdfRenderer 在 UI 层按页渲染，不在此处解析全文"
        )
    }

    fun getPageCount(content: ByteArray): Int {
        return try {
            val tempFile = java.io.File.createTempFile("pdf", ".pdf")
            try {
                tempFile.writeBytes(content)
                android.os.ParcelFileDescriptor.open(tempFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                    .use { pfd ->
                        android.graphics.pdf.PdfRenderer(pfd).use { renderer ->
                            renderer.pageCount
                        }
                    }
            } finally {
                tempFile.delete()
            }
        } catch (e: Exception) {
            throw PdfParseException("PDF 文件打开失败: ${e.message}")
        }
    }
}

class PdfParseException(message: String) : Exception(message)
