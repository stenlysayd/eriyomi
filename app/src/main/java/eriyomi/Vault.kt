package eriyomi

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object Vault {
    private val magic = "ERIYOMI1".toByteArray()
    private val random = SecureRandom()

    fun seal(bytes: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 12)
        val header = magic + ByteArray(28).also(random::nextBytes)
        return header + crypt(Cipher.ENCRYPT_MODE, header, bytes, password)
    }

    fun open(bytes: ByteArray, password: CharArray): ByteArray {
        require(bytes.size >= 52 && bytes.copyOfRange(0, 8).contentEquals(magic))
        return crypt(Cipher.DECRYPT_MODE, bytes.copyOfRange(0, 36), bytes.copyOfRange(36, bytes.size), password)
    }

    private fun crypt(mode: Int, header: ByteArray, input: ByteArray, password: CharArray): ByteArray {
        val spec = PBEKeySpec(password, header.copyOfRange(8, 24), 600000, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, header.copyOfRange(24, 36)))
                updateAAD(header)
            }.doFinal(input)
        } finally {
            key.fill(0)
        }
    }
}
