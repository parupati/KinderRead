package app.kinderread.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.Crew
import app.kinderread.game.Pup
import app.kinderread.game.PupHouse
import app.kinderread.ui.theme.ReaderColors
import kotlinx.coroutines.launch

/** The crew's house: every pup lives here, and stars from the town unlock treats. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PupHouseScreen(viewModel: ReaderViewModel) {
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val total = PupHouse.totalStars(stars)
    val unlocked = PupHouse.unlockedTreats(stars)
    val next = PupHouse.nextTreat(stars)

    MissionScaffold(viewModel::goBack, "🏡 Pup house", backIcon = "🏠") {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⭐ $total stars", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
                        Text(
                            next?.let { "${it.starsNeeded - total} more for a ${it.name} ${it.emoji}" }
                                ?: "You unlocked every treat! 🎉",
                            fontSize = 18.sp,
                            color = ReaderColors.Word,
                        )
                    }
                }
            }
            items(PupHouse.crew, key = { it.name }) { pup ->
                PupRoom(pup, true, unlocked.map { it.emoji }) { viewModel.sayLine(pup.hello) }
            }
            item {
                Text("Treats", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ReaderColors.Word)
                // Wraps onto a second line: there are more treats than fit across a phone (G-12).
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PupHouse.treats.forEach { t ->
                        val got = t in unlocked
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .background(if (got) Color(0xFFFFE082) else Color(0xFFEEEEEE), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(if (got) t.emoji else "🔒", fontSize = 22.sp, modifier = Modifier.alpha(if (got) 1f else 0.5f))
                            }
                            Text("${t.starsNeeded}⭐", fontSize = 11.sp, color = ReaderColors.Word)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PupRoom(pup: Pup, isHome: Boolean, treats: List<String>, onHello: () -> Unit) {
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Card(
        onClick = {
            if (!isHome) return@Card
            onHello()
            scope.launch {
                hop.animateTo(-40f, tween(160))
                hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
            }
        },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (isHome) Color(0xFFE8F5E9) else Color(0xFFF5F5F5)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHome) 4.dp else 0.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isHome) {
                PupFace(pup, 84.dp, Modifier.graphicsLayer { translationY = hop.value })
            } else {
                Text("❔", fontSize = 56.sp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    if (isHome) "${pup.name} the ${pup.job}" else "Who lives here?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = ReaderColors.Word,
                )
                Text(
                    if (isHome) "Tap ${pup.name} to say hi!" else "",
                    fontSize = 15.sp,
                    color = ReaderColors.Word,
                )
                if (isHome && treats.isNotEmpty()) Text(treats.joinToString(" "), fontSize = 22.sp)
            }
            Text(pup.vehicle, fontSize = 36.sp, modifier = Modifier.alpha(if (isHome) 1f else 0.3f))
        }
    }
}
