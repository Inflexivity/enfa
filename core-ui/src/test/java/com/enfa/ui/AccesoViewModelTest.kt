package com.enfa.ui

import com.enfa.core.datos.ResultadoSesion
import com.enfa.core.datos.SesionRepository
import com.enfa.ui.sesion.AccesoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class SesionFalsa(var respuesta: ResultadoSesion = ResultadoSesion.Ok) : SesionRepository {
    val llamadas = mutableListOf<String>()
    override val usuario: Flow<String?> = flowOf(null)
    override suspend fun uid() = "u1"
    override suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoSesion {
        llamadas += "entrar:$correo"; return respuesta
    }
    override suspend fun registrarse(correo: String, contrasena: String): ResultadoSesion {
        llamadas += "registrar:$correo"; return respuesta
    }
    override suspend fun recuperarContrasena(correo: String): ResultadoSesion {
        llamadas += "recuperar:$correo"; return respuesta
    }
    override fun cerrarSesion() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class AccesoViewModelTest {

    @Before fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun despues() = Dispatchers.resetMain()

    @Test
    fun `no llama a Firebase con un correo invalido`() {
        val sesion = SesionFalsa()
        val vm = AccesoViewModel(sesion)
        vm.onCorreo("ana@")
        vm.onContrasena("123456")
        vm.continuar()
        assertNotNull(vm.estado.value.errorCorreo)
        assertTrue(sesion.llamadas.isEmpty())
    }

    @Test
    fun `en modo registro crea la cuenta`() {
        val sesion = SesionFalsa()
        val vm = AccesoViewModel(sesion)
        vm.cambiarModo()
        vm.onCorreo("ana@enfa.mx")
        vm.onContrasena("secreta1")
        vm.continuar()
        assertEquals(listOf("registrar:ana@enfa.mx"), sesion.llamadas)
    }

    @Test
    fun `muestra el error de Firebase`() {
        val vm = AccesoViewModel(SesionFalsa(ResultadoSesion.Error("Correo o contraseña incorrectos")))
        vm.onCorreo("ana@enfa.mx")
        vm.onContrasena("secreta1")
        vm.continuar()
        assertEquals("Correo o contraseña incorrectos", vm.estado.value.mensaje)
    }
}
