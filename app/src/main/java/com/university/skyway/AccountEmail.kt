package com.university.skyway

import android.util.Patterns

enum class EmailError { REQUIRED, INVALID, ALREADY_REGISTERED }

internal fun validateAccountEmail(email: String): EmailError? {
    return when {
        email.isEmpty() -> EmailError.REQUIRED
        email.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> EmailError.INVALID
        else -> null
    }
}
