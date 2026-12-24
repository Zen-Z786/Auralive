package com.auralive.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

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
    val frameItemId: String,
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
    GIFT_PATTI("Gift Patti"),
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
    val isHidden: Boolean = false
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
            frameItemId = "frame_vip_1",
            perks = listOf(
                "VIP 1 Sapphire Wings Animated Frame",
                "Room Entry Sparkle Effect",
                "Bronze VIP Chat Bubble",
                "VIP 1 Profile Crest"
            )
        ),
        VipTier(
            level = 2,
            name = "VIP 2 • Silver",
            priceDiamonds = 350,
            frameItemId = "frame_vip_2",
            perks = listOf(
                "VIP 2 Emerald Feather Animated Frame",
                "Animated Spotlight Entry",
                "Silver Gradient Chat Bubble",
                "Daily +20 Bonus Diamonds"
            )
        ),
        VipTier(
            level = 3,
            name = "VIP 3 • Gold",
            priceDiamonds = 700,
            frameItemId = "frame_vip_3",
            perks = listOf(
                "VIP 3 Azure Gold Wings Animated Frame",
                "Golden Wave Room Entry",
                "Gold Shimmer Chat Bubble",
                "Priority Mic Seat Badge"
            )
        ),
        VipTier(
            level = 4,
            name = "VIP 4 • Platinum",
            priceDiamonds = 1400,
            frameItemId = "frame_vip_4",
            perks = listOf(
                "VIP 4 Amethyst Rose Animated Frame",
                "Royal Carpet Room Entry",
                "Platinum Glass Chat Bubble",
                "Anti-Mute Room Shield"
            )
        ),
        VipTier(
            level = 5,
            name = "VIP 5 • Diamond",
            priceDiamonds = 2600,
            frameItemId = "frame_vip_5",
            perks = listOf(
                "VIP 5 Phoenix Flame Animated Frame",
                "Thunder Aura Full Entry",
                "Diamond Prism Chat Bubble",
                "Invisible Room Visit Mode"
            )
        ),
        VipTier(
            level = 6,
            name = "VIP 6 • Royal",
            priceDiamonds = 4500,
            frameItemId = "frame_vip_6",
            perks = listOf(
                "VIP 6 Cyber Dragon Animated Frame",
                "Dragon Fire Room Entry",
                "Royal Velvet Chat Bubble",
                "Kick Protection in Rooms"
            )
        ),
        VipTier(
            level = 7,
            name = "VIP 7 • Emperor",
            priceDiamonds = 8000,
            frameItemId = "frame_vip_7",
            perks = listOf(
                "VIP 7 Emperor Roses Animated Frame",
                "Galaxy Sovereign Entry Effect",
                "Emperor Gold-Pink Chat Bubble",
                "Exclusive Emperor Support & Crown"
            )
        )
    )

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
            isHidden = false,
            colorHexList = listOf(0xFF38BDF8, 0xFF9333EA)
        ),
        FrameItem(
            id = "frame_vip_2",
            name = "VIP 2 • Emerald Feather",
            svgaUrl = "vip2_frame.svga",
            previewImageUrl = "vip2_frame.svga",
            vipLevel = 2,
            priceDiamonds = 140,
            isHidden = false,
            colorHexList = listOf(0xFF10B981, 0xFFF59E0B)
        ),
        FrameItem(
            id = "frame_vip_3",
            name = "VIP 3 • Azure Gold Wings",
            svgaUrl = "vip3_frame.svga",
            previewImageUrl = "vip3_frame.svga",
            vipLevel = 3,
            priceDiamonds = 220,
            isHidden = false,
            colorHexList = listOf(0xFFFACC15, 0xFF2563EB)
        ),
        FrameItem(
            id = "frame_vip_4",
            name = "VIP 4 • Amethyst Rose",
            svgaUrl = "vip4_frame.svga",
            previewImageUrl = "vip4_frame.svga",
            vipLevel = 4,
            priceDiamonds = 320,
            isHidden = false,
            colorHexList = listOf(0xFFA855F7, 0xFFF59E0B)
        ),
        FrameItem(
            id = "frame_vip_5",
            name = "VIP 5 • Phoenix Flame",
            svgaUrl = "vip5_frame.svga",
            previewImageUrl = "vip5_frame.svga",
            vipLevel = 5,
            priceDiamonds = 480,
            isHidden = false,
            colorHexList = listOf(0xFFEF4444, 0xFFFACC15)
        ),
        FrameItem(
            id = "frame_vip_6",
            name = "VIP 6 • Dragon Cyber",
            svgaUrl = "vip6_frame.svga",
            previewImageUrl = "vip6_frame.svga",
            vipLevel = 6,
            priceDiamonds = 700,
            isHidden = false,
            colorHexList = listOf(0xFF0EA5E9, 0xFF9333EA)
        ),
        FrameItem(
            id = "frame_vip_7",
            name = "VIP 7 • Emperor Roses",
            svgaUrl = "vip7_frame.svga",
            previewImageUrl = "vip7_frame.svga",
            vipLevel = 7,
            priceDiamonds = 1000,
            isHidden = false,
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

        // Entry Effects (6) - with Cloudflare entry folder URLs
        ShopItem("entry_meteor", "Meteor Entry", ShopCategory.ENTRY, 80, "Star Trail", "☄️", listOf(0xFF6366F1, 0xFFEC4899), "https://auralive-upload.dangerking0d.workers.dev/media/entry/meteor.mp4"),
        ShopItem("entry_carpet", "Royal Carpet", ShopCategory.ENTRY, 140, "VIP Walk", "🟥", listOf(0xFFDC2626, 0xFFF59E0B), "https://auralive-upload.dangerking0d.workers.dev/media/entry/carpet.mp4"),
        ShopItem("entry_thunder", "Thunder Strike", ShopCategory.ENTRY, 110, "Bolt Flash", "⚡", listOf(0xFF0EA5E9, 0xFF8B5CF6), "https://auralive-upload.dangerking0d.workers.dev/media/entry/thunder.mp4"),
        ShopItem("entry_sakura", "Rose Petals", ShopCategory.ENTRY, 95, "Flower Rain", "🌸", listOf(0xFFF472B6, 0xFFFB7185), "https://auralive-upload.dangerking0d.workers.dev/media/entry/sakura.mp4"),
        ShopItem("entry_dragon", "Dragon Fire", ShopCategory.ENTRY, 240, "Flame Aura", "🐉", listOf(0xFFEA580C, 0xFFFACC15), "https://auralive-upload.dangerking0d.workers.dev/media/entry/dragon.mp4"),
        ShopItem("entry_galaxy", "Galaxy Portal", ShopCategory.ENTRY, 300, "Warp Gate", "🪐", listOf(0xFF7C3AED, 0xFF06B6D4), "https://auralive-upload.dangerking0d.workers.dev/media/entry/galaxy.mp4"),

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

    var catalogRevision by mutableIntStateOf(0)
        private set

    val frames: List<FrameItem>
        get() = (builtInFrames + dynamicFrames).distinctBy { it.id }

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
                isHidden = frame.isHidden
            )
        } + (builtInNonFrameItems + dynamicNonFrameItems).distinctBy { it.id }

    fun mergeRemoteCatalog(result: R2CatalogResult) {
        val allRemote = result.publicItems + result.hiddenItems
        dynamicFrames = allRemote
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

        dynamicNonFrameItems = allRemote.mapNotNull { item ->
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
        catalogRevision++
    }

    fun shopVisibleFrames(): List<FrameItem> = frames.filter { !it.isHidden }

    fun shopVisibleItems(category: ShopCategory): List<ShopItem> =
        shopItems.filter { it.category == category && !it.isHidden }

    fun shopItemById(id: String?): ShopItem? {
        if (id.isNullOrBlank()) return null
        return shopItems.firstOrNull { it.id == id }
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
        return frames.firstOrNull { it.id == mappedId }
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
