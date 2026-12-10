package com.example.model

import java.util.Calendar
import java.util.Locale

data class DailyReflection(
  val id: Int,
  val theme: String,
  val verseText: String,
  val verseReference: String,
  val bookId: Int,
  val chapter: Int,
  val verseNumber: Int,
  val reflectionTitle: String,
  val reflectionBody: String,
  val prayer: String,
)

object DailyReflectionCatalog {
  private val spanishDays =
    mapOf(
      Calendar.SUNDAY to "Domingo",
      Calendar.MONDAY to "Lunes",
      Calendar.TUESDAY to "Martes",
      Calendar.WEDNESDAY to "Miércoles",
      Calendar.THURSDAY to "Jueves",
      Calendar.FRIDAY to "Viernes",
      Calendar.SATURDAY to "Sábado",
    )

  private val spanishMonths =
    listOf(
      "enero",
      "febrero",
      "marzo",
      "abril",
      "mayo",
      "junio",
      "julio",
      "agosto",
      "septiembre",
      "octubre",
      "noviembre",
      "diciembre",
    )

  val reflections: List<DailyReflection> =
    listOf(
      DailyReflection(
        id = 1,
        theme = "Gratitud y Gozo",
        verseText = "Este es el día que hizo el Señor; nos gozaremos y nos alegraremos en él.",
        verseReference = "Salmos 118:24 (NTV)",
        bookId = 19,
        chapter = 118,
        verseNumber = 24,
        reflectionTitle = "Un regalo llamado hoy",
        reflectionBody =
          "Cada amanecer es una oportunidad nueva diseñada por Dios. Aun cuando haya retos pendientes, elegir el gozo en Su presencia transforma la manera en que caminamos y nos recuerda que Él ya va delante de nosotros.",
        prayer = "Señor, gracias por este día que Tú hiciste. Llena mi corazón de gratitud y alegría en Ti.",
      ),
      DailyReflection(
        id = 2,
        theme = "Dirección y Confianza",
        verseText =
          "Confía en el Señor con todo tu corazón; no dependas de tu propio entendimiento. Busca su voluntad en todo lo que hagas, y él te mostrará cuál camino tomar.",
        verseReference = "Proverbios 3:5-6 (NTV)",
        bookId = 20,
        chapter = 3,
        verseNumber = 5,
        reflectionTitle = "Pasos guiados por Dios",
        reflectionBody =
          "No tenemos que descifrar todo por nuestra propia cuenta. Cuando entregamos nuestras decisiones y planes al Señor con humildad, Él aclara el camino y ordena nuestros pasos en Su tiempo perfecto.",
        prayer = "Padre, hoy decido confiar en Ti por encima de mis propios pensamientos. Guía cada paso que dé.",
      ),
      DailyReflection(
        id = 3,
        theme = "Cuidado Pastoral",
        verseText = "El Señor es mi pastor; tengo todo lo que necesito.",
        verseReference = "Salmos 23:1 (NTV)",
        bookId = 19,
        chapter = 23,
        verseNumber = 1,
        reflectionTitle = "Descanso en el Buen Pastor",
        reflectionBody =
          "Saber quién cuida nuestra vida trae quietud al alma. Nuestro Pastor conoce cada necesidad espiritual, emocional y material antes de que la expresemos, y Su fidelidad nunca llega tarde.",
        prayer = "Buen Pastor, descanso en Tu cuidado hoy y confío en que nada bueno me faltará bajo Tu guía.",
      ),
      DailyReflection(
        id = 4,
        theme = "Fortaleza en Cristo",
        verseText = "Pues todo lo puedo hacer por medio de Cristo, quien me da las fuerzas.",
        verseReference = "Filipenses 4:13 (NTV)",
        bookId = 50,
        chapter = 4,
        verseNumber = 13,
        reflectionTitle = "Fuerza que viene de lo alto",
        reflectionBody =
          "Las responsabilidades de la vida a veces superan nuestra energía humana, pero la fuerza del creyente nace de su unión con Cristo. Donde terminan tus fuerzas, comienza Su poder sostenedor.",
        prayer = "Señor Jesús, renueva hoy mis fuerzas. Contigo puedo avanzar con firmeza y paz.",
      ),
      DailyReflection(
        id = 5,
        theme = "Paz Verdadera",
        verseText =
          "No se preocupen por nada; en cambio, oren por todo. Díganle a Dios lo que necesitan y denle gracias por todo lo que él ha hecho.",
        verseReference = "Filipenses 4:6 (NTV)",
        bookId = 50,
        chapter = 4,
        verseNumber = 6,
        reflectionTitle = "Cambia la preocupación por oración",
        reflectionBody =
          "La ansiedad intenta robarnos el presente con temores del mañana. Dios nos invita a llevar cada carga en oración y gratitud, sabiendo que Su paz cuidará nuestros pensamientos y emociones.",
        prayer = "Dios de paz, pongo en Tus manos lo que hoy me inquieta y recibo Tu tranquilidad.",
      ),
      DailyReflection(
        id = 6,
        theme = "Valentía y Fe",
        verseText =
          "Mi mandato es: ¡Sé fuerte y valiente! No tengas miedo ni te desanimes, porque el Señor tu Dios está contigo dondequiera que vayas.",
        verseReference = "Josué 1:9 (NTV)",
        bookId = 6,
        chapter = 1,
        verseNumber = 9,
        reflectionTitle = "Nunca caminas solo",
        reflectionBody =
          "La valentía cristiana no consiste en no sentir temor, sino en recordar la promesa de la compañía continua de Dios. En casa, en el trabajo y en cada desafío, Su presencia te respalda.",
        prayer = "Señor, dame valentía para enfrentar este día sabiendo que Tú vas conmigo a dondequiera que vaya.",
      ),
      DailyReflection(
        id = 7,
        theme = "Misericordia Renovada",
        verseText =
          "¡El fiel amor del Señor nunca se acaba! Sus misericordias jamás terminan. Grande es su fidelidad; sus misericordias son nuevas cada mañana.",
        verseReference = "Lamentaciones 3:22-23 (NTV)",
        bookId = 25,
        chapter = 3,
        verseNumber = 22,
        reflectionTitle = "Misericordias nuevas hoy",
        reflectionBody =
          "Los errores o cargas de ayer no definen este día. La fidelidad de Dios amanece intacta y Su gracia nos alcanza cada mañana para empezar de nuevo con esperanza.",
        prayer = "Gracias, Padre, porque Tu misericordia es nueva hoy y Tu fidelidad permanece para siempre.",
      ),
      DailyReflection(
        id = 8,
        theme = "Renovación Espiritual",
        verseText =
          "En cambio, los que confían en el Señor encontrarán nuevas fuerzas; volarán alto, como con alas de águila. Correrán y no se cansarán; caminarán y no desmayarán.",
        verseReference = "Isaías 40:31 (NTV)",
        bookId = 23,
        chapter = 40,
        verseNumber = 31,
        reflectionTitle = "Confiar en Dios renueva el alma",
        reflectionBody =
          "Esperar en el Señor no es pasividad, sino confianza activa. Cuando detenemos la prisa para buscar Su rostro, recibimos un vigor interior que nos permite seguir adelante sin rendirnos.",
        prayer = "Espíritu Santo, enséñame a esperar en Ti y renueva hoy mi ánimo y mis fuerzas.",
      ),
      DailyReflection(
        id = 9,
        theme = "Propósito y Esperanza",
        verseText =
          "Y sabemos que Dios hace que todas las cosas cooperen para el bien de quienes lo aman y son llamados según el propósito que él tiene para ellos.",
        verseReference = "Romanos 8:28 (NTV)",
        bookId = 45,
        chapter = 8,
        verseNumber = 28,
        reflectionTitle = "Todo coopera para bien",
        reflectionBody =
          "Incluso las etapas difíciles están bajo la soberanía amorosa de Dios. Él sabe tejer tanto nuestras alegrías como nuestras pruebas para formar el carácter de Cristo en nosotros.",
        prayer = "Señor, ayúdame a confiar en Tu propósito aun en lo que hoy no comprendo del todo.",
      ),
      DailyReflection(
        id = 10,
        theme = "Luz en el Camino",
        verseText = "Tu palabra es una lámpara que guía mis pies y una luz para mi camino.",
        verseReference = "Salmos 119:105 (NTV)",
        bookId = 19,
        chapter = 119,
        verseNumber = 105,
        reflectionTitle = "Claridad paso a paso",
        reflectionBody =
          "Una lámpara ilumina el siguiente paso, no todo el trayecto lejano. La Escritura nos da la sabiduría justa que necesitamos hoy para honrar a Dios en cada decisión cotidiana.",
        prayer = "Abre mi entendimiento, Señor, para amar Tu Palabra y caminar en Tu luz.",
      ),
      DailyReflection(
        id = 11,
        theme = "Descanso en Jesús",
        verseText =
          "Luego dijo Jesús: «Vengan a mí todos los que están cansados y llevan cargas pesadas, y yo les daré descanso».",
        verseReference = "Mateo 11:28 (NTV)",
        bookId = 40,
        chapter = 11,
        verseNumber = 28,
        reflectionTitle = "Una invitación al descanso",
        reflectionBody =
          "Jesús no exige que resolvamos nuestras cargas antes de acercarnos a Él. Al contrario, nos llama tal como estamos para cambiar nuestro agotamiento por Su paz y descanso.",
        prayer = "Jesús, hoy vengo a Ti con mis cargas. Recibo el descanso que solo Tú puedes dar.",
      ),
      DailyReflection(
        id = 12,
        theme = "Presencia y Ayuda",
        verseText =
          "No tengas miedo, porque yo estoy contigo; no te desalientes, porque yo soy tu Dios. Te daré fuerzas y te ayudaré; te sostendré con mi mano derecha victoriosa.",
        verseReference = "Isaías 41:10 (NTV)",
        bookId = 23,
        chapter = 41,
        verseNumber = 10,
        reflectionTitle = "Sostenidos por Su mano",
        reflectionBody =
          "Cuatro promesas firmes brillan en este versículo: Dios está contigo, es tu Dios, te fortalece y te sostiene. No hay circunstancia tan grande que supere el brazo fiel del Todopoderoso.",
        prayer = "Señor, tómame de Tu mano hoy y disipa cualquier temor de mi corazón.",
      ),
      DailyReflection(
        id = 13,
        theme = "Sabiduría Divina",
        verseText =
          "Si necesitan sabiduría, pídansela a nuestro generoso Dios, y él se la dará; no los reprenderá por pedirla.",
        verseReference = "Santiago 1:5 (NTV)",
        bookId = 59,
        chapter = 1,
        verseNumber = 5,
        reflectionTitle = "Pide sabiduría con confianza",
        reflectionBody =
          "Ante preguntas complejas sobre la familia, el trabajo o el servicio, Dios promete responder con generosidad. Acercarnos a pedir consejo celestial es siempre la mejor decisión.",
        prayer = "Padre celestial, dame hoy Tu sabiduría para hablar, decidir y amar como Tú deseas.",
      ),
      DailyReflection(
        id = 14,
        theme = "Protección y Refugio",
        verseText =
          "Los que viven al amparo del Altísimo encontrarán descanso a la sombra del Todopoderoso.",
        verseReference = "Salmos 91:1 (NTV)",
        bookId = 19,
        chapter = 91,
        verseNumber = 1,
        reflectionTitle = "Habitar en Su presencia",
        reflectionBody =
          "La protección más segura no es un lugar físico, sino permanecer en comunión cercana con Dios. Cuando hacemos de Su presencia nuestro hogar diario, caminamos bajo Su cobertura.",
        prayer = "Altísimo Dios, haz de Tu presencia mi refugio seguro hoy para mí y para toda mi familia.",
      ),
      DailyReflection(
        id = 15,
        theme = "Amor de Dios",
        verseText =
          "Pues Dios amó tanto al mundo que dio a su único Hijo, para que todo el que crea en él no se pierda, sino que tenga vida eterna.",
        verseReference = "Juan 3:16 (NTV)",
        bookId = 43,
        chapter = 3,
        verseNumber = 16,
        reflectionTitle = "Un amor inagotable",
        reflectionBody =
          "El centro del evangelio es un amor que se entrega. Recordar cuánto nos amó Dios en Cristo nos recuerda nuestro verdadero valor y nos impulsa a compartir ese mismo amor con otros.",
        prayer = "Gracias, Señor Jesús, por amarme y dar Tu vida por mí. Ayúdame a reflejar Tu amor hoy.",
      ),
      DailyReflection(
        id = 16,
        theme = "Buscar Primero a Dios",
        verseText =
          "Busquen el reino de Dios por encima de todo lo demás y lleven una vida justa, y él les dará todo lo que necesiten.",
        verseReference = "Mateo 6:33 (NTV)",
        bookId = 40,
        chapter = 6,
        verseNumber = 33,
        reflectionTitle = "Prioridades en orden",
        reflectionBody =
          "Cuando ponemos el reino de Dios en primer lugar, todo lo demás encuentra su equilibrio. Él conoce nuestras necesidades cotidianas y promete cuidar de quienes lo honran primero.",
        prayer = "Señor, ordena mis prioridades hoy para que Tú seas siempre lo primero en mi vida.",
      ),
      DailyReflection(
        id = 17,
        theme = "Gozo y Fortaleza",
        verseText = "No se desalienten ni estén tristes, porque el gozo del Señor es su fuerza.",
        verseReference = "Nehemías 8:10 (NTV)",
        bookId = 16,
        chapter = 8,
        verseNumber = 10,
        reflectionTitle = "La fuerza del gozo en Dios",
        reflectionBody =
          "La alegría espiritual no depende de que todo sea perfecto alrededor, sino de la certeza de que Dios es bueno y Su Palabra es viva. Ese gozo levanta el ánimo en medio del esfuerzo.",
        prayer = "Llena mi hogar de Tu gozo, Señor, y hazlo nuestra fortaleza en esta jornada.",
      ),
      DailyReflection(
        id = 18,
        theme = "Caminar por Fe",
        verseText =
          "La fe demuestra la realidad de lo que esperamos; es la evidencia de las cosas que no podemos ver.",
        verseReference = "Hebreos 11:1 (NTV)",
        bookId = 58,
        chapter = 11,
        verseNumber = 1,
        reflectionTitle = "Creer antes de ver",
        reflectionBody =
          "La fe bíblica descansa en el carácter fiel de quien hizo la promesa. Aun cuando todavía no veamos la respuesta completa, podemos caminar con firmeza sabiendo que Dios cumple Su Palabra.",
        prayer = "Señor, aumenta mi fe hoy para creer en Tus promesas por encima de lo que ven mis ojos.",
      ),
      DailyReflection(
        id = 19,
        theme = "Entregar la Ansiedad",
        verseText = "Pongan todas sus preocupaciones y ansiedades en las manos de Dios, porque él cuida de ustedes.",
        verseReference = "1 Pedro 5:7 (NTV)",
        bookId = 60,
        chapter = 5,
        verseNumber = 7,
        reflectionTitle = "Él cuida de ti",
        reflectionBody =
          "Dios no solo escucha nuestras oraciones: se interesa personalmente por nuestro bienestar. Soltar la preocupación en Sus manos es un acto diario de confianza en Su amor paternal.",
        prayer = "Padre, hoy suelto en Tus manos toda preocupación porque sé que Tú cuidas de mí.",
      ),
      DailyReflection(
        id = 20,
        theme = "Fruto del Espíritu",
        verseText =
          "En cambio, la clase de fruto que el Espíritu produce en nuestra vida es: amor, alegría, paz, paciencia, gentileza, bondad, fidelidad, humildad y control propio.",
        verseReference = "Gálatas 5:22-23 (NTV)",
        bookId = 48,
        chapter = 5,
        verseNumber = 22,
        reflectionTitle = "Carácter cultivado en Él",
        reflectionBody =
          "Como un buen árbol junto al agua, el Espíritu Santo produce en nosotros virtudes que bendicen a nuestra familia e iglesia. Cada interacción de hoy es ocasión para mostrar paciencia y bondad.",
        prayer = "Espíritu Santo, cultiva hoy en mí Tu amor, paz y paciencia hacia quienes me rodean.",
      ),
      DailyReflection(
        id = 21,
        theme = "Palabra que Transforma",
        verseText =
          "Estudia constantemente este libro de instrucción. Medita en él de día y de noche para asegurarte de obedecer todo lo que allí está escrito.",
        verseReference = "Josué 1:8 (NTV)",
        bookId = 6,
        chapter = 1,
        verseNumber = 8,
        reflectionTitle = "Meditar para obedecer",
        reflectionBody =
          "Leer y recordar la Escritura durante el día alinea nuestro corazón con el corazón de Dios. Cuando Su Palabra habita en nosotros, nuestras palabras y acciones reflejan sabiduría.",
        prayer = "Señor, guarda Tu Palabra en mi mente y en mi corazón para ponerla por obra hoy.",
      ),
      DailyReflection(
        id = 22,
        theme = "Paz del Corazón",
        verseText =
          "¡Tú guardarás en perfecta paz a todos los que confían en ti, a todos los que concentran en ti sus pensamientos!",
        verseReference = "Isaías 26:3 (NTV)",
        bookId = 23,
        chapter = 26,
        verseNumber = 3,
        reflectionTitle = "Mente enfocada en Dios",
        reflectionBody =
          "Aquello en lo que fijamos nuestros pensamientos moldea nuestra paz interior. Perseverar pensando en la bondad y grandeza de Dios aquieta la tormenta de los pensamientos apresurados.",
        prayer = "Guarda mi mente en Tu perfecta paz, Señor, enfocada en Tu fidelidad.",
      ),
      DailyReflection(
        id = 23,
        theme = "Esperanza Viva",
        verseText =
          "Pues yo sé los planes que tengo para ustedes —dice el Señor—. Son planes para lo bueno y no para lo malo, para darles un futuro y una esperanza.",
        verseReference = "Jeremías 29:11 (NTV)",
        bookId = 24,
        chapter = 29,
        verseNumber = 11,
        reflectionTitle = "Planes de paz y futuro",
        reflectionBody =
          "Dios mira nuestra historia completa con amor. Sus planes no están improvisados; están llenos de paz, propósito y esperanza para quienes buscan Su rostro de todo corazón.",
        prayer = "Padre bueno, gracias porque Tus planes para mí son de bien y esperanza.",
      ),
      DailyReflection(
        id = 24,
        theme = "Perseverar en el Bien",
        verseText =
          "Así que no nos cansemos de hacer el bien. A su debido tiempo, cosecharemos numerosas bendiciones si no nos damos por vencidos.",
        verseReference = "Gálatas 6:9 (NTV)",
        bookId = 48,
        chapter = 6,
        verseNumber = 9,
        reflectionTitle = "Cada semilla cuenta",
        reflectionBody =
          "A veces servimos, oramos y sembramos amor sin ver resultados inmediatos. La promesa de Dios es segura: ninguna obra hecha con amor en Su nombre se pierde; a su tiempo dará fruto.",
        prayer = "Señor, dame perseverancia para seguir haciendo el bien con alegría y sin rendirme.",
      ),
      DailyReflection(
        id = 25,
        theme = "Oración y Respuesta",
        verseText =
          "Pídeme y te daré a conocer secretos sorprendentes que no conoces acerca de lo que está por venir.",
        verseReference = "Jeremías 33:3 (NTV)",
        bookId = 24,
        chapter = 33,
        verseNumber = 3,
        reflectionTitle = "La puerta abierta de la oración",
        reflectionBody =
          "El Dios creador del universo nos invita personalmente a hablarle con sinceridad. La oración no es un monólogo vacío, sino un encuentro vivo donde Él responde y revela Su voluntad.",
        prayer = "Hoy clamo a Ti, Señor, confiado en que me escuchas y respondes conforme a Tu voluntad.",
      ),
      DailyReflection(
        id = 26,
        theme = "Fidelidad de Dios",
        verseText =
          "El Señor es mi fortaleza y mi escudo; confío en él con todo mi corazón. Me da su ayuda y mi corazón se llena de alegría; prorrumpo en canciones de acción de gracias.",
        verseReference = "Salmos 28:7 (NTV)",
        bookId = 19,
        chapter = 28,
        verseNumber = 7,
        reflectionTitle = "Fortaleza y cántico",
        reflectionBody =
          "Cuando miramos atrás y recordamos cuántas veces Dios nos ha ayudado, la alabanza brota de manera natural. Él sigue siendo hoy nuestra defensa y nuestra fuerza.",
        prayer = "Te alabo, Señor, porque has sido mi fortaleza y mi escudo en todo tiempo.",
      ),
      DailyReflection(
        id = 27,
        theme = "Luz del Mundo",
        verseText =
          "Ustedes son la luz del mundo, como una ciudad en lo alto de una colina que no puede esconderse.",
        verseReference = "Mateo 5:14 (NTV)",
        bookId = 40,
        chapter = 5,
        verseNumber = 14,
        reflectionTitle = "Llamados a brillar",
        reflectionBody =
          "En nuestra familia, vecindario y comunidad en Toluca, Dios nos ha puesto para reflejar la luz de Cristo. Un gesto de amabilidad, perdón o servicio puede iluminar el día de alguien más.",
        prayer = "Señor, haz que hoy mi vida refleje Tu luz y bendiga a quienes estén cerca de mí.",
      ),
      DailyReflection(
        id = 28,
        theme = "Paz de Cristo",
        verseText =
          "Les dejo un regalo: paz en la mente y en el corazón. Y la paz que yo doy es un regalo que el mundo no puede dar. Así que no se angustien ni tengan miedo.",
        verseReference = "Juan 14:27 (NTV)",
        bookId = 43,
        chapter = 14,
        verseNumber = 27,
        reflectionTitle = "Una paz diferente",
        reflectionBody =
          "La paz que ofrece el mundo es frágil porque depende de circunstancias externas. La paz de Jesús habita en lo profundo del alma y permanece firme incluso en días inciertos.",
        prayer = "Señor Jesús, recibo Tu paz hoy y echo fuera de mi corazón toda inquietud y miedo.",
      ),
      DailyReflection(
        id = 29,
        theme = "Gracia Suficiente",
        verseText =
          "Cada vez él me dijo: «Mi gracia es todo lo que necesitas; mi poder actúa mejor en la debilidad».",
        verseReference = "2 Corintios 12:9 (NTV)",
        bookId = 47,
        chapter = 12,
        verseNumber = 9,
        reflectionTitle = "Suficiente en toda debilidad",
        reflectionBody =
          "No tenemos que aparentar ser invencibles. Reconocer nuestras limitaciones delante de Dios abre espacio para que la gracia y el poder de Cristo se manifiesten con claridad en nuestra vida.",
        prayer = "Gracias, Señor, porque Tu gracia me basta hoy y Tu poder sostiene mi debilidad.",
      ),
      DailyReflection(
        id = 30,
        theme = "Comunión y Unidad",
        verseText =
          "¡Qué maravilloso y agradable es cuando los hermanos conviven en armonía!",
        verseReference = "Salmos 133:1 (NTV)",
        bookId = 19,
        chapter = 133,
        verseNumber = 1,
        reflectionTitle = "El valor de la familia en la fe",
        reflectionBody =
          "No fuimos diseñados para caminar la fe en aislamiento. Reunirnos como iglesia y en Casas de Paz fortalece el alma, multiplica la oración y manifiesta la bendición de Dios.",
        prayer = "Bendice a nuestra iglesia y Casas de Paz, Señor, y guárdanos unidos en Tu amor.",
      ),
      DailyReflection(
        id = 31,
        theme = "Firmeza en la Roca",
        verseText =
          "El Señor es mi roca, mi fortaleza y mi salvador; mi Dios es mi roca, en quien encuentro protección.",
        verseReference = "Salmos 18:2 (NTV)",
        bookId = 19,
        chapter = 18,
        verseNumber = 2,
        reflectionTitle = "Cimientos inamovibles",
        reflectionBody =
          "Todo alrededor puede cambiar, pero el Señor permanece como Roca firme y refugio seguro. Edificar nuestra jornada sobre Su Palabra nos da estabilidad y confianza duradera.",
        prayer = "Señor, Tú eres mi roca y mi fortaleza. En Ti confío hoy y siempre.",
      ),
    )

  fun calendarForOffset(dayOffset: Int, baseCalendar: Calendar = Calendar.getInstance()): Calendar {
    return (baseCalendar.clone() as Calendar).apply {
      add(Calendar.DAY_OF_YEAR, dayOffset)
    }
  }

  fun reflectionForCalendar(calendar: Calendar): DailyReflection {
    val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
    val year = calendar.get(Calendar.YEAR)
    val index = Math.floorMod((dayOfYear - 1) + year, reflections.size)
    return reflections[index]
  }

  fun reflectionForOffset(dayOffset: Int, baseCalendar: Calendar = Calendar.getInstance()): DailyReflection {
    return reflectionForCalendar(calendarForOffset(dayOffset, baseCalendar))
  }

  fun formatSpanishDate(calendar: Calendar): String {
    val dayName = spanishDays[calendar.get(Calendar.DAY_OF_WEEK)] ?: "Hoy"
    val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
    val monthIndex = calendar.get(Calendar.MONTH).coerceIn(0, spanishMonths.lastIndex)
    val monthName = spanishMonths[monthIndex]
    val year = calendar.get(Calendar.YEAR)
    return String.format(Locale("es", "MX"), "%s %d de %s de %d", dayName, dayOfMonth, monthName, year)
  }

  fun formatShortBadge(dayOffset: Int, calendar: Calendar): String {
    val dayName = (spanishDays[calendar.get(Calendar.DAY_OF_WEEK)] ?: "Hoy").uppercase(Locale("es", "MX"))
    val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
    val monthIndex = calendar.get(Calendar.MONTH).coerceIn(0, spanishMonths.lastIndex)
    val monthName = spanishMonths[monthIndex].uppercase(Locale("es", "MX"))
    return when (dayOffset) {
      0 -> "HOY • $dayName $dayOfMonth DE $monthName"
      -1 -> "AYER • $dayName $dayOfMonth DE $monthName"
      1 -> "MAÑANA • $dayName $dayOfMonth DE $monthName"
      else -> "$dayName $dayOfMonth DE $monthName"
    }
  }
}
