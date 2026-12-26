package fi.grk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import fi.grk.app.data.StructureStore
import fi.grk.app.ui.GrkApp
import fi.grk.app.ui.GrkViewModel
import fi.grk.app.ui.theme.GrkTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = StructureStore(File(filesDir, "grk-library.json"))
        setContent {
            GrkTheme {
                val viewModel: GrkViewModel = viewModel(factory = GrkViewModel.Factory(store))
                GrkApp(viewModel)
            }
        }
    }
}
