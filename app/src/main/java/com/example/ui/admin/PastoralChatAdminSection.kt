package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PastoralChatRepository
import com.example.model.DEFAULT_PASTOR_NAME
import com.example.model.PastoralChatMessage
import com.example.model.PastoralChatThread
import com.example.ui.screens.PastoralChatBubble
import com.example.ui.theme.WarmGoldAccent

@Composable
fun PastoralChatAdminSection(
  threads: List<PastoralChatThread>,
  selectedChatId: String?,
  selectedMessages: List<PastoralChatMessage>,
  adminChatsError: String?,
  isSignedInWithGoogle: Boolean,
  isSendingReply: Boolean,
  onSelectThread: (String?) -> Unit,
  onSendPastorReply: (PastoralChatThread, String, onDone: (Boolean, String) -> Unit) -> Unit,
  onSetThreadArchived: (String, Boolean, onDone: (Boolean, String) -> Unit) -> Unit,
  onFeedback: (isError: Boolean, message: String) -> Unit,
) {
  var showArchived by rememberSaveable { mutableStateOf(false) }
  var replyText by rememberSaveable(selectedChatId) { mutableStateOf("") }

  val selectedThread = remember(threads, selectedChatId) {
    threads.firstOrNull { it.chatId == selectedChatId }
  }

  if (selectedThread != null) {
    // Vista de conversación 1 a 1 dentro del Panel Pastoral
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = { onSelectThread(null) },
            modifier = Modifier.testTag("admin_chat_back_to_inbox"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Volver a la bandeja de consejería",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = selectedThread.nombreCongregante,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (selectedThread.archivado) "Conversación archivada"
                else "Respondiendo como $DEFAULT_PASTOR_NAME",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Fila separada para archivar / reabrir sin encimar texto
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              val nextArchived = !selectedThread.archivado
              onSetThreadArchived(selectedThread.chatId, nextArchived) { ok, msg ->
                onFeedback(!ok, msg)
                if (ok && nextArchived) {
                  onSelectThread(null)
                }
              }
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_chat_archive_button"),
          ) {
            Icon(
              imageVector =
                if (selectedThread.archivado) Icons.Filled.Unarchive else Icons.Filled.Archive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (selectedThread.archivado) "Reabrir conversación"
                else "Cerrar y archivar conversación",
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Historial de mensajes (sin LazyColumn anidado dentro de verticalScroll)
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.background,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (selectedMessages.isEmpty()) {
              Text(
                text = "Cargando mensajes de la conversación...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              selectedMessages.forEach { msg ->
                PastoralChatBubble(
                  message = msg,
                  isPastorPerspective = true,
                )
              }
            }
          }
        }

        // Barra de respuesta del Equipo Pastoral
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = replyText,
            onValueChange = {
              if (it.length <= PastoralChatRepository.MAX_MESSAGE_LENGTH) {
                replyText = it
              }
            },
            label = { Text("Responder como Equipo Pastoral Lazos de amor") },
            minLines = 1,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
              ),
            modifier = Modifier.weight(1f).testTag("admin_chat_reply_input"),
          )

          val canSend = replyText.trim().isNotEmpty() && !isSendingReply && isSignedInWithGoogle
          Surface(
            modifier = Modifier.size(50.dp),
            shape = CircleShape,
            color =
              if (canSend) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          ) {
            IconButton(
              onClick = {
                val clean = replyText.trim()
                if (clean.isEmpty()) return@IconButton
                onSendPastorReply(selectedThread, clean) { ok, msg ->
                  if (ok) {
                    replyText = ""
                  } else {
                    onFeedback(true, msg)
                  }
                }
              },
              enabled = canSend,
              modifier = Modifier.testTag("admin_chat_reply_send"),
            ) {
              if (isSendingReply) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = "Enviar respuesta pastoral",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
    return
  }

  // Vista de bandeja de conversaciones
  val activeThreads = remember(threads) { threads.filterNot { it.archivado } }
  val archivedThreads = remember(threads) { threads.filter { it.archivado } }
  val unreadCount = remember(activeThreads) { activeThreads.count { it.noLeidoAdmin } }
  val visibleThreads = if (showArchived) archivedThreads else activeThreads

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Forum,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "Bandeja de Consejería (${activeThreads.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (unreadCount > 0) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Text(
              text = "$unreadCount nuevo${if (unreadCount == 1) "" else "s"}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      Text(
        text = "Atiende conversaciones privadas 1 a 1 en tiempo real con miembros de Lazos de amor.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = !showArchived,
          onClick = { showArchived = false },
          label = {
            Text(
              text = "Activas (${activeThreads.size})",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.testTag("admin_chat_filter_active"),
        )
        FilterChip(
          selected = showArchived,
          onClick = { showArchived = true },
          label = {
            Text(
              text = "Archivadas (${archivedThreads.size})",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.testTag("admin_chat_filter_archived"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      if (adminChatsError != null) {
        Text(
          text = adminChatsError,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      } else if (!isSignedInWithGoogle) {
        Text(
          text = "Conecta tu cuenta Google de administrador arriba para ver y responder los chats de consejería.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else if (visibleThreads.isEmpty()) {
        Text(
          text =
            if (showArchived) "No hay conversaciones archivadas."
            else "Aún no hay conversaciones de consejería activas.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        visibleThreads.forEach { thread ->
          val isUnread = thread.noLeidoAdmin && !thread.archivado
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("admin_chat_thread_${thread.chatId}"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.background,
            border =
              BorderStroke(
                width = if (isUnread) 1.6.dp else 1.dp,
                color = if (isUnread) WarmGoldAccent else MaterialTheme.colorScheme.outline,
              ),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = thread.nombreCongregante,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                if (isUnread) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ) {
                    Text(
                      text = "Sin leer",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
                Text(
                  text = thread.formattedTime,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  softWrap = false,
                )
              }

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text = thread.ultimoMensaje.ifBlank { "Sin mensajes aún" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )

              Spacer(modifier = Modifier.height(10.dp))
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(modifier = Modifier.height(6.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TextButton(
                  onClick = {
                    onSetThreadArchived(thread.chatId, !thread.archivado) { ok, msg ->
                      onFeedback(!ok, msg)
                    }
                  },
                ) {
                  Icon(
                    imageVector =
                      if (thread.archivado) Icons.Filled.Unarchive else Icons.Filled.Archive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = if (thread.archivado) "Reabrir" else "Archivar",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Button(
                  onClick = { onSelectThread(thread.chatId) },
                  shape = RoundedCornerShape(10.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                  Text(
                    text = "Responder",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
