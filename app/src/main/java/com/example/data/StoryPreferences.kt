package com.example.data

import android.content.Context
import android.content.SharedPreferences

class StoryPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadStory(defaultStory: String): String {
        return prefs.getString(KEY_STORY, null) ?: defaultStory
    }

    fun saveStory(story: String) {
        prefs.edit().putString(KEY_STORY, story).apply()
    }

    fun loadStyle(): AnimationStyle {
        val saved = prefs.getString(KEY_STYLE, AnimationStyle.STYLE_2D.id)
        return AnimationStyle.entries.firstOrNull { it.id == saved } ?: AnimationStyle.STYLE_2D
    }

    fun saveStyle(style: AnimationStyle) {
        prefs.edit().putString(KEY_STYLE, style.id).apply()
    }

    fun loadDuration(): VideoDuration {
        val saved = prefs.getInt(KEY_DURATION_MIN, VideoDuration.ONE_MIN.minutes)
        return VideoDuration.entries.firstOrNull { it.minutes == saved } ?: VideoDuration.ONE_MIN
    }

    fun saveDuration(duration: VideoDuration) {
        prefs.edit().putInt(KEY_DURATION_MIN, duration.minutes).apply()
    }

    companion object {
        private const val PREFS_NAME = "diamondclip_studio_prefs"
        private const val KEY_STORY = "story"
        private const val KEY_STYLE = "style"
        private const val KEY_DURATION_MIN = "duration_minutes"
    }
}
