package com.palnote.diary.data

import java.util.Locale

// Pages are in the order of their keys. A key starts with the day, so a page belongs where its day fits. A page that
// the user moved has a key between those of its neighbours, and all others keep theirs.

fun orderKey(day: String, time: Long, pageId: String) = orderKey(day, "%015d".format(Locale.ROOT, time), pageId)

/** Diaries and backups of older versions have only [time] as their key. */
fun orderKey(day: String, time: String, pageId: String) = "$day $time $pageId"

/** A key for a page after [low] and before [high]. Null stands for the start and the end of the book. No two pages get the same. */
fun keyBetween(low: String?, high: String?, pageId: String): String {
    val own = " " + pageId.take(8)
    // A space comes before every day.
    val start = low ?: " "
    if (high == null || !high.startsWith(start)) return start + "5" + own
    val rest = high.removePrefix(start)
    require(rest.any { it > '0' }) { "No place between two equal keys" }
    val zeros = rest.takeWhile { it == '0' }
    val half = (rest[zeros.length].coerceAtMost('9') - '0') / 2
    return start + zeros + (if (half == 0) "05" else "$half") + own
}
