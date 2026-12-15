package app.kinderread.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kinderread.ReaderViewModel
import app.kinderread.Screen
import app.kinderread.game.Crew

/**
 * Picks the screen to show. The system Back gesture returns to the town map from anywhere;
 * on the map itself, or on the first-time pup picker, Back leaves the app as usual.
 */
@Composable
fun KinderReadApp(viewModel: ReaderViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val pup by viewModel.pup.collectAsStateWithLifecycle()

    BackHandler(enabled = screen !is Screen.Map && !(screen == Screen.PickPup && pup == null)) { viewModel.goBack() }

    when (val s = screen) {
        Screen.PickPup -> PickPupScreen(viewModel)
        is Screen.Map -> TownMapScreen(s.hood, s.autoGo, viewModel)
        Screen.TownBook -> TownBookScreen(viewModel)
        is Screen.Bonus -> BonusScreen(s.level, viewModel)
        Screen.Practice -> ReaderScreen(viewModel, onHome = viewModel::goHome)
        is Screen.Briefing -> BriefingScreen(
            level = s.level,
            mission = s.mission,
            onStart = { viewModel.startMission(s.mission) },
            onHearAgain = { viewModel.sayStory(s.mission) },
            onHome = viewModel::goBack,
        )
        Screen.Playing -> PlayingScreen(viewModel)
        Screen.Building -> BuildScreen(viewModel)
        Screen.Tracing -> TraceScreen(viewModel)
        Screen.Quizzing -> QuizScreen(viewModel)
        Screen.PupHouse -> PupHouseScreen(viewModel)
        is Screen.LevelComplete -> LevelCompleteScreen(
            screen = s,
            pup = pup ?: Crew.all.first(),
            onPlayAgain = { viewModel.replay(s.level) },
            onNext = viewModel::nextStop,
            onMap = viewModel::goHome,
            onPop = viewModel::popBalloon,
            onAllPopped = viewModel::allPopped,
        )
    }
}
