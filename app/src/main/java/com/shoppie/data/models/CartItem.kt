package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class CartItem(
    val id: Long? = null, // bigserial
    val user_id: String, // UUID references auth.users(id)
    val product_id: Long, // bigint references products(id)
    val quantity: Int = 1,
    val created_at: String? = null
)

@Serializable
data class CartItemWithProduct(
    val id: Long? = null,
    val user_id: String,
    val product_id: Long,
    val quantity: Int,
    val created_at: String? = null,
    val product: Product? = null
)

