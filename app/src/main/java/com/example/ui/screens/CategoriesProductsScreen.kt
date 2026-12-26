package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProductEntity
import com.example.data.StoreCategory
import com.example.ui.components.CategoryTile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductCard
import com.example.ui.theme.BlueBorder
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.TextSecondary

@Composable
fun CategoriesProductsScreen(
    products: List<ProductEntity>,
    selectedCategory: StoreCategory?,
    cartQuantities: Map<Long, Int>,
    onSelectCategory: (StoreCategory?) -> Unit,
    onBackClick: () -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onIncrementCart: (Long) -> Unit,
    onDecrementCart: (Long) -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val categoryCounts = remember(products) {
        products.groupingBy { it.category.key }.eachCount()
    }

    val filteredProducts = remember(products, selectedCategory) {
        if (selectedCategory == null) products
        else products.filter { it.category == selectedCategory }
    }

    val verticalListState = rememberLazyListState()
    val chipRowState = rememberLazyListState()

    // Scroll product list to the top and reveal the active category chip whenever selection changes
    LaunchedEffect(selectedCategory) {
        verticalListState.scrollToItem(0)
        val chipIndex = if (selectedCategory == null) {
            0
        } else {
            StoreCategory.entries.indexOf(selectedCategory) + 1
        }
        if (chipIndex >= 0) {
            chipRowState.animateScrollToItem(chipIndex)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val productColumns = if (maxWidth >= 600.dp) 3 else 2
        val categoryColumns = if (maxWidth >= 600.dp) 5 else 2

        Column(modifier = Modifier.fillMaxSize()) {
            // Top blue bar
            Surface(
                color = PureWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (selectedCategory != null) 4.dp else 16.dp,
                                end = 16.dp,
                            ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (selectedCategory != null) {
                                IconButton(
                                    onClick = onBackClick,
                                    modifier = Modifier.testTag("category_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                        tint = RoyalBlueDark,
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = selectedCategory?.let { "${it.titleHindi} (${it.titleEnglish})" }
                                        ?: stringResource(R.string.all_categories),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RoyalBlueDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${filteredProducts.size} सामान उपलब्ध",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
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
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = " मुफ़्त डिलीवरी",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SuccessGreen,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Horizontal filter chips for quick category switching
                    LazyRow(
                        state = chipRowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "all") {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = {
                                    Text(
                                        text = "सभी (${products.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandBlue,
                                    selectedLabelColor = PureWhite,
                                    containerColor = SoftBlueTint,
                                    labelColor = RoyalBlueDark,
                                ),
                                border = BorderStroke(1.dp, BlueBorder),
                                modifier = Modifier.testTag("filter_chip_all"),
                            )
                        }
                        items(StoreCategory.entries, key = { it.key }) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { onSelectCategory(cat) },
                                label = {
                                    Text(
                                        text = "${cat.titleHindi} (${categoryCounts[cat.key] ?: 0})",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandBlue,
                                    selectedLabelColor = PureWhite,
                                    containerColor = PureWhite,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                border = BorderStroke(1.dp, if (selectedCategory == cat) BrandBlue else BlueBorder),
                                modifier = Modifier.testTag("filter_chip_${cat.key}"),
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = verticalListState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 18.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("category_products_list"),
            ) {
                if (selectedCategory == null) {
                    item(key = "cat_grid_header") {
                        Text(
                            text = "श्रेणी चुनें (10 श्रेणियाँ)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RoyalBlueDark,
                        )
                    }
                    val catRows = StoreCategory.entries.chunked(categoryColumns)
                    items(catRows, key = { row -> "cat_row_${row.first().key}" }) { rowCats ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowCats.forEach { cat ->
                                CategoryTile(
                                    category = cat,
                                    productCount = categoryCounts[cat.key] ?: 0,
                                    onClick = { onSelectCategory(cat) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(categoryColumns - rowCats.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    item(key = "all_products_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "सभी उपलब्ध सामान (${filteredProducts.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RoyalBlueDark,
                        )
                    }
                }

                if (filteredProducts.isEmpty()) {
                    item(key = "empty_category") {
                        EmptyStateView(
                            icon = Icons.Rounded.Category,
                            title = "इस श्रेणी में अभी कोई सामान नहीं है",
                            subtitle = "दुकानदार पैनल से नया सामान जोड़ सकते हैं।",
                            actionLabel = "सभी श्रेणियाँ देखें",
                            onAction = { onSelectCategory(null) },
                        )
                    }
                } else {
                    val rows = filteredProducts.chunked(productColumns)
                    items(rows, key = { row -> "prod_row_${row.first().id}" }) { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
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
                            repeat(productColumns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
