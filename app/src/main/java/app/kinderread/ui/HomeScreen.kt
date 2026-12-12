package app.kinderread.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.GameSection
import app.kinderread.game.Mission
import app.kinderread.game.Missions
import app.kinderread.game.doneCount
import app.kinderread.ui.theme.ReaderColors

@Composable
fun HomeScreen(viewModel: ReaderViewModel) {
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val openSections by viewModel.openSections.collectAsStateWithLifecycle()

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
            Text("Pick a mission. Read words to save the day!", fontSize = 18.sp, color = ReaderColors.Word)
        }
        item { BadgeShelf(viewModel.missions, stars) }
        item {
            Button(
                onClick = viewModel::openPupHouse,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8D6E63)),
                contentPadding = PaddingValues(14.dp),
            ) { Text("🏡  Visit the pup house", fontSize = 20.sp) }
        }
        gameSection(
            section = GameSection.Match,
            title = "🚨 Rescue missions",
            subtitle = "Read the word, tap the picture",
            missions = Missions.match,
            open = GameSection.Match in openSections,
            stars = stars,
            viewModel = viewModel,
        )
        gameSection(
            section = GameSection.Build,
            title = "🔨 Fix-it missions",
            subtitle = "Build the word with letters",
            missions = Missions.build,
            open = GameSection.Build in openSections,
            stars = stars,
            viewModel = viewModel,
        )
        gameSection(
            section = GameSection.Trace,
            title = "⚡ Power-up missions",
            subtitle = "Trace letters to charge the gadgets",
            missions = Missions.trace,
            open = GameSection.Trace in openSections,
            stars = stars,
            viewModel = viewModel,
        )
        item {
            Button(
                onClick = viewModel::openPractice,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ReaderColors.Secondary),
                contentPadding = PaddingValues(18.dp),
            ) { Text("📖  Practice words", fontSize = 22.sp) }
        }
    }
}

/** One game on Rescue HQ: a header to tap open or closed, then its missions when open. */
private fun LazyListScope.gameSection(
    section: GameSection,
    title: String,
    subtitle: String,
    missions: List<Mission>,
    open: Boolean,
    stars: Map<String, Int>,
    viewModel: ReaderViewModel,
) {
    item(key = "header_${section.name}") {
        SectionHeader(
            title = title,
            subtitle = subtitle,
            done = doneCount(missions, stars),
            total = missions.size,
            open = open,
            onToggle = { viewModel.toggleSection(section) },
            modifier = Modifier.animateItem(),
        )
    }
    if (open) {
        items(missions, key = { it.id }) { mission ->
            MissionCard(mission, stars[mission.id] ?: 0, Modifier.animateItem()) { viewModel.openMission(mission) }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    done: Int,
    total: Int,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val arrowTurn by animateFloatAsState(if (open) 180f else 0f, label = "arrow")
    Card(
        onClick = onToggle,
        modifier = modifier
            .fillMaxWidth()
            .semantics { stateDescription = if (open) "Open" else "Closed" },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ReaderColors.Glow),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
                Text(subtitle, fontSize = 16.sp, color = ReaderColors.Word)
                Text("🏅 $done of $total done", fontSize = 15.sp, color = ReaderColors.Word)
            }
            Box(
                Modifier.size(52.dp).background(Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("▼", fontSize = 26.sp, color = ReaderColors.Word, modifier = Modifier.rotate(arrowTurn))
            }
        }
    }
}

@Composable
private fun BadgeShelf(missions: List<Mission>, stars: Map<String, Int>) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF8D6E63)),
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("My badges", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            missions.chunked(5).forEach { shelf ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    shelf.forEach { m ->
                        val earned = (stars[m.id] ?: 0) > 0
                        Box(
                            Modifier
                                .size(54.dp)
                                .background(if (earned) Color(0xFFFFE082) else Color(0x33FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (earned) m.badge else "❔",
                                fontSize = 28.sp,
                                modifier = Modifier.alpha(if (earned) 1f else 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionCard(mission: Mission, stars: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ReaderColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${mission.vehicle}${mission.pupEmoji}", fontSize = 40.sp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(mission.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
                Text("with ${mission.pup}", fontSize = 16.sp, color = ReaderColors.Word)
                StarRow(stars, size = 20)
            }
            Text(mission.victim, fontSize = 36.sp)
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
