package app.kinderread.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.Stories
import app.kinderread.game.StoryProgress
import app.kinderread.ui.theme.ReaderColors

/** Rescue HQ: the story map. Stories open one after another; the one to play next bounces. */
@Composable
fun HomeScreen(viewModel: ReaderViewModel) {
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val nextStory = viewModel.stories.firstOrNull { !StoryProgress(it, stars).complete }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ReaderColors.Background)
            .safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("🐾 Rescue HQ", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
            Text("Pick a story and help the pups!", fontSize = 18.sp, color = ReaderColors.Word)
        }
        items(viewModel.stories, key = { it.id }) { story ->
            StoryCard(
                story = story,
                stars = stars,
                unlocked = Stories.isUnlocked(story, stars),
                isNext = story == nextStory,
                onClick = { viewModel.openStory(story) },
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = viewModel::openPupHouse,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8D6E63)),
                    contentPadding = PaddingValues(16.dp),
                ) { Text("🏡 Pup house", fontSize = 20.sp) }
                Button(
                    onClick = viewModel::openPractice,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ReaderColors.Secondary),
                    contentPadding = PaddingValues(16.dp),
                ) { Text("📖 Practice", fontSize = 20.sp) }
            }
        }
    }
}

@Composable
fun StarRow(stars: Int, size: Int) {
    Text(
        (1..3).joinToString("") { if (it <= stars) "⭐" else "☆" },
        fontSize = size.sp,
        color = Color(0xFFFFB300),
    )
}
