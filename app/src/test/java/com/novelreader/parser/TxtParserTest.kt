package com.novelreader.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class TxtParserTest {

    private val parser = TxtParser()

    @Test
    fun `detectEncoding returns UTF-8 for UTF-8 BOM`() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "你好世界".toByteArray(Charsets.UTF_8)
        assertEquals(Charset.forName("UTF-8"), parser.detectEncoding(bytes))
    }

    @Test
    fun `detectEncoding returns UTF-16LE for BOM`() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
        assertEquals(Charset.forName("UTF-16LE"), parser.detectEncoding(bytes))
    }

    @Test
    fun `detectEncoding returns UTF-8 for valid utf8 without BOM`() {
        val bytes = "这是一个测试".toByteArray(Charsets.UTF_8)
        assertEquals(Charset.forName("UTF-8"), parser.detectEncoding(bytes))
    }

    @Test
    fun `detectEncoding returns GBK for gbk bytes`() {
        val gbk = "中文测试内容".toByteArray(Charset.forName("GBK"))
        assertEquals(Charset.forName("GBK"), parser.detectEncoding(gbk))
    }

    @Test
    fun `isChapterTitle matches chinese chapter pattern`() {
        assertTrue(parser.isChapterTitle("第一章 风起云涌"))
        assertTrue(parser.isChapterTitle("第二十三章 决战"))
        assertTrue(parser.isChapterTitle("第100章 结局"))
    }

    @Test
    fun `isChapterTitle matches english chapter pattern`() {
        assertTrue(parser.isChapterTitle("Chapter 5: The Journey"))
    }

    @Test
    fun `isChapterTitle does not match normal paragraph`() {
        assertTrue(!parser.isChapterTitle("夜色降临，四周一片寂静。"))
    }

    @Test
    fun `isChapterTitle matches chinese numeral title`() {
        assertTrue(parser.isChapterTitle("第一章 风起云涌"))
        assertTrue(parser.isChapterTitle("第三十回 大战"))
        assertTrue(parser.isChapterTitle("十二卷 归途"))
    }

    @Test
    fun `isChapterTitle matches prologue and epilogue`() {
        assertTrue(parser.isChapterTitle("楔子"))
        assertTrue(parser.isChapterTitle("序章"))
        assertTrue(parser.isChapterTitle("尾声"))
        assertTrue(parser.isChapterTitle("番外篇"))
        assertTrue(parser.isChapterTitle("大结局"))
    }

    @Test
    fun `isChapterTitle matches english section patterns`() {
        assertTrue(parser.isChapterTitle("Chapter 5: The Journey"))
        assertTrue(parser.isChapterTitle("Chapter XII"))
        assertTrue(parser.isChapterTitle("Part 3 - The Return"))
        assertTrue(parser.isChapterTitle("Act 2"))
    }

    @Test
    fun `isChapterTitle matches volume patterns`() {
        assertTrue(parser.isChapterTitle("第一卷 风起"))
        assertTrue(parser.isChapterTitle("上卷"))
        assertTrue(parser.isChapterTitle("中卷"))
        assertTrue(parser.isChapterTitle("下卷"))
    }

    @Test
    fun `isChapterTitle does not match false positives`() {
        assertTrue(!parser.isChapterTitle("一只猫跑过去"))
        assertTrue(!parser.isChapterTitle("第二年春天"))
        assertTrue(!parser.isChapterTitle("某一天 我们见面"))
    }

    @Test
    fun `buildChapters splits by chapter titles`() {
        val lines = listOf(
            "第一章 开始",
            "这是第一段内容。",
            "",
            "这是第二段内容。",
            "第二章 发展",
            "这是第二章的内容。"
        )
        val chapters = parser.buildChapters(lines)
        assertEquals(2, chapters.size)
        assertEquals("第一章 开始", chapters[0].title)
        assertEquals("第二章 发展", chapters[1].title)
        assertEquals(2, chapters[0].paragraphs.size)
        assertEquals(1, chapters[1].paragraphs.size)
    }

    @Test
    fun `buildChapters handles no chapter titles`() {
        val lines = listOf("这是一段。", "这是另一段。")
        val chapters = parser.buildChapters(lines)
        assertEquals(1, chapters.size)
        assertEquals("正文", chapters[0].title)
        assertEquals(2, chapters[0].paragraphs.size)
    }

    @Test
    fun `parse produces toc matching chapters`() = kotlinx.coroutines.test.runTest {
        val content = "第一章 甲\n第一段\n\n第二章 乙\n第二段\n".toByteArray(Charsets.UTF_8)
        val result = parser.parse(content, "test.txt")
        assertEquals(2, result.toc.size)
        assertEquals(result.chapters.size, result.toc.size)
        assertEquals("第一章 甲", result.chapters[0].title)
    }
}
