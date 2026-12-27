package eriyomi

import org.junit.jupiter.api.Test

class ChapterIdentityTest {
    @Test
    fun respectsVolume() {
        check(editionKey("Vol. 1 Ch. 1", 1.0) != editionKey("Vol. 2 Ch. 1", 1.0))
        check(editionKey("Vol. 2", 4.0) == editionKey("Jilid 02", 4.0))
        check(editionKey("Ch. 1.5", 1.5) != editionKey("Bab 1", 1.0))
    }

    @Test
    fun specialEntriesStayIndependent() {
        for (name in listOf(
            "Bonus",
            "Extra 1",
            "Season 1 Special",
            "Omake",
            "Epilog",
            "Bab Spesial",
            "Ekstra",
            "Cerita Sampingan",
        )) {
            check(editionKey(name, 1.0) == null)
        }
        check(editionKey("?", -1.0) == null)
        check(editionKey("?", Double.NaN) == null)
    }
}
