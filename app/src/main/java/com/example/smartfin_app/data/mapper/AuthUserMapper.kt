package com.example.smartfin_app.data.mapper

import com.example.smartfin_app.domain.model.AuthUser
import com.google.firebase.auth.FirebaseUser

/**
 * Maps Firebase SDK [FirebaseUser] objects into pure domain [AuthUser] models.
 */
object AuthUserMapper {
    fun toDomain(firebaseUser: FirebaseUser): AuthUser {
        return AuthUser(
            uid = firebaseUser.uid,
            email = firebaseUser.email.orEmpty(),
            displayName = firebaseUser.displayName.orEmpty(),
            isEmailVerified = firebaseUser.isEmailVerified
        )
    }
}
