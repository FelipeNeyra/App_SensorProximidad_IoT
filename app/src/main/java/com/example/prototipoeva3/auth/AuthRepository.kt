package com.example.prototipoeva3.auth

/** Información mínima de identidad requerida para restaurar una sesión previamente autenticada. */
data class AuthenticatedUser(val uid: String)

/** Interfaz agnóstica del proveedor entre el flujo de la aplicación y Firebase Authentication. */
interface AuthRepository {
    fun signIn(email: String, password: String, onResult: (AuthenticationResult) -> Unit)

    fun currentUser(): AuthenticatedUser?

    fun signOut()

    suspend fun checkUserExistsInAuth(email: String): Result<Boolean>

    suspend fun getLinkedSecurityUserEmail(): String?
    suspend fun getLinkedSecurityUserPhone(): String?

    suspend fun linkSecurityUser(email: String, phone: String)

    suspend fun unlinkSecurityUser()
}
