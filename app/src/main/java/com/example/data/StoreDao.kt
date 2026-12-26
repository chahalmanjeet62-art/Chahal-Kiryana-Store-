package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StoreDao {
    // Products
    @Query("SELECT * FROM products ORDER BY isFeatured DESC, name ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT COUNT(*) FROM products")
    suspend fun getProductCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("UPDATE products SET stock = MAX(0, stock + :delta), updatedAt = :timestamp WHERE id = :productId")
    suspend fun adjustStock(productId: Long, delta: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE products SET stock = MAX(0, :newStock), updatedAt = :timestamp WHERE id = :productId")
    suspend fun setStock(productId: Long, newStock: Int, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    // Cart
    @Query("SELECT * FROM cart_items")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE productId = :productId LIMIT 1")
    suspend fun getCartItem(productId: Long): CartItemEntity?

    @Query("SELECT * FROM cart_items")
    suspend fun getAllCartItemsSnapshot(): List<CartItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    suspend fun deleteCartItem(productId: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Transaction
    suspend fun adjustCartQuantityAtomic(productId: Long, delta: Int): String? {
        val currentQty = getCartItem(productId)?.quantity ?: 0
        val targetQty = currentQty + delta
        if (targetQty <= 0) {
            deleteCartItem(productId)
            return null
        }
        val product = getProductById(productId)
            ?: throw IllegalStateException("यह सामान उपलब्ध नहीं है।")
        if (product.stock <= 0) {
            deleteCartItem(productId)
            throw IllegalStateException("${product.name} का स्टॉक समाप्त हो चुका है।")
        }
        val clamped = targetQty.coerceAtMost(product.stock)
        upsertCartItem(CartItemEntity(productId = productId, quantity = clamped))
        return if (targetQty > product.stock) {
            "केवल ${product.stock} स्टॉक उपलब्ध है।"
        } else {
            null
        }
    }

    // Orders
    @Transaction
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<OrderWithItems>>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    fun observeOrderById(orderId: Long): Flow<OrderWithItems?>

    @Transaction
    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderWithItemsById(orderId: Long): OrderWithItems?

    @Insert
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("UPDATE orders SET statusKey = :statusKey WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: Long, statusKey: String)

    @Transaction
    suspend fun updateOrderStatusAtomic(orderId: Long, newStatus: OrderStatus) {
        val current = getOrderWithItemsById(orderId)
            ?: throw IllegalStateException("ऑर्डर नहीं मिला।")
        val oldStatus = current.order.status
        if (oldStatus == newStatus) return
        if (oldStatus == OrderStatus.CANCELLED || oldStatus == OrderStatus.DELIVERED) {
            throw IllegalStateException("पूरे या रद्द ऑर्डर की स्थिति बदली नहीं जा सकती।")
        }
        updateOrderStatus(orderId, newStatus.key)
        // Restore inventory when an active order is cancelled
        if (newStatus == OrderStatus.CANCELLED) {
            val now = System.currentTimeMillis()
            for (item in current.items) {
                adjustStock(item.productId, item.quantity, now)
            }
        }
    }

    @Transaction
    suspend fun deleteProductAndCleanCart(productId: Long): String? {
        val existingImagePath = getProductById(productId)?.imagePath
        deleteCartItem(productId)
        deleteProductById(productId)
        return existingImagePath
    }

    @Transaction
    suspend fun placeOrderAtomic(
        customerName: String,
        customerPhone: String,
        customerAddress: String,
    ): Long {
        val cartSnapshot = getAllCartItemsSnapshot()
        if (cartSnapshot.isEmpty()) {
            throw IllegalStateException("आपका कार्ट खाली है।")
        }

        val orderItemsDraft = mutableListOf<OrderItemEntity>()
        var totalAmount = 0
        var totalQty = 0
        val now = System.currentTimeMillis()

        for (cartEntry in cartSnapshot) {
            val product = getProductById(cartEntry.productId)
                ?: throw IllegalStateException("कुछ सामान उपलब्ध नहीं हैं। कृपया कार्ट जांचें।")
            if (product.stock < cartEntry.quantity) {
                throw IllegalStateException("${product.name} का केवल ${product.stock} स्टॉक उपलब्ध है।")
            }
            val lineTotal = product.price * cartEntry.quantity
            totalAmount += lineTotal
            totalQty += cartEntry.quantity
            orderItemsDraft.add(
                OrderItemEntity(
                    orderId = 0,
                    productId = product.id,
                    productName = product.name,
                    unit = product.unit,
                    unitPrice = product.price,
                    quantity = cartEntry.quantity,
                    lineTotal = lineTotal,
                )
            )
        }

        val shortCode = (now % 100000L).toString().padStart(5, '0')
        val orderId = insertOrder(
            OrderEntity(
                orderNumber = "CKS-$shortCode",
                customerName = customerName.trim(),
                customerPhone = customerPhone.trim(),
                customerAddress = customerAddress.trim(),
                totalAmount = totalAmount,
                deliveryCharge = 0,
                paymentMode = "कैश ऑन डिलीवरी (COD)",
                statusKey = OrderStatus.PENDING.key,
                itemCount = totalQty,
                createdAt = now,
            )
        )

        insertOrderItems(orderItemsDraft.map { it.copy(orderId = orderId) })

        for (cartEntry in cartSnapshot) {
            adjustStock(cartEntry.productId, -cartEntry.quantity, now)
        }

        clearCart()
        return orderId
    }
}
