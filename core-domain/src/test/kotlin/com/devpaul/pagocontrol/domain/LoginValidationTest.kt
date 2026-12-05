package com.devpaul.pagocontrol.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginValidationTest {
    @Test
    fun rejectsMalformedEmail() {
        listOf("", "carlos", "carlos@", "@pagocontrol.pe", "carlos @mail.pe").forEach {
            assertFalse(LoginValidation.validEmail(it))
        }
        assertTrue(LoginValidation.validEmail(" demo@pagocontrol.pe "))
    }

    @Test
    fun passwordRequiresSixCharactersWithoutCompositionRules() {
        assertFalse(LoginValidation.validPassword("12345"))
        assertTrue(LoginValidation.validPassword("123456"))
        assertTrue(LoginValidation.validPassword("abcdef"))
        assertTrue(LoginValidation.validPassword("123456789"))
    }
}
