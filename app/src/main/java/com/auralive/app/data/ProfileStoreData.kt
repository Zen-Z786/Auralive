package com.auralive.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

data class WealthLevelTier(
    val level: Int,
    val title: String,
    val requiredXp: Long,
    val upgradeNeed: Long,
    val reward: String
)

data class RechargePack(
    val id: String,
    val diamonds: Int,
    val bonusText: String,
    val priceLabel: String
)

data class VipStylePrivilege(
    val id: String,
    val title: String,
    val subtitle: String,
    val minVipLevel: Int,
    val isWide: Boolean = false
)

data class VipFeaturePrivilege(
    val id: String,
    val title: String,
    val description: String,
    val minVipLevel: Int
)

data class VipTier(
    val level: Int,
    val name: String,
    val rankTitle: String,
    val requiredNoblePoints: Long,
    val priceDiamonds: Int,
    val frameItemId: String,
    val bubbleItemId: String,
    val dailyBonusDiamonds: Int,
    val birthdayDiamonds: Int,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val perks: List<String>
)

data class WalletTransaction(
    val id: String,
    val title: String,
    val amountDelta: Int,
    val timeLabel: String
)

enum class ShopCategory(val label: String) {
    FRAME("Frame"),
    ENTRY("Entry"),
    WALLPAPER("Wallpaper"),
    VIP("VIP"),
    GIFT("Gift"),
    CHAT_BUBBLE("Chat Bubble"),
    SPECIAL_UID("Special UID"),
    GIFT_PATTI("Gift Patti"),
    PROFILE_CARD("Profile Card"),
    PROP("Prop")
}

data class ShopItem(
    val id: String,
    val name: String,
    val category: ShopCategory,
    val priceDiamonds: Int,
    val previewLabel: String,
    val emoji: String,
    val colorHexList: List<Long>,
    val frameAssetName: String? = null,
    val isHidden: Boolean = false,
    val previewImageUrl: String? = null,
    val validityDays: Int = 0
)

object ProfileStoreData {

    private fun wealthUpgradeNeedForLevel(level: Int): Long = when (level) {
        0 -> 3_000L
        1 -> 9_600L
        2 -> 29_400L
        3 -> 62_400L
        4 -> 108_600L
        5 -> 168_000L
        6 -> 240_600L
        7 -> 326_400L
        in 8..9 -> 360_000L
        in 10..11 -> 420_000L
        in 12..13 -> 480_000L
        in 14..15 -> 540_000L
        in 16..17 -> 600_000L
        in 18..19 -> 900_000L
        in 20..21 -> 1_200_000L
        in 22..23 -> 1_500_000L
        in 24..25 -> 1_800_000L
        in 26..27 -> 2_100_000L
        in 28..29 -> 2_400_000L
        in 30..31 -> 3_000_000L
        in 32..33 -> 3_600_000L
        in 34..35 -> 4_200_000L
        in 36..38 -> 4_800_000L
        in 39..40 -> 6_000_000L
        in 41..42 -> 7_200_000L
        in 43..44 -> 8_400_000L
        in 45..46 -> 9_600_000L
        in 47..48 -> 10_800_000L
        in 49..50 -> 12_000_000L
        in 51..52 -> 13_800_000L
        in 53..54 -> 15_600_000L
        in 55..56 -> 18_000_000L
        in 57..58 -> 20_400_000L
        in 59..60 -> 22_800_000L
        in 61..62 -> 25_200_000L
        in 63..64 -> 27_600_000L
        in 65..66 -> 30_000_000L
        in 67..68 -> 33_000_000L
        in 69..73 -> 36_000_000L
        in 74..78 -> 42_000_000L
        in 79..83 -> 48_000_000L
        in 84..88 -> 54_000_000L
        in 89..93 -> 60_000_000L
        in 94..98 -> 66_000_000L
        in 99..108 -> 72_000_000L
        in 109..118 -> 78_000_000L
        in 119..128 -> 84_000_000L
        in 129..138 -> 90_000_000L
        in 139..148 -> 102_000_000L
        in 149..158 -> 120_000_000L
        in 159..168 -> 150_000_000L
        in 169..178 -> 198_000_000L
        in 179..188 -> 258_000_000L
        in 189..198 -> 330_000_000L
        199 -> 336_000_000L
        else -> 0L
    }

    private fun wealthTitleForLevel(level: Int): String = when (level) {
        0 -> "Starter"
        in 1..9 -> "Newcomer"
        in 10..19 -> "Bronze Noble"
        in 20..29 -> "Silver Star"
        in 30..39 -> "Azure Knight"
        in 40..49 -> "Sapphire Baron"
        in 50..59 -> "Cyan Viscount"
        in 60..69 -> "Emerald Earl"
        in 70..79 -> "Jade Marquis"
        in 80..89 -> "Olive Duke"
        in 90..99 -> "Verdant Prince"
        in 100..119 -> "Golden Sovereign"
        in 120..139 -> "Crimson Monarch"
        in 140..159 -> "Amethyst Emperor"
        in 160..179 -> "Celestial Ruler"
        in 180..199 -> "Immortal Legend"
        else -> "Supreme Myth"
    }

    private fun wealthRewardForLevel(level: Int): String = when {
        level == 0 -> "Reach Lv.1 (3,000 Wealth) to unlock Level Icon & Entry Show"
        level < 30 -> "Level Icon + Entry Show (Tier ${(level / 10).coerceAtLeast(0) * 10})"
        else -> "Level Icon + Entry Show + Exclusive Customer Service"
    }

    val wealthLevels: List<WealthLevelTier> = buildList {
        var cumulative = 0L
        for (lv in 0..200) {
            val need = if (lv < 200) wealthUpgradeNeedForLevel(lv) else 0L
            add(
                WealthLevelTier(
                    level = lv,
                    title = wealthTitleForLevel(lv),
                    requiredXp = cumulative,
                    upgradeNeed = need,
                    reward = wealthRewardForLevel(lv)
                )
            )
            cumulative += need
        }
    }

    fun wealthLevelForXp(xp: Long): Int {
        val safeXp = xp.coerceAtLeast(0L)
        return wealthLevels.lastOrNull { safeXp >= it.requiredXp }?.level ?: 0
    }

    val levelAssetTierStarts: List<Int> = listOf(
        1, 10, 20, 30, 40, 50, 60, 70, 80, 90,
        100, 110, 120, 130, 140, 150, 160, 170, 180, 190, 200
    )

    val rechargePacks: List<RechargePack> = listOf(
        RechargePack("pack_37500", 37_500, "Starter Tier", "INR 520.48"),
        RechargePack("pack_127500", 127_500, "Popular", "INR 1561.43"),
        RechargePack("pack_170000", 170_000, "VIP 1 Unlock", "INR 2081.91"),
        RechargePack("pack_255000", 255_000, "Bonus Pack", "INR 3122.87"),
        RechargePack("pack_475000", 475_000, "VIP 2 Unlock", "INR 5204.78"),
        RechargePack("pack_950000", 950_000, "VIP 3 Unlock", "INR 10409.56"),
        RechargePack("pack_1900000", 1_900_000, "VIP 4 Unlock", "INR 20819.12"),
        RechargePack("pack_2850000", 2_850_000, "Grand Pack", "INR 31228.68"),
        RechargePack("pack_4750000", 4_750_000, "Supreme King", "INR 52047.8")
    )

    const val NOBLE_POINTS_PER_DIAMOND = 1L

    val vipStylePrivileges: List<VipStylePrivilege> = listOf(
        VipStylePrivilege("style_nameplate", "VIP title", "Exclusive VIP nameplate title beside your name", 1),
        VipStylePrivilege("style_tiara", "Exclusive avatar frame", "Animated SVGA Noble Avatar Frame (equipable)", 1),
        VipStylePrivilege("style_chat_skin", "Chat bubble", "Luxury themed room chat bubble (equipable)", 1),
        VipStylePrivilege("style_entry_effect", "Awesome entrance show", "Full-screen VIP entrance animation in rooms", 1),
        VipStylePrivilege("style_gift_tassel", "Special Gift Tassel", "Exclusive animated gift banner tassel", 1),
        VipStylePrivilege("style_profile_card", "Profile Card", "Exclusive animated card on your room card and profile wall", 1)
    )

    val vipFeaturePrivileges: List<VipFeaturePrivilege> = listOf(
        VipFeaturePrivilege("feat_room_priority", "Room priority display", "Priority VIP highlight & placement in live rooms", 1),
        VipFeaturePrivilege("feat_priv_gifts", "Privileged gifts", "Access to exclusive VIP-only gifts in rooms", 2),
        VipFeaturePrivilege("feat_mic_emoji", "Microphone emoji", "Animated VIP emojis on your mic seat", 2),
        VipFeaturePrivilege("feat_birthday_gift", "VIP birthday gift", "Claim exclusive Birthday Diamond rewards", 3),
        VipFeaturePrivilege("feat_free_family", "Create Family for Free", "Create your own Aura Family at zero coin fee", 3),
        VipFeaturePrivilege("feat_discount", "Discount", "Special VIP discount on eligible Store items", 4),
        VipFeaturePrivilege("feat_refuse_strangers", "Refuse contact from strangers", "Block unwanted private messages from strangers", 4),
        VipFeaturePrivilege("feat_invisibility", "Mysterious invisibility", "Browse rooms quietly with Noble badge hidden", 5),
        VipFeaturePrivilege("feat_rare_vehicle", "Rare vehicle", "Royal luxury vehicle entrance banner in rooms", 5),
        VipFeaturePrivilege("feat_anti_block", "Anti-blocking", "Extra Noble protection against room chat blocks", 6),
        VipFeaturePrivilege("feat_kick_defense", "Kicking defense", "Shows Royal Protection shield in public rooms", 6),
        VipFeaturePrivilege("feat_nickname", "Nickname", "Shimmering gold/colored VIP display name in rooms", 6),
        VipFeaturePrivilege("feat_gift_floating", "Gift Floating Screen", "Enhanced floating gift screen banner for rooms", 7),
        VipFeaturePrivilege("feat_refuse_strangers_2", "Refuse strangers'", "Strict privacy lock against stranger invites", 7),
        VipFeaturePrivilege("feat_announcement", "Announcement", "Full-room Royal Sovereign announcement flare", 7)
    )

    val vipTiers: List<VipTier> = listOf(
        VipTier(
            level = 1,
            name = "VIP 1 • Bronze Noble",
            rankTitle = "Baron",
            requiredNoblePoints = 165_000L,
            priceDiamonds = 1_650,
            frameItemId = "frame_vip_1",
            bubbleItemId = "bubble_royal",
            dailyBonusDiamonds = 15,
            birthdayDiamonds = 500,
            primaryColorHex = 0xFFD97706,
            secondaryColorHex = 0xFF92400E,
            perks = listOf(
                "VIP 1 Sapphire Wings Animated Frame",
                "Royal Entry Announcement & Exclusive Car",
                "Exclusive Nameplate & Identity Crest",
                "Daily +15 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 2,
            name = "VIP 2 • Silver Noble",
            rankTitle = "Viscount",
            requiredNoblePoints = 350_000L,
            priceDiamonds = 3_500,
            frameItemId = "frame_vip_2",
            bubbleItemId = "bubble_ocean",
            dailyBonusDiamonds = 30,
            birthdayDiamonds = 1_000,
            primaryColorHex = 0xFF94A3B8,
            secondaryColorHex = 0xFF475569,
            perks = listOf(
                "VIP 2 Emerald Feather Animated Frame",
                "Profile Background Skin Unlocked",
                "Birthday Privilege Gift Pack (1,000 💎)",
                "Daily +30 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 3,
            name = "VIP 3 • Gold Noble",
            rankTitle = "Earl",
            requiredNoblePoints = 700_000L,
            priceDiamonds = 7_000,
            frameItemId = "frame_vip_3",
            bubbleItemId = "bubble_gold",
            dailyBonusDiamonds = 50,
            birthdayDiamonds = 2_000,
            primaryColorHex = 0xFFFACC15,
            secondaryColorHex = 0xFFB45309,
            perks = listOf(
                "VIP 3 Azure Gold Wings Animated Frame",
                "Exclusive Colorful Nickname Unlocked",
                "Priority VIP Support & Spotlight Tag",
                "Daily +50 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 4,
            name = "VIP 4 • Platinum Noble",
            rankTitle = "Marquis",
            requiredNoblePoints = 1_500_000L,
            priceDiamonds = 15_000,
            frameItemId = "frame_vip_4",
            bubbleItemId = "bubble_royal",
            dailyBonusDiamonds = 80,
            birthdayDiamonds = 3_500,
            primaryColorHex = 0xFF38BDF8,
            secondaryColorHex = 0xFF7C3AED,
            perks = listOf(
                "VIP 4 Amethyst Rose Animated Frame",
                "Exclusive Noble Chat Skin Unlocked",
                "Anti-Mute Noble Aura & Lounge Tag",
                "Daily +80 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 5,
            name = "VIP 5 • Diamond Noble",
            rankTitle = "Duke",
            requiredNoblePoints = 3_000_000L,
            priceDiamonds = 30_000,
            frameItemId = "frame_vip_5",
            bubbleItemId = "bubble_sunset",
            dailyBonusDiamonds = 120,
            birthdayDiamonds = 5_000,
            primaryColorHex = 0xFF60A5FA,
            secondaryColorHex = 0xFFEC4899,
            perks = listOf(
                "VIP 5 Phoenix Flame Animated Frame",
                "Exclusive Card Skin (All 11/11 Styles!)",
                "Stealth Mystery Room Visit Mode",
                "Daily +120 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 6,
            name = "VIP 6 • Royal Noble",
            rankTitle = "Prince",
            requiredNoblePoints = 6_000_000L,
            priceDiamonds = 60_000,
            frameItemId = "frame_vip_6",
            bubbleItemId = "bubble_cherry",
            dailyBonusDiamonds = 180,
            birthdayDiamonds = 7_500,
            primaryColorHex = 0xFFA855F7,
            secondaryColorHex = 0xFFDB2777,
            perks = listOf(
                "VIP 6 Dragon Cyber Animated Frame",
                "Kick Protection Shield in Public Rooms",
                "Sovereign Combo Banner Glow",
                "Daily +180 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 7,
            name = "VIP 7 • Emperor Noble",
            rankTitle = "Emperor",
            requiredNoblePoints = 12_000_000L,
            priceDiamonds = 120_000,
            frameItemId = "frame_vip_7",
            bubbleItemId = "bubble_gold",
            dailyBonusDiamonds = 300,
            birthdayDiamonds = 10_000,
            primaryColorHex = 0xFFF43F5E,
            secondaryColorHex = 0xFFFACC15,
            perks = listOf(
                "VIP 7 Emperor Roses Animated Frame",
                "All 11 Style + 18 Feature Privileges Unlocked",
                "10,000 💎 Birthday Sovereign Gift Pack",
                "Daily +300 Bonus Diamonds"
            )
        )
    )

    fun highestVipLevelForNoblePoints(noblePoints: Long): Int {
        return vipTiers.filter { noblePoints >= it.requiredNoblePoints }.maxOfOrNull { it.level } ?: 0
    }

    private val builtInFrames: List<FrameItem> = listOf(
        FrameItem(
            id = "frame_sample_aura",
            name = "Gift Star Halo",
            svgaUrl = "giftstar_frame.svga",
            previewImageUrl = "giftstar_frame.svga",
            vipLevel = 0,
            priceDiamonds = 50,
            isHidden = false,
            colorHexList = listOf(0xFF9333EA, 0xFFEC4899, 0xFFF97316)
        ),
        FrameItem(
            id = "frame_vip_1",
            name = "VIP 1 • Sapphire Wings",
            svgaUrl = "vip1_frame.svga",
            previewImageUrl = "vip1_frame.svga",
            vipLevel = 1,
            priceDiamonds = 80,
            isHidden = true,
            colorHexList = listOf(0xFF38BDF8, 0xFF9333EA)
        ),
        FrameItem(
            id = "frame_vip_2",
            name = "VIP 2 • Emerald Feather",
            svgaUrl = "vip2_frame.svga",
            previewImageUrl = "vip2_frame.svga",
            vipLevel = 2,
            priceDiamonds = 140,
            isHidden = true,
            colorHexList = listOf(0xFF10B981, 0xFFF59E0B)
        ),
        FrameItem(
            id = "frame_vip_3",
            name = "VIP 3 • Azure Gold Wings",
            svgaUrl = "vip3_frame.svga",
            previewImageUrl = "vip3_frame.svga",
            vipLevel = 3,
            priceDiamonds = 220,
            isHidden = true,
            colorHexList = listOf(0xFFFACC15, 0xFF2563EB)
        ),
        FrameItem(
            id = "frame_vip_4",
            name = "VIP 4 • Amethyst Rose",
            svgaUrl = "vip4_frame.svga",
            previewImageUrl = "vip4_frame.svga",
            vipLevel = 4,
            priceDiamonds = 320,
            isHidden = true,
            colorHexList = listOf(0xFFA855F7, 0xFFF59E0B)
        ),
        FrameItem(
            id = "frame_vip_5",
            name = "VIP 5 • Phoenix Flame",
            svgaUrl = "vip5_frame.svga",
            previewImageUrl = "vip5_frame.svga",
            vipLevel = 5,
            priceDiamonds = 480,
            isHidden = true,
            colorHexList = listOf(0xFFEF4444, 0xFFFACC15)
        ),
        FrameItem(
            id = "frame_vip_6",
            name = "VIP 6 • Dragon Cyber",
            svgaUrl = "vip6_frame.svga",
            previewImageUrl = "vip6_frame.svga",
            vipLevel = 6,
            priceDiamonds = 700,
            isHidden = true,
            colorHexList = listOf(0xFF0EA5E9, 0xFF9333EA)
        ),
        FrameItem(
            id = "frame_vip_7",
            name = "VIP 7 • Emperor Roses",
            svgaUrl = "vip7_frame.svga",
            previewImageUrl = "vip7_frame.svga",
            vipLevel = 7,
            priceDiamonds = 1000,
            isHidden = true,
            colorHexList = listOf(0xFFF43F5E, 0xFFFACC15)
        ),
        FrameItem(
            id = "frame_admin_secret",
            name = "Admin Sovereign Halo",
            svgaUrl = "vip7_frame.svga",
            previewImageUrl = "vip7_frame.svga",
            vipLevel = 0,
            priceDiamonds = 0,
            isHidden = true,
            colorHexList = listOf(0xFFF43F5E, 0xFF9333EA)
        )
    )

    private val builtInNonFrameItems: List<ShopItem> = listOf(

        // Entry items come ONLY from Cloudflare R2 entry/ folder (no built-in dummy entries).

        // Chat Bubbles (6)
        ShopItem("bubble_sunset", "Sunset Glow", ShopCategory.CHAT_BUBBLE, 50, "Orange-Pink", "🌅", listOf(0xFFF97316, 0xFFEC4899)),
        ShopItem("bubble_ocean", "Ocean Wave", ShopCategory.CHAT_BUBBLE, 70, "Deep Aqua", "🌊", listOf(0xFF0284C7, 0xFF06B6D4)),
        ShopItem("bubble_royal", "Royal Purple", ShopCategory.CHAT_BUBBLE, 90, "Velvet Tone", "💜", listOf(0xFF6D28D9, 0xFFA855F7)),
        ShopItem("bubble_gold", "Gold Ribbon", ShopCategory.CHAT_BUBBLE, 130, "Lux Gold", "🏅", listOf(0xFFD97706, 0xFFFACC15)),
        ShopItem("bubble_cherry", "Cherry Neon", ShopCategory.CHAT_BUBBLE, 85, "Berry Pop", "🍒", listOf(0xFFBE123C, 0xFFEC4899)),
        ShopItem("bubble_mint", "Mint Breeze", ShopCategory.CHAT_BUBBLE, 65, "Fresh Mint", "🍃", listOf(0xFF059669, 0xFF34D399)),

        // Special UIDs (6)
        ShopItem("uid_777", "UID: 777", ShopCategory.SPECIAL_UID, 500, "777", "🎰", listOf(0xFFF59E0B, 0xFFEF4444)),
        ShopItem("uid_8888", "UID: 8888", ShopCategory.SPECIAL_UID, 400, "8888", "💎", listOf(0xFF06B6D4, 0xFF8B5CF6)),
        ShopItem("uid_12345", "UID: 12345", ShopCategory.SPECIAL_UID, 250, "12345", "🔢", listOf(0xFF8B5CF6, 0xFFEC4899)),
        ShopItem("uid_999", "UID: 999", ShopCategory.SPECIAL_UID, 450, "999", "🔥", listOf(0xFFEA580C, 0xFFEC4899)),
        ShopItem("uid_1111", "UID: 1111", ShopCategory.SPECIAL_UID, 350, "1111", "⭐", listOf(0xFF10B981, 0xFF06B6D4)),
        ShopItem("uid_2026", "UID: 2026", ShopCategory.SPECIAL_UID, 180, "2026", "🎉", listOf(0xFF6366F1, 0xFFF97316)),

        // Props / Room Gifts (6)
        ShopItem("prop_rose", "Red Rose", ShopCategory.PROP, 10, "Sweet Gift", "🌹", listOf(0xFFE11D48, 0xFFFB7185)),
        ShopItem("prop_heart", "Glowing Heart", ShopCategory.PROP, 25, "Dil Se", "💖", listOf(0xFFEC4899, 0xFFF43F5E)),
        ShopItem("prop_crown", "King Crown", ShopCategory.PROP, 80, "Royal Gift", "👑", listOf(0xFFFACC15, 0xFFF97316)),
        ShopItem("prop_mic", "Golden Mic", ShopCategory.PROP, 60, "Singer Boost", "🎤", listOf(0xFF8B5CF6, 0xFFF59E0B)),
        ShopItem("prop_rocket", "Space Rocket", ShopCategory.PROP, 150, "Mega Hype", "🚀", listOf(0xFF2563EB, 0xFFEC4899)),
        ShopItem("prop_castle", "Dream Castle", ShopCategory.PROP, 300, "Grand Gift", "🏰", listOf(0xFF7C3AED, 0xFFF97316))
    )

    @Volatile
    private var dynamicFrames: List<FrameItem> = emptyList()

    @Volatile
    private var dynamicNonFrameItems: List<ShopItem> = emptyList()

    @Volatile
    private var adminFrames: List<FrameItem> = emptyList()

    @Volatile
    private var adminNonFrameItems: List<ShopItem> = emptyList()

    @Volatile
    var adminWallpapers: List<RoomWallpaper> = emptyList()
        private set

    @Volatile
    private var vipAssets: List<R2VipAsset> = emptyList()

    @Volatile
    private var levelAssets: List<R2LevelAsset> = emptyList()

    @Volatile
    private var familyAssets: List<R2FamilyAsset> = emptyList()

    @Volatile
    private var dynamicVipItems: List<ShopItem> = emptyList()

    @Volatile
    private var cachedAdminShopRecords: List<AdminShopItemRecord> = emptyList()

    fun adminShopRecords(): List<AdminShopItemRecord> = cachedAdminShopRecords

    @Volatile
    var isRemoteCatalogLoaded: Boolean = false
        private set

    var catalogRevision by mutableIntStateOf(0)
        private set

    val frames: List<FrameItem>
        get() {
            val baseResolved = builtInFrames.map { frame ->
                if (frame.vipLevel in 1..7) {
                    val r2Url = vipAssetFor(frame.vipLevel, "frame")?.url
                    if (!r2Url.isNullOrBlank()) {
                        frame.copy(svgaUrl = r2Url, previewImageUrl = r2Url)
                    } else frame
                } else frame
            }
            return (baseResolved + dynamicFrames + adminFrames).distinctBy { it.id }
        }

    val shopItems: List<ShopItem>
        get() = frames.map { frame ->
            ShopItem(
                id = frame.id,
                name = frame.name,
                category = ShopCategory.FRAME,
                priceDiamonds = frame.priceDiamonds,
                previewLabel = if (frame.vipLevel > 0) "VIP ${frame.vipLevel} Frame" else "Aura Frame",
                emoji = "✨",
                colorHexList = frame.colorHexList,
                frameAssetName = frame.svgaUrl,
                isHidden = frame.isHidden,
                previewImageUrl = frame.previewImageUrl
            )
        } + (builtInNonFrameItems + dynamicNonFrameItems + adminNonFrameItems + dynamicVipItems).distinctBy { it.id }

    suspend fun ensureRemoteCatalogLoaded(forceRefresh: Boolean = false): Boolean {
        val vipItems = CloudflareR2Uploader.fetchVipCatalog(forceRefresh = forceRefresh)
        if (vipItems.isNotEmpty()) {
            mergeVipAssets(vipItems)
        }
        val lvItems = CloudflareR2Uploader.fetchLevelCatalog(forceRefresh = forceRefresh)
        if (lvItems.isNotEmpty() || forceRefresh) {
            mergeLevelAssets(lvItems)
        }
        val famItems = CloudflareR2Uploader.fetchFamilyCatalog(forceRefresh = forceRefresh)
        if (famItems.isNotEmpty() || forceRefresh) {
            mergeFamilyAssets(famItems)
        }
        if (isRemoteCatalogLoaded && !forceRefresh) return true
        val catalog = CloudflareR2Uploader.fetchR2Catalog(forceRefresh = forceRefresh) ?: return isRemoteCatalogLoaded
        mergeRemoteCatalog(catalog)
        RoomGiftCatalog.mergeRemoteGifts(catalog.publicItems + catalog.hiddenItems)
        return true
    }

    fun mergeLevelAssets(items: List<R2LevelAsset>) {
        if (levelAssets != items) {
            levelAssets = items
            catalogRevision++
        }
    }

    fun mergeFamilyAssets(items: List<R2FamilyAsset>) {
        if (familyAssets != items) {
            familyAssets = items
            catalogRevision++
        }
    }

    /** Returns matching Family R2 asset from `family/` folder for [slot] and [familyLevel]. */
    fun familyAssetFor(slot: String, familyLevel: Int = 1, tag: String = ""): R2FamilyAsset? {
        val cleanSlot = slot.trim().lowercase()
        val cleanTag = tag.trim().lowercase()
        val cleanLevel = familyLevel.coerceAtLeast(1)
        val candidates = familyAssets.filter { it.slot == cleanSlot }
        if (candidates.isEmpty()) return null
        if (cleanTag.isNotBlank()) {
            candidates.firstOrNull { it.tag == cleanTag }?.let { return it }
        }
        return candidates.firstOrNull { it.minLevel == cleanLevel }
            ?: candidates.filter { it.minLevel <= cleanLevel }.maxByOrNull { it.minLevel }
            ?: candidates.minByOrNull { it.minLevel }
    }

    fun familyNameplateAssetFor(familyLevel: Int = 1): R2FamilyAsset? =
        familyAssetFor("nameplate", familyLevel)

    fun familyCrestAssetFor(familyLevel: Int = 1): R2FamilyAsset? =
        familyAssetFor("crest", familyLevel)

    fun familyLevelBadgeAssetFor(familyLevel: Int = 1): R2FamilyAsset? =
        familyAssetFor("level_badge", familyLevel)

    fun familyStarFrameAssetFor(starTag: String): R2FamilyAsset? =
        familyAssetFor("star_frame", familyLevel = 1, tag = starTag)

    /** Returns the Level Icon asset from Cloudflare `level/level_icon/` matching [level] (highest unlocked <= level). */
    fun levelIconAssetFor(level: Int): R2LevelAsset? {
        val cleanLevel = level.coerceIn(0, 200)
        val icons = levelAssets.filter { it.slot == "level_icon" }
        if (icons.isEmpty()) return null
        return icons.firstOrNull { it.minLevel == cleanLevel }
            ?: icons.filter { it.minLevel <= cleanLevel }.maxByOrNull { it.minLevel }
    }

    /** Returns the Entry Show asset from Cloudflare `level/entry_show/` matching [level] (unlocked at Lv.1+). */
    fun entryShowAssetFor(level: Int): R2LevelAsset? {
        val cleanLevel = level.coerceIn(0, 200)
        if (cleanLevel < 1) return null
        val shows = levelAssets.filter { it.slot == "entry_show" && it.minLevel >= 1 }
        if (shows.isEmpty()) return null
        return shows.firstOrNull { it.minLevel == cleanLevel }
            ?: shows.filter { it.minLevel <= cleanLevel }.maxByOrNull { it.minLevel }
    }

    fun mergeVipAssets(items: List<R2VipAsset>) {
        val nextVipItems = items.mapNotNull { asset ->
            val (cat, itemId, itemName, emoji) = when (asset.slot) {
                "entry" -> listOf(
                    ShopCategory.ENTRY,
                    "vip_entry_${asset.vipLevel}",
                    "VIP ${asset.vipLevel} Entry",
                    "👑"
                )
                "bubble" -> listOf(
                    ShopCategory.CHAT_BUBBLE,
                    "vip_bubble_${asset.vipLevel}",
                    "VIP ${asset.vipLevel} Chat Skin",
                    "💬"
                )
                "profile_card", "card_skin", "profile_bg" -> listOf(
                    ShopCategory.PROFILE_CARD,
                    "vip_profile_card_${asset.vipLevel}",
                    "VIP ${asset.vipLevel} Profile Card",
                    "🪪"
                )
                else -> return@mapNotNull null
            }
            val category = cat as ShopCategory
            val resolvedId = itemId as String
            val resolvedName = itemName as String
            val resolvedEmoji = emoji as String
            val tier = vipTiers.firstOrNull { it.level == asset.vipLevel }
            val colors = if (tier != null) {
                listOf(tier.primaryColorHex, tier.secondaryColorHex)
            } else {
                listOf(0xFFF59E0B, 0xFF9333EA)
            }
            ShopItem(
                id = resolvedId,
                name = resolvedName,
                category = category,
                priceDiamonds = 0,
                previewLabel = "VIP ${asset.vipLevel}",
                emoji = resolvedEmoji,
                colorHexList = colors,
                frameAssetName = asset.url,
                isHidden = true,
                previewImageUrl = asset.url
            )
        }.distinctBy { it.id }
        val changed = vipAssets != items || dynamicVipItems != nextVipItems
        vipAssets = items
        dynamicVipItems = nextVipItems
        if (changed) {
            catalogRevision++
        }
    }

    fun vipAssetFor(vipLevel: Int, slot: String): R2VipAsset? {
        if (vipLevel !in 1..7) return null
        val cleanSlot = slot.trim().lowercase()
        return vipAssets.firstOrNull { it.vipLevel == vipLevel && it.slot == cleanSlot }
    }

    fun vipNameplateUrlFor(vipLevel: Int): String? = vipAssetFor(vipLevel, "nameplate")?.url

    fun vipBadgeUrlFor(vipLevel: Int): String? = vipAssetFor(vipLevel, "badge")?.url

    fun vipEntryUrlFor(vipLevel: Int): String? = vipAssetFor(vipLevel, "entry")?.url

    fun vipGiftTasselUrlFor(vipLevel: Int): String? = vipAssetFor(vipLevel, "gift_tassel")?.url

    fun vipProfileCardAssetFor(vipLevel: Int): R2VipAsset? =
        vipAssetFor(vipLevel, "profile_card")
            ?: vipAssetFor(vipLevel, "card_skin")
            ?: vipAssetFor(vipLevel, "profile_bg")

    /** Returns ONLY the active VIP tier's exclusive items (never previous lower VIP tiers). */
    fun vipUnlockedBackpackItemIds(activeVipLevel: Int): Set<String> {
        val tier = vipTiers.firstOrNull { it.level == activeVipLevel } ?: return emptySet()
        val ids = mutableSetOf<String>()
        ids.add(tier.frameItemId)
        if (vipAssetFor(tier.level, "entry") != null) {
            ids.add("vip_entry_${tier.level}")
        }
        if (vipAssetFor(tier.level, "bubble") != null) {
            ids.add("vip_bubble_${tier.level}")
        } else {
            ids.add(tier.bubbleItemId)
        }
        if (vipProfileCardAssetFor(tier.level) != null) {
            ids.add("vip_profile_card_${tier.level}")
        }
        return ids
    }

    /** True if [itemId] is a VIP-exclusive cosmetic belonging to a different VIP tier than [activeVipLevel]. */
    fun isVipCosmeticForOtherTier(itemId: String, activeVipLevel: Int): Boolean {
        val prefixes = listOf("frame_vip_", "vip_entry_", "vip_bubble_", "vip_profile_card_")
        for (prefix in prefixes) {
            if (itemId.startsWith(prefix)) {
                val lvl = itemId.removePrefix(prefix).toIntOrNull()
                if (lvl != null && lvl in 1..7) {
                    return lvl != activeVipLevel
                }
            }
        }
        return false
    }

    fun mergeRemoteCatalog(result: R2CatalogResult) {
        val allRemote = result.publicItems + result.hiddenItems
        val nextFrames = allRemote
            .filter { it.category == "frame" }
            .map { item ->
                FrameItem(
                    id = item.id,
                    name = item.name,
                    svgaUrl = item.url,
                    previewImageUrl = item.url,
                    vipLevel = 0,
                    priceDiamonds = item.priceDiamonds,
                    isHidden = item.isHidden,
                    colorHexList = if (item.isHidden) listOf(0xFFF59E0B, 0xFFEC4899) else listOf(0xFF9333EA, 0xFFEC4899)
                )
            }

        val nextNonFrameItems = allRemote.mapNotNull { item ->
            val cat = when (item.category) {
                "entry" -> ShopCategory.ENTRY
                "chat_bubble" -> ShopCategory.CHAT_BUBBLE
                "special_uid" -> ShopCategory.SPECIAL_UID
                "gift_patti" -> ShopCategory.GIFT_PATTI
                else -> return@mapNotNull null
            }
            val (emoji, colors, label) = when (cat) {
                ShopCategory.ENTRY -> Triple("✨", listOf(0xFF6366F1, 0xFFEC4899), item.name)
                ShopCategory.CHAT_BUBBLE -> Triple("💬", listOf(0xFF6D28D9, 0xFFA855F7), item.name)
                ShopCategory.SPECIAL_UID -> Triple("👑", listOf(0xFFF59E0B, 0xFFEF4444), item.name.removePrefix("UID").removePrefix("SID").trim(':',' ').ifBlank { item.name })
                ShopCategory.GIFT_PATTI -> Triple("🎀", listOf(0xFFD97706, 0xFFFACC15), item.name)
                else -> Triple("✨", listOf(0xFF9333EA, 0xFFEC4899), item.name)
            }
            ShopItem(
                id = item.id,
                name = item.name,
                category = cat,
                priceDiamonds = item.priceDiamonds,
                previewLabel = label,
                emoji = emoji,
                colorHexList = colors,
                frameAssetName = item.url,
                isHidden = item.isHidden
            )
        }
        val changed = !isRemoteCatalogLoaded ||
            nextFrames != dynamicFrames ||
            nextNonFrameItems != dynamicNonFrameItems
        dynamicFrames = nextFrames
        dynamicNonFrameItems = nextNonFrameItems
        isRemoteCatalogLoaded = true
        if (changed) {
            catalogRevision++
        }
    }

    fun mergeAdminShopItems(items: List<AdminShopItemRecord>) {
        val active = items.filter { it.isActive && it.fileUrl.isNotBlank() }
        cachedAdminShopRecords = active
        val nextAdminFrames = active
            .filter { it.category.equals("frame", ignoreCase = true) }
            .map { item ->
                val rawLevel = item.frameLevel.trim().lowercase()
                val parsedVip = rawLevel.removePrefix("vip").trim().toIntOrNull()?.coerceIn(1, 7) ?: 0
                val isHiddenItem = !item.visibleInShop
                FrameItem(
                    id = item.id,
                    name = item.name,
                    svgaUrl = item.fileUrl.trim(),
                    previewImageUrl = item.previewUrl.trim().ifBlank { item.fileUrl.trim() },
                    vipLevel = parsedVip,
                    priceDiamonds = item.price.coerceAtLeast(1),
                    isHidden = isHiddenItem,
                    colorHexList = if (isHiddenItem || rawLevel == "exclusive") {
                        listOf(0xFFF59E0B, 0xFFEC4899)
                    } else {
                        listOf(0xFF9333EA, 0xFFEC4899)
                    }
                )
            }

        val nextAdminNonFrames = active.mapNotNull { item ->
            val cat = when (item.category.trim().lowercase()) {
                "entry", "entry_animation" -> ShopCategory.ENTRY
                "wallpaper" -> ShopCategory.WALLPAPER
                "vip" -> ShopCategory.VIP
                "gift" -> ShopCategory.GIFT
                "chat_bubble" -> ShopCategory.CHAT_BUBBLE
                "special_uid" -> ShopCategory.SPECIAL_UID
                "gift_patti" -> ShopCategory.GIFT_PATTI
                "prop" -> ShopCategory.PROP
                else -> return@mapNotNull null
            }
            val (emoji, colors) = when (cat) {
                ShopCategory.ENTRY -> "✨" to listOf(0xFF6366F1, 0xFFEC4899)
                ShopCategory.WALLPAPER -> "🖼️" to listOf(0xFF0EA5E9, 0xFF6366F1)
                ShopCategory.VIP -> "👑" to listOf(0xFFF59E0B, 0xFF9333EA)
                ShopCategory.GIFT -> "🎁" to listOf(0xFFEC4899, 0xFFF97316)
                ShopCategory.CHAT_BUBBLE -> "💬" to listOf(0xFF6D28D9, 0xFFA855F7)
                ShopCategory.SPECIAL_UID -> "👑" to listOf(0xFFF59E0B, 0xFFEF4444)
                ShopCategory.GIFT_PATTI -> "🎀" to listOf(0xFFD97706, 0xFFFACC15)
                else -> "💎" to listOf(0xFFF59E0B, 0xFF9333EA)
            }
            ShopItem(
                id = item.id,
                name = item.name,
                category = cat,
                priceDiamonds = item.price.coerceAtLeast(1),
                previewLabel = if (item.validityDays > 0) "${item.validityDays} din" else "Permanent",
                emoji = emoji,
                colorHexList = colors,
                frameAssetName = item.fileUrl.trim(),
                isHidden = !item.visibleInShop,
                previewImageUrl = item.previewUrl.trim().ifBlank { null },
                validityDays = item.validityDays.coerceAtLeast(0)
            )
        }

        val nextAdminWallpapers = active
            .filter { it.category.equals("wallpaper", ignoreCase = true) && it.visibleInShop }
            .map { item ->
                val cleanUrl = item.fileUrl.trim()
                val isVid = CloudflareR2Uploader.isVideoWallpaperUrl(cleanUrl) ||
                    item.animationFormat.equals("mp4", true) ||
                    item.animationFormat.equals("video", true)
                RoomWallpaper(
                    key = "admin_wp_${item.id}",
                    name = item.name,
                    url = cleanUrl,
                    mediaType = if (isVid) "video" else "image",
                    size = 0L,
                    fileName = item.name,
                    priceDiamonds = item.price.coerceAtLeast(0),
                    isPaid = item.price > 0
                )
            }

        val changed = nextAdminFrames != adminFrames ||
            nextAdminNonFrames != adminNonFrameItems ||
            nextAdminWallpapers != adminWallpapers
        adminFrames = nextAdminFrames
        adminNonFrameItems = nextAdminNonFrames
        adminWallpapers = nextAdminWallpapers
        if (changed) {
            catalogRevision++
        }
    }

    fun shopVisibleFrames(): List<FrameItem> = frames.filter { !it.isHidden && it.vipLevel <= 0 }

    fun shopVisibleItems(category: ShopCategory): List<ShopItem> =
        shopItems.filter { it.category == category && !it.isHidden }

    fun shopItemById(id: String?): ShopItem? {
        val clean = id?.trim()
        if (clean.isNullOrBlank()) return null
        val stripped = clean.removePrefix("admin_")
        return shopItems.firstOrNull { it.id == clean }
            ?: shopItems.firstOrNull { it.id == stripped }
            ?: shopItems.firstOrNull { it.id.equals(clean, ignoreCase = true) }
    }

    fun entryUrlForId(id: String?): String? {
        if (id.isNullOrBlank()) return null
        return shopItemById(id)?.frameAssetName?.trim()?.takeIf { it.isNotBlank() }
    }

    fun svgaFrameById(id: String?): FrameItem? {
        if (id.isNullOrBlank()) return null
        val mappedId = when (id) {
            "frame_neon", "frame_1" -> "frame_vip_1"
            "frame_emerald", "frame_2" -> "frame_vip_2"
            "frame_gold", "frame_3" -> "frame_vip_3"
            "frame_galaxy", "frame_4" -> "frame_vip_4"
            "frame_rose", "frame_5" -> "frame_vip_5"
            "frame_cyber", "frame_6" -> "frame_vip_6"
            else -> id
        }
        val stripped = mappedId.removePrefix("admin_")
        return frames.firstOrNull { it.id == mappedId }
            ?: frames.firstOrNull { it.id == stripped }
    }

    fun frameSvgaForId(id: String?): String? = svgaFrameById(id)?.svgaUrl

    fun frameItemById(id: String?): ShopItem? {
        val frame = svgaFrameById(id) ?: return null
        return ShopItem(
            id = frame.id,
            name = frame.name,
            category = ShopCategory.FRAME,
            priceDiamonds = frame.priceDiamonds,
            previewLabel = if (frame.vipLevel > 0) "VIP ${frame.vipLevel} Frame" else "Aura Frame",
            emoji = "✨",
            colorHexList = frame.colorHexList,
            frameAssetName = frame.svgaUrl
        )
    }

    fun frameAssetForId(id: String?): String? = svgaFrameById(id)?.svgaUrl

    fun frameColorsForId(id: String?): List<Long>? = svgaFrameById(id)?.colorHexList
}
