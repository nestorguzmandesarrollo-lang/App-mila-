package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.MoodBad
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.bible.BibleCatalog
import com.example.bible.BibleSearchNormalizer

enum class MoodEmotion(
  val id: String,
  val label: String,
  val shortDescription: String,
  val icon: ImageVector,
) {
  ANSIOSO(
    id = "ansioso",
    label = "Ansioso / Preocupado",
    shortDescription = "Busco paz para mi mente",
    icon = Icons.Filled.Air,
  ),
  TRISTE(
    id = "triste",
    label = "Triste / Desanimado",
    shortDescription = "Necesito consuelo hoy",
    icon = Icons.Filled.HeartBroken,
  ),
  CANSADO(
    id = "cansado",
    label = "Cansado / Sin fuerzas",
    shortDescription = "Anhelo descanso y vigor",
    icon = Icons.Filled.BatteryChargingFull,
  ),
  AGRADECIDO(
    id = "agradecido",
    label = "Agradecido / Feliz",
    shortDescription = "Deseo dar gracias a Dios",
    icon = Icons.Filled.WbSunny,
  ),
  MIEDO(
    id = "miedo",
    label = "Con miedo / Incertidumbre",
    shortDescription = "Quiero recordar que Dios cuida",
    icon = Icons.Filled.Shield,
  ),
  ENOJADO(
    id = "enojado",
    label = "Enojado / Frustrado",
    shortDescription = "Necesito calma y dominio propio",
    icon = Icons.Filled.MoodBad,
  ),
  SABIDURIA(
    id = "sabiduria",
    label = "Necesito sabiduría",
    shortDescription = "Busco guía para decidir",
    icon = Icons.Filled.Explore,
  ),
  ENFERMO(
    id = "enfermo",
    label = "Enfermo / Dolor",
    shortDescription = "Pido sanidad y fortaleza",
    icon = Icons.Filled.Healing,
  ),
}

data class PastoralWordResult(
  val emotionLabel: String,
  val versiculoTexto: String,
  val versiculoCita: String,
  val reflexion: String,
  val oracion: String,
  val bookId: Int,
  val chapter: Int,
  val verse: Int,
  val isOfflineFallback: Boolean = false,
)

object MoodCitationResolver {
  private val VERSION_TAG_REGEX =
    Regex("\\((?:NTV|NVI|LBLA|RVR?1960|RV1960|RVR?1909|RV1909|RVR)\\)", RegexOption.IGNORE_CASE)
  private val VERSE_RANGE_REGEX = Regex(":(\\d+)\\s*[-–]\\s*\\d+")

  fun resolve(
    citation: String,
    fallbackBookId: Int = 19,
    fallbackChapter: Int = 23,
    fallbackVerse: Int = 1,
  ): Triple<Int, Int, Int> {
    val cleaned =
      VERSION_TAG_REGEX
        .replace(citation, "")
        .replace(VERSE_RANGE_REGEX, ":$1")
        .trim()
    val parsed = BibleCatalog.parseReference(cleaned)
    return if (parsed != null) {
      Triple(parsed.book.id, parsed.chapter ?: 1, parsed.verse ?: 1)
    } else {
      Triple(fallbackBookId, fallbackChapter, fallbackVerse)
    }
  }
}

object MoodOfflineFallbackStore {
  private val fallbackPoolByEmotion: Map<MoodEmotion, List<PastoralWordResult>> =
    mapOf(
      MoodEmotion.ANSIOSO to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.ANSIOSO.label,
            versiculoTexto =
              "No se preocupen por nada; en cambio, oren por todo. Díganle a Dios lo que necesitan y denle gracias por todo lo que él ha hecho. Así experimentarán la paz de Dios, que supera todo lo que podemos entender. La paz de Dios cuidará su corazón y su mente mientras vivan en Cristo Jesús.",
            versiculoCita = "Filipenses 4:6-7 (NTV)",
            reflexion =
              "No tienes que cargar tus preocupaciones a solas ni resolverlo todo hoy.\n" +
                "Cuando entregas cada inquietud en oración con gratitud, Dios envuelve tu corazón con una paz real que supera la lógica y calma tu mente.",
            oracion =
              "Señor Jesús, deposito hoy mis cargas y pensamientos en tus manos; llena mi corazón con tu paz que supera todo entendimiento. Amén.",
            bookId = 50,
            chapter = 4,
            verse = 6,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ANSIOSO.label,
            versiculoTexto =
              "Pongan todas sus preocupaciones y ansiedades en las manos de Dios, porque él cuida de ustedes.",
            versiculoCita = "1 Pedro 5:7 (NTV)",
            reflexion =
              "Dios no te pide que disimules lo que te preocupa, sino que lo pongas directamente en sus manos.\n" +
                "Él cuida cada detalle de tu vida con amor de Padre, así que puedes soltar el peso sabiendo que Él vela por ti.",
            oracion =
              "Padre amado, pongo en tus manos toda mi ansiedad y descanso sabiendo que tú cuidas de mí. Amén.",
            bookId = 60,
            chapter = 5,
            verse = 7,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ANSIOSO.label,
            versiculoTexto =
              "Así que no se preocupen por el mañana, porque el día de mañana traerá sus propias preocupaciones. Los problemas del día de hoy son suficientes por hoy.",
            versiculoCita = "Mateo 6:34 (NTV)",
            reflexion =
              "Muchas veces la ansiedad nace de querer vivir hoy las batallas de mañana.\n" +
                "Jesús te invita a respirar y vivir un día a la vez, confiando en que su provisión y gracia ya están listas para hoy.",
            oracion =
              "Señor, ayúdame a soltar la preocupación por el mañana y a confiar en tu fidelidad para el día de hoy. Amén.",
            bookId = 40,
            chapter = 6,
            verse = 34,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ANSIOSO.label,
            versiculoTexto =
              "Cuando mi mente se llenó de dudas, tu consuelo renovó mi esperanza y mi alegría.",
            versiculoCita = "Salmos 94:19 (NTV)",
            reflexion =
              "Cuando la mente no deja de dar vueltas y los pensamientos abrumadores se multiplican, la Palabra de Dios trae quietud.\n" +
                "Permite que el consuelo del Señor sea más fuerte que el ruido interior que hoy sientes.",
            oracion =
              "Dios de paz, acalla la multitud de pensamientos en mi mente y renueva mi alma con tu consuelo. Amén.",
            bookId = 19,
            chapter = 94,
            verse = 19,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ANSIOSO.label,
            versiculoTexto =
              "¡Tú guardarás en perfecta paz a todos los que confían en ti, a todos los que concentran en ti sus pensamientos!",
            versiculoCita = "Isaías 26:3 (NTV)",
            reflexion =
              "La paz completa no depende de que todo alrededor esté perfecto, sino de dónde fijamos nuestros pensamientos.\n" +
                "Al volver tu mirada hacia el Señor en medio del día, Él guarda tu corazón en serenidad.",
            oracion =
              "Señor, enfoco hoy mis pensamientos en ti; guarda mi mente y mi corazón en tu perfecta paz. Amén.",
            bookId = 23,
            chapter = 26,
            verse = 3,
            isOfflineFallback = true,
          ),
        ),
      MoodEmotion.TRISTE to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.TRISTE.label,
            versiculoTexto =
              "El Señor está cerca de los que tienen quebrantado el corazón; él rescata a los de espíritu destrozado.",
            versiculoCita = "Salmos 34:18 (NTV)",
            reflexion =
              "En medio del desánimo, Dios no se aleja ni te juzga por llorar; al contrario, se acerca con ternura a tu dolor.\n" +
                "Su presencia abraza el corazón herido y comienza a restaurar tu esperanza paso a paso.",
            oracion =
              "Padre amoroso, abrázame en este momento de tristeza, sana mi corazón y renueva mi esperanza con tu presencia. Amén.",
            bookId = 19,
            chapter = 34,
            verse = 18,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.TRISTE.label,
            versiculoTexto =
              "¿Por qué estoy desanimado? ¿Por qué está tan triste mi corazón? ¡Pondré mi esperanza en Dios! Nuevamente lo alabaré, ¡mi Salvador y mi Dios!",
            versiculoCita = "Salmos 42:11 (NTV)",
            reflexion =
              "El salmista también atravesó días grises y habló verdad a su propia alma en medio del llanto.\n" +
                "Aunque hoy sientas el corazón pesado, esta temporada no es el final de tu historia: volverás a ver la bondad de Dios.",
            oracion =
              "Señor, sostén mi alma cuando se siente desanimada y ayúdame a esperar con fe en tu salvación. Amén.",
            bookId = 19,
            chapter = 42,
            verse = 11,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.TRISTE.label,
            versiculoTexto =
              "Toda la alabanza sea para Dios, el Padre de nuestro Señor Jesucristo. Dios es nuestro Padre misericordioso y la fuente de todo consuelo. Él nos consuela en todas nuestras dificultades.",
            versiculoCita = "2 Corintios 1:3-4 (NTV)",
            reflexion =
              "Nuestro Dios es la fuente de todo consuelo, y conoce cada lágrima que has derramado en silencio.\n" +
                "Su misericordia te sostiene hoy y te dará fuerzas para volver a levantarte con un corazón consolado.",
            oracion =
              "Padre de misericordias, derrama tu consuelo sobre mi vida en medio de esta aflicción. Amén.",
            bookId = 47,
            chapter = 1,
            verse = 3,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.TRISTE.label,
            versiculoTexto = "Él sana a los de corazón quebrantado y les venda las heridas.",
            versiculoCita = "Salmos 147:3 (NTV)",
            reflexion =
              "Así como un médico cuida con delicadeza una herida abierta, el Señor trata con paciencia y amor lo que hoy te duele.\n" +
                "No apresures el proceso, solo permite que su amor te vende y restaure cada parte de tu interior.",
            oracion =
              "Señor Jesús, pongo delante de ti las heridas de mi corazón para que tú las sanes con tu amor. Amén.",
            bookId = 19,
            chapter = 147,
            verse = 3,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.TRISTE.label,
            versiculoTexto =
              "Él les secará toda lágrima de los ojos, y no habrá más muerte ni tristeza ni llanto ni dolor.",
            versiculoCita = "Apocalipsis 21:4 (NTV)",
            reflexion =
              "La promesa eterna de Cristo nos recuerda que el dolor y el llanto tienen fecha de caducidad.\n" +
                "Mientras caminamos hacia ese día glorioso, Dios mismo seca nuestras lágrimas con su tierno amor.",
            oracion =
              "Gracias, Señor, porque tú conoces mis lágrimas y me das esperanza eterna en Cristo Jesús. Amén.",
            bookId = 66,
            chapter = 21,
            verse = 4,
            isOfflineFallback = true,
          ),
        ),
      MoodEmotion.CANSADO to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.CANSADO.label,
            versiculoTexto =
              "Luego dijo Jesús: «Vengan a mí todos los que están cansados y llevan cargas pesadas, y yo les daré descanso».",
            versiculoCita = "Mateo 11:28 (NTV)",
            reflexion =
              "El cansancio no es señal de derrota, sino una invitación amorosa de Jesús a detenerte en sus brazos.\n" +
                "Él no te exige rendir más con tus propias fuerzas; Él te ofrece un descanso real para tu alma.",
            oracion =
              "Señor, vengo tal como estoy, cansado y cargado; dame tu descanso y renueva mis fuerzas hoy. Amén.",
            bookId = 40,
            chapter = 11,
            verse = 28,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.CANSADO.label,
            versiculoTexto =
              "Él da poder a los indefensos y fortaleza a los débiles. En cambio, los que confían en el Señor encontrarán nuevas fuerzas.",
            versiculoCita = "Isaías 40:29-31 (NTV)",
            reflexion =
              "Cuando sientes que tus baterías llegaron a cero, ahí comienza la obra de Dios en tu vida.\n" +
                "Al confiar en Él, renueva tu vigor para que puedas seguir caminando sin rendirte.",
            oracion =
              "Señor, te entrego mi agotamiento; multiplica mis fuerzas y renuévame hoy. Amén.",
            bookId = 23,
            chapter = 40,
            verse = 29,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.CANSADO.label,
            versiculoTexto = "Pues todo lo puedo hacer por medio de Cristo, quien me da las fuerzas.",
            versiculoCita = "Filipenses 4:13 (NTV)",
            reflexion =
              "Tu capacidad para atravesar esta jornada no viene de tu resistencia humana, sino del poder de Cristo en ti.\n" +
                "Da el siguiente paso pequeño sabiendo que Su fortaleza sostiene tus manos.",
            oracion =
              "Cristo, sé tú mi fortaleza en este día; contigo puedo avanzar un paso más. Amén.",
            bookId = 50,
            chapter = 4,
            verse = 13,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.CANSADO.label,
            versiculoTexto =
              "Cada vez él me dijo: «Mi gracia es todo lo que necesitas; mi poder actúa mejor en la debilidad».",
            versiculoCita = "2 Corintios 12:9 (NTV)",
            reflexion =
              "No tienes que fingir que puedes con todo; reconocer tu debilidad abre espacio para que brille la gracia de Dios.\n" +
                "Donde terminan tus fuerzas, su poder se manifiesta con mayor claridad.",
            oracion =
              "Señor, reconozco mi debilidad y recibo tu gracia suficiente para sostenerme hoy. Amén.",
            bookId = 47,
            chapter = 12,
            verse = 9,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.CANSADO.label,
            versiculoTexto =
              "El Señor es mi pastor; tengo todo lo que necesito. En verdes prados me deja descansar; me conduce junto a arroyos tranquilos. Él renueva mis fuerzas.",
            versiculoCita = "Salmos 23:1-3 (NTV)",
            reflexion =
              "El Buen Pastor sabe cuándo su oveja necesita detenerse junto a aguas tranquilas para recuperar el aliento.\n" +
                "Permítele hoy renovar tus fuerzas y guiarte con suavidad sin prisa ni temor.",
            oracion =
              "Buen Pastor, llévame a tus aguas tranquilas y renueva hoy mi alma cansada. Amén.",
            bookId = 19,
            chapter = 23,
            verse = 1,
            isOfflineFallback = true,
          ),
        ),
      MoodEmotion.AGRADECIDO to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.AGRADECIDO.label,
            versiculoTexto =
              "¡Den gracias al Señor, porque él es bueno! Su fiel amor perdura para siempre.",
            versiculoCita = "Salmos 107:1 (NTV)",
            reflexion =
              "Un corazón agradecido reconoce la mano fiel de Dios en cada bendición grande o pequeña.\n" +
                "Celebra hoy su bondad y deja que tu alegría sea un testimonio luminoso para quienes te rodean.",
            oracion =
              "Gracias, Señor, por tu bondad y tu amor fiel que nunca fallan; te alabo con todo mi corazón. Amén.",
            bookId = 19,
            chapter = 107,
            verse = 1,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.AGRADECIDO.label,
            versiculoTexto =
              "Estén siempre alegres. Nunca dejen de orar. Sean agradecidos en toda circunstancia, pues esta es la voluntad de Dios para ustedes, los que pertenecen a Cristo Jesús.",
            versiculoCita = "1 Tesalonicenses 5:16-18 (NTV)",
            reflexion =
              "La gratitud abre nuestros ojos a las maravillas que Dios hace cada día y protege el alma de la queja.\n" +
                "Hoy es un hermoso momento para agradecerle por su amor, tu familia y su fidelidad.",
            oracion =
              "Padre, te doy gracias en todo hoy y celebro tu amor constante sobre mi vida. Amén.",
            bookId = 52,
            chapter = 5,
            verse = 16,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.AGRADECIDO.label,
            versiculoTexto =
              "Este es el día que hizo el Señor; nos gozaremos y nos alegraremos en él.",
            versiculoCita = "Salmos 118:24 (NTV)",
            reflexion =
              "Cada amanecer es un regalo diseñado por el Creador para caminar en su propósito y disfrutar de su compañía.\n" +
                "Recibe este día con alegría, sabiendo que el Señor te acompaña en cada paso.",
            oracion =
              "Señor, me alegro y me gozo en este día que tú has hecho para mí. Amén.",
            bookId = 19,
            chapter = 118,
            verse = 24,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.AGRADECIDO.label,
            versiculoTexto =
              "Estén siempre llenos de alegría en el Señor. Lo repito: ¡alégrense!",
            versiculoCita = "Filipenses 4:4 (NTV)",
            reflexion =
              "El verdadero gozo brota de nuestra relación viva con Jesús, mucho más allá de las circunstancias.\n" +
                "Comparte esa alegría con tu familia y comunidad, recordando lo fiel que ha sido Dios contigo.",
            oracion =
              "Señor Jesús, mi corazón se llena de alegría en ti hoy por tu salvación y fidelidad. Amén.",
            bookId = 50,
            chapter = 4,
            verse = 4,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.AGRADECIDO.label,
            versiculoTexto =
              "Todo lo que es bueno y perfecto es un regalo que desciende a nosotros de parte de Dios nuestro Padre, quien creó todas las luces de los cielos. Él nunca cambia ni varía como una sombra en movimiento.",
            versiculoCita = "Santiago 1:17 (NTV)",
            reflexion =
              "Cada cosa buena que hoy disfrutas lleva la firma de un Padre celestial generoso y constante.\n" +
                "Su amor hacia ti no cambia ni fluctúa: ayer, hoy y siempre permanece fiel.",
            oracion =
              "Padre bueno, gracias por cada regalo perfecto que recibo de tu mano amorosa. Amén.",
            bookId = 59,
            chapter = 1,
            verse = 17,
            isOfflineFallback = true,
          ),
        ),
      MoodEmotion.MIEDO to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.MIEDO.label,
            versiculoTexto =
              "No tengas miedo, porque yo estoy contigo; no te desalientes, porque yo soy tu Dios. Te daré fuerzas y te ayudaré; te sostendré con mi mano derecha victoriosa.",
            versiculoCita = "Isaías 41:10 (NTV)",
            reflexion =
              "Aunque el futuro parezca incierto, no caminas sin compañía ni protección.\n" +
                "El Dios todopoderoso camina a tu lado, toma tu mano derecha y promete sostenerte frente a cualquier temor.",
            oracion =
              "Dios fiel, disipa todo temor de mi mente; confío en que tú estás conmigo y me sostienes hoy. Amén.",
            bookId = 23,
            chapter = 41,
            verse = 10,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.MIEDO.label,
            versiculoTexto =
              "Mi mandato es: ¡Sé fuerte y valiente! No tengas miedo ni te desanimes, porque el Señor tu Dios está contigo dondequiera que vayas.",
            versiculoCita = "Josué 1:9 (NTV)",
            reflexion =
              "La valentía bíblica no significa ausencia de miedo, sino avanzar sabiendo que Dios va contigo a cada lugar.\n" +
                "No estás solo frente a este reto; Su presencia te respalda en todo momento.",
            oracion =
              "Señor, dame valentía y firmeza para caminar hacia adelante confiando en tu compañía. Amén.",
            bookId = 6,
            chapter = 1,
            verse = 9,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.MIEDO.label,
            versiculoTexto =
              "Pues Dios no nos ha dado un espíritu de temor y timidez, sino de poder, amor y autodisciplina.",
            versiculoCita = "2 Timoteo 1:7 (NTV)",
            reflexion =
              "El temor intenta paralizarte, pero el Espíritu que habita en ti te llena de poder, amor y serenidad.\n" +
                "Rechaza hoy la voz de la incertidumbre y afírmate en la verdad de quien eres en Cristo.",
            oracion =
              "Espíritu Santo, lléname hoy de poder, amor y dominio propio para vencer todo temor. Amén.",
            bookId = 55,
            chapter = 1,
            verse = 7,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.MIEDO.label,
            versiculoTexto = "Pero cuando tenga miedo, en ti pondré mi confianza.",
            versiculoCita = "Salmos 56:3 (NTV)",
            reflexion =
              "Confiar en Dios es una decisión sencilla que podemos tomar justo en el instante en que aparece el miedo.\n" +
                "Cada vez que la duda toque a tu puerta, declara con fe que tu vida está segura en el Señor.",
            oracion =
              "Señor, aunque sienta temor hoy, elijo poner toda mi confianza en ti. Amén.",
            bookId = 19,
            chapter = 56,
            verse = 3,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.MIEDO.label,
            versiculoTexto =
              "Les dejo un regalo: paz en la mente y en el corazón. Y la paz que yo doy es un regalo que el mundo no puede dar. Así que no se angustien ni tengan miedo.",
            versiculoCita = "Juan 14:27 (NTV)",
            reflexion =
              "La paz de Jesús no depende de que desaparezcan las tormentas, sino de su presencia firme en la barca.\n" +
                "Recibe su abrazo hoy y permite que su calma desarme toda angustia en tu corazón.",
            oracion =
              "Jesús, recibo la paz que tú me das y entrego todo miedo en tus manos. Amén.",
            bookId = 43,
            chapter = 14,
            verse = 27,
            isOfflineFallback = true,
          ),
        ),
      MoodEmotion.ENOJADO to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENOJADO.label,
            versiculoTexto =
              "Además, «no pequen al dejar que el enojo los controle». No permitan que el sol se ponga mientras siguen enojados, porque el enojo da lugar al diablo.",
            versiculoCita = "Efesios 4:26-27 (NTV)",
            reflexion =
              "Sentir molestia o frustración es humano, pero Dios nos llama a no dejar que el enojo eche raíces en el corazón.\n" +
                "Tómate un respiro delante del Señor y entrégale lo ocurrido antes de responder o guardar rencor.",
            oracion =
              "Señor, serena mi ánimo, guarda mis palabras y no permitas que el enojo domine mi corazón. Amén.",
            bookId = 49,
            chapter = 4,
            verse = 26,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENOJADO.label,
            versiculoTexto =
              "Mis amados hermanos, quiero que entiendan lo siguiente: todos ustedes deben ser rápidos para escuchar, lentos para hablar y lentos para enojarse. El enojo humano no produce la rectitud que Dios desea.",
            versiculoCita = "Santiago 1:19-20 (NTV)",
            reflexion =
              "Cuando la frustración sube, hablar con prisa suele herir y complicar más la situación.\n" +
                "Pedirle a Dios paciencia para escuchar primero y responder con templanza protege tus relaciones y tu paz.",
            oracion =
              "Padre, hazme rápido para escuchar y lento para enojarme; dame tu templanza hoy. Amén.",
            bookId = 59,
            chapter = 1,
            verse = 19,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENOJADO.label,
            versiculoTexto =
              "La respuesta apacible desvía el enojo, pero las palabras ásperas encienden los ánimos.",
            versiculoCita = "Proverbios 15:1 (NTV)",
            reflexion =
              "Una respuesta serena y llena de gracia tiene el poder de apagar conflictos que parecían inevitables.\n" +
                "Dios puede darte la calma necesaria para responder con sabiduría incluso en momentos tensos.",
            oracion =
              "Señor, pon gracia y mansedumbre en mis labios para responder con paz y sabiduría. Amén.",
            bookId = 20,
            chapter = 15,
            verse = 1,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENOJADO.label,
            versiculoTexto =
              "¡Deja de enojarte! ¡Aplaca tu ira! No pierdas los estribos, que eso solo trae daño.",
            versiculoCita = "Salmos 37:8 (NTV)",
            reflexion =
              "Guardar frustración consume tu energía y roba el gozo de tu espíritu.\n" +
                "Soltar el enojo en oración no es justificar lo injusto, sino entregar el juicio al Dios justo y recuperar tu libertad.",
            oracion =
              "Dios justo, suelto delante de ti mi frustración y recibo la paz de tu Espíritu. Amén.",
            bookId = 19,
            chapter = 37,
            verse = 8,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENOJADO.label,
            versiculoTexto =
              "Sean comprensivos con las faltas de los demás y perdonen a todo el que los ofenda. Recuerden que el Señor los perdonó a ustedes, así que ustedes deben perdonar a otros.",
            versiculoCita = "Colosenses 3:13 (NTV)",
            reflexion =
              "Recordar cuánto nos ha perdonado Cristo suaviza la dureza de nuestro corazón cuando alguien nos decepciona.\n" +
                "Su amor nos capacita para extender gracia, perdonar y vivir en paz.",
            oracion =
              "Señor Jesús, ayúdame a perdonar con la misma gracia con la que tú me has amado. Amén.",
            bookId = 51,
            chapter = 3,
            verse = 13,
            isOfflineFallback = true,
          ),
        ),
      MoodEmotion.SABIDURIA to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.SABIDURIA.label,
            versiculoTexto =
              "Si necesitan sabiduría, pídansela a nuestro generoso Dios, y él se la dará; no los reprenderá por pedirla.",
            versiculoCita = "Santiago 1:5 (NTV)",
            reflexion =
              "No tienes que adivinar el camino correcto ni sentir vergüenza por no saber qué decidir.\n" +
                "Dios se complace en darte claridad y discernimiento oportuno cuando acudes a Él con un corazón sincero.",
            oracion =
              "Señor, ilumina mi mente con tu sabiduría, muéstrame el camino correcto y dirige mis decisiones. Amén.",
            bookId = 59,
            chapter = 1,
            verse = 5,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.SABIDURIA.label,
            versiculoTexto =
              "Confía en el Señor con todo tu corazón; no dependas de tu propio entendimiento. Busca su voluntad en todo lo que hagas, y él te mostrará cuál camino tomar.",
            versiculoCita = "Proverbios 3:5-6 (NTV)",
            reflexion =
              "Nuestra visión humana alcanza apenas unos pasos, pero Dios ve todo el panorama con amor y sabiduría perfecta.\n" +
                "Cuando lo incluyes en cada decisión, Él ordena y aclara tus caminos.",
            oracion =
              "Padre, confío en ti de todo corazón; guía mis pasos y muéstrame el camino hoy. Amén.",
            bookId = 20,
            chapter = 3,
            verse = 5,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.SABIDURIA.label,
            versiculoTexto =
              "El Señor dice: «Te guiaré por el mejor sendero para tu vida; te aconsejaré y velaré por ti».",
            versiculoCita = "Salmos 32:8 (NTV)",
            reflexion =
              "El Señor no te envía a caminar a ciegas; Él promete instruirte con su mirada amorosa puesta sobre ti.\n" +
                "Mantén tu oído atento a su Palabra y experimentarás dirección clara en el momento preciso.",
            oracion =
              "Señor, enséñame el camino que debo seguir y vela siempre por mi vida. Amén.",
            bookId = 19,
            chapter = 32,
            verse = 8,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.SABIDURIA.label,
            versiculoTexto =
              "Pídeme y te daré a conocer secretos sorprendentes que no conoces acerca de lo que está por venir.",
            versiculoCita = "Jeremías 33:3 (NTV)",
            reflexion =
              "La oración es la puerta abierta para recibir respuestas que están más allá de nuestro propio entendimiento.\n" +
                "Acércate hoy al Padre con confianza; Él escucha tu clamor y te mostrará salidas nuevas.",
            oracion =
              "Dios mío, clamo a ti hoy buscando tu respuesta y tu dirección clara para esta situación. Amén.",
            bookId = 24,
            chapter = 33,
            verse = 3,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.SABIDURIA.label,
            versiculoTexto = "Tu palabra es una lámpara que guía mis pies y una luz para mi camino.",
            versiculoCita = "Salmos 119:105 (NTV)",
            reflexion =
              "La Escritura alumbra exactamente el paso que tienes frente a ti hoy para que no tropieces en la duda.\n" +
                "Busca consejo en la Palabra de Dios y verás cómo la luz disipa la confusión.",
            oracion =
              "Señor, alumbra mis decisiones con tu Palabra y guíame con tu verdad cada día. Amén.",
            bookId = 19,
            chapter = 119,
            verse = 105,
            isOfflineFallback = true,
          ),
        ),
      MoodEmotion.ENFERMO to
        listOf(
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENFERMO.label,
            versiculoTexto =
              "Que todo lo que soy alabe al Señor; que nunca olvide todas las cosas buenas que hace por mí. Él perdona todos mis pecados y sana todas mis enfermedades.",
            versiculoCita = "Salmos 103:2-3 (NTV)",
            reflexion =
              "Dios conoce cada malestar físico y cada dolor que hoy atraviesas en tu cuerpo o en tu familia.\n" +
                "Acércate con fe al Sanador divino, confiando en que su misericordia te abraza, consuela y restaura.",
            oracion =
              "Señor, pongo mi cuerpo y mi salud en tus manos; trae tu sanidad, alivio y fortaleza sobre mí. Amén.",
            bookId = 19,
            chapter = 103,
            verse = 2,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENFERMO.label,
            versiculoTexto =
              "Pero él fue traspasado por nuestras rebeliones y aplastado por nuestros pecados. Fue golpeado para que nosotros estuviéramos en paz; fue azotado para que pudiéramos ser sanados.",
            versiculoCita = "Isaías 53:5 (NTV)",
            reflexion =
              "En la cruz, Jesús llevó nuestros dolores y nos abrió camino hacia la paz y la restauración integral.\n" +
                "Aférrate hoy a su amor, sabiendo que Él camina contigo en cada proceso de recuperación.",
            oracion =
              "Señor Jesús, gracias por tu sacrificio de amor; descansa tu mano sanadora sobre mi vida hoy. Amén.",
            bookId = 23,
            chapter = 53,
            verse = 5,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENFERMO.label,
            versiculoTexto =
              "Oh Señor, si tú me sanas, seré verdaderamente sano; si tú me salvas, seré verdaderamente salvo. ¡Mis alabanzas son solo para ti!",
            versiculoCita = "Jeremías 17:14 (NTV)",
            reflexion =
              "Una oración sencilla y honesta llega directo al corazón de Dios.\n" +
                "Aunque el dolor te haga sentir vulnerable, tu fe puesta en el Señor es una fuente segura de aliento y esperanza.",
            oracion =
              "Sáname, Señor, y fortaléceme en este tiempo de debilidad; en ti pongo toda mi esperanza. Amén.",
            bookId = 24,
            chapter = 17,
            verse = 14,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENFERMO.label,
            versiculoTexto =
              "El Señor los cuida cuando están enfermos y les devuelve la salud.",
            versiculoCita = "Salmos 41:3 (NTV)",
            reflexion =
              "En las horas más largas de reposo o malestar, el Señor mismo se sienta junto a tu cama para sostenerte.\n" +
                "No atraviesas la enfermedad en soledad: Su tierno cuidado te envuelve y te da paz.",
            oracion =
              "Padre amado, susténtame en este momento de dolor y lléname de tu paz y consuelo. Amén.",
            bookId = 19,
            chapter = 41,
            verse = 3,
            isOfflineFallback = true,
          ),
          PastoralWordResult(
            emotionLabel = MoodEmotion.ENFERMO.label,
            versiculoTexto =
              "¿Alguno está enfermo? Que llame a los ancianos de la iglesia, para que vengan y oren por él... Una oración ofrecida con fe sanará al enfermo, y el Señor hará que se recupere.",
            versiculoCita = "Santiago 5:14-15 (NTV)",
            reflexion =
              "Dios diseñó a la iglesia como una familia que ora unida por los momentos difíciles.\n" +
                "No dudes en pedir oración en Lazos de amor; creemos que el Señor escucha la oración de fe y levanta al que está caído.",
            oracion =
              "Señor, unimos nuestra fe pidiendo tu toque de sanidad y que levantes mi vida con vigor. Amén.",
            bookId = 59,
            chapter = 5,
            verse = 14,
            isOfflineFallback = true,
          ),
        ),
    )

  private val forgivenessPool: List<PastoralWordResult> =
    listOf(
      PastoralWordResult(
        emotionLabel = "Perdón y Gracia",
        versiculoTexto =
          "Pero si confesamos nuestros pecados a Dios, él es fiel y justo para perdonarnos nuestros pecados y limpiarnos de toda maldad.",
        versiculoCita = "1 Juan 1:9 (NTV)",
        reflexion =
          "En Cristo no hay culpa demasiado pesada ni error que supere su gracia.\n" +
            "Cuando te acercas con un corazón sincero, Dios perdona por completo, limpia tu conciencia y te da un nuevo comienzo hoy.",
        oracion =
          "Señor, confieso mis faltas delante de ti; gracias por tu perdón fiel y por limpiar hoy mi corazón. Amén.",
        bookId = 62,
        chapter = 1,
        verse = 9,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Perdón y Gracia",
        versiculoTexto =
          "Por el contrario, sean amables unos con otros, sean de buen corazón, y perdónense unos a otros, tal como Dios los ha perdonado a ustedes por medio de Cristo.",
        versiculoCita = "Efesios 4:32 (NTV)",
        reflexion =
          "Perdonar no borra lo que dolió, pero rompe la cadena que nos ata al rencor.\n" +
            "Al recordar cuánto nos perdonó Cristo, su Espíritu nos capacita para soltar la herida y elegir la paz.",
        oracion =
          "Padre, derrama tu misericordia en mí para perdonar de corazón, así como tú me has perdonado en Cristo. Amén.",
        bookId = 49,
        chapter = 4,
        verse = 32,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Perdón y Gracia",
        versiculoTexto =
          "Llevó nuestros pecados tan lejos de nosotros como está el oriente del occidente.",
        versiculoCita = "Salmos 103:12 (NTV)",
        reflexion =
          "Cuando Dios perdona, no guarda una lista para reprocharte mañana.\n" +
            "Él aleja nuestras fallas tan lejos como el oriente del occidente, abrazándote con misericordia de Padre.",
        oracion =
          "Gracias, Padre bueno, porque tu perdón es completo y en ti encuentro paz para seguir adelante. Amén.",
        bookId = 19,
        chapter = 103,
        verse = 12,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Perdón y Gracia",
        versiculoTexto =
          "Sean comprensivos con las faltas de los demás y perdonen a todo el que los ofenda. Recuerden que el Señor los perdonó a ustedes, así que ustedes deben perdonar a otros.",
        versiculoCita = "Colosenses 3:13 (NTV)",
        reflexion =
          "Sanar una relación herida comienza cuando permitimos que el amor de Jesús sea más grande que el orgullo.\n" +
            "Pídele hoy al Señor la gracia para dar el paso hacia el perdón y recuperar la libertad interior.",
        oracion =
          "Señor Jesús, ayúdame a soltar toda queja y a extender el mismo perdón que he recibido de ti. Amén.",
        bookId = 51,
        chapter = 3,
        verse = 13,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Perdón y Gracia",
        versiculoTexto =
          "«Vengan ahora. Vamos a resolver este asunto —dice el Señor—. Aunque sus pecados sean como la escarlata, yo los haré tan blancos como la nieve».",
        versiculoCita = "Isaías 1:18 (NTV)",
        reflexion =
          "Dios te invita a acercarte sin miedo ni vergüenza para restaurar tu vida.\n" +
            "Su gracia transforma por completo el corazón arrepentido y devuelve la pureza y la paz.",
        oracion =
          "Señor, acudo a tu llamado con humildad; renueva mi corazón y lléname de tu gracia hoy. Amén.",
        bookId = 23,
        chapter = 1,
        verse = 18,
        isOfflineFallback = true,
      ),
    )

  private val familyPool: List<PastoralWordResult> =
    listOf(
      PastoralWordResult(
        emotionLabel = "Familia y Hogar",
        versiculoTexto =
          "Elijan hoy a quién servirán... En cuanto a mí y a mi familia, nosotros serviremos al Señor.",
        versiculoCita = "Josué 24:15 (NTV)",
        reflexion =
          "Dios ama profundamente a tu familia y quiere ser el fundamento firme de tu hogar.\n" +
            "Aun en medio de retos o diferencias, entregar tu casa al cuidado del Señor trae dirección, unidad y esperanza.",
        oracion =
          "Señor, te entrego hoy a mi familia y nuestro hogar; sé tú el centro de nuestra casa y guárdanos en tu amor. Amén.",
        bookId = 6,
        chapter = 24,
        verse = 15,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Familia y Hogar",
        versiculoTexto =
          "Sobre todo, vístanse de amor, lo cual nos une a todos en perfecta armonía.",
        versiculoCita = "Colosenses 3:14 (NTV)",
        reflexion =
          "Lo que mantiene unida a una familia en tiempos difíciles no es la perfección, sino el amor paciente de Cristo.\n" +
            "Hoy puedes ser un instrumento de paz, diálogo y ternura dentro de tu propio hogar.",
        oracion =
          "Padre amado, vísteme de tu amor y paciencia para cuidar y edificar a cada miembro de mi familia. Amén.",
        bookId = 51,
        chapter = 3,
        verse = 14,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Familia y Hogar",
        versiculoTexto = "Una casa se edifica con sabiduría y se fortalece por medio del buen juicio.",
        versiculoCita = "Proverbios 24:3 (NTV)",
        reflexion =
          "Cada decisión tomada con sabiduría de Dios fortalece los cimientos de tu familia.\n" +
            "Pídele hoy prudencia en tus palabras y calma en tus pasos para guiar tu hogar con paz.",
        oracion =
          "Dios de sabiduría, enséñame a edificar mi casa con palabras de vida, respeto y prudencia. Amén.",
        bookId = 20,
        chapter = 24,
        verse = 3,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Familia y Hogar",
        versiculoTexto =
          "¡Qué alegría para los que temen al Señor, todos los que siguen sus caminos! Gozarás del fruto de tu trabajo. ¡Qué feliz y próspero serás!",
        versiculoCita = "Salmos 128:1-2 (NTV)",
        reflexion =
          "Caminar de la mano de Dios trae bendición real sobre tu mesa, tu trabajo y los tuyos.\n" +
            "No te desanimes: el Señor ve tus esfuerzos por tu familia y cuida el futuro de quienes amas.",
        oracion =
          "Señor, bendice a mi familia, nuestro sustento y nuestros caminos; danos tu paz en el hogar. Amén.",
        bookId = 19,
        chapter = 128,
        verse = 1,
        isOfflineFallback = true,
      ),
      PastoralWordResult(
        emotionLabel = "Familia y Hogar",
        versiculoTexto = "Ellos le contestaron: «Cree en el Señor Jesús y serás salvo, junto con todos los de tu casa».",
        versiculoCita = "Hechos 16:31 (NTV)",
        reflexion =
          "Tu fe y tus oraciones por tu familia tienen un valor inmenso delante de Dios.\n" +
            "Nunca dejes de orar por los tuyos: el Señor sigue obrando salvación, restauración y vida en cada hogar.",
        oracion =
          "Señor Jesús, pongo a cada persona de mi casa en tus manos; obra salvación, paz y unidad entre nosotros. Amén.",
        bookId = 44,
        chapter = 16,
        verse = 31,
        isOfflineFallback = true,
      ),
    )

  private val IRA_WORD_REGEX = Regex("\\bira\\b")

  fun forEmotion(
    emotion: MoodEmotion?,
    customText: String,
    excludeCitation: String? = null,
    recentCitations: Set<String> = emptySet(),
  ): PastoralWordResult {
    val pool =
      if (customText.isNotBlank()) {
        resolvePoolForCustomText(customText)
      } else if (emotion != null) {
        fallbackPoolByEmotion[emotion] ?: fallbackPoolByEmotion.getValue(MoodEmotion.SABIDURIA)
      } else {
        fallbackPoolByEmotion.getValue(MoodEmotion.SABIDURIA)
      }

    val normalizedExclude = excludeCitation?.trim()?.takeIf { it.isNotEmpty() }
    val normalizedRecents = recentCitations.map { it.trim().lowercase() }.toSet()

    val nonExcluded =
      if (normalizedExclude == null) {
        pool
      } else {
        pool.filterNot { it.versiculoCita.equals(normalizedExclude, ignoreCase = true) }
      }

    if (nonExcluded.isEmpty()) {
      return pool.first()
    }

    val freshCandidate =
      nonExcluded.firstOrNull { it.versiculoCita.lowercase() !in normalizedRecents }
    if (freshCandidate != null) {
      return freshCandidate
    }

    if (normalizedExclude != null) {
      val currentIndex =
        pool.indexOfFirst { it.versiculoCita.equals(normalizedExclude, ignoreCase = true) }
      if (currentIndex >= 0) {
        return pool[(currentIndex + 1) % pool.size]
      }
    }

    return nonExcluded.first()
  }

  fun allVersesFor(emotion: MoodEmotion): List<PastoralWordResult> =
    fallbackPoolByEmotion[emotion].orEmpty()

  fun inferEmotionFromText(raw: String): MoodEmotion {
    val text = BibleSearchNormalizer.normalize(raw)
    return when {
      listOf("enoj", "frustr", "rabia", "molest", "coraje", "furor", "rencor", "pele").any {
        it in text
      } || IRA_WORD_REGEX.containsMatchIn(text) -> MoodEmotion.ENOJADO
      listOf("enferm", "dolor", "salud", "hospital", "fiebre", "sanidad", "medic", "operac").any {
        it in text
      } -> MoodEmotion.ENFERMO
      listOf("triste", "desanim", "llor", "solo", "sola", "deprim", "duelo", "pena", "vacio").any {
        it in text
      } -> MoodEmotion.TRISTE
      listOf("miedo", "temor", "incertid", "asust", "panico").any { it in text } -> MoodEmotion.MIEDO
      listOf("cansad", "agotad", "sin fuerzas", "debil", "fatig", "exhaust", "sueno").any {
        it in text
      } -> MoodEmotion.CANSADO
      listOf("ansios", "preocup", "estres", "nervios", "angusti", "abrumad").any { it in text } ->
        MoodEmotion.ANSIOSO
      listOf("gracia", "agradec", "feliz", "alegr", "content", "bendec", "gozo").any {
        it in text
      } -> MoodEmotion.AGRADECIDO
      else -> MoodEmotion.SABIDURIA
    }
  }

  private fun resolvePoolForCustomText(raw: String): List<PastoralWordResult> {
    val text = BibleSearchNormalizer.normalize(raw)
    return when {
      listOf("perdon", "culpa", "arrepent", "pecad", "reconcili", "disculp").any { it in text } ->
        forgivenessPool
      listOf("enoj", "frustr", "rabia", "molest", "coraje", "furor", "rencor").any {
        it in text
      } || IRA_WORD_REGEX.containsMatchIn(text) -> fallbackPoolByEmotion.getValue(MoodEmotion.ENOJADO)
      listOf("enferm", "dolor", "salud", "hospital", "fiebre", "sanidad", "medic", "operac").any {
        it in text
      } -> fallbackPoolByEmotion.getValue(MoodEmotion.ENFERMO)
      listOf("triste", "desanim", "llor", "solo", "sola", "deprim", "duelo", "pena", "vacio").any {
        it in text
      } -> fallbackPoolByEmotion.getValue(MoodEmotion.TRISTE)
      listOf("miedo", "temor", "incertid", "asust", "panico").any { it in text } ->
        fallbackPoolByEmotion.getValue(MoodEmotion.MIEDO)
      listOf("cansad", "agotad", "sin fuerzas", "debil", "fatig", "exhaust", "sueno").any {
        it in text
      } -> fallbackPoolByEmotion.getValue(MoodEmotion.CANSADO)
      listOf("ansios", "preocup", "estres", "nervios", "angusti", "abrumad").any { it in text } ->
        fallbackPoolByEmotion.getValue(MoodEmotion.ANSIOSO)
      listOf("gracia", "agradec", "feliz", "alegr", "content", "bendec", "gozo").any {
        it in text
      } -> fallbackPoolByEmotion.getValue(MoodEmotion.AGRADECIDO)
      listOf("famili", "hogar", "casa", "espos", "hij", "matrimon", "padres", "mama", "papa").any {
        it in text
      } -> familyPool
      else -> fallbackPoolByEmotion.getValue(MoodEmotion.SABIDURIA)
    }
  }
}
