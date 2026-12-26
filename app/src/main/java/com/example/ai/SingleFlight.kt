package com.example.ai

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Makes callers that ask for the same thing at the same time share one response.
 *
 * The Gemini free tier is rate limited, so a second identical request for one screen
 * is not a retry, it is wasted quota. The first caller runs [block]; everyone else
 * waits for that same result (or its failure) instead of sending another request.
 *
 * Failures are shared too: a joined caller re-throws the owner's exception, and the
 * key is released before that happens so a later, deliberate retry starts fresh.
 */
object SingleFlight {

    private val mutex = Mutex()
    private val inFlight = HashMap<String, CompletableDeferred<Any?>>()

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> run(key: String, block: suspend () -> T): T {
        var joined: CompletableDeferred<Any?>? = null
        val owner = CompletableDeferred<Any?>()
        mutex.withLock {
            val existing = inFlight[key]
            if (existing != null) {
                joined = existing
            } else {
                inFlight[key] = owner
            }
        }

        val existing = joined
        if (existing != null) {
            return existing.await() as T
        }

        try {
            val result = block()
            owner.complete(result)
            return result
        } catch (t: Throwable) {
            owner.completeExceptionally(t)
            throw t
        } finally {
            mutex.withLock {
                if (inFlight[key] === owner) inFlight.remove(key)
            }
        }
    }

    suspend fun inFlightCount(): Int = mutex.withLock { inFlight.size }
}
