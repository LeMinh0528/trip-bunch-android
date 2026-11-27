package com.capybanana.tripbunch.designsystem.format

import java.text.Normalizer

private val Marks = Regex("\\p{Mn}+")

/** Case- and accent-insensitive match key for picker search ("Nhật Bản" and "nhat ban" match; đ → d). */
fun String.searchKey(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(Marks, "").replace('đ', 'd')

/** True when [query] is blank or any of [fields] contains it, ignoring case and accents. */
fun matchesSearch(query: String, vararg fields: String): Boolean {
    val key = query.searchKey()
    return key.isEmpty() || fields.any { it.searchKey().contains(key) }
}
