package app.kinderread.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.Crew
import app.kinderread.game.Neighbourhood
import app.kinderread.game.PupHouse
import app.kinderread.game.TownMap

private val Page = Color(0xFFFFF4DE)
private val Edge = Color(0xFFE8D6B0)
private val Soft = Color(0xFFF1F3F7)
private val Muted = Color(0xFF4A5468)

/** My town book: stars, each neighbourhood, friends helped, and the way to the pup house and Practice. */
@Composable
fun TownBookScreen(viewModel: ReaderViewModel) {
    val stars by viewModel.stars.collectAsStateWithLifecycle()
    val chosen by viewModel.pup.collectAsStateWithLifecycle()
    val musicOn by viewModel.musicOn.collectAsStateWithLifecycle()
    val total = PupHouse.totalStars(stars)
    val nextTreat = PupHouse.nextTreat(stars)
    val friends = TownMap.friendsHelped(stars)
    val here = TownMap.currentHood(stars)
    val allDone = TownMap.current(stars) == null

    LazyColumn(
        Modifier.fillMaxSize().background(Page).safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoundButton("🗺️", "Back to the map", Color.White, viewModel::goHome)
                Text("My town", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MapInk, modifier = Modifier.weight(1f))
                RoundButton("🔊", "Read this page", Color(0xFF2F6FDE), viewModel::sayBookHelp)
            }
        }
        item {
            BookCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("⭐", fontSize = 44.sp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$total stars", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MapInk)
                        val goal = nextTreat?.starsNeeded ?: total
                        val from = PupHouse.treats.lastOrNull { it.starsNeeded <= total }?.starsNeeded ?: 0
                        LinearProgressIndicator(
                            progress = { if (goal > from) (total - from).toFloat() / (goal - from) else 1f },
                            modifier = Modifier.fillMaxWidth().height(14.dp),
                            color = Sun,
                            trackColor = Soft,
                        )
                        Text(
                            nextTreat?.let { "${it.starsNeeded - total} more for the ${it.name} ${it.emoji}" } ?: "Every treat is yours! 🎉",
                            fontSize = 15.sp,
                            color = Muted,
                        )
                    }
                }
            }
        }
        items(TownMap.hoods, key = { it.index }) { hood ->
            val open = TownMap.isHoodOpen(hood.index, stars)
            HoodCard(
                hood = hood,
                open = open,
                isHere = open && hood.index == here && !allDone,
                done = TownMap.levelsIn(hood.index).all { TownMap.isDone(it, stars) },
                placeStars = TownMap.levelsIn(hood.index).map { TownMap.stars(it, stars) },
                pupGear = Color((chosen ?: Crew.all.first()).gear),
                onTap = { viewModel.showHood(hood.index) },
            )
        }
        item {
            BookCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Friends we helped", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = MapInk)
                    val slots = TownMap.levels.count { it is app.kinderread.game.ChallengeLevel }
                    (0 until slots).chunked(6).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { i ->
                                val friend = friends.getOrNull(i)
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .then(
                                            if (friend != null) Modifier.background(Page, RoundedCornerShape(14.dp))
                                            else Modifier.border(2.dp, Color(0xFFD5DBE6), RoundedCornerShape(14.dp)),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (friend != null) Text(friend.emoji, fontSize = 26.sp, modifier = Modifier.semantics { contentDescription = friend.name })
                                }
                            }
                            // Keep a short last row the same size as the others.
                            repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigOutlineButton("🏡  Pup house", Modifier.weight(1f), viewModel::openPupHouse)
                BigOutlineButton("📚  Practice", Modifier.weight(1f), viewModel::openPractice)
            }
        }
        item { MusicSwitch(musicOn, viewModel::setMusicOn) }
    }
}

/** For grown-ups: background music on or off (SND-5). Kept small and last, out of the child's way. */
@Composable
private fun MusicSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Soft, RoundedCornerShape(20.dp))
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🎵  Music (grown-ups)", fontSize = 16.sp, color = Muted, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = null)
    }
}

@Composable
private fun BookCard(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(24.dp))
            .border(2.dp, Edge, RoundedCornerShape(24.dp))
            .padding(14.dp),
    ) { content() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HoodCard(
    hood: Neighbourhood,
    open: Boolean,
    isHere: Boolean,
    done: Boolean,
    placeStars: List<Int>,
    pupGear: Color,
    onTap: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (open) 1f else 0.55f)
            .background(Color.White, RoundedCornerShape(24.dp))
            .border(if (isHere) 3.dp else 2.dp, if (isHere) pupGear else Edge, RoundedCornerShape(24.dp))
            .clickable(onClick = onTap)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(72.dp).background(Color(hood.ground), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) { BuildingArt(hood.places.first().building, hood.name, Modifier.size(56.dp, 46.dp)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(hood.name, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = MapInk)
                when {
                    done -> Badge("Done", Color(0xFF2E7D32), Color.White)
                    isHere -> Badge("Here now", Page, MapInk)
                }
            }
            Text(
                (if (hood.index < TownMap.SOUND_HOODS) "Sounds: " else "Learn: ") + hood.sounds,
                fontSize = 13.sp,
                color = Muted,
            )
            if (open) {
                // Wraps: the later neighbourhoods have 8 places (G-1).
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    placeStars.forEachIndexed { i, s ->
                        Box(
                            Modifier.size(34.dp).background(if (s > 0) Page else Soft, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                when {
                                    s > 0 -> "$s★"
                                    i == placeStars.lastIndex -> "🎉"
                                    else -> ""
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MapInk,
                            )
                        }
                    }
                }
            } else {
                Text("Not open yet", fontSize = 15.sp, color = Muted)
            }
        }
    }
}

@Composable
private fun Badge(text: String, bg: Color, fg: Color) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = fg,
        modifier = Modifier.background(bg, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
internal fun RoundButton(icon: String, label: String, bg: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .background(bg, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(icon, fontSize = 28.sp) }
}

@Composable
internal fun BigOutlineButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(64.dp)
            .background(Color.White, RoundedCornerShape(32.dp))
            .border(3.dp, Color(0xFF2F6FDE), RoundedCornerShape(32.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2F6FDE)) }
}
