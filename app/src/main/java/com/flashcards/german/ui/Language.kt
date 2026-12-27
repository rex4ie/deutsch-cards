package com.flashcards.german.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalPersian = staticCompositionLocalOf { false }

@Composable
fun tr(english: String, persian: String): String =
    if (LocalPersian.current) persian else english
