package com.enfa.core

import com.enfa.core.datos.PedidoDto
import com.enfa.core.datos.ValidadorSesion
import com.enfa.core.datos.aDominio
import com.enfa.core.datos.aMapa
import com.enfa.core.modelo.Campo
import com.enfa.core.modelo.EstadoPedido
import com.enfa.core.modelo.Formatos
import com.enfa.core.modelo.Mapas
import com.enfa.core.modelo.NuevoPedido
import com.enfa.core.modelo.Sucursal
import com.enfa.core.modelo.Telefono
import com.enfa.core.modelo.TipoPedido
import com.enfa.core.modelo.ValidadorPedido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasTest {

    private val sucursal = Sucursal("Centro", "Av. Juárez 10", "427 123 4567")

    @Test
    fun `un envio completo es valido`() {
        val pedido = NuevoPedido(TipoPedido.ENTREGA, "Ana", "2 cajas", direccionEntrega = "Calle 5 #20", montoTexto = "$1,250.50")
        assertTrue(ValidadorPedido.validar(pedido).isEmpty())
    }

    @Test
    fun `punto a punto exige punto de recoleccion pero no monto`() {
        val errores = ValidadorPedido.validar(NuevoPedido(TipoPedido.PUNTO_A_PUNTO, "Luis", "Sobre", direccionEntrega = "Centro"))
        assertEquals(setOf(Campo.RECOLECCION), errores.keys)
    }

    @Test
    fun `detecta todos los campos vacios de un envio`() {
        val errores = ValidadorPedido.validar(NuevoPedido(TipoPedido.ENTREGA))
        assertEquals(setOf(Campo.CLIENTE, Campo.DESCRIPCION, Campo.ENTREGA, Campo.MONTO), errores.keys)
    }

    @Test
    fun `parsea montos con signo y comas`() {
        assertEquals(1250.5, ValidadorPedido.parsearMonto(" $1,250.50 ")!!, 0.001)
        assertNull(ValidadorPedido.parsearMonto("-5"))
        assertNull(ValidadorPedido.parsearMonto("abc"))
    }

    @Test
    fun `normaliza telefonos para whatsapp`() {
        assertTrue(Telefono.esValido("427 123 4567"))
        assertEquals("524271234567", Telefono.internacional("(427) 123-4567"))
        assertEquals("https://wa.me/524271234567?text=Hola%20mundo", Telefono.urlWhatsApp("4271234567", "Hola mundo"))
    }

    @Test
    fun `en un envio se recoge en la sucursal`() {
        val mapa = NuevoPedido(TipoPedido.ENTREGA, "Ana", "Caja", "ignorado", "Calle 5", "300").aMapa(sucursal, "uid-1")
        assertEquals("Av. Juárez 10", mapa["direccionRecoleccion"])
        assertEquals(300.0, mapa["monto"])
        assertEquals(EstadoPedido.PENDIENTE.name, mapa["estado"])
    }

    @Test
    fun `ignora registros con tipo desconocido`() {
        assertNull(PedidoDto(tipo = "OTRO", estado = "PENDIENTE").aDominio("x"))
    }

    @Test
    fun `arma la ruta de google maps`() {
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&origin=Av.%20Ju%C3%A1rez%2010&destination=Calle%205%20%2320&travelmode=driving",
            Mapas.urlRuta("Av. Juárez 10", "Calle 5 #20"),
        )
    }

    @Test
    fun `valida correo y contrasena`() {
        assertTrue(ValidadorSesion.correoValido(" ana@enfa.mx "))
        assertFalse(ValidadorSesion.correoValido("ana@enfa"))
        assertFalse(ValidadorSesion.contrasenaValida("12345"))
        assertTrue(ValidadorSesion.contrasenaValida("123456"))
    }

    @Test
    fun `formatea tiempo relativo`() {
        val ahora = 10_000_000L
        assertEquals("ahora", Formatos.hace(ahora - 20_000, ahora))
        assertEquals("hace 5 min", Formatos.hace(ahora - 5 * 60_000, ahora))
        assertEquals("hace 2 h", Formatos.hace(ahora - 2 * 3_600_000, ahora))
    }
}
