package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class FAQ(
    val id: Long? = null, // bigserial
    val question: String,
    val answer: String? = null,
    val category: String? = null,
    val created_at: String? = null
)

