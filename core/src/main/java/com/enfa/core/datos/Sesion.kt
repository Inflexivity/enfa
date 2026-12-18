package com.enfa.core.datos

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoSesion {
    data object Ok : ResultadoSesion
    data class Error(val mensaje: String) : ResultadoSesion
}

class SesionRequeridaException : IllegalStateException("Inicia sesión para continuar")

interface SesionRepository {
    /** uid del usuario con sesión, o null si no hay. Emite de nuevo al entrar o salir. */
    val usuario: Flow<String?>

    /** uid actual. Lanza [SesionRequeridaException] si no hay sesión. */
    suspend fun uid(): String

    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoSesion
    suspend fun registrarse(correo: String, contrasena: String): ResultadoSesion
    suspend fun recuperarContrasena(correo: String): ResultadoSesion
    fun cerrarSesion()
}

@Singleton
class FirebaseSesion @Inject constructor(
    private val auth: FirebaseAuth,
) : SesionRepository {

    override val usuario: Flow<String?> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(oyente)
        awaitClose { auth.removeAuthStateListener(oyente) }
    }.distinctUntilChanged()

    override suspend fun uid(): String = auth.currentUser?.uid ?: throw SesionRequeridaException()

    override suspend fun iniciarSesion(correo: String, contrasena: String) =
        ejecutar { auth.signInWithEmailAndPassword(correo.trim(), contrasena).await() }

    override suspend fun registrarse(correo: String, contrasena: String) =
        ejecutar { auth.createUserWithEmailAndPassword(correo.trim(), contrasena).await() }

    override suspend fun recuperarContrasena(correo: String) =
        ejecutar { auth.sendPasswordResetEmail(correo.trim()).await() }

    override fun cerrarSesion() = auth.signOut()

    /** Traduce los errores de Firebase a mensajes que entiende cualquier usuario. */
    private suspend fun ejecutar(accion: suspend () -> Unit): ResultadoSesion = try {
        accion()
        ResultadoSesion.Ok
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthWeakPasswordException) {
        ResultadoSesion.Error("La contraseña debe tener al menos 6 caracteres")
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        ResultadoSesion.Error("Correo o contraseña incorrectos")
    } catch (e: FirebaseAuthInvalidUserException) {
        ResultadoSesion.Error("No hay una cuenta con ese correo")
    } catch (e: FirebaseAuthUserCollisionException) {
        ResultadoSesion.Error("Ya existe una cuenta con ese correo")
    } catch (e: FirebaseNetworkException) {
        ResultadoSesion.Error("Sin conexión. Revisa tu internet.")
    } catch (e: Exception) {
        ResultadoSesion.Error("No se pudo completar. Intenta de nuevo.")
    }
}

object ValidadorSesion {
    private val patronCorreo = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]{2,}$""")
    const val MIN_CONTRASENA = 6

    fun correoValido(correo: String) = patronCorreo.matches(correo.trim())
    fun contrasenaValida(contrasena: String) = contrasena.length >= MIN_CONTRASENA
}
