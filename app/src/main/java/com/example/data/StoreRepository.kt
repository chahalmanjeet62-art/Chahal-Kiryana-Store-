package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class StoreRepository(private val storeDao: StoreDao) {
    val allProducts: Flow<List<ProductEntity>> = storeDao.observeAllProducts()

    val cartDetails: Flow<List<CartItemDetail>> = combine(
        storeDao.observeAllProducts(),
        storeDao.observeCartItems(),
    ) { products, cartItems ->
        val byId = products.associateBy { it.id }
        cartItems.mapNotNull { entry ->
            val product = byId[entry.productId] ?: return@mapNotNull null
            if (entry.quantity <= 0) null else CartItemDetail(product, entry.quantity)
        }.sortedBy { it.product.name }
    }

    val allOrders: Flow<List<OrderWithItems>> = storeDao.observeAllOrders()

    fun observeOrder(orderId: Long): Flow<OrderWithItems?> = storeDao.observeOrderById(orderId)

    suspend fun ensureSeeded() {
        AppDatabase.seedIfEmpty(storeDao)
    }

    suspend fun addToCart(productId: Long): Result<Unit> = runCatching {
        val product = storeDao.getProductById(productId)
            ?: throw IllegalStateException("यह सामान अभी उपलब्ध नहीं है।")
        if (product.stock <= 0) {
            throw IllegalStateException("${product.name} का स्टॉक समाप्त हो चुका है।")
        }
        val existing = storeDao.getCartItem(productId)
        val nextQty = (existing?.quantity ?: 0) + 1
        if (nextQty > product.stock) {
            throw IllegalStateException("केवल ${product.stock} स्टॉक उपलब्ध है।")
        }
        storeDao.upsertCartItem(CartItemEntity(productId = productId, quantity = nextQty))
    }

    suspend fun updateCartQuantity(productId: Long, newQuantity: Int): Result<Unit> = runCatching {
        if (newQuantity <= 0) {
            storeDao.deleteCartItem(productId)
            return@runCatching
        }
        val product = storeDao.getProductById(productId)
            ?: throw IllegalStateException("यह सामान उपलब्ध नहीं है।")
        val clamped = newQuantity.coerceAtMost(product.stock)
        if (clamped <= 0) {
            storeDao.deleteCartItem(productId)
            throw IllegalStateException("${product.name} का स्टॉक समाप्त हो चुका है।")
        }
        storeDao.upsertCartItem(CartItemEntity(productId = productId, quantity = clamped))
        if (newQuantity > product.stock) {
            throw IllegalStateException("केवल ${product.stock} स्टॉक उपलब्ध है।")
        }
    }

    suspend fun adjustCartQuantity(productId: Long, delta: Int): Result<String?> = runCatching {
        storeDao.adjustCartQuantityAtomic(productId, delta)
    }

    suspend fun removeFromCart(productId: Long): Result<Unit> = runCatching {
        storeDao.deleteCartItem(productId)
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        customerAddress: String,
    ): Result<Long> = runCatching {
        storeDao.placeOrderAtomic(customerName, customerPhone, customerAddress)
    }

    suspend fun updateOrderStatus(orderId: Long, status: OrderStatus): Result<Unit> = runCatching {
        storeDao.updateOrderStatusAtomic(orderId, status)
    }

    suspend fun saveProduct(
        id: Long?,
        name: String,
        categoryKey: String,
        price: Int,
        purchasePrice: Int,
        unit: String,
        stock: Int,
        imagePath: String?,
        isFeatured: Boolean,
        description: String,
    ): Result<String?> = runCatching {
        val cleanName = name.trim()
        val cleanUnit = unit.trim().ifBlank { "पीस" }
        val cleanPrice = price.coerceAtLeast(1)
        val cleanPurchase = purchasePrice.coerceAtLeast(0)
        val cleanStock = stock.coerceAtLeast(0)
        val previousImagePath = if (id != null && id != 0L) {
            storeDao.getProductById(id)?.imagePath
        } else {
            null
        }
        val entity = ProductEntity(
            id = id ?: 0,
            name = cleanName,
            categoryKey = categoryKey,
            price = cleanPrice,
            purchasePrice = cleanPurchase,
            unit = cleanUnit,
            stock = cleanStock,
            imagePath = imagePath?.takeIf { it.isNotBlank() },
            isFeatured = isFeatured,
            description = description.trim(),
            updatedAt = System.currentTimeMillis(),
        )
        if (id == null || id == 0L) {
            storeDao.insertProduct(entity)
            null
        } else {
            storeDao.updateProduct(entity)
            // Return replaced image path so caller can clean up orphaned file
            if (previousImagePath != null && previousImagePath != entity.imagePath) previousImagePath else null
        }
    }

    suspend fun adjustStock(productId: Long, delta: Int): Result<Unit> = runCatching {
        storeDao.adjustStock(productId, delta)
    }

    suspend fun setStock(productId: Long, newStock: Int): Result<Unit> = runCatching {
        storeDao.setStock(productId, newStock.coerceAtLeast(0))
    }

    suspend fun deleteProduct(productId: Long): Result<String?> = runCatching {
        storeDao.deleteProductAndCleanCart(productId)
    }
}
