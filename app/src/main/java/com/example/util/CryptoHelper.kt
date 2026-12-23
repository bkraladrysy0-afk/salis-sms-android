package com.example.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object CryptoHelper {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "salis_sms_rule_secret_key"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val PBKDF2_SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 120_000
    private const val MAX_BACKUP_BYTES = 15 * 1024 * 1024 // 15 MB safeguard
    private const val BACKUP_MAGIC_HEADER = "SALIS_ENC_V1:"

    private val secureRandom = SecureRandom()

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        val keyGen = javax.crypto.KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    /** Encrypts forwarding rule secrets (bot token / webhook URL) with Android Keystore AES-256-GCM. */
    fun encryptSecret(plain: String): String {
        if (plain.isEmpty()) return ""
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrElse { "" }
    }

    fun decryptSecret(encoded: String): String {
        if (encoded.isEmpty()) return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return ""
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val cipherText = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        }.getOrElse { "" }
    }

    /** Computes salted SHA-256 hash for fallback Vault PIN (never stores plaintext PIN). */
    fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val hash = computePinDigest(pin, salt)
        return Base64.encodeToString(hash, Base64.NO_WRAP) to Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, storedHash: String, storedSalt: String): Boolean {
        if (storedHash.isEmpty() || storedSalt.isEmpty()) return false
        return runCatching {
            val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
            val expected = Base64.decode(storedHash, Base64.NO_WRAP)
            val actual = computePinDigest(pin, salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun computePinDigest(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 60_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun deriveBackupKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    /** Packs JSON into a ZIP entry and encrypts the ZIP archive with PBKDF2-AES-256-GCM. */
    fun encryptBackupJsonToZip(json: String, passphrase: String): ByteArray {
        require(passphrase.length >= 6) { "يجب أن تكون كلمة المرور 6 أحرف على الأقل" }

        val zipStream = ByteArrayOutputStream()
        ZipOutputStream(zipStream).use { zos ->
            val entry = ZipEntry("salis_backup.json")
            zos.putNextEntry(entry)
            zos.write(json.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        val zipBytes = zipStream.toByteArray()

        val salt = ByteArray(PBKDF2_SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveBackupKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(zipBytes)

        val out = ByteArrayOutputStream()
        out.write(BACKUP_MAGIC_HEADER.toByteArray(Charsets.UTF_8))
        out.write(salt)
        out.write(iv)
        out.write(encrypted)
        return out.toByteArray()
    }

    /** Decrypts and extracts salis_backup.json with size cap and zip entry validation. */
    fun decryptBackupZipToJson(encryptedData: ByteArray, passphrase: String): String {
        val headerBytes = BACKUP_MAGIC_HEADER.toByteArray(Charsets.UTF_8)
        require(encryptedData.size in (headerBytes.size + PBKDF2_SALT_BYTES + GCM_IV_BYTES + 16)..MAX_BACKUP_BYTES) {
            "ملف النسخة الاحتياطية غير صالح أو يتجاوز الحجم المسموح"
        }
        val header = encryptedData.copyOfRange(0, headerBytes.size)
        require(header.contentEquals(headerBytes)) { "صيغة ملف النسخة الاحتياطية غير مدعومة" }

        val saltStart = headerBytes.size
        val ivStart = saltStart + PBKDF2_SALT_BYTES
        val dataStart = ivStart + GCM_IV_BYTES

        val salt = encryptedData.copyOfRange(saltStart, ivStart)
        val iv = encryptedData.copyOfRange(ivStart, dataStart)
        val cipherText = encryptedData.copyOfRange(dataStart, encryptedData.size)

        val key = deriveBackupKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val zipBytes = cipher.doFinal(cipherText)

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val safeName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                if (!entry.isDirectory && safeName == "salis_backup.json") {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = zis.read(buf)
                        if (read <= 0) break
                        total += read
                        require(total <= MAX_BACKUP_BYTES) { "محتوى النسخة الاحتياطية كبير جداً" }
                        out.write(buf, 0, read)
                    }
                    return String(out.toByteArray(), Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        error("تعذر العثور على بيانات الرسائل داخل الملف")
    }
}
