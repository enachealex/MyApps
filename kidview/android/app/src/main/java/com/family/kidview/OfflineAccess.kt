package com.family.kidview

/** Keep server time while disconnected. Clock changes may shorten a grant but cannot extend it
 * within a boot. After a restart the wall clock must still be at or past the sync time. */
internal data class OfflineAccess(
    val issued: Long, val until: Long, val horizon: Long, val received: Long,
    val elapsed: Long, val boot: Int, val ids: Set<String>
) {
    fun time(wall: Long, uptime: Long, currentBoot: Int): Long? {
        if (issued <= 0 || received <= 0 || wall < received) return null
        val running = if (currentBoot == boot) uptime - elapsed else 0
        if (running < 0) return null
        return issued + maxOf(wall - received, running)
    }

    fun validAt(now: Long?): Boolean =
        now != null && now >= issued && now < until && now < horizon && until - issued <= 7 * 86400

    fun validIds(now: Long?): Set<String> = if (validAt(now)) ids else emptySet()
}
