package app.sentencereader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ReaderColors {
    val Background = Color(0xFFFFF8E7)
    val Card = Color(0xFFFFFFFF)
    val Vowel = Color(0xFFE53935)       // vowels red: a common phonics convention
    val Consonant = Color(0xFF1E5AA8)   // consonants blue
    val Word = Color(0xFF263238)
    val Glow = Color(0xFFFFE082)        // highlight behind the part being spoken
    val Primary = Color(0xFFFF8F00)
    val Secondary = Color(0xFF43A047)
}

@Composable
fun ReaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = ReaderColors.Primary,
            secondary = ReaderColors.Secondary,
            background = ReaderColors.Background,
            surface = ReaderColors.Card,
        ),
        content = content,
    )
}
