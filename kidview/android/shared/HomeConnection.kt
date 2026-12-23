package com.family.kidview.connection

import android.content.Context
import android.content.SharedPreferences
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Upgrade existing pairings without sending credentials to the old HTTP listener.
 * A #LAN-IP hint is used for routing only. The URL, TLS hostname and trust store
 * always use the certificate's real hostname, including for images and Media3.
 */
class HomeConnection(
    server: String, private val token: String?, private val prefs: SharedPreferences?,
    private val defaults: OkHttpClient
) {
    private val mutex = Mutex()
    @Volatile private var resolved = token == null || !server.startsWith("http://")
    @Volatile var base = server.substringBefore('#')
        private set
    @Volatile var client = routed(server)
        private set
    val quick by lazy { client.newBuilder().callTimeout(1500, TimeUnit.MILLISECONDS).build() }
    @Volatile private var images: ImageLoader? = null

    @Synchronized
    fun loader(ctx: Context): ImageLoader = images ?: ImageLoader.Builder(ctx.applicationContext)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
        .build().also { images = it }

    private fun routed(server: String): OkHttpClient {
        val route = server.substringAfter('#', "")
        if (!server.startsWith("https://") || !route.matches(Regex("""[0-9.]{7,15}"""))) return defaults
        val tlsHost = server.substringBefore('#').toHttpUrl().host
        return defaults.newBuilder().dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                if (hostname != tlsHost) return Dns.SYSTEM.lookup(hostname)
                val lan = InetAddress.getByName(route)
                val normal = try { Dns.SYSTEM.lookup(hostname) } catch (_: UnknownHostException) { emptyList() }
                return (normal + lan).distinct()
            }
        }).build()
    }

    suspend fun prepare(request: Request): Request {
        if (!resolved) withContext(Dispatchers.IO) {
            mutex.withLock {
                if (!resolved) {
                    val target = discover()
                    if (target != "local") {
                        client = routed(target)
                        base = target.substringBefore('#')
                        if (prefs?.getString("token", null) == token) prefs?.edit()?.putString("server", target)?.apply()
                    }
                    resolved = true
                }
            }
        }
        val origin = base.toHttpUrl()
        return request.newBuilder().url(request.url.newBuilder()
            .scheme(origin.scheme).host(origin.host).port(origin.port).build()).build()
    }

    private fun discover(): String {
        val key = requireNotNull(token).toByteArray()
        val handle = MessageDigest.getInstance("SHA-256").digest(key).hex()
        val nonce = ByteArray(32).apply { SecureRandom().nextBytes(this) }.hex()
        val request = Request.Builder().url("$base/.well-known/kidview?handle=$handle&challenge=$nonce").build()
        val call = defaults.newCall(request)
        call.timeout().timeout(2500, TimeUnit.MILLISECONDS)
        return call.execute().use { res ->
            if (res.code == 403) throw PairingUnknown()
            if (!res.isSuccessful) throw IOException("Please update your home server to KidView 1.1.0.")
            val body = res.body?.source() ?: throw IOException("Missing server information")
            if (body.request(4096)) throw IOException("Invalid server information")
            val json = try { JSONObject(body.readUtf8()) } catch (_: org.json.JSONException) {
                throw IOException("Invalid server information")
            }
            val target = json.optString("target")
            if (!validProof(key, nonce, target, json.optString("proof"))) throw IOException("Cannot verify home server")
            target
        }
    }

    class PairingUnknown : IOException("Check your server address or sign in again.")

    companion object {
        private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }

        fun validProof(key: ByteArray, nonce: String, target: String, proof: String): Boolean {
            if (target != "local" && !target.matches(Regex("""https://[A-Za-z0-9.-]+(?::[0-9]{1,5})?(?:#[0-9.]{7,15})?"""))) return false
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(key, "HmacSHA256"))
            val expected = mac.doFinal("kidview-upgrade-v1|$nonce|$target".toByteArray()).hex()
            return MessageDigest.isEqual(expected.toByteArray(), proof.toByteArray())
        }
    }
}
