package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryKey: String,
    val price: Int,
    val purchasePrice: Int = 0,
    val unit: String,
    val stock: Int,
    val imagePath: String? = null,
    val isFeatured: Boolean = false,
    val description: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val category: StoreCategory
        get() = StoreCategory.fromKey(categoryKey)

    val profitPerUnit: Int
        get() = if (purchasePrice > 0) price - purchasePrice else 0
}

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: Long,
    val quantity: Int,
)

data class CartItemDetail(
    val product: ProductEntity,
    val quantity: Int,
) {
    val lineTotal: Int
        get() = product.price * quantity
}

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val totalAmount: Int,
    val deliveryCharge: Int = 0,
    val paymentMode: String = "कैश ऑन डिलीवरी (COD)",
    val statusKey: String = OrderStatus.PENDING.key,
    val itemCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val status: OrderStatus
        get() = OrderStatus.fromKey(statusKey)
}

@Entity(tableName = "order_items")
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val productId: Long,
    val productName: String,
    val unit: String,
    val unitPrice: Int,
    val quantity: Int,
    val lineTotal: Int,
)

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId",
    )
    val items: List<OrderItemEntity>,
)
