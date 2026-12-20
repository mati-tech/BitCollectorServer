package com.mati.utils

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.server.auth.jwt.*
import java.util.*

object JwtConfig {
    private val secret: String = (System.getenv("JWT_SECRET") ?: System.getProperty("JWT_SECRET"))
        ?.takeIf { it.length >= 32 }
        ?: error("JWT_SECRET must be set to a random value of at least 32 characters")

    private const val issuer = "com.mati"
    private const val validityInMs = 36_000_00 * 10

    private val algorithm = Algorithm.HMAC256(secret)

    fun generateToken(email: String, role: String): String = JWT.create()
        .withSubject("Authentication")
        .withIssuer(issuer)
        .withClaim("email", email)
        .withClaim("role", role)
        .withExpiresAt(Date(System.currentTimeMillis() + validityInMs))
        .sign(algorithm)

    fun configure(config: JWTAuthenticationProvider.Config) {
        config.verifier(JWT.require(algorithm).withIssuer(issuer).build())
        config.validate { credential ->
            val email = credential.payload.getClaim("email").asString()
            if (email != null) JWTPrincipal(credential.payload) else null
        }
    }
}
