package com.family.kidview.updates

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.concurrent.TimeUnit

object ReleaseCheck {
    private val client = OkHttpClient.Builder().followRedirects(false)
        .callTimeout(3, TimeUnit.SECONDS).build()

    fun verify(payload: String, signature: String, publicKey: String): ByteArray {
        val decoder = Base64.getDecoder()
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(decoder.decode(publicKey)))
        val bytes = decoder.decode(payload)
        val verifier = Signature.getInstance("SHA256withRSA")
        verifier.initVerify(key)
        verifier.update(bytes)
        require(verifier.verify(decoder.decode(signature))) { "Invalid release signature" }
        return bytes
    }

    fun fetch(url: String, publicKey: String): JSONObject {
        require(url.startsWith("https://"))
        val request = Request.Builder().url(url).header("Cache-Control", "no-cache").build()
        val envelope = client.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val source = requireNotNull(response.body).source()
            require(!source.request(512 * 1024L))
            JSONObject(source.readUtf8())
        }
        val bytes = verify(envelope.getString("signed"), envelope.getString("signature"), publicKey)
        return JSONObject(String(bytes, Charsets.UTF_8))
    }
}
