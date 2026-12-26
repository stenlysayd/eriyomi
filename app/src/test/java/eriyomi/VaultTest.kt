package eriyomi

import eu.kanade.domain.ui.model.CustomThemeConfig
import eu.kanade.tachiyomi.data.backup.restore.RestoreOptions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.security.GeneralSecurityException

class VaultTest {
    @Test
    fun roundTrip() {
        val initial = ByteArray(1025) { it.toByte() }
        val key = "uji arsip lokal".toCharArray()
        val first = Vault.seal(initial, key)
        check(!first.contentEquals(Vault.seal(initial, key)))
        check(Vault.open(first, key).contentEquals(initial))
        assertThrows<GeneralSecurityException> { Vault.open(first, "sandi berbeda".toCharArray()) }
        first[first.lastIndex] = first.last().inc()
        assertThrows<GeneralSecurityException> { Vault.open(first, key) }
    }

    @Test
    fun rejectsBadHeaders() {
        assertThrows<IllegalArgumentException> { Vault.open(ByteArray(20), CharArray(12)) }
        assertThrows<IllegalArgumentException> { Vault.open(ByteArray(99), CharArray(12)) }
        assertThrows<IllegalArgumentException> { Vault.seal(ByteArray(3), CharArray(5)) }
    }

    @Test
    fun restoreOptsInToSensitiveSettings() {
        val o = RestoreOptions()
        check(o.libraryEntries && o.categories && !o.appSettings && !o.extensionStores && !o.sourceSettings)
    }

    @Test
    fun themeImportValidation() {
        val theme = CustomThemeConfig()
        check(CustomThemeConfig.fromJson(CustomThemeConfig.toJson(theme)) == theme)
        check(CustomThemeConfig.fromJson("{}") == null)
        check(CustomThemeConfig.fromJson(CustomThemeConfig.toJson(theme.copy(surfaceAlpha = 2f))) == null)
        check(CustomThemeConfig.fromJson(CustomThemeConfig.toJson(theme.copy(uiStyleName = "unknown"))) == null)
    }
}
