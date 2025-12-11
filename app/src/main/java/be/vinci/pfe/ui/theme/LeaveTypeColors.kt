package be.vinci.pfe.ui.theme

import androidx.compose.ui.graphics.Color

object LeaveTypeColors {

    // Couleurs disponibles
    private val typeColors = listOf(
        Color(0xFF2196F3), Color(0xFFFF9800), Color(0xFF4CAF50), Color(0xFF9C27B0),
        Color(0xFFFFC107), Color(0xFFF44336), Color(0xFF00BCD4), Color(0xFFE91E63),
        Color(0xFF3F51B5), Color(0xFF8BC34A), Color(0xFFFF5722), Color(0xFF607D8B),
        Color(0xFFCDDC39), Color(0xFF9E9E9E), Color(0xFF673AB7), Color(0xFF00FF00),
        Color(0xFFFF00FF), Color(0xFF00FFFF)
    )

    private val _typeColorMap = mutableMapOf<String, Color>()
    val typeColorMap: Map<String, Color> get() = _typeColorMap

    // Assigne une couleur à chaque type de congé, si elle n’existe pas encore
    fun assignColorsToTypes(types: List<String>) {
        types.forEachIndexed { index, typeName ->
            if (!_typeColorMap.containsKey(typeName)) {
                _typeColorMap[typeName] = typeColors[index % typeColors.size]
            }
        }
    }

    // Récupère la couleur pour un type (fallback: gris)
    fun getColor(typeName: String) = _typeColorMap[typeName] ?: Color.Gray
}