package eu.kanade.tachiyomi.data.backup.restore.restorers

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.backup.models.BackupExtensionStore
import mihon.domain.extension.model.ExtensionStore
import mihon.domain.extension.repository.ExtensionStoreRepository

@Inject
class ExtensionStoreRestorer(
    private val extensionStoreRepository: ExtensionStoreRepository,
) {

    suspend operator fun invoke(
        backupStore: BackupExtensionStore,
    ) {
        val url = android.net.Uri.parse(backupStore.indexUrl)
        require(url.scheme == "https" && !url.host.isNullOrBlank() && url.userInfo == null)
        val existing = extensionStoreRepository.getAll().firstOrNull { it.indexUrl == backupStore.indexUrl }
        if (existing != null) {
            require(existing.signingKey == backupStore.signingKey) { "Penerbit repositori berubah" }
            return
        }
        // Re-fetch approved URLs instead of trusting embedded keys or alternate download links.
        extensionStoreRepository.insert(backupStore.indexUrl).getOrThrow()
    }
}
