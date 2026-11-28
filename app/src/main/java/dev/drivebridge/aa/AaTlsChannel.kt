package dev.drivebridge.aa

import java.security.KeyStore
import java.security.SecureRandom
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine

/** TLS engine factory. A verified AA peer-authentication policy is still required. */
class AaTlsChannel {
    enum class Role { CLIENT, SERVER }

    fun createEngine(host: String, port: Int, role: Role, context: SSLContext): SSLEngine {
        val engine = context.createSSLEngine(host, port)
        engine.useClientMode = role == Role.CLIENT
        engine.enabledProtocols = engine.supportedProtocols.filter { it == "TLSv1.2" || it == "TLSv1.3" }.toTypedArray()
        engine.wantClientAuth = false
        return engine
    }

    companion object {
        fun contextFor(identity: HeadUnitIdentity): SSLContext {
            val keyStore = KeyStore.getInstance("PKCS12").apply {
                load(null, null)
                setKeyEntry("drivebridge-headunit", identity.privateKey, CharArray(0), arrayOf(identity.certificate))
            }
            val keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
                init(keyStore, CharArray(0))
            }
            return SSLContext.getInstance("TLS").apply {
                init(keyManagers.keyManagers, null, SecureRandom())
            }
        }
    }
}
