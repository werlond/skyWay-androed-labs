package com.university.skyway

import kotlinx.serialization.Serializable

private val namePattern = Regex("""\p{L}[\p{L}\p{M}]*(?:[ '’‑-]\p{L}[\p{L}\p{M}]*)*""")

@Serializable
data class FullName(
    val lastName: String,
    val firstName: String,
    val patronymic: String?
) {
    val displayName: String
        get() = listOfNotNull(lastName, firstName, patronymic).joinToString(" ").trim()

    fun trimmed() = FullName(lastName.trim(), firstName.trim(), patronymic?.trim())

    fun isValid(): Boolean {
        return isNamePartValid(lastName) && isNamePartValid(firstName) &&
            (patronymic == null || isNamePartValid(patronymic))
    }
}

internal fun isNamePartValid(value: String): Boolean {
    val part = value.trim()
    return part.length <= 50 && part.matches(namePattern)
}
