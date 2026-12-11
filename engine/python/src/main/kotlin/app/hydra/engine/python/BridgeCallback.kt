package app.hydra.engine.python

/**
 * Callback object handed to Python as a Java object (§38.2).
 *
 * Chaquopy exposes it as a `PyObject`; the Python progress hook calls `onEvent(json)` at most four
 * times a second per job.
 */
public interface BridgeCallback {
    /** Receives one JSON event. Must not block. */
    public fun onEvent(json: String)
}
