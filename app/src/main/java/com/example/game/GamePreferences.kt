package com.example.game

import android.content.Context

class GamePreferences(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  var bestScore: Int
    get() = prefs.getInt(KEY_BEST_SCORE, 0)
    set(value) {
      prefs.edit().putInt(KEY_BEST_SCORE, value).apply()
    }

  var totalHorns: Int
    get() = prefs.getInt(KEY_TOTAL_HORNS, 0)
    set(value) {
      prefs.edit().putInt(KEY_TOTAL_HORNS, value).apply()
    }

  var soundEnabled: Boolean
    get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
    set(value) {
      prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()
    }

  companion object {
    private const val PREFS_NAME = "tebas_senja_prefs"
    private const val KEY_BEST_SCORE = "best_score"
    private const val KEY_TOTAL_HORNS = "total_horns"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
  }
}
