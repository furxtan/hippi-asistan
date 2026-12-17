package com.hippi.bagla

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Açılışta ve BT bağlan/kop olaylarında servisi başlatır / pili yayınlar. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (!SyncService.running) runCatching { SyncService.start(c) } else SyncService.publishBattery(c)
    }
}
