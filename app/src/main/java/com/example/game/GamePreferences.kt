package com.example.game

import android.content.Context

class GamePreferences(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  var bestScore: Int
    get() = prefs.getInt(KEY_BEST_SCORE, 0)
    set(value) {
      prefs.edit().putInt(KEY_BEST_SCORE, value).apply()
    }

  var garageBarrels: Int
    get() = prefs.getInt(KEY_GARAGE_BARRELS, 0)
    set(value) {
      prefs.edit().putInt(KEY_GARAGE_BARRELS, value).apply()
    }

  var soundEnabled: Boolean
    get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
    set(value) {
      prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()
    }

  var upgrades: UpgradeLevels
    get() = UpgradeLevels(
      tank = prefs.getInt(KEY_UPG_TANK, 0),
      thick = prefs.getInt(KEY_UPG_THICK, 0),
      sticky = prefs.getInt(KEY_UPG_STICKY, 0),
      magnet = prefs.getInt(KEY_UPG_MAGNET, 0),
      lights = prefs.getInt(KEY_UPG_LIGHTS, 0),
    )
    set(value) {
      prefs.edit()
        .putInt(KEY_UPG_TANK, value.tank)
        .putInt(KEY_UPG_THICK, value.thick)
        .putInt(KEY_UPG_STICKY, value.sticky)
        .putInt(KEY_UPG_MAGNET, value.magnet)
        .putInt(KEY_UPG_LIGHTS, value.lights)
        .apply()
    }

  companion object {
    private const val PREFS_NAME = "balap_oli_prefs"
    private const val KEY_BEST_SCORE = "best_score"
    private const val KEY_GARAGE_BARRELS = "garage_barrels"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_UPG_TANK = "upg_tank"
    private const val KEY_UPG_THICK = "upg_thick"
    private const val KEY_UPG_STICKY = "upg_sticky"
    private const val KEY_UPG_MAGNET = "upg_magnet"
    private const val KEY_UPG_LIGHTS = "upg_lights"
  }
}
