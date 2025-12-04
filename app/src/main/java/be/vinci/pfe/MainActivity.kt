package be.vinci.pfe

import TimeOffRequestScreen
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import be.vinci.pfe.navigation.MyNavGraph
import be.vinci.pfe.ui.screens.HomeScreen
import be.vinci.pfe.ui.theme.Pfegroup2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Pfegroup2Theme {
                Pfegroup2App()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun Pfegroup2App() {
    var navController = rememberNavController()
    Scaffold(modifier = Modifier.fillMaxSize()) { paddingValues ->
        MyNavGraph(navController = navController)
    }
}
