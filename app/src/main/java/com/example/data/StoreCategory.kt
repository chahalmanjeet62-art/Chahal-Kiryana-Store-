package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.material.icons.rounded.Sanitizer
import androidx.compose.material.icons.rounded.Soap
import androidx.compose.material.icons.rounded.TakeoutDining
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class StoreCategory(
    val key: String,
    val titleHindi: String,
    val titleEnglish: String,
    @DrawableRes val imageRes: Int,
    val icon: ImageVector,
) {
    AATA("aata", "आटा", "Aata", R.drawable.img_cat_aata, Icons.Rounded.Grain),
    RICE("rice", "चावल", "Rice", R.drawable.img_cat_rice, Icons.Rounded.RiceBowl),
    OIL("oil", "तेल", "Oil", R.drawable.img_cat_oil, Icons.Rounded.OilBarrel),
    BISCUITS("biscuits", "बिस्किट", "Biscuits", R.drawable.img_cat_biscuits, Icons.Rounded.Cookie),
    NAMKEEN("namkeen", "नमकीन", "Namkeen", R.drawable.img_cat_namkeen, Icons.Rounded.LocalDining),
    CHIPS("chips", "चिप्स", "Chips", R.drawable.img_cat_chips, Icons.Rounded.Fastfood),
    KURKURE("kurkure", "कुरकुरे", "Kurkure", R.drawable.img_cat_kurkure, Icons.Rounded.TakeoutDining),
    SOAP("soap", "साबुन", "Soap", R.drawable.img_cat_soap, Icons.Rounded.Soap),
    SHAMPOO("shampoo", "शैंपू", "Shampoo", R.drawable.img_cat_shampoo, Icons.Rounded.Sanitizer),
    TOFFEE("toffee", "टॉफी", "Toffee", R.drawable.img_cat_toffee, Icons.Rounded.Icecream);

    companion object {
        fun fromKey(key: String): StoreCategory {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AATA
        }
    }
}

enum class OrderStatus(val key: String, val labelHindi: String) {
    PENDING("PENDING", "पेंडिंग"),
    ACCEPTED("ACCEPTED", "स्वीकृत"),
    DELIVERED("DELIVERED", "डिलीवर हो गया"),
    CANCELLED("CANCELLED", "रद्द");

    fun next(): OrderStatus = when (this) {
        PENDING -> ACCEPTED
        ACCEPTED -> DELIVERED
        DELIVERED -> DELIVERED
        CANCELLED -> CANCELLED
    }

    companion object {
        fun fromKey(key: String): OrderStatus = when {
            key.equals("PENDING", ignoreCase = true) || key.equals("PLACED", ignoreCase = true) -> PENDING
            key.equals("ACCEPTED", ignoreCase = true) || key.equals("PACKED", ignoreCase = true) -> ACCEPTED
            key.equals("DELIVERED", ignoreCase = true) -> DELIVERED
            key.equals("CANCELLED", ignoreCase = true) || key.equals("CANCELED", ignoreCase = true) -> CANCELLED
            else -> PENDING
        }
    }
}
