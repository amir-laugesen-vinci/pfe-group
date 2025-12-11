package be.vinci.pfe.ui.theme

import androidx.compose.ui.graphics.Color

// Palette standard Odoo Enterprise
fun getOdooColor(colorIndex: Int?): Color {
    return when (colorIndex) {
        0 -> Color(0xFFC9372E) // Rouge (Par défaut / Vinci)
        1 -> Color(0xFFF06050) // Rouge Orange
        2 -> Color(0xFFF4A460) // Orange
        3 -> Color(0xFFF7CD1F) // Jaune
        4 -> Color(0xFF6CC1ED) // Bleu clair
        5 -> Color(0xFF814968) // Violet foncé
        6 -> Color(0xFFEB7E7F) // Saumon
        7 -> Color(0xFF2C8397) // Sarcelle
        8 -> Color(0xFF475577) // Bleu gris
        9 -> Color(0xFFD6145F) // Magenta
        10 -> Color(0xFF30C381) // Vert
        11 -> Color(0xFF9365B8) // Violet
        else -> Color(0xFFC9372E) // Couleur par défaut si null
    }
}