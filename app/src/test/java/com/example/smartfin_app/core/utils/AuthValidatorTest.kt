package com.example.smartfin_app.core.utils

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun validateEmail_acceptsValidEmails() {
        assertNull(AuthValidator.validateEmail("user@smartfin.lk"))
        assertNull(AuthValidator.validateEmail("  kavindu.fernando+test@example.co.uk  "))
    }

    @Test
    fun validateEmail_rejectsBlankAndMalformedEmails() {
        assertNotNull(AuthValidator.validateEmail(""))
        assertNotNull(AuthValidator.validateEmail("   "))
        assertNotNull(AuthValidator.validateEmail("invalid-email"))
        assertNotNull(AuthValidator.validateEmail("user@domain"))
        assertNotNull(AuthValidator.validateEmail("@domain.com"))
    }

    @Test
    fun validateRegistrationPassword_requiresMinimumEightCharacters() {
        assertNotNull(AuthValidator.validateRegistrationPassword(""))
        assertNotNull(AuthValidator.validateRegistrationPassword("1234567"))
        assertNull(AuthValidator.validateRegistrationPassword("12345678"))
        assertNull(AuthValidator.validateRegistrationPassword("StrongPass123!"))
    }

    @Test
    fun validateConfirmPassword_requiresExactMatch() {
        assertNotNull(AuthValidator.validateConfirmPassword("Password1", ""))
        assertNotNull(AuthValidator.validateConfirmPassword("Password1", "Password2"))
        assertNull(AuthValidator.validateConfirmPassword("Password1", "Password1"))
    }

    @Test
    fun validateFullName_requiresNonBlankMinimumLength() {
        assertNotNull(AuthValidator.validateFullName(""))
        assertNotNull(AuthValidator.validateFullName("A"))
        assertNull(AuthValidator.validateFullName("Kavindu Fernando"))
    }
}
