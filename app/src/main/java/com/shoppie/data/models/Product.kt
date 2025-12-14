package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Product(
    val id: Long? = null, // bigserial
    val seller_id: String, // UUID references auth.users(id)
    val name: String,
    val price: Double,
    val stock: Int = 0,
    val category: String? = null,
    val description: String? = null,
    val image_url: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null
)

