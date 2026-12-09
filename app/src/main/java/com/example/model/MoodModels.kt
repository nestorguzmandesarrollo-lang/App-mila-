package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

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
  MIEDO(
    id = "miedo",
    label = "Con miedo / Incertidumbre",
    shortDescription = "Quiero recordar que Dios cuida",
    icon = Icons.Filled.Shield,
  ),
  AGRADECIDO(
    id = "agradecido",
    label = "Agradecido / Feliz",
    shortDescription = "Deseo dar gracias a Dios",
    icon = Icons.Filled.WbSunny,
  ),
  SABIDURIA(
    id = "sabiduria",
    label = "Necesito sabiduría / Dirección",
    shortDescription = "Busco guía para decidir",
    icon = Icons.Filled.Explore,
  ),
}

data class PastoralWordResult(
  val emotionLabel: String,
  val versiculoTexto: String,
  val versiculoCita: String,
  val reflexion: String,
  val oracion: String,
  val isOfflineFallback: Boolean = false,
)

object MoodOfflineFallbackStore {
  private val fallbackByEmotion: Map<MoodEmotion, PastoralWordResult> =
    mapOf(
      MoodEmotion.ANSIOSO to
        PastoralWordResult(
          emotionLabel = MoodEmotion.ANSIOSO.label,
          versiculoTexto =
            "Por nada estéis afanosos, sino sean conocidas vuestras peticiones delante de Dios en toda oración y ruego, con acción de gracias. Y la paz de Dios, que sobrepasa todo entendimiento, guardará vuestros corazones y vuestros pensamientos en Cristo Jesús.",
          versiculoCita = "Filipenses 4:6-7 (RVR1960)",
          reflexion =
            "No tienes que cargar tus preocupaciones a solas. Cuando entregas cada inquietud en oración con gratitud, Dios envuelve tu corazón con una paz real que calma cualquier tormenta interior.",
          oracion =
            "Señor Jesús, deposito hoy mis cargas y pensamientos en tus manos; llena mi corazón con tu paz que sobrepasa todo entendimiento. Amén.",
          isOfflineFallback = true,
        ),
      MoodEmotion.TRISTE to
        PastoralWordResult(
          emotionLabel = MoodEmotion.TRISTE.label,
          versiculoTexto =
            "Cercano está Jehová a los quebrantados de corazón; y salva a los contritos de espíritu.",
          versiculoCita = "Salmos 34:18 (RVR1960)",
          reflexion =
            "En medio del desánimo, Dios no se aleja de ti; al contrario, se acerca con ternura a tu dolor. Su abrazo restaura el alma herida y renueva la esperanza paso a paso.",
          oracion =
            "Padre amoroso, abrázame en este momento de tristeza, sana mi corazón y renueva mi alegría con tu presencia. Amén.",
          isOfflineFallback = true,
        ),
      MoodEmotion.CANSADO to
        PastoralWordResult(
          emotionLabel = MoodEmotion.CANSADO.label,
          versiculoTexto =
            "Venid a mí todos los que estáis trabajados y cargados, y yo os haré descansar.",
          versiculoCita = "Mateo 11:28 (RVR1960)",
          reflexion =
            "El cansancio no es señal de derrota, sino una invitación a detenerte en los brazos de Jesús. Él mismo promete darte descanso profundo y renovar tus fuerzas cada mañana.",
          oracion =
            "Señor, vengo tal como estoy, cansado y cargado; dame tu descanso y renueva mis fuerzas para seguir adelante. Amén.",
          isOfflineFallback = true,
        ),
      MoodEmotion.MIEDO to
        PastoralWordResult(
          emotionLabel = MoodEmotion.MIEDO.label,
          versiculoTexto =
            "No temas, porque yo estoy contigo; no desmayes, porque yo soy tu Dios que te esfuerzo; siempre te ayudaré, siempre te sustentaré con la diestra de mi justicia.",
          versiculoCita = "Isaías 41:10 (RVR1960)",
          reflexion =
            "Aunque el futuro parezca incierto, no caminas sin compañía. El Dios todopoderoso camina a tu lado, sostiene tu mano y te fortalece frente a cualquier temor.",
          oracion =
            "Dios fiel, disipa todo temor de mi mente; confío en que tú estás conmigo y sostienes mi vida hoy y siempre. Amén.",
          isOfflineFallback = true,
        ),
      MoodEmotion.AGRADECIDO to
        PastoralWordResult(
          emotionLabel = MoodEmotion.AGRADECIDO.label,
          versiculoTexto =
            "Alabad a Jehová, porque él es bueno; porque para siempre es su misericordia.",
          versiculoCita = "Salmos 107:1 (RVR1960)",
          reflexion =
            "Un corazón agradecido reconoce la fidelidad de Dios en cada detalle. Celebra hoy su bondad y permite que tu gozo sea testimonio de su amor para quienes te rodean.",
          oracion =
            "Gracias, Señor, por tu bondad y misericordia que nunca fallan; te alabo con alegría y gratitud en mi corazón. Amén.",
          isOfflineFallback = true,
        ),
      MoodEmotion.SABIDURIA to
        PastoralWordResult(
          emotionLabel = MoodEmotion.SABIDURIA.label,
          versiculoTexto =
            "Y si alguno de vosotros tiene falta de sabiduría, pídala a Dios, el cual da a todos abundantemente y sin reproche, y le será dada.",
          versiculoCita = "Santiago 1:5 (RVR1960)",
          reflexion =
            "No tienes que adivinar el camino correcto. Dios se complace en darte claridad, discernimiento y dirección oportuna cuando acudes a Él con un corazón sincero.",
          oracion =
            "Señor, ilumina mi mente con tu sabiduría, muéstrame el camino que debo tomar y dirige cada una de mis decisiones. Amén.",
          isOfflineFallback = true,
        ),
    )

  fun forEmotion(emotion: MoodEmotion?, customText: String): PastoralWordResult {
    val key = emotion ?: inferEmotionFromText(customText)
    return fallbackByEmotion[key] ?: fallbackByEmotion.getValue(MoodEmotion.SABIDURIA)
  }

  private fun inferEmotionFromText(raw: String): MoodEmotion {
    val text = raw.lowercase()
    return when {
      listOf("ansios", "preocup", "estres", "nervios", "angusti").any { it in text } ->
        MoodEmotion.ANSIOSO
      listOf("triste", "desanim", "llor", "solo", "sola", "deprim").any { it in text } ->
        MoodEmotion.TRISTE
      listOf("cansad", "agotad", "sin fuerzas", "debil", "débil", "fatig").any { it in text } ->
        MoodEmotion.CANSADO
      listOf("miedo", "temor", "incertid", "asust").any { it in text } ->
        MoodEmotion.MIEDO
      listOf("gracia", "agradec", "feliz", "alegr", "content", "bendec").any { it in text } ->
        MoodEmotion.AGRADECIDO
      else -> MoodEmotion.SABIDURIA
    }
  }
}
