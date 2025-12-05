package be.vinci.pfe.service.api

@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.m2oId(field: String): Int? {
    val value = this[field] ?: return null
    val arr = value as? Array<*>
    val idNum = arr?.getOrNull(0) as? Number
    return idNum?.toInt()
}

@Suppress("UNCHECKED_CAST")
fun Map<String, Any?>.m2oName(field: String): String? {
    val value = this[field] ?: return null
    val arr = value as? Array<*>
    return arr?.getOrNull(1) as? String
}

fun Map<String, Any?>.string(field: String): String? =
    this[field] as? String

fun Map<String, Any?>.int(field: String): Int? =
    (this[field] as? Number)?.toInt()

fun Map<String, Any?>.double(field: String): Double? =
    (this[field] as? Number)?.toDouble()