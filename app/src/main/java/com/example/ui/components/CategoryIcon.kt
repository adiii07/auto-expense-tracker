package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun CategoryIcon(
    iconName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp
) {
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (e: Exception) {
        Color(0xFF3B82F6)
    }

    val imageVector: ImageVector = when (iconName.lowercase()) {
        "fastfood", "food" -> Icons.Default.Fastfood
        "shopping_bag", "shopping" -> Icons.Default.ShoppingBag
        "subscriptions", "subscription" -> Icons.Default.Subscriptions
        "receipt_long", "bills" -> Icons.Default.ReceiptLong
        "directions_car", "transport" -> Icons.Default.DirectionsCar
        "movie", "entertainment" -> Icons.Default.Movie
        "shopping_cart", "groceries" -> Icons.Default.ShoppingCart
        "medical_services", "health" -> Icons.Default.MedicalServices
        "attach_money", "income", "salary" -> Icons.Default.AttachMoney
        "help_outline", "uncategorized" -> Icons.Default.HelpOutline
        else -> Icons.Default.Category
    }

    Box(
        modifier = modifier
            .size(size)
            .background(color = parsedColor.copy(alpha = 0.15f), shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = parsedColor,
            modifier = Modifier.size(iconSize)
        )
    }
}
