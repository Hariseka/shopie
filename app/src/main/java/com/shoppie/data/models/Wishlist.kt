package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Wishlist(
    val id: Long? = null, // bigserial
    val user_id: String, // UUID references auth.users(id)
    val product_id: Long, // bigint references products(id)
    val created_at: String? = null
)

