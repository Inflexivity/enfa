package com.enfa.core.modelo

import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

enum class Campo { CLIENTE, DESCRIPCION, RECOLECCION, ENTREGA, MONTO }

object ValidadorPedido {
    const val MAX_DESCRIPCION = 300

    /** Devuelve un mensaje por cada campo con error; vacío si todo está bien. */
    fun validar(pedido: NuevoPedido): Map<Campo, String> = buildMap {
        if (pedido.cliente.isBlank()) put(Campo.CLIENTE, "Escribe el nombre")
        when {
            pedido.descripcion.isBlank() -> put(Campo.DESCRIPCION, "Describe el pedido")
            pedido.descripcion.length > MAX_DESCRIPCION -> put(Campo.DESCRIPCION, "Máximo $MAX_DESCRIPCION caracteres")
        }
        if (pedido.tipo == TipoPedido.PUNTO_A_PUNTO && pedido.direccionRecoleccion.isBlank()) {
            put(Campo.RECOLECCION, "Escribe dónde se recoge")
        }
        if (pedido.direccionEntrega.isBlank()) put(Campo.ENTREGA, "Escribe dónde se entrega")
        if (pedido.tipo == TipoPedido.ENTREGA && parsearMonto(pedido.montoTexto) == null) {
            put(Campo.MONTO, "Escribe un monto válido, por ejemplo 250 o 1,250.50")
        }
    }

    /** Acepta "250", "$250", "1,250.50". Rechaza negativos y cifras absurdas. */
    fun parsearMonto(texto: String): Double? =
        texto.trim().removePrefix("$").replace(",", "").trim()
            .toDoubleOrNull()
            ?.takeIf { it >= 0 && it < 1_000_000 }
}

object Telefono {
    fun digitos(texto: String): String = texto.filter(Char::isDigit)

    /** 10 dígitos (México) o 12 empezando con 52. */
    fun esValido(texto: String): Boolean {
        val d = digitos(texto)
        return d.length == 10 || (d.length == 12 && d.startsWith("52"))
    }

    fun internacional(texto: String): String {
        val d = digitos(texto)
        return if (d.length == 10) "52$d" else d
    }

    fun urlWhatsApp(texto: String, mensaje: String): String =
        "https://wa.me/${internacional(texto)}?text=" +
            URLEncoder.encode(mensaje, "UTF-8").replace("+", "%20")
}

object Mapas {
    /**
     * Abre Google Maps con la ruta de recolección a entrega. Usa la URL pública de Maps,
     * así que no necesita llave de API y funciona aunque el teléfono no tenga la app (abre el navegador).
     */
    fun urlRuta(origen: String, destino: String): String =
        "https://www.google.com/maps/dir/?api=1" +
            "&origin=" + codificar(origen) +
            "&destination=" + codificar(destino) +
            "&travelmode=driving"

    private fun codificar(texto: String) = URLEncoder.encode(texto.trim(), "UTF-8").replace("+", "%20")
}

object Formatos {
    private val moneda: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "MX"))

    fun moneda(valor: Double): String = moneda.format(valor)

    /** "hace 3 min", "hace 2 h"… para las listas de pedidos. */
    fun hace(desdeMillis: Long, ahoraMillis: Long): String {
        val minutos = ((ahoraMillis - desdeMillis) / 60_000).coerceAtLeast(0)
        return when {
            minutos < 1 -> "ahora"
            minutos < 60 -> "hace $minutos min"
            minutos < 24 * 60 -> "hace ${minutos / 60} h"
            else -> "hace ${minutos / (24 * 60)} d"
        }
    }
}

object Mensajes {
    fun aSucursal(pedido: Pedido): String = buildString {
        append("Hola, soy ${pedido.repartidor?.nombre ?: "el repartidor"} de ENFA. ")
        append("Tomé su pedido para ${pedido.cliente}")
        append(" (${pedido.tipo.titulo.lowercase()}). ")
        append("Voy en camino a ${pedido.direccionRecoleccion}.")
    }
}
