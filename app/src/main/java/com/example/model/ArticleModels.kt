package com.example.model

enum class ArticleType(val badgeLabel: String) {
  ARTICULO("Artículo"),
  REFLEXION("Reflexión"),
}

data class ChurchArticle(
  val id: String,
  val type: ArticleType,
  val title: String,
  val excerpt: String,
  val verseText: String,
  val verseReference: String,
  val readingTimeMinutes: Int,
  val author: String,
  val paragraphs: List<String>,
  val practicalStep: String,
  val prayer: String,
  val bibleBookId: Int,
  val bibleChapter: Int,
  val bibleVerse: Int,
)

object ArticleCatalog {
  const val SECTION_SUBTITLE = "Lecturas bíblicas para crecer"
  const val COLLECTION_TITLE = "Artículos y Reflexiones para fortalecer la fe"

  val articles: List<ChurchArticle> =
    listOf(
      ChurchArticle(
        id = "fe_tiempos_prueba",
        type = ArticleType.ARTICULO,
        title = "La fe que sostiene en tiempos de prueba",
        excerpt = "Hebreos 11:1 • Cómo permanecer firmes cuando el panorama parece incierto.",
        verseText =
          "Es, pues, la fe la certeza de lo que se espera, la convicción de lo que no se ve.",
        verseReference = "Hebreos 11:1 (RVR1960)",
        readingTimeMinutes = 4,
        author = "Equipo Pastoral Mila Toluca",
        paragraphs =
          listOf(
            "La fe cristiana no consiste en negar las dificultades reales de la vida, sino en mirarlas desde la certeza del carácter fiel de Dios. Cuando atravesamos temporadas de espera o incertidumbre, nuestro corazón necesita anclarse en verdades eternas y no solo en lo que perciben nuestros sentidos.",
            "En Santiago 1:2-4 aprendemos que la prueba de nuestra fe produce paciencia y madurez espiritual. Dios nunca desperdicia un proceso difícil: cada valle puede convertirse en un taller donde aprendemos a depender más de su gracia y menos de nuestras propias fuerzas.",
            "Caminar en fe significa dar el paso de obediencia que hoy está a nuestro alcance, confiando en que el Señor ya está obrando en lo que aún no vemos. La Palabra y la comunión en iglesia nos recuerdan que no caminamos solos.",
          ),
        practicalStep =
          "Anota hoy una preocupación concreta y entrega esa situación a Dios en oración, declarando Hebreos 11:1 con fe y gratitud.",
        prayer =
          "Señor Jesús, fortalece mi fe hoy. Ayúdame a confiar en tu fidelidad aun cuando no comprenda todo el camino, y enséñame a descansar en tus promesas. Amén.",
        bibleBookId = 58,
        bibleChapter = 11,
        bibleVerse = 1,
      ),
      ChurchArticle(
        id = "paz_sobrepasa_entendimiento",
        type = ArticleType.REFLEXION,
        title = "Descansar en la paz que sobrepasa todo entendimiento",
        excerpt = "Filipenses 4:6-7 • Cambiar la ansiedad por oración con acción de gracias.",
        verseText =
          "Por nada estéis afanosos, sino sean conocidas vuestras peticiones delante de Dios en toda oración y ruego, con acción de gracias.",
        verseReference = "Filipenses 4:6 (RVR1960)",
        readingTimeMinutes = 3,
        author = "Casa de Paz • Mila Toluca",
        paragraphs =
          listOf(
            "El afán y la preocupación suelen dividir la mente entre el temor por el mañana y el cansancio del presente. Sin embargo, el apóstol Pablo escribió acerca de la paz de Dios desde una cárcel, demostrando que la serenidad verdadera no depende de circunstancias cómodas, sino de una relación viva con Cristo.",
            "La Escritura nos invita a presentar delante de Dios cada carga específica con oración, ruego y acción de gracias. Agradecer antes de ver la respuesta nos recuerda quién es nuestro Padre y cuántas veces nos ha sostenido en el pasado.",
            "Cuando oramos de esta manera, la paz de Dios —que supera cualquier explicación humana— monta guardia alrededor de nuestro corazón y de nuestros pensamientos.",
          ),
        practicalStep =
          "Haz una pausa de cinco minutos hoy para agradecer a Dios por tres bendiciones recientes antes de presentar tus peticiones del día.",
        prayer =
          "Padre celestial, deposito en tus manos mis inquietudes. Guarda mi corazón y mi mente en la paz de Cristo Jesús. Amén.",
        bibleBookId = 50,
        bibleChapter = 4,
        bibleVerse = 6,
      ),
      ChurchArticle(
        id = "cultivar_oracion_constante",
        type = ArticleType.ARTICULO,
        title = "Cómo cultivar una vida de oración constante",
        excerpt = "1 Tesalonicenses 5:17 • Hacer del diálogo con Dios nuestro refugio diario.",
        verseText =
          "Orad sin cesar. Dad gracias en todo, porque esta es la voluntad de Dios para con vosotros en Cristo Jesús.",
        verseReference = "1 Tesalonicenses 5:17-18 (RVR1960)",
        readingTimeMinutes = 4,
        author = "Equipo Pastoral Mila Toluca",
        paragraphs =
          listOf(
            "Muchas veces pensamos que orar requiere palabras elaboradas o largas horas sin interrupción, y cuando nuestra agenda se llena terminamos postergando el encuentro con Dios. Pero la oración es ante todo una conversación sincera de hijos con su Padre.",
            "En Mateo 6:6, Jesús nos anima a apartar un tiempo a solas en lo secreto para buscar a Dios sin distracciones. Esos minutos diarios calibran el alma y nos preparan para mantener un espíritu atento durante el resto de la jornada.",
            "\"Orar sin cesar\" significa vivir conscientes de la presencia de Dios en cada actividad: pedir dirección antes de una decisión, agradecer por el alimento y elevar una breve plegaria por quienes amamos.",
          ),
        practicalStep =
          "Elige una hora fija mañana —aunque sean 10 minutos al despertar— para leer un salmo breve y conversar con Dios en calma.",
        prayer =
          "Señor, enséñame a orar con constancia y sencillez. Que mi corazón busque tu rostro en todo momento del día. Amén.",
        bibleBookId = 52,
        bibleChapter = 5,
        bibleVerse = 17,
      ),
      ChurchArticle(
        id = "amor_echa_fuera_temor",
        type = ArticleType.REFLEXION,
        title = "El amor de Dios que echa fuera el temor",
        excerpt = "1 Juan 4:18 • Seguridad para caminar sin miedo bajo la mano del Señor.",
        verseText =
          "En el amor no hay temor, sino que el perfecto amor echa fuera el temor; porque el temor lleva en sí castigo.",
        verseReference = "1 Juan 4:18 (RVR1960)",
        readingTimeMinutes = 3,
        author = "Casa de Paz • Mila Toluca",
        paragraphs =
          listOf(
            "El miedo intenta convencernos de que estamos desprotegidos o de que nuestro futuro pende de un hilo. Frente a esa voz, el evangelio proclama que fuimos amados primero por un Dios perfecto cuya presencia nunca nos abandona.",
            "En Isaías 41:10 el Señor repite: \"No temas, porque yo estoy contigo; no desmayes, porque yo soy tu Dios que te esfuerzo\". La valentía espiritual no nace de creer que somos invencibles, sino de saber quién sostiene nuestra mano derecha.",
            "Cuanto más meditamos en la cruz y en la ternura del Padre, más pierde fuerza el temor en nuestro interior.",
          ),
        practicalStep =
          "Memoriza esta semana Isaías 41:10 y repítelo cada vez que aparezca un pensamiento de temor o duda.",
        prayer =
          "Dios de amor, gracias porque no estoy solo. Lléname de tu perfecto amor y disipa todo temor de mi corazón. Amén.",
        bibleBookId = 62,
        bibleChapter = 4,
        bibleVerse = 18,
      ),
      ChurchArticle(
        id = "edificando_hogar_sobre_roca",
        type = ArticleType.ARTICULO,
        title = "Edificando el hogar sobre la Roca",
        excerpt = "Mateo 7:24-25 • Principios bíblicos para una familia sólida en Cristo.",
        verseText =
          "Cualquiera, pues, que me oye estas palabras, y las hace, le compararé a un hombre prudente, que edificó su casa sobre la roca.",
        verseReference = "Mateo 7:24 (RVR1960)",
        readingTimeMinutes = 4,
        author = "Equipo Pastoral Mila Toluca",
        paragraphs =
          listOf(
            "Jesús concluyó el Sermón del Monte comparando nuestras vidas y hogares con una casa expuesta a lluvias, ríos y vientos. Tanto la casa sobre la roca como la de la arena enfrentaron la tormenta; la diferencia estuvo en su fundamento.",
            "Edificar sobre la Roca no es solo escuchar enseñanzas bíblicas los domingos, sino practicarlas en el trato diario dentro del hogar: hablar con verdad y mansedumbre, perdonar con prontitud y orar juntos como familia.",
            "Cuando Cristo ocupa el centro de nuestras decisiones familiares, los desacuerdos no destruyen la unidad, sino que nos impulsan a crecer en humildad y amor.",
          ),
        practicalStep =
          "Comparte hoy una palabra de ánimo o gratitud con un miembro de tu familia y oren juntos por su semana.",
        prayer =
          "Señor Jesús, sé el fundamento de mi hogar. Ayúdanos a practicar tu Palabra con amor, paciencia y perdón cada día. Amén.",
        bibleBookId = 40,
        bibleChapter = 7,
        bibleVerse = 24,
      ),
      ChurchArticle(
        id = "renovando_fuerzas_palabra",
        type = ArticleType.REFLEXION,
        title = "Renovando las fuerzas cada mañana en Su Palabra",
        excerpt = "Lamentaciones 3:22-23 • Misericordias nuevas cuando el cansancio pesa.",
        verseText =
          "Por la misericordia de Jehová no hemos sido consumidos, porque nunca decayeron sus misericordias. Nuevas son cada mañana.",
        verseReference = "Lamentaciones 3:22-23 (RVR1960)",
        readingTimeMinutes = 3,
        author = "Casa de Paz • Mila Toluca",
        paragraphs =
          listOf(
            "Hay días en los que el cansancio acumulado por el trabajo, la familia o las responsabilidades nos hace sentir sin aliento. En esos momentos es fácil desanimarse y pensar que mañana será igual de pesado.",
            "La Escritura nos regala una promesa luminosa: la misericordia de Dios no se recicla ni se agota; es nueva cada mañana. Cada amanecer trae gracia fresca para el día que comienza.",
            "Al abrir la Biblia y esperar en Jehová como enseña Isaías 40:31, nuestro espíritu recibe nuevo vigor para seguir sirviendo con alegría y esperanza.",
          ),
        practicalStep =
          "Antes de revisar mensajes o pendientes al despertar, lee un versículo de la Biblia y agradece por el nuevo día.",
        prayer =
          "Gracias, Señor, porque tus misericordias son nuevas hoy. Renueva mis fuerzas físicas y espirituales en tu Palabra. Amén.",
        bibleBookId = 25,
        bibleChapter = 3,
        bibleVerse = 22,
      ),
    )

  fun articleById(id: String): ChurchArticle? = articles.firstOrNull { it.id == id }
}
