package be.vinci.pfe

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import be.vinci.pfe.navigation.MyNavGraph
import be.vinci.pfe.ui.theme.Pfegroup2Theme
import be.vinci.pfe.utils.NotificationHelper
import com.jakewharton.threetenabp.AndroidThreeTen

class MainActivity : ComponentActivity() {

    companion object {
        private const val REQUEST_NOTIF_PERMISSION = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Init gestion des dates
        AndroidThreeTen.init(this)
        enableEdgeToEdge()

        // Création du canal de notification
        NotificationHelper.createNotificationChannel(this)

        // Demander la permission pour les notifications (Android 13+)
        requestNotificationPermissionIfNeeded()

        val appContainer = (application as PfeApplication).appContainer

        // 👉 Récupérer l'id du congé si l'app est lancée via notification
        val initialLeaveId: Int? = intent
            ?.getIntExtra(NotificationHelper.EXTRA_LEAVE_ID, -1)
            ?.takeIf { it != -1 }

        setContent {
            Pfegroup2Theme {
                Pfegroup2App(
                    appContainer = appContainer,
                    initialLeaveId = initialLeaveId
                )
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
                    REQUEST_NOTIF_PERMISSION
                )
            }
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun Pfegroup2App(
    appContainer: AppContainer,
    initialLeaveId: Int? = null
) {
    val navController = rememberNavController()
    Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
        MyNavGraph(
            navController = navController,
            appContainer = appContainer,
            initialLeaveId = initialLeaveId
        )
    }
}
