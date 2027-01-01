package com.family.kidview

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Whether watching is allowed right now.
 *
 * The server sends the times watching is off over the next week (schedules plus any
 * parent override). We keep that list so bedtime still works when the device is offline.
 */
object Watching {

    private fun boot(ctx: Context) = android.provider.Settings.Global.getInt(
        ctx.contentResolver, android.provider.Settings.Global.BOOT_COUNT, -1)

    /** Reject late responses from an older request or another pairing. */
    @Synchronized
    fun save(ctx: Context, o: JSONObject, api: Api): Boolean {
        val p = Prefs(ctx)
        if (api.token == null || api.token != p.token || o.optLong("policy_us") < p.policyStamp) return false
        p.applyPolicy(o, boot(ctx))
        return true
    }

    private fun time(ctx: Context, grant: OfflineAccess) =
        grant.time(System.currentTimeMillis() / 1000, android.os.SystemClock.elapsedRealtime() / 1000, boot(ctx))

    fun permitted(ctx: Context): Set<String> {
        val p = Prefs(ctx)
        if (p.token == null || periods(p) == null) return emptySet()
        val grant = p.access
        return grant.validIds(time(ctx, grant))
    }

    /** Local games don't need a downloaded video, but use the same offline deadline. */
    fun offlineTimeLeft(ctx: Context): Boolean {
        val grant = Prefs(ctx).access
        return grant.validAt(time(ctx, grant))
    }

    private fun periods(p: Prefs): List<LongArray>? = runCatching {
        val arr = JSONArray(p.offPeriods ?: return null)
        List(arr.length()) { i -> arr.getJSONArray(i).let { longArrayOf(it.getLong(0), it.getLong(1)) } }
    }.getOrNull()

    fun pausedNow(ctx: Context): Boolean {
        val p = Prefs(ctx)
        val now = time(ctx, p.access) ?: return true
        if (now >= p.periodsUntil) return true
        return periods(p)?.any { now >= it[0] && now < it[1] } ?: true
    }

    fun backAt(ctx: Context): Long? {
        val p = Prefs(ctx)
        val now = time(ctx, p.access) ?: return null
        val end = periods(p)?.firstOrNull { now >= it[0] && now < it[1] }?.get(1) ?: return null
        return end.takeIf { it < p.periodsUntil }
    }

    /** "Back at 7:00 AM", "Back tomorrow at 7:00 AM", "Back on Saturday at 9:00 AM". */
    fun backText(backAt: Long?): String {
        if (backAt == null) return "See you later!"
        val date = Date(backAt * 1000)
        val clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(date)
        fun midnight(d: Date): Long {
            val c = Calendar.getInstance()
            c.setTime(d)
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }
        return when (Math.round((midnight(date) - midnight(Date())) / 86_400_000.0)) {
            0L -> "Back at $clock"
            1L -> "Back tomorrow at $clock"
            else -> "Back on ${SimpleDateFormat("EEEE", Locale.getDefault()).format(date)} at $clock"
        }
    }
}
