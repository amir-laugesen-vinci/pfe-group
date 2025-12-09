package be.vinci.pfe.ui.components

import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.widget.Toast
import androidx.appcompat.view.ContextThemeWrapper
import androidx.compose.animation.*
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.CalendarMode
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import com.prolificinteractive.materialcalendarview.MaterialCalendarView.SELECTION_MODE_SINGLE
import org.threeten.bp.DayOfWeek
import org.threeten.bp.LocalDate

// ============================================================================
// CONSTANTES DE DESIGN
// ============================================================================

private object CalendarTheme {
    val BackgroundColor = Color(0xFFFDFAF3)
    val PrimaryColor = Color(0xFFC9372E)
    // On utilise la couleur primaire pleine pour la sélection native (boules)
    val SelectionColor = Color(0xFFC9372E)
    val TextColor = Color(0xFF000000)
    val IconColor = Color(0xFF6B7280)
    val CancelButtonColor = Color(0xFFC9372E)
    val CardElevation = 6.dp
    val CornerRadius = 16.dp
    val ButtonCornerRadius = 12.dp
}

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

    // On garde la trace de la sélection, mais on ne l'utilise plus pour dessiner nous-mêmes
    var currentSelectedDays by remember { mutableStateOf<List<CalendarDay>>(emptyList()) }

    val interactionSource = remember { MutableInteractionSource() }

    // Calculs
    val allBlockedDays = remember(blockedPeriods) { computeBlockedDays(blockedPeriods) }
    val decoratorData = remember(blockedPeriods) { computeDecoratorData(blockedPeriods) }

    Card(
        elevation = CardDefaults.cardElevation(CalendarTheme.CardElevation),
        colors = CardDefaults.cardColors(containerColor = CalendarTheme.BackgroundColor),
        shape = RoundedCornerShape(CalendarTheme.CornerRadius),
        modifier = modifier.shadow(8.dp, RoundedCornerShape(CalendarTheme.CornerRadius))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CalendarViewContainer(
                calendarMode = calendarMode,
                calendarViewRef = calendarViewRef,
                onCalendarViewCreated = { calendarViewRef = it },
                decoratorData = decoratorData,
                allBlockedDays = allBlockedDays,
                blockedPeriods = blockedPeriods,
                onRangeSelected = onRangeSelected,
                onSelectionChanged = { currentSelectedDays = it },
                onLeaveClick = onLeaveClick,
                onShowCancelButton = { showCancelButton = it },
                onToggleMode = {
                    calendarMode = if (calendarMode == CalendarMode.WEEKS) CalendarMode.MONTHS else CalendarMode.WEEKS
                }
            )

            CancelSelectionButton(
                visible = showCancelButton,
                onCancel = {
                    calendarViewRef?.apply {
                        clearSelection()
                        selectionMode = SELECTION_MODE_SINGLE
                    }
                    currentSelectedDays = emptyList()
                    showCancelButton = false
                },
                interactionSource = interactionSource
            )
        }
    }
}

// ============================================================================
// LOGIQUE INTERNE
// ============================================================================

@Composable
private fun CalendarViewContainer(
    calendarMode: CalendarMode,
    calendarViewRef: MaterialCalendarView?,
    onCalendarViewCreated: (MaterialCalendarView) -> Unit,
    decoratorData: Map<Pair<Int, String>, Set<CalendarDay>>,
    allBlockedDays: Set<CalendarDay>,
    blockedPeriods: List<BlockedPeriod>,
    onRangeSelected: (LocalDate, LocalDate) -> Unit,
    onSelectionChanged: (List<CalendarDay>) -> Unit,
    onLeaveClick: (BlockedPeriod) -> Unit,
    onShowCancelButton: (Boolean) -> Unit,
    onToggleMode: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        AndroidView(
            factory = { context ->
                createMaterialCalendarView(context, calendarMode).also(onCalendarViewCreated)
            },
            update = { view ->
                updateCalendarView(
                    view = view,
                    calendarMode = calendarMode,
                    decoratorData = decoratorData,
                    allBlockedDays = allBlockedDays,
                    blockedPeriods = blockedPeriods,
                    onRangeSelected = onRangeSelected,
                    onSelectionChanged = onSelectionChanged,
                    onLeaveClick = onLeaveClick,
                    onShowCancelButton = onShowCancelButton
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        ViewModeToggleButton(
            calendarMode = calendarMode,
            onToggle = onToggleMode,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 60.dp)
        )
    }
}

@Composable
private fun ViewModeToggleButton(calendarMode: CalendarMode, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onToggle, modifier = modifier) {
        Icon(imageVector = if (calendarMode == CalendarMode.MONTHS) Icons.Default.DateRange else Icons.Default.CalendarMonth, contentDescription = "View", tint = CalendarTheme.IconColor)
    }
}

@Composable
private fun CancelSelectionButton(visible: Boolean, onCancel: () -> Unit, interactionSource: MutableInteractionSource) {
    AnimatedVisibility(visible = visible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            Surface(modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(CalendarTheme.ButtonCornerRadius)).clickable(interactionSource = interactionSource, indication = null, onClick = onCancel), color = CalendarTheme.CancelButtonColor, shadowElevation = 4.dp, shape = RoundedCornerShape(CalendarTheme.ButtonCornerRadius) ) {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Cancel Selection", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun computeBlockedDays(blockedPeriods: List<BlockedPeriod>): Set<CalendarDay> {
    return blockedPeriods.flatMap { period ->
        generateSequence(period.start) { date -> if (date.isBefore(period.end)) date.plusDays(1) else null }
            .map { date -> CalendarDay.from(date.year, date.monthValue, date.dayOfMonth) }
            .toSet()
    }.toSet()
}

private fun computeDecoratorData(blockedPeriods: List<BlockedPeriod>): Map<Pair<Int, String>, Set<CalendarDay>> {
    val dataMap = mutableMapOf<Pair<Int, String>, MutableSet<CalendarDay>>()
    blockedPeriods.forEach { period ->
        var current = period.start
        while (!current.isAfter(period.end)) {
            val day = CalendarDay.from(current.year, current.monthValue, current.dayOfMonth)
            val type = determinePeriodType(current, period.start, period.end)
            dataMap.getOrPut(Pair(period.colorInt, type)) { mutableSetOf() }.add(day)
            current = current.plusDays(1)
        }
    }
    return dataMap
}

private fun determinePeriodType(date: LocalDate, start: LocalDate, end: LocalDate): String {
    return when {
        start == end -> "SINGLE"
        date == start -> "START"
        date == end -> "END"
        else -> "MIDDLE"
    }
}

// ============================================================================
// CONFIGURATION ET DÉCORATEURS
// ============================================================================

private fun createMaterialCalendarView(
    context: android.content.Context,
    calendarMode: CalendarMode
): MaterialCalendarView {
    val contextThemeWrapper = ContextThemeWrapper(context, androidx.appcompat.R.style.Theme_AppCompat_Light)
    return MaterialCalendarView(contextThemeWrapper).apply {
        state().edit().setFirstDayOfWeek(DayOfWeek.SUNDAY).setCalendarDisplayMode(calendarMode).commit()
        showOtherDates = MaterialCalendarView.SHOW_DEFAULTS

        // RETOUR À LA NORMALE : On utilise la couleur pleine pour les "boules" de sélection natives
        selectionColor = CalendarTheme.SelectionColor.toArgb()

        setSelectionMode(SELECTION_MODE_SINGLE)
    }
}

private fun updateCalendarView(
    view: MaterialCalendarView,
    calendarMode: CalendarMode,
    decoratorData: Map<Pair<Int, String>, Set<CalendarDay>>,
    allBlockedDays: Set<CalendarDay>,
    blockedPeriods: List<BlockedPeriod>,
    onRangeSelected: (LocalDate, LocalDate) -> Unit,
    onSelectionChanged: (List<CalendarDay>) -> Unit,
    onLeaveClick: (BlockedPeriod) -> Unit,
    onShowCancelButton: (Boolean) -> Unit
) {
    val currentDisplayedMonth = view.currentDate
    val previousMode = view.getTag("calendar_mode".hashCode()) as? CalendarMode
    if (previousMode != calendarMode) {
        view.state().edit().setCalendarDisplayMode(calendarMode).commit()
        view.setTag("calendar_mode".hashCode(), calendarMode)
        if (currentDisplayedMonth != null) view.currentDate = currentDisplayedMonth
    }

    view.removeDecorators()

    // 1. Appliquer les décorateurs pour les congés existants (Barres esthétiques)
    view.addDecorator(TextVisibilityDecorator())
    decoratorData.forEach { (key, days) ->
        val (color, type) = key
        val drawable = createAestheticDrawable(type, color)
        view.addDecorator(BlockedDayDecorator(days, drawable))
    }

    // SUPPRESSION DU BLOC QUI DESSINAIT LA BARRE CONTINUE SUR LA SÉLECTION
    // On laisse la librairie gérer l'affichage des "boules" natives.

    view.addDecorator(TodayDecorator())

    // LISTENERS
    view.setOnDateChangedListener { widget, date, selected ->
        if (allBlockedDays.contains(date)) {
            if (selected) widget.setDateSelected(date, false)
            val clickedLeave = blockedPeriods.find { !date.date.isBefore(it.start) && !date.date.isAfter(it.end) }
            if (clickedLeave != null) onLeaveClick(clickedLeave)
            else Toast.makeText(view.context, "Time Off", Toast.LENGTH_SHORT).show()
            return@setOnDateChangedListener
        }

        if (widget.selectionMode == SELECTION_MODE_SINGLE) {
            onSelectionChanged(listOf(date))
            if (!selected) widget.post { widget.setDateSelected(date, true) }
            onRangeSelected(date.date, date.date)
        }
    }

    view.setOnDateLongClickListener { widget, date ->
        if (allBlockedDays.contains(date)) {
            val clickedLeave = blockedPeriods.find { !date.date.isBefore(it.start) && !date.date.isAfter(it.end) }
            if (clickedLeave != null) onLeaveClick(clickedLeave)
            return@setOnDateLongClickListener
        }

        widget.clearSelection()
        widget.selectionMode = MaterialCalendarView.SELECTION_MODE_RANGE
        widget.setDateSelected(date, true)

        onSelectionChanged(listOf(date))
        onShowCancelButton(true)
        Toast.makeText(view.context, "Select end date", Toast.LENGTH_SHORT).show()
    }

    view.setOnRangeSelectedListener { widget, dates ->
        if (dates.isNotEmpty()) {
            if (dates.any { allBlockedDays.contains(it) }) {
                widget.clearSelection()
                onSelectionChanged(emptyList())
                Toast.makeText(view.context, "Selection includes unavailable days", Toast.LENGTH_SHORT).show()
            } else {
                onSelectionChanged(dates)
                onRangeSelected(dates.first().date, dates.last().date)

                // On garde la sélection native active pour voir les boules
                onShowCancelButton(false)
            }
        }
    }

    view.invalidateDecorators()
}

// ============================================================================
// DESSIN ESTHÉTIQUE (POUR LES CONGÉS DÉJÀ POSÉS)
// ============================================================================

private fun createAestheticDrawable(type: String, color: Int): Drawable {
    val radius = 50f
    val gradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadii = when (type) {
            "SINGLE" -> floatArrayOf(radius, radius, radius, radius, radius*2, radius*2, radius*2, radius*2)
            "START" -> floatArrayOf(radius, radius, 0f, 0f, 0f, 0f, radius*2, radius*2)
            "END" -> floatArrayOf(0f, 0f, radius, radius, radius*2, radius*2, 0f, 0f)
            else -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        }
    }
    return InsetDrawable(gradientDrawable, 0, 15, 0, 15)
}

private class BlockedDayDecorator(private val days: Set<CalendarDay>, private val drawable: Drawable) : DayViewDecorator {
    override fun shouldDecorate(day: CalendarDay): Boolean = days.contains(day)
    override fun decorate(view: DayViewFacade) {
        view.setBackgroundDrawable(drawable)
        view.addSpan(ForegroundColorSpan(android.graphics.Color.WHITE))
        view.addSpan(StyleSpan(Typeface.BOLD))
    }
}

private class TextVisibilityDecorator : DayViewDecorator {
    override fun shouldDecorate(day: CalendarDay): Boolean = true
    override fun decorate(view: DayViewFacade) {
        view.addSpan(StyleSpan(Typeface.BOLD))
        view.addSpan(RelativeSizeSpan(1.2f))
        view.addSpan(ForegroundColorSpan(android.graphics.Color.BLACK))
    }
}

private class TodayDecorator : DayViewDecorator {
    private val today = CalendarDay.today()
    override fun shouldDecorate(day: CalendarDay): Boolean = day == today
    override fun decorate(view: DayViewFacade) {
        view.addSpan(object : android.text.style.LineBackgroundSpan {
            override fun drawBackground(c: android.graphics.Canvas, p: android.graphics.Paint, l: Int, r: Int, t: Int, b: Int, b2: Int, txt: CharSequence, s: Int, e: Int, ln: Int) {
                val aestheticPaint = android.graphics.Paint().apply {
                    color = CalendarTheme.PrimaryColor.toArgb()
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 6f
                    isAntiAlias = true
                    setShadowLayer(8f, 0f, 4f, Color(0x50000000).toArgb())
                }
                c.drawCircle((l + r) / 2f, (t + b) / 2f, 38f, aestheticPaint)
            }
        })
    }
}