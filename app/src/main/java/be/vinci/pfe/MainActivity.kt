package be.vinci.pfe

import android.annotation.SuppressLint
import be.vinci.pfe.AppContainer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import be.vinci.pfe.navigation.MyNavGraph
import be.vinci.pfe.ui.theme.Pfegroup2Theme
import com.jakewharton.threetenabp.AndroidThreeTen // <--- IMPORTANT

class MainActivity : ComponentActivity() {
    val appContainer: AppContainer by lazy {
        AppContainer(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AndroidThreeTen.init(this)

        enableEdgeToEdge()
        setContent {
            Pfegroup2Theme {
                Pfegroup2App(appContainer)
            }
        }
    }
}
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun Pfegroup2App(appContainer: AppContainer) {
    val navController = rememberNavController()
    Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
        MyNavGraph(navController = navController, appContainer = appContainer)
    }
}