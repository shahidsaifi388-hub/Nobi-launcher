package com.nobi.launcher.search

import com.nobi.launcher.apps.AppEntry

object AppSearch {
    /** Case-insensitive; names that start with the query come first. */
    fun filter(apps: List<AppEntry>, query: String): List<AppEntry> {
        val q = query.trim()
        val sorted = apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        if (q.isEmpty()) return sorted
        return sorted.filter { it.label.contains(q, ignoreCase = true) }
            .sortedByDescending { it.label.startsWith(q, ignoreCase = true) }
    }
}
