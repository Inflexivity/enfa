package com.enfa.sucursal.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enfa.core.datos.PedidosRepository
import com.enfa.core.datos.SesionRepository
import com.enfa.core.modelo.Campo
import com.enfa.core.modelo.NuevoPedido
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.Sucursal
import com.enfa.core.modelo.Telefono
import com.enfa.core.modelo.TipoPedido
import com.enfa.core.modelo.ValidadorPedido
import com.enfa.sucursal.datos.PerfilSucursalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

// ---------- Inicio ----------

data class InicioUiState(
    val cargando: Boolean = true,
    val perfil: Sucursal? = null,
    val pedidos: List<Pedido> = emptyList(),
    val error: String? = null,
    val mensaje: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InicioViewModel @Inject constructor(
    perfilRepo: PerfilSucursalRepository,
    private val pedidos: PedidosRepository,
    sesion: SesionRepository,
) : ViewModel() {

    private val mensaje = MutableStateFlow<String?>(null)

    private val misPedidos: Flow<Result<List<Pedido>>> =
        sesion.usuario.filterNotNull()
            .flatMapLatest { uid -> pedidos.observarDeSucursal(uid) }
            .map { Result.success(it) }
            .catch { emit(Result.failure(it)) }

    val estado: StateFlow<InicioUiState> =
        combine(perfilRepo.perfil, misPedidos, mensaje) { perfil, resultado, msj ->
            InicioUiState(
                cargando = false,
                perfil = perfil,
                pedidos = resultado.getOrDefault(emptyList()),
                error = resultado.exceptionOrNull()?.let { "No se pudieron cargar tus solicitudes. Revisa tu conexión." },
                mensaje = msj,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())

    fun cancelar(pedido: Pedido) {
        viewModelScope.launch {
            mensaje.value = runCatching { pedidos.cancelar(pedido.id) }
                .fold({ "Solicitud cancelada" }, { "No se pudo cancelar. Intenta de nuevo." })
        }
    }

    fun mensajeMostrado() {
        mensaje.value = null
    }
}

// ---------- Perfil de la sucursal ----------

data class PerfilUiState(
    val nombre: String = "",
    val direccion: String = "",
    val telefono: String = "",
    val errorNombre: Boolean = false,
    val errorDireccion: Boolean = false,
    val errorTelefono: Boolean = false,
    val guardado: Boolean = false,
)

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val perfilRepo: PerfilSucursalRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            perfilRepo.perfil.first()?.let { s ->
                _estado.update { it.copy(nombre = s.nombre, direccion = s.direccion, telefono = s.telefono) }
            }
        }
    }

    fun onNombre(v: String) = _estado.update { it.copy(nombre = v, errorNombre = false) }
    fun onDireccion(v: String) = _estado.update { it.copy(direccion = v, errorDireccion = false) }
    fun onTelefono(v: String) = _estado.update { it.copy(telefono = v, errorTelefono = false) }

    fun guardar() {
        val s = _estado.value
        val errores = s.copy(
            errorNombre = s.nombre.isBlank(),
            errorDireccion = s.direccion.isBlank(),
            errorTelefono = !Telefono.esValido(s.telefono),
        )
        if (errores.errorNombre || errores.errorDireccion || errores.errorTelefono) {
            _estado.value = errores
            return
        }
        viewModelScope.launch {
            perfilRepo.guardar(Sucursal(s.nombre.trim(), s.direccion.trim(), Telefono.digitos(s.telefono)))
            _estado.update { it.copy(guardado = true) }
        }
    }
}

// ---------- Nueva solicitud ----------

data class NuevoPedidoUiState(
    val formulario: NuevoPedido,
    val errores: Map<Campo, String> = emptyMap(),
    val enviando: Boolean = false,
    /** Mensaje para mostrar al volver al inicio cuando se envió. */
    val enviado: String? = null,
    val mensaje: String? = null,
)

@HiltViewModel
class NuevoPedidoViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val perfilRepo: PerfilSucursalRepository,
    private val pedidos: PedidosRepository,
) : ViewModel() {

    private val tipo = TipoPedido.valueOf(checkNotNull(estadoGuardado.get<String>(ARG_TIPO)))

    private val _estado = MutableStateFlow(NuevoPedidoUiState(NuevoPedido(tipo)))
    val estado: StateFlow<NuevoPedidoUiState> = _estado.asStateFlow()

    fun editar(campo: Campo, valor: String) = _estado.update {
        val f = it.formulario
        val nuevo = when (campo) {
            Campo.CLIENTE -> f.copy(cliente = valor)
            Campo.DESCRIPCION -> f.copy(descripcion = valor.take(ValidadorPedido.MAX_DESCRIPCION))
            Campo.RECOLECCION -> f.copy(direccionRecoleccion = valor)
            Campo.ENTREGA -> f.copy(direccionEntrega = valor)
            Campo.MONTO -> f.copy(montoTexto = valor)
        }
        it.copy(formulario = nuevo, errores = it.errores - campo)
    }

    fun enviar() {
        val actual = _estado.value
        if (actual.enviando) return
        val errores = ValidadorPedido.validar(actual.formulario)
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        _estado.update { it.copy(enviando = true) }
        viewModelScope.launch {
            val sucursal = perfilRepo.perfil.first()
            if (sucursal == null) {
                _estado.update { it.copy(enviando = false, mensaje = "Primero registra los datos de tu sucursal") }
                return@launch
            }
            val resultado = runCatching {
                // Sin señal, Firebase guarda la solicitud y la manda al volver la conexión.
                withTimeoutOrNull(TIEMPO_ESPERA_MS) { pedidos.crear(actual.formulario, sucursal) }
            }
            _estado.update {
                resultado.fold(
                    onSuccess = { id ->
                        it.copy(
                            enviando = false,
                            enviado = if (id != null) "Solicitud enviada a los repartidores" else "Sin conexión: se enviará al volver la señal",
                        )
                    },
                    onFailure = { _ -> it.copy(enviando = false, mensaje = "No se pudo enviar. Intenta de nuevo.") },
                )
            }
        }
    }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    companion object {
        const val ARG_TIPO = "tipo"
        private const val TIEMPO_ESPERA_MS = 10_000L
    }
}
