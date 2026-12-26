package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrderStatus
import com.example.data.OrderWithItems
import com.example.data.ProductEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.StoreImage
import com.example.ui.components.formatRupee
import com.example.ui.theme.BlueBorder
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.DisplayBrandFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedBg
import com.example.ui.theme.LightBlueSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberBg
import com.example.ui.viewmodel.AdminSalesSummary
import com.example.util.WhatsAppOrderHelper

private val AdminWhatsAppGreen = Color(0xFF16A34A)

@Composable
fun AdminScreen(
    products: List<ProductEntity>,
    orders: List<OrderWithItems>,
    salesSummary: AdminSalesSummary,
    ownerWhatsAppNumber: String,
    onLogout: () -> Unit,
    onChangePassword: (current: String, next: String, confirm: String, onSuccess: () -> Unit) -> Unit,
    onSaveWhatsAppNumber: (String) -> Unit,
    onSaveProduct: (
        id: Long?,
        name: String,
        categoryKey: String,
        sellingPriceText: String,
        purchasePriceText: String,
        unit: String,
        stockText: String,
        imagePath: String?,
        isFeatured: Boolean,
        description: String,
        onSaved: () -> Unit,
    ) -> Unit,
    onAdjustStock: (Long, Int) -> Unit,
    onSetStock: (Long, String, () -> Unit) -> Unit,
    onDeleteProduct: (Long) -> Unit,
    onUpdateOrderStatus: (Long, OrderStatus) -> Unit,
    onOrderClick: (Long) -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var stockEditingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showLowStockOnly by remember { mutableStateOf(false) }
    var orderStatusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val lowStockProducts = remember(products) {
        products.filter { it.stock <= 5 }.sortedBy { it.stock }
    }
    val visibleProducts = remember(products, showLowStockOnly) {
        if (showLowStockOnly) lowStockProducts else products
    }
    val visibleOrders = remember(orders, orderStatusFilter) {
        if (orderStatusFilter == null) orders else orders.filter { it.order.status == orderStatusFilter }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Admin Header with Logout & Change Password
            Surface(
                color = PureWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_title),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = RoyalBlueDark,
                            )
                            Text(
                                text = "सुरक्षित दुकानदार मोड • बिक्री, स्टॉक व ऑर्डर",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                        IconButton(
                            onClick = { showChangePasswordDialog = true },
                            modifier = Modifier.testTag("admin_change_password_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = "पासवर्ड बदलें",
                                tint = BrandBlue,
                            )
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("admin_logout_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "लॉगआउट",
                                tint = ErrorRed,
                            )
                        }
                    }

                    TabRow(
                        selectedTabIndex = selectedSubTab,
                        containerColor = PureWhite,
                        contentColor = BrandBlue,
                    ) {
                        Tab(
                            selected = selectedSubTab == 0,
                            onClick = { selectedSubTab = 0 },
                            text = {
                                Text(
                                    text = "${stringResource(R.string.admin_products_tab)} (${products.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            },
                            modifier = Modifier.testTag("admin_tab_products"),
                        )
                        Tab(
                            selected = selectedSubTab == 1,
                            onClick = { selectedSubTab = 1 },
                            text = {
                                Text(
                                    text = "${stringResource(R.string.admin_orders_tab)} (${orders.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            },
                            modifier = Modifier.testTag("admin_tab_orders"),
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_lazy_column"),
            ) {
                // Daily Sales & Total Sales 2x2 Dashboard
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatCard(
                                title = "आज की बिक्री (${salesSummary.todayOrdersCount})",
                                value = formatRupee(salesSummary.dailySales),
                                icon = Icons.Rounded.Today,
                                tint = BrandBlue,
                                bg = SoftBlueTint,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_daily_sales_card"),
                            )
                            AdminStatCard(
                                title = "कुल बिक्री",
                                value = formatRupee(salesSummary.totalSales),
                                icon = Icons.Rounded.TrendingUp,
                                tint = SuccessGreen,
                                bg = SuccessGreenBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_total_sales_card"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatCard(
                                title = "कुल ऑर्डर (सक्रिय: ${salesSummary.activeOrdersCount})",
                                value = orders.size.toString(),
                                icon = Icons.Rounded.ReceiptLong,
                                tint = BrandBlue,
                                bg = SoftBlueTint,
                                modifier = Modifier.weight(1f),
                            )
                            AdminStatCard(
                                title = "कम स्टॉक अलर्ट",
                                value = lowStockProducts.size.toString(),
                                icon = Icons.Rounded.WarningAmber,
                                tint = if (lowStockProducts.isNotEmpty()) WarningAmber else SuccessGreen,
                                bg = if (lowStockProducts.isNotEmpty()) WarningAmberBg else SuccessGreenBg,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Low Stock Alert Banner when any product has <= 5 stock
                if (lowStockProducts.isNotEmpty()) {
                    item {
                        LowStockAlertCard(
                            lowStockProducts = lowStockProducts,
                            onRestockClick = { productId -> onAdjustStock(productId, 10) },
                            onViewLowStock = {
                                selectedSubTab = 0
                                showLowStockOnly = true
                            },
                        )
                    }
                }

                // Store Owner WhatsApp Number Setting Card
                item {
                    WhatsAppSettingCard(
                        savedNumber = ownerWhatsAppNumber,
                        onSave = onSaveWhatsAppNumber,
                    )
                }

                if (selectedSubTab == 0) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !showLowStockOnly,
                                    onClick = { showLowStockOnly = false },
                                    label = { Text("सभी (${products.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandBlue,
                                        selectedLabelColor = PureWhite,
                                    ),
                                )
                                FilterChip(
                                    selected = showLowStockOnly,
                                    onClick = { showLowStockOnly = true },
                                    label = { Text("कम स्टॉक (${lowStockProducts.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = WarningAmber,
                                        selectedLabelColor = PureWhite,
                                    ),
                                )
                            }
                            TextButton(onClick = {
                                editingProduct = null
                                showAddDialog = true
                            }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.admin_add_product))
                            }
                        }
                    }

                    if (visibleProducts.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.WarningAmber,
                                title = "कम स्टॉक में कोई सामान नहीं है",
                                subtitle = "सभी सामान पर्याप्त मात्रा में उपलब्ध हैं।",
                            )
                        }
                    } else {
                        items(visibleProducts, key = { it.id }) { product ->
                            AdminProductRowCard(
                                product = product,
                                onIncreaseStock = { onAdjustStock(product.id, 5) },
                                onDecreaseStock = { onAdjustStock(product.id, -1) },
                                onSetStockClick = { stockEditingProduct = product },
                                onEdit = {
                                    editingProduct = product
                                    showAddDialog = true
                                },
                                onDelete = { pendingDeleteProduct = product },
                            )
                        }
                    }
                } else {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = orderStatusFilter == null,
                                    onClick = { orderStatusFilter = null },
                                    label = { Text("सभी (${orders.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandBlue,
                                        selectedLabelColor = PureWhite,
                                    ),
                                )
                            }
                            items(OrderStatus.entries) { status ->
                                val count = orders.count { it.order.status == status }
                                FilterChip(
                                    selected = orderStatusFilter == status,
                                    onClick = { orderStatusFilter = status },
                                    label = { Text("${status.labelHindi} ($count)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandBlue,
                                        selectedLabelColor = PureWhite,
                                    ),
                                )
                            }
                        }
                    }

                    if (visibleOrders.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "इस स्थिति में कोई ऑर्डर नहीं है",
                                subtitle = "ग्राहक द्वारा ऑर्डर करते ही यहाँ पूरी सूची दिखेगी।",
                            )
                        }
                    } else {
                        items(visibleOrders, key = { it.order.id }) { orderWithItems ->
                            AdminOrderCard(
                                orderWithItems = orderWithItems,
                                onOpenDetail = { onOrderClick(orderWithItems.order.id) },
                                onUpdateStatus = { newStatus ->
                                    onUpdateOrderStatus(orderWithItems.order.id, newStatus)
                                },
                                onSendWhatsApp = {
                                    WhatsAppOrderHelper.sendOrderToWhatsApp(
                                        context = context,
                                        orderWithItems = orderWithItems,
                                        ownerWhatsAppNumber = ownerWhatsAppNumber,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        if (selectedSubTab == 0) {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showAddDialog = true
                },
                containerColor = BrandBlue,
                contentColor = PureWhite,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
                    )
                    .testTag("admin_add_product_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.admin_add_product))
            }
        }
    }

    if (showAddDialog) {
        AddEditProductDialog(
            initialProduct = editingProduct,
            onDismiss = { showAddDialog = false },
            onSave = { name, catKey, sellingPrice, purchasePrice, unit, stock, imagePath, featured, desc ->
                onSaveProduct(
                    editingProduct?.id,
                    name,
                    catKey,
                    sellingPrice,
                    purchasePrice,
                    unit,
                    stock,
                    imagePath,
                    featured,
                    desc,
                ) {
                    showAddDialog = false
                }
            },
        )
    }

    stockEditingProduct?.let { target ->
        UpdateStockDialog(
            product = target,
            onDismiss = { stockEditingProduct = null },
            onSave = { newStock ->
                onSetStock(target.id, newStock) {
                    stockEditingProduct = null
                }
            },
        )
    }

    if (showChangePasswordDialog) {
        ChangeAdminPasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onConfirm = { cur, next, confirm ->
                onChangePassword(cur, next, confirm) {
                    showChangePasswordDialog = false
                }
            },
        )
    }

    pendingDeleteProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            title = { Text(stringResource(R.string.admin_delete_confirm_title)) },
            text = { Text("${target.name} को दुकान की लिस्ट से हटाएं?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target.id)
                        pendingDeleteProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                ) {
                    Text(stringResource(R.string.admin_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProduct = null }) {
                    Text(stringResource(R.string.admin_cancel))
                }
            },
        )
    }
}

@Composable
private fun LowStockAlertCard(
    lowStockProducts: List<ProductEntity>,
    onRestockClick: (Long) -> Unit,
    onViewLowStock: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WarningAmberBg),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_low_stock_alert"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "कम स्टॉक अलर्ट (${lowStockProducts.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarningAmber,
                    )
                }
                TextButton(onClick = onViewLowStock) {
                    Text("सभी देखें", color = WarningAmber, style = MaterialTheme.typography.labelMedium)
                }
            }

            lowStockProducts.take(3).forEach { prod ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = prod.name,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (prod.stock <= 0) "स्टॉक समाप्त (0)" else "केवल ${prod.stock} बचा है",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (prod.stock <= 0) ErrorRed else WarningAmber,
                        )
                    }
                    Button(
                        onClick = { onRestockClick(prod.id) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp),
                    ) {
                        Text("+10 स्टॉक", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatsAppSettingCard(
    savedNumber: String,
    onSave: (String) -> Unit,
) {
    var inputText by remember(savedNumber) { mutableStateOf(savedNumber) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, if (savedNumber.length == 10) AdminWhatsAppGreen.copy(alpha = 0.5f) else WarningAmber.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "दुकानदार WhatsApp नंबर",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = RoyalBlueDark,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (savedNumber.length == 10) SuccessGreenBg else WarningAmberBg,
                ) {
                    Text(
                        text = if (savedNumber.length == 10) "सेव है" else "सेट करें",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (savedNumber.length == 10) SuccessGreen else WarningAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw -> inputText = raw.filter { it.isDigit() }.take(10) },
                    singleLine = true,
                    placeholder = { Text("10 अंकों का WhatsApp नंबर") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = AdminWhatsAppGreen)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminWhatsAppGreen,
                        unfocusedBorderColor = BlueBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_whatsapp_input"),
                )
                Button(
                    onClick = { onSave(inputText) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminWhatsAppGreen),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("admin_whatsapp_save_button"),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("सेव")
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BlueBorder),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DisplayBrandFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = RoyalBlueDark,
                    maxLines = 1,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AdminProductRowCard(
    product: ProductEntity,
    onIncreaseStock: () -> Unit,
    onDecreaseStock: () -> Unit,
    onSetStockClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val stockBg = when {
        product.stock <= 0 -> ErrorRedBg
        product.stock <= 5 -> WarningAmberBg
        else -> SuccessGreenBg
    }
    val stockFg = when {
        product.stock <= 0 -> ErrorRed
        product.stock <= 5 -> WarningAmber
        else -> SuccessGreen
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, if (product.stock <= 5) stockFg.copy(alpha = 0.45f) else BlueBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LightBlueSurface),
                ) {
                    StoreImage(
                        resId = product.category.imageRes,
                        imagePath = product.imagePath,
                        contentDescription = product.name,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${product.category.titleHindi} • ${product.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                    val buyLabel = if (product.purchasePrice > 0) "खरीद ${formatRupee(product.purchasePrice)} • " else ""
                    val profitLabel = if (product.purchasePrice > 0) " (लाभ ${formatRupee(product.profitPerUnit)})" else ""
                    Text(
                        text = "${buyLabel}बिक्री ${formatRupee(product.price)}$profitLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = BrandBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("admin_edit_${product.id}")) {
                    Icon(Icons.Rounded.Edit, contentDescription = "बदलें", tint = BrandBlue)
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("admin_delete_${product.id}")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "हटाएं", tint = ErrorRed)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    onClick = onSetStockClick,
                    shape = RoundedCornerShape(8.dp),
                    color = stockBg,
                ) {
                    Text(
                        text = if (product.stock <= 0) "स्टॉक: 0 (बदलें)" else "स्टॉक: ${product.stock} (बदलें)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = stockFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDecreaseStock,
                        enabled = product.stock > 0,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("1")
                    }
                    Button(
                        onClick = onIncreaseStock,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("5")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    orderWithItems: OrderWithItems,
    onOpenDetail: () -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit,
    onSendWhatsApp: () -> Unit,
) {
    val order = orderWithItems.order
    Card(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BlueBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${order.orderNumber} • ${formatRupee(order.totalAmount)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DisplayBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = RoyalBlueDark,
                    )
                    Text(
                        text = "${order.customerName} (${order.customerPhone})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = order.customerAddress,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusBadge(status = order.status)
            }

            if (order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (order.status == OrderStatus.PENDING) {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.ACCEPTED) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_accept_order_${order.id}"),
                        ) {
                            Text("स्वीकृत", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    Button(
                        onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_deliver_order_${order.id}"),
                    ) {
                        Text("डिलीवर", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ErrorRed),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_cancel_order_${order.id}"),
                    ) {
                        Text("रद्द", color = ErrorRed, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }

            OutlinedButton(
                onClick = onSendWhatsApp,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AdminWhatsAppGreen),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    tint = AdminWhatsAppGreen,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("WhatsApp पर बिल भेजें", color = AdminWhatsAppGreen, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
