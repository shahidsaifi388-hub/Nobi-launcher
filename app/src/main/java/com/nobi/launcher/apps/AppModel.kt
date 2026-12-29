package com.nobi.launcher.apps

data class AppEntry(val label: String, val packageName: String, val activity: String) {
    val id get() = "$packageName/$activity"
}

/** A saved drawing that opens an app. [lat] shapes get harder with every use in a day. */
data class ShapeLink(val appId: String, val shape: String, val lat: Boolean = false)
