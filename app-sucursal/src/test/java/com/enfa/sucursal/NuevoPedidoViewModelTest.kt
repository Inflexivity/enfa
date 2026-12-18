package com.enfa.sucursal

import androidx.lifecycle.SavedStateHandle
import com.enfa.core.datos.PedidosRepository
import com.enfa.core.modelo.Campo
import com.enfa.core.modelo.NuevoPedido
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.Repartidor
import com.enfa.core.modelo.ResultadoAceptar
import com.enfa.core.modelo.Sucursal
import com.enfa.core.modelo.TipoPedido
import com.enfa.sucursal.datos.PerfilSucursalRepository
import com.enfa.sucursal.ui.NuevoPedidoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class PerfilFalso(inicial: Sucursal?) : PerfilSucursalRepository {
    override val perfil = MutableStateFlow(inicial)
    override suspend fun guardar(sucursal: Sucursal) { perfil.value = sucursal }
}

private class PedidosFalsos : PedidosRepository {
    val creados = mutableListOf<Pair<NuevoPedido, Sucursal>>()
    override fun observarPendientes(): Flow<List<Pedido>> = emptyFlow()
    override fun observarDeSucursal(sucursalId: String): Flow<List<Pedido>> = emptyFlow()
    override fun observarDeRepartidor(repartidorId: String): Flow<List<Pedido>> = emptyFlow()
    override suspend fun crear(pedido: NuevoPedido, sucursal: Sucursal): String {
        creados += pedido to sucursal
        return "id-${creados.size}"
    }
    override suspend fun aceptar(pedidoId: String, repartidor: Repartidor) = ResultadoAceptar.Aceptado
    override suspend fun marcarEntregado(pedidoId: String) = Unit
    override suspend fun cancelar(pedidoId: String) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class NuevoPedidoViewModelTest {

    private val sucursal = Sucursal("Centro", "Av. Juárez 10", "4271234567")
    private val pedidos = PedidosFalsos()

    @Before fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun despues() = Dispatchers.resetMain()

    private fun crear(tipo: TipoPedido, perfil: Sucursal? = sucursal) = NuevoPedidoViewModel(
        SavedStateHandle(mapOf(NuevoPedidoViewModel.ARG_TIPO to tipo.name)),
        PerfilFalso(perfil),
        pedidos,
    )

    @Test
    fun `no envia un formulario incompleto`() {
        val vm = crear(TipoPedido.ENTREGA)
        vm.enviar()
        assertTrue(Campo.MONTO in vm.estado.value.errores)
        assertTrue(pedidos.creados.isEmpty())
    }

    @Test
    fun `envia un punto a punto completo con los datos de la sucursal`() {
        val vm = crear(TipoPedido.PUNTO_A_PUNTO)
        vm.editar(Campo.CLIENTE, "Luis")
        vm.editar(Campo.RECOLECCION, "Farmacia del centro")
        vm.editar(Campo.ENTREGA, "Calle 5 #20")
        vm.editar(Campo.DESCRIPCION, "Medicamento")
        vm.enviar()

        val (pedido, datos) = pedidos.creados.single()
        assertEquals("Luis", pedido.cliente)
        assertEquals(sucursal, datos)
        assertNotNull(vm.estado.value.enviado)
    }

    @Test
    fun `al editar un campo se borra su error`() {
        val vm = crear(TipoPedido.ENTREGA)
        vm.enviar()
        vm.editar(Campo.CLIENTE, "Ana")
        assertTrue(Campo.CLIENTE !in vm.estado.value.errores)
    }

    @Test
    fun `pide registrar la sucursal si no hay perfil`() {
        val vm = crear(TipoPedido.PUNTO_A_PUNTO, perfil = null)
        vm.editar(Campo.CLIENTE, "Luis")
        vm.editar(Campo.RECOLECCION, "A")
        vm.editar(Campo.ENTREGA, "B")
        vm.editar(Campo.DESCRIPCION, "C")
        vm.enviar()
        assertEquals("Primero registra los datos de tu sucursal", vm.estado.value.mensaje)
        assertTrue(pedidos.creados.isEmpty())
    }
}
