package com.example.data.dictionary

import com.example.data.model.TranslateLang
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class TranslationResult(
    val sourceText: String,
    val translatedText: String,
    val sourceLang: TranslateLang,
    val targetLang: TranslateLang,
    val isFromOfflineGlossary: Boolean = false,
    val modelNeedsDownload: Boolean = false,
    val statusMessage: String = ""
)

/**
 * Offline-first translator combining:
 * 1) Real on-device ML Kit Translation models (zero cloud calls once downloaded locally)
 * 2) Instant built-in literary glossary fallback so single words translate immediately offline
 */
object OfflineTranslator {

    private fun TranslateLang.toMlKit(): String = when (this) {
        TranslateLang.EN -> TranslateLanguage.ENGLISH
        TranslateLang.ES -> TranslateLanguage.SPANISH
        TranslateLang.FR -> TranslateLanguage.FRENCH
        TranslateLang.IT -> TranslateLanguage.ITALIAN
        TranslateLang.DE -> TranslateLanguage.GERMAN
        TranslateLang.PT -> TranslateLanguage.PORTUGUESE
    }

    private val esToOthers: Map<String, Map<TranslateLang, String>> = mapOf(
        "hidalgo" to mapOf(TranslateLang.EN to "nobleman", TranslateLang.FR to "noble", TranslateLang.IT to "nobile", TranslateLang.DE to "Edelmann", TranslateLang.PT to "fidalgo"),
        "libro" to mapOf(TranslateLang.EN to "book", TranslateLang.FR to "livre", TranslateLang.IT to "libro", TranslateLang.DE to "Buch", TranslateLang.PT to "livro"),
        "lectura" to mapOf(TranslateLang.EN to "reading", TranslateLang.FR to "lecture", TranslateLang.IT to "lettura", TranslateLang.DE to "Lesen", TranslateLang.PT to "leitura"),
        "noche" to mapOf(TranslateLang.EN to "night", TranslateLang.FR to "nuit", TranslateLang.IT to "notte", TranslateLang.DE to "Nacht", TranslateLang.PT to "noite"),
        "luz" to mapOf(TranslateLang.EN to "light", TranslateLang.FR to "lumière", TranslateLang.IT to "luce", TranslateLang.DE to "Licht", TranslateLang.PT to "luz"),
        "sombra" to mapOf(TranslateLang.EN to "shadow", TranslateLang.FR to "ombre", TranslateLang.IT to "ombra", TranslateLang.DE to "Schatten", TranslateLang.PT to "sombra"),
        "tiempo" to mapOf(TranslateLang.EN to "time", TranslateLang.FR to "temps", TranslateLang.IT to "tempo", TranslateLang.DE to "Zeit", TranslateLang.PT to "tempo"),
        "estrella" to mapOf(TranslateLang.EN to "star", TranslateLang.FR to "étoile", TranslateLang.IT to "stella", TranslateLang.DE to "Stern", TranslateLang.PT to "estrela"),
        "cosmos" to mapOf(TranslateLang.EN to "cosmos", TranslateLang.FR to "cosmos", TranslateLang.IT to "cosmo", TranslateLang.DE to "Kosmos", TranslateLang.PT to "cosmos"),
        "esperanza" to mapOf(TranslateLang.EN to "hope", TranslateLang.FR to "espoir", TranslateLang.IT to "speranza", TranslateLang.DE to "Hoffnung", TranslateLang.PT to "esperança"),
        "libertad" to mapOf(TranslateLang.EN to "freedom", TranslateLang.FR to "liberté", TranslateLang.IT to "libertà", TranslateLang.DE to "Freiheit", TranslateLang.PT to "liberdade"),
        "silencio" to mapOf(TranslateLang.EN to "silence", TranslateLang.FR to "silence", TranslateLang.IT to "silenzio", TranslateLang.DE to "Stille", TranslateLang.PT to "silêncio"),
        "memoria" to mapOf(TranslateLang.EN to "memory", TranslateLang.FR to "mémoire", TranslateLang.IT to "memoria", TranslateLang.DE to "Erinnerung", TranslateLang.PT to "memória"),
        "viaje" to mapOf(TranslateLang.EN to "journey", TranslateLang.FR to "voyage", TranslateLang.IT to "viaggio", TranslateLang.DE to "Reise", TranslateLang.PT to "viagem"),
        "camino" to mapOf(TranslateLang.EN to "path / road", TranslateLang.FR to "chemin", TranslateLang.IT to "cammino", TranslateLang.DE to "Weg", TranslateLang.PT to "caminho"),
        "alma" to mapOf(TranslateLang.EN to "soul", TranslateLang.FR to "âme", TranslateLang.IT to "anima", TranslateLang.DE to "Seele", TranslateLang.PT to "alma"),
        "molino" to mapOf(TranslateLang.EN to "windmill", TranslateLang.FR to "moulin", TranslateLang.IT to "mulino", TranslateLang.DE to "Mühle", TranslateLang.PT to "moinho"),
        "gigante" to mapOf(TranslateLang.EN to "giant", TranslateLang.FR to "géant", TranslateLang.IT to "gigante", TranslateLang.DE to "Riese", TranslateLang.PT to "gigante"),
        "escudero" to mapOf(TranslateLang.EN to "squire", TranslateLang.FR to "écuyer", TranslateLang.IT to "scudiero", TranslateLang.DE to "Knappe", TranslateLang.PT to "escudeiro"),
        "golondrina" to mapOf(TranslateLang.EN to "swallow", TranslateLang.FR to "hirondelle", TranslateLang.IT to "rondine", TranslateLang.DE to "Schwalbe", TranslateLang.PT to "andorinha"),
        "rocio" to mapOf(TranslateLang.EN to "dew", TranslateLang.FR to "rosée", TranslateLang.IT to "rugiada", TranslateLang.DE to "Tau", TranslateLang.PT to "orvalho"),
        "dorado" to mapOf(TranslateLang.EN to "golden", TranslateLang.FR to "doré", TranslateLang.IT to "dorato", TranslateLang.DE to "golden", TranslateLang.PT to "dourado"),
        "oro" to mapOf(TranslateLang.EN to "gold", TranslateLang.FR to "or", TranslateLang.IT to "oro", TranslateLang.DE to "Gold", TranslateLang.PT to "ouro"),
        "astrolabio" to mapOf(TranslateLang.EN to "astrolabe", TranslateLang.FR to "astrolabe", TranslateLang.IT to "astrolabio", TranslateLang.DE to "Astrolabium", TranslateLang.PT to "astrolábio"),
        "horizonte" to mapOf(TranslateLang.EN to "horizon", TranslateLang.FR to "horizon", TranslateLang.IT to "orizzonte", TranslateLang.DE to "Horizont", TranslateLang.PT to "horizonte"),
        "soledad" to mapOf(TranslateLang.EN to "solitude", TranslateLang.FR to "solitude", TranslateLang.IT to "solitudine", TranslateLang.DE to "Einsamkeit", TranslateLang.PT to "solidão"),
        "sabiduria" to mapOf(TranslateLang.EN to "wisdom", TranslateLang.FR to "sagesse", TranslateLang.IT to "saggezza", TranslateLang.DE to "Weisheit", TranslateLang.PT to "sabedoria"),
        "belleza" to mapOf(TranslateLang.EN to "beauty", TranslateLang.FR to "beauté", TranslateLang.IT to "bellezza", TranslateLang.DE to "Schönheit", TranslateLang.PT to "beleza"),
        "verdad" to mapOf(TranslateLang.EN to "truth", TranslateLang.FR to "vérité", TranslateLang.IT to "verità", TranslateLang.DE to "Wahrheit", TranslateLang.PT to "verdade"),
        "sueno" to mapOf(TranslateLang.EN to "dream", TranslateLang.FR to "rêve", TranslateLang.IT to "sogno", TranslateLang.DE to "Traum", TranslateLang.PT to "sonho"),
        "ventura" to mapOf(TranslateLang.EN to "fortune / adventure", TranslateLang.FR to "fortune", TranslateLang.IT to "ventura", TranslateLang.DE to "Glück", TranslateLang.PT to "ventura"),
        "aventura" to mapOf(TranslateLang.EN to "adventure", TranslateLang.FR to "aventure", TranslateLang.IT to "avventura", TranslateLang.DE to "Abenteuer", TranslateLang.PT to "aventura"),
        "viento" to mapOf(TranslateLang.EN to "wind", TranslateLang.FR to "vent", TranslateLang.IT to "vento", TranslateLang.DE to "Wind", TranslateLang.PT to "vento"),
        "lanza" to mapOf(TranslateLang.EN to "lance / spear", TranslateLang.FR to "lance", TranslateLang.IT to "lancia", TranslateLang.DE to "Lanze", TranslateLang.PT to "lança"),
        "corazon" to mapOf(TranslateLang.EN to "heart", TranslateLang.FR to "cœur", TranslateLang.IT to "cuore", TranslateLang.DE to "Herz", TranslateLang.PT to "coração"),
        "flor" to mapOf(TranslateLang.EN to "flower", TranslateLang.FR to "fleur", TranslateLang.IT to "fiore", TranslateLang.DE to "Blume", TranslateLang.PT to "flor"),
        "rosa" to mapOf(TranslateLang.EN to "rose", TranslateLang.FR to "rose", TranslateLang.IT to "rosa", TranslateLang.DE to "Rose", TranslateLang.PT to "rosa"),
        "blanco" to mapOf(TranslateLang.EN to "white", TranslateLang.FR to "blanc", TranslateLang.IT to "bianco", TranslateLang.DE to "weiß", TranslateLang.PT to "branco"),
        "blanca" to mapOf(TranslateLang.EN to "white", TranslateLang.FR to "blanche", TranslateLang.IT to "bianca", TranslateLang.DE to "weiß", TranslateLang.PT to "branca"),
        "amigo" to mapOf(TranslateLang.EN to "friend", TranslateLang.FR to "ami", TranslateLang.IT to "amico", TranslateLang.DE to "Freund", TranslateLang.PT to "amigo"),
        "cielo" to mapOf(TranslateLang.EN to "sky / heaven", TranslateLang.FR to "ciel", TranslateLang.IT to "cielo", TranslateLang.DE to "Himmel", TranslateLang.PT to "céu"),
        "tierra" to mapOf(TranslateLang.EN to "earth / land", TranslateLang.FR to "terre", TranslateLang.IT to "terra", TranslateLang.DE to "Erde", TranslateLang.PT to "terra"),
        "mar" to mapOf(TranslateLang.EN to "sea", TranslateLang.FR to "mer", TranslateLang.IT to "mare", TranslateLang.DE to "Meer", TranslateLang.PT to "mar"),
        "eterno" to mapOf(TranslateLang.EN to "eternal", TranslateLang.FR to "éternel", TranslateLang.IT to "eterno", TranslateLang.DE to "ewig", TranslateLang.PT to "eterno"),
        "nostalgia" to mapOf(TranslateLang.EN to "nostalgia / longing", TranslateLang.FR to "nostalgie", TranslateLang.IT to "nostalgia", TranslateLang.DE to "Sehnsucht", TranslateLang.PT to "saudade"),
        "palimpsesto" to mapOf(TranslateLang.EN to "palimpsest", TranslateLang.FR to "palimpseste", TranslateLang.IT to "palinsesto", TranslateLang.DE to "Palimpsest", TranslateLang.PT to "palimpsesto"),
        "aurora" to mapOf(TranslateLang.EN to "dawn", TranslateLang.FR to "aurore", TranslateLang.IT to "aurora", TranslateLang.DE to "Morgenröte", TranslateLang.PT to "aurora"),
        "ocaso" to mapOf(TranslateLang.EN to "sunset", TranslateLang.FR to "crépuscule", TranslateLang.IT to "tramonto", TranslateLang.DE to "Sonnenuntergang", TranslateLang.PT to "ocaso"),
        "alba" to mapOf(TranslateLang.EN to "dawn / daybreak", TranslateLang.FR to "aube", TranslateLang.IT to "alba", TranslateLang.DE to "Tagesanbruch", TranslateLang.PT to "alva"),
        "gravedad" to mapOf(TranslateLang.EN to "gravity", TranslateLang.FR to "gravité", TranslateLang.IT to "gravità", TranslateLang.DE to "Schwerkraft", TranslateLang.PT to "gravidade"),
        "galaxia" to mapOf(TranslateLang.EN to "galaxy", TranslateLang.FR to "galaxie", TranslateLang.IT to "galassia", TranslateLang.DE to "Galaxie", TranslateLang.PT to "galáxia")
    )

    suspend fun isModelDownloaded(lang: TranslateLang): Boolean = suspendCancellableCoroutine { cont ->
        val model = TranslateRemoteModel.Builder(lang.toMlKit()).build()
        RemoteModelManager.getInstance().isModelDownloaded(model)
            .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
            .addOnFailureListener { if (cont.isActive) cont.resume(false) }
    }

    suspend fun translate(
        text: String,
        source: TranslateLang,
        target: TranslateLang,
        allowModelDownload: Boolean = false
    ): TranslationResult {
        val cleaned = text.trim()
        if (cleaned.isBlank()) {
            return TranslationResult(cleaned, "", source, target)
        }
        if (source == target) {
            return TranslationResult(cleaned, cleaned, source, target, statusMessage = "Mismo idioma seleccionado.")
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(source.toMlKit())
            .setTargetLanguage(target.toMlKit())
            .build()
        val translator = Translation.getClient(options)

        val srcReady = isModelDownloaded(source)
        val dstReady = isModelDownloaded(target)

        if (srcReady && dstReady) {
            return try {
                val out = suspendCancellableCoroutine<String?> { cont ->
                    translator.translate(cleaned)
                        .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
                if (out != null) {
                    TranslationResult(cleaned, out, source, target, statusMessage = "Traducido en el dispositivo (offline)")
                } else {
                    fallbackLookup(cleaned, source, target, needsDownload = false)
                }
            } finally {
                translator.close()
            }
        }

        if (allowModelDownload) {
            val conditions = DownloadConditions.Builder().build()
            val downloaded = suspendCancellableCoroutine<Boolean> { cont ->
                translator.downloadModelIfNeeded(conditions)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(true) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(false) }
            }
            if (downloaded) {
                return try {
                    val out = suspendCancellableCoroutine<String?> { cont ->
                        translator.translate(cleaned)
                            .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }
                    TranslationResult(
                        cleaned,
                        out ?: cleaned,
                        source,
                        target,
                        statusMessage = if (out != null) "Modelo offline listo y traducido en el teléfono" else "No se pudo traducir"
                    )
                } finally {
                    translator.close()
                }
            }
        }

        translator.close()
        return fallbackLookup(cleaned, source, target, needsDownload = true)
    }

    private fun fallbackLookup(
        cleaned: String,
        source: TranslateLang,
        target: TranslateLang,
        needsDownload: Boolean
    ): TranslationResult {
        val norm = SpanishDictionary.normalize(cleaned)
        if (source == TranslateLang.ES) {
            esToOthers[norm]?.get(target)?.let { match ->
                return TranslationResult(
                    sourceText = cleaned,
                    translatedText = match,
                    sourceLang = source,
                    targetLang = target,
                    isFromOfflineGlossary = true,
                    modelNeedsDownload = needsDownload,
                    statusMessage = "Glosario offline inmediato"
                )
            }
        } else if (target == TranslateLang.ES) {
            val reverse = esToOthers.entries.firstOrNull { (_, map) ->
                map[source]?.lowercase()?.split("/")?.any { it.trim() == cleaned.lowercase() } == true
            }
            if (reverse != null) {
                return TranslationResult(
                    sourceText = cleaned,
                    translatedText = reverse.key,
                    sourceLang = source,
                    targetLang = target,
                    isFromOfflineGlossary = true,
                    modelNeedsDownload = needsDownload,
                    statusMessage = "Glosario offline inmediato"
                )
            }
        }

        return TranslationResult(
            sourceText = cleaned,
            translatedText = "",
            sourceLang = source,
            targetLang = target,
            modelNeedsDownload = needsDownload,
            statusMessage = "Descarga el paquete de idioma (${source.label} ↔ ${target.label}) una sola vez para traducir frases completas sin internet."
        )
    }
}
