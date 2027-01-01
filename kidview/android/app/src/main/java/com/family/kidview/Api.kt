package com.family.kidview

import android.content.Context
import androidx.core.content.edit
import com.family.kidview.pier.*
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class Video(val id: String, val title: String, val channel: String, val duration: Int?)
data class Home(
    val paused: Boolean,
    val searchEnabled: Boolean,
    val picks: List<Video>,
    val backAt: Long? = null,
    val raw: JSONObject = JSONObject(),
)
data class SearchResult(val paused: Boolean, val blocked: Boolean, val results: List<Video>)
data class Play(val allowed: Boolean, val paused: Boolean, val streams: List<String>, val saved: Boolean, val raw: JSONObject)
private val videoId = Regex("[A-Za-z0-9_-]{11}")
fun isVideoId(id: String) = videoId.matches(id)
/** A video in History, with when it was last watched (epoch seconds). */
data class Watched(val video: Video, val at: Long)

class ApiException(message: String, val code: Int = 0) : Exception(message)

/** Talks to the KidView server on the home computer. The app never talks to YouTube directly. */
class Api(server: String, val token: String?, context: Context? = null) {
    val connection = com.family.kidview.connection.HomeConnection(server, token,
        context?.getSharedPreferences("kidview", Context.MODE_PRIVATE), http)
    val base get() = connection.base

    companion object {
        const val DEFAULT_PORT = 8765
        val http: OkHttpClient = OkHttpClient.Builder().followRedirects(false)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS) // the server may wait a few seconds before a video is ready
            .build()

        /** "192.168.0.20" -> "http://192.168.0.20:8765" */
        fun normalize(input: String): String {
            var s = input.trim().trimEnd('/')
            if (!s.startsWith("http://") && !s.startsWith("https://")) s = "http://$s"
            val hostPart = s.substringAfter("://")
            if (s.startsWith("http://") && !hostPart.contains(':')) s = "$s:$DEFAULT_PORT"
            return s
        }

        fun from(context: Context): Api? {
            val p = Prefs(context)
            val server = p.server ?: return null
            val token = p.token ?: return null
            return Api(server, token, context)
        }
    }

    private suspend fun call(request: Request, quick: Boolean = false): JSONObject {
        val routed = try { connection.prepare(request) } catch (e: IOException) {
            throw ApiException(e.message ?: "Can't reach your home server.")
        }
        val client = if (quick) connection.quick else connection.client
        return suspendCancellableCoroutine { result ->
            val pending = client.newCall(routed)
            result.invokeOnCancellation { pending.cancel() }
            pending.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    result.resumeWithException(ApiException("Can't reach the home computer. Is this device on home Wi-Fi, and is the KidView server running?"))
                }
                override fun onResponse(call: Call, response: Response) {
                    try {
                        response.use { res ->
                            val body = res.body?.string().orEmpty()
                            if (res.isSuccessful) result.resume(JSONObject(body))
                            else {
                                val detail = runCatching { JSONObject(body).optString("detail") }.getOrNull()
                                result.resumeWithException(ApiException(detail?.takeIf { it.isNotBlank() }
                                    ?: "Something went wrong (${res.code})", res.code))
                            }
                        }
                    } catch (e: IOException) {
                        onFailure(call, e)
                    } catch (e: JSONException) {
                        result.resumeWithException(ApiException("The home computer sent an invalid response.", 502))
                    }
                }
            })
        }
    }

    private fun get(path: String, query: Map<String, String> = emptyMap()): Request {
        val url = (base + path).toHttpUrl().newBuilder().apply {
            query.forEach { (k, v) -> addQueryParameter(k, v) }
        }.build()
        return Request.Builder().url(url).header("Authorization", "Bearer $token").build()
    }

    private fun videos(arr: JSONArray?): List<Video> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (!isVideoId(o.optString("id"))) continue
            add(Video(o.getString("id"), o.optString("title"), o.optString("channel"),
                if (o.isNull("duration")) null else o.optInt("duration")))
        }
    }

    suspend fun pair(code: String, name: String): String {
        val json = JSONObject().put("code", code).put("name", name).toString()
        val req = try {
            Request.Builder().url("$base/api/pair").post(json.toRequestBody("application/json".toMediaType())).build()
        } catch (e: IllegalArgumentException) {
            throw ApiException("That server address doesn't look right.")
        }
        return call(req).optString("token").takeIf { it.isNotBlank() } ?: throw ApiException("Invalid pairing response.")
    }

    internal suspend fun gameTime(): JSONObject {
        val request = get("/api/bay/time").newBuilder().post("".toRequestBody()).build()
        return call(request, quick = true)
    }

    internal suspend fun together(p:PlayPose):TeamFrame {
        fun bit(value:Boolean)=if(value) 1 else 0
        val data=JSONObject().put("area",p.area).put("x",p.spot.x.toInt()).put("y",p.spot.y.toInt())
            .put("face",bit(p.face>0)).put("angle",p.angle).put("moving",bit(p.moving))
            .put("moss",bit(p.moss)).put("wave",bit(p.wave)).put("ride",p.ride)
            .put("coat",p.uniform.ordinal).put("look",JSONArray(p.look.parts)).put("relay",bit(p.relay))
        val request=get("/api/bay/together").newBuilder()
            .post(data.toString().toRequestBody("application/json".toMediaType())).build()
        val response=call(request,quick=true)
        val me=response.getInt("slot")
        require(me in aliases.indices)
        val peers=response.getJSONArray("peers")
        val players=buildMap {
            for(i in 0 until peers.length()) {
                val a=peers.getJSONObject(i)
                val id=a.getInt("slot")
                val area=a.getInt("area")
                if(id !in aliases.indices || id==me || area !in 0 until BUILDING+Room.entries.size) continue
                val pos=Spot(a.getInt("x").toFloat(),a.getInt("y").toFloat())
                val parts=a.getJSONArray("look")
                val outfit=Look(Piece.entries.map { part ->
                    parts.getInt(part.ordinal).coerceIn(part.choices.indices)
                })
                put(id,PlayPose(area,pos,if(a.getInt("face")==0) -1f else 1f,a.getInt("angle"),
                    a.getInt("moving")==1,a.getInt("moss")==1,a.getInt("wave")==1,a.getInt("ride"),
                    Coat.entries[a.getInt("coat")],outfit,a.getInt("relay")==1))
            }
        }
        val game=response.optJSONObject("game")?.let {
            Relay(it.getInt("score"),it.getInt("goal"),it.getInt("count"),it.getBoolean("wait"),
                it.optJSONArray("light")?.let { point -> Spot(point.getInt(0).toFloat(),point.getInt(1).toFloat()) })
        }
        return TeamFrame(me,players,game)
    }

    suspend fun home(): Home {
        val o = call(get("/api/home"), quick = true)
        return Home(o.optBoolean("paused"), o.optBoolean("search_enabled", true), videos(o.optJSONArray("picks")),
            if (o.isNull("back_at")) null else o.optLong("back_at"), o)
    }

    suspend fun search(q: String): SearchResult {
        val o = call(get("/api/search", mapOf("q" to q)))
        return SearchResult(o.optBoolean("paused"), o.optBoolean("blocked"), videos(o.optJSONArray("results")))
    }

    suspend fun play(id: String, automatic: Boolean): Play {
        val o = call(get("/api/play/$id", mapOf("automatic" to automatic.toString())))
        val streams = o.optJSONObject("streams")
        val urls = listOf("video", "audio", "combined").mapNotNull { kind ->
            val path = "/media/$id/$kind"
            if (streams?.optString(kind) == path) base + path else null
        }
        return Play(o.optBoolean("allowed"), o.optBoolean("paused"), urls, o.optBoolean("saved"), o)
    }

    suspend fun prepare(id: String, home: Boolean = false) {
        call(get("/api/prepare/$id", mapOf("home" to home.toString())).newBuilder().post(ByteArray(0).toRequestBody()).build())
    }

    suspend fun playbackStatus(id: String, local: Boolean): JSONObject {
        val status = call(get("/api/home", mapOf("playing" to id, "local" to local.toString())), quick = true)
        if (!status.has("paused")) throw ApiException("Invalid watching status.", 502)
        if (local && !status.has("allowed") && !status.optBoolean("paused")) {
            // Older servers ignore the playing parameter. Check their filtered library instead.
            val items = call(get("/api/library"), quick = true).optJSONArray("items")
            status.put("allowed", videos(items).any { it.id == id })
        }
        return status
    }

    /** Videos saved with the heart button that are still allowed. Null while watching time is off. */
    suspend fun saved(): List<Video>? {
        val o = call(get("/api/saved"))
        return if (o.optBoolean("paused")) null else videos(o.optJSONArray("items"))
    }

    /** Videos watched lately, newest first, without any that have been blocked since. Null while watching time is off. */
    suspend fun history(): List<Watched>? {
        val o = call(get("/api/history"))
        if (o.optBoolean("paused")) return null
        val arr = o.optJSONArray("items") ?: return emptyList()
        val list = videos(arr)
        return list.mapIndexed { i, v -> Watched(v, arr.getJSONObject(i).optDouble("watched_at", 0.0).toLong()) }
    }

    suspend fun setSaved(id: String, saved: Boolean) {
        val json = JSONObject().put("saved", saved).toString()
        call(Request.Builder().url("$base/api/saved/$id").header("Authorization", "Bearer $token")
            .post(json.toRequestBody("application/json".toMediaType())).build())
    }

    /** Home-screen sections, e.g. "Recommended for you ⭐" or the funny + educational starter mix. */
    suspend fun recommended(): List<Pair<String, List<Video>>> {
        val o = call(get("/api/recommended"))
        val sections = o.optJSONArray("sections") ?: return emptyList()
        return List(sections.length()) { i ->
            val s = sections.getJSONObject(i)
            s.optString("title") to videos(s.optJSONArray("videos"))
        }.filter { it.second.isNotEmpty() }
    }

    suspend fun library(): JSONObject = call(get("/api/library"))

    suspend fun acknowledge(revision: String) {
        val json = JSONObject().put("rules_rev", revision).toString()
        call(get("/api/library/synced").newBuilder().post(json.toRequestBody("application/json".toMediaType())).build(), quick = true)
    }

    suspend fun reportWatched(events: JSONArray) {
        val json = JSONObject().put("events", events).toString()
        call(Request.Builder().url("$base/api/watched").header("Authorization", "Bearer $token")
            .post(json.toRequestBody("application/json".toMediaType())).build())
    }

    fun thumbnail(ctx: Context, id: String) = ImageRequest.Builder(ctx).data("$base/thumb/$id")
        .httpHeaders(NetworkHeaders.Builder().set("Authorization", "Bearer $token").build()).build()
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("kidview", Context.MODE_PRIVATE)
    var server: String?
        get() = sp.getString("server", null)
        set(v) = sp.edit().putString("server", v).apply()
    var token: String?
        get() = sp.getString("token", null)
        set(v) = sp.edit().putString("token", v).apply()
    var deviceName: String?
        get() = sp.getString("name", null)
        set(v) = sp.edit().putString("name", v).apply()
    val autoplay get() = sp.getBoolean("autoplay", false)
    val periodsUntil get() = sp.getLong("periods_until", 0)
    val offPeriods get() = sp.getString("off_periods", null)
    val policyStamp get() = sp.getLong("policy_us", 0)
    val gameOffline get() = sp.getBoolean("game_offline", false)
    val gameManaged get() = sp.contains("game_offline")

    fun saveGamePolicy(allow: Boolean, stamp: Long) {
        synchronized(Prefs::class.java) {
            if (stamp >= sp.getLong("game_stamp", 0)) {
                sp.edit {
                    putBoolean("game_offline", allow)
                    putLong("game_stamp", stamp)
                }
            }
        }
    }
    internal val access get() = OfflineAccess(policyStamp / 1_000_000, sp.getLong("offline_until", 0), periodsUntil,
        sp.getLong("received", 0), sp.getLong("elapsed", 0), sp.getInt("boot", -1),
        sp.getStringSet("offline_ids", null).orEmpty())

    fun applyPolicy(o: JSONObject, boot: Int) {
        if (o.has("game_offline")) saveGamePolicy(o.optBoolean("game_offline"), o.optLong("policy_us"))
        val list = o.optJSONArray("offline_ids") ?: JSONArray()
        val ids = buildSet { for (i in 0 until list.length()) list.optString(i).takeIf(::isVideoId)?.let { add(it) } }
        sp.edit().putLong("policy_us", o.optLong("policy_us"))
            .putLong("received", System.currentTimeMillis() / 1000)
            .putLong("elapsed", android.os.SystemClock.elapsedRealtime() / 1000)
            .putInt("boot", boot)
            .putLong("offline_until", o.optLong("offline_until")).putStringSet("offline_ids", ids)
            .putLong("periods_until", o.optLong("periods_until"))
            .putString("off_periods", o.optJSONArray("off_periods")?.toString())
            .putBoolean("autoplay", o.optBoolean("autoplay")).apply()
    }

    val watchedLog: String get() = sp.getString("watched_log", null) ?: "watched-offline.json"
    fun savePairing(base: String, credential: String, name: String) {
        sp.edit().clear().putString("server", base).putString("token", credential).putString("name", name)
            .putString("watched_log", "watched-${java.util.UUID.randomUUID()}.json").apply()
    }
    /** Ids of the videos saved with the heart, as last heard from the server (so the heart is right offline too). */
    var savedIds: Set<String>
        get() = sp.getStringSet("saved_ids", null).orEmpty()
        set(v) = sp.edit().putStringSet("saved_ids", v).apply()
}
