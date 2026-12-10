package mx.virgo.app.ui.ownervenues

import kotlinx.serialization.Serializable
import mx.virgo.app.location.LocationProvider
import mx.virgo.core.domain.AddressLookup
import mx.virgo.core.domain.FieldProblem
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.VenueDraftValidator
import mx.virgo.core.domain.VenueField
import mx.virgo.core.domain.VenueStep
import mx.virgo.core.domain.geoPointOrNull
import javax.inject.Inject

/** `052`: alta de un salón nuevo o edición por secciones de uno existente. */
enum class WizardMode {
    CREATE,
    EDIT,
}

/** `052` RF-11: secciones de «Editar salón»; cada una abre sus pantallas del alta. */
enum class VenueSection(
    val steps: List<VenueStep>,
) {
    PHOTOS(listOf(VenueStep.PHOTOS)),
    LOCATION(listOf(VenueStep.LOCATION, VenueStep.ADDRESS)),
    TYPE(listOf(VenueStep.TYPE)),
    BASICS(listOf(VenueStep.BASICS)),
    AMENITIES(listOf(VenueStep.AMENITIES)),
    TEXT(listOf(VenueStep.TEXT)),
    PRICE(listOf(VenueStep.PRICE)),
    ;

    companion object {
        fun of(step: VenueStep): VenueSection = entries.firstOrNull { step in it.steps } ?: TEXT
    }
}

/**
 * `key` identifica el registro abierto; `venueId` existe desde el primer guardado y evita crear dos
 * salones (022 RF-05). `servicesTouched` es falso al retomar, porque `mine` no devuelve servicios.
 * Las fotos se suben antes de guardar el salón y se ligan al guardarlo (`052` RF-05).
 */
@Serializable
data class VenueWizardUiState(
    val key: String? = null,
    val mode: WizardMode = WizardMode.CREATE,
    val step: VenueStep = VenueStep.TYPE,
    /** Solo en edición: sección abierta; `null` es la lista de secciones. */
    val section: VenueSection? = null,
    val form: VenueForm = VenueForm(),
    /** Solo en edición: lo guardado, para descartar una sección sin guardar. */
    val savedForm: VenueForm = VenueForm(),
    val venueId: String? = null,
    val servicesTouched: Boolean = true,
    val photos: List<String> = emptyList(),
    val savedPhotos: List<String> = emptyList(),
    val uploading: Boolean = false,
    val photoProblem: MediaProblem? = null,
    /** `061`: mensaje del servidor al rechazar la foto (moderación); tiene prioridad sobre el texto genérico. */
    val photoMessage: String? = null,
    val fieldErrors: Map<VenueField, FieldProblem> = emptyMap(),
    val busy: Boolean = false,
    val locating: Boolean = false,
    val error: WizardError? = null,
    val outcome: VenueWizardOutcome? = null,
    val published: Boolean = false,
    /** Edición: aviso «Cambios guardados» y si hubo algún guardado. */
    val changesSaved: Boolean = false,
    val edited: Boolean = false,
    /** `051`: último punto ya guardado en el servidor, para no repetir el `PATCH`. */
    val savedLatitude: Double? = null,
    val savedLongitude: Double? = null,
    /** `052` RF-03: punto al que se mueve el mapa tras una sugerencia o «Usar mi ubicación». */
    val focusLatitude: Double? = null,
    val focusLongitude: Double? = null,
    val focusVersion: Int = 0,
) {
    val mapFocus: GeoPoint? get() = geoPointOrNull(focusLatitude, focusLongitude)

    /** Pantallas que recorre el botón principal: todo el alta o las de la sección abierta. */
    val steps: List<VenueStep>
        get() = if (mode == WizardMode.EDIT) section?.steps.orEmpty() else VenueStep.entries

    val isLastStep: Boolean get() = steps.lastOrNull() == step
}

/** Callbacks del asistente, agrupados para que el contenido se pruebe sin `ViewModel`. */
data class VenueWizardActions(
    val onChange: ((VenueForm) -> VenueForm) -> Unit = {},
    val onGoTo: (VenueStep) -> Unit = {},
    val onNext: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onSaveDraft: () -> Unit = {},
    val onPublish: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onOpenSection: (VenueSection) -> Unit = {},
)

/** Errores generales del asistente; los de campo van en `fieldErrors`. */
enum class WizardError {
    CHECK_FIELDS,
    NO_POINT,
    NO_LOCATION,
    NETWORK,
    FORBIDDEN,
    NOT_FOUND,
    SERVER,
}

/** `052`: buscador de direcciones y ubicación del teléfono que usa el mapa del alta. */
class VenuePlaceServices
    @Inject
    constructor(
        val lookup: AddressLookup,
        val location: LocationProvider,
    )

/** Estado con los errores de [steps], o `null` si son válidos. Lleva a la primera pantalla con error. */
internal fun rejectInvalid(
    state: VenueWizardUiState,
    steps: List<VenueStep>,
): VenueWizardUiState? {
    val draft = state.form.toDraft()
    val errors = steps.flatMap { VenueDraftValidator.validate(draft, it).entries }.associate { it.key to it.value }
    if (errors.isEmpty()) return null
    val target = VenueDraftValidator.stepOf(errors.keys.first())
    val section = if (state.mode == WizardMode.EDIT) VenueSection.of(target) else state.section
    return state.copy(fieldErrors = errors, step = target, section = section, error = WizardError.CHECK_FIELDS)
}

/** Avisos de las fotos (`048`, `052` RF-05/RF-14). */
enum class MediaProblem {
    BAD_IMAGE,
    TOO_MANY,
    NETWORK,
    SERVER,
}
