package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class ShippingAddress(
    val id: Long? = null, // bigserial
    val user_id: String, // UUID references auth.users(id)
    val label: String, // e.g., "Rumah", "Kantor"
    val address: String,
    val is_default: Boolean = false,
    val created_at: String? = null
)

