package com.mati.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: Int? = null,
    val email: String,
    val password: String,
    val full_name: String,
    val role: String = "user",
    val registered_at: Long = System.currentTimeMillis(),
)

@Serializable
data class UserPublicResponse(
    val id: Int?,
    val email: String,
    val full_name: String,
    val role: String,
    val registered_at: Long,
)

fun User.toPublicResponse() = UserPublicResponse(
    id = id,
    email = email,
    full_name = full_name,
    role = role,
    registered_at = registered_at,
)
