package com.wird.ibadah.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex

/**
 * In-process synchronization bus ensuring that shares and dhikr updates written
 * by any Activity/ViewModel instance (e.g. multi-window, floating share window,
 * or rapid sequential share intents) are immediately reflected in every live screen
 * without restarting the app.
 */
object WirdSyncBus {
    val sharesMutex = Mutex()
    val dhikrMutex = Mutex()

    private val _sharesChanged = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val sharesChanged = _sharesChanged.asSharedFlow()

    private val _dhikrChanged = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val dhikrChanged = _dhikrChanged.asSharedFlow()

    fun notifySharesChanged() {
        _sharesChanged.tryEmit(Unit)
    }

    fun notifyDhikrChanged() {
        _dhikrChanged.tryEmit(Unit)
    }
}
