package com.enfa.repartidor

import com.enfa.core.datos.PedidosRepository
import com.enfa.core.datos.ResultadoSesion
import com.enfa.core.datos.SesionRepository
import com.enfa.core.modelo.EstadoPedido
import com.enfa.core.modelo.NuevoPedido
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.Repartidor
import com.enfa.core.modelo.ResultadoAceptar
import com.enfa.core.modelo.Sucursal
import com.enfa.core.modelo.TipoPedido
import com.enfa.repartidor.datos.PerfilRepartidorRepository
import com.enfa.repartidor.ui.EventoRepartidor
import com.enfa.repartidor.ui.RepartidorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private fun pedido(id: String) = Pedido(
    id = id,
    tipo = TipoPedido.ENTREGA,
    estado = EstadoPedido.PENDIENTE,
    sucursalId = "s1",
    sucursal = Sucursal("Centro", "Av. Juárez 10", "4271234567"),
    cliente = "Ana",
    descripcion = "Caja",
    direccionRecoleccion = "Av. Juárez 10",
    direccionEntrega = "Calle 5",
    monto = 250.0,
    creadoEn = 0,
)

private class PedidosFalsos : PedidosRepository {
    val todos = MutableStateFlow(listOf(pedido("a")))
    var respuestaAceptar: ResultadoAceptar = ResultadoAceptar.Aceptado
    override fun observarPendientes(): Flow<List<Pedido>> = todos.map { l -> l.filter { it.estado == EstadoPedido.PENDIENTE } }
    override fun observarDeSucursal(sucursalId: String): Flow<List<Pedido>> = todos
    override fun observarDeRepartidor(repartidorId: String): Flow<List<Pedido>> =
        todos.map { l -> l.filter { it.repartidorId == repartidorId } }
    override suspend fun crear(pedido: NuevoPedido, sucursal: Sucursal) = "x"
    override suspend fun aceptar(pedidoId: String, repartidor: Repartidor) = respuestaAceptar
    override suspend fun marcarEntregado(pedidoId: String) = Unit
    override suspend fun cancelar(pedidoId: String) = Unit
}

private class PerfilFalso : PerfilRepartidorRepository {
    override val perfil = MutableStateFlow<Repartidor?>(Repartidor("Beto", "4270000000"))
    override suspend fun guardar(repartidor: Repartidor) { perfil.value = repartidor }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RepartidorViewModelTest {

    private val pedidos = PedidosFalsos()
    private val sesion = object : SesionRepository {
        override val usuario: Flow<String?> = flowOf("r1")
        override suspend fun uid() = "r1"
        override suspend fun iniciarSesion(correo: String, contrasena: String) = ResultadoSesion.Ok
        override suspend fun registrarse(correo: String, contrasena: String) = ResultadoSesion.Ok
        override suspend fun recuperarContrasena(correo: String) = ResultadoSesion.Ok
        override fun cerrarSesion() = Unit
    }

    @Before fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun despues() = Dispatchers.resetMain()

    private fun crear() = RepartidorViewModel(PerfilFalso(), pedidos, sesion)

    @Test
    fun `muestra los pedidos pendientes`() {
        val vm = crear()
        assertFalse(vm.estado.value.cargando)
        assertEquals(listOf("a"), vm.estado.value.disponibles.map { it.id })
    }

    @Test
    fun `avisa solo de los pedidos que llegan despues`() = runTest {
        val vm = crear()
        pedidos.todos.value = pedidos.todos.value + pedido("b") + pedido("c")
        val evento = withTimeout(1_000) { vm.eventos.first() }
        assertEquals(EventoRepartidor.PedidosNuevos(2), evento)
    }

    @Test
    fun `si otro repartidor gano el pedido se avisa`() {
        pedidos.respuestaAceptar = ResultadoAceptar.YaNoDisponible
        val vm = crear()
        vm.aceptar(pedido("a"))
        assertEquals("Otro repartidor ya tomó este pedido", vm.estado.value.mensaje)
        assertEquals(null, vm.estado.value.ocupadoId)
    }

    @Test
    fun `al aceptar manda a mis pedidos`() = runTest {
        val vm = crear()
        vm.aceptar(pedido("a"))
        assertEquals(EventoRepartidor.IrAMisPedidos, withTimeout(1_000) { vm.eventos.first() })
    }

    @Test
    fun `rechaza un perfil con telefono incompleto`() {
        val vm = crear()
        assertFalse(vm.guardarPerfil("Beto", "123"))
        assertTrue(vm.guardarPerfil("Beto", "427 000 0000"))
    }
}
