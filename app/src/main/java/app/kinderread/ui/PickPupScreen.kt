package app.kinderread.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.game.Crew
import app.kinderread.game.Pup

private val Paper = Color(0xFFFFF4DE)
private val PaperEdge = Color(0xFFE8D6B0)

/** "Who will help today?" The child taps a pup to see and hear it, then "Let's go!". */
@Composable
fun PickPupScreen(viewModel: ReaderViewModel) {
    val picked by viewModel.pickerPup.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.sayPickerHelp() }

    Column(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Who will help today?",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MapInk,
                modifier = Modifier
                    .weight(1f)
                    .background(Color.White, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
            Box(
                Modifier
                    .size(64.dp)
                    .background(Color(0xFF2F6FDE), CircleShape)
                    .clickable(onClick = viewModel::sayPickerHelp)
                    .semantics { contentDescription = "Say it again" },
                contentAlignment = Alignment.Center,
            ) { Text("🔊", fontSize = 28.sp) }
        }

        // The picked pup and the grid scroll on short screens, so "Let's go!" below always stays in view.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // The picked pup, big, with its job and hello line.
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(28.dp))
                    .border(2.dp, PaperEdge, RoundedCornerShape(28.dp))
                    .clickable { viewModel.previewPup(picked) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PupFace(picked, 124.dp, Modifier.scale(bounce()))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(picked.name, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MapInk)
                    Text("${picked.job} ${picked.vehicle}", fontSize = 17.sp, color = Color(0xFF4A5468))
                    Text(
                        "“${picked.hello}”",
                        fontSize = 15.sp,
                        color = MapInk,
                        modifier = Modifier.background(Paper, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // Every pup, three to a row; the last row is centred.
            Crew.all.chunked(3).forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    row.forEach { pup -> PupCard(pup, pup == picked, Modifier.weight(1f, fill = false)) { viewModel.previewPup(pup) } }
                }
            }
        }
        Button(
            onClick = viewModel::confirmPup,
            modifier = Modifier.fillMaxWidth().height(84.dp),
            shape = RoundedCornerShape(42.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Sun, contentColor = MapInk),
        ) { Text("▶  Let's go!", fontSize = 30.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun PupCard(pup: Pup, picked: Boolean, modifier: Modifier, onTap: () -> Unit) {
    Column(
        modifier
            .size(width = 104.dp, height = 108.dp)
            .background(if (picked) Color(0xFFFFF9EC) else Color.White, RoundedCornerShape(24.dp))
            .border(4.dp, if (picked) Color(pup.gear) else Color.White, RoundedCornerShape(24.dp))
            .clickable(onClick = onTap)
            .semantics { contentDescription = pup.name },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PupFace(pup, 70.dp)
        Text(pup.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MapInk)
    }
}
