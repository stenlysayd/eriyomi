package eriyomi

import tachiyomi.domain.chapter.model.Chapter

private val volume = Regex("""(?i)\b(?:vol(?:ume)?|jilid|season|musim)\.?\s*(\d+)""")
private val extra =
    Regex(
        """(?i)\b(extra|ekstra|special|spesial|cerita sampingan|bonus|omake|one[ -]?shot|prolog\w*|epilog\w*|interlude|side story)\b""",
    )

// An absent key means keep the original record independent.
fun editionKey(name: String, number: Double): String? {
    if (!number.isFinite() || number < 0 || extra.containsMatchIn(name)) return null
    val part = volume.find(name)?.groupValues?.get(1)?.trimStart('0')?.ifEmpty { "0" }.orEmpty()
    return "$part|$number"
}

fun Chapter.editionKey(): String? = if (isRecognizedNumber) editionKey(name, chapterNumber) else null
