package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ProductEntity
import com.example.data.StoreCategory
import com.example.ui.components.CategoryTile
import com.example.ui.components.ProductCard
import com.example.ui.components.StoreImage
import com.example.ui.theme.BlueBorder
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.DisplayBrandFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    products: List<ProductEntity>,
    cartQuantities: Map<Long, Int>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCategoryClick: (StoreCategory) -> Unit,
    onSeeAllCategories: () -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onIncrementCart: (Long) -> Unit,
    onDecrementCart: (Long) -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val categoryCounts = remember(products) {
        products.groupingBy { it.category.key }.eachCount()
    }

    val displayedProducts = remember(products, searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            products.filter { it.isFeatured }.ifEmpty { products.take(10) }
        } else {
            products.filter { product ->
                product.name.contains(trimmed, ignoreCase = true) ||
                    product.category.titleHindi.contains(trimmed, ignoreCase = true) ||
                    product.category.titleEnglish.contains(trimmed, ignoreCase = true) ||
                    product.description.contains(trimmed, ignoreCase = true)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_lazy_column"),
        ) {
            // Royal Blue Branded Header
            item {
                StoreHeader(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                )
            }

            // Hero Banner (hide while actively searching so results appear immediately)
            if (searchQuery.isBlank()) {
                item {
                    HeroBannerCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                // Store Promises Row (Free Home Delivery & Cash on Delivery)
                item {
                    StorePromiseStrip(
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                // Categories Section Header + Horizontal Slider
                item(key = "home_categories_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderRow(
                            title = stringResource(R.string.all_categories),
                            actionText = stringResource(R.string.see_all),
                            onAction = onSeeAllCategories,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("home_categories_lazy_row"),
                        ) {
                            items(StoreCategory.entries, key = { it.key }) { category ->
                                CategoryTile(
                                    category = category,
                                    productCount = categoryCounts[category.key] ?: 0,
                                    onClick = { onCategoryClick(category) },
                                    modifier = Modifier.width(114.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Popular / Search Results Header
            item {
                SectionHeaderRow(
                    title = if (searchQuery.isBlank()) {
                        stringResource(R.string.popular_items)
                    } else {
                        "खोज परिणाम (${displayedProducts.size})"
                    },
                    actionText = if (searchQuery.isBlank()) "सभी सामान" else null,
                    onAction = if (searchQuery.isBlank()) onSeeAllCategories else null,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (displayedProducts.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BlueBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "कोई सामान नहीं मिला",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "कृपया किसी अन्य नाम या श्रेणी से खोजें।",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            } else {
                val rows = displayedProducts.chunked(columns)
                items(rows, key = { row -> "home_prod_row_${row.first().id}" }) { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        rowItems.forEach { product ->
                            ProductCard(
                                product = product,
                                quantityInCart = cartQuantities[product.id] ?: 0,
                                onAddClick = { onAddToCart(product) },
                                onIncrement = { onIncrementCart(product.id) },
                                onDecrement = { onDecrementCart(product.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(RoyalBlueDark, BrandBlue)),
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PureWhite.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.store_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                        ),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = PureWhite.copy(alpha = 0.88f),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.store_location_short),
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PureWhite.copy(alpha = 0.16f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = Color(0xFF9BE7A8),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "खुला है",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = BrandBlue,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = TextSecondary,
                        )
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureWhite,
                unfocusedContainerColor = PureWhite,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input"),
        )
    }
}

@Composable
private fun HeroBannerCard(modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, BlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 8.8f),
        ) {
            StoreImage(
                resId = R.drawable.img_store_banner,
                contentDescription = stringResource(R.string.cd_banner),
                modifier = Modifier.fillMaxSize(),
            )
            // Soft left-side blue-white readability scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to RoyalBlueDark.copy(alpha = 0.88f),
                                0.50f to BrandBlue.copy(alpha = 0.72f),
                                0.78f to Color.Transparent,
                            )
                        )
                    ),
            )

            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SuccessGreenBg,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.banner_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SuccessGreen,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.banner_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 25.sp,
                    ),
                    color = PureWhite,
                    modifier = Modifier.fillMaxWidth(0.62f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.banner_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxWidth(0.64f),
                )
            }
        }
    }
}

@Composable
private fun StorePromiseStrip(modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        PromiseChip(
            icon = Icons.Rounded.LocalShipping,
            title = "मुफ़्त डिलीवरी",
            subtitle = "₹0 शुल्क हर ऑर्डर पर",
            tint = SuccessGreen,
            bgColor = SuccessGreenBg,
            modifier = Modifier.weight(1f),
        )
        PromiseChip(
            icon = Icons.Rounded.Payments,
            title = "कैश ऑन डिलीवरी",
            subtitle = "सामान मिलने पर भुगतान",
            tint = BrandBlue,
            bgColor = SoftBlueTint,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PromiseChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BlueBorder),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bgColor),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionText: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = BrandBlue,
                )
            }
        }
    }
}
