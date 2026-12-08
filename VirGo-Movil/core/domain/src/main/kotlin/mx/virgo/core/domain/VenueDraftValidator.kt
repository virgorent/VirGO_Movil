package mx.virgo.core.domain

import java.math.BigDecimal

enum class VenueField {
    NAME,
    SHORT_NAME,
    DESCRIPTION,
    ADDRESS,
    ZONE,
    CAPACITY,
    PRICE_BASE,
    PRICE_UNIT,
    MIN_HOURS,
    CATEGORIES,
    AMENITIES,
    SERVICES,
}

enum class FieldProblem {
    REQUIRED,
    TOO_SHORT,
    TOO_LONG,
    INVALID,
}

/** `052`: una pregunta por pantalla, como el alta de Airbnb. */
enum class VenueStep {
    TYPE,
    LOCATION,
    ADDRESS,
    PHOTOS,
    BASICS,
    AMENITIES,
    TEXT,
    PRICE,
    REVIEW,
}

/** Reglas de 022 RF-02/RF-03, iguales a las del servidor salvo precio > 0. */
object VenueDraftValidator {
    const val NAME_MAX = 100
    const val SHORT_NAME_MAX = 20
    const val DESCRIPTION_MIN = 20
    const val DESCRIPTION_MAX = 2000
    const val ADDRESS_MAX = 200
    const val SERVICE_MAX = 100

    /** Errores de los campos que se capturan en [step]; en `REVIEW`, de todos. */
    fun validate(
        draft: VenueDraft,
        step: VenueStep,
    ): Map<VenueField, FieldProblem> {
        val all = all(draft)
        return if (step == VenueStep.REVIEW) all else all.filterKeys { stepOf(it) == step }
    }

    /** Pantalla del alta donde se captura el campo. */
    fun stepOf(field: VenueField): VenueStep =
        when (field) {
            VenueField.CATEGORIES -> VenueStep.TYPE
            VenueField.ADDRESS, VenueField.ZONE -> VenueStep.ADDRESS
            VenueField.CAPACITY, VenueField.MIN_HOURS -> VenueStep.BASICS
            VenueField.AMENITIES, VenueField.SERVICES -> VenueStep.AMENITIES
            VenueField.NAME, VenueField.SHORT_NAME, VenueField.DESCRIPTION -> VenueStep.TEXT
            VenueField.PRICE_BASE, VenueField.PRICE_UNIT -> VenueStep.PRICE
        }

    private fun all(draft: VenueDraft): Map<VenueField, FieldProblem> =
        buildMap {
            text(VenueField.NAME, draft.name, 1, NAME_MAX)
            text(VenueField.SHORT_NAME, draft.shortName, 1, SHORT_NAME_MAX)
            text(VenueField.DESCRIPTION, draft.description, DESCRIPTION_MIN, DESCRIPTION_MAX)
            text(VenueField.ADDRESS, draft.address, 1, ADDRESS_MAX)
            when (draft.zone) {
                null -> put(VenueField.ZONE, FieldProblem.REQUIRED)
                !in VenueCatalogs.zones -> put(VenueField.ZONE, FieldProblem.INVALID)
            }
            val price = draft.priceBase ?: BigDecimal.ZERO
            if ((draft.capacity ?: 0) < 1) put(VenueField.CAPACITY, FieldProblem.INVALID)
            if (price <= BigDecimal.ZERO) put(VenueField.PRICE_BASE, FieldProblem.INVALID)
            if ((draft.minHours ?: 0) < 1) put(VenueField.MIN_HOURS, FieldProblem.INVALID)
            categories(draft.categories)
            if (!VenueCatalogs.amenities.containsAll(draft.amenities)) {
                put(VenueField.AMENITIES, FieldProblem.INVALID)
            }
            if (draft.services.any { it.isBlank() || it.trim().length > SERVICE_MAX }) {
                put(VenueField.SERVICES, FieldProblem.TOO_LONG)
            }
        }

    /** `052` RF-02: al menos un tipo de lugar, siempre del catálogo. */
    private fun MutableMap<VenueField, FieldProblem>.categories(categories: Set<String>) {
        when {
            categories.isEmpty() -> put(VenueField.CATEGORIES, FieldProblem.REQUIRED)
            !VenueCatalogs.categories.containsAll(categories) -> put(VenueField.CATEGORIES, FieldProblem.INVALID)
        }
    }

    private fun MutableMap<VenueField, FieldProblem>.text(
        field: VenueField,
        value: String,
        min: Int,
        max: Int,
    ) {
        val length = value.trim().length
        when {
            length == 0 -> put(field, FieldProblem.REQUIRED)
            length < min -> put(field, FieldProblem.TOO_SHORT)
            length > max -> put(field, FieldProblem.TOO_LONG)
        }
    }
}
