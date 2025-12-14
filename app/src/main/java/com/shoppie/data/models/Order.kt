package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Order(
    val id: Long? = null, // bigserial
    val user_id: String, // UUID references auth.users(id)
    val address_id: Long? = null, // bigint references shipping_addresses(id)
    val status: String = "pending", // pending, diproses, selesai, dibatalkan
    val total_price: Double = 0.0,
    val created_at: String? = null
)

@Serializable
data class OrderItem(
    val id: Long? = null, // bigserial
    val order_id: Long, // bigint references orders(id)
    val product_id: Long, // bigint references products(id)
    val quantity: Int,
    val price: Double,
    val created_at: String? = null
)

@Serializable
data class OrderWithItems(
    val id: Long? = null,
    val user_id: String,
    val address_id: Long? = null,
    val status: String,
    val total_price: Double,
    val created_at: String? = null,
    val order_items: List<OrderItemWithProduct>? = null
)

@Serializable
data class OrderItemWithProduct(
    val id: Long? = null,
    val order_id: Long,
    val product_id: Long,
    val quantity: Int,
    val price: Double,
    val created_at: String? = null,
    val product: Product? = null
)

