package com.example.core.docengine

import android.util.Xml
import com.example.core.model.xmlEscape
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Lightweight pure-Kotlin OOXML (.pptx) reader and writer.
 */
object PptxEngine {

    fun read(file: File): PptxContent {
        if (!file.exists()) return defaultPresentation()
        return try {
            ZipFile(file).use { zip ->
                val slideEntries = zip.entries().asSequence()
                    .filter { it.name.matches(Regex("""ppt/slides/slide\d+\.xml""")) }
                    .sortedBy {
                        Regex("""\d+""").find(it.name)?.value?.toIntOrNull() ?: 0
                    }
                    .toList()

                if (slideEntries.isEmpty()) return defaultPresentation()

                val slides = slideEntries.mapIndexed { idx, entry ->
                    val texts = extractShapeTexts(zip, entry.name)
                    val notesEntry = "ppt/notesSlides/notesSlide${idx + 1}.xml"
                    val notes = if (zip.getEntry(notesEntry) != null) {
                        extractShapeTexts(zip, notesEntry).joinToString("\n").trim()
                    } else ""
                    val bgHex = extractBgHex(zip, entry.name)
                    val palette = SlidePalette.entries.firstOrNull {
                        it.bgHex.equals(bgHex, ignoreCase = true)
                    } ?: SlidePalette.entries[idx % SlidePalette.entries.size]

                    SlideItem(
                        title = texts.firstOrNull()?.ifBlank { "Slayd ${idx + 1}" } ?: "Slayd ${idx + 1}",
                        body = if (texts.size > 1) texts.drop(1).joinToString("\n") else "",
                        notes = notes,
                        palette = palette,
                    )
                }
                PptxContent(slides)
            }
        } catch (_: Throwable) {
            defaultPresentation()
        }
    }

    private fun extractShapeTexts(zip: ZipFile, entryName: String): List<String> {
        val entry = zip.getEntry(entryName) ?: return emptyList()
        val blocks = mutableListOf<String>()
        zip.getInputStream(entry).use { stream ->
            val parser = Xml.newPullParser()
            parser.setInput(stream, "UTF-8")
            var eventType = parser.eventType
            var inTxBody = false
            var inParagraph = false
            var inText = false
            var blockBuf = StringBuilder()
            var paraBuf = StringBuilder()
            var paraCount = 0

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val name = parser.name?.substringAfter(':') ?: ""
                when (eventType) {
                    XmlPullParser.START_TAG -> when (name) {
                        "txBody" -> {
                            inTxBody = true
                            blockBuf = StringBuilder()
                            paraCount = 0
                        }
                        "p" -> if (inTxBody) {
                            inParagraph = true
                            paraBuf = StringBuilder()
                        }
                        "t" -> if (inParagraph) inText = true
                    }
                    XmlPullParser.TEXT -> if (inText) paraBuf.append(parser.text.orEmpty())
                    XmlPullParser.END_TAG -> when (name) {
                        "t" -> inText = false
                        "p" -> if (inParagraph) {
                            val line = paraBuf.toString().trim()
                            if (line.isNotEmpty()) {
                                if (paraCount > 0) blockBuf.append('\n')
                                blockBuf.append(line)
                                paraCount++
                            }
                            inParagraph = false
                        }
                        "txBody" -> {
                            if (inTxBody) {
                                val text = blockBuf.toString().trim()
                                if (text.isNotEmpty()) blocks.add(text)
                                inTxBody = false
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        return blocks
    }

    private fun extractBgHex(zip: ZipFile, entryName: String): String? {
        val entry = zip.getEntry(entryName) ?: return null
        val xml = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val match = Regex("""<p:bg>.*?srgbClr val="([A-Fa-f0-9]{6})"""").find(xml)
        return match?.groupValues?.get(1)
    }

    fun write(file: File, content: PptxContent) {
        file.parentFile?.mkdirs()
        val slides = content.slides.ifEmpty { defaultPresentation().slides }

        val slideRelsInPres = buildString {
            slides.forEachIndexed { idx, _ ->
                append("""<Relationship Id="rId${idx + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${idx + 1}.xml"/>""")
            }
        }

        val slideIdList = buildString {
            slides.forEachIndexed { idx, _ ->
                append("""<p:sldId id="${256 + idx}" r:id="rId${idx + 2}"/>""")
            }
        }

        val contentTypeOverrides = buildString {
            append("""<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>""")
            slides.forEachIndexed { idx, _ ->
                append("""<Override PartName="/ppt/slides/slide${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>""")
                if (slides[idx].notes.isNotBlank()) {
                    append("""<Override PartName="/ppt/notesSlides/notesSlide${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.notesSlide+xml"/>""")
                }
            }
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  $contentTypeOverrides
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""

        val presXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldIdLst>$slideIdList</p:sldIdLst>
  <p:sldSz cx="12192000" cy="6858000"/>
  <p:notesSz cx="6858000" cy="9144000"/>
</p:presentation>"""

        val presRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  $slideRelsInPres
</Relationships>"""

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun put(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypesXml)
            put("_rels/.rels", rootRelsXml)
            put("ppt/presentation.xml", presXml)
            put("ppt/_rels/presentation.xml.rels", presRelsXml)

            slides.forEachIndexed { idx, slide ->
                val num = idx + 1
                val textColor = if (slide.palette.textDark) "0F172A" else "FFFFFF"
                val subColor = if (slide.palette.textDark) "334155" else "E2E8F0"
                val bodyParas = slide.body.split('\n').joinToString("") { line ->
                    """<a:p><a:r><a:rPr lang="az-AZ" sz="2000"><a:solidFill><a:srgbClr val="$subColor"/></a:solidFill></a:rPr><a:t>${xmlEscape(line)}</a:t></a:r></a:p>"""
                }
                val slideXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:bg><p:bgPr><a:solidFill><a:srgbClr val="${slide.palette.bgHex}"/></a:solidFill></p:bgPr></p:bg>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="2" name="Title"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr><a:xfrm><a:off x="685800" y="685800"/><a:ext cx="10820400" cy="1143000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
        <p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang="az-AZ" sz="3600" b="1"><a:solidFill><a:srgbClr val="$textColor"/></a:solidFill></a:rPr><a:t>${xmlEscape(slide.title)}</a:t></a:r></a:p></p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="3" name="Content"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr><a:xfrm><a:off x="685800" y="2100000"/><a:ext cx="10820400" cy="4100000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
        <p:txBody><a:bodyPr/><a:lstStyle/>$bodyParas</p:txBody>
      </p:sp>
    </p:spTree>
  </p:cSld>
</p:sld>"""
                put("ppt/slides/slide$num.xml", slideXml)

                if (slide.notes.isNotBlank()) {
                    val notesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:notes xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld><p:spTree><p:sp><p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:t>${xmlEscape(slide.notes)}</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld>
</p:notes>"""
                    put("ppt/notesSlides/notesSlide$num.xml", notesXml)
                }
            }
        }
    }

    fun defaultPresentation(): PptxContent = PptxContent(
        slides = listOf(
            SlideItem(
                title = "Başlıq slaydı",
                body = "QuadDoc ilə mobil təqdimat",
                notes = "Giriş qeydləri",
                palette = SlidePalette.SAPPHIRE,
            )
        )
    )
}
