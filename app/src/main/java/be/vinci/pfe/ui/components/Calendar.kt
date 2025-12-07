package be.vinci.pfe.ui.components

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.CalendarMode
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import org.threeten.bp.DayOfWeek
import org.threeten.bp.LocalDate

// ============================================================================
// DATA CLASSES
// ============================================================================

data class BlockedPeriod(
    val start: LocalDate,
    val end: LocalDate,
    val colorInt: Int
)

// ============================================================================
// COMPOSABLE PRINCIPAL
// ============================================================================

@Composable
fun CustomCalendar(
    modifier: Modifier = Modifier,
    selectedDate: LocalDate? = null,
    blockedPeriods: List<BlockedPeriod> = emptyList(),
    onRangeSelected: (startDate: LocalDate, endDate: LocalDate) -> Unit = { _, _ -> }
) {
    var calendarMode by remember { mutableStateOf(CalendarMode.MONTHS) }
    var showCancelButton by remember { mutableStateOf(false) }
    var calendarViewRef by remember { mutableStateOf<MaterialCalendarView?>(null) }

    val interactionSource = remember { MutableInteractionSource() }

    // Pré-calcul des jours bloqués (pour vérification rapide lors du clic)
    val allBlockedDays = remember(blockedPeriods) {
        blockedPeriods.flatMap { period ->
            var current = period.start
            val days = mutableSetOf<CalendarDay>()
            while (!current.isAfter(period.end)) {
                days.add(CalendarDay.from(current.year, current.monthValue, current.dayOfMonth))
                current = current.plusDays(1)
            }
            days
        }.toSet()
    }

    // Regroupement des jours par (couleur, type de forme) pour les décorateurs visuels
    val decoratorData = remember(blockedPeriods) {
        val dataMap = mutableMapOf<Pair<Int, String>, MutableSet<CalendarDay>>()

        blockedPeriods.forEach { period ->
            var current = period.start
            while (!current.isAfter(period.end)) {
                val day = CalendarDay.from(current.year, current.monthValue, current.dayOfMonth)

                // Détermine la forme (Début, Fin, Milieu, ou Unique)
                val type = when {
                    period.start == period.end -> "SINGLE"
                    current == period.start -> "START"
                    current == period.end -> "END"
                    else -> "MIDDLE"
                }

                val key = Pair(period.colorInt, type)
                dataMap.getOrPut(key) { mutableSetOf() }.add(day)

                current = current.plusDays(1)
            }
        }
        dataMap
    }

    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                AndroidView(
                    factory = { context ->
                        val contextThemeWrapper = ContextThemeWrapper(context, R.style.Theme_AppCompat_Light)
                        MaterialCalendarView(contextThemeWrapper).apply {
                            calendarViewRef = this

                            // Configuration de base
                            state().edit()
                                .setFirstDayOfWeek(DayOfWeek.SUNDAY)
                                .setCalendarDisplayMode(calendarMode)
                                .commit()

                            showOtherDates = MaterialCalendarView.SHOW_DEFAULTS
                            selectionColor = Color(0xFFC9372E).toArgb()
                        }
                    },
                    update = { view ->
                        // 1. Mise à jour de l'affichage
                        view.state().edit().setCalendarDisplayMode(calendarMode).commit()

                        // 2. Gestion des Décorateurs (Visuel)
                        view.removeDecorators()

                        // Texte
                        view.addDecorator(TextVisibilityDecorator())

                        // Périodes colorées
                        decoratorData.forEach { (key, days) ->
                            val (color, type) = key
                            val drawable = createDrawableForType(type, color)
                            view.addDecorator(BlockedDayDecorator(days, drawable))
                        }

                        // Aujourd'hui
                        view.addDecorator(TodayDecorator())


                        // ====================================================================
                        // CORRECTION MAJEURE : Les Listeners sont maintenant dans 'update'
                        // Cela garantit qu'ils utilisent la version À JOUR de 'allBlockedDays'
                        // ====================================================================

                        // Listener clic simple
                        view.setOnDateChangedListener { widget, date, selected ->
                            // VÉRIFICATION : Est-ce un jour bloqué (congé) ?
                            if (allBlockedDays.contains(date)) {
                                // Si oui, on force la désélection immédiate
                                // (Important si le décorateur visuel n'a pas suffi)
                                widget.setDateSelected(date, false)
                                Toast.makeText(view.context, "Ce jour est un congé (indisponible)", Toast.LENGTH_SHORT).show()
                                return@setOnDateChangedListener
                            }

                            // Sinon, comportement normal
                            if (widget.selectionMode == MaterialCalendarView.SELECTION_MODE_SINGLE) {
                                if (!selected) {
                                    widget.post { widget.setDateSelected(date, true) }
                                }
                                onRangeSelected(date.date, date.date)
                            }
                        }

                        // Listener clic long
                        view.setOnDateLongClickListener { widget, date ->
                            // VÉRIFICATION 1 : Pas dans le passé
                            if (date.date.isBefore(LocalDate.now())) {
                                Toast.makeText(view.context, "Impossible de sélectionner le passé", Toast.LENGTH_SHORT).show()
                                return@setOnDateLongClickListener
                            }

                            // VÉRIFICATION 2 : Pas un jour bloqué
                            if (allBlockedDays.contains(date)) {
                                Toast.makeText(view.context, "Ce jour est un congé (indisponible)", Toast.LENGTH_SHORT).show()
                                return@setOnDateLongClickListener
                            }

                            // Si tout est OK
                            widget.clearSelection()
                            widget.selectionMode = MaterialCalendarView.SELECTION_MODE_RANGE
                            widget.setDateSelected(date, true)
                            showCancelButton = true
                            Toast.makeText(view.context, "Sélectionnez la date de fin", Toast.LENGTH_SHORT).show()
                        }

                        // Listener fin de sélection de plage
                        view.setOnRangeSelectedListener { widget, dates ->
                            if (dates.isNotEmpty()) {
                                // Vérifie si la plage contient des jours interdits au milieu
                                val hasBlockedDays = dates.any { allBlockedDays.contains(it) }

                                if (hasBlockedDays) {
                                    widget.clearSelection()
                                    Toast.makeText(view.context, "La sélection inclut des jours indisponibles", Toast.LENGTH_SHORT).show()
                                } else {
                                    onRangeSelected(dates.first().date, dates.last().date)
                                    widget.selectionMode = MaterialCalendarView.SELECTION_MODE_SINGLE
                                    widget.clearSelection()
                                    showCancelButton = false
                                }
                            }
                        }

                        // Rafraîchir les décorateurs
                        view.invalidateDecorators()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Bouton pour changer de vue (mois/semaine)
                IconButton(
                    onClick = {
                        calendarMode = if (calendarMode == CalendarMode.WEEKS) {
                            CalendarMode.MONTHS
                        } else {
                            CalendarMode.WEEKS
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 56.dp)
                ) {
                    Icon(
                        imageVector = if (calendarMode == CalendarMode.MONTHS) {
                            Icons.Default.DateRange
                        } else {
                            Icons.Default.CalendarMonth
                        },
                        contentDescription = "Changer la vue",
                        tint = Color.Gray
                    )
                }
            }

            // Bouton Annuler (visible uniquement pendant la sélection de plage)
            AnimatedVisibility(
                visible = showCancelButton,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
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
                            Icons.Default.Close,
                            contentDescription = "Annuler",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// FONCTIONS UTILITAIRES
// ============================================================================

private fun createDrawableForType(type: String, color: Int): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)

        // Définition des coins arrondis
        cornerRadii = when (type) {
            "SINGLE" -> floatArrayOf(15f, 15f, 15f, 15f, 30f, 30f, 30f, 30f)
            "START" -> floatArrayOf(15f, 15f, 0f, 0f, 0f, 0f, 30f, 30f)
            "END" -> floatArrayOf(0f, 0f, 15f, 15f, 30f, 30f, 0f, 0f)
            else -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        }
    }
}

// ============================================================================
// DÉCORATEURS
// ============================================================================

/** Décorateur pour appliquer un background (drawable) à un set de jours */
class BlockedDayDecorator(
    private val days: Set<CalendarDay>,
    private val drawable: GradientDrawable
) : DayViewDecorator {

    override fun shouldDecorate(day: CalendarDay): Boolean {
        return days.contains(day)
    }

    override fun decorate(view: DayViewFacade) {
        view.setBackgroundDrawable(drawable)
        // Désactive visuellement et logiquement le jour dans la vue
        view.setDaysDisabled(true)
    }
}

class TextVisibilityDecorator : DayViewDecorator {
    override fun shouldDecorate(day: CalendarDay): Boolean {
        return true
    }

    override fun decorate(view: DayViewFacade) {
        view.addSpan(StyleSpan(Typeface.BOLD))
        view.addSpan(RelativeSizeSpan(1.2f))
        view.addSpan(ForegroundColorSpan(android.graphics.Color.parseColor("#000000")))
    }
}

class TodayDecorator : DayViewDecorator {
    private val today = CalendarDay.today()

    override fun shouldDecorate(day: CalendarDay): Boolean {
        return day == today
    }

    override fun decorate(view: DayViewFacade) {
        view.addSpan(object : android.text.style.LineBackgroundSpan {
            override fun drawBackground(
                canvas: android.graphics.Canvas,
                paint: android.graphics.Paint,
                left: Int,
                right: Int,
                top: Int,
                baseline: Int,
                bottom: Int,
                text: CharSequence,
                start: Int,
                end: Int,
                lineNumber: Int
            ) {
                val savedLayer = canvas.saveLayer(null, null)
                val circlePaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#C9372E")
                    style = android.graphics.Paint.Style.FILL
                    isAntiAlias = true
                }
                val radius = 36f
                val cx = (left + right) / 2f
                val cy = (top + bottom) / 2f
                canvas.drawCircle(cx, cy, radius, circlePaint)
                canvas.restoreToCount(savedLayer)
            }
        })
    }
}