package com.alexmollard.launcher.content

/** Partial/failed refreshes use a short backoff, never the successful edition freshness window. */
internal fun readingRefreshDue(now: Long, lastSuccess: Long, lastAttempt: Long, stale: Boolean, matchingSources: Boolean): Boolean {
    if (!matchingSources) return true
    val previous = if (stale) lastAttempt else lastSuccess
    val interval = if (stale) 30_000L else 30 * 60_000L
    return previous == 0L || now < previous || now - previous >= interval
}
