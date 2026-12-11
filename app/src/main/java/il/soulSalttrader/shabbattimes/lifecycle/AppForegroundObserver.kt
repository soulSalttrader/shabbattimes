package il.soulSalttrader.shabbattimes.lifecycle

import kotlinx.coroutines.flow.Flow

/**
 * Whether the app has something on screen.
 * Emits the current value on collection, then only changes.
 * */
interface AppForegroundObserver {
    val isInForeground: Flow<Boolean>
}
