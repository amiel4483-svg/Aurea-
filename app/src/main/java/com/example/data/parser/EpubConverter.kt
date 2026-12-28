package com.example.data.parser

import com.example.data.model.BookChapter
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates standards-compliant EPUB 3 files completely offline inside the device.
 * Writes `mimetype` as the first uncompressed (STORED) entry per EPUB OCF specification.
 */
object EpubConverter {

    fun writeEpub(
        outputFile: File,
        title: String,
        author: String,
        chapters: List<BookChapter>,
        language: String = "es"
    ): File {
        outputFile.parentFile?.mkdirs()
        val safeChapters = if (chapters.isNotEmpty()) chapters else {
            listOf(BookChapter("Capítulo 1", listOf("Documento convertido con Áurea.")))
        }
        val uid = "urn:uuid:${UUID.randomUUID()}"

        ZipOutputStream(FileOutputStream(outputFile).buffered()).use { zos ->
            // 1. Mandatory uncompressed first entry: mimetype
            val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
            val crc = CRC32().apply { update(mimeBytes) }
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimeBytes.size.toLong()
                compressedSize = mimeBytes.size.toLong()
                this.crc = crc.value
            }
            zos.putNextEntry(mimeEntry)
            zos.write(mimeBytes)
            zos.closeEntry()

            // 2. META-INF/container.xml
            writeTextEntry(
                zos,
                "META-INF/container.xml",
                """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
  <rootfiles>
    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
  </rootfiles>
</container>"""
            )

            // 3. OEBPS/style.css
            writeTextEntry(
                zos,
                "OEBPS/style.css",
                """body { font-family: Georgia, serif; line-height: 1.6; margin: 5%; color: #1F1B16; }
h1 { font-size: 1.5em; text-align: center; margin-bottom: 1.2em; letter-spacing: 0.02em; }
p { text-align: justify; margin: 0 0 0.9em 0; text-indent: 1.2em; }
p.first { text-indent: 0; }"""
            )

            // 4. Chapters XHTML
            val manifestItems = StringBuilder()
            val spineItems = StringBuilder()
            val navItems = StringBuilder()
            val ncxPoints = StringBuilder()

            safeChapters.forEachIndexed { idx, chapter ->
                val num = idx + 1
                val fileName = "chapter_${num.toString().padStart(2, '0')}.xhtml"
                val id = "chap$num"
                manifestItems.appendLine("""    <item id="$id" href="$fileName" media-type="application/xhtml+xml"/>""")
                spineItems.appendLine("""    <itemref idref="$id"/>""")
                navItems.appendLine("""      <li><a href="$fileName">${escapeXml(chapter.title)}</a></li>""")
                ncxPoints.appendLine(
                    """    <navPoint id="navPoint-$num" playOrder="$num">
      <navLabel><text>${escapeXml(chapter.title)}</text></navLabel>
      <content src="$fileName"/>
    </navPoint>"""
                )

                val bodyHtml = chapter.paragraphs.mapIndexed { pIdx, p ->
                    val cls = if (pIdx == 0) """ class="first"""" else ""
                    "  <p$cls>${escapeXml(p)}</p>"
                }.joinToString("\n")

                writeTextEntry(
                    zos,
                    "OEBPS/$fileName",
                    """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xml:lang="$language">
<head>
  <title>${escapeXml(chapter.title)}</title>
  <link rel="stylesheet" type="text/css" href="style.css"/>
</head>
<body>
  <h1>${escapeXml(chapter.title)}</h1>
$bodyHtml
</body>
</html>"""
                )
            }

            // 5. OEBPS/nav.xhtml (EPUB 3)
            writeTextEntry(
                zos,
                "OEBPS/nav.xhtml",
                """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="$language">
<head><title>Índice</title></head>
<body>
  <nav epub:type="toc" id="toc">
    <h1>Índice</h1>
    <ol>
$navItems    </ol>
  </nav>
</body>
</html>"""
            )

            // 6. OEBPS/toc.ncx (EPUB 2 compatibility)
            writeTextEntry(
                zos,
                "OEBPS/toc.ncx",
                """<?xml version="1.0" encoding="UTF-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
  <head>
    <meta name="dtb:uid" content="$uid"/>
  </head>
  <docTitle><text>${escapeXml(title)}</text></docTitle>
  <navMap>
$ncxPoints  </navMap>
</ncx>"""
            )

            // 7. OEBPS/content.opf
            writeTextEntry(
                zos,
                "OEBPS/content.opf",
                """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:identifier id="uid">$uid</dc:identifier>
    <dc:title>${escapeXml(title)}</dc:title>
    <dc:creator>${escapeXml(author)}</dc:creator>
    <dc:language>$language</dc:language>
    <meta property="dcterms:modified">2026-01-01T00:00:00Z</meta>
  </metadata>
  <manifest>
    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
    <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
    <item id="css" href="style.css" media-type="text/css"/>
$manifestItems  </manifest>
  <spine toc="ncx">
$spineItems  </spine>
</package>"""
            )
        }
        return outputFile
    }

    private fun writeTextEntry(zos: ZipOutputStream, name: String, content: String) {
        val bytes = content.toByteArray(Charsets.UTF_8)
        zos.putNextEntry(ZipEntry(name))
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
