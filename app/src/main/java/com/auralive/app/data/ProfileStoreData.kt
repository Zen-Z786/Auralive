package com.auralive.app.data

data class WealthLevelTier(
    val level: Int,
    val title: String,
    val requiredXp: Int,
    val reward: String
)

data class RechargePack(
    val id: String,
    val diamonds: Int,
    val bonusText: String,
    val priceLabel: String
)

data class VipTier(
    val level: Int,
    val name: String,
    val priceDiamonds: Int,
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
    CHAT_BUBBLE("Chat Bubble"),
    SPECIAL_UID("Special UID"),
    PROP("Prop")
}

data class ShopItem(
    val id: String,
    val name: String,
    val category: ShopCategory,
    val priceDiamonds: Int,
    val previewLabel: String,
    val emoji: String,
    val colorHexList: List<Long>
)

object ProfileStoreData {

    val wealthLevels: List<WealthLevelTier> = listOf(
        WealthLevelTier(1, "Newcomer", 0, "Starter Profile Badge & UID"),
        WealthLevelTier(2, "Rising Voice", 200, "Silver Avatar Glow + 20 Bonus Diamonds"),
        WealthLevelTier(3, "Room Regular", 500, "Custom Bio Highlight Badge"),
        WealthLevelTier(4, "Chatter Star", 1000, "Neon Chat Tag in Rooms"),
        WealthLevelTier(5, "Stage Singer", 1800, "Golden Mic Seat Ring"),
        WealthLevelTier(6, "Aura Host", 2800, "Priority Room Listing Boost"),
        WealthLevelTier(7, "Royal Speaker", 4200, "Purple Aura Entry Sparkle"),
        WealthLevelTier(8, "Super Star", 6000, "Exclusive Wing Avatar Frame"),
        WealthLevelTier(9, "Diamond Icon", 8500, "Royal Voice Room Crown"),
        WealthLevelTier(10, "Aura Legend", 12000, "Supreme Legend Aura & All Perks")
    )

    val rechargePacks: List<RechargePack> = listOf(
        RechargePack("pack_100", 100, "Starter Pack", "₹79"),
        RechargePack("pack_300", 300, "+20 Bonus", "₹219"),
        RechargePack("pack_600", 600, "+50 Bonus", "₹399"),
        RechargePack("pack_1200", 1200, "+120 Bonus", "₹799"),
        RechargePack("pack_3000", 3000, "+350 Bonus", "₹1,899"),
        RechargePack("pack_6500", 6500, "Best Value", "₹3,899")
    )

    val vipTiers: List<VipTier> = listOf(
        VipTier(
            level = 1,
            name = "VIP 1 • Bronze",
            priceDiamonds = 150,
            perks = listOf(
                "Bronze Aura Avatar Frame",
                "Room Entry Sparkle Effect",
                "Bronze VIP Chat Bubble",
                "VIP 1 Profile Crest"
            )
        ),
        VipTier(
            level = 2,
            name = "VIP 2 • Silver",
            priceDiamonds = 350,
            perks = listOf(
                "Silver Wing Avatar Frame",
                "Animated Spotlight Entry",
                "Silver Gradient Chat Bubble",
                "Daily +20 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 3,
            name = "VIP 3 • Gold",
            priceDiamonds = 700,
            perks = listOf(
                "Golden Crown Avatar Frame",
                "Golden Wave Room Entry",
                "Gold Shimmer Chat Bubble",
                "Priority Mic Seat Badge"
            )
        ),
        VipTier(
            level = 4,
            name = "VIP 4 • Platinum",
            priceDiamonds = 1400,
            perks = listOf(
                "Platinum Neon Frame",
                "Royal Carpet Room Entry",
                "Platinum Glass Chat Bubble",
                "Anti-Mute Room Shield"
            )
        ),
        VipTier(
            level = 5,
            name = "VIP 5 • Diamond",
            priceDiamonds = 2600,
            perks = listOf(
                "Crystal Diamond Frame",
                "Thunder Aura Full Entry",
                "Diamond Prism Chat Bubble",
                "Invisible Room Visit Mode"
            )
        ),
        VipTier(
            level = 6,
            name = "VIP 6 • Royal",
            priceDiamonds = 4500,
            perks = listOf(
                "Royal Phoenix Avatar Frame",
                "Dragon Fire Room Entry",
                "Royal Velvet Chat Bubble",
                "Kick Protection in Rooms"
            )
        ),
        VipTier(
            level = 7,
            name = "VIP 7 • Emperor",
            priceDiamonds = 8000,
            perks = listOf(
                "Supreme Emperor Halo Frame",
                "Galaxy Sovereign Entry Effect",
                "Emperor Gold-Pink Chat Bubble",
                "Exclusive Emperor Support & Crown"
            )
        )
    )

    val shopItems: List<ShopItem> = listOf(
        // Frames (6)
        ShopItem("frame_neon", "Neon Aura", ShopCategory.FRAME, 60, "Purple-Pink Ring", "✨", listOf(0xFF8B5CF6, 0xFFEC4899)),
        ShopItem("frame_gold", "Golden Crown", ShopCategory.FRAME, 120, "Royal Gold", "👑", listOf(0xFFFACC15, 0xFFF97316)),
        ShopItem("frame_cyber", "Cyber Cyan", ShopCategory.FRAME, 90, "Ice Electric", "⚡", listOf(0xFF06B6D4, 0xFF3B82F6)),
        ShopItem("frame_rose", "Rose Flame", ShopCategory.FRAME, 150, "Crimson Glow", "🌹", listOf(0xFFE11D48, 0xFFF43F5E)),
        ShopItem("frame_emerald", "Emerald Vibe", ShopCategory.FRAME, 110, "Green Spark", "🍀", listOf(0xFF10B981, 0xFF06B6D4)),
        ShopItem("frame_galaxy", "Galaxy Halo", ShopCategory.FRAME, 220, "Cosmic Tri", "🌌", listOf(0xFF7C3AED, 0xFFEC4899, 0xFFF59E0B)),

        // Entry Effects (6)
        ShopItem("entry_meteor", "Meteor Entry", ShopCategory.ENTRY, 80, "Star Trail", "☄️", listOf(0xFF6366F1, 0xFFEC4899)),
        ShopItem("entry_carpet", "Royal Carpet", ShopCategory.ENTRY, 140, "VIP Walk", "🟥", listOf(0xFFDC2626, 0xFFF59E0B)),
        ShopItem("entry_thunder", "Thunder Strike", ShopCategory.ENTRY, 110, "Bolt Flash", "⚡", listOf(0xFF0EA5E9, 0xFF8B5CF6)),
        ShopItem("entry_sakura", "Rose Petals", ShopCategory.ENTRY, 95, "Flower Rain", "🌸", listOf(0xFFF472B6, 0xFFFB7185)),
        ShopItem("entry_dragon", "Dragon Fire", ShopCategory.ENTRY, 240, "Flame Aura", "🐉", listOf(0xFFEA580C, 0xFFFACC15)),
        ShopItem("entry_galaxy", "Galaxy Portal", ShopCategory.ENTRY, 300, "Warp Gate", "🪐", listOf(0xFF7C3AED, 0xFF06B6D4)),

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
}
