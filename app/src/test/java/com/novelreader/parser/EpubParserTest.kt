package com.novelreader.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class EpubParserTest {

    private val parser = EpubParser()

    private fun createEpub(
        container: String = defaultContainer(),
        opf: String = defaultOpf(),
        xhtml: String = defaultXhtml()
    ): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            zip.putNextEntry(ZipEntry("mimetype"))
            zip.write("application/epub+zip".toByteArray())
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("META-INF/container.xml"))
            zip.write(container.toByteArray())
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zip.write(opf.toByteArray())
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("OEBPS/chapter1.xhtml"))
            zip.write(xhtml.toByteArray())
            zip.closeEntry()
        }
        return bos.toByteArray()
    }

    private fun defaultContainer() = """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles>
    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
  </rootfiles>
</container>"""

    private fun defaultOpf() = """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="2.0" unique-identifier="id">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:title>测试书籍</dc:title>
    <dc:creator>作者甲</dc:creator>
  </metadata>
  <manifest>
    <item id="c1" href="chapter1.xhtml" media-type="application/xhtml+xml"/>
  </manifest>
  <spine>
    <itemref idref="c1"/>
  </spine>
</package>"""

    private fun defaultXhtml() = """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml">
  <head><title>第一章</title></head>
  <body>
    <h1>第一章 开始</h1>
    <p>这是第一段内容。</p>
    <p>这是第二段内容。</p>
  </body>
</html>"""

    @Test
    fun `parse extracts title and author`() = kotlinx.coroutines.test.runTest {
        val bytes = createEpub()
        val result = parser.parse(bytes, "test.epub")
        assertEquals("测试书籍", result.title)
        assertEquals("作者甲", result.author)
    }

    @Test
    fun `parse extracts paragraphs`() = kotlinx.coroutines.test.runTest {
        val bytes = createEpub()
        val result = parser.parse(bytes, "test.epub")
        assertTrue(result.chapters.isNotEmpty())
        assertEquals(2, result.chapters[0].paragraphs.size)
        assertEquals("这是第一段内容。", result.chapters[0].paragraphs[0])
    }

    @Test
    fun `parse builds toc`() = kotlinx.coroutines.test.runTest {
        val bytes = createEpub()
        val result = parser.parse(bytes, "test.epub")
        assertTrue(result.toc.isNotEmpty())
        assertEquals(result.chapters.size, result.toc.size)
    }

    @Test(expected = EpubParseException::class)
    fun `parse fails on corrupt epub`() = kotlinx.coroutines.test.runTest {
        parser.parse(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x01), "bad.epub")
    }
}
