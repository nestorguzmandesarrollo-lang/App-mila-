package com.example.ui.admin

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EventRepository
import com.example.model.ChurchData
import com.example.model.ChurchEventItem
import com.example.model.EventImageCodec
import com.example.model.combineDateAndTimeMillis
import com.example.model.formatEventTime12h
import com.example.ui.components.InfoBadgePill
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EventAdminSection(
  events: List<ChurchEventItem>,
  isSignedInWithGoogle: Boolean,
  isMutating: Boolean,
  onCreateEvent: (
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onUpdateEvent: (
    eventoId: String,
    titulo: String,
    descripcion: String,
    fechaMillis: Long,
    horaTexto: String,
    lugar: String,
    imagenBase64: String,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit = { _, _, _, _, _, _, _, _ -> },
  onDeleteEvent: (eventoId: String, onDone: (Boolean, String) -> Unit) -> Unit,
  onFeedback: (isError: Boolean, message: String) -> Unit,
  onScrollToTop: () -> Unit = {},
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  val defaultPlace = remember { "Iglesia Lazos de amor • ${ChurchData.ADDRESS_DISPLAY}" }
  val initialCalendar =
    remember {
      Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 19)
        set(Calendar.MINUTE, 0)
      }
    }

  var editingEvent by remember { mutableStateOf<ChurchEventItem?>(null) }
  var titulo by remember { mutableStateOf("") }
  var descripcion by remember { mutableStateOf("") }
  var lugar by remember { mutableStateOf(defaultPlace) }
  var selectedYear by remember { mutableIntStateOf(initialCalendar.get(Calendar.YEAR)) }
  var selectedMonthZero by remember { mutableIntStateOf(initialCalendar.get(Calendar.MONTH)) }
  var selectedDay by remember { mutableIntStateOf(initialCalendar.get(Calendar.DAY_OF_MONTH)) }
  var selectedHour by remember { mutableIntStateOf(initialCalendar.get(Calendar.HOUR_OF_DAY)) }
  var selectedMinute by remember { mutableIntStateOf(initialCalendar.get(Calendar.MINUTE)) }

  var imagenBase64 by remember { mutableStateOf("") }
  var isCompressingImage by remember { mutableStateOf(false) }
  var deletingEvent by remember { mutableStateOf<ChurchEventItem?>(null) }
  var statusDialogTitle by remember { mutableStateOf<String?>(null) }
  var statusDialogBody by remember { mutableStateOf<String?>(null) }
  var statusDialogIsError by remember { mutableStateOf(false) }

  fun resetForm() {
    editingEvent = null
    titulo = ""
    descripcion = ""
    lugar = defaultPlace
    imagenBase64 = ""
    val nextCal =
      Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 19)
        set(Calendar.MINUTE, 0)
      }
    selectedYear = nextCal.get(Calendar.YEAR)
    selectedMonthZero = nextCal.get(Calendar.MONTH)
    selectedDay = nextCal.get(Calendar.DAY_OF_MONTH)
    selectedHour = nextCal.get(Calendar.HOUR_OF_DAY)
    selectedMinute = nextCal.get(Calendar.MINUTE)
  }

  fun startEditing(item: ChurchEventItem) {
    editingEvent = item
    titulo = item.titulo
    descripcion = item.descripcion
    lugar = item.lugar.ifBlank { defaultPlace }
    imagenBase64 = item.imagenBase64
    val eventCal =
      Calendar.getInstance().apply {
        timeInMillis = item.fechaMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
      }
    selectedYear = eventCal.get(Calendar.YEAR)
    selectedMonthZero = eventCal.get(Calendar.MONTH)
    selectedDay = eventCal.get(Calendar.DAY_OF_MONTH)
    selectedHour = eventCal.get(Calendar.HOUR_OF_DAY)
    selectedMinute = eventCal.get(Calendar.MINUTE)
    onScrollToTop()
  }

  val isEditing = editingEvent != null

  val combinedDateTimeMillis =
    remember(selectedYear, selectedMonthZero, selectedDay, selectedHour, selectedMinute) {
      combineDateAndTimeMillis(
        year = selectedYear,
        monthZeroBased = selectedMonthZero,
        dayOfMonth = selectedDay,
        hourOfDay = selectedHour,
        minute = selectedMinute,
      )
    }

  val formattedDateLabel =
    remember(combinedDateTimeMillis) {
      val fmt = SimpleDateFormat("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))
      fmt.format(Date(combinedDateTimeMillis)).replaceFirstChar { it.uppercase() }
    }

  val compactDateLabel =
    remember(combinedDateTimeMillis) {
      val fmt = SimpleDateFormat("EEE d MMM yyyy", Locale.forLanguageTag("es-MX"))
      fmt.format(Date(combinedDateTimeMillis)).replaceFirstChar { it.uppercase() }
    }

  val formattedTimeLabel =
    remember(selectedHour, selectedMinute) {
      formatEventTime12h(selectedHour, selectedMinute)
    }

  val previewBitmap =
    remember(imagenBase64) {
      imagenBase64.takeIf { it.isNotBlank() }?.let { EventImageCodec.decodeBase64ToBitmap(it)?.asImageBitmap() }
    }

  val galleryPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          isCompressingImage = true
          coroutineScope.launch {
            try {
              val result =
                withContext(Dispatchers.IO) {
                  EventImageCodec.compressUriToBase64(context, uri)
                }
              result.fold(
                onSuccess = { encoded ->
                  imagenBase64 = encoded
                  val kb = ((encoded.length * 3) / 4 / 1024).coerceAtLeast(1)
                  val msg = "Imagen optimizada a máx. 350px (${kb} KB) lista para Firestore."
                  onFeedback(false, msg)
                  Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                  val errMsg = err.localizedMessage ?: "No se pudo procesar la imagen seleccionada."
                  onFeedback(true, errMsg)
                  Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                },
              )
            } finally {
              isCompressingImage = false
            }
          }
        }
      },
    )

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isEditing) "Editar Evento del Calendario" else "Crear Evento en el Calendario",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              if (isEditing) {
                "Modifica los datos del evento y guarda para actualizar el calendario de toda la congregación."
              } else {
                "Las fotos se comprimen automáticamente (máx. 350px JPEG 60%, < 100 KB) para guardarse al instante en Firestore."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (isEditing) {
          TextButton(
            onClick = { resetForm() },
            modifier = Modifier.testTag("admin_event_cancel_edit_header_button"),
          ) {
            Text("Cancelar", color = MaterialTheme.colorScheme.primary)
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = titulo,
        onValueChange = { if (it.length <= EventRepository.MAX_TITLE_LENGTH) titulo = it },
        label = { Text("Título del evento") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_event_title_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = descripcion,
        onValueChange = { if (it.length <= EventRepository.MAX_DESCRIPTION_LENGTH) descripcion = it },
        label = { Text("Descripción del evento") },
        minLines = 3,
        maxLines = 6,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_event_description_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = lugar,
        onValueChange = { if (it.length <= EventRepository.MAX_LUGAR_LENGTH) lugar = it },
        label = { Text("Lugar del evento") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_event_place_input"),
      )

      Spacer(modifier = Modifier.height(12.dp))

      // Selectores nativos de fecha (DatePickerDialog) y hora (TimePickerDialog)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            DatePickerDialog(
              context,
              { _, y, m, d ->
                selectedYear = y
                selectedMonthZero = m
                selectedDay = d
              },
              selectedYear,
              selectedMonthZero,
              selectedDay,
            ).show()
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(1.25f).height(52.dp).testTag("admin_event_date_picker"),
        ) {
          Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = compactDateLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = {
            TimePickerDialog(
              context,
              { _, h, min ->
                selectedHour = h
                selectedMinute = min
              },
              selectedHour,
              selectedMinute,
              false,
            ).show()
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.weight(0.9f).height(52.dp).testTag("admin_event_time_picker"),
        ) {
          Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = formattedTimeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Programado: $formattedDateLabel • $formattedTimeLabel",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedButton(
        onClick = {
          galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        enabled = !isCompressingImage,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_event_pick_image_button"),
      ) {
        if (isCompressingImage) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Optimizando imagen...", color = MaterialTheme.colorScheme.primary)
        } else {
          Icon(
            imageVector = Icons.Filled.Image,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "🖼️ Elegir Imagen del Evento",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      if (previewBitmap != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Image(
            bitmap = previewBitmap,
            contentDescription = "Vista previa del evento",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
          )
          Column(modifier = Modifier.weight(1f)) {
            val kb = ((imagenBase64.length * 3) / 4 / 1024).coerceAtLeast(1)
            InfoBadgePill(
              text = "Base64 lista • $kb KB",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(onClick = { imagenBase64 = "" }) {
              Text("Quitar imagen", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Button(
        onClick = {
          when {
            titulo.isBlank() -> {
              val msg = "Escribe el título del evento."
              onFeedback(true, msg)
              Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            lugar.isBlank() -> {
              val msg = "Indica el lugar del evento."
              onFeedback(true, msg)
              Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            else -> {
              val targetEdit = editingEvent
              if (targetEdit != null) {
                onUpdateEvent(
                  targetEdit.id,
                  titulo,
                  descripcion,
                  combinedDateTimeMillis,
                  formattedTimeLabel,
                  lugar,
                  imagenBase64,
                ) { ok, msg ->
                  onFeedback(!ok, msg)
                  Toast.makeText(
                    context,
                    msg,
                    if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG,
                  ).show()
                  if (ok) {
                    val savedTitle = titulo.trim()
                    resetForm()
                    statusDialogIsError = false
                    statusDialogTitle = "¡Cambios guardados!"
                    statusDialogBody =
                      "El evento \"$savedTitle\" se actualizó al instante en Firestore para toda la congregación.\n\n$msg"
                  } else {
                    statusDialogIsError = true
                    statusDialogTitle = "Error al actualizar en Firestore"
                    statusDialogBody = msg
                  }
                }
              } else {
                onCreateEvent(
                  titulo,
                  descripcion,
                  combinedDateTimeMillis,
                  formattedTimeLabel,
                  lugar,
                  imagenBase64,
                ) { ok, msg ->
                  onFeedback(!ok, msg)
                  Toast.makeText(
                    context,
                    msg,
                    if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG,
                  ).show()
                  if (ok) {
                    val savedTitle = titulo.trim()
                    resetForm()
                    statusDialogIsError = false
                    statusDialogTitle = "¡Evento publicado!"
                    statusDialogBody =
                      "\"$savedTitle\" se guardó en Firestore para toda la congregación.\n\n$msg"
                  } else {
                    statusDialogIsError = true
                    statusDialogTitle = "Error al publicar en Firestore"
                    statusDialogBody = msg
                  }
                }
              }
            }
          }
        },
        enabled = !isMutating && !isCompressingImage,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_event_publish_button"),
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        if (isMutating) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(if (isEditing) "Guardando cambios..." else "Publicando en Firebase...")
        } else {
          Icon(
            imageVector = if (isEditing) Icons.Filled.Save else Icons.Filled.CloudUpload,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isEditing) "💾 Guardar Cambios del Evento" else "Publicar Evento",
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (isEditing) {
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = { resetForm() },
          enabled = !isMutating,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier =
            Modifier.fillMaxWidth().height(48.dp).testTag("admin_event_cancel_edit_button"),
        ) {
          Text(
            text = "Cancelar edición",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }

  // Lista para eliminar eventos
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Event,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Eventos Publicados (${events.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (events.isEmpty()) {
        Text(
          text = "No hay eventos registrados todavía.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        events.forEach { item ->
          val thumb =
            remember(item.id, item.imagenBase64) {
              item.imagenBase64
                .takeIf { it.isNotBlank() }
                ?.let { EventImageCodec.decodeBase64ToBitmap(it)?.asImageBitmap() }
            }
          val isCurrentlyEditing = editingEvent?.id == item.id
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border =
              BorderStroke(
                width = if (isCurrentlyEditing) 1.6.dp else 1.dp,
                color =
                  if (isCurrentlyEditing) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline,
              ),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  modifier = Modifier.size(52.dp),
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                ) {
                  if (thumb != null) {
                    Image(
                      bitmap = thumb,
                      contentDescription = item.titulo,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  } else {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.Event,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }

                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = item.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = item.formattedDateTimeSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = item.lugar,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (isCurrentlyEditing) {
                    InfoBadgePill(
                      text = "Editando arriba",
                      containerColor = MaterialTheme.colorScheme.primaryContainer,
                      contentColor = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(8.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(modifier = Modifier.height(4.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = { startEditing(item) },
                  modifier = Modifier.testTag("admin_event_edit_${item.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Editar evento",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "✏️ Editar",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                TextButton(
                  onClick = { deletingEvent = item },
                  modifier = Modifier.testTag("admin_event_delete_${item.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Eliminar evento",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Eliminar",
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  val targetDelete = deletingEvent
  if (targetDelete != null) {
    AlertDialog(
      onDismissRequest = { deletingEvent = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Eliminar evento") },
      text = { Text("¿Seguro que deseas eliminar \"${targetDelete.titulo}\" del calendario?") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteEvent(targetDelete.id) { ok, msg ->
              onFeedback(!ok, msg)
              Toast.makeText(
                context,
                msg,
                if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG,
              ).show()
              if (ok && editingEvent?.id == targetDelete.id) {
                resetForm()
              }
              deletingEvent = null
            }
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Eliminar")
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingEvent = null }) { Text("Cancelar") }
      },
    )
  }

  val alertTitle = statusDialogTitle
  val alertBody = statusDialogBody
  if (alertTitle != null && alertBody != null) {
    AlertDialog(
      onDismissRequest = {
        statusDialogTitle = null
        statusDialogBody = null
      },
      containerColor =
        if (statusDialogIsError) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.surface,
      icon = {
        Icon(
          imageVector =
            if (statusDialogIsError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
          contentDescription = null,
          tint =
            if (statusDialogIsError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(32.dp),
        )
      },
      title = {
        Text(
          text = alertTitle,
          fontWeight = FontWeight.Bold,
          color =
            if (statusDialogIsError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
        )
      },
      text = {
        Text(
          text = alertBody,
          color =
            if (statusDialogIsError) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (statusDialogIsError) FontWeight.SemiBold else FontWeight.Normal,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            statusDialogTitle = null
            statusDialogBody = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (statusDialogIsError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
              contentColor =
                if (statusDialogIsError) MaterialTheme.colorScheme.onError
                else MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
          Text("Aceptar")
        }
      },
    )
  }
}
