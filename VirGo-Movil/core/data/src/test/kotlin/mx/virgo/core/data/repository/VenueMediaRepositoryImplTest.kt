package mx.virgo.core.data.repository

import kotlinx.coroutines.test.runTest
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.network.createOwnerVenuesApi
import mx.virgo.core.network.createUploadsApi
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** `048`: `PATCH /venues/{id}` con `location`/`photos` y `POST /uploads`. */
class VenueMediaRepositoryImplTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: VenueMediaRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val base = server.url("/").toString()
        repository = VenueMediaRepositoryImpl(createOwnerVenuesApi(base), createUploadsApi(base))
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
    fun uploadIsMultipartWithPurpose() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(201).setBody("""{"url":"https://cdn/new.jpg"}"""))

            val url = repository.upload(ImageUpload(byteArrayOf(1, 2, 3), "image/jpeg"))

            assertEquals(AppResult.Success("https://cdn/new.jpg"), url)
            val request = server.takeRequest()
            assertEquals("/api/v1/uploads", request.path)
            assertTrue(request.getHeader("Content-Type")!!.startsWith("multipart/form-data"))
            val body = request.body.readUtf8()
            assertTrue(body.contains("name=\"file\"; filename=\"photo.jpg\""))
            assertTrue(body.contains("name=\"purpose\""))
            assertTrue(body.contains("venue_photo"))
        }

    @Test
    fun missingUploadEndpointIsNotFound() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(404).setBody("""{"title":"Not Found","status":404}"""))

            val result = repository.upload(ImageUpload(byteArrayOf(1), "image/png"))

            assertEquals(AppError.NotFound, (result as AppResult.Failure).error)
        }
}
