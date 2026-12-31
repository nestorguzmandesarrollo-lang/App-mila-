package com.example.model

import java.net.URLEncoder

data class DailyPrayerItem(
  val id: String,
  val category: String,
  val title: String,
  val prayerText: String,
  val verseText: String,
  val verseReference: String,
)

object DailyPrayerCatalog {
  val prayers: List<DailyPrayerItem> =
    listOf(
      DailyPrayerItem(
        id = "oracion_manana",
        category = "Oración de la mañana",
        title = "Señor, guía mis pasos hoy",
        prayerText =
          "Padre amado, gracias por el regalo de este nuevo amanecer y por tu fidelidad que se renueva cada día. Te entrego mis pensamientos, mis decisiones y cada paso que daré hoy; llena mi corazón de sabiduría, gracia y paz para reflejar tu amor en todo lugar. En el nombre de Jesús, amén.",
        verseText =
          "Hazme oír por la mañana tu misericordia, porque en ti he confiado; hazme saber el camino por donde ande, porque a ti he elevado mi alma.",
        verseReference = "Salmos 143:8",
      ),
      DailyPrayerItem(
        id = "oracion_noche",
        category = "Oración de la noche",
        title = "Descanso en tus manos",
        prayerText =
          "Señor Jesús, al terminar este día pongo en tus manos cada carga, alegría y preocupación que viví. Gracias por cuidarme hasta este momento; cubre mi hogar con tu paz, renueva mis fuerzas mientras duermo y guarda mi corazón en calma bajo tus alas. Amén.",
        verseText =
          "En paz me acostaré, y asimismo dormiré; porque solo tú, Jehová, me haces vivir confiado.",
        verseReference = "Salmos 4:8",
      ),
      DailyPrayerItem(
        id = "oracion_familia",
        category = "Oración por la familia",
        title = "Bendición y unidad para mi hogar",
        prayerText =
          "Dios bueno, te pido que rodees a mi familia con tu protección, tu amor y tu consejo en todo tiempo. Sana cualquier distancia, enséñanos a perdonarnos con ternura, fortalece la unidad en casa y que tu presencia sea siempre el centro de nuestro hogar. En el nombre de Jesús, amén.",
        verseText = "Pero yo y mi casa serviremos a Jehová.",
        verseReference = "Josué 24:15",
      ),
      DailyPrayerItem(
        id = "oracion_sanidad",
        category = "Oración por sanidad y fortaleza",
        title = "Tú eres mi fuerza y mi sanador",
        prayerText =
          "Padre celestial, acudo a ti creyendo en tu poder que restaura el cuerpo, el alma y el espíritu. Trae sanidad donde hay dolor, aliento donde hay cansancio y esperanza firme en medio de la prueba; sosténme con tu mano poderosa y recuérdame que nunca camino solo. Amén.",
        verseText =
          "No temas, porque yo estoy contigo; no desmayes, porque yo soy tu Dios que te esfuerzo; siempre te ayudaré, siempre te sustentaré con la diestra de mi justicia.",
        verseReference = "Isaías 41:10",
      ),
      DailyPrayerItem(
        id = "oracion_gratitud",
        category = "Oración de gratitud",
        title = "Corazón agradecido por tu bondad",
        prayerText =
          "Señor, hoy quiero detenerme solo para darte gracias por tu amor inagotable, por la vida, por tu Palabra y por tantas bendiciones visibles e invisibles. Enséñame a vivir con un corazón agradecido aun en lo pequeño, reconociendo que todo lo bueno proviene de ti. Amén.",
        verseText =
          "Alabad a Jehová, porque él es bueno; porque para siempre es su misericordia.",
        verseReference = "Salmos 107:1",
      ),
      DailyPrayerItem(
        id = "oracion_provision",
        category = "Oración por provisión y trabajo",
        title = "Sabiduría, sustento y puertas abiertas",
        prayerText =
          "Padre eterno, tú conoces cada necesidad de mi hogar y los anhelos de mi corazón. Bendice el trabajo de mis manos, abre puertas de oportunidad conforme a tu voluntad, dame diligencia y sabiduría para administrar lo que me confías y enséñame a descansar en tu provisión fiel. Amén.",
        verseText =
          "Mi Dios, pues, suplirá todo lo que os falta conforme a sus riquezas en gloria en Cristo Jesús.",
        verseReference = "Filipenses 4:19",
      ),
      DailyPrayerItem(
        id = "oracion_perdon_paz",
        category = "Oración de perdón y paz interior",
        title = "Limpia mi corazón y dame tu paz",
        prayerText =
          "Señor misericordioso, reconozco delante de ti mis faltas y te pido que limpies mi interior con tu gracia. Dame un espíritu dispuesto para perdonar a quienes me han herido, disipa toda ansiedad y guarda mis pensamientos en esa paz profunda que solo tú puedes dar. Amén.",
        verseText =
          "Y la paz de Dios, que sobrepasa todo entendimiento, guardará vuestros corazones y vuestros pensamientos en Cristo Jesús.",
        verseReference = "Filipenses 4:7",
      ),
      DailyPrayerItem(
        id = "oracion_intercesion",
        category = "Oración de intercesión",
        title = "Por nuestra iglesia y quienes nos rodean",
        prayerText =
          "Padre amoroso, hoy levanto en oración a nuestra iglesia Lazos de amor, a nuestros pastores y líderes, a mis amigos y a quienes atraviesan necesidad o tristeza. Consuela al abatido, fortalece a quienes sirven, atrae corazones a Cristo y úsanos como instrumentos de tu amor. Amén.",
        verseText =
          "Exhorto ante todo, a que se hagan rogativas, oraciones, peticiones y acciones de gracias, por todos los hombres.",
        verseReference = "1 Timoteo 2:1",
      ),
    )

  fun buildWhatsAppShareText(prayer: DailyPrayerItem): String = buildString {
    appendLine("*Oración del Día — Lazos de amor*")
    appendLine("*${prayer.title}*")
    appendLine("Categoría: ${prayer.category}")
    appendLine()
    appendLine(prayer.prayerText)
    appendLine()
    append("\"${prayer.verseText}\" — ${prayer.verseReference}")
  }

  fun encodeUriComponent(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

  fun buildWhatsAppShareUrl(prayer: DailyPrayerItem): String =
    "https://wa.me/?text=${encodeUriComponent(buildWhatsAppShareText(prayer))}"
}
