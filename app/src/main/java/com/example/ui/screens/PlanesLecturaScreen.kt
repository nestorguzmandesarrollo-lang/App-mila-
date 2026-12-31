package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bible.ReadingPlanDay
import com.example.bible.ReadingPlanDuration
import com.example.bible.ReadingPlanFilter
import com.example.bible.ReadingPlanUiState
import com.example.ui.components.PageTitleHeader
import com.example.ui.components.bounceOnPress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanesLecturaScreen(
  state: ReadingPlanUiState,
  onSelectDuration: (ReadingPlanDuration) -> Unit,
  onSelectFilter: (ReadingPlanFilter) -> Unit,
  onSelectMonthFilter: (Int?) -> Unit,
  onToggleDay: (Int) -> Unit,
  onResetActivePlan: () -> Unit,
  onOpenBiblePortion: (bookId: Int, chapter: Int) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val gridState = rememberLazyGridState()
  var showResetDialog by remember { mutableStateOf(false) }

  LaunchedEffect(state.selectedDuration, state.selectedFilter, state.selectedMonthFilter) {
    gridState.scrollToItem(0)
  }

  val visibleDays =
    remember(
      state.selectedDuration,
      state.selectedFilter,
      state.selectedMonthFilter,
      state.completedOneYearDays,
      state.completedSixMonthsDays,
    ) {
      state.visibleDays
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Planes de Lectura",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("reading_plans_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Regresar",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 20.dp

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 148.dp),
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().testTag("reading_plan_grid"),
        contentPadding =
          PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = 14.dp,
            bottom = 28.dp,
          ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item(
          key = "reading_plan_header",
          span = { GridItemSpan(maxLineSpan) },
          contentType = "header",
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            PageTitleHeader(
              title = "Planes de Lectura",
              eyebrow = "BIBLIA COMPLETA · 66 LIBROS",
            )

            Spacer(modifier = Modifier.height(14.dp))

            ReadingPlanSegmentedSelector(
              selectedDuration = state.selectedDuration,
              onSelectDuration = onSelectDuration,
            )

            Spacer(modifier = Modifier.height(14.dp))

            ReadingPlanProgressCard(
              duration = state.selectedDuration,
              completedCount = state.completedCount,
              totalDays = state.totalDays,
              progressFraction = state.progressFraction,
              progressPercent = state.progressPercent,
              onRequestReset = { showResetDialog = true },
            )

            Spacer(modifier = Modifier.height(14.dp))

            ReadingPlanFilterRow(
              selectedFilter = state.selectedFilter,
              totalCount = state.totalDays,
              completedCount = state.completedCount,
              onSelectFilter = onSelectFilter,
            )

            Spacer(modifier = Modifier.height(10.dp))

            ReadingPlanMonthBlockRow(
              monthCount = state.selectedDuration.monthCount,
              selectedMonth = state.selectedMonthFilter,
              onSelectMonth = onSelectMonthFilter,
            )

            Spacer(modifier = Modifier.height(4.dp))
          }
        }

        if (visibleDays.isEmpty()) {
          item(
            key = "reading_plan_empty",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "empty_state",
          ) {
            ReadingPlanEmptyStateCard(
              selectedFilter = state.selectedFilter,
              selectedMonth = state.selectedMonthFilter,
              onResetFilters = {
                onSelectFilter(ReadingPlanFilter.ALL)
                onSelectMonthFilter(null)
              },
            )
          }
        } else {
          val completedSet = state.activeCompletedDays
          items(
            items = visibleDays,
            key = { "${state.selectedDuration.storageKey}_${it.dayNumber}" },
            contentType = { "reading_day_cell" },
          ) { day ->
            val isCompleted = day.dayNumber in completedSet
            ReadingPlanDayCell(
              day = day,
              isCompleted = isCompleted,
              onToggle = { onToggleDay(day.dayNumber) },
              onOpenInBible = {
                onOpenBiblePortion(day.primaryBookId, day.primaryStartChapter)
              },
            )
          }
        }
      }
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = "¿Reiniciar progreso?",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      text = {
        Text(
          text =
            "Se desmarcarán los ${state.completedCount} días completados del plan de ${state.selectedDuration.label}. El progreso del otro plan permanecerá intacto.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showResetDialog = false
            onResetActivePlan()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.testTag("reading_plan_confirm_reset_button"),
        ) {
          Text("Sí, reiniciar", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showResetDialog = false },
          modifier = Modifier.testTag("reading_plan_cancel_reset_button"),
        ) {
          Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      },
    )
  }
}

@Composable
private fun ReadingPlanSegmentedSelector(
  selectedDuration: ReadingPlanDuration,
  onSelectDuration: (ReadingPlanDuration) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("reading_plan_duration_selector"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shadowElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ReadingPlanDuration.entries.forEach { duration ->
        val selected = duration == selectedDuration
        val interactionSource = remember { MutableInteractionSource() }
        val bgColor by
          animateColorAsState(
            targetValue =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface,
            animationSpec = tween(180),
            label = "reading_plan_tab_bg_${duration.storageKey}",
          )
        val contentColor by
          animateColorAsState(
            targetValue =
              if (selected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(180),
            label = "reading_plan_tab_text_${duration.storageKey}",
          )

        Surface(
          onClick = { onSelectDuration(duration) },
          interactionSource = interactionSource,
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 52.dp)
              .bounceOnPress(interactionSource)
              .testTag("reading_plan_tab_${duration.storageKey.lowercase()}"),
          shape = RoundedCornerShape(12.dp),
          color = bgColor,
          tonalElevation = 0.dp,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = duration.label,
              style = MaterialTheme.typography.titleSmall,
              color = contentColor,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 2,
              textAlign = TextAlign.Center,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = duration.shortSublabel,
              style = MaterialTheme.typography.labelSmall,
              color = contentColor.copy(alpha = if (selected) 0.92f else 0.78f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReadingPlanProgressCard(
  duration: ReadingPlanDuration,
  completedCount: Int,
  totalDays: Int,
  progressFraction: Float,
  progressPercent: Int,
  onRequestReset: () -> Unit,
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = progressFraction.coerceIn(0f, 1f),
      animationSpec = tween(220),
      label = "reading_plan_progress_bar",
    )

  Card(
    modifier = Modifier.fillMaxWidth().testTag("reading_plan_progress_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "PROGRESO · PLAN ${duration.label.uppercase()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "$completedCount / $totalDays completados · $progressPercent%",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("reading_plan_progress_text"),
          )
        }

        TextButton(
          onClick = onRequestReset,
          enabled = completedCount > 0,
          modifier = Modifier.testTag("reading_plan_reset_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.RestartAlt,
            contentDescription = "Reiniciar progreso",
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Reiniciar",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primaryContainer)
      ) {
        Box(
          modifier =
            Modifier.fillMaxHeight()
              .fillMaxWidth(animatedProgress.coerceAtLeast(if (completedCount > 0) 0.02f else 0f))
              .clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.primary)
        )
      }
    }
  }
}

@Composable
private fun ReadingPlanFilterRow(
  selectedFilter: ReadingPlanFilter,
  totalCount: Int,
  completedCount: Int,
  onSelectFilter: (ReadingPlanFilter) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ReadingPlanFilter.entries.forEach { filter ->
      val selected = filter == selectedFilter
      val countLabel =
        when (filter) {
          ReadingPlanFilter.ALL -> "$totalCount"
          ReadingPlanFilter.PENDING -> "${(totalCount - completedCount).coerceAtLeast(0)}"
          ReadingPlanFilter.COMPLETED -> "$completedCount"
        }

      Surface(
        onClick = { onSelectFilter(filter) },
        modifier =
          Modifier.weight(1f)
            .defaultMinSize(minHeight = 44.dp)
            .testTag("reading_plan_filter_${filter.name.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.surface,
        contentColor =
          if (selected) MaterialTheme.colorScheme.onPrimary
          else MaterialTheme.colorScheme.onSurfaceVariant,
        border =
          BorderStroke(
            width = 1.dp,
            color =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline,
          ),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = filter.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = countLabel,
            style = MaterialTheme.typography.labelSmall,
            color =
              (if (selected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.85f),
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun ReadingPlanMonthBlockRow(
  monthCount: Int,
  selectedMonth: Int?,
  onSelectMonth: (Int?) -> Unit,
) {
  LazyRow(
    modifier = Modifier.fillMaxWidth().testTag("reading_plan_month_chips"),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    item(key = "month_all") {
      MonthBlockChip(
        label = "Todos los meses",
        selected = selectedMonth == null,
        onClick = { onSelectMonth(null) },
        testTag = "reading_plan_month_all",
      )
    }
    items(items = (1..monthCount).toList(), key = { "month_$it" }) { month ->
      MonthBlockChip(
        label = "Mes $month",
        selected = selectedMonth == month,
        onClick = { onSelectMonth(month) },
        testTag = "reading_plan_month_$month",
      )
    }
  }
}

@Composable
private fun MonthBlockChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag(testTag),
    shape = RoundedCornerShape(50),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surface,
    contentColor =
      if (selected) MaterialTheme.colorScheme.primary
      else MaterialTheme.colorScheme.onSurfaceVariant,
    border =
      BorderStroke(
        width = if (selected) 1.3.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ReadingPlanDayCell(
  day: ReadingPlanDay,
  isCompleted: Boolean,
  onToggle: () -> Unit,
  onOpenInBible: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val containerColor by
    animateColorAsState(
      targetValue =
        if (isCompleted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surface,
      animationSpec = tween(160),
      label = "reading_day_bg_${day.dayNumber}",
    )
  val borderColor by
    animateColorAsState(
      targetValue =
        if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.outline,
      animationSpec = tween(160),
      label = "reading_day_border_${day.dayNumber}",
    )

  Card(
    onClick = onToggle,
    interactionSource = interactionSource,
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 114.dp)
        .bounceOnPress(interactionSource)
        .semantics {
          role = Role.Checkbox
          toggleableState = if (isCompleted) ToggleableState.On else ToggleableState.Off
        }
        .testTag("reading_plan_day_card_${day.dayNumber}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(width = if (isCompleted) 1.5.dp else 1.dp, color = borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Día ${day.dayNumber}",
            style = MaterialTheme.typography.labelLarge,
            color =
              if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
              else MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = day.testamentLabel,
            style = MaterialTheme.typography.labelSmall,
            color =
              MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (isCompleted) 0.68f else 0.88f
              ),
            maxLines = 1,
          )
        }

        // Casilla de verificación clara y con área táctil amplia (48.dp)
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onToggle)
              .testTag("reading_plan_checkbox_${day.dayNumber}"),
        ) {
          Surface(
            modifier = Modifier.size(26.dp),
            shape = RoundedCornerShape(8.dp),
            color =
              if (isCompleted) MaterialTheme.colorScheme.primary
              else Color.Transparent,
            border =
              BorderStroke(
                width = 1.8.dp,
                color =
                  if (isCompleted) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
              ),
          ) {
            if (isCompleted) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = "Lectura completada",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      Text(
        text = day.portionLabel,
        style = MaterialTheme.typography.bodyMedium,
        color =
          MaterialTheme.colorScheme.onSurface.copy(
            alpha = if (isCompleted) 0.68f else 1f
          ),
        fontWeight = FontWeight.SemiBold,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (isCompleted) "Completado" else "Mes ${day.monthIndex}",
          style = MaterialTheme.typography.labelSmall,
          color =
            if (isCompleted) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Surface(
          onClick = onOpenInBible,
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          contentColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("reading_plan_open_bible_${day.dayNumber}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.MenuBook,
              contentDescription = "Leer ${day.portionLabel} en la Biblia",
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "Leer",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReadingPlanEmptyStateCard(
  selectedFilter: ReadingPlanFilter,
  selectedMonth: Int?,
  onResetFilters: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Text(
        text =
          when (selectedFilter) {
            ReadingPlanFilter.COMPLETED ->
              if (selectedMonth != null) "Aún no hay días completados en el Mes $selectedMonth."
              else "Aún no has marcado días completados."
            ReadingPlanFilter.PENDING ->
              if (selectedMonth != null) "¡Completaste todo el Mes $selectedMonth!"
              else "¡Felicidades! Completaste todo el plan."
            ReadingPlanFilter.ALL -> "No hay lecturas para mostrar."
          },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      OutlinedButton(
        onClick = onResetFilters,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
      ) {
        Text(
          text = "Mostrar todos",
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
