package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProductEntity
import com.example.data.StoreCategory
import com.example.ui.components.StoreImage
import com.example.ui.theme.BlueBorder
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LightBlueSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.TextSecondary
import com.example.util.ProductImageStorage
import kotlinx.coroutines.launch

@Composable
fun AddEditProductDialog(
    initialProduct: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        categoryKey: String,
        sellingPriceText: String,
        purchasePriceText: String,
        unit: String,
        stockText: String,
        imagePath: String?,
        isFeatured: Boolean,
        description: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var selectedCategory by remember { mutableStateOf(initialProduct?.category ?: StoreCategory.AATA) }
    var sellingPriceText by remember { mutableStateOf(initialProduct?.price?.toString() ?: "") }
    var purchasePriceText by remember {
        mutableStateOf(
            if (initialProduct != null && initialProduct.purchasePrice > 0) {
                initialProduct.purchasePrice.toString()
            } else {
                ""
            }
        )
    }
    var unit by remember { mutableStateOf(initialProduct?.unit ?: "1 किग्रा") }
    var stockText by remember { mutableStateOf(initialProduct?.stock?.toString() ?: "10") }
    var imagePath by remember { mutableStateOf(initialProduct?.imagePath) }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var isFeatured by remember { mutableStateOf(initialProduct?.isFeatured ?: false) }
    var description by remember { mutableStateOf(initialProduct?.description ?: "") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isSavingPhoto = true
            photoError = null
            scope.launch {
                ProductImageStorage.savePickedImage(context, uri)
                    .onSuccess { savedPath ->
                        val prev = imagePath
                        imagePath = savedPath
                        if (prev != null && prev != initialProduct?.imagePath) {
                            ProductImageStorage.deleteImageFileIfManaged(context, prev)
                        }
                    }
                    .onFailure { err ->
                        photoError = err.message ?: "फ़ोटो सेव नहीं हो सकी।"
                    }
                isSavingPhoto = false
            }
        }
    }

    val quickUnits = remember {
        listOf("1 किग्रा", "5 किग्रा", "10 किग्रा", "500 ग्राम", "200 ग्राम", "1 लीटर", "500 मि.ली.", "पैकेट", "बोतल", "पीस")
    }

    val sellNum = sellingPriceText.toIntOrNull()
    val buyNum = purchasePriceText.toIntOrNull()
    val margin = if (sellNum != null && buyNum != null && buyNum > 0) sellNum - buyNum else null

    AlertDialog(
        onDismissRequest = {
            if (imagePath != null && imagePath != initialProduct?.imagePath) {
                ProductImageStorage.deleteImageFileIfManaged(context, imagePath)
            }
            onDismiss()
        },
        containerColor = PureWhite,
        title = {
            Text(
                text = if (initialProduct == null) {
                    stringResource(R.string.admin_add_product)
                } else {
                    stringResource(R.string.admin_edit_product)
                },
                style = MaterialTheme.typography.titleLarge,
                color = RoyalBlueDark,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Product Photo Picker (Zero-permission Android Photo Picker)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LightBlueSurface,
                    border = BorderStroke(1.dp, BlueBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PureWhite),
                        ) {
                            StoreImage(
                                resId = selectedCategory.imageRes,
                                imagePath = imagePath,
                                contentDescription = "सामान की फ़ोटो",
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (isSavingPhoto) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(PureWhite.copy(alpha = 0.7f)),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isSavingPhoto,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("admin_pick_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (imagePath != null) "फ़ोटो बदलें" else "फ़ोटो चुनें")
                            }
                            if (imagePath != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "कस्टम फ़ोटो लगी है",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            val old = imagePath
                                            imagePath = null
                                            if (old != null && old != initialProduct?.imagePath) {
                                                ProductImageStorage.deleteImageFileIfManaged(context, old)
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "फ़ोटो हटाएं",
                                            tint = ErrorRed,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "गैलरी से फ़ोटो चुनें (वैकल्पिक)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                            if (photoError != null) {
                                Text(
                                    text = photoError ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ErrorRed,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("सामान का नाम") },
                    placeholder = { Text("जैसे: सरसों का तेल") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_product_name_input"),
                )

                Text(
                    text = "श्रेणी चुनें",
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalBlueDark,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StoreCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.titleHindi) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandBlue,
                                selectedLabelColor = PureWhite,
                            ),
                        )
                    }
                }

                // Purchase Price & Selling Price
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePriceText,
                        onValueChange = { raw -> purchasePriceText = raw.filter { it.isDigit() } },
                        singleLine = true,
                        label = { Text("खरीद मूल्य (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_purchase_price_input"),
                    )
                    OutlinedTextField(
                        value = sellingPriceText,
                        onValueChange = { raw -> sellingPriceText = raw.filter { it.isDigit() } },
                        singleLine = true,
                        label = { Text("बिक्री मूल्य (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_selling_price_input"),
                    )
                }

                if (margin != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (margin >= 0) SuccessGreenBg else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (margin >= 0) {
                                "अनुमानित लाभ: ₹$margin प्रति ${unit.ifBlank { "पीस" }}"
                            } else {
                                "ध्यान दें: बिक्री मूल्य खरीद मूल्य से ₹${-margin} कम है।"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (margin >= 0) SuccessGreen else ErrorRed,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { raw -> stockText = raw.filter { it.isDigit() } },
                        singleLine = true,
                        label = { Text("स्टॉक मात्रा") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_stock_input"),
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        singleLine = true,
                        label = { Text("वज़न / पैक") },
                        modifier = Modifier.weight(1f),
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickUnits) { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    maxLines = 2,
                    label = { Text("विवरण (वैकल्पिक)") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = isFeatured,
                        onCheckedChange = { isFeatured = it },
                        colors = CheckboxDefaults.colors(checkedColor = BrandBlue),
                    )
                    Text(
                        text = "होम स्क्रीन पर 'लोकप्रिय' में दिखाएं",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        selectedCategory.key,
                        sellingPriceText,
                        purchasePriceText,
                        unit,
                        stockText,
                        imagePath,
                        isFeatured,
                        description,
                    )
                },
                enabled = !isSavingPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.testTag("admin_save_product_button"),
            ) {
                Text(stringResource(R.string.admin_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (imagePath != null && imagePath != initialProduct?.imagePath) {
                        ProductImageStorage.deleteImageFileIfManaged(context, imagePath)
                    }
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}

@Composable
fun UpdateStockDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var stockText by remember { mutableStateOf(product.stock.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(
                text = "स्टॉक अपडेट करें",
                style = MaterialTheme.typography.titleLarge,
                color = RoyalBlueDark,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { raw -> stockText = raw.filter { it.isDigit() } },
                    singleLine = true,
                    label = { Text("नया स्टॉक") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_exact_stock_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(stockText) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
            ) {
                Text(stringResource(R.string.admin_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}

@Composable
fun ChangeAdminPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (current: String, next: String, confirm: String) -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(
                text = "एडमिन पासवर्ड बदलें",
                style = MaterialTheme.typography.titleLarge,
                color = RoyalBlueDark,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = current,
                    onValueChange = { current = it },
                    singleLine = true,
                    label = { Text("वर्तमान पासवर्ड") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = next,
                    onValueChange = { next = it },
                    singleLine = true,
                    label = { Text("नया पासवर्ड") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    singleLine = true,
                    label = { Text("नया पासवर्ड दोबारा लिखें") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(current, next, confirm) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
            ) {
                Text(stringResource(R.string.admin_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.admin_cancel))
            }
        },
    )
}
