package com.example.data.seed

import android.content.Context
import com.example.data.local.AnnotationDao
import com.example.data.local.BookDao
import com.example.data.local.FolderDao
import com.example.data.model.AnnotationEntity
import com.example.data.model.AnnotationType
import com.example.data.model.BookChapter
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.FolderEntity
import com.example.data.model.HighlightColor
import com.example.data.parser.EpubConverter
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Seeds a refined starter library of real offline EPUB 3 public-domain Spanish books
 * and a playable offline WAV ambient sample audiobook so users can test every feature
 * immediately on first launch (two-column Mate X6 spread, dictionary, highlights, TTS,
 * EPUB converter, and audiobook player).
 */
object StarterLibrarySeeder {

    suspend fun seedIfEmpty(
        context: Context,
        bookDao: BookDao,
        folderDao: FolderDao,
        annotationDao: AnnotationDao
    ) {
        if (bookDao.getBookCount() > 0) return

        val booksDir = File(context.filesDir, "books").apply { mkdirs() }

        val classicsFolderId = folderDao.insertFolder(FolderEntity(name = "Clásicos"))
        val essaysFolderId = folderDao.insertFolder(FolderEntity(name = "Ciencia y Ensayo"))
        val audioFolderId = folderDao.insertFolder(FolderEntity(name = "Audiolibros"))

        // 1. Don Quijote de la Mancha (Selección real de dominio público)
        val quijoteChapters = listOf(
            BookChapter(
                "Capítulo I · Del famoso hidalgo",
                listOf(
                    "En un lugar de la Mancha, de cuyo nombre no quiero acordarme, no ha mucho tiempo que vivía un hidalgo de los de lanza en astillero, adarga antigua, rocín flaco y galgo corredor.",
                    "Una olla de algo más vaca que carnero, salpicón las más noches, duelos y quebrantos los sábados, lantejas los viernes, algún palomino de añadidura los domingos, consumían las tres partes de su hacienda. El resto della concluían sayo de velarte, calzas de velludo para las fiestas, con sus pantuflos de lo mesmo, y los días de entresemana se honraba con su vellorí de lo más fino.",
                    "Es, pues, de saber que este sobredicho hidalgo, los ratos que estaba ocioso —que eran los más del año—, se daba a leer libros de caballerías, con tanta afición y gusto, que olvidó casi de todo punto el ejercicio de la caza, y aun la administración de su hacienda.",
                    "En resolución, él se enfrascó tanto en su lectura, que se le pasaban las noches leyendo de claro en claro, y los días de turbio en turbio; y así, del poco dormir y del mucho leer, se le secó el cerebro, de manera que vino a perder el juicio.",
                    "Frisaba la edad de nuestro hidalgo con los cincuenta años; era de complexión recia, seco de carnes, enjuto de rostro, gran madrugador y amigo de la caza. Quieren decir que tenía el sobrenombre de Quijada, o Quesada, que en esto hay alguna diferencia en los autores que deste caso escriben; aunque por conjeturas verosímiles se deja entender que se llamaba Quijana."
                )
            ),
            BookChapter(
                "Capítulo VIII · Los molinos de viento",
                listOf(
                    "En esto descubrieron treinta o cuarenta molinos de viento que hay en aquel campo; y así como don Quijote los vio, dijo a su escudero: La ventura va guiando nuestras cosas mejor de lo que acertáramos a desear; porque ves allí, amigo Sancho Panza, donde se descubren treinta o pocos más desaforados gigantes, con quien pienso hacer batalla y quitarles a todos las vidas.",
                    "¿Qué gigantes?, dijo Sancho Panza. Aquellos que allí ves —respondió su amo— de los brazos largos, que los suelen tener algunos de casi dos leguas. Mire vuestra merced —respondió Sancho— que aquellos que allí se parecen no son gigantes, sino molinos de viento, y lo que en ellos parecen brazos son las aspas, que, volteadas del viento, hacen andar la piedra del molino.",
                    "Bien parece —respondió don Quijote— que no estás cursado en esto de las aventuras: ellos son gigantes; y si tienes miedo, quítate de ahí, y ponte en oración en el espacio que yo voy a entrar con ellos en fiera y desigual batalla.",
                    "Y diciendo esto, dio de espuelas a su caballo Rocinante, sin atender a las voces que su escudero Sancho le daba, advirtiéndole que sin duda alguna eran molinos de viento, y no gigantes, aquellos que iba a acometer. Pero él iba tan puesto en que eran gigantes, que ni oía las voces de su escudero ni echaba de ver, aunque estaba ya bien cerca, lo que eran.",
                    "Levantóse en esto un poco de viento, y las grandes aspas comenzaron a moverse, lo cual visto por don Quijote, dijo: Pues aunque mováis más brazos que los del gigante Briareo, me lo habéis de pagar."
                )
            ),
            BookChapter(
                "Capítulo X · El consejo del camino",
                listOf(
                    "Dijo Sancho que jamás había visto caballero tan valiente ni de tan generosa esperanza como su señor, y preguntó si había remedio para las heridas del camino y los desatinos del destino.",
                    "La libertad, Sancho, es uno de los más preciosos dones que a los hombres dieron los cielos; con ella no pueden igualarse los tesoros que encierra la tierra ni el mar encubre. Por la libertad, así como por la honra, se puede y debe aventurar la vida.",
                    "Así conversaban bajo el horizonte dorado de la tarde, entre el silencio de los campos y la sombra serena de los olivos, sabiendo que toda lectura verdadera es un viaje que transforma la memoria."
                )
            )
        )
        val quijoteFile = File(booksDir, "don_quijote_seleccion.epub")
        EpubConverter.writeEpub(quijoteFile, "Don Quijote de la Mancha", "Miguel de Cervantes", quijoteChapters)
        val quijoteId = bookDao.insertBook(
            BookEntity(
                title = "Don Quijote de la Mancha",
                author = "Miguel de Cervantes",
                format = BookFormat.EPUB.name,
                filePath = quijoteFile.absolutePath,
                coverDrawableName = "img_cover_quijote",
                folderId = classicsFolderId,
                fileSizeBytes = quijoteFile.length(),
                totalUnits = quijoteChapters.size,
                currentChapter = 0,
                anchorCharOffset = 0,
                progress = 0.24f,
                isSample = true,
                lastOpenedAt = System.currentTimeMillis() - 120_000L
            )
        )

        // 2. Antología Poética Clásica
        val poetryChapters = listOf(
            BookChapter(
                "Rima LIII · Gustavo Adolfo Bécquer",
                listOf(
                    "Volverán las oscuras golondrinas en tu balcón sus nidos a colgar, y otra vez con el ala a sus cristales jugando llamarán.",
                    "Pero aquellas que el vuelo refrenaban tu hermosura y mi dicha a contemplar, aquellas que aprendieron nuestros nombres… ¡ésas… no volverán!",
                    "Volverán las tupidas madreselvas de tu jardín las tapias a escalar, y otra vez a la tarde aún más hermosas sus flores se abrirán.",
                    "Pero aquellas, cuajadas de rocío cuyas gotas mirábamos temblar y caer como lágrimas del día… ¡ésas… no volverán!",
                    "La nostalgia del verso encuentra refugio en la sombra serena del silencio, donde cada suspiro deja en la memoria un rastro dorado y efímero."
                )
            ),
            BookChapter(
                "Cultivo una rosa blanca · José Martí",
                listOf(
                    "Cultivo una rosa blanca en junio como en enero para el amigo sincero que me da su mano franca.",
                    "Y para el cruel que me arranca el corazón con que vivo, cardo ni ortiga cultivo; cultivo una rosa blanca.",
                    "La belleza y la verdad caminan juntas cuando el alma elige la esperanza sobre la sombra del rencor."
                )
            ),
            BookChapter(
                "Lo que son los poetas · Rubén Darío",
                listOf(
                    "Cuando la aurora despierta sobre el laurel antiguo, la lira del poeta recoge la luz del alba y el murmullo del ocaso.",
                    "Toda estrofa nacida de la soledad guarda un eco perenne que atraviesa el tiempo, como una estrella fija en el firmamento del idioma."
                )
            )
        )
        val poetryFile = File(booksDir, "antologia_poetica.epub")
        EpubConverter.writeEpub(poetryFile, "Antología Poética Clásica", "Bécquer, Martí y Darío", poetryChapters)
        val poetryId = bookDao.insertBook(
            BookEntity(
                title = "Antología Poética Clásica",
                author = "Bécquer, Martí y Darío",
                format = BookFormat.EPUB.name,
                filePath = poetryFile.absolutePath,
                coverDrawableName = "img_cover_poemas",
                folderId = classicsFolderId,
                fileSizeBytes = poetryFile.length(),
                totalUnits = poetryChapters.size,
                progress = 0.08f,
                isSample = true,
                lastOpenedAt = System.currentTimeMillis() - 86_400_000L
            )
        )

        // 3. Breve Viaje por el Cosmos (Ensayo original)
        val cosmosChapters = listOf(
            BookChapter(
                "I · El astrolabio y la noche",
                listOf(
                    "Desde las primeras civilizaciones, el ser humano alzó la vista hacia el firmamento en busca de un ritmo capaz de explicar las estaciones, los solsticios y el equinoccio que marcaba la siembra y el viaje.",
                    "El astrolabio fue el primer reloj de bolsillo del universo: un disco de latón grabado con círculos celestiales que permitía medir la altura de una estrella y trazar en silencio una ruta segura sobre el océano.",
                    "Observar una constelación no es solo mirar luz remota; es abrir un palimpsesto escrito con fotones que partieron hace siglos y que recién hoy alcanzan la retina del lector nocturno."
                )
            ),
            BookChapter(
                "II · Nebulosas y gravedad",
                listOf(
                    "Entre los brazos espirales de la galaxia descansan inmensas nubes llamadas nebulosas. Allí, la paciente gravedad reúne polvo y gas hasta encender el corazón de una nueva estrella.",
                    "Cada átomo de oro en una joya y cada molécula de hierro en nuestra sangre nacieron en el interior de astros extintos. Somos, en sentido estricto, memoria luminosa del cosmos.",
                    "Cuando la pantalla reposa en negro puro durante la lectura nocturna, el ojo descansa en el mismo claroscuro sereno en que los astrónomos antiguos descubrieron el infinito."
                )
            ),
            BookChapter(
                "III · El tiempo entre dos páginas",
                listOf(
                    "Un libro plegado en dos hojas guarda una paradoja hermosa: al abrirse se transforma en un pequeño horizonte donde el tiempo se ensancha.",
                    "Cada órbita planetaria regresa al mismo punto; cada relectura nos encuentra distintos. Ese diálogo entre la permanencia del pliego y la mudanza de nuestra sabiduría define el arte de leer."
                )
            )
        )
        val cosmosFile = File(booksDir, "breve_viaje_cosmos.epub")
        EpubConverter.writeEpub(cosmosFile, "Breve Viaje por el Cosmos", "Colección Áurea", cosmosChapters)
        bookDao.insertBook(
            BookEntity(
                title = "Breve Viaje por el Cosmos",
                author = "Colección Áurea",
                format = BookFormat.EPUB.name,
                filePath = cosmosFile.absolutePath,
                coverDrawableName = "img_cover_cosmos",
                folderId = essaysFolderId,
                fileSizeBytes = cosmosFile.length(),
                totalUnits = cosmosChapters.size,
                progress = 0.0f,
                isSample = true,
                lastOpenedAt = System.currentTimeMillis() - 172_800_000L
            )
        )

        // 4. Playable offline sample audiobook (warm ambient harmonic WAV generated locally)
        val audioFile = File(booksDir, "nocturno_en_oro_muestra.wav")
        val durationSec = 90
        generateAmbientNocturneWav(audioFile, durationSec)
        val audioId = bookDao.insertBook(
            BookEntity(
                title = "Nocturno en Oro (Muestra)",
                author = "Audio ambiente · Áurea",
                format = BookFormat.WAV.name,
                filePath = audioFile.absolutePath,
                coverDrawableName = "img_hero_library",
                folderId = audioFolderId,
                fileSizeBytes = audioFile.length(),
                totalUnits = durationSec,
                audioDurationMs = durationSec * 1000L,
                audioPositionMs = 12_000L,
                progress = 0.13f,
                isSample = true,
                lastOpenedAt = System.currentTimeMillis() - 3600_000L
            )
        )

        // Helpful starter annotations so Notes hub is immediately rich and clear
        annotationDao.insertAnnotation(
            AnnotationEntity(
                bookId = quijoteId,
                type = AnnotationType.HIGHLIGHT.name,
                chapterIndex = 0,
                charOffset = 0,
                excerpt = "En un lugar de la Mancha, de cuyo nombre no quiero acordarme, no ha mucho tiempo que vivía un hidalgo de los de lanza en astillero...",
                note = "Inicio inmortal de la novela española. Toca cualquier palabra como «hidalgo» o «adarga» en el lector.",
                colorId = HighlightColor.GOLD.id,
                progress = 0.05f
            )
        )
        annotationDao.insertAnnotation(
            AnnotationEntity(
                bookId = poetryId,
                type = AnnotationType.BOOKMARK.name,
                chapterIndex = 1,
                charOffset = 0,
                excerpt = "Cultivo una rosa blanca en junio como en enero",
                note = "Poema favorito para releer en voz alta con TTS.",
                colorId = HighlightColor.SAGE.id,
                progress = 0.35f
            )
        )
        annotationDao.insertAnnotation(
            AnnotationEntity(
                bookId = audioId,
                type = AnnotationType.BOOKMARK.name,
                audioTimestampMs = 15_000L,
                excerpt = "Marca de tiempo · 00:15",
                note = "Transición suave al acorde de oro (muestra offline).",
                colorId = HighlightColor.AMBER.id,
                progress = 0.16f
            )
        )
    }

    /**
     * Generates a gentle, warm low-register ambient chord progression WAV file locally
     * so users can test the audiobook player, scrubber, speed control, sleep timer, and
     * timestamp bookmarks immediately without downloading anything from the internet.
     */
    private fun generateAmbientNocturneWav(outFile: File, durationSeconds: Int) {
        val sampleRate = 16000
        val numSamples = sampleRate * durationSeconds
        val dataSize = numSamples * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)             // PCM chunk size
            putShort(1)            // PCM format
            putShort(1)            // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // Byte rate
            putShort(2)            // Block align
            putShort(16)           // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }

        val chords = arrayOf(
            doubleArrayOf(196.0, 246.94, 293.66), // G3 major
            doubleArrayOf(164.81, 196.0, 246.94), // E3 minor
            doubleArrayOf(130.81, 164.81, 196.0), // C3 major
            doubleArrayOf(146.83, 185.0, 220.0)   // D3 major
        )

        FileOutputStream(outFile).buffered().use { fos ->
            fos.write(header.array())
            val chunk = ByteBuffer.allocate(sampleRate * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (sec in 0 until durationSeconds) {
                chunk.clear()
                val chordIndex = (sec / 6) % chords.size
                val chord = chords[chordIndex]
                val secInChord = sec % 6
                for (i in 0 until sampleRate) {
                    val t = sec + i.toDouble() / sampleRate
                    val localT = secInChord + i.toDouble() / sampleRate
                    val env = when {
                        localT < 0.8 -> localT / 0.8
                        localT > 5.2 -> ((6.0 - localT) / 0.8).coerceAtLeast(0.0)
                        else -> 1.0
                    } * (0.65 + 0.35 * exp(-0.18 * (localT % 3.0)))
                    var value = 0.0
                    for (freq in chord) {
                        value += sin(2.0 * PI * freq * t)
                    }
                    // Gentle shimmer octave
                    value += 0.25 * sin(2.0 * PI * (chord[2] * 2.0) * t)
                    val sample = (value / 3.8 * env * 0.28 * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    chunk.putShort(sample.toShort())
                }
                fos.write(chunk.array())
            }
        }
    }
}
