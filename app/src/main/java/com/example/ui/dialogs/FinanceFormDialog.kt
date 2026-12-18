package com.example.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Shared viewport keeps the form's primary action reachable while fields scroll. */
@Composable
internal fun FinanceFormDialog(
  onDismiss: () -> Unit,
  tag: String,
  header: @Composable ColumnScope.() -> Unit,
  footer: @Composable ColumnScope.() -> Unit,
  body: @Composable ColumnScope.() -> Unit
) {
  Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
    Card(
      modifier = Modifier.safeDrawingPadding().imePadding().padding(horizontal = 12.dp, vertical = 10.dp)
        .widthIn(max = 560.dp).fillMaxWidth().testTag(tag),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
      Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 8.dp), content = header)
        Column(
          Modifier.weight(1f, fill = false).fillMaxWidth().testTag("${tag}_fields")
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp),
          content = body
        )
        HorizontalDivider()
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp), content = footer)
      }
    }
  }
}
