package app.materialdrive.core.map

const val AUTO_FOLLOW_MS = 15_000L

fun shouldFollow(lastGestureMs: Long?, nowMs: Long, autoResume: Boolean): Boolean =
    lastGestureMs == null || (autoResume && nowMs - lastGestureMs >= AUTO_FOLLOW_MS)
