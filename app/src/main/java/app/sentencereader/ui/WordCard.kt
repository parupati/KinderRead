package app.sentencereader.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sentencereader.data.CardKind
import app.sentencereader.data.Part
import app.sentencereader.data.ReadingCard
import app.sentencereader.speech.Highlight
import app.sentencereader.ui.theme.ReaderColors

@Composable
fun WordCard(
    card: ReadingCard,
    highlight: Highlight,
    onPartTap: (Int) -> Unit,
    onSayWhole: () -> Unit,
    onSoundOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = ReaderColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Text(
                text = card.picture,
                fontSize = 110.sp,
                modifier = Modifier.clickable(onClick = onSayWhole),
            )
            PartsRow(card, highlight, onPartTap)
            ActionButtons(card.kind, onSayWhole, onSoundOut)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartsRow(card: ReadingCard, highlight: Highlight, onPartTap: (Int) -> Unit) {
    val fontSize = when (card.kind) {
        CardKind.SENTENCE -> 44.sp
        else -> if (card.text.length > 4) 72.sp else 88.sp
    }
    val wholeLit = highlight == Highlight.Whole
    FlowRow(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (wholeLit) ReaderColors.Glow else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(
            if (card.kind == CardKind.SENTENCE) 14.dp else 2.dp,
            Alignment.CenterHorizontally,
        ),
        verticalArrangement = Arrangement.Center,
    ) {
        card.parts.forEachIndexed { index, part ->
            PartTile(
                part = part,
                kind = card.kind,
                lit = highlight == Highlight.PartAt(index),
                fontSize = fontSize,
                onTap = { onPartTap(index) },
            )
        }
    }
}

@Composable
private fun PartTile(part: Part, kind: CardKind, lit: Boolean, fontSize: TextUnit, onTap: () -> Unit) {
    val bg by animateColorAsState(if (lit) ReaderColors.Glow else Color.Transparent, label = "partBg")
    val scale by animateFloatAsState(if (lit) 1.18f else 1f, label = "partScale")
    val color = when {
        kind == CardKind.SENTENCE -> ReaderColors.Word
        part.isVowel -> ReaderColors.Vowel
        else -> ReaderColors.Consonant
    }
    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onTap)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = part.display, fontSize = fontSize, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun ActionButtons(kind: CardKind, onSayWhole: () -> Unit, onSoundOut: () -> Unit) {
    val sayLabel = if (kind == CardKind.SENTENCE) "🔊  Read it" else "🔊  Say it"
    val slowLabel = when (kind) {
        CardKind.PHONICS -> "🐢  Sound it out"
        CardKind.SIGHT_WORD -> "🔤  Spell it"
        CardKind.SENTENCE -> "🐢  Word by word"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigButton(sayLabel, ReaderColors.Primary, onSayWhole, Modifier.weight(1f))
            BigButton(slowLabel, ReaderColors.Secondary, onSoundOut, Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun BigButton(label: String, color: Color, onClick: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(64.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}
