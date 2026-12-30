package com.auralive.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

enum class GiftMediaType {
    NONE,
    SVGA,
    MP4,
    IMAGE
}

data class RoomGift(
    val id: String,
    val name: String,
    val priceDiamonds: Int,
    val emoji: String,
    val mediaType: GiftMediaType,
    val mediaUrl: String? = null,
    val accentColors: List<Long> = listOf(0xFF9333EA, 0xFFEC4899),
    val isHidden: Boolean = false,
    val priceType: String = "diamonds",
    val giftType: String = "normal",
    val isFullScreen: Boolean = false,
    val previewUrl: String? = null
)

object RoomGiftCatalog {
    private val builtInGifts: List<RoomGift> = listOf(
        RoomGift(
            id = "gift_rose",
            name = "Red Rose",
            priceDiamonds = 10,
            emoji = "🌹",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/red_rose.svga",
            accentColors = listOf(0xFFF43F5E, 0xFFFB7185)
        ),
        RoomGift(
            id = "gift_heart",
            name = "Dil Se",
            priceDiamonds = 25,
            emoji = "💖",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/dil_se.svga",
            accentColors = listOf(0xFFEC4899, 0xFFF43F5E)
        ),
        RoomGift(
            id = "gift_mic",
            name = "Golden Mic",
            priceDiamonds = 60,
            emoji = "🎤",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/golden_mic.svga",
            accentColors = listOf(0xFF8B5CF6, 0xFFF59E0B)
        ),
        RoomGift(
            id = "gift_crown",
            name = "King Crown",
            priceDiamonds = 100,
            emoji = "👑",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/king_crown.svga",
            accentColors = listOf(0xFFFACC15, 0xFFF97316)
        ),
        RoomGift(
            id = "gift_rocket",
            name = "Rocket",
            priceDiamonds = 200,
            emoji = "🚀",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/rocket.svga",
            accentColors = listOf(0xFF2563EB, 0xFFEC4899)
        ),
        RoomGift(
            id = "gift_castle",
            name = "Castle",
            priceDiamonds = 350,
            emoji = "🏰",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/castle.svga",
            accentColors = listOf(0xFF7C3AED, 0xFFF97316)
        ),
        RoomGift(
            id = "gift_sports_car",
            name = "Sports Car",
            priceDiamonds = 500,
            emoji = "🏎️",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/sports_car.svga",
            accentColors = listOf(0xFF06B6D4, 0xFF9333EA)
        ),
        RoomGift(
            id = "gift_fire",
            name = "Fire",
            priceDiamonds = 800,
            emoji = "🔥",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gifts/fire.svga",
            accentColors = listOf(0xFFEF4444, 0xFFFACC15)
        ),
        RoomGift(
            id = "gift_supercar_mp4",
            name = "Neon Supercar (MP4)",
            priceDiamonds = 500,
            emoji = "🚘",
            mediaType = GiftMediaType.MP4,
            mediaUrl = "gift_supercar.mp4",
            accentColors = listOf(0xFF06B6D4, 0xFF9333EA)
        ),
        RoomGift(
            id = "gift_phoenix_mp4",
            name = "Royal Phoenix (MP4)",
            priceDiamonds = 800,
            emoji = "🦅",
            mediaType = GiftMediaType.MP4,
            mediaUrl = "gift_phoenix.mp4",
            accentColors = listOf(0xFFEF4444, 0xFFFACC15)
        )
    )

    @Volatile
    private var dynamicGifts: List<RoomGift> = emptyList()

    @Volatile
    private var adminGifts: List<RoomGift> = emptyList()

    var catalogRevision by mutableIntStateOf(0)
        private set

    val allGifts: List<RoomGift>
        get() = (builtInGifts + dynamicGifts + adminGifts).distinctBy { it.id }

    val gifts: List<RoomGift>
        get() = allGifts.filter { !it.isHidden }

    fun visibleGifts(ownedItemIds: Set<String> = emptySet()): List<RoomGift> {
        return allGifts.filter { !it.isHidden || ownedItemIds.contains(it.id) }
    }

    fun giftById(id: String?): RoomGift? {
        if (id.isNullOrBlank()) return null
        return allGifts.firstOrNull { it.id == id }
    }

    fun mergeRemoteGifts(items: List<R2CatalogItem>) {
        dynamicGifts = items
            .filter { it.category == "gift" }
            .map { item ->
                val cleanUrl = item.url.trim().substringBefore('?').substringBefore('#').lowercase()
                val type = when {
                    item.mediaType.equals("svga", true) || cleanUrl.endsWith(".svga") -> GiftMediaType.SVGA
                    item.mediaType.equals("video", true) ||
                        item.mediaType.equals("mp4", true) ||
                        cleanUrl.endsWith(".mp4") ||
                        cleanUrl.endsWith(".webm") ||
                        cleanUrl.endsWith(".mov") ||
                        cleanUrl.endsWith(".m4v") -> GiftMediaType.MP4
                    else -> GiftMediaType.IMAGE
                }
                RoomGift(
                    id = item.id,
                    name = item.name,
                    priceDiamonds = item.priceDiamonds,
                    emoji = if (item.isHidden) "👑" else "🎁",
                    mediaType = type,
                    mediaUrl = item.url,
                    accentColors = if (item.isHidden) {
                        listOf(0xFFFACC15, 0xFFEC4899)
                    } else {
                        listOf(0xFF9333EA, 0xFFEC4899)
                    },
                    isHidden = item.isHidden
                )
            }
        catalogRevision++
    }

    fun mergeAdminGifts(items: List<AdminShopItemRecord>) {
        adminGifts = items
            .filter { it.isActive && it.category.equals("gift", ignoreCase = true) && it.fileUrl.isNotBlank() }
            .map { item ->
                val cleanUrl = item.fileUrl.trim().substringBefore('?').substringBefore('#').lowercase()
                val fmt = item.animationFormat.trim().lowercase()
                val type = when {
                    fmt == "svga" || cleanUrl.endsWith(".svga") -> GiftMediaType.SVGA
                    fmt == "mp4" || fmt == "video" ||
                        cleanUrl.endsWith(".mp4") || cleanUrl.endsWith(".webm") ||
                        cleanUrl.endsWith(".mov") || cleanUrl.endsWith(".m4v") -> GiftMediaType.MP4
                    else -> GiftMediaType.IMAGE
                }
                val isHiddenItem = !item.visibleInShop
                val giftTier = item.giftType.trim().lowercase()
                RoomGift(
                    id = "admin_${item.id}",
                    name = item.name,
                    priceDiamonds = item.price.coerceAtLeast(1),
                    emoji = when (giftTier) {
                        "palace" -> "🏰"
                        "premium" -> "👑"
                        else -> if (isHiddenItem) "👑" else "🎁"
                    },
                    mediaType = type,
                    mediaUrl = item.fileUrl.trim(),
                    accentColors = when (giftTier) {
                        "palace" -> listOf(0xFFFACC15, 0xFFEF4444)
                        "premium" -> listOf(0xFF9333EA, 0xFFF59E0B)
                        else -> listOf(0xFF9333EA, 0xFFEC4899)
                    },
                    isHidden = isHiddenItem,
                    priceType = item.priceType.ifBlank { "diamonds" },
                    giftType = giftTier.ifBlank { "normal" },
                    isFullScreen = item.fullScreen,
                    previewUrl = item.previewUrl.ifBlank { null }
                )
            }
        catalogRevision++
    }
}
