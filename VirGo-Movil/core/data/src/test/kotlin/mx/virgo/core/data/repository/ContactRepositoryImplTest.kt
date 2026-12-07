package mx.virgo.core.data.repository

import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ContactMessage
import mx.virgo.core.network.createContactApi
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** `047`: `POST /contact` (backend `096`). */
class ContactRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ContactRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = ContactRepositoryImpl(createContactApi(server.url("/").toString()))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun sendsTrimmedMessage() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(201))

            val result = repository.send(ContactMessage(" Ana ", "ana@mail.com ", " Hola, necesito ayuda "))

            assertTrue(result is AppResult.Success)
            val request = server.takeRequest()
            assertEquals("/api/v1/contact", request.path)
            assertEquals(
                """{"name":"Ana","email":"ana@mail.com","message":"Hola, necesito ayuda"}""",
                request.body.readUtf8(),
            )
        }

    @Test
    fun notImplementedIsNotFound() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(501))

            val result = repository.send(ContactMessage("Ana", "ana@mail.com", "Hola, necesito ayuda"))

            assertEquals(AppError.NotFound, (result as AppResult.Failure).error)
        }

    @Test
    fun tooManyRequestsIsRateLimited() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(429))

            val result = repository.send(ContactMessage("Ana", "ana@mail.com", "Hola, necesito ayuda"))

            assertEquals(AppError.RateLimited, (result as AppResult.Failure).error)
        }
}
