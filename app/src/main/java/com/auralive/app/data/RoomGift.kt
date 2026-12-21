package com.auralive.app.data

enum class GiftMediaType {
    NONE,
    SVGA,
    MP4
}

data class RoomGift(
    val id: String,
    val name: String,
    val priceDiamonds: Int,
    val emoji: String,
    val mediaType: GiftMediaType,
    val mediaUrl: String? = null,
    val accentColors: List<Long> = listOf(0xFF9333EA, 0xFFEC4899)
)

object RoomGiftCatalog {
    val gifts: List<RoomGift> = listOf(
        RoomGift(
            id = "gift_rose",
            name = "Red Rose",
            priceDiamonds = 10,
            emoji = "🌹",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gift_rose.svga",
            accentColors = listOf(0xFFF43F5E, 0xFFFB7185)
        ),
        RoomGift(
            id = "gift_heart",
            name = "Dil Se",
            priceDiamonds = 25,
            emoji = "💖",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gift_heart.svga",
            accentColors = listOf(0xFFEC4899, 0xFFF43F5E)
        ),
        RoomGift(
            id = "gift_mic",
            name = "Golden Mic",
            priceDiamonds = 60,
            emoji = "🎤",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gift_mic.svga",
            accentColors = listOf(0xFF8B5CF6, 0xFFF59E0B)
        ),
        RoomGift(
            id = "gift_crown",
            name = "King Crown",
            priceDiamonds = 100,
            emoji = "👑",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gift_crown.svga",
            accentColors = listOf(0xFFFACC15, 0xFFF97316)
        ),
        RoomGift(
            id = "gift_rocket",
            name = "Space Rocket",
            priceDiamonds = 200,
            emoji = "🚀",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gift_rocket.svga",
            accentColors = listOf(0xFF2563EB, 0xFFEC4899)
        ),
        RoomGift(
            id = "gift_castle",
            name = "Dream Castle",
            priceDiamonds = 350,
            emoji = "🏰",
            mediaType = GiftMediaType.SVGA,
            mediaUrl = "gift_castle.svga",
            accentColors = listOf(0xFF7C3AED, 0xFFF97316)
        ),
        RoomGift(
            id = "gift_supercar_mp4",
            name = "Neon Supercar",
            priceDiamonds = 500,
            emoji = "🏎️",
            mediaType = GiftMediaType.MP4,
            mediaUrl = "gift_supercar.mp4",
            accentColors = listOf(0xFF06B6D4, 0xFF9333EA)
        ),
        RoomGift(
            id = "gift_phoenix_mp4",
            name = "Royal Phoenix",
            priceDiamonds = 800,
            emoji = "🔥",
            mediaType = GiftMediaType.MP4,
            mediaUrl = "gift_phoenix.mp4",
            accentColors = listOf(0xFFEF4444, 0xFFFACC15)
        )
    )
}
