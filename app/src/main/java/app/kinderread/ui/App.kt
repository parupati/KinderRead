package app.kinderread.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.Screen

/** Picks the screen to show. Back goes from a chapter to its story, and from a story to Rescue HQ. */
@Composable
fun KinderReadApp(viewModel: ReaderViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()

    BackHandler(enabled = screen != Screen.Home) { viewModel.goBack() }

    when (val s = screen) {
        Screen.Home -> HomeScreen(viewModel)
        is Screen.StoryPage -> StoryScreen(s.story, viewModel)
        is Screen.StoryComplete -> StoryCompleteScreen(s, viewModel)
        Screen.Practice -> ReaderScreen(viewModel, onHome = viewModel::goHome)
        is Screen.Briefing -> BriefingScreen(
            mission = s.mission,
            onStart = { viewModel.startMission(s.mission) },
            onHearAgain = { viewModel.openMission(s.mission) },
            onHome = viewModel::goBack,
        )
        Screen.Playing -> PlayingScreen(viewModel)
        Screen.Building -> BuildScreen(viewModel)
        Screen.Tracing -> TraceScreen(viewModel)
        Screen.PupHouse -> PupHouseScreen(viewModel)
        is Screen.Complete -> CompleteScreen(
            screen = s,
            onPlayAgain = { viewModel.startMission(s.mission) },
            onNext = viewModel::openMission,
            onBack = viewModel::goBack,
            onPop = viewModel::popBalloon,
        )
    }
}
