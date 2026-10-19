package com.alexmollard.launcher.tram

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.alexmollard.launcher.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Stable class TramState(private val repository: TramRepository, private val scope: CoroutineScope) {
    var stops by mutableStateOf(emptyList<TramStop>())
        private set
    var snapshots by mutableStateOf(emptyMap<String, TramSnapshot?>())
        private set
    var errors by mutableStateOf(emptySet<String>())
        private set
    var checking by mutableStateOf(false)
        private set
    var now by mutableLongStateOf(System.currentTimeMillis())
        private set
    private val mutex = Mutex()
    private val attempts = mutableMapOf<String, Long>()
    fun configure(value: List<TramStop>) {
        stops = value
        snapshots = value.associate { stop ->
            val current = snapshots[stop.key]
            val cached = repository.cached(stop)
            stop.key to if ((current?.fetchedAt ?: 0) >= (cached?.fetchedAt ?: 0)) current else cached
        }
        errors = errors.intersect(value.map { it.key }.toSet())
    }
    suspend fun refresh(force: Boolean = false) = mutex.withLock {
        checking = true
        now = System.currentTimeMillis()
        try {
            for (stop in stops.toList()) {
                if (!force && !TramRules.refreshDue(attempts[stop.key] ?: snapshots[stop.key]?.fetchedAt ?: 0, now)) continue
                attempts[stop.key] = now
                try {
                    val result = repository.departures(stop)
                    if (stops.any { it.key == stop.key }) {
                        snapshots = snapshots + (stop.key to result)
                        errors = errors - stop.key
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { errors = errors + stop.key }
            }
        } finally { checking = false; now = System.currentTimeMillis() }
    }
    fun refreshNow() { scope.launch { refresh(true) } }
}

/** State outlives lazy rows; polling pauses when the launcher is backgrounded or Trams is hidden. */
@Composable fun rememberTramState(activity: MainActivity, stops: List<TramStop>, enabled: Boolean): TramState {
    val scope = rememberCoroutineScope()
    val state = remember(activity) { TramState(TramRepository(activity), scope) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(stops, enabled, lifecycle) {
        state.configure(stops)
        if (enabled && stops.isNotEmpty()) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            state.configure(stops)
            while (isActive) { state.refresh(); delay(1_000) }
        }
    }
    return state
}
