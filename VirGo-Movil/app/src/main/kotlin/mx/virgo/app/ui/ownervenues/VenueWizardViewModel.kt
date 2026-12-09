package mx.virgo.app.ui.ownervenues

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.ui.media.uploadMessage
import mx.virgo.app.ui.place.AddressSearcher
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.AddressSuggestion
import mx.virgo.core.domain.FieldProblem
import mx.virgo.core.domain.GeoPoint
import mx.virgo.core.domain.ImageUpload
import mx.virgo.core.domain.OwnerVenue
import mx.virgo.core.domain.PublishVenueUseCase
import mx.virgo.core.domain.SaveVenueDraftUseCase
import mx.virgo.core.domain.VenueDraftValidator
import mx.virgo.core.domain.VenueField
import mx.virgo.core.domain.VenueMediaRepository
import mx.virgo.core.domain.VenueStatus
import mx.virgo.core.domain.VenueStep
import mx.virgo.core.domain.zoneFor
import javax.inject.Inject
import kotlin.math.abs

private const val STATE_KEY = "venue_wizard"
private val stateJson = Json { ignoreUnknownKeys = true }

/** Menos de ~1 m: el mapa reporta el mismo punto que ya tenemos. */
private const val SAME_POINT = 0.00001

// `052`: alta de 9 pantallas, edición por secciones, mapa y fotos comparten un solo guardado.
@Suppress("TooManyFunctions")
@HiltViewModel
class VenueWizardViewModel
    @Inject
    constructor(
        private val savedState: SavedStateHandle,
        private val saveDraft: SaveVenueDraftUseCase,
        private val publishVenue: PublishVenueUseCase,
        private val session: SessionRepository,
        private val media: VenueMediaRepository,
        private val place: VenuePlaceServices,
    ) : ViewModel() {
        /** `052` RF-03: sugerencias del buscador que flota sobre el mapa. */
        val addressSearch = AddressSearcher(viewModelScope, place.lookup)

        private val mutableState =
            MutableStateFlow(
                savedState.get<String>(STATE_KEY)?.let {
                    runCatching { stateJson.decodeFromString<VenueWizardUiState>(it) }.getOrNull()
                } ?: VenueWizardUiState(),
            )
        val state: StateFlow<VenueWizardUiState> = mutableState.asStateFlow()
        private var reverseJob: Job? = null

        /** Abre un alta nueva o la edición de un salón; no reinicia si ya está abierto (rotación). */
        fun start(
            key: String,
            venue: OwnerVenue?,
        ) {
            if (mutableState.value.key == key) return
            // `053` RF-12: el dueño ya no ve la zona; un salón con punto y sin zona la recibe aquí.
            val loaded = venue?.let(VenueForm::from) ?: VenueForm()
            val form = loaded.point?.takeIf { loaded.zone == null }?.let { loaded.copy(zone = zoneFor(it)) } ?: loaded
            emit(
                VenueWizardUiState(
                    key = key,
                    mode = if (venue == null) WizardMode.CREATE else WizardMode.EDIT,
                    form = form,
                    savedForm = form,
                    venueId = venue?.id,
                    servicesTouched = venue == null,
                    photos = venue?.photos.orEmpty(),
                    savedPhotos = venue?.photos.orEmpty(),
                    published = venue?.status == VenueStatus.PUBLISHED,
                    savedLatitude = venue?.location?.latitude,
                    savedLongitude = venue?.location?.longitude,
                ),
            )
        }

        fun update(change: (VenueForm) -> VenueForm) {
            val current = mutableState.value
            val form = change(current.form)
            emit(
                current.copy(
                    form = form,
                    servicesTouched = current.servicesTouched || form.services != current.form.services,
                    fieldErrors = current.fieldErrors.filterKeys { it !in changedFields(current.form, form) },
                    error = null,
                ),
            )
        }

        /** `052` RF-03: el mapa se detuvo; toma el punto y busca su dirección y zona. */
        fun onMapMoved(point: GeoPoint) {
            val known = mutableState.value.form.point
            if (known != null &&
                abs(known.latitude - point.latitude) < SAME_POINT &&
                abs(known.longitude - point.longitude) < SAME_POINT
            ) {
                return
            }
            update { it.copy(latitude = point.latitude, longitude = point.longitude, zone = zoneFor(point)) }
            reverseJob?.cancel()
            reverseJob =
                viewModelScope.launch {
                    delay(REVERSE_DELAY_MILLIS)
                    val found = place.lookup.reverse(point) ?: return@launch
                    update {
                        it.copy(
                            address = found.line.take(VenueDraftValidator.ADDRESS_MAX),
                            zone = zoneFor(point, found.areas),
                        )
                    }
                }
        }

        /** `052` RF-03: búsqueda opcional sobre el mapa. */
        fun onSearchTyped(query: String) = addressSearch.onQuery(query)

        /** Mueve el mapa a la sugerencia y toma su dirección. */
        fun pickAddress(suggestion: AddressSuggestion) {
            addressSearch.clear()
            reverseJob?.cancel()
            val point = suggestion.point
            update {
                it.copy(
                    address = suggestion.line.take(VenueDraftValidator.ADDRESS_MAX),
                    latitude = point.latitude,
                    longitude = point.longitude,
                    zone = zoneFor(point, suggestion.areas),
                )
            }
            focus(point)
        }

        /** Se llama después de pedir el permiso; sin ubicación lo explica. */
        fun useMyLocation() {
            if (mutableState.value.locating) return
            emit(mutableState.value.copy(locating = true, error = null))
            viewModelScope.launch {
                val here = place.location.current()
                emit(mutableState.value.copy(locating = false))
                if (here == null) {
                    emit(mutableState.value.copy(error = WizardError.NO_LOCATION))
                } else {
                    val point = GeoPoint(here.latitude, here.longitude)
                    onMapMoved(point)
                    focus(point)
                }
            }
        }

        private fun focus(point: GeoPoint) {
            val current = mutableState.value
            emit(
                current.copy(
                    focusLatitude = point.latitude,
                    focusLongitude = point.longitude,
                    focusVersion = current.focusVersion + 1,
                ),
            )
        }

        /** `052` RF-05: sube la foto aunque el salón no exista; se liga al guardar. */
        fun addPhoto(image: ImageUpload) {
            val current = mutableState.value
            when {
                current.uploading -> Unit
                current.photos.size >= ImageUpload.MAX_PHOTOS ->
                    emit(current.copy(photoProblem = MediaProblem.TOO_MANY, photoMessage = null))
                !image.isAccepted -> emit(current.copy(photoProblem = MediaProblem.BAD_IMAGE, photoMessage = null))
                else -> upload(image)
            }
        }

        private fun upload(image: ImageUpload) {
            emit(mutableState.value.copy(uploading = true, photoProblem = null, photoMessage = null))
            viewModelScope.launch {
                when (val uploaded = media.upload(image)) {
                    is AppResult.Success ->
                        emit(
                            mutableState.value.copy(
                                uploading = false,
                                photos = mutableState.value.photos + uploaded.value,
                            ),
                        )
                    is AppResult.Failure ->
                        emit(
                            mutableState.value.copy(
                                uploading = false,
                                photoProblem = photoProblem(uploaded.error),
                                photoMessage = uploadMessage(uploaded.error),
                            ),
                        )
                }
            }
        }

        fun removePhoto(url: String) = emit(mutableState.value.let { it.copy(photos = it.photos - url) })

        /** La primera foto es la portada del catálogo. */
        fun makeCover(url: String) = emit(mutableState.value.let { it.copy(photos = listOf(url) + (it.photos - url)) })

        /** «Editar» del resumen; no valida porque no guarda. */
        fun goTo(step: VenueStep) = emit(mutableState.value.copy(step = step, error = null))

        /** `052` RF-11: abre una sección de «Editar salón». */
        fun openSection(section: VenueSection) =
            emit(
                mutableState.value.copy(
                    section = section,
                    step = section.steps.first(),
                    changesSaved = false,
                    error = null,
                    fieldErrors = emptyMap(),
                ),
            )

        /** «Atrás»: pantalla anterior; en la primera de una sección la cierra sin guardar. */
        fun back() {
            val current = mutableState.value
            val index = current.steps.indexOf(current.step)
            when {
                index > 0 -> goTo(current.steps[index - 1])
                current.mode == WizardMode.EDIT ->
                    emit(
                        current.copy(
                            section = null,
                            form = current.savedForm,
                            photos = current.savedPhotos,
                            fieldErrors = emptyMap(),
                            error = null,
                        ),
                    )
                else -> Unit
            }
        }

        /** Botón principal: valida la pantalla y avanza; al final de «Precio» o de una sección guarda. */
        fun next() {
            val current = mutableState.value
            if (!passes(listOf(current.step))) return
            val index = current.steps.indexOf(current.step)
            when {
                current.mode == WizardMode.EDIT && current.isLastStep -> saveSection()
                current.step == VenueStep.PRICE -> persist { emit(mutableState.value.copy(step = VenueStep.REVIEW)) }
                current.step == VenueStep.REVIEW -> Unit
                else -> emit(current.copy(step = current.steps[index + 1], fieldErrors = emptyMap()))
            }
        }

        private fun saveSection() {
            val steps =
                mutableState.value.section
                    ?.steps
                    .orEmpty()
            if (!passes(steps)) return
            persist {
                val saved = mutableState.value
                emit(
                    saved.copy(
                        busy = false,
                        section = null,
                        savedForm = saved.form,
                        changesSaved = true,
                        edited = true,
                    ),
                )
            }
        }

        fun saveAsDraft() {
            if (passes(VenueStep.entries)) {
                persist { emit(mutableState.value.copy(busy = false, outcome = VenueWizardOutcome.SAVED)) }
            }
        }

        fun publish() {
            if (!passes(VenueStep.entries)) return
            persist { id ->
                when (val result = publishVenue(id)) {
                    is AppResult.Success ->
                        emit(mutableState.value.copy(busy = false, outcome = VenueWizardOutcome.PUBLISHED))
                    is AppResult.Failure -> fail(result.error)
                }
            }
        }

        /** Guarda datos, punto y fotos; continúa con el `id` ya conservado en el estado. */
        private fun persist(then: suspend (String) -> Unit) {
            val current = mutableState.value
            if (current.busy) return
            emit(current.copy(busy = true, error = null, fieldErrors = emptyMap()))
            viewModelScope.launch {
                when (val saved = saveDraft(current.venueId, current.form.toDraft(), current.servicesTouched)) {
                    is AppResult.Success -> {
                        val id = saved.value.id
                        emit(mutableState.value.copy(venueId = id, servicesTouched = false))
                        if (!savePoint(id) || !savePhotos(id)) return@launch
                        then(id)
                        if (mutableState.value.busy) emit(mutableState.value.copy(busy = false))
                    }
                    is AppResult.Failure -> fail(saved.error)
                }
            }
        }

        /** `051`: manda el punto del mapa si cambió; `false` si el servidor lo rechazó. */
        private suspend fun savePoint(venueId: String): Boolean {
            val current = mutableState.value
            val point = current.form.point
            val unchanged = point?.latitude == current.savedLatitude && point?.longitude == current.savedLongitude
            if (point == null || unchanged) return true
            return ok(media.setLocation(venueId, point)) {
                it.copy(savedLatitude = point.latitude, savedLongitude = point.longitude)
            }
        }

        /** `052` RF-05: liga al salón las fotos subidas si la lista cambió. */
        private suspend fun savePhotos(venueId: String): Boolean {
            val photos = mutableState.value.photos
            if (photos == mutableState.value.savedPhotos) return true
            return ok(media.setPhotos(venueId, photos)) { it.copy(savedPhotos = photos) }
        }

        private suspend fun ok(
            result: AppResult<OwnerVenue>,
            onSuccess: (VenueWizardUiState) -> VenueWizardUiState,
        ): Boolean =
            when (result) {
                is AppResult.Success -> {
                    emit(onSuccess(mutableState.value))
                    true
                }
                is AppResult.Failure -> {
                    fail(result.error)
                    false
                }
            }

        private suspend fun fail(error: AppError) {
            val current = mutableState.value.copy(busy = false)
            when (error) {
                AppError.Unauthorized -> {
                    emit(current)
                    session.invalidate(SessionEndReason.REVOKED)
                }
                is AppError.Validation -> {
                    val fields = serverFields(error.fields)
                    val step = fields.keys.firstOrNull()?.let(VenueDraftValidator::stepOf) ?: current.step
                    val section = if (current.mode == WizardMode.EDIT) VenueSection.of(step) else null
                    emit(
                        current.copy(
                            fieldErrors = fields,
                            step = step,
                            section = section,
                            error = WizardError.CHECK_FIELDS,
                        ),
                    )
                }
                AppError.Network, AppError.Timeout -> emit(current.copy(error = WizardError.NETWORK))
                AppError.Forbidden -> emit(current.copy(error = WizardError.FORBIDDEN))
                AppError.NotFound -> emit(current.copy(error = WizardError.NOT_FOUND))
                else -> emit(current.copy(error = WizardError.SERVER))
            }
        }

        /** Valida las pantallas; si fallan, muestra los errores y devuelve `false`. */
        private fun passes(steps: List<VenueStep>): Boolean {
            val current = mutableState.value
            val rejected =
                if (VenueStep.LOCATION in steps && current.form.point == null) {
                    current.copy(step = VenueStep.LOCATION, error = WizardError.NO_POINT)
                } else {
                    rejectInvalid(current, steps)
                }
            rejected?.let(::emit)
            return rejected == null
        }

        private fun emit(state: VenueWizardUiState) {
            mutableState.value = state
            savedState[STATE_KEY] = stateJson.encodeToString(VenueWizardUiState.serializer(), state)
        }

        private companion object {
            const val REVERSE_DELAY_MILLIS = 400L
        }
    }

private fun photoProblem(error: AppError): MediaProblem =
    when (error) {
        AppError.Network, AppError.Timeout -> MediaProblem.NETWORK
        is AppError.Validation -> MediaProblem.BAD_IMAGE
        else -> MediaProblem.SERVER
    }

private val SERVER_FIELDS =
    mapOf(
        "name" to VenueField.NAME,
        "shortName" to VenueField.SHORT_NAME,
        "description" to VenueField.DESCRIPTION,
        "address" to VenueField.ADDRESS,
        "zone" to VenueField.ZONE,
        "capacity" to VenueField.CAPACITY,
        "price" to VenueField.PRICE_BASE,
        "price.base" to VenueField.PRICE_BASE,
        "price.unit" to VenueField.PRICE_UNIT,
        "price.minHours" to VenueField.MIN_HOURS,
        "categories" to VenueField.CATEGORIES,
        "amenities" to VenueField.AMENITIES,
    )

/** Claves de `ValidationProblem` del servidor → campos del asistente (022 RF-07). */
internal fun serverFields(fields: Map<String, List<String>>): Map<VenueField, FieldProblem> =
    fields.keys
        .mapNotNull { key ->
            SERVER_FIELDS[key] ?: VenueField.SERVICES.takeIf { key.startsWith("services") }
        }.associateWith { FieldProblem.INVALID }

private fun changedFields(
    before: VenueForm,
    after: VenueForm,
): Set<VenueField> =
    buildSet {
        if (before.name != after.name) add(VenueField.NAME)
        if (before.shortName != after.shortName) add(VenueField.SHORT_NAME)
        if (before.description != after.description) add(VenueField.DESCRIPTION)
        if (before.address != after.address) add(VenueField.ADDRESS)
        if (before.zone != after.zone) add(VenueField.ZONE)
        if (before.capacity != after.capacity) add(VenueField.CAPACITY)
        if (before.price != after.price) add(VenueField.PRICE_BASE)
        if (before.unit != after.unit) add(VenueField.PRICE_UNIT)
        if (before.minHours != after.minHours) add(VenueField.MIN_HOURS)
        if (before.categories != after.categories) add(VenueField.CATEGORIES)
        if (before.amenities != after.amenities) add(VenueField.AMENITIES)
        if (before.services != after.services) add(VenueField.SERVICES)
    }
