package mx.virgo.core.domain

import javax.inject.Inject

/** `056`: etiqueta que el modelo del teléfono le pone a una foto, con su confianza (0 a 1). */
data class ImageLabel(
    val text: String,
    val confidence: Float,
)

/**
 * `056`: etiqueta una imagen **en el teléfono** (ML Kit, modelo base incluido en la app). La foto no se
 * envía a ningún servicio para esto. Devuelve `null` si el etiquetado no está disponible o falla.
 */
interface ImageContentChecker {
    suspend fun labels(bytes: ByteArray): List<ImageLabel>?
}

/** Resultado de revisar una foto antes de subirla. */
sealed interface PhotoCheck {
    /** Parece de un salón o evento, o no se pudo revisar: se sube sin preguntar. */
    data object Allowed : PhotoCheck

    /** Ninguna etiqueta segura se relaciona con salones o eventos: se pregunta si se sube de todos modos. */
    data class Unrelated(
        val labels: List<String>,
    ) : PhotoCheck
}

/**
 * `056`: decide con las etiquetas del modelo base. Solo usa etiquetas que existen en ese modelo
 * (https://developers.google.com/ml-kit/vision/image-labeling/label-map). No bloquea: el modelo base no
 * tiene etiquetas de contenido explícito, así que no puede detectarlo; solo avisa si la foto no parece
 * de un salón o evento.
 */
object PhotoContentPolicy {
    /** Confianza mínima para contar una etiqueta como relacionada. */
    const val RELATED_MIN_CONFIDENCE = 0.6f

    /** Etiquetas del modelo base que aparecen en fotos de salones, jardines, eventos y su comida. */
    val related: Set<String> =
        setOf(
            // Lugares y espacios
            "Room",
            "Building",
            "Ballroom",
            "Palace",
            "Castle",
            "Barn",
            "Ranch",
            "Farm",
            "Garden",
            "Park",
            "Field",
            "Prairie",
            "Beach",
            "Lake",
            "Waterfall",
            "Pool",
            "Roof",
            "Wall",
            "Stairs",
            "Handrail",
            "Tile",
            "Countertop",
            "Kitchen",
            "Bar",
            "Nightclub",
            "Tower",
            "Skyline",
            "Sky",
            "Sunset",
            "Infrastructure",
            "Bathroom",
            "Bedroom",
            // Mobiliario y decoración
            "Chair",
            "Couch",
            "Loveseat",
            "Bench",
            "Armrest",
            "Cushion",
            "Pillow",
            "Curtain",
            "Tablecloth",
            "Placemat",
            "Doily",
            "Centrepiece",
            "Lampshade",
            "Shelf",
            "Cabinetry",
            "Drawer",
            "Textile",
            "Wreath",
            "Balloon",
            "Neon",
            "Glitter",
            "Flowerpot",
            "Flower",
            "Petal",
            "Plant",
            "Flora",
            "Twig",
            "Branch",
            // Eventos y personas en eventos
            "Event",
            "Party",
            "Fun",
            "Leisure",
            "Marriage",
            "Bride",
            "Groom",
            "Veil",
            "Gown",
            "Tuxedo",
            "Dress",
            "Prom",
            "Graduation",
            "Christmas",
            "Thanksgiving",
            "Hanukkah",
            "Carnival",
            "Circus",
            "Concert",
            "Musical",
            "Musical instrument",
            "Musician",
            "Singer",
            "Deejay",
            "Piano",
            "Dance",
            "Crowd",
            "Community",
            "Fireworks",
            "Sparkler",
            "Bonfire",
            // Comida y mesa
            "Food",
            "Cuisine",
            "Meal",
            "Lunch",
            "Supper",
            "Cake",
            "Icing",
            "Cookie",
            "Pasteles",
            "Pie",
            "Bread",
            "Fruit",
            "Vegetable",
            "Tableware",
            "Cutlery",
            "Cup",
            "Saucer",
            "Porcelain",
            "Cookware and bakeware",
            "Wine",
            "Alcohol",
            "Juice",
            "Coffee",
        )

    fun decide(labels: List<ImageLabel>?): PhotoCheck {
        if (labels == null) return PhotoCheck.Allowed
        val confident = labels.filter { it.confidence >= RELATED_MIN_CONFIDENCE }
        return if (confident.any { it.text in related }) {
            PhotoCheck.Allowed
        } else {
            PhotoCheck.Unrelated(labels.sortedByDescending { it.confidence }.take(MAX_SHOWN).map { it.text })
        }
    }

    private const val MAX_SHOWN = 3
}

/** `056`: revisa una foto antes de subirla. */
class CheckPhotoUseCase
    @Inject
    constructor(
        private val checker: ImageContentChecker,
    ) {
        suspend operator fun invoke(bytes: ByteArray): PhotoCheck = PhotoContentPolicy.decide(checker.labels(bytes))
    }
