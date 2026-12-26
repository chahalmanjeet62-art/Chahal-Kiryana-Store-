package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CartItemDetail
import com.example.data.OrderStatus
import com.example.data.OrderWithItems
import com.example.data.ProductEntity
import com.example.data.StoreCategory
import com.example.data.StorePreferences
import com.example.data.StoreRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class StoreTab {
    HOME,
    CATEGORIES,
    CART,
    ORDERS,
    ADMIN,
}

data class CheckoutFormState(
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "ग्राम देवरड़, जुलाना, जींद, हरियाणा",
    val isPlacingOrder: Boolean = false,
)

data class AdminSalesSummary(
    val dailySales: Int = 0,
    val totalSales: Int = 0,
    val todayOrdersCount: Int = 0,
    val activeOrdersCount: Int = 0,
    val deliveredOrdersCount: Int = 0,
    val cancelledOrdersCount: Int = 0,
)

class StoreViewModel(
    private val repository: StoreRepository,
    private val preferences: StorePreferences,
    private val onDeleteManagedImage: (String?) -> Unit = {},
) : ViewModel() {

    val ownerWhatsAppNumber: StateFlow<String> = preferences.ownerWhatsAppNumber
    val isAdminPasswordConfigured: StateFlow<Boolean> = preferences.isAdminPasswordConfigured

    private val _isAdminAuthenticated = MutableStateFlow(false)
    val isAdminAuthenticated: StateFlow<Boolean> = _isAdminAuthenticated.asStateFlow()

    private val _adminAuthError = MutableStateFlow<String?>(null)
    val adminAuthError: StateFlow<String?> = _adminAuthError.asStateFlow()

    val products: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val cartItems: StateFlow<List<CartItemDetail>> = repository.cartDetails
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val cartQuantityMap: StateFlow<Map<Long, Int>> = cartItems
        .map { list -> list.associate { it.product.id to it.quantity } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap(),
        )

    val totalCartCount: StateFlow<Int> = cartItems
        .map { list -> list.sumOf { it.quantity } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0,
        )

    val cartSubtotal: StateFlow<Int> = cartItems
        .map { list -> list.sumOf { it.lineTotal } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0,
        )

    val orders: StateFlow<List<OrderWithItems>> = repository.allOrders
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val salesSummary: StateFlow<AdminSalesSummary> = orders
        .map { list -> computeSalesSummary(list) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AdminSalesSummary(),
        )

    private val _currentTab = MutableStateFlow(StoreTab.HOME)
    val currentTab: StateFlow<StoreTab> = _currentTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow<StoreCategory?>(null)
    val selectedCategory: StateFlow<StoreCategory?> = _selectedCategory.asStateFlow()

    private val _openedCategoryFromHome = MutableStateFlow(false)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeOrderDetailId = MutableStateFlow<Long?>(null)
    val activeOrderDetailId: StateFlow<Long?> = _activeOrderDetailId.asStateFlow()

    private val _justPlacedOrderId = MutableStateFlow<Long?>(null)
    val justPlacedOrderId: StateFlow<Long?> = _justPlacedOrderId.asStateFlow()

    private val _checkoutForm = MutableStateFlow(CheckoutFormState())
    val checkoutForm: StateFlow<CheckoutFormState> = _checkoutForm.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    // --- Navigation ---

    fun selectTab(tab: StoreTab) {
        _activeOrderDetailId.value = null
        if (tab != StoreTab.CATEGORIES) {
            _openedCategoryFromHome.value = false
        }
        // Automatically lock Admin Panel when switching back to any customer tab
        if (tab != StoreTab.ADMIN && _isAdminAuthenticated.value) {
            _isAdminAuthenticated.value = false
            _adminAuthError.value = null
        }
        _currentTab.value = tab
    }

    fun openCategory(category: StoreCategory?) {
        _selectedCategory.value = category
        _openedCategoryFromHome.value = (_currentTab.value == StoreTab.HOME && category != null)
        _activeOrderDetailId.value = null
        _currentTab.value = StoreTab.CATEGORIES
    }

    fun setSelectedCategory(category: StoreCategory?) {
        if (category == null) {
            _openedCategoryFromHome.value = false
        }
        _selectedCategory.value = category
    }

    fun handleBackFromCategory() {
        if (_selectedCategory.value != null) {
            if (_openedCategoryFromHome.value) {
                _openedCategoryFromHome.value = false
                _selectedCategory.value = null
                _currentTab.value = StoreTab.HOME
            } else {
                _selectedCategory.value = null
            }
        } else {
            _currentTab.value = StoreTab.HOME
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openOrderDetail(orderId: Long, newlyPlaced: Boolean = false) {
        _justPlacedOrderId.value = if (newlyPlaced) orderId else null
        _activeOrderDetailId.value = orderId
    }

    fun closeOrderDetail() {
        val wasNew = _justPlacedOrderId.value != null
        _activeOrderDetailId.value = null
        _justPlacedOrderId.value = null
        if (wasNew) {
            _currentTab.value = StoreTab.ORDERS
        }
    }

    // --- Admin Authentication ---

    fun clearAdminAuthError() {
        _adminAuthError.value = null
    }

    fun setupAdminPassword(newPassword: String, confirmPassword: String) {
        if (newPassword.length < StorePreferences.MIN_PASSWORD_LENGTH) {
            _adminAuthError.value = "पासवर्ड कम से कम ${StorePreferences.MIN_PASSWORD_LENGTH} अक्षर या अंकों का होना चाहिए।"
            return
        }
        if (newPassword != confirmPassword) {
            _adminAuthError.value = "दोनों पासवर्ड एक जैसे नहीं हैं।"
            return
        }
        val ok = preferences.setAdminPassword(newPassword)
        if (ok) {
            _adminAuthError.value = null
            _isAdminAuthenticated.value = true
            emitMessage("दुकानदार पासवर्ड सफलतापूर्वक सेट हो गया!")
        } else {
            _adminAuthError.value = "पासवर्ड सेव नहीं हो सका।"
        }
    }

    fun loginAdmin(password: String) {
        val lockSeconds = preferences.remainingLockoutSeconds()
        if (lockSeconds > 0) {
            _adminAuthError.value = "बहुत बार गलत प्रयास। कृपया $lockSeconds सेकंड बाद प्रयास करें।"
            return
        }
        if (password.isEmpty()) {
            _adminAuthError.value = "कृपया एडमिन पासवर्ड लिखें।"
            return
        }
        if (preferences.verifyAdminPassword(password)) {
            _adminAuthError.value = null
            _isAdminAuthenticated.value = true
            emitMessage("एडमिन पैनल में आपका स्वागत है!")
        } else {
            val nextLock = preferences.remainingLockoutSeconds()
            _adminAuthError.value = if (nextLock > 0) {
                "5 बार गलत पासवर्ड। कृपया $nextLock सेकंड बाद प्रयास करें।"
            } else {
                "गलत पासवर्ड! कृपया सही पासवर्ड डालें।"
            }
        }
    }

    fun logoutAdmin() {
        _isAdminAuthenticated.value = false
        _adminAuthError.value = null
        emitMessage("एडमिन पैनल लॉगआउट हो गया।")
    }

    fun changeAdminPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit,
    ) {
        if (!requireAdmin()) return
        if (!preferences.verifyAdminPassword(currentPassword)) {
            emitMessage("वर्तमान पासवर्ड गलत है।")
            return
        }
        if (newPassword.length < StorePreferences.MIN_PASSWORD_LENGTH) {
            emitMessage("नया पासवर्ड कम से कम ${StorePreferences.MIN_PASSWORD_LENGTH} अक्षरों का होना चाहिए।")
            return
        }
        if (newPassword != confirmPassword) {
            emitMessage("नया पासवर्ड और पुष्टि पासवर्ड मेल नहीं खाते।")
            return
        }
        if (preferences.setAdminPassword(newPassword)) {
            emitMessage("एडमिन पासवर्ड सफलतापूर्वक बदल गया!")
            onSuccess()
        } else {
            emitMessage("पासवर्ड बदला नहीं जा सका।")
        }
    }

    private fun requireAdmin(): Boolean {
        if (!_isAdminAuthenticated.value) {
            emitMessage("यह कार्य केवल दुकानदार लॉगिन के बाद ही संभव है।")
            return false
        }
        return true
    }

    // --- Customer Shopping Cart ---

    fun addToCart(product: ProductEntity) {
        viewModelScope.launch {
            repository.addToCart(product.id)
                .onSuccess {
                    _snackbarMessage.emit("${product.name} कार्ट में जोड़ा गया")
                }
                .onFailure { err ->
                    _snackbarMessage.emit(err.message ?: "जोड़ने में समस्या आई।")
                }
        }
    }

    fun incrementCart(productId: Long) {
        viewModelScope.launch {
            repository.adjustCartQuantity(productId, 1)
                .onSuccess { warning ->
                    if (warning != null) _snackbarMessage.emit(warning)
                }
                .onFailure { err ->
                    _snackbarMessage.emit(err.message ?: "मात्रा नहीं बढ़ाई जा सकी।")
                }
        }
    }

    fun decrementCart(productId: Long) {
        viewModelScope.launch {
            repository.adjustCartQuantity(productId, -1)
                .onFailure { err ->
                    _snackbarMessage.emit(err.message ?: "मात्रा अपडेट नहीं हुई।")
                }
        }
    }

    fun removeFromCart(productId: Long) {
        viewModelScope.launch {
            repository.removeFromCart(productId)
            _snackbarMessage.emit("सामान कार्ट से हटाया गया")
        }
    }

    fun updateCustomerName(value: String) {
        _checkoutForm.value = _checkoutForm.value.copy(customerName = value)
    }

    fun updateCustomerPhone(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(10)
        _checkoutForm.value = _checkoutForm.value.copy(customerPhone = digitsOnly)
    }

    fun updateCustomerAddress(value: String) {
        _checkoutForm.value = _checkoutForm.value.copy(customerAddress = value)
    }

    fun placeOrder() {
        val form = _checkoutForm.value
        if (form.isPlacingOrder) return

        val name = form.customerName.trim()
        val phone = form.customerPhone.trim()
        val address = form.customerAddress.trim()

        if (name.length < 2) {
            emitMessage("कृपया ग्राहक का नाम लिखें।")
            return
        }
        if (phone.length < 10) {
            emitMessage("कृपया 10 अंकों का सही मोबाइल नंबर लिखें।")
            return
        }
        if (address.length < 6) {
            emitMessage("कृपया डिलीवरी का पूरा पता लिखें।")
            return
        }

        _checkoutForm.value = form.copy(isPlacingOrder = true)
        viewModelScope.launch {
            repository.placeOrder(name, phone, address)
                .onSuccess { orderId ->
                    _checkoutForm.value = form.copy(isPlacingOrder = false)
                    openOrderDetail(orderId, newlyPlaced = true)
                    _snackbarMessage.emit("ऑर्डर सफलतापूर्वक दर्ज हो गया!")
                }
                .onFailure { err ->
                    _checkoutForm.value = form.copy(isPlacingOrder = false)
                    _snackbarMessage.emit(err.message ?: "ऑर्डर पूरा नहीं हो सका।")
                }
        }
    }

    // --- Admin-Protected Mutations ---

    fun updateOrderStatus(orderId: Long, status: OrderStatus) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status)
                .onSuccess {
                    val extra = if (status == OrderStatus.CANCELLED) " (स्टॉक वापस जोड़ा गया)" else ""
                    _snackbarMessage.emit("ऑर्डर स्थिति: ${status.labelHindi}$extra")
                }
                .onFailure { err ->
                    _snackbarMessage.emit(err.message ?: "स्थिति अपडेट नहीं हो सकी।")
                }
        }
    }

    fun saveProduct(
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
    ) {
        if (!requireAdmin()) return

        val cleanName = name.trim()
        val parsedSelling = sellingPriceText.trim().toIntOrNull()
        val parsedPurchase = purchasePriceText.trim().ifBlank { "0" }.toIntOrNull()
        val parsedStock = stockText.trim().toIntOrNull()

        if (cleanName.isEmpty()) {
            emitMessage("कृपया सामान का नाम लिखें।")
            return
        }
        if (parsedSelling == null || parsedSelling <= 0) {
            emitMessage("कृपया सही बिक्री मूल्य (₹) लिखें।")
            return
        }
        if (parsedPurchase == null || parsedPurchase < 0) {
            emitMessage("कृपया सही खरीद मूल्य (₹) लिखें।")
            return
        }
        if (parsedStock == null || parsedStock < 0) {
            emitMessage("कृपया सही स्टॉक संख्या लिखें।")
            return
        }

        viewModelScope.launch {
            repository.saveProduct(
                id = id,
                name = cleanName,
                categoryKey = categoryKey,
                price = parsedSelling,
                purchasePrice = parsedPurchase,
                unit = unit,
                stock = parsedStock,
                imagePath = imagePath,
                isFeatured = isFeatured,
                description = description,
            ).onSuccess { replacedImagePath ->
                onDeleteManagedImage(replacedImagePath)
                _snackbarMessage.emit(
                    if (id == null || id == 0L) "नया सामान जोड़ा गया!" else "सामान अपडेट हो गया!"
                )
                onSaved()
            }.onFailure {
                _snackbarMessage.emit("सामान सेव करने में समस्या आई।")
            }
        }
    }

    fun adjustStock(productId: Long, delta: Int) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            repository.adjustStock(productId, delta)
        }
    }

    fun setStock(productId: Long, stockText: String, onSaved: () -> Unit = {}) {
        if (!requireAdmin()) return
        val parsed = stockText.trim().toIntOrNull()
        if (parsed == null || parsed < 0) {
            emitMessage("कृपया सही स्टॉक संख्या लिखें।")
            return
        }
        viewModelScope.launch {
            repository.setStock(productId, parsed)
                .onSuccess {
                    _snackbarMessage.emit("स्टॉक अपडेट हो गया: $parsed")
                    onSaved()
                }
                .onFailure {
                    _snackbarMessage.emit("स्टॉक अपडेट नहीं हो सका।")
                }
        }
    }

    fun deleteProduct(productId: Long) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { removedImagePath ->
                    onDeleteManagedImage(removedImagePath)
                    _snackbarMessage.emit("सामान हटाया गया।")
                }
                .onFailure {
                    _snackbarMessage.emit("सामान हटाने में समस्या आई।")
                }
        }
    }

    fun saveOwnerWhatsAppNumber(rawNumber: String) {
        if (!requireAdmin()) return
        val ok = preferences.saveOwnerWhatsAppNumber(rawNumber)
        if (ok) {
            emitMessage("दुकानदार WhatsApp नंबर सेव हो गया!")
        } else {
            emitMessage("कृपया सही 10 अंकों का WhatsApp नंबर लिखें।")
        }
    }

    private fun computeSalesSummary(orders: List<OrderWithItems>): AdminSalesSummary {
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        var dailySales = 0
        var totalSales = 0
        var todayCount = 0
        var activeCount = 0
        var deliveredCount = 0
        var cancelledCount = 0

        for (entry in orders) {
            val o = entry.order
            val isToday = o.createdAt >= startOfToday
            if (isToday) todayCount++
            when (o.status) {
                OrderStatus.PENDING, OrderStatus.ACCEPTED -> {
                    activeCount++
                    totalSales += o.totalAmount
                    if (isToday) dailySales += o.totalAmount
                }

                OrderStatus.DELIVERED -> {
                    deliveredCount++
                    totalSales += o.totalAmount
                    if (isToday) dailySales += o.totalAmount
                }

                OrderStatus.CANCELLED -> {
                    cancelledCount++
                }
            }
        }

        return AdminSalesSummary(
            dailySales = dailySales,
            totalSales = totalSales,
            todayOrdersCount = todayCount,
            activeOrdersCount = activeCount,
            deliveredOrdersCount = deliveredCount,
            cancelledOrdersCount = cancelledCount,
        )
    }

    private fun emitMessage(text: String) {
        viewModelScope.launch { _snackbarMessage.emit(text) }
    }

    class Factory(
        private val repository: StoreRepository,
        private val preferences: StorePreferences,
        private val onDeleteManagedImage: (String?) -> Unit = {},
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StoreViewModel(repository, preferences, onDeleteManagedImage) as T
        }
    }
}
