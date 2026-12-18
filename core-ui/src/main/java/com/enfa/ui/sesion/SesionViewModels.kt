package com.enfa.ui.sesion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enfa.core.datos.ResultadoSesion
import com.enfa.core.datos.SesionRepository
import com.enfa.core.datos.ValidadorSesion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object SinSesion : EstadoSesion
    data class ConSesion(val uid: String) : EstadoSesion
}

/** Decide si se muestra el login o la app. */
@HiltViewModel
class SesionViewModel @Inject constructor(
    private val sesion: SesionRepository,
) : ViewModel() {
    val estado: StateFlow<EstadoSesion> = sesion.usuario
        .map { uid -> if (uid == null) EstadoSesion.SinSesion else EstadoSesion.ConSesion(uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoSesion.Cargando)

    fun cerrarSesion() = sesion.cerrarSesion()
}

enum class ModoAcceso { ENTRAR, REGISTRARSE }

data class AccesoUiState(
    val modo: ModoAcceso = ModoAcceso.ENTRAR,
    val correo: String = "",
    val contrasena: String = "",
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val ocupado: Boolean = false,
    val mensaje: String? = null,
)

@HiltViewModel
class AccesoViewModel @Inject constructor(
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(AccesoUiState())
    val estado: StateFlow<AccesoUiState> = _estado.asStateFlow()

    fun onCorreo(v: String) = _estado.update { it.copy(correo = v, errorCorreo = null) }
    fun onContrasena(v: String) = _estado.update { it.copy(contrasena = v, errorContrasena = null) }
    fun cambiarModo() = _estado.update {
        it.copy(modo = if (it.modo == ModoAcceso.ENTRAR) ModoAcceso.REGISTRARSE else ModoAcceso.ENTRAR, errorContrasena = null)
    }
    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    fun continuar() {
        val s = _estado.value
        if (s.ocupado) return
        val errorCorreo = if (ValidadorSesion.correoValido(s.correo)) null else "Escribe un correo válido"
        val errorContrasena = if (ValidadorSesion.contrasenaValida(s.contrasena)) null
        else "Mínimo ${ValidadorSesion.MIN_CONTRASENA} caracteres"
        if (errorCorreo != null || errorContrasena != null) {
            _estado.update { it.copy(errorCorreo = errorCorreo, errorContrasena = errorContrasena) }
            return
        }
        _estado.update { it.copy(ocupado = true) }
        viewModelScope.launch {
            val resultado = if (s.modo == ModoAcceso.ENTRAR) {
                sesion.iniciarSesion(s.correo, s.contrasena)
            } else {
                sesion.registrarse(s.correo, s.contrasena)
            }
            // Si salió bien, SesionViewModel cambia de pantalla solo.
            _estado.update {
                it.copy(ocupado = false, mensaje = (resultado as? ResultadoSesion.Error)?.mensaje)
            }
        }
    }

    fun recuperarContrasena() {
        val correo = _estado.value.correo
        if (!ValidadorSesion.correoValido(correo)) {
            _estado.update { it.copy(errorCorreo = "Escribe tu correo para mandarte el enlace") }
            return
        }
        viewModelScope.launch {
            val mensaje = when (val r = sesion.recuperarContrasena(correo)) {
                ResultadoSesion.Ok -> "Te mandamos un correo para cambiar tu contraseña"
                is ResultadoSesion.Error -> r.mensaje
            }
            _estado.update { it.copy(mensaje = mensaje) }
        }
    }
}
