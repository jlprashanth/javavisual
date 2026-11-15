package com.javavisual.app.ui.nav

import kotlinx.serialization.Serializable

@Serializable
object LearnRoute

@Serializable
object LabRoute

/** Opened from the top bar of Learn. No bottom bar. */
@Serializable
object SettingsRoute

/** No bottom bar. The phases are states of the screen, not routes. */
@Serializable
data class LessonRoute(val lessonId: String)
