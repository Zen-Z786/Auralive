package com.auralive.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class RemoteAppConfig(
    val diamondToRupeeRate: Double = AppSettings.DEFAULT_DIAMOND_TO_RUPEE_RATE,
    val giftHostPercent: Double = 0.0,
    val giftAgencyPercent: Double = 0.0,
    val coinPrice99: Int = 0,
    val minWithdrawDiamonds: Int = AppSettings.DEFAULT_MIN_WITHDRAW_DIAMONDS,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val minAppVersion: String = "",
    val forceUpdateMessage: String = "",
    val playStoreLink: String = ""
)

/**
 * Holds remote admin settings fetched once per app open from Firestore (`appSettings/config`).
 * Falls back safely to defaults whenever Firestore is unreachable or the document does not exist.
 */
object AppSettings {

    const val DEFAULT_DIAMOND_TO_RUPEE_RATE = 100.0
    const val DEFAULT_MIN_WITHDRAW_DIAMONDS = 500

    var config by mutableStateOf(RemoteAppConfig())
        private set

    @Volatile
    private var hasFetchedOnce = false

    @Volatile
    private var hasAttemptedSignedIn = false

    private val loadMutex = Mutex()

    suspend fun loadOnce(context: Context, forceRefresh: Boolean = false) {
        val isSignedIn = FirebaseRoomRepository.currentAuthUid().isNotBlank()
        if (!forceRefresh) {
            if (hasFetchedOnce) return
            if (isSignedIn && hasAttemptedSignedIn) return
        }
        loadMutex.withLock {
            if (!forceRefresh) {
                if (hasFetchedOnce) return
                if (isSignedIn && hasAttemptedSignedIn) return
            }
            val fetched = runCatching {
                FirebaseRoomRepository.fetchAppSettingsConfig(context)
            }.getOrNull()
            if (fetched != null) {
                config = fetched
                hasFetchedOnce = true
            }
            if (isSignedIn) {
                hasAttemptedSignedIn = true
            }
        }
    }

    fun calculateSalaryRupees(diamonds: Int): Double {
        val safeDiamonds = diamonds.coerceAtLeast(0)
        val rate = config.diamondToRupeeRate.takeIf { it > 0.0 } ?: DEFAULT_DIAMOND_TO_RUPEE_RATE
        return ((safeDiamonds / rate) * 100.0).roundToInt() / 100.0
    }

    /**
     * Numeric semver comparison: returns true only when [currentVersion] is strictly older
     * than [minRequiredVersion] (e.g. 1.0.9 < 1.0.10 -> outdated; 1.0.10 < 1.0.9 -> false).
     */
    fun isAppOutdated(currentVersion: String, minRequiredVersion: String): Boolean {
        val cleanMin = minRequiredVersion.trim()
        if (cleanMin.isBlank()) return false
        val curParts = parseVersionParts(currentVersion)
        val minParts = parseVersionParts(cleanMin)
        if (minParts.all { it == 0 }) return false
        val maxLen = maxOf(curParts.size, minParts.size)
        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0 }
            val m = minParts.getOrElse(i) { 0 }
            if (c < m) return true
            if (c > m) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val clean = raw.trim().lowercase().removePrefix("v")
        if (clean.isBlank()) return listOf(0)
        return clean.split('.', '-', '_')
            .mapNotNull { seg ->
                seg.takeWhile { it.isDigit() }.toIntOrNull()
            }
            .ifEmpty { listOf(0) }
    }
}
