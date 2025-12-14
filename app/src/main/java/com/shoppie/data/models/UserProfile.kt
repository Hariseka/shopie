package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String, // UUID, primary key, references auth.users(id)
    val full_name: String? = null,
    val phone: String? = null,
    val photo_url: String? = null,
    val default_address_id: Long? = null,
    val created_at: String? = null,
    val updated_at: String? = null
)

