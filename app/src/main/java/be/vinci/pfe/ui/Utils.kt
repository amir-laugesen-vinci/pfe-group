package be.vinci.pfe.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

// Fonction récursive qui cherche l'Activité parente
fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}