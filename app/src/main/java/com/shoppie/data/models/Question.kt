package com.shoppie.data.models

import kotlinx.serialization.Serializable

@Serializable
data class Question(
    val id: Long? = null, // bigserial
    val user_id: String, // UUID references auth.users(id)
    val question: String,
    val answer: String? = null,
    val status: String = "waiting", // waiting, answered
    val created_at: String? = null,
    val updated_at: String? = null
)

