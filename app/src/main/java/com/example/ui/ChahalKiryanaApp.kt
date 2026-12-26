package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.StickyCartBar
import com.example.ui.screens.AdminAuthScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesProductsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.StoreTab
import com.example.ui.viewmodel.StoreViewModel

private data class NavDestination(
    val tab: StoreTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val Destinations = listOf(
    NavDestination(StoreTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(StoreTab.CATEGORIES, R.string.nav_categories, Icons.Rounded.Category, Icons.Outlined.Category, "nav_categories"),
    NavDestination(StoreTab.CART, R.string.nav_cart, Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart, "nav_cart"),
    NavDestination(StoreTab.ORDERS, R.string.nav_orders, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_orders"),
    NavDestination(StoreTab.ADMIN, R.string.nav_admin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
)

@Composable
fun ChahalKiryanaApp(viewModel: StoreViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantityMap.collectAsStateWithLifecycle()
    val totalCartCount by viewModel.totalCartCount.collectAsStateWithLifecycle()
    val cartSubtotal by viewModel.cartSubtotal.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeOrderDetailId by viewModel.activeOrderDetailId.collectAsStateWithLifecycle()
    val justPlacedOrderId by viewModel.justPlacedOrderId.collectAsStateWithLifecycle()
    val checkoutForm by viewModel.checkoutForm.collectAsStateWithLifecycle()
    val ownerWhatsApp by viewModel.ownerWhatsAppNumber.collectAsStateWithLifecycle()
    val isAdminPasswordConfigured by viewModel.isAdminPasswordConfigured.collectAsStateWithLifecycle()
    val isAdminAuthenticated by viewModel.isAdminAuthenticated.collectAsStateWithLifecycle()
    val adminAuthError by viewModel.adminAuthError.collectAsStateWithLifecycle()
    val salesSummary by viewModel.salesSummary.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle back button gracefully from secondary tabs and selected categories
    BackHandler(enabled = activeOrderDetailId == null && currentTab != StoreTab.HOME) {
        if (currentTab == StoreTab.CATEGORIES) {
            viewModel.handleBackFromCategory()
        } else {
            viewModel.selectTab(StoreTab.HOME)
        }
    }

    val activeOrderDetail = remember(activeOrderDetailId, orders) {
        activeOrderDetailId?.let { id -> orders.firstOrNull { it.order.id == id } }
    }

    val showStickyCart = activeOrderDetail == null &&
        totalCartCount > 0 &&
        (currentTab == StoreTab.HOME || currentTab == StoreTab.CATEGORIES)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = if (useNavRail) WindowInsets.safeDrawing else WindowInsets.statusBars,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = RoyalBlueDark,
                        contentColor = PureWhite,
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && activeOrderDetail == null) {
                    NavigationBar(
                        containerColor = PureWhite,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        Destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    if (dest.tab == StoreTab.CART && totalCartCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = BrandBlue, contentColor = PureWhite) {
                                                    Text(totalCartCount.toString())
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrandBlue,
                                    selectedTextColor = BrandBlue,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = SoftBlueTint,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
            ) {
                if (useNavRail && activeOrderDetail == null) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    if (dest.tab == StoreTab.CART && totalCartCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = BrandBlue, contentColor = PureWhite) {
                                                    Text(totalCartCount.toString())
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    }
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BrandBlue,
                                    selectedTextColor = BrandBlue,
                                    indicatorColor = SoftBlueTint,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val contentBottomPadding = PaddingValues(
                        bottom = innerPadding.calculateBottomPadding() + if (showStickyCart) 84.dp else 0.dp,
                    )

                    if (activeOrderDetail != null) {
                        OrderDetailScreen(
                            orderWithItems = activeOrderDetail,
                            isNewlyPlaced = justPlacedOrderId == activeOrderDetail.order.id,
                            isAdminAuthenticated = isAdminAuthenticated,
                            ownerWhatsAppNumber = ownerWhatsApp,
                            onBack = { viewModel.closeOrderDetail() },
                            onUpdateStatus = { newStatus ->
                                viewModel.updateOrderStatus(activeOrderDetail.order.id, newStatus)
                            },
                            bottomContentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding()),
                        )
                    } else {
                        when (currentTab) {
                            StoreTab.HOME -> HomeScreen(
                                products = products,
                                cartQuantities = cartQuantities,
                                searchQuery = searchQuery,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onCategoryClick = viewModel::openCategory,
                                onSeeAllCategories = { viewModel.openCategory(null) },
                                onAddToCart = viewModel::addToCart,
                                onIncrementCart = viewModel::incrementCart,
                                onDecrementCart = viewModel::decrementCart,
                                bottomContentPadding = contentBottomPadding,
                            )

                            StoreTab.CATEGORIES -> CategoriesProductsScreen(
                                products = products,
                                selectedCategory = selectedCategory,
                                cartQuantities = cartQuantities,
                                onSelectCategory = viewModel::setSelectedCategory,
                                onBackClick = viewModel::handleBackFromCategory,
                                onAddToCart = viewModel::addToCart,
                                onIncrementCart = viewModel::incrementCart,
                                onDecrementCart = viewModel::decrementCart,
                                bottomContentPadding = contentBottomPadding,
                            )

                            StoreTab.CART -> CartScreen(
                                cartItems = cartItems,
                                subtotal = cartSubtotal,
                                checkoutForm = checkoutForm,
                                onIncrement = viewModel::incrementCart,
                                onDecrement = viewModel::decrementCart,
                                onRemove = viewModel::removeFromCart,
                                onNameChange = viewModel::updateCustomerName,
                                onPhoneChange = viewModel::updateCustomerPhone,
                                onAddressChange = viewModel::updateCustomerAddress,
                                onPlaceOrder = viewModel::placeOrder,
                                onStartShopping = { viewModel.selectTab(StoreTab.HOME) },
                                bottomContentPadding = contentBottomPadding,
                            )

                            StoreTab.ORDERS -> OrdersScreen(
                                orders = orders,
                                onOrderClick = { id -> viewModel.openOrderDetail(id, newlyPlaced = false) },
                                onStartShopping = { viewModel.selectTab(StoreTab.HOME) },
                                bottomContentPadding = contentBottomPadding,
                            )

                            StoreTab.ADMIN -> {
                                if (!isAdminAuthenticated) {
                                    AdminAuthScreen(
                                        isPasswordConfigured = isAdminPasswordConfigured,
                                        authError = adminAuthError,
                                        onClearError = viewModel::clearAdminAuthError,
                                        onSetupPassword = viewModel::setupAdminPassword,
                                        onLogin = viewModel::loginAdmin,
                                        bottomContentPadding = contentBottomPadding,
                                    )
                                } else {
                                    AdminScreen(
                                        products = products,
                                        orders = orders,
                                        salesSummary = salesSummary,
                                        ownerWhatsAppNumber = ownerWhatsApp,
                                        onLogout = viewModel::logoutAdmin,
                                        onChangePassword = viewModel::changeAdminPassword,
                                        onSaveWhatsAppNumber = viewModel::saveOwnerWhatsAppNumber,
                                        onSaveProduct = viewModel::saveProduct,
                                        onAdjustStock = viewModel::adjustStock,
                                        onSetStock = viewModel::setStock,
                                        onDeleteProduct = viewModel::deleteProduct,
                                        onUpdateOrderStatus = viewModel::updateOrderStatus,
                                        onOrderClick = { id -> viewModel.openOrderDetail(id, newlyPlaced = false) },
                                        bottomContentPadding = contentBottomPadding,
                                    )
                                }
                            }
                        }
                    }

                    // Floating Sticky Cart Bar on Home & Categories
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showStickyCart,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = innerPadding.calculateBottomPadding() + 12.dp,
                            ),
                    ) {
                        StickyCartBar(
                            itemCount = totalCartCount,
                            totalAmount = cartSubtotal,
                            onClick = { viewModel.selectTab(StoreTab.CART) },
                        )
                    }
                }
            }
        }
    }
}
