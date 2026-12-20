package com.mati

import io.ktor.server.application.*
import org.jetbrains.exposed.sql.Database

fun Application.configureDatabases() {
    val url = System.getenv("DATABASE_URL")
        ?: error("DATABASE_URL must be set before the server starts")
    val user = System.getenv("DATABASE_USER")
        ?: error("DATABASE_USER must be set before the server starts")
    val password = System.getenv("DATABASE_PASSWORD")
        ?: error("DATABASE_PASSWORD must be set before the server starts")

    Database.connect(
        url = url,
        driver = "org.postgresql.Driver",
        user = user,
        password = password,
    )
}
