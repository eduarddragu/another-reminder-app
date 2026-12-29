package dev.eduarddragu.anotherreminderapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp

/**
 * The one title pattern of every screen: what the screen is ("New reminder", "Esselunga"), in the display serif and the accent,
 * a step under the theme's displaySmall (shared with the habit tracker) so it doesn't outweigh the cards under it.
 */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier) =
  Text(title, style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp), color = MaterialTheme.colorScheme.primary, modifier = modifier)
