package com.agle.app.guard

import android.content.Context

data class Platform(val name: String, val packages: List<String>)

object Platforms {

    val all = listOf(
        Platform("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b")),
        Platform("Messenger", listOf("com.facebook.orca", "com.facebook.mlite")),
        Platform("Facebook", listOf("com.facebook.katana", "com.facebook.lite")),
        Platform("Instagram", listOf("com.instagram.android", "com.instagram.lite")),
        Platform("Telegram", listOf("org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram")),
        Platform("imo", listOf("com.imo.android.imoim", "com.imo.android.imous")),
        Platform("Viber", listOf("com.viber.voip")),
        Platform("Signal", listOf("org.thoughtcrime.securesms")),
        Platform("Snapchat", listOf("com.snapchat.android")),
        Platform("TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
        Platform("X (Twitter)", listOf("com.twitter.android")),
        Platform("LINE", listOf("jp.naver.line.android")),
        Platform("WeChat", listOf("com.tencent.mm")),
        Platform("SMS", listOf("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms")),
        Platform("Discord", listOf("com.discord")),
        Platform("Skype", listOf("com.skype.raider")),
        Platform("Email (Gmail)", listOf("com.google.android.gm"))
    )

    private const val PREFS = "agle_prefs"
    private const val KEY_DISABLED = "disabled_platforms"

    /** Platforms the user switched off. Everything is on by default. */
    fun disabled(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_DISABLED, emptySet()) ?: emptySet()

    fun saveEnabled(context: Context, enabledNames: Set<String>) {
        val off = all.map { it.name }.toSet() - enabledNames
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_DISABLED, off).apply()
    }

    fun enabledCount(context: Context): Int = all.size - disabled(context).size

    /** Returns the platform's name if this package is watched and switched on, otherwise null. */
    fun watchedName(context: Context, packageName: String): String? {
        val p = all.firstOrNull { packageName in it.packages } ?: return null
        return if (p.name in disabled(context)) null else p.name
    }
}