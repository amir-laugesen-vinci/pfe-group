package be.vinci.pfe.model.dto

/**
 * Représente une session d'auth avec Odoo.
 * Ne contient PAS le mot de passe, juste les infos
 * nécessaires pour identifier l'utilisateur côté Odoo.
 */
data class AuthSessionDto(
    val uid: Int,   // id du res.users retourné par authenticate
    val login: String // login utilisé (souvent l'email)
)