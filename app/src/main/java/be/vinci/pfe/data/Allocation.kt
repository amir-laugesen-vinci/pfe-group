package be.vinci.pfe.data

data class Allocation(
    val type: String,
    val remaining: Int,
    val total: Int,
    val color: String
)