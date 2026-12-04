package dev.namdev.garage.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VinValidatorTest {

    @Test
    fun `accepts real VINs, including an X check digit`() {
        assertEquals(VinCheck.Valid("1HGCM82633A004352"), VinValidator.check("1HGCM82633A004352"))
        assertEquals(VinCheck.Valid("5YJ3E1EA2KF317000"), VinValidator.check("5YJ3E1EA2KF317000"))
        assertEquals('X', VinValidator.checkDigit("1M8GDM9AXKP042788"))
        assertEquals(VinCheck.Valid("1M8GDM9AXKP042788"), VinValidator.check("1M8GDM9AXKP042788"))
    }

    @Test
    fun `normalizes case, spaces and dashes`() {
        assertEquals(VinCheck.Valid("1HGCM82633A004352"), VinValidator.check(" 1hgcm 8263-3a004352 "))
    }

    @Test
    fun `rejects the letters I, O and Q and other symbols`() {
        assertEquals(VinCheck.InvalidCharacters(setOf('O', 'I')), VinValidator.check("1HGCM8263OA00435I"))
        assertEquals(VinCheck.InvalidCharacters(setOf('*')), VinValidator.check("1HGCM826*3A004352"))
    }

    @Test
    fun `reports the length when it is not 17`() {
        assertEquals(VinCheck.WrongLength(16), VinValidator.check("1HGCM82633A00435"))
        assertEquals(VinCheck.WrongLength(0), VinValidator.check(""))
    }

    @Test
    fun `catches a single mistyped character through the check digit`() {
        assertEquals(VinCheck.BadCheckDigit(expected = '5', actual = '3'), VinValidator.check("1HGCM82633A004353"))
    }
}
