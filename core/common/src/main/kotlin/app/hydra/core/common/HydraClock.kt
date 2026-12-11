package app.hydra.core.common

/** Wall-clock abstraction. Timestamps are epoch milliseconds UTC (§54). */
public interface HydraClock {
    public fun nowMillis(): Long
}

/** Production clock. */
public class SystemHydraClock : HydraClock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
