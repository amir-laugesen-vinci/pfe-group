package be.vinci.pfe.ui.components

import android.graphics.drawable.GradientDrawable
import android.widget.Toast
import androidx.appcompat.R
import androidx.appcompat.view.ContextThemeWrapper
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.CalendarMode
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import org.threeten.bp.DayOfWeek
import org.threeten.bp.LocalDate

@Preview(showBackground = true)
@Composable
fun CustomCalendar(
    modifier: Modifier = Modifier,
    selectedDate: LocalDate? = null,
    // onDateClick n'est plus vraiment nécessaire pour la navigation,
    // mais on le garde pour la compatibilité si besoin.
    onDateClick: (LocalDate) -> Unit = {},
    // C'est ce callback qui fera tout le travail (Simple OU Plage)
    onRangeSelected: (startDate: LocalDate, endDate: LocalDate) -> Unit = { _, _ -> }
) {
    var calendarMode by remember { mutableStateOf(CalendarMode.MONTHS) }
    var showCancelButton by remember { mutableStateOf(false) }
    var calendarViewRef by remember { mutableStateOf<MaterialCalendarView?>(null) }

    // Suivi du mois visible pour le décorateur
    var currentVisibleMonth by remember { mutableStateOf(CalendarDay.today()) }

    val interactionSource = remember { MutableInteractionSource() }

    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // --- ZONE SUPERIEURE (Calendrier + Bouton Vue) ---
            Box(modifier = Modifier.fillMaxWidth()) {

                // 1. LE CALENDRIER
                AndroidView(
                    factory = { context ->
                        val contextThemeWrapper =
                            ContextThemeWrapper(context, R.style.Theme_AppCompat_Light)
                        MaterialCalendarView(contextThemeWrapper).apply {
                            calendarViewRef = this

                            state().edit()
                                .setFirstDayOfWeek(DayOfWeek.SUNDAY)
                                .setCalendarDisplayMode(calendarMode)
                                .commit()

                            showOtherDates = MaterialCalendarView.SHOW_ALL
                            selectionColor = Color(0xFFC9372E).toArgb()

                            // Decorators (Griser les jours hors mois)
                            val outOfMonthDecorator = object : DayViewDecorator {
                                private val drawable = GradientDrawable().apply {
                                    shape = GradientDrawable.RECTANGLE
                                    cornerRadius = 24f
                                    setColor("#F0F0F0".toColorInt())
                                }

                                override fun shouldDecorate(day: CalendarDay): Boolean {
                                    return day.month != currentVisibleMonth.month
                                }

                                override fun decorate(view: DayViewFacade) {
                                    view.setBackgroundDrawable(drawable)
                                    view.setDaysDisabled(true)
                                }
                            }
                            addDecorators(outOfMonthDecorator)

                            // Mise à jour du décorateur quand on change de mois
                            setOnMonthChangedListener { _, date ->
                                currentVisibleMonth = date
                                invalidateDecorators()
                            }

                            // --- GESTION DU TAP SIMPLE (Redirection Immédiate) ---
                            setOnDateChangedListener { widget, date, selected ->
                                // On ne réagit au clic simple que si on est en mode "SINGLE"
                                if (widget.selectionMode == MaterialCalendarView.SELECTION_MODE_SINGLE) {

                                    // 1. Fix visuel : Si on clique sur le jour déjà actif, on force la ré-sélection
                                    if (!selected) {
                                        widget.post { widget.setDateSelected(date, true) }
                                    }

                                    // 2. LOGIQUE : Un clic simple = Une plage d'un jour.
                                    // On déclenche directement la navigation vers le formulaire
                                    // avec StartDate = EndDate = Date Cliquée.
                                    onRangeSelected(date.date, date.date)
                                }
                            }

                            // --- GESTION DU LONG PRESS (Activation du mode Plage) ---
                            setOnDateLongClickListener { widget, date ->
                                if (!date.date.isBefore(LocalDate.now())) {
                                    // On passe en mode plage
                                    widget.clearSelection()
                                    widget.selectionMode = MaterialCalendarView.SELECTION_MODE_RANGE
                                    widget.setDateSelected(date, true)

                                    showCancelButton = true
                                    Toast.makeText(context, "Sélectionnez la date de fin", Toast.LENGTH_SHORT).show()
                                    true // On consomme l'événement
                                } else {
                                    Toast.makeText(context, "Impossible de sélectionner une date passée", Toast.LENGTH_SHORT).show()
                                    true
                                }
                            }

                            // --- GESTION DE LA FIN DE SÉLECTION DE PLAGE ---
                            setOnRangeSelectedListener { widget, dates ->
                                if (dates.isNotEmpty()) {
                                    val startDate = dates.first().date
                                    val endDate = dates.last().date

                                    // On envoie la plage complète
                                    onRangeSelected(startDate, endDate)

                                    // On reset l'interface
                                    widget.selectionMode = MaterialCalendarView.SELECTION_MODE_SINGLE
                                    widget.clearSelection()
                                    showCancelButton = false
                                }
                            }
                        }
                    },
                    update = { view ->
                        view.state().edit().setCalendarDisplayMode(calendarMode).commit()

                        if (selectedDate != null && view.selectionMode != MaterialCalendarView.SELECTION_MODE_RANGE) {
                            view.setSelectedDate(selectedDate)
                        }
                        view.invalidateDecorators()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. BOUTON CHANGEMENT DE VUE
                IconButton(
                    onClick = {
                        calendarMode = if (calendarMode == CalendarMode.WEEKS) CalendarMode.MONTHS else CalendarMode.WEEKS
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 56.dp)
                ) {
                    Icon(
                        imageVector = if (calendarMode == CalendarMode.MONTHS) Icons.Default.DateRange else Icons.Default.CalendarMonth,
                        contentDescription = "Changer de vue Calendrier",
                        tint = Color.Gray
                    )
                }
            }

            // --- ZONE INFERIEURE (Bouton Annuler mode plage) ---
            AnimatedVisibility(
                visible = showCancelButton,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFC9372E))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                calendarViewRef?.clearSelection()
                                calendarViewRef?.selectionMode = MaterialCalendarView.SELECTION_MODE_SINGLE
                                showCancelButton = false
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Annuler la sélection",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}