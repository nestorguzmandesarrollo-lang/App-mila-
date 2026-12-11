package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Calendar

enum class AppDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  INICIO(
    route = "inicio",
    label = "Inicio",
    selectedIcon = Icons.Filled.Home,
    unselectedIcon = Icons.Outlined.Home,
    testTag = "nav_inicio",
  ),
  DISCIPULADO(
    route = "discipulado",
    label = "Discipulado",
    selectedIcon = Icons.Filled.AutoStories,
    unselectedIcon = Icons.Outlined.AutoStories,
    testTag = "nav_discipulado",
  ),
  SERVICIOS(
    route = "servicios",
    label = "Servicios",
    selectedIcon = Icons.Filled.CalendarMonth,
    unselectedIcon = Icons.Outlined.CalendarMonth,
    testTag = "nav_servicios",
  ),
  BIBLIA(
    route = "biblia",
    label = "Biblia",
    selectedIcon = Icons.Filled.MenuBook,
    unselectedIcon = Icons.Outlined.MenuBook,
    testTag = "nav_biblia",
  ),
  UBICACION(
    route = "ubicacion",
    label = "Ubicación",
    selectedIcon = Icons.Filled.LocationOn,
    unselectedIcon = Icons.Outlined.LocationOn,
    testTag = "nav_ubicacion",
  ),
}

enum class ScheduleCategory(val label: String) {
  CASA_DE_PAZ("Casa de Paz"),
  DISCIPULADO("Discipulado"),
  ORACION("Oración"),
  SERVICIO("Servicio"),
  JOVENES("Jóvenes"),
}

enum class ScheduleFilter(val label: String) {
  ALL("Toda la semana"),
  WEEKDAYS("Lunes a Jueves"),
  WEEKEND("Viernes a Domingo"),
}

data class ScheduleItem(
  val id: String,
  val dayOfWeekCalendar: Int,
  val dayName: String,
  val dayShort: String,
  val times: List<String>,
  val title: String,
  val subtitle: String,
  val location: String,
  val category: ScheduleCategory,
  val description: String,
)

data class FeaturedEventConfig(
  val useAutoTodaySchedule: Boolean = true,
  val dayLabel: String = "",
  val timeLabel: String = "",
  val title: String = "",
  val subtitleAndLocation: String = "",
)

data class LocationConfig(
  val addressLine: String = ChurchData.ADDRESS_DISPLAY,
  val neighborhood: String = ChurchData.NEIGHBORHOOD_DISPLAY,
  val cityState: String = ChurchData.CITY_STATE_DISPLAY,
  val mapsLinkOrQuery: String = ChurchData.MAPS_QUERY,
) {
  val fullAddress: String
    get() = listOf(addressLine, neighborhood, cityState).filter { it.isNotBlank() }.joinToString(", ")
}

data class ChurchContentConfig(
  val featuredEvent: FeaturedEventConfig = FeaturedEventConfig(),
  val weeklySchedule: List<ScheduleItem> = ChurchData.weeklySchedule,
  val location: LocationConfig = LocationConfig(),
)

data class ChurchValuePillar(
  val title: String,
  val description: String,
)

data class CasaDePazItem(
  val id: String,
  val name: String,
  val address: String,
  val scheduleText: String,
  val mapsQuery: String,
)

object ChurchData {
  const val ADMIN_DEFAULT_PIN = "2026"
  const val ADDRESS_DISPLAY = "Calle Independencia Nte. 70"
  const val NEIGHBORHOOD_DISPLAY = "Delegación San Lorenzo Tepaltitlán I"
  const val CITY_STATE_DISPLAY = "C.P. 50010, Toluca, Méx."
  const val FULL_ADDRESS =
    "Calle Independencia Nte. 70, Delegación San Lorenzo Tepaltitlán I, C.P. 50010, Toluca, Méx."
  const val MAPS_QUERY =
    "Iglesia Cristiana Lazos de Amor | Mila Toluca"

  const val MISSION_TEXT =
    "Llevar el mensaje de amor, paz y esperanza a cada familia de San Lorenzo Tepaltitlán y sus alrededores, formando discípulos firmes en la fe a través de la Palabra, la oración y el servicio comunitario."

  const val VISION_TEXT =
    "Ser una iglesia avivada por el Espíritu Santo que transforma hogares en Casas de Paz, levanta líderes íntegros y refleja el carácter de Cristo en cada generación."

  val valuePillars: List<ChurchValuePillar> =
    listOf(
      ChurchValuePillar(
        title = "Casas de Paz",
        description = "Llevamos la presencia de Dios y el compañerismo cristiano directamente a los hogares de nuestra comunidad.",
      ),
      ChurchValuePillar(
        title = "Formación y Discipulado",
        description = "Preparamos creyentes y líderes con bases bíblicas sólidas para servir con propósito y excelencia.",
      ),
      ChurchValuePillar(
        title = "Oración y Adoración",
        description = "Cultivamos una vida de intercesión constante en nuestro Cuarto de Guerra y en cada reunión semanal.",
      ),
    )

  val casasDePaz: List<CasaDePazItem> =
    listOf(
      CasaDePazItem(
        id = "casa_de_paz_1",
        name = "Casa de Paz 1",
        address = "Hombres Ilustres No. 123",
        scheduleText = "Lunes • 7:00 p. m.",
        mapsQuery = "Hombres Ilustres 123, San Lorenzo Tepaltitlan, Toluca, Estado de Mexico",
      ),
      CasaDePazItem(
        id = "casa_de_paz_2",
        name = "Casa de Paz 2",
        address = "Galaxias San Lorenzo",
        scheduleText = "Jueves • 20:30 hrs (8:30 p. m.)",
        mapsQuery = "Galaxias San Lorenzo, San Lorenzo Tepaltitlan, Toluca, Estado de Mexico",
      ),
    )

  val weeklySchedule: List<ScheduleItem> =
    listOf(
      ScheduleItem(
        id = "lunes",
        dayOfWeekCalendar = Calendar.MONDAY,
        dayName = "Lunes",
        dayShort = "LUN",
        times = listOf("7:00 p. m."),
        title = "Casa de Paz",
        subtitle = "Reunión en hogar",
        location = "San Lorenzo Tepaltitlán 125",
        category = ScheduleCategory.CASA_DE_PAZ,
        description = "Tiempo de comunión, oración por las familias y reflexión de la Palabra en un ambiente cercano.",
      ),
      ScheduleItem(
        id = "martes",
        dayOfWeekCalendar = Calendar.TUESDAY,
        dayName = "Martes",
        dayShort = "MAR",
        times = listOf("6:00 p. m."),
        title = "Formando Líderes",
        subtitle = "Capacitación ministerial",
        location = "Iglesia",
        category = ScheduleCategory.DISCIPULADO,
        description = "Escuela de formación para servidores y líderes comprometidos con el crecimiento espiritual de la iglesia.",
      ),
      ScheduleItem(
        id = "miercoles",
        dayOfWeekCalendar = Calendar.WEDNESDAY,
        dayName = "Miércoles",
        dayShort = "MIÉ",
        times = listOf("6:00 p. m.", "7:00 p. m."),
        title = "Sembrando en Casa",
        subtitle = "Discipulado",
        location = "Iglesia",
        category = ScheduleCategory.DISCIPULADO,
        description = "Estudio bíblico en dos horarios (6:00 p. m. y 7:00 p. m.) para fortalecer los cimientos de la fe.",
      ),
      ScheduleItem(
        id = "jueves",
        dayOfWeekCalendar = Calendar.THURSDAY,
        dayName = "Jueves",
        dayShort = "JUE",
        times = listOf("6:30 p. m."),
        title = "Cuarto de Guerra",
        subtitle = "Oración e intercesión",
        location = "Iglesia",
        category = ScheduleCategory.ORACION,
        description = "Reunión dedicada a la oración ferviente, clamor por las familias y búsqueda de la dirección de Dios.",
      ),
      ScheduleItem(
        id = "viernes",
        dayOfWeekCalendar = Calendar.FRIDAY,
        dayName = "Viernes",
        dayShort = "VIE",
        times = listOf("7:00 p. m."),
        title = "Servicio",
        subtitle = "Reunión general",
        location = "Iglesia",
        category = ScheduleCategory.SERVICIO,
        description = "Alabanza, adoración y predicación de la Palabra para cerrar la semana renovados.",
      ),
      ScheduleItem(
        id = "sabado",
        dayOfWeekCalendar = Calendar.SATURDAY,
        dayName = "Sábado",
        dayShort = "SÁB",
        times = emptyList(),
        title = "Célula de Jóvenes",
        subtitle = "Encuentro juvenil",
        location = "Iglesia",
        category = ScheduleCategory.JOVENES,
        description = "Espacio de convivencia, adoración y temas relevantes para jóvenes.",
      ),
      ScheduleItem(
        id = "domingo",
        dayOfWeekCalendar = Calendar.SUNDAY,
        dayName = "Domingo",
        dayShort = "DOM",
        times = listOf("10:00 a. m."),
        title = "Servicio",
        subtitle = "Celebración dominical",
        location = "Iglesia",
        category = ScheduleCategory.SERVICIO,
        description = "Nuestro servicio principal de celebración familiar con alabanza y mensaje bíblico.",
      ),
    )

  fun todayCalendarDay(): Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)

  fun todayScheduleFrom(schedules: List<ScheduleItem>): ScheduleItem {
    val today = todayCalendarDay()
    return schedules.firstOrNull { it.dayOfWeekCalendar == today }
      ?: schedules.firstOrNull()
      ?: weeklySchedule.last()
  }

  fun calendarDayForName(dayName: String): Pair<Int, String> =
    when (dayName.trim().lowercase()) {
      "lunes" -> Calendar.MONDAY to "LUN"
      "martes" -> Calendar.TUESDAY to "MAR"
      "miércoles", "miercoles" -> Calendar.WEDNESDAY to "MIÉ"
      "jueves" -> Calendar.THURSDAY to "JUE"
      "viernes" -> Calendar.FRIDAY to "VIE"
      "sábado", "sabado" -> Calendar.SATURDAY to "SÁB"
      "domingo" -> Calendar.SUNDAY to "DOM"
      else -> Calendar.SUNDAY to dayName.take(3).uppercase()
    }
}
