package app.sentencereader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import app.sentencereader.ui.ReaderScreen
import app.sentencereader.ui.theme.ReaderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ReaderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ReaderTheme {
                ReaderScreen(viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.stop() // don't keep talking when the app goes to the background
    }
}
