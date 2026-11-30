package com.example.domain.util

object PhoneNormalizer {
    /**
     * Normalizes Tanzanian phone numbers into canonical E.164 format (+255XXXXXXXXX).
     * Supports: +255763923783, 255763923783, 0763923783, 763923783, and whitespace/dashes.
     */
    fun normalize(raw: String): Result<String> {
        val cleaned = raw.trim()
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")

        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Phone number is required"))
        }

        val digitsOnly = if (cleaned.startsWith("+")) cleaned.substring(1) else cleaned
        if (!digitsOnly.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Phone number must contain only digits"))
        }

        val national = when {
            cleaned.startsWith("+255") -> digitsOnly.removePrefix("255")
            digitsOnly.startsWith("255") && digitsOnly.length == 12 -> digitsOnly.removePrefix("255")
            digitsOnly.startsWith("0") && digitsOnly.length == 10 -> digitsOnly.substring(1)
            digitsOnly.length == 9 -> digitsOnly
            else -> return Result.failure(
                IllegalArgumentException("Enter a valid Tanzanian number (e.g., +255763923783 or 0763923783)")
            )
        }

        if (national.length != 9 || (national[0] != '6' && national[0] != '7')) {
            return Result.failure(
                IllegalArgumentException("Tanzanian mobile numbers must be 9 digits starting with 6 or 7 after +255")
            )
        }

        return Result.success("+255$national")
    }
}
