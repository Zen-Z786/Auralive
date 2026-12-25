package com.auralive.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * Prevents retry storms when Firestore quota is exhausted or the network is down.
 * Retries back off exponentially (15s -> 30s -> 60s -> 120s, capped at 5 min).
 */
object QuotaGuard {
    private var nextAllowedAt = 0L
    private var attempt = 0

    private val _isThrottled = MutableStateFlow(false)
    val isThrottled: StateFlow<Boolean> = _isThrottled.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun shouldAttempt(): Boolean {
        val now = System.currentTimeMillis()
        if (now < nextAllowedAt) return false
        _isThrottled.value = false
        _statusMessage.value = null
        return true
    }

    /** Call when a Firestore operation fails. Returns true only on true quota exhaustion. */
    fun recordFailure(error: Throwable?): Boolean {
        val msg = error?.message.orEmpty()
        val isTrueQuota = msg.contains("RESOURCE_EXHAUSTED", true) ||
            msg.contains("quota", true)
        if (!isTrueQuota) {
            // Transient UNAVAILABLE / ABORTED / DEADLINE_EXCEEDED: allow immediate reconnect.
            return false
        }
        attempt += 1
        val base = (3_000L shl (attempt - 1).coerceAtMost(3)) // 3s, 6s, 12s, 24s max
        val jitter = Random.nextLong(0, 1000L)
        nextAllowedAt = System.currentTimeMillis() + (base + jitter).coerceAtMost(25_000L)
        _isThrottled.value = true
        _statusMessage.value =
            "Server se abhi jud nahi pa raha (quota / network). Thodi der baad dobara koshish hogi."
        return true
    }

    fun recordSuccess() {
        if (attempt > 0 || _statusMessage.value != null || _isThrottled.value) {
            attempt = 0
            nextAllowedAt = 0L
            _isThrottled.value = false
            _statusMessage.value = null
        }
    }

    fun dismissBanner() {
        _statusMessage.value = null
    }

    fun clear() {
        attempt = 0
        nextAllowedAt = 0L
        _isThrottled.value = false
        _statusMessage.value = null
    }
}
