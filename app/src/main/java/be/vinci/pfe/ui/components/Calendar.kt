package be.vinci.pfe.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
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
    val status: String, // "validate", "validate1", "pending", "refuse"
    val description: String?
) {
    /**
     * Retourne la couleur associée au statut du congé
     * (au lieu de la couleur du type de congé)
     */
    fun getStatusColor(): Int {
        return when (status) {
            "validate" -> android.graphics.Color.parseColor("#4CAF50") // Vert
            "validate1" -> android.graphics.Color.parseColor("#2196F3") // Bleu
            "pending", "confirm" -> android.graphics.Color.parseColor("#FF9800") // Orange
            "refuse" -> android.graphics.Color.parseColor("#F44336") // Rouge
            else -> colorInt // Couleur par défaut du type de congé
        }
    }

    /**
     * Version Compose de getStatusColor()
     */
    fun getStatusColorCompose(): Color {
        return when (status) {
            "validate" -> Color(0xFF4CAF50) // Vert
            "validate1" -> Color(0xFF2196F3) // Bleu
            "pending", "confirm" -> Color(0xFFFF9800) // Orange
            "refuse" -> Color(0xFFF44336) // Rouge
            else -> Color(colorInt) // Couleur par défaut du type de congé
        }
    }
}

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
    var currentSelectedDays by remember { mutableStateOf<List<CalendarDay>>(emptyList()) }
    val interactionSource = remember { MutableInteractionSource() }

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
    decoratorData: Map<Triple<Int, String, String>, Set<CalendarDay>>,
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
        Icon(
            imageVector = if (calendarMode == CalendarMode.MONTHS) Icons.Default.DateRange else Icons.Default.CalendarMonth,
            contentDescription = "View",
            tint = CalendarTheme.IconColor
        )
    }
}

@Composable
private fun CancelSelectionButton(visible: Boolean, onCancel: () -> Unit, interactionSource: MutableInteractionSource) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(CalendarTheme.ButtonCornerRadius))
                    .clickable(interactionSource = interactionSource, indication = null, onClick = onCancel),
                color = CalendarTheme.CancelButtonColor,
                shadowElevation = 4.dp,
                shape = RoundedCornerShape(CalendarTheme.ButtonCornerRadius)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cancel Selection",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

private fun computeBlockedDays(blockedPeriods: List<BlockedPeriod>): Set<CalendarDay> {
    return blockedPeriods.flatMap { period ->
        generateSequence(period.start) { date ->
            if (date.isBefore(period.end)) date.plusDays(1) else null
        }
            .map { date -> CalendarDay.from(date.year, date.monthValue, date.dayOfMonth) }
            .toSet()
    }.toSet()
}

private fun computeDecoratorData(blockedPeriods: List<BlockedPeriod>): Map<Triple<Int, String, String>, Set<CalendarDay>> {
    val dataMap = mutableMapOf<Triple<Int, String, String>, MutableSet<CalendarDay>>()
    blockedPeriods.forEach { period ->
        var current = period.start
        while (!current.isAfter(period.end)) {
            val day = CalendarDay.from(current.year, current.monthValue, current.dayOfMonth)
            val type = determinePeriodType(current, period.start, period.end)
            dataMap.getOrPut(Triple(period.colorInt, type, period.status)) { mutableSetOf() }.add(day)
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
        state().edit()
            .setFirstDayOfWeek(DayOfWeek.SUNDAY)
            .setCalendarDisplayMode(calendarMode)
            .commit()
        showOtherDates = MaterialCalendarView.SHOW_DEFAULTS
        selectionColor = CalendarTheme.SelectionColor.toArgb()
        setSelectionMode(SELECTION_MODE_SINGLE)
    }
}

/**
 * Réduit proportionnellement les rayons si la vue est trop petite.
 * Empêche le crash "Path definition" quand radius > height/2.
 */
private fun clampRadii(radii: FloatArray, width: Float, height: Float): FloatArray {
    val maxRadius = (if (width < height) width else height) / 2f
    return radii.map { r -> if (r > maxRadius) maxRadius else r }.toFloatArray()
}

private fun updateCalendarView(
    view: MaterialCalendarView,
    calendarMode: CalendarMode,
    decoratorData: Map<Triple<Int, String, String>, Set<CalendarDay>>,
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

    view.addDecorator(TextVisibilityDecorator())

    decoratorData.forEach { (key, days) ->
        val (color, type, status) = key
        val drawable = createAestheticDrawable(type, color, status)
        view.addDecorator(BlockedDayDecorator(days, drawable, status))
    }

    view.addDecorator(TodayDecorator())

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
                onShowCancelButton(false)
            }
        }
    }

    view.invalidateDecorators()
}

// ============================================================================
// FABRIQUE DE DRAWABLES (GERANT LES STYLES)
// ============================================================================

private fun createAestheticDrawable(type: String, color: Int, status: String): Drawable {
    val radius = 50f
    val radii = when (type) {
        "SINGLE" -> floatArrayOf(radius, radius, radius, radius, radius*2, radius*2, radius*2, radius*2)
        "START" -> floatArrayOf(radius, radius, 0f, 0f, 0f, 0f, radius*2, radius*2)
        "END" -> floatArrayOf(0f, 0f, radius, radius, radius*2, radius*2, 0f, 0f)
        else -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    }

    // Définir les couleurs selon le statut
    val statusColor = when (status) {
        "validate" -> android.graphics.Color.parseColor("#4CAF50") // Vert
        "validate1" -> android.graphics.Color.parseColor("#2196F3") // Bleu
        "pending", "confirm" -> android.graphics.Color.parseColor("#FF9800") // Orange
        "refuse" -> android.graphics.Color.parseColor("#F44336") // Rouge
        else -> color // Couleur par défaut
    }

    return when (status) {
        "validate" -> {
            // APPROVED -> BARRE PLEINE VERTE
            SafeFilledDrawable(statusColor, radii)
        }
        "validate1" -> {
            // APPROVED L1 -> HACHURÉ BLEU
            HatchedDrawable(statusColor, radii)
        }
        "pending", "confirm" -> {
            // PENDING -> HACHURÉ ORANGE
            HatchedDrawable(statusColor, radii)
        }
        "refuse" -> {
            // REFUSED -> FINE LIGNE CONTINUE ROUGE
            RefusedLineDrawable(statusColor)
        }
        else -> {
            // Par défaut -> BARRE PLEINE
            SafeFilledDrawable(statusColor, radii)
        }
    }
}

/**
 * Remplace InsetDrawable + GradientDrawable.
 * Dessine un rectangle plein avec des marges de sécurité.
 * Si la hauteur est trop petite, les marges sont réduites proportionnellement.
 */
private class SafeFilledDrawable(val color: Int, val rawRadii: FloatArray) : Drawable() {
    private val paint = Paint().apply {
        color = this@SafeFilledDrawable.color
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val path = Path()
    private val desiredInset = 15f

    override fun draw(canvas: Canvas) {
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()

        if (width <= 0 || height <= 0) return

        val safeInset = if (height > desiredInset * 3) desiredInset else height * 0.1f
        val rect = RectF(0f, safeInset, width, height - safeInset)

        val safeRadii = clampRadii(rawRadii, rect.width(), rect.height())

        path.reset()
        path.addRoundRect(rect, safeRadii, Path.Direction.CW)

        canvas.drawPath(path, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter }
    override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT

    override fun getConstantState(): ConstantState {
        return SafeFilledDrawableConstantState(color, rawRadii)
    }

    private class SafeFilledDrawableConstantState(
        private val color: Int,
        private val radii: FloatArray
    ) : ConstantState() {
        override fun newDrawable(): Drawable = SafeFilledDrawable(color, radii)
        override fun getChangingConfigurations(): Int = 0
    }
}

private class BlockedDayDecorator(
    private val days: Set<CalendarDay>,
    private val drawable: Drawable,
    private val status: String
) : DayViewDecorator {
    override fun shouldDecorate(day: CalendarDay): Boolean = days.contains(day)
    override fun decorate(view: DayViewFacade) {
        view.setBackgroundDrawable(drawable)

        // Seul l'état "refuse" garde le texte noir, les autres en blanc
        if (status != "refuse") {
            view.addSpan(ForegroundColorSpan(android.graphics.Color.WHITE))
        }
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
            override fun drawBackground(
                c: android.graphics.Canvas,
                p: android.graphics.Paint,
                l: Int,
                r: Int,
                t: Int,
                b: Int,
                b2: Int,
                txt: CharSequence,
                s: Int,
                e: Int,
                ln: Int
            ) {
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

// ============================================================================
// DRAWABLES PERSONNALISÉS (POUR ÉVITER LES CRASHS)
// ============================================================================

/**
 * Dessine des hachures en diagonale.
 * Gère correctement les dimensions pour ne pas crasher si la vue est trop petite.
 */
private class HatchedDrawable(val color: Int, val rawRadii: FloatArray) : Drawable() {
    private val paint = Paint().apply {
        color = this@HatchedDrawable.color
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }
    private val borderPaint = Paint().apply {
        color = this@HatchedDrawable.color
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    private val clipPath = Path()
    private val borderPath = Path()
    private val desiredInset = 15f

    override fun draw(canvas: Canvas) {
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()

        if (width <= 0 || height <= 0) return

        val safeInset = if (height > desiredInset * 3) desiredInset else height * 0.1f
        val rect = RectF(0f, safeInset, width, height - safeInset)

        val safeRadii = clampRadii(rawRadii, rect.width(), rect.height())

        clipPath.reset()
        clipPath.addRoundRect(rect, safeRadii, Path.Direction.CW)

        borderPath.reset()
        borderPath.addRoundRect(rect, safeRadii, Path.Direction.CW)

        canvas.save()
        try {
            canvas.clipPath(clipPath)

            val step = 12f
            var x = -height
            val limit = width + height
            while (x < limit) {
                canvas.drawLine(x, 0f, x + height, height, paint)
                x += step
            }
        } catch (e: Exception) {
            // Sécurité ultime : si le clip échoue, on ne dessine pas les hachures mais on ne crash pas
        } finally {
            canvas.restore()
        }

        canvas.drawPath(borderPath, borderPaint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter }
    override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT

    override fun getConstantState(): ConstantState {
        return HatchedDrawableConstantState(color, rawRadii)
    }

    private class HatchedDrawableConstantState(
        private val color: Int,
        private val radii: FloatArray
    ) : ConstantState() {
        override fun newDrawable(): Drawable = HatchedDrawable(color, radii)
        override fun getChangingConfigurations(): Int = 0
    }
}

/**
 * Dessine une fine ligne au centre (pour les statuts REFUSÉ).
 * Remplace InsetDrawable pour éviter les crashs de hauteurs négatives.
 */
private class RefusedLineDrawable(val color: Int) : Drawable() {
    private val paint = Paint().apply {
        color = this@RefusedLineDrawable.color
        style = Paint.Style.STROKE
        strokeWidth = 5f
        isAntiAlias = true
    }

    override fun draw(canvas: Canvas) {
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()

        if (width <= 0 || height <= 0) return

        val centerY = height / 2f
        val marginX = width * 0.1f

        canvas.drawLine(marginX, centerY, width - marginX, centerY, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter }
    override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT

    override fun getConstantState(): ConstantState {
        return RefusedLineDrawableConstantState(color)
    }

    private class RefusedLineDrawableConstantState(
        private val color: Int
    ) : ConstantState() {
        override fun newDrawable(): Drawable = RefusedLineDrawable(color)
        override fun getChangingConfigurations(): Int = 0
    }
}