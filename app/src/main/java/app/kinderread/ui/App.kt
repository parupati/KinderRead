package app.kinderread.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.Screen

/** Picks the screen to show. The system Back gesture always returns to the level map. */
@Composable
fun KinderReadApp(viewModel: ReaderViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()

    BackHandler(enabled = screen != Screen.Home) { viewModel.goBack() }

    when (val s = screen) {
        Screen.Home -> HomeScreen(viewModel)
        is Screen.Bonus -> BonusScreen(s.level, viewModel)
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
        is Screen.LevelComplete -> LevelCompleteScreen(
            screen = s,
            onPlayAgain = { viewModel.replay(s.level) },
            onNext = viewModel::openLevel,
            onMap = viewModel::goHome,
            onPop = viewModel::popBalloon,
        )
    }
}
