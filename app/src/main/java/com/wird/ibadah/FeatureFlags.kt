package com.wird.ibadah

/**
 * Compile-time feature switches allowing disabled sections to remain fully intact in code
 * while being completely hidden and unreachable across the app at runtime.
 *
 * To re-enable either section independently, flip its constant to `true` and rebuild.
 */
object FeatureFlags {
    const val ACHIEVEMENTS_ENABLED: Boolean = false
    const val DAILY_PLAN_ENABLED: Boolean = false
}
