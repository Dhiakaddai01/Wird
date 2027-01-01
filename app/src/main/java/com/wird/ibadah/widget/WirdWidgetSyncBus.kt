package com.wird.ibadah.widget

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Lightweight in-process bus notifying the active ViewModel whenever a Home Screen widget
 * mutates persisted repository data (dhikr counts, dua readings, or favorite verses).
 */
object WirdWidgetSyncBus {
    private val _events = MutableSharedFlow<Long>(extraBufferCapacity = 16)
    val events: SharedFlow<Long> = _events.asSharedFlow()

    fun notifyChanged() {
        _events.tryEmit(System.nanoTime())
    }
}
