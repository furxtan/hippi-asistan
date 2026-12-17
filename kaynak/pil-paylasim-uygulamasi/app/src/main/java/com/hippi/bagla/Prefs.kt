package com.hippi.bagla

import android.content.Context
import android.os.Build

/** Ayarlar. Token/sır yalnız cihazın kendi depolamasında tutulur. */
class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("hippi", Context.MODE_PRIVATE)
    var deviceName: String
        get() = p.getString("name", null) ?: Build.MODEL
        set(v) = p.edit().putString("name", v).apply()
    /** true: SIM'li telefon (ağ geçidi) */
    var gateway: Boolean
        get() = p.getBoolean("gw", false)
        set(v) = p.edit().putBoolean("gw", v).apply()
    /** Ortak eşleşme parolası (tüm cihazlarda aynı) */
    var secret: String
        get() = p.getString("secret", "") ?: ""
        set(v) = p.edit().putString("secret", v).apply()
    /** Virgülle ayrılmış eş adresleri: <YEREL_IP>,100.x.y.z */
    var peers: String
        get() = p.getString("peers", "") ?: ""
        set(v) = p.edit().putString("peers", v).apply()
    var nearby: Boolean
        get() = p.getBoolean("nearby", true)
        set(v) = p.edit().putBoolean("nearby", v).apply()
}
