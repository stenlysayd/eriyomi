package eriyomi

import org.junit.jupiter.api.Test

class PageMarkTest {
    private val mark = PageMark("42", "/title", "/chapter", "Judul", "Bab 1", 3, "Catatan")

    @Test
    fun importIgnoresFieldOrderAndDuplicates() {
        val legacy = """
            {"eriyomi":1,"marks":[
                {"title":"Judul","source":"42","url":"/title","chapter":"/chapter","note":"Catatan","page":3,"name":"Bab 1"}
            ]}
        """.trimIndent()
        check(newMarks(legacy, emptyList()) == listOf(mark))
        check(newMarks(legacy, listOf(mark)).isEmpty())
        val next = mark.copy(page = 4)
        val exported = markJson.encodeToString(MarkArchive(1, listOf(mark, next, next)))
        check(newMarks(exported, listOf(mark)) == listOf(next))
    }

    @Test
    fun invalidArchivesFailBeforeWriting() {
        listOf(mark.copy(source = "x"), mark.copy(page = 0), mark.copy(note = "a".repeat(241))).forEach {
            val data = markJson.encodeToString(MarkArchive(1, listOf(mark, it)))
            check(runCatching { newMarks(data, emptyList()) }.isFailure)
        }
    }

    @Test
    fun searchIncludesChapterAndNote() {
        check(mark.matches("JUDUL") && mark.matches("bab") && mark.matches("catat"))
        check(!mark.matches("other"))
    }
}
