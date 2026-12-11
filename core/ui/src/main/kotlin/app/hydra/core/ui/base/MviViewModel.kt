package app.hydra.core.ui.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Unidirectional base ViewModel (§32).
 *
 * One immutable [StateFlow] out, one [Channel] of one-shot effects out. Rotation replays neither,
 * because effects are consumed once.
 */
public abstract class MviViewModel<S : Any, E : Any, F : Any>(
    initial: S,
) : ViewModel() {
    private val _state = MutableStateFlow(initial)

    /** Current screen state. */
    public val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<F>(Channel.BUFFERED)

    /** One-shot navigation, snackbar and permission effects. */
    public val effects = _effects.receiveAsFlow()

    /** Reduces the current state. */
    protected fun reduce(block: S.() -> S) {
        _state.update(block)
    }

    /** Sends a one-shot effect. */
    protected fun emit(effect: F) {
        viewModelScope.launch { _effects.send(effect) }
    }

    /** Handles a user intent. */
    public abstract fun onEvent(event: E)
}
