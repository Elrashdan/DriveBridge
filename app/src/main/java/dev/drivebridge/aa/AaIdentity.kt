package dev.drivebridge.aa

import android.content.Context
import java.io.File
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64

data class HeadUnitIdentity(val certificate: X509Certificate, val privateKey: PrivateKey)

class AaIdentity(private val context: Context) {
    val identityDirectory: File get() = File(context.getExternalFilesDir(null), "aa")

    fun load(): HeadUnitIdentity {
        val certificateFile = File(identityDirectory, "headunit.crt")
        val keyFile = File(identityDirectory, "headunit.key")
        require(certificateFile.isFile && keyFile.isFile) {
            "Missing user-provided headunit.crt or headunit.key in ${identityDirectory.absolutePath}"
        }
        val certificate = certificateFile.inputStream().use {
            CertificateFactory.getInstance("X.509").generateCertificate(it) as X509Certificate
        }
        val keyBytes = decodePemOrDer(keyFile.readBytes(), "PRIVATE KEY")
        val keySpec = PKCS8EncodedKeySpec(keyBytes)
        val privateKey = sequenceOf("RSA", "EC", "DSA").mapNotNull { algorithm ->
            runCatching { KeyFactory.getInstance(algorithm).generatePrivate(keySpec) }.getOrNull()
        }.firstOrNull() ?: error("Unsupported or invalid PKCS#8 private key")
        return HeadUnitIdentity(certificate, privateKey)
    }

    private fun decodePemOrDer(raw: ByteArray, label: String): ByteArray {
        val text = raw.toString(Charsets.US_ASCII)
        if (!text.contains("BEGIN")) return raw
        val body = text.substringAfter("-----BEGIN $label-----", "")
            .substringBefore("-----END $label-----", "")
            .filterNot(Char::isWhitespace)
        require(body.isNotBlank()) { "Invalid PEM private key" }
        return Base64.getDecoder().decode(body)
    }
}
