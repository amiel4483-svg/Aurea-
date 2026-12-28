package com.example.data.dictionary

import com.example.data.model.CustomDictEntryEntity
import com.example.data.model.DictionaryResult
import java.text.Normalizer
import java.util.Locale

/**
 * Curated offline Spanish literary dictionary with lightweight morphological fallback
 * (plurals, gender endings, verb suffixes). Integrates seamlessly with custom user entries in Room.
 */
object SpanishDictionary {

    private data class Entry(val lemma: String, val pos: String, val def: String)

    private val entries: Map<String, Entry> = mapOf(
        "hidalgo" to Entry("hidalgo", "sustantivo / adj.", "Persona noble por linaje que en la España antigua gozaba de ciertos privilegios y distinción."),
        "ingenioso" to Entry("ingenioso", "adjetivo", "Que posee ingenio, agudeza mental o inventiva notable para imaginar y resolver cosas."),
        "adarga" to Entry("adarga", "sustantivo fem.", "Escudo de cuero, ovalado o en forma de corazón, usado antiguamente por la caballería."),
        "rocín" to Entry("rocín", "sustantivo masc.", "Caballo de mala traza, flaco y basto, empleado para el trabajo o la carga."),
        "galgo" to Entry("galgo", "sustantivo masc.", "Perro de caza muy ligero, esbelto y de patas largas, célebre por su velocidad."),
        "duelos" to Entry("duelo", "sustantivo masc.", "Dolor, pena o aflicción; también alimento sencillo de los sábados en la época cervantina."),
        "quebrantos" to Entry("quebranto", "sustantivo masc.", "Desaliento, fatiga o daño grave que merma las fuerzas o el ánimo."),
        "frisaba" to Entry("frisar", "verbo", "Acercarse o aproximarse mucho una persona a cierta edad o cualidad."),
        "complexión" to Entry("complexión", "sustantivo fem.", "Constitución física y conjunto de características corporales de una persona."),
        "enjuto" to Entry("enjuto", "adjetivo", "Delgado, seco o de carnes escasas."),
        "madrugador" to Entry("madrugador", "adjetivo", "Que tiene la costumbre de levantarse muy temprano."),
        "quijote" to Entry("quijote", "sustantivo masc.", "Pieza de la armadura que cubría el muslo; hoy también designa al idealista desinteresado."),
        "doncella" to Entry("doncella", "sustantivo fem.", "Mujer joven y soltera, frecuente en las novelas de caballerías."),
        "desatino" to Entry("desatino", "sustantivo masc.", "Acción o palabra disparatada, falta de juicio o sensatez."),
        "caballería" to Entry("caballería", "sustantivo fem.", "Institución medieval de los caballeros andantes y género literario de sus hazañas."),
        "molino" to Entry("molino", "sustantivo masc.", "Máquina movida por el viento o el agua para moler grano."),
        "gigante" to Entry("gigante", "sustantivo / adj.", "Ser mitológico o figura de estatura descomunal."),
        "escudero" to Entry("escudero", "sustantivo masc.", "Acompañante de un caballero que portaba su escudo y le asistía en sus aventuras."),
        "aventura" to Entry("aventura", "sustantivo fem.", "Suceso extraño, empresa arriesgada o experiencia memorable."),
        "lanza" to Entry("lanza", "sustantivo fem.", "Arma larga compuesta de un asta de madera y una punta metálica aguda."),
        "yelmo" to Entry("yelmo", "sustantivo masc.", "Parte de la armadura antigua que protegía la cabeza y el rostro."),
        "mancha" to Entry("La Mancha", "nombre propio", "Extensa región natural e histórica del centro de España, patria literaria de Don Quijote."),
        "astillero" to Entry("astillero", "sustantivo masc.", "Percha o soporte de madera donde se colgaban las lanzas."),
        "vellorí" to Entry("vellorí", "sustantivo masc.", "Paño entrefino de color pardo ceniciento usado en la Castilla del siglo XVII."),
        "calzas" to Entry("calza", "sustantivo fem.", "Prenda antigua que cubría el muslo y la pierna, ajustada al cuerpo."),
        "salpicón" to Entry("salpicón", "sustantivo masc.", "Fiambre de carne picada, aderezado con cebolla, aceite y vinagre."),
        "golondrina" to Entry("golondrina", "sustantivo fem.", "Ave migratoria de alas largas y cola ahorquillada, símbolo de la primavera y el retorno."),
        "madreselva" to Entry("madreselva", "sustantivo fem.", "Planta trepadora de flores aromáticas que suele cubrir muros y balcones."),
        "rocío" to Entry("rocío", "sustantivo masc.", "Vapor atmosférico que se condensa en gotas diminutas sobre las plantas al amanecer."),
        "suspiro" to Entry("suspiro", "sustantivo masc.", "Aspiración profunda seguida de exhalación lenta, expresión de melancolía o anhelo."),
        "nostalgia" to Entry("nostalgia", "sustantivo fem.", "Tristeza melancólica originada por el recuerdo de un tiempo o lugar perdido."),
        "crepusculo" to Entry("crepúsculo", "sustantivo masc.", "Claridad suave entre la noche y el día, al amanecer o al anochecer."),
        "alba" to Entry("alba", "sustantivo fem.", "Primera luz del día, antes de salir el sol."),
        "ocaso" to Entry("ocaso", "sustantivo masc.", "Puesta del sol en el horizonte; en sentido figurado, decadencia o final."),
        "efimero" to Entry("efímero", "adjetivo", "Pasajero, fugaz, de muy corta duración."),
        "perenne" to Entry("perenne", "adjetivo", "Continuo, incesante o que permanece verde y vivo todo el año."),
        "laurel" to Entry("laurel", "sustantivo masc.", "Árbol aromático cuyas hojas simbolizan desde la Antigüedad la gloria poética y el triunfo."),
        "lira" to Entry("lira", "sustantivo fem.", "Instrumento musical antiguo de cuerdas; también estrofa clásica de cinco versos."),
        "estrofa" to Entry("estrofa", "sustantivo fem.", "Conjunto de versos que forman una unidad dentro de un poema."),
        "melancolía" to Entry("melancolía", "sustantivo fem.", "Tristeza vaga, profunda y sosegada que invita a la reflexión."),
        "verso" to Entry("verso", "sustantivo masc.", "Palabra o conjunto de palabras sujetas a medida y cadencia rítmica."),
        "poesía" to Entry("poesía", "sustantivo fem.", "Manifestación de la belleza y el sentimiento por medio de la palabra."),
        "alma" to Entry("alma", "sustantivo fem.", "Principio espiritual que da vida, conciencia y sensibilidad al ser humano."),
        "sombra" to Entry("sombra", "sustantivo fem.", "Imagen oscura proyectada por un cuerpo al interceptar la luz."),
        "luz" to Entry("luz", "sustantivo fem.", "Claridad que ilumina los objetos y permite la visión; metáfora de conocimiento."),
        "eterno" to Entry("eterno", "adjetivo", "Que no tiene principio ni fin, o cuya duración parece infinita."),
        "silencio" to Entry("silencio", "sustantivo masc.", "Ausencia de ruido o de voz; pausa expresiva en la música y la lectura."),
        "estrella" to Entry("estrella", "sustantivo fem.", "Astro luminoso con luz propia compuesto principalmente de hidrógeno y helio."),
        "constelación" to Entry("constelación", "sustantivo fem.", "Agrupación convencional de estrellas cuya posición en el cielo parece formar una figura."),
        "astrolabio" to Entry("astrolabio", "sustantivo masc.", "Antiguo instrumento astronómico usado para medir la altura de los astros y orientarse."),
        "cosmos" to Entry("cosmos", "sustantivo masc.", "El universo concebido como un todo ordenado y armónico."),
        "galaxia" to Entry("galaxia", "sustantivo fem.", "Sistema inmenso de estrellas, gas, polvo y materia oscura unidos por la gravedad."),
        "orbita" to Entry("órbita", "sustantivo fem.", "Trayectoria curva que describe un astro alrededor de otro por efecto gravitatorio."),
        "horizonte" to Entry("horizonte", "sustantivo masc.", "Línea aparente que separa el cielo de la tierra o del mar."),
        "tiempo" to Entry("tiempo", "sustantivo masc.", "Magnitud física que ordena los sucesos en pasado, presente y futuro."),
        "infinito" to Entry("infinito", "adjetivo / sust.", "Que no tiene límite ni término en el espacio, el tiempo o el número."),
        "nebula" to Entry("nebulosa", "sustantivo fem.", "Nube interestelar de polvo y gas donde nacen nuevas estrellas."),
        "nebulosa" to Entry("nebulosa", "sustantivo fem.", "Nube interestelar de polvo y gas, cuna de estrellas y sistemas planetarios."),
        "eclipses" to Entry("eclipse", "sustantivo masc.", "Ocultación transitoria de un astro por la interposición de otro cuerpo celeste."),
        "eclipse" to Entry("eclipse", "sustantivo masc.", "Ocultación transitoria total o parcial de un astro al interponerse otro."),
        "gravedad" to Entry("gravedad", "sustantivo fem.", "Fuerza fundamental que atrae a los cuerpos con masa entre sí."),
        "brújula" to Entry("brújula", "sustantivo fem.", "Instrumento de orientación cuya aguja imantada señala el norte magnético."),
        "seda" to Entry("seda", "sustantivo fem.", "Hilo fino y brillante producido por el gusano de seda, símbolo de suavidad."),
        "dorado" to Entry("dorado", "adjetivo", "De color semejante al oro; también brillante o espléndido."),
        "oro" to Entry("oro", "sustantivo masc.", "Metal precioso de color amarillo brillante, incorruptible y dúctil."),
        "libro" to Entry("libro", "sustantivo masc.", "Conjunto de hojas o páginas encuadernadas que contienen una obra escrita o impresa."),
        "lectura" to Entry("lectura", "sustantivo fem.", "Acción de leer e interpretar el sentido de un texto escrito."),
        "memoria" to Entry("memoria", "sustantivo fem.", "Facultad de conservar, evocar y reconocer recuerdos y aprendizajes."),
        "viaje" to Entry("viaje", "sustantivo masc.", "Traslado de un lugar a otro; metáfora clásica del aprendizaje vital."),
        "camino" to Entry("camino", "sustantivo masc.", "Vía que se recorre para ir de un sitio a otro."),
        "sueño" to Entry("sueño", "sustantivo masc.", "Acto de dormir; también deseo, anhelo o imagen creada durante el descanso."),
        "libertad" to Entry("libertad", "sustantivo fem.", "Facultad natural del ser humano de obrar y pensar según su conciencia."),
        "verdad" to Entry("verdad", "sustantivo fem.", "Conformidad entre lo que se dice o piensa y la realidad."),
        "sabiduría" to Entry("sabiduría", "sustantivo fem.", "Grado profundo de conocimiento unido a la prudencia y el buen juicio."),
        "belleza" to Entry("belleza", "sustantivo fem.", "Cualidad que despierta admiración, serenidad y placer estético."),
        "destino" to Entry("destino", "sustantivo masc.", "Sucesión inevitable de acontecimientos que guían la existencia."),
        "misterio" to Entry("misterio", "sustantivo masc.", "Aquello que no se puede comprender o explicar por completo."),
        "soledad" to Entry("soledad", "sustantivo fem.", "Estado de estar solo; puede sentirse como recogimiento fértil o ausencia."),
        "esperanza" to Entry("esperanza", "sustantivo fem.", "Confianza serena en que ocurrirá o se alcanzará lo deseado."),
        "memoria" to Entry("memoria", "sustantivo fem.", "Facultad mental de retener y recordar hechos, imágenes y lecturas."),
        "firmamento" to Entry("firmamento", "sustantivo masc.", "Bóveda celeste donde parecen estar fijadas las estrellas."),
        "claroscuro" to Entry("claroscuro", "sustantivo masc.", "Contraste armonioso entre la luz y la sombra en el arte y la escritura."),
        "palimpsesto" to Entry("palimpsesto", "sustantivo masc.", "Manuscrito antiguo que conserva huellas de una escritura anterior borrada."),
        "quimerico" to Entry("quimérico", "adjetivo", "Ilusorio, fantástico o difícilmente realizable."),
        "aurora" to Entry("aurora", "sustantivo fem.", "Luz sonrosada que precede inmediatamente a la salida del sol."),
        "cenit" to Entry("cenit", "sustantivo masc.", "Punto más alto del cielo situado exactamente sobre el observador."),
        "solsticio" to Entry("solsticio", "sustantivo masc.", "Momento del año en que el sol alcanza su máxima o mínima declinación."),
        "equinoccio" to Entry("equinoccio", "sustantivo masc.", "Época del año en que el día y la noche tienen igual duración."),
        "noche" to Entry("noche", "sustantivo fem.", "Tiempo comprendido entre la puesta del sol y el amanecer."),
        "lomo" to Entry("lomo", "sustantivo masc.", "Parte del libro opuesta al corte de las hojas, donde se unen los pliegos."),
        "pliego" to Entry("pliego", "sustantivo masc.", "Hoja de papel doblada una o varias veces para formar páginas de un libro.")
    )

    fun normalize(raw: String): String {
        val cleaned = raw
            .lowercase(Locale("es", "ES"))
            .replace(Regex("[^\\p{L}ñ]"), "")
        return Normalizer.normalize(cleaned, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace("n", "n")
    }

    fun cleanDisplayWord(raw: String): String =
        raw.trim().replace(Regex("^[^\\p{L}]+|[^\\p{L}]+$"), "")

    private val normalizedMap: Map<String, Entry> by lazy {
        entries.mapKeys { (k, _) -> normalize(k) }
    }

    fun lookup(rawWord: String, customEntry: CustomDictEntryEntity?): DictionaryResult {
        val display = cleanDisplayWord(rawWord)
        val norm = normalize(display)

        if (customEntry != null) {
            return DictionaryResult(
                word = display.ifBlank { customEntry.displayWord },
                lemma = customEntry.displayWord,
                partOfSpeech = customEntry.partOfSpeech,
                definition = customEntry.definition,
                isCustom = true,
                found = true
            )
        }

        val candidates = buildCandidates(norm)
        for (c in candidates) {
            val found = normalizedMap[c]
            if (found != null) {
                return DictionaryResult(
                    word = display,
                    lemma = found.lemma,
                    partOfSpeech = found.pos,
                    definition = found.def,
                    found = true
                )
            }
        }

        return DictionaryResult(
            word = display.ifBlank { rawWord },
            lemma = display.lowercase(Locale("es", "ES")),
            partOfSpeech = "Sin entrada local",
            definition = "Esta palabra aún no está en el diccionario offline integrado. Puedes guardar tu propia definición local aquí abajo para consultarla siempre sin conexión.",
            found = false
        )
    }

    private fun buildCandidates(norm: String): List<String> {
        val list = mutableListOf(norm)
        if (norm.endsWith("es") && norm.length > 4) list.add(norm.dropLast(2))
        if (norm.endsWith("s") && norm.length > 3) list.add(norm.dropLast(1))
        if (norm.endsWith("a") && norm.length > 3) list.add(norm.dropLast(1) + "o")
        if (norm.endsWith("as") && norm.length > 4) list.add(norm.dropLast(2) + "o")
        if (norm.endsWith("os") && norm.length > 4) list.add(norm.dropLast(2) + "o")
        if (norm.endsWith("aba") && norm.length > 5) list.add(norm.dropLast(3) + "ar")
        if (norm.endsWith("ando") && norm.length > 6) list.add(norm.dropLast(4) + "ar")
        if (norm.endsWith("iendo") && norm.length > 7) list.add(norm.dropLast(5) + "er")
        return list.distinct()
    }

    fun builtInCount(): Int = entries.size
}
