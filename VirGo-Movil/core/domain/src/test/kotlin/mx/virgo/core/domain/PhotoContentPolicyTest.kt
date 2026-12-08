package mx.virgo.core.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** `056`: decisión con las etiquetas del modelo del teléfono. */
class PhotoContentPolicyTest {
    @Test
    fun venueLabelAboveThresholdIsAllowed() {
        assertEquals(PhotoCheck.Allowed, PhotoContentPolicy.decide(listOf(ImageLabel("Room", 0.9f))))
    }

    @Test
    fun thresholdIsInclusive() {
        assertEquals(PhotoCheck.Allowed, PhotoContentPolicy.decide(listOf(ImageLabel("Garden", 0.6f))))
    }

    @Test
    fun venueLabelBelowThresholdDoesNotCount() {
        val check = PhotoContentPolicy.decide(listOf(ImageLabel("Garden", 0.59f), ImageLabel("Car", 0.95f)))
        assertEquals(PhotoCheck.Unrelated(listOf("Car", "Garden")), check)
    }

    @Test
    fun unrelatedPhotoShowsItsTopThreeLabels() {
        val labels =
            listOf(
                ImageLabel("Cat", 0.7f),
                ImageLabel("Pet", 0.92f),
                ImageLabel("Fur", 0.81f),
                ImageLabel("Whiskers", 0.65f),
            )
        assertEquals(PhotoCheck.Unrelated(listOf("Pet", "Fur", "Cat")), PhotoContentPolicy.decide(labels))
    }

    @Test
    fun noLabelsAtAllAsksTheOwner() {
        assertEquals(PhotoCheck.Unrelated(emptyList()), PhotoContentPolicy.decide(emptyList()))
    }

    @Test
    fun unavailableLabelerNeverBlocksTheUpload() {
        assertEquals(PhotoCheck.Allowed, PhotoContentPolicy.decide(null))
    }

    @Test
    fun anyRelatedLabelIsEnoughAmongOthers() {
        val labels = listOf(ImageLabel("Car", 0.95f), ImageLabel("Party", 0.61f))
        assertEquals(PhotoCheck.Allowed, PhotoContentPolicy.decide(labels))
    }

    @Test
    fun labelsAreCaseSensitiveLikeTheModel() {
        assertTrue(PhotoContentPolicy.decide(listOf(ImageLabel("room", 0.9f))) is PhotoCheck.Unrelated)
    }

    @Test
    fun typicalEventLabelsAreRelated() {
        listOf("Cake", "Tableware", "Marriage", "Pool", "Ballroom", "Flower", "Event").forEach { label ->
            assertEquals(label, PhotoCheck.Allowed, PhotoContentPolicy.decide(listOf(ImageLabel(label, 0.8f))))
        }
    }

    @Test
    fun useCaseRunsTheCheckerOnTheBytes() =
        runTest {
            var seen: ByteArray? = null
            val useCase =
                CheckPhotoUseCase(
                    object : ImageContentChecker {
                        override suspend fun labels(bytes: ByteArray): List<ImageLabel> {
                            seen = bytes
                            return listOf(ImageLabel("Building", 0.88f))
                        }
                    },
                )
            val bytes = byteArrayOf(1, 2, 3)

            assertEquals(PhotoCheck.Allowed, useCase(bytes))
            assertTrue(seen.contentEquals(bytes))
        }
}
