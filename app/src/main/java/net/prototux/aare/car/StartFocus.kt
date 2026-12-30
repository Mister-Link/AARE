package net.prototux.aare.car

/**
 * Getting the car to show the projection at the start of a session. Some setups (a Nissan behind a
 * wireless adapter) connect, answer the audio requests and now and then ignore the request to show
 * the projection, or answer that they keep their own screen: the driver then had to pick Android
 * Auto in the car's menu. So keep asking until the car has shown the projection once, for up to
 * [WINDOW_MS]. After that first time the car's own screen is the driver's choice, and is left alone.
 */
internal object StartFocus {
    /** The first asks come quickly: most late answers do too. */
    const val QUICK_ASKS = 3
    const val QUICK_MS = 3_000L
    const val SLOW_MS = 5_000L
    const val WINDOW_MS = 120_000L

    /** Whether to ask (again), [sinceStartMs] after the session's video first started. */
    fun shouldAsk(shownOnce: Boolean, sinceStartMs: Long): Boolean = !shownOnce && sinceStartMs < WINDOW_MS

    /** How long to give the car after the [asks]-th repeated request. */
    fun waitAfter(asks: Int): Long = if (asks < QUICK_ASKS) QUICK_MS else SLOW_MS
}
