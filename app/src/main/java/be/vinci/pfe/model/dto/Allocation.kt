package be.vinci.pfe.model.dto

data class Allocation(
    val type: String,
    val remaining: Int,
    val total: Int,
    val color: String
)