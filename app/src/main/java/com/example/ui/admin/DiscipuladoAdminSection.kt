package com.example.ui.admin

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DiscipuladoRepository
import com.example.model.DiscipuladoItem
import com.example.model.DiscipuladoVersiculo
import com.example.model.formatDiscipuladoDate
import com.example.ui.components.InfoBadgePill
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscipuladoAdminSection(
  discipulados: List<DiscipuladoItem>,
  isSignedInWithGoogle: Boolean,
  isMutating: Boolean,
  onCreateDiscipulado: (
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long,
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onUpdateDiscipulado: (
    discipuladoId: String,
    titulo: String,
    pasaje: String,
    fecha: String,
    fechaMillis: Long,
    resumen: String,
    contenido: String,
    preguntas: String,
    versiculos: List<DiscipuladoVersiculo>,
    onDone: (Boolean, String) -> Unit,
  ) -> Unit,
  onDeleteDiscipulado: (discipuladoId: String, onDone: (Boolean, String) -> Unit) -> Unit,
  onFeedback: (isError: Boolean, message: String) -> Unit,
  onScrollToTop: () -> Unit = {},
) {
  val context = LocalContext.current

  var editingItem by remember { mutableStateOf<DiscipuladoItem?>(null) }
  var deletingItem by remember { mutableStateOf<DiscipuladoItem?>(null) }
  var statusDialogTitle by remember { mutableStateOf<String?>(null) }
  var statusDialogBody by remember { mutableStateOf<String?>(null) }
  var statusDialogIsError by remember { mutableStateOf(false) }

  var titulo by remember { mutableStateOf("") }
  var pasaje by remember { mutableStateOf("") }
  var fechaMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var fecha by remember { mutableStateOf(formatDiscipuladoDate(fechaMillis)) }
  var resumen by remember { mutableStateOf("") }
  var contenido by remember { mutableStateOf("") }
  var preguntas by remember { mutableStateOf("") }

  var draftCita by remember { mutableStateOf("") }
  var draftTexto by remember { mutableStateOf("") }
  val versiculosList = remember { mutableStateListOf<DiscipuladoVersiculo>() }

  fun resetForm() {
    editingItem = null
    titulo = ""
    pasaje = ""
    val now = System.currentTimeMillis()
    fechaMillis = now
    fecha = formatDiscipuladoDate(now)
    resumen = ""
    contenido = ""
    preguntas = ""
    draftCita = ""
    draftTexto = ""
    versiculosList.clear()
  }

  fun startEditing(item: DiscipuladoItem) {
    editingItem = item
    titulo = item.titulo
    pasaje = item.pasaje
    fechaMillis = item.effectiveFechaMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
    fecha = item.fecha
    resumen = item.resumen
    contenido = item.effectiveContenido
    preguntas = item.preguntas
    draftCita = ""
    draftTexto = ""
    versiculosList.clear()
    versiculosList.addAll(item.versiculos)
    onScrollToTop()
  }

  val isEditing = editingItem != null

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
            text = if (isEditing) "Editar Discipulado" else "Nuevo Discipulado",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              if (isEditing) {
                "Modifica el tema, pasaje, contenido o preguntas y actualiza en tiempo real."
              } else {
                "Se guarda en Firestore y aparece al instante en los teléfonos de toda la congregación."
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (isEditing) {
          TextButton(
            onClick = { resetForm() },
            modifier = Modifier.testTag("admin_discipulado_cancel_edit_button"),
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
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_TITLE_LENGTH) titulo = it },
        label = { Text("Título / Tema del discipulado") },
        placeholder = { Text("Ej. Viviendo en la Gracia de Dios") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_title_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = pasaje,
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_PASAJE_LENGTH) pasaje = it },
        label = { Text("Pasaje bíblico principal") },
        placeholder = { Text("Ej. Efesios 1:3-14 · Juan 15:1-8") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_pasaje_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = fecha,
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_FECHA_LENGTH) fecha = it },
        label = { Text("Fecha del estudio") },
        placeholder = { Text("Ej. 12 de diciembre de 2026") },
        singleLine = true,
        trailingIcon = {
          IconButton(
            onClick = {
              val cal = Calendar.getInstance().apply { timeInMillis = fechaMillis }
              DatePickerDialog(
                context,
                { _, y, m, d ->
                  val nowCal = Calendar.getInstance()
                  val picked =
                    Calendar.getInstance().apply {
                      set(Calendar.YEAR, y)
                      set(Calendar.MONTH, m)
                      set(Calendar.DAY_OF_MONTH, d)
                      set(Calendar.HOUR_OF_DAY, nowCal.get(Calendar.HOUR_OF_DAY))
                      set(Calendar.MINUTE, nowCal.get(Calendar.MINUTE))
                      set(Calendar.SECOND, nowCal.get(Calendar.SECOND))
                    }
                  fechaMillis = picked.timeInMillis
                  fecha = formatDiscipuladoDate(picked.timeInMillis)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
              ).show()
            },
            modifier = Modifier.testTag("admin_discipulado_date_picker"),
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = "Elegir fecha en calendario",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_date_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = resumen,
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_RESUMEN_LENGTH) resumen = it },
        label = { Text("¿De qué trató? (opcional)") },
        placeholder = { Text("Breve descripción del tema visto en el discipulado") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_resumen_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = contenido,
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_PALABRA_LENGTH) contenido = it },
        label = { Text("Contenido / Palabra impartida") },
        placeholder = { Text("Escribe aquí el mensaje completo. Se respetarán todos tus saltos de línea y párrafos.") },
        minLines = 6,
        maxLines = 16,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_palabra_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = preguntas,
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_PREGUNTAS_LENGTH) preguntas = it },
        label = { Text("Preguntas de reflexión (opcional)") },
        placeholder = { Text("1. ¿Qué te habló Dios en este estudio?\n2. ¿Cómo lo aplicarás esta semana?") },
        minLines = 3,
        maxLines = 8,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_preguntas_input"),
      )

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.MenuBook,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Versículos clave adicionales (${versiculosList.size})",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Agrega citas bíblicas de apoyo para el estudio. El texto del versículo es opcional.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = draftCita,
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_VERSE_CITA_LENGTH) draftCita = it },
        label = { Text("Cita bíblica (ej. Juan 3:16)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_verse_cita_input"),
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedTextField(
        value = draftTexto,
        onValueChange = { if (it.length <= DiscipuladoRepository.MAX_VERSE_TEXT_LENGTH) draftTexto = it },
        label = { Text("Texto del versículo (opcional)") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("admin_discipulado_verse_texto_input"),
      )

      Spacer(modifier = Modifier.height(8.dp))

      OutlinedButton(
        onClick = {
          val cleanCita = draftCita.trim()
          if (cleanCita.isBlank()) {
            onFeedback(true, "Escribe la cita bíblica antes de agregar el versículo.")
          } else if (versiculosList.size >= DiscipuladoRepository.MAX_VERSICULOS) {
            onFeedback(true, "Máximo ${DiscipuladoRepository.MAX_VERSICULOS} versículos por discipulado.")
          } else {
            versiculosList.add(
              DiscipuladoVersiculo(
                cita = cleanCita,
                texto = draftTexto.trim(),
              )
            )
            draftCita = ""
            draftTexto = ""
          }
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_discipulado_add_verse_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Agregar versículo",
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }

      if (versiculosList.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          versiculosList.forEachIndexed { index, versiculo ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = versiculo.cita,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  if (versiculo.texto.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "\"${versiculo.texto}\"",
                      style = MaterialTheme.typography.bodySmall,
                      fontStyle = FontStyle.Italic,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 3,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                IconButton(
                  onClick = { versiculosList.removeAt(index) },
                  modifier = Modifier.size(48.dp).testTag("admin_discipulado_remove_verse_$index"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Quitar versículo ${versiculo.cita}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = {
          val pendingCita = draftCita.trim()
          val finalVersiculos =
            if (pendingCita.isNotBlank() && versiculosList.size < DiscipuladoRepository.MAX_VERSICULOS) {
              versiculosList.toList() +
                DiscipuladoVersiculo(cita = pendingCita, texto = draftTexto.trim())
            } else {
              versiculosList.toList()
            }

          when {
            titulo.isBlank() -> {
              val msg = "Escribe el título o tema del discipulado."
              onFeedback(true, msg)
              Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            fecha.isBlank() -> {
              val msg = "Indica la fecha del estudio."
              onFeedback(true, msg)
              Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            contenido.isBlank() -> {
              val msg = "Escribe el contenido o enseñanza completa."
              onFeedback(true, msg)
              Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            else -> {
              val targetEdit = editingItem
              val resolvedMillis =
                if (targetEdit != null) {
                  fechaMillis.takeIf { it > 0L } ?: targetEdit.effectiveFechaMillis
                } else {
                  fechaMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                }
              if (targetEdit != null) {
                onUpdateDiscipulado(
                  targetEdit.id,
                  titulo,
                  pasaje,
                  fecha,
                  resolvedMillis,
                  resumen,
                  contenido,
                  preguntas,
                  finalVersiculos,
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
                      "El discipulado \"$savedTitle\" se actualizó en Firestore.\n\n$msg"
                  } else {
                    statusDialogIsError = true
                    statusDialogTitle = "Error al actualizar en Firestore"
                    statusDialogBody = msg
                  }
                }
              } else {
                onCreateDiscipulado(
                  titulo,
                  pasaje,
                  fecha,
                  resolvedMillis,
                  resumen,
                  contenido,
                  preguntas,
                  finalVersiculos,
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
                    statusDialogTitle = "¡Discipulado publicado!"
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
        enabled = !isMutating,
        modifier =
          Modifier.fillMaxWidth().height(52.dp).testTag("admin_discipulado_publish_button"),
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
          Text(if (isEditing) "Guardando en Firebase..." else "Publicando en Firebase...")
        } else {
          Icon(
            imageVector = Icons.Filled.CloudUpload,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isEditing) "Guardar Cambios" else "Guardar y Publicar Discipulado",
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  // Lista de discipulados publicados para editar o eliminar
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
          imageVector = Icons.Filled.AutoStories,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Discipulados Publicados (${discipulados.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
      Text(
        text = "Sincronizados en tiempo real (más recientes primero). Toca Editar para actualizar cualquier estudio.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (discipulados.isEmpty()) {
        Text(
          text = "No hay discipulados publicados todavía.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        discipulados.forEach { item ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                InfoBadgePill(
                  text = item.fecha,
                  icon = Icons.Filled.CalendarMonth,
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                )
                if (item.pasaje.isNotBlank()) {
                  InfoBadgePill(
                    text = item.pasaje,
                    icon = Icons.Filled.MenuBook,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = item.titulo,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              val previewText = item.resumen.ifBlank { item.effectiveContenido }
              if (previewText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = previewText,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Spacer(modifier = Modifier.height(8.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(modifier = Modifier.height(4.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = { startEditing(item) },
                  modifier = Modifier.testTag("admin_discipulado_edit_${item.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Editar",
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                TextButton(
                  onClick = { deletingItem = item },
                  modifier = Modifier.testTag("admin_discipulado_delete_${item.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Eliminar",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

  val targetDelete = deletingItem
  if (targetDelete != null) {
    AlertDialog(
      onDismissRequest = { deletingItem = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = { Text("Eliminar discipulado") },
      text = {
        Text("¿Seguro que deseas eliminar \"${targetDelete.titulo}\" de Firestore y de la sección de Discipulado?")
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteDiscipulado(targetDelete.id) { ok, msg ->
              onFeedback(!ok, msg)
              Toast.makeText(
                context,
                msg,
                if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG,
              ).show()
              if (ok && editingItem?.id == targetDelete.id) {
                resetForm()
              }
              deletingItem = null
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
        TextButton(onClick = { deletingItem = null }) { Text("Cancelar") }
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
