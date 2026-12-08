package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun KhataTheme(content: @Composable () -> Unit) {
  // Khata is part of the same application, so it must inherit the user's selected palette.
  MaterialTheme(content=content)
}
