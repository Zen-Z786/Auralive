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

    /** Call when a Firestore operation fails. Returns true if this was a quota/network error. */
    fun recordFailure(error: Throwable?): Boolean {
        val msg = error?.message.orEmpty()
        val isQuota = msg.contains("RESOURCE_EXHAUSTED", true) ||
            msg.contains("quota", true) ||
            msg.contains("UNAVAILABLE", true) ||
            msg.contains("DEADLINE_EXCEEDED", true)
        if (!isQuota) return false
        attempt += 1
        val base = (15_000L shl (attempt - 1).coerceAtMost(4)) // 15s, 30s, 60s, 120s, 240s
        val jitter = Random.nextLong(0, 3000L)
        nextAllowedAt = System.currentTimeMillis() + (base + jitter).coerceAtMost(300_000L)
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
