package eriyomi

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class PageMark(
    val source: String,
    val url: String,
    val chapter: String,
    val title: String,
    val name: String,
    val page: Int,
    val note: String,
) {
    fun matches(query: String): Boolean = title.contains(query, true) ||
        name.contains(query, true) || note.contains(query, true)
}

@Serializable
internal data class MarkArchive(val eriyomi: Int, val marks: List<PageMark>)

internal val markJson = Json { ignoreUnknownKeys = true }

internal fun newMarks(text: String, existing: Collection<PageMark>): List<PageMark> {
    val archive = markJson.decodeFromString<MarkArchive>(text)
    require(archive.eriyomi == 1)
    val seen = existing.toHashSet()
    return archive.marks.filter {
        require(it.source.toLongOrNull() != null && it.page in 1..100000 && it.note.length <= 240)
        seen.add(it)
    }
}
