package com.mati

import com.mati.model.User
import com.mati.respos.UserIntRepos
import com.mati.routing.configureUserRouting
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class ApplicationTest {

    @BeforeTest
    fun configureTestSettings() {
        System.setProperty("JWT_SECRET", "test-only-secret-that-is-at-least-32-characters")
        System.setProperty("DATABASE_URL", "jdbc:h2:mem:bitcollector-test;DB_CLOSE_DELAY=-1")
        System.setProperty("DATABASE_DRIVER", "org.h2.Driver")
        System.setProperty("DATABASE_USER", "sa")
        System.setProperty("DATABASE_PASSWORD", "")
    }

    @Test
    fun testRoot() = testApplication {
        application {
            module()
        }
        client.get("/").apply {
            assertEquals(HttpStatusCode.OK, status)
        }
    }

    @Test
    fun registrationHashesPasswordsAndOrdinaryUsersCannotManageAccounts() = testApplication {
        val repository = InMemoryUserRepository()
        application {
            install(ContentNegotiation) { json() }
            configureSecurity()
            configureUserRouting(repository)
        }

        val register = client.post("/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"user@example.test","password":"correct-horse-battery","full_name":"Test User","role":"admin"}""")
        }
        assertEquals(HttpStatusCode.Created, register.status)

        val stored = repository.getUserByEmail("user@example.test")
            ?: error("Registered user was not persisted")
        assertEquals("user", stored.role)
        assertNotEquals("correct-horse-battery", stored.password)
        assertTrue(stored.password.startsWith("\$2"))

        val wrongPassword = client.post("/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"user@example.test","password":"wrong-password"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, wrongPassword.status)

        val login = client.post("/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"user@example.test","password":"correct-horse-battery"}""")
        }
        assertEquals(HttpStatusCode.OK, login.status)
        val token = Json.parseToJsonElement(login.bodyAsText())
            .jsonObject["token"]!!.jsonPrimitive.content

        val adminOnly = client.get("/users") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.Forbidden, adminOnly.status)
    }

    @Test
    fun userAdminResponsesDoNotExposePasswordHashes() = testApplication {
        val repository = InMemoryUserRepository()
        val encoder = BCryptPasswordEncoder()
        val adminHash = encoder.encode("admin-password")
        repository.seed(
            User(
                id = 1,
                email = "admin@example.test",
                password = adminHash,
                full_name = "Test Admin",
                role = "admin",
            ),
        )
        application {
            install(ContentNegotiation) { json() }
            configureSecurity()
            configureUserRouting(repository)
        }

        val unauthenticated = client.get("/users")
        assertEquals(HttpStatusCode.Unauthorized, unauthenticated.status)

        val login = client.post("/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"admin@example.test","password":"admin-password"}""")
        }
        assertEquals(HttpStatusCode.OK, login.status)
        val token = Json.parseToJsonElement(login.bodyAsText())
            .jsonObject["token"]!!.jsonPrimitive.content

        val response = client.get("/users") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("admin@example.test"))
        assertFalse(response.bodyAsText().contains(adminHash))
    }
}

private class InMemoryUserRepository : UserIntRepos {
    private val users = mutableListOf<User>()
    private var nextId = 1

    fun seed(user: User) {
        users += user
        nextId = maxOf(nextId, (user.id ?: 0) + 1)
    }

    override suspend fun createUser(user: User): User {
        val created = user.copy(id = nextId++, role = "user")
        users += created
        return created
    }

    override suspend fun getUserById(id: Int): User? = users.find { it.id == id }

    override suspend fun getUserByEmail(email: String): User? = users.find { it.email == email }

    override suspend fun getAllUsers(): List<User> = users.toList()

    override suspend fun updateUser(id: Int, user: User): Boolean {
        val index = users.indexOfFirst { it.id == id }
        if (index < 0) return false
        users[index] = users[index].copy(
            email = user.email,
            password = user.password,
            full_name = user.full_name,
        )
        return true
    }

    override suspend fun deleteUser(id: Int): Boolean = users.removeIf { it.id == id }

    override suspend fun userExistsByEmail(email: String): Boolean = users.any { it.email == email }
}
