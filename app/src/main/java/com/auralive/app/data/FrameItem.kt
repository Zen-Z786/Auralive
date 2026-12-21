package com.auralive.app.data

data class FrameItem(
    val id: String,
    val name: String,
    val svgaUrl: String,
    val previewImageUrl: String = "",
    val vipLevel: Int = 0, // 0 = sabke liye, 1..7 = VIP frame
    val priceDiamonds: Int = 0,
    val isHidden: Boolean = false, // true = Shop mein nahi dikhega, sirf admin de sakta hai
    val colorHexList: List<Long> = listOf(0xFF9333EA, 0xFFEC4899)
)
