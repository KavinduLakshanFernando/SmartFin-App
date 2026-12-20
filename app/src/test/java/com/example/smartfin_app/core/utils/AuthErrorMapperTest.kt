package com.example.smartfin_app.core.utils

import com.example.smartfin_app.domain.model.AuthFailureException
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthErrorMapperTest {

    @Test
    fun map_preservesExistingAuthFailureException() {
        val original = AuthFailureException("Custom error", isNetworkError = true)
        assertSame(original, AuthErrorMapper.map(original))
    }

    @Test
    fun map_mapsIOExceptionToRecoverableNetworkError() {
        val mapped = AuthErrorMapper.map(IOException("timeout"))
        assertTrue(mapped.isNetworkError)
        assertFalse(mapped.isRequiresReauth)
    }

    @Test
    fun map_mapsMissingFirebaseAppToConfigError() {
        val mapped = AuthErrorMapper.map(IllegalStateException("Default FirebaseApp is not initialized"))
        assertTrue(mapped.isConfigurationMissing)
        assertTrue(mapped.message.contains("smartfin-7a736"))
    }

    @Test
    fun mapErrorCode_usesGenericMessageForInvalidCredentialAndNotFound() {
        val wrongPassword = AuthErrorMapper.mapErrorCode("ERROR_WRONG_PASSWORD")
        val userNotFound = AuthErrorMapper.mapErrorCode("ERROR_USER_NOT_FOUND")
        assertTrue(wrongPassword.message == userNotFound.message)
        assertTrue(wrongPassword.message.contains("Invalid email or password"))
    }

    @Test
    fun mapErrorCode_marksExpiredTokenAsReauthRequired() {
        val expired = AuthErrorMapper.mapErrorCode("ERROR_USER_TOKEN_EXPIRED")
        assertTrue(expired.isRequiresReauth)
    }
}
