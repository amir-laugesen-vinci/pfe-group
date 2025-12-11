package be.vinci.pfe

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import be.vinci.pfe.AppContainer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import be.vinci.pfe.navigation.MyNavGraph
import be.vinci.pfe.ui.theme.Pfegroup2Theme
import com.jakewharton.threetenabp.AndroidThreeTen // <--- IMPORTANT

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidThreeTen.init(this)
        enableEdgeToEdge()

        val appContainer = (application as PfeApplication).appContainer
        requestNotificationPermissionIfNeeded()

        setContent {
            Pfegroup2Theme {
                Pfegroup2App(appContainer)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        // Uniquement à partir d'Android 13 (API 33)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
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