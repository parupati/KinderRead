package app.kinderread.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.util.Log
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.data.Deck
import app.kinderread.speech.Highlight
import app.kinderread.speech.SpeakerStatus
import app.kinderread.ui.theme.ReaderColors
import kotlinx.coroutines.launch

@Composable
fun ReaderScreen(viewModel: ReaderViewModel, onHome: () -> Unit) {
    val speech by viewModel.speech.collectAsStateWithLifecycle()
    val deckIndex by viewModel.deckIndex.collectAsStateWithLifecycle()
    val deck = viewModel.decks[deckIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ReaderColors.Background)
            .safeDrawingPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onHome) { Text("🏠", fontSize = 28.sp) }
            Box(Modifier.weight(1f)) {
                DeckChooser(viewModel.decks, deckIndex, viewModel::selectDeck)
            }
        }
        SpeechStatusBanner(speech.status)
        // key(): a new deck gets a fresh pager that starts at its first card.
        key(deckIndex) {
            CardPager(deck, speech.highlight, viewModel)
        }
    }
}

@Composable
private fun DeckChooser(decks: List<Deck>, selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(decks) { index, deck ->
            FilterChip(
                selected = index == selected,
                onClick = { onSelect(index) },
                label = { Text("${deck.emoji} ${deck.title}", fontSize = 16.sp) },
            )
        }
    }
}

@Composable
private fun CardPager(deck: Deck, highlight: Highlight, viewModel: ReaderViewModel) {
    val pagerState = rememberPagerState(pageCount = { deck.cards.size })
    val scope = rememberCoroutineScope()

    // Stop talking about the old card as soon as the child swipes to a new one.
    LaunchedEffect(pagerState) {
        var last = pagerState.currentPage
        snapshotFlow { pagerState.currentPage }.collect { page ->
            if (page != last) viewModel.stop()
            last = page
        }
    }

    Column(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
            pageSpacing = 16.dp,
        ) { page ->
            val card = deck.cards[page]
            WordCard(
                card = card,
                highlight = if (page == pagerState.currentPage) highlight else Highlight.None,
                onPartTap = { viewModel.sayPart(card, it) },
                onPartFollow = { viewModel.followPart(card, it) },
                onSayWhole = { viewModel.sayWhole(card) },
                onSoundOut = { viewModel.soundOut(card) },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                enabled = pagerState.currentPage > 0,
            ) { Text("◀  Back", fontSize = 18.sp) }
            Text(
                "${pagerState.currentPage + 1} / ${deck.cards.size}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            FilledTonalButton(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                enabled = pagerState.currentPage < deck.cards.size - 1,
            ) { Text("Next  ▶", fontSize = 18.sp) }
        }
    }
}

@Composable
private fun SpeechStatusBanner(status: SpeakerStatus) {
    val context = LocalContext.current
    val message = when (status) {
        SpeakerStatus.READY -> return
        SpeakerStatus.LOADING -> "Getting the voice ready…"
        SpeakerStatus.NEEDS_VOICE_DATA -> "English voice not installed on this phone."
        SpeakerStatus.UNAVAILABLE -> "No text-to-speech engine found. Install \"Speech Services by Google\"."
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        if (status == SpeakerStatus.NEEDS_VOICE_DATA) {
            TextButton(onClick = {
                try {
                    context.startActivity(
                        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                } catch (e: ActivityNotFoundException) {
                    Log.w("ReaderScreen", "No activity to install TTS data", e)
                }
            }) { Text("Install") }
        }
    }
}
