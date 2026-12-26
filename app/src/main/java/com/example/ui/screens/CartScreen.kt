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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CartItemDetail
import com.example.ui.components.CompactQuantityStepper
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StoreImage
import com.example.ui.components.formatRupee
import com.example.ui.theme.BlueBorder
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.DisplayBrandFontFamily
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LightBlueSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.CheckoutFormState

@Composable
fun CartScreen(
    cartItems: List<CartItemDetail>,
    subtotal: Int,
    checkoutForm: CheckoutFormState,
    onIncrement: (Long) -> Unit,
    onDecrement: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onPlaceOrder: () -> Unit,
    onStartShopping: () -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Surface(
            color = PureWhite,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.cart_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = RoyalBlueDark,
                    )
                    Text(
                        text = "${cartItems.sumOf { it.quantity }} सामान • मुफ़्त होम डिलीवरी",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessGreenBg,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "₹0 डिलीवरी",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SuccessGreen,
                        )
                    }
                }
            }
        }

        if (cartItems.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomContentPadding.calculateBottomPadding()),
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.ShoppingCart,
                    title = stringResource(R.string.cart_empty_title),
                    subtitle = stringResource(R.string.cart_empty_subtitle),
                    actionLabel = stringResource(R.string.start_shopping),
                    onAction = onStartShopping,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Free Home Delivery Banner Strip
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SuccessGreenBg,
                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "बधाई हो! इस ऑर्डर पर आपके लिए होम डिलीवरी बिल्कुल मुफ़्त है।",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = SuccessGreen,
                            )
                        }
                    }
                }

                // Cart Item Cards
                items(cartItems, key = { it.product.id }) { detail ->
                    CartItemRowCard(
                        detail = detail,
                        onIncrement = { onIncrement(detail.product.id) },
                        onDecrement = { onDecrement(detail.product.id) },
                        onRemove = { onRemove(detail.product.id) },
                    )
                }

                // Automatic Bill Summary Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BlueBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.bill_summary),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = RoyalBlueDark,
                            )
                            BillLine(
                                label = stringResource(R.string.items_total),
                                value = formatRupee(subtotal),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                            )
                            BillLine(
                                label = stringResource(R.string.home_delivery),
                                value = stringResource(R.string.free_label),
                                valueColor = SuccessGreen,
                            )
                            HorizontalDivider(color = BlueBorder)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(R.string.total_payable),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = RoyalBlueDark,
                                )
                                Text(
                                    text = formatRupee(subtotal),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = DisplayBrandFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = RoyalBlueDark,
                                    modifier = Modifier.testTag("cart_grand_total"),
                                )
                            }
                        }
                    }
                }

                // Payment Method Card (Cash on Delivery ONLY - No fake payment integration)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.5.dp, BrandBlue),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.payment_method),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = RoyalBlueDark,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SoftBlueTint,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    RadioButton(
                                        selected = true,
                                        onClick = {},
                                        colors = RadioButtonDefaults.colors(selectedColor = BrandBlue),
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(PureWhite),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Payments,
                                            contentDescription = null,
                                            tint = BrandBlue,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.cod_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = RoyalBlueDark,
                                        )
                                        Text(
                                            text = stringResource(R.string.cod_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Customer Delivery Details Form
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, BlueBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.delivery_details),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = RoyalBlueDark,
                            )

                            OutlinedTextField(
                                value = checkoutForm.customerName,
                                onValueChange = onNameChange,
                                singleLine = true,
                                label = { Text(stringResource(R.string.customer_name_label)) },
                                placeholder = { Text("जैसे: राजेश कुमार") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = BrandBlue)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = BlueBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_name_input"),
                            )

                            OutlinedTextField(
                                value = checkoutForm.customerPhone,
                                onValueChange = onPhoneChange,
                                singleLine = true,
                                label = { Text(stringResource(R.string.customer_phone_label)) },
                                placeholder = { Text("10 अंकों का मोबाइल नंबर") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Phone, contentDescription = null, tint = BrandBlue)
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = BlueBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_phone_input"),
                            )

                            OutlinedTextField(
                                value = checkoutForm.customerAddress,
                                onValueChange = onAddressChange,
                                minLines = 2,
                                maxLines = 3,
                                label = { Text(stringResource(R.string.customer_address_label)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BrandBlue)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = BlueBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_address_input"),
                            )
                        }
                    }
                }

                // Place Order Button
                item {
                    Button(
                        onClick = onPlaceOrder,
                        enabled = !checkoutForm.isPlacingOrder,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = PureWhite,
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("place_order_button"),
                    ) {
                        if (checkoutForm.isPlacingOrder) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.place_order)} • ${formatRupee(subtotal)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ऑर्डर दर्ज करने के बाद आप तुरंत WhatsApp पर पूरा बिल भेज सकेंगे।",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CartItemRowCard(
    detail: CartItemDetail,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, BlueBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LightBlueSurface),
            ) {
                StoreImage(
                    resId = detail.product.category.imageRes,
                    imagePath = detail.product.imagePath,
                    contentDescription = detail.product.name,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = detail.product.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${detail.product.unit} • ${formatRupee(detail.product.price)} प्रति पीस",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CompactQuantityStepper(
                        quantity = detail.quantity,
                        maxQuantity = detail.product.stock,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                    )
                    Text(
                        text = formatRupee(detail.lineTotal),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayBrandFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = RoyalBlueDark,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_cart_item_${detail.product.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove),
                    tint = ErrorRed,
                )
            }
        }
    }
}

@Composable
private fun BillLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}
