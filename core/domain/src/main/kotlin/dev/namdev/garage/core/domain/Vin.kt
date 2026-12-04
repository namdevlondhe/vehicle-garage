package dev.namdev.garage.core.domain

/** Result of checking a VIN before any network call. */
sealed interface VinCheck {
    data class Valid(val vin: String) : VinCheck
    data class WrongLength(val length: Int) : VinCheck
    data class InvalidCharacters(val characters: Set<Char>) : VinCheck
    data class BadCheckDigit(val expected: Char, val actual: Char) : VinCheck
}

/**
 * Validates a 17-character VIN (ISO 3779, as used in North America since 1981): letters I, O and Q are never used,
 * and position 9 is a check digit computed from the other sixteen. Most typing mistakes fail the check digit,
 * so they're caught before calling the decoder.
 */
object VinValidator {
    const val LENGTH = 17
    private const val CHECK_POSITION = 8
    private const val MODULUS = 11
    private const val TEN = 10

    private val weights = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)

    /** Letter values; digits are worth themselves. */
    private val values: Map<Char, Int> = mapOf(
        'A' to 1, 'B' to 2, 'C' to 3, 'D' to 4, 'E' to 5, 'F' to 6, 'G' to 7, 'H' to 8,
        'J' to 1, 'K' to 2, 'L' to 3, 'M' to 4, 'N' to 5, 'P' to 7, 'R' to 9,
        'S' to 2, 'T' to 3, 'U' to 4, 'V' to 5, 'W' to 6, 'X' to 7, 'Y' to 8, 'Z' to 9,
    ) + ('0'..'9').associateWith { it - '0' }

    /** Upper-cases and drops spaces and dashes, which people type when copying from a document. */
    fun normalize(input: String): String = input.filterNot { it.isWhitespace() || it == '-' }.uppercase()

    fun check(input: String): VinCheck {
        val vin = normalize(input)
        val invalid = vin.filterNot { it in values }.toSet()
        return when {
            invalid.isNotEmpty() -> VinCheck.InvalidCharacters(invalid)
            vin.length != LENGTH -> VinCheck.WrongLength(vin.length)
            else -> {
                val expected = checkDigit(vin)
                if (vin[CHECK_POSITION] == expected) {
                    VinCheck.Valid(vin)
                } else {
                    VinCheck.BadCheckDigit(expected, vin[CHECK_POSITION])
                }
            }
        }
    }

    fun checkDigit(vin: String): Char {
        val remainder = vin.indices.sumOf { values.getValue(vin[it]) * weights[it] } % MODULUS
        return if (remainder == TEN) 'X' else '0' + remainder
    }
}
