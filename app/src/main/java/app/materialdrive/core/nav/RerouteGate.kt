package app.materialdrive.core.nav

/**
 * Limits automatic reroutes so a flaky GPS can't burn the routing quota:
 * at least [minIntervalMs] between granted requests and at most [maxPerHour] in any hour.
 */
class RerouteGate(
    private val minIntervalMs: Long = 15_000,
    private val maxPerHour: Int = 20,
    private val now: () -> Long,
) {
    private val grants = ArrayDeque<Long>()

    fun tryAcquire(): Boolean {
        val t = now()
        grants.lastOrNull()?.let { if (t - it < minIntervalMs) return false }
        while (grants.isNotEmpty() && t - grants.first() >= HOUR_MS) grants.removeFirst()
        if (grants.size >= maxPerHour) return false
        grants.addLast(t)
        return true
    }

    private companion object {
        const val HOUR_MS = 3_600_000L
    }
}
