package mx.virgo.core.data.repository

import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.network.api.ImageUploader
import mx.virgo.core.network.createOwnerVenuesApi
import mx.virgo.core.network.createUploadsApi
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** `048`: `PATCH /venues/{id}` con `location`/`photos` y fotos por URL firmada (`904`). */
class VenueMediaRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: VenueMediaRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val base = server.url("/").toString()
        // La API lleva token; el PUT a la URL firmada no debe llevarlo.
        val withToken =
            OkHttpClient
                .Builder()
                .addInterceptor { chain ->
                    chain.proceed(
                        chain
                            .request()
                            .newBuilder()
                            .header("Authorization", "Bearer t")
                            .build(),
                    )
                }.build()
        repository =
            VenueMediaRepositoryImpl(
                createOwnerVenuesApi(base),
                ImageUploader(createUploadsApi(base, withToken), OkHttpClient()),
            )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun locationGoesLongitudeFirstAndIsReadBack() =
        runTest {
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"id":"v-1","name":"Salón","location":{"type":"Point","coordinates":[-100.4,20.7]}}""",
                ),
            )

            val venue = (repository.setLocation("v-1", GeoPoint(20.7, -100.4)) as AppResult.Success).value

            val request = server.takeRequest()
            assertEquals("PATCH", request.method)
            assertEquals("/api/v1/venues/v-1", request.path)
            assertEquals(
                """{"location":{"type":"Point","coordinates":[-100.4,20.7]}}""",
                request.body.readUtf8(),
            )
            assertEquals(GeoPoint(20.7, -100.4), venue.location)
        }

    @Test
    fun photosAreSentWithOrder() =
        runTest {
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"id":"v-1","name":"Salón","photos":["https://cdn/b.jpg","https://cdn/a.jpg"]}""",
                ),
            )

            val venue =
                (
                    repository.setPhotos(
                        "v-1",
                        listOf("https://cdn/b.jpg", "https://cdn/a.jpg"),
                    ) as AppResult.Success
                ).value

            assertEquals(
                """{"photos":[{"url":"https://cdn/b.jpg","order":0},{"url":"https://cdn/a.jpg","order":1}]}""",
                server.takeRequest().body.readUtf8(),
            )
            assertEquals(listOf("https://cdn/b.jpg", "https://cdn/a.jpg"), venue.photos)
        }

    @Test
    fun uploadAsksForATicketPutsTheBytesWithoutTokenAndConfirms() =
        runTest {
            val putUrl = server.url("/s3/uploads/venues/x.jpg?sig=1").toString()
            server.enqueue(
                MockResponse().setResponseCode(201).setBody("""{"uploadUrl":"$putUrl","key":"uploads/venues/x.jpg"}"""),
            )
            server.enqueue(MockResponse().setResponseCode(200))
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"url":"https://cdn/new.jpg"}"""))

            val url = repository.upload(ImageUpload(byteArrayOf(1, 2, 3), "image/jpeg"))

            assertEquals(AppResult.Success("https://cdn/new.jpg"), url)
            val create = server.takeRequest()
            assertEquals("/api/v1/uploads", create.path)
            val ticket = create.body.readUtf8()
            assertTrue(ticket.contains("\"purpose\":\"venue_photo\""))
            assertTrue(ticket.contains("\"contentType\":\"image/jpeg\""))
            assertTrue(ticket.contains("\"size\":3"))
            val put = server.takeRequest()
            assertEquals("PUT", put.method)
            assertEquals("/s3/uploads/venues/x.jpg?sig=1", put.path)
            assertTrue(put.getHeader("Content-Type")!!.startsWith("image/jpeg"))
            assertNull(put.getHeader("Authorization"))
            assertEquals(3L, put.bodySize)
            val confirm = server.takeRequest()
            assertEquals("/api/v1/uploads/confirm", confirm.path)
            assertTrue(confirm.body.readUtf8().contains("\"key\":\"uploads/venues/x.jpg\""))
        }

    @Test
    fun failedPutDoesNotConfirm() =
        runTest {
            val putUrl = server.url("/s3/x.png").toString()
            server.enqueue(MockResponse().setResponseCode(201).setBody("""{"uploadUrl":"$putUrl","key":"k"}"""))
            server.enqueue(MockResponse().setResponseCode(403))

            val result = repository.upload(ImageUpload(byteArrayOf(1), "image/png"))

            assertTrue(result is AppResult.Failure)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun missingUploadEndpointIsNotFound() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(404).setBody("""{"title":"Not Found","status":404}"""))

            val result = repository.upload(ImageUpload(byteArrayOf(1), "image/png"))

            assertEquals(AppError.NotFound, (result as AppResult.Failure).error)
        }
}
