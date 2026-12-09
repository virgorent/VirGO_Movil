package mx.virgo.app.ui.ownervenues

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import mx.virgo.app.ui.place.LocalPinMap
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.VenueField
import mx.virgo.core.domain.VenueStatus
import mx.virgo.core.domain.VenueStep
import mx.virgo.core.testing.sampleVenueDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w393dp-h1600dp")
class OwnerVenuesScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val draft = OwnerVenue("v1", sampleVenueDraft(), VenueStatus.DRAFT)
    private val published = OwnerVenue("v2", sampleVenueDraft().copy(name = "Terraza Centro"), VenueStatus.PUBLISHED)

    @Test
    fun emptyListOffersToRegister() {
        var registered = false
        compose.setContent {
            VirGoTheme { OwnerVenuesContent(OwnerVenuesUiState(loading = false), {}, { registered = true }, {}) }
        }
        compose.onNodeWithText("Aún no registras salones").assertIsDisplayed()
        compose.onNodeWithText("Registrar salón").performClick()
        assertTrue(registered)
    }

    @Test
    fun listShowsStatusAndOpensAVenue() {
        var opened: OwnerVenue? = null
        compose.setContent {
            VirGoTheme {
                OwnerVenuesContent(
                    OwnerVenuesUiState(loading = false, venues = listOf(draft, published)),
                    {},
                    {},
                    { opened = it },
                )
            }
        }
        compose.onNodeWithText("Borrador").assertIsDisplayed()
        compose.onNodeWithText("Publicado").assertIsDisplayed()
        compose.onAllNodesWithText("Pausado").assertCountEquals(0)
        compose.onNodeWithText("Salón Las Palmas").performClick()
        assertEquals("v1", opened?.id)
    }

    @Test
    fun publishedOutcomeIsAnnounced() {
        compose.setContent {
            VirGoTheme {
                OwnerVenuesContent(
                    OwnerVenuesUiState(
                        loading = false,
                        venues = listOf(published),
                        outcome = VenueWizardOutcome.PUBLISHED,
                    ),
                    {},
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithText("Tu salón ya aparece en el catálogo.").assertIsDisplayed()
    }

    @Test
    fun pausedAndDeletedOutcomesNameTheVenue() {
        var outcome by mutableStateOf(VenueWizardOutcome.PAUSED)
        compose.setContent {
            VirGoTheme {
                OwnerVenuesContent(
                    OwnerVenuesUiState(
                        loading = false,
                        venues = listOf(draft),
                        outcome = outcome,
                        outcomeName = "Terraza",
                    ),
                    {},
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithText("Pausamos «Terraza». Ya no aparece en el catálogo.").assertIsDisplayed()
        outcome = VenueWizardOutcome.DELETED
        compose.onNodeWithText("Eliminamos «Terraza».").assertIsDisplayed()
    }

    @Test
    fun pausedVenueShowsItsOwnBadge() {
        val paused = OwnerVenue("v3", sampleVenueDraft(), VenueStatus.PAUSED)
        compose.setContent {
            VirGoTheme { OwnerVenuesContent(OwnerVenuesUiState(loading = false, venues = listOf(paused)), {}, {}, {}) }
        }
        compose.onNodeWithText("Pausado").assertIsDisplayed()
    }

    @Test
    fun stateSectionOffersPauseOnlyWhenPublished() {
        var published by mutableStateOf(true)
        compose.setContent {
            VirGoTheme { VenueStateSection("Terraza", published, VenueStateUiState(), VenueStateActions()) }
        }
        compose.onNodeWithText("Pausar salón").assertIsDisplayed()
        compose.onNodeWithText("Eliminar salón").assertIsDisplayed()
        published = false
        compose.onAllNodesWithText("Pausar salón").assertCountEquals(0)
        compose.onNodeWithText("Eliminar salón").assertIsDisplayed()
    }

    @Test
    fun deleteAsksBeforeConfirming() {
        var state by mutableStateOf(VenueStateUiState())
        var confirmed = 0
        compose.setContent {
            VirGoTheme {
                VenueStateSection(
                    "Terraza",
                    true,
                    state,
                    VenueStateActions(onAsk = { state = state.copy(asking = it) }, onConfirm = { confirmed++ }),
                )
            }
        }
        compose.onNodeWithText("Eliminar salón").performClick()
        compose.onNodeWithText("¿Eliminar «Terraza»?").assertIsDisplayed()
        compose.onNodeWithText("Volver").performClick()
        compose.onAllNodesWithText("¿Eliminar «Terraza»?").assertCountEquals(0)
        assertEquals(0, confirmed)
        compose.onNodeWithText("Pausar salón").performClick()
        compose.onNodeWithText("Sí, pausar").performClick()
        assertEquals(1, confirmed)
    }

    @Test
    fun refusalShowsTheServerReasonOrTheDefault() {
        var state by mutableStateOf(
            VenueStateUiState(error = VenueStateError.ACTIVE_BOOKINGS, refusal = "Tiene 2 reservaciones activas."),
        )
        compose.setContent { VirGoTheme { VenueStateSection("Terraza", false, state, VenueStateActions()) } }
        compose.onNodeWithText("Tiene 2 reservaciones activas.").assertIsDisplayed()
        state = VenueStateUiState(error = VenueStateError.ACTIVE_BOOKINGS)
        compose
            .onNodeWithText(
                "No puedes eliminar este salón porque tiene reservaciones próximas. " +
                    "Cancélalas desde tu calendario o espera a que pasen.",
            ).assertIsDisplayed()
        state = VenueStateUiState(error = VenueStateError.GONE)
        compose.onNodeWithText("Este salón ya no existe. Actualizamos tu lista.").assertIsDisplayed()
    }

    @Test
    fun eachScreenHasABigQuestionProgressAndFixedButtons() {
        val state = VenueWizardUiState(key = "k", step = VenueStep.TYPE)
        var next = 0
        compose.setContent { VirGoTheme { VenueWizardContent(state, VenueWizardActions(onNext = { next++ })) } }
        compose.onNodeWithText("¿Qué tipo de lugar es tu salón?").assertIsDisplayed()
        compose.onNodeWithText("Jardín").assertIsDisplayed()
        compose.onNodeWithContentDescription("Salir").assertIsDisplayed()
        compose.onNodeWithText("Siguiente").performClick()
        assertEquals(1, next)
        compose.onAllNodesWithText("Atrás").assertCountEquals(0)
    }

    @Test
    fun typeCardsToggleCategories() {
        var form = VenueForm()
        compose.setContent {
            VirGoTheme {
                VenueWizardContent(
                    VenueWizardUiState(key = "k", step = VenueStep.TYPE, form = form),
                    VenueWizardActions(onChange = { form = it(form) }),
                )
            }
        }
        compose.onNodeWithText("Terraza").performClick()
        assertEquals(listOf("Terraza"), form.categories)
    }

    @Test
    fun mapScreenShowsSearchMyLocationAndTheZone() {
        val moved = mutableListOf<GeoPoint>()
        var located = false
        compose.setContent {
            CompositionLocalProvider(
                LocalPinMap provides { _, _, onCenter, modifier ->
                    Box(modifier.clickable { onCenter(GeoPoint(20.6, -100.39)) })
                },
            ) {
                VirGoTheme {
                    VenueWizardContent(
                        VenueWizardUiState(
                            key = "k",
                            step = VenueStep.LOCATION,
                            form = VenueForm(address = "Blvd. Juriquilla 1200", zone = "Juriquilla"),
                            error = WizardError.NO_POINT,
                        ),
                        VenueWizardActions(),
                        VenuePlaceActions(onMapMoved = { moved += it }, onUseMyLocation = { located = true }),
                    )
                }
            }
        }
        compose.onNodeWithText("¿Dónde está tu salón?").assertIsDisplayed()
        compose.onNodeWithText("Blvd. Juriquilla 1200").assertIsDisplayed()
        compose.onAllNodesWithText("Juriquilla", substring = true).assertCountEquals(1)
        compose.onNodeWithText("Mueve el mapa hasta tu salón para continuar.").assertIsDisplayed()
        compose.onNodeWithText("Usar mi ubicación").performClick()
        compose.onNodeWithContentDescription("Mapa para ubicar el salón", substring = true).performClick()
        assertTrue(located)
        assertEquals(listOf(GeoPoint(20.6, -100.39)), moved)
    }

    @Test
    fun addressScreenNeverAsksTheOwnerForAZone() {
        var form = VenueForm(address = "Av. Luz 10", zone = "Juriquilla")
        compose.setContent {
            VirGoTheme {
                VenueWizardContent(
                    VenueWizardUiState(key = "k", step = VenueStep.ADDRESS, form = form),
                    VenueWizardActions(onChange = { form = it(form) }),
                )
            }
        }
        // `053` RF-12 y CA-04: la zona se asigna sola; el dueño no la ve ni la elige.
        compose.onNodeWithText("Av. Luz 10").assertIsDisplayed()
        compose.onAllNodesWithText("Zona", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Juriquilla").assertCountEquals(0)
    }

    @Test
    fun photosAreOfferedBeforeSaving() {
        var added = 0
        compose.setContent {
            VirGoTheme {
                VenueWizardContent(
                    VenueWizardUiState(key = "k", step = VenueStep.PHOTOS),
                    VenueWizardActions(),
                    photos = VenuePhotoActions(onAdd = { added++ }),
                )
            }
        }
        compose.onNodeWithText("Agrega fotos de tu salón").assertIsDisplayed()
        compose.onNodeWithText("Agregar foto").performScrollTo().performClick()
        assertEquals(1, added)
    }

    @Test
    fun fieldErrorsAreShownAndAnnouncedNextToTheirField() {
        val state =
            VenueWizardUiState(
                key = "k",
                step = VenueStep.TEXT,
                form = VenueForm(description = "corta"),
                fieldErrors = mapOf(VenueField.DESCRIPTION to mx.virgo.core.domain.FieldProblem.TOO_SHORT),
                error = WizardError.CHECK_FIELDS,
            )
        compose.setContent { VirGoTheme { VenueWizardContent(state, VenueWizardActions()) } }
        compose.onNodeWithText("Revisa los campos marcados.").assertIsDisplayed()
        compose.onNodeWithText("Escribe al menos 20 caracteres.").performScrollTo().assertIsDisplayed()
        compose
            .onNodeWithContentDescription("Descripción")
            .assert(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Error))
        compose.onNodeWithText("Atrás").assertIsDisplayed()
    }

    @Test
    fun counterAddsAndSubtracts() {
        var form = VenueForm(capacity = "100", minHours = "4")
        compose.setContent {
            VirGoTheme {
                VenueWizardContent(
                    VenueWizardUiState(key = "k", step = VenueStep.BASICS, form = form),
                    VenueWizardActions(onChange = { form = it(form) }),
                )
            }
        }
        compose.onNodeWithContentDescription("Más Personas").performClick()
        assertEquals("110", form.capacity)
        compose.onNodeWithContentDescription("Menos Horas mínimas").performClick()
        assertEquals("3", form.minHours)
    }

    @Test
    fun reviewShowsThePreviewAndOffersPublishAndDraft() {
        val actions = mutableListOf<String>()
        val state =
            VenueWizardUiState(key = "k", step = VenueStep.REVIEW, form = VenueForm.from(draft), venueId = "v1")
        compose.setContent {
            VirGoTheme {
                VenueWizardContent(
                    state,
                    VenueWizardActions(
                        onGoTo = { actions += "edit:$it" },
                        onPublish = { actions += "publish" },
                        onSaveDraft = { actions += "draft" },
                    ),
                )
            }
        }
        compose.onNodeWithText("Revisa tu salón").assertIsDisplayed()
        compose.onAllNodesWithText("$1500 MXN por hora", substring = true)[0].assertIsDisplayed()
        compose.onNodeWithText("Salón, Jardín").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Publicar").performClick()
        compose.onNodeWithText("Guardar borrador").performClick()
        compose.onNodeWithText("Precio").performScrollTo().performClick()
        assertEquals(listOf("publish", "draft", "edit:PRICE"), actions)
    }

    @Test
    fun editingShowsSectionsAndGuardarCambiosNotSiguienteOrPublicar() {
        val opened = mutableListOf<VenueSection>()
        val base =
            VenueWizardUiState(
                key = "k",
                mode = WizardMode.EDIT,
                form = VenueForm.from(published),
                published = true,
                changesSaved = true,
            )
        var state by mutableStateOf(base)
        compose.setContent {
            VirGoTheme { VenueWizardContent(state, VenueWizardActions(onOpenSection = { opened += it })) }
        }
        compose.onNodeWithText("Editar salón").assertIsDisplayed()
        compose.onNodeWithText("Cambios guardados").assertIsDisplayed()
        compose.onAllNodesWithText("Publicar").assertCountEquals(0)
        compose.onNodeWithText("Precio").performScrollTo().performClick()
        assertEquals(listOf(VenueSection.PRICE), opened)
        state = base.copy(section = VenueSection.PRICE, step = VenueStep.PRICE)
        compose.onNodeWithText("Guardar cambios").assertIsDisplayed()
        compose.onAllNodesWithText("Siguiente").assertCountEquals(0)
        compose.onAllNodesWithText("Publicar").assertCountEquals(0)
    }

    @Test
    fun aDraftBeingEditedCanBePublishedFromTheList() {
        var published = false
        compose.setContent {
            VirGoTheme {
                VenueWizardContent(
                    VenueWizardUiState(key = "k", mode = WizardMode.EDIT, form = VenueForm.from(draft)),
                    VenueWizardActions(onPublish = { published = true }),
                )
            }
        }
        compose.onNodeWithText("Publicar").performScrollTo().performClick()
        assertTrue(published)
    }
}
