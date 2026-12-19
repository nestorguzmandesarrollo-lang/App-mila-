package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Contenedor envolvente (wrapping row) construido sobre `Layout` estándar de Compose UI.
 * Evita incompatibilidades binarias entre versiones de `FlowRow` (`foundation-layout` 1.7 vs 1.9).
 */
@Composable
fun WrapFlowRow(
  modifier: Modifier = Modifier,
  horizontalSpacing: Dp = 8.dp,
  verticalSpacing: Dp = 6.dp,
  content: @Composable () -> Unit,
) {
  Layout(
    content = content,
    modifier = modifier,
  ) { measurables, constraints ->
    val hSpacingPx = horizontalSpacing.roundToPx()
    val vSpacingPx = verticalSpacing.roundToPx()
    val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)

    val rows = mutableListOf<MutableList<Placeable>>()
    val rowWidths = mutableListOf<Int>()
    val rowHeights = mutableListOf<Int>()

    var currentRow = mutableListOf<Placeable>()
    var currentRowWidth = 0
    var currentRowHeight = 0

    measurables.forEach { measurable ->
      val placeable = measurable.measure(childConstraints)
      val proposedWidth =
        if (currentRow.isEmpty()) placeable.width
        else currentRowWidth + hSpacingPx + placeable.width

      if (currentRow.isNotEmpty() && constraints.hasBoundedWidth && proposedWidth > constraints.maxWidth) {
        rows.add(currentRow)
        rowWidths.add(currentRowWidth)
        rowHeights.add(currentRowHeight)

        currentRow = mutableListOf(placeable)
        currentRowWidth = placeable.width
        currentRowHeight = placeable.height
      } else {
        currentRow.add(placeable)
        currentRowWidth = proposedWidth
        currentRowHeight = maxOf(currentRowHeight, placeable.height)
      }
    }

    if (currentRow.isNotEmpty()) {
      rows.add(currentRow)
      rowWidths.add(currentRowWidth)
      rowHeights.add(currentRowHeight)
    }

    val contentWidth = rowWidths.maxOrNull() ?: 0
    val layoutWidth =
      if (constraints.hasBoundedWidth) {
        contentWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
      } else {
        maxOf(contentWidth, constraints.minWidth)
      }

    val totalHeight =
      if (rowHeights.isEmpty()) {
        0
      } else {
        rowHeights.sum() + (rowHeights.size - 1) * vSpacingPx
      }
    val layoutHeight = totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

    layout(layoutWidth, layoutHeight) {
      var yPosition = 0
      rows.forEachIndexed { rowIndex, rowPlaceables ->
        val rowHeight = rowHeights[rowIndex]
        var xPosition = 0
        rowPlaceables.forEach { placeable ->
          val yOffset = yPosition + (rowHeight - placeable.height) / 2
          placeable.placeRelative(x = xPosition, y = yOffset)
          xPosition += placeable.width + hSpacingPx
        }
        yPosition += rowHeight + vSpacingPx
      }
    }
  }
}
