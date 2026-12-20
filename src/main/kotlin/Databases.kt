package com.mati

import io.ktor.server.application.*
import org.jetbrains.exposed.sql.Database

private fun setting(name: String): String? =
    System.getenv(name) ?: System.getProperty(name)

fun Application.configureDatabases() {
    val url = setting("DATABASE_URL")
        ?: error("DATABASE_URL must be set before the server starts")
    val driver = setting("DATABASE_DRIVER") ?: "org.postgresql.Driver"
    val user = setting("DATABASE_USER")
        ?: if (driver == "org.h2.Driver") "sa" else error("DATABASE_USER must be set before the server starts")
    val password = setting("DATABASE_PASSWORD")
        ?: if (driver == "org.h2.Driver") "" else error("DATABASE_PASSWORD must be set before the server starts")

    Database.connect(
        url = url,
        driver = driver,
        user = user,
        password = password,
    )
}
