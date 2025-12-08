package be.vinci.pfe.ui.components

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.widget.Toast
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
import androidx.compose.material3.*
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
    val colorInt: Int,
    val leaveId: Int,
    val typeName: String,
    val status: String,
    val description: String?
)

// ============================================================================
// COMPOSABLE PRINCIPAL
// ============================================================================

@Composable
fun CustomCalendar(
    modifier: Modifier = Modifier,
    selectedDate: LocalDate? = null,
    blockedPeriods: List<BlockedPeriod> = emptyList(),
    onRangeSelected: (startDate: LocalDate, endDate: LocalDate) -> Unit = { _, _ -> },
    onLeaveClick: (BlockedPeriod) -> Unit = {}
) {
    var calendarMode by remember { mutableStateOf(CalendarMode.MONTHS) }
    var showCancelButton by remember { mutableStateOf(false) }
    var calendarViewRef by remember { mutableStateOf<MaterialCalendarView?>(null) }

    val interactionSource = remember { MutableInteractionSource() }

    // Pré-calcul des jours bloqués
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

    // Regroupement des jours par (couleur, type de forme)
    val decoratorData = remember(blockedPeriods) {
        val dataMap = mutableMapOf<Pair<Int, String>, MutableSet<CalendarDay>>()

        blockedPeriods.forEach { period ->
            var current = period.start
            while (!current.isAfter(period.end)) {
                val day = CalendarDay.from(current.year, current.monthValue, current.dayOfMonth)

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
                        // CORRECTION ICI : Utilisation du chemin complet pour le style
                        val contextThemeWrapper = ContextThemeWrapper(context, androidx.appcompat.R.style.Theme_AppCompat_Light)

                        MaterialCalendarView(contextThemeWrapper).apply {
                            calendarViewRef = this

                            state().edit()
                                .setFirstDayOfWeek(DayOfWeek.SUNDAY)
                                .setCalendarDisplayMode(calendarMode)
                                .commit()

                            showOtherDates = MaterialCalendarView.SHOW_DEFAULTS
                            selectionColor = Color(0xFFC9372E).toArgb()
                        }
                    },
                    update = { view ->
                        view.state().edit().setCalendarDisplayMode(calendarMode).commit()
                        view.removeDecorators()

                        // Décorateurs
                        view.addDecorator(TextVisibilityDecorator())
                        decoratorData.forEach { (key, days) ->
                            val (color, type) = key
                            val drawable = createDrawableForType(type, color)
                            view.addDecorator(BlockedDayDecorator(days, drawable))
                        }
                        view.addDecorator(TodayDecorator())

                        // ------------------------------------------------------------
                        // GESTION DES CLICS (Mise à jour dynamique)
                        // ------------------------------------------------------------

                        // 1. Clic Simple
                        view.setOnDateChangedListener { widget, date, selected ->
                            if (allBlockedDays.contains(date)) {
                                if (selected) widget.setDateSelected(date, false)

                                val clickedLeave = blockedPeriods.find { period ->
                                    !date.date.isBefore(period.start) && !date.date.isAfter(period.end)
                                }

                                if (clickedLeave != null) {
                                    onLeaveClick(clickedLeave)
                                } else {
                                    Toast.makeText(view.context, "Ce jour est un congé", Toast.LENGTH_SHORT).show()
                                }
                                return@setOnDateChangedListener
                            }

                            if (widget.selectionMode == MaterialCalendarView.SELECTION_MODE_SINGLE) {
                                if (!selected) widget.post { widget.setDateSelected(date, true) }
                                onRangeSelected(date.date, date.date)
                            }
                        }

                        // 2. Clic Long
                        view.setOnDateLongClickListener { widget, date ->
                            if (date.date.isBefore(LocalDate.now())) {
                                Toast.makeText(view.context, "Impossible de sélectionner le passé", Toast.LENGTH_SHORT).show()
                                return@setOnDateLongClickListener
                            }
                            if (allBlockedDays.contains(date)) {
                                val clickedLeave = blockedPeriods.find { period ->
                                    !date.date.isBefore(period.start) && !date.date.isAfter(period.end)
                                }
                                if (clickedLeave != null) onLeaveClick(clickedLeave)
                                return@setOnDateLongClickListener
                            }

                            widget.clearSelection()
                            widget.selectionMode = MaterialCalendarView.SELECTION_MODE_RANGE
                            widget.setDateSelected(date, true)
                            showCancelButton = true
                            Toast.makeText(view.context, "Sélectionnez la date de fin", Toast.LENGTH_SHORT).show()
                        }

                        // 3. Fin de sélection plage
                        view.setOnRangeSelectedListener { widget, dates ->
                            if (dates.isNotEmpty()) {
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

                        view.invalidateDecorators()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                IconButton(
                    onClick = { calendarMode = if (calendarMode == CalendarMode.WEEKS) CalendarMode.MONTHS else CalendarMode.WEEKS },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 56.dp)
                ) {
                    Icon(if (calendarMode == CalendarMode.MONTHS) Icons.Default.DateRange else Icons.Default.CalendarMonth, "Vue", tint = Color.Gray)
                }
            }

            AnimatedVisibility(visible = showCancelButton) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp, 8.dp), contentAlignment = Alignment.Center) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFC9372E))
                            .clickable(interactionSource = interactionSource, indication = null) {
                                calendarViewRef?.clearSelection()
                                calendarViewRef?.selectionMode = MaterialCalendarView.SELECTION_MODE_SINGLE
                                showCancelButton = false
                            }
                    ) {
                        Icon(Icons.Default.Close, "Annuler", tint = Color.White)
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
        cornerRadii = when (type) {
            "SINGLE" -> floatArrayOf(15f, 15f, 15f, 15f, 30f, 30f, 30f, 30f)
            "START" -> floatArrayOf(15f, 15f, 0f, 0f, 0f, 0f, 30f, 30f)
            "END" -> floatArrayOf(0f, 0f, 15f, 15f, 30f, 30f, 0f, 0f)
            else -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        }
    }
}

class BlockedDayDecorator(private val days: Set<CalendarDay>, private val drawable: GradientDrawable) : DayViewDecorator {
    override fun shouldDecorate(day: CalendarDay): Boolean = days.contains(day)
    override fun decorate(view: DayViewFacade) {
        view.setBackgroundDrawable(drawable)
    }
}

class TextVisibilityDecorator : DayViewDecorator {
    override fun shouldDecorate(day: CalendarDay): Boolean = true
    override fun decorate(view: DayViewFacade) {
        view.addSpan(StyleSpan(Typeface.BOLD))
        view.addSpan(RelativeSizeSpan(1.2f))
        view.addSpan(ForegroundColorSpan(android.graphics.Color.parseColor("#000000")))
    }
}

class TodayDecorator : DayViewDecorator {
    private val today = CalendarDay.today()
    override fun shouldDecorate(day: CalendarDay): Boolean = day == today
    override fun decorate(view: DayViewFacade) {
        view.addSpan(object : android.text.style.LineBackgroundSpan {
            override fun drawBackground(c: android.graphics.Canvas, p: android.graphics.Paint, l: Int, r: Int, t: Int, b: Int, b2: Int, txt: CharSequence, s: Int, e: Int, ln: Int) {
                val p2 = android.graphics.Paint().apply { color = android.graphics.Color.parseColor("#C9372E"); style = android.graphics.Paint.Style.FILL; isAntiAlias = true }
                c.drawCircle((l + r) / 2f, (t + b) / 2f, 36f, p2)
            }
        })
    }
}