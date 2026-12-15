package com.example.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.example.MainActivity
import com.example.R
import com.example.sync.AutoFeaturesSyncManager

/**
 * Android Quick Settings Tile ("Instant Sher") for Android 7.0+ (API 24+).
 * Displays the latest auto-updated daily/trending poet and opens the verse in Kavya Setu
 * with 1-tap instant audio recitation or clipboard copy.
 */
class KavyaQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val snap = AutoFeaturesSyncManager.getQuickTileVerse(this)
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_QUICK_SHER, true)
            if (snap.shayariId.isNotBlank()) {
                putExtra("shayari_id", snap.shayariId)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = PendingIntent.getActivity(
                this,
                8811,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        val snap = AutoFeaturesSyncManager.getQuickTileVerse(this)
        tile.state = Tile.STATE_ACTIVE
        tile.label = getString(R.string.qs_tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = snap.author.take(24)
        }
        tile.contentDescription = "Kavya Setu Instant Sher by ${snap.author}"
        tile.updateTile()
    }

    companion object {
        private const val TAG = "KavyaQuickTileService"
        const val EXTRA_OPEN_QUICK_SHER = "extra_open_quick_sher"

        fun requestTileUpdate(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestListeningState(
                        context.applicationContext,
                        ComponentName(context.applicationContext, KavyaQuickTileService::class.java)
                    )
                }.onFailure { e ->
                    Log.d(TAG, "Tile update skipped: ${e.message}")
                }
            }
        }
    }
}
