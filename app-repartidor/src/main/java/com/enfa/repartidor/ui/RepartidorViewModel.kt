package com.enfa.repartidor.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enfa.core.datos.PedidosRepository
import com.enfa.core.datos.SesionRepository
import com.enfa.core.modelo.EstadoPedido
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.Repartidor
import com.enfa.core.modelo.ResultadoAceptar
import com.enfa.core.modelo.Telefono
import com.enfa.repartidor.datos.PerfilRepartidorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RepartidorUiState(
    val perfilCargado: Boolean = false,
    val perfil: Repartidor? = null,
    val cargando: Boolean = true,
    val disponibles: List<Pedido> = emptyList(),
    val mios: List<Pedido> = emptyList(),
    val error: String? = null,
    val ocupadoId: String? = null,
    val mensaje: String? = null,
)

sealed interface EventoRepartidor {
    data class PedidosNuevos(val cantidad: Int) : EventoRepartidor
    data object IrAMisPedidos : EventoRepartidor
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RepartidorViewModel @Inject constructor(
    private val perfilRepo: PerfilRepartidorRepository,
    private val pedidos: PedidosRepository,
    private val sesion: SesionRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(RepartidorUiState())
    val estado: StateFlow<RepartidorUiState> = _estado.asStateFlow()

    private val _eventos = Channel<EventoRepartidor>(Channel.BUFFERED)
    val eventos: Flow<EventoRepartidor> = _eventos.receiveAsFlow()

    /** Ids ya vistos, para avisar solo de los pedidos que llegan después de abrir la app. */
    private var vistos: Set<String>? = null

    init {
        viewModelScope.launch {
            perfilRepo.perfil.collect { p -> _estado.update { it.copy(perfil = p, perfilCargado = true) } }
        }
        viewModelScope.launch {
            // Primero la sesión: las reglas de Firebase no dejan leer sin ella.
            sesion.usuario.filterNotNull()
                .flatMapLatest { pedidos.observarPendientes() }
                .catch { _estado.update { it.copy(cargando = false, error = "No se pudieron cargar los pedidos. Revisa tu conexión.") } }
                .collect { lista ->
                    avisarNuevos(lista)
                    _estado.update { it.copy(cargando = false, error = null, disponibles = lista) }
                }
        }
        viewModelScope.launch {
            sesion.usuario.filterNotNull()
                .flatMapLatest { uid -> pedidos.observarDeRepartidor(uid) }
                .catch { /* el error ya se muestra en la otra lista */ }
                .collect { lista ->
                    _estado.update { it.copy(mios = lista.filter { p -> p.estado != EstadoPedido.CANCELADO }) }
                }
        }
    }

    private fun avisarNuevos(lista: List<Pedido>) {
        val ids = lista.map { it.id }.toSet()
        val anteriores = vistos
        if (anteriores != null) {
            val nuevos = (ids - anteriores).size
            if (nuevos > 0) _eventos.trySend(EventoRepartidor.PedidosNuevos(nuevos))
        }
        vistos = anteriores.orEmpty() + ids
    }

    /** Devuelve true si se guardó. */
    fun guardarPerfil(nombre: String, telefono: String): Boolean {
        if (nombre.isBlank() || !Telefono.esValido(telefono)) return false
        viewModelScope.launch { perfilRepo.guardar(Repartidor(nombre.trim(), Telefono.digitos(telefono))) }
        return true
    }

    fun aceptar(pedido: Pedido) {
        val perfil = _estado.value.perfil ?: return
        if (_estado.value.ocupadoId != null) return
        _estado.update { it.copy(ocupadoId = pedido.id) }
        viewModelScope.launch {
            val resultado = runCatching { pedidos.aceptar(pedido.id, perfil) }
                .getOrElse { ResultadoAceptar.Error(it.message ?: "sin conexión") }
            val mensaje = when (resultado) {
                ResultadoAceptar.Aceptado -> "Pedido aceptado. Avísale a la sucursal desde Mis pedidos."
                ResultadoAceptar.YaNoDisponible -> "Otro repartidor ya tomó este pedido"
                is ResultadoAceptar.Error -> "No se pudo aceptar: ${resultado.mensaje}"
            }
            _estado.update { it.copy(ocupadoId = null, mensaje = mensaje) }
            if (resultado == ResultadoAceptar.Aceptado) _eventos.trySend(EventoRepartidor.IrAMisPedidos)
        }
    }

    fun marcarEntregado(pedido: Pedido) {
        if (_estado.value.ocupadoId != null) return
        _estado.update { it.copy(ocupadoId = pedido.id) }
        viewModelScope.launch {
            val mensaje = runCatching { pedidos.marcarEntregado(pedido.id) }
                .fold({ "Pedido para ${pedido.cliente} entregado" }, { "No se pudo actualizar. Intenta de nuevo." })
            _estado.update { it.copy(ocupadoId = null, mensaje = mensaje) }
        }
    }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }
}
