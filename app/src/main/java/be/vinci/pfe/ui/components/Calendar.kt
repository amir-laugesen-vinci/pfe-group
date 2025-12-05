package be.vinci.pfe.ui.components

import android.view.ContextThemeWrapper
import androidx.appcompat.R
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import org.threeten.bp.DayOfWeek

@Composable
fun CustomCalendar(
    modifier: Modifier = Modifier
) {
    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = modifier
    ) {
        AndroidView(
            factory = { context ->
                // On force le thème clair pour avoir le texte noir correct
                val contextThemeWrapper = ContextThemeWrapper(context, R.style.Theme_AppCompat_Light)

                MaterialCalendarView(contextThemeWrapper).apply {
                    // Configuration du calendrier
                    state().edit()
                        .setFirstDayOfWeek(DayOfWeek.MONDAY)
                        .commit()

                    setShowOtherDates(MaterialCalendarView.SHOW_ALL)
                    setSelectionColor(Color(0xFFC9372E).toArgb()) // Votre Rouge
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )
    }
}