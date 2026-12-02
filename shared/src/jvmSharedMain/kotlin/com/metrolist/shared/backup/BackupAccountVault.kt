package com.metrolist.shared.backup

import com.metrolist.shared.settings.PortableSetting
import com.metrolist.shared.settings.Settings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

/** The password did not open the backup's sign-ins, or they were changed. */
class BackupPasswordException : IllegalArgumentException("Backup sign-ins could not be decrypted")

/**
 * Natune's encrypted sign-ins, so each app can open the other's. The file is a JSON header and the ciphertext of a
 * Natune settings file. The header is authenticated, so changing it fails the same way as a wrong password.
 */
object BackupAccountVault {
    const val ENTRY_NAME = "accounts.enc"
    private const val FORMAT = "natune.accounts"
    private const val VERSION = 1
    private const val ITERATIONS = 310_000
    private const val MAX_ITERATIONS = 5_000_000
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128

    // Android 7 only has the SHA-1 version, so the header says which one was used.
    private val keyDerivations = listOf("PBKDF2WithHmacSHA256", "PBKDF2WithHmacSHA1")
    private val json = Json { ignoreUnknownKeys = true }
    private val random = SecureRandom()

    fun seal(
        accounts: List<PortableSetting>,
        password: String,
    ): ByteArray {
        require(password.isNotEmpty()) { "A password is required to back up sign-ins" }
        val kdf = keyDerivations.first { name -> runCatching { SecretKeyFactory.getInstance(name) }.isSuccess }
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
        val header = header(kdf, ITERATIONS, salt, nonce)
        val ciphertext =
            cipher(Cipher.ENCRYPT_MODE, header, deriveKey(kdf, password, salt, ITERATIONS), nonce)
                .doFinal(encodeNatuneSettings(accounts).encodeToByteArray())
        return JsonObject(header + ("ciphertext" to JsonPrimitive(Base64.encode(ciphertext)))).toString().encodeToByteArray()
    }

    /** The stored names and values, still in Natune's form. */
    internal fun open(
        envelope: ByteArray,
        password: String,
    ): Map<String, Any> {
        val plain =
            try {
                val root = json.parseToJsonElement(envelope.decodeToString()) as JsonObject
                val kdf = requireNotNull(root.text("kdf")).also { require(it in keyDerivations) }
                val iterations =
                    requireNotNull((root["iterations"] as? JsonPrimitive)?.intOrNull).also { require(it in 1..MAX_ITERATIONS) }
                require(password.isNotEmpty() && root.text("format") == FORMAT)
                require((root["version"] as? JsonPrimitive)?.intOrNull == VERSION)
                val salt = Base64.decode(requireNotNull(root.text("salt")))
                val nonce = Base64.decode(requireNotNull(root.text("nonce")))
                val ciphertext = Base64.decode(requireNotNull(root.text("ciphertext")))
                cipher(
                    Cipher.DECRYPT_MODE,
                    header(kdf, iterations, salt, nonce),
                    deriveKey(kdf, password, salt, iterations),
                    nonce,
                ).doFinal(ciphertext)
            } catch (_: GeneralSecurityException) {
                throw BackupPasswordException()
            } catch (_: IllegalArgumentException) {
                throw BackupPasswordException()
            } catch (_: ClassCastException) {
                throw BackupPasswordException()
            }
        return natuneSettingValues(json, plain.decodeToString())
    }

    private fun header(
        kdf: String,
        iterations: Int,
        salt: ByteArray,
        nonce: ByteArray,
    ): Map<String, JsonPrimitive> =
        linkedMapOf(
            "format" to JsonPrimitive(FORMAT),
            "version" to JsonPrimitive(VERSION),
            "kdf" to JsonPrimitive(kdf),
            "iterations" to JsonPrimitive(iterations),
            "salt" to JsonPrimitive(Base64.encode(salt)),
            "nonce" to JsonPrimitive(Base64.encode(nonce)),
        )

    private fun cipher(
        mode: Int,
        header: Map<String, JsonPrimitive>,
        key: SecretKeySpec,
        nonce: ByteArray,
    ): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(JsonObject(header).toString().encodeToByteArray())
        }

    private fun deriveKey(
        kdf: String,
        password: String,
        salt: ByteArray,
        iterations: Int,
    ): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeySpec(SecretKeyFactory.getInstance(kdf).generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun JsonObject.text(field: String): String? = (this[field] as? JsonPrimitive)?.takeIf { it.isString }?.content
}

/** The sign-ins in [envelope] that this app uses. Anything else in it is ignored. */
fun Settings.openBackupAccounts(
    envelope: ByteArray,
    password: String,
): List<PortableSetting> =
    portableSettingsFromLegacy(BackupAccountVault.open(envelope, password))
        .entries
        .filter { it.backupCategory() == BackupCategory.ACCOUNT }
