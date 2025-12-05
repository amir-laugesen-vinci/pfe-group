package be.vinci.pfe

import AppContainer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.navigation.compose.rememberNavController
import be.vinci.pfe.navigation.MyNavGraph
import be.vinci.pfe.ui.theme.Pfegroup2Theme

class MainActivity : ComponentActivity() {
    val appContainer: AppContainer by lazy {
        AppContainer(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Pfegroup2Theme {
                Pfegroup2App(appContainer)
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun Pfegroup2App(appContainer: AppContainer) {
    var navController = rememberNavController()
    Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
        MyNavGraph(navController = navController, appContainer)
    }
}
