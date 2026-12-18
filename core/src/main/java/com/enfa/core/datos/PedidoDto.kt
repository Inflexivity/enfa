package com.enfa.core.datos

import com.enfa.core.modelo.EstadoPedido
import com.enfa.core.modelo.NuevoPedido
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.Repartidor
import com.enfa.core.modelo.Sucursal
import com.enfa.core.modelo.TipoPedido
import com.enfa.core.modelo.ValidadorPedido

/**
 * Forma plana en que se guarda un pedido en Realtime Database (nodo /pedidos/{id}).
 * Firebase necesita un constructor vacío y propiedades mutables, por eso existe separada del modelo.
 */
data class PedidoDto(
    var tipo: String = "",
    var estado: String = "",
    var sucursalId: String = "",
    var sucursalNombre: String = "",
    var sucursalDireccion: String = "",
    var sucursalTelefono: String = "",
    var cliente: String = "",
    var descripcion: String = "",
    var direccionRecoleccion: String = "",
    var direccionEntrega: String = "",
    var monto: Double? = null,
    var creadoEn: Long = 0,
    var repartidorId: String? = null,
    var repartidorNombre: String? = null,
    var repartidorTelefono: String? = null,
    var aceptadoEn: Long? = null,
    var entregadoEn: Long? = null,
)

/** Devuelve null si el registro está incompleto o tiene valores que no conocemos. */
fun PedidoDto.aDominio(id: String): Pedido? {
    val tipo = TipoPedido.entries.firstOrNull { it.name == tipo } ?: return null
    val estado = EstadoPedido.entries.firstOrNull { it.name == estado } ?: return null
    return Pedido(
        id = id,
        tipo = tipo,
        estado = estado,
        sucursalId = sucursalId,
        sucursal = Sucursal(sucursalNombre, sucursalDireccion, sucursalTelefono),
        cliente = cliente,
        descripcion = descripcion,
        direccionRecoleccion = direccionRecoleccion,
        direccionEntrega = direccionEntrega,
        monto = monto,
        creadoEn = creadoEn,
        repartidorId = repartidorId,
        repartidor = repartidorNombre?.let { Repartidor(it, repartidorTelefono.orEmpty()) },
        aceptadoEn = aceptadoEn,
        entregadoEn = entregadoEn,
    )
}

/** Campos de un pedido nuevo; `creadoEn` lo pone el servidor. */
fun NuevoPedido.aMapa(sucursal: Sucursal, sucursalId: String): Map<String, Any?> = mapOf(
    "tipo" to tipo.name,
    "estado" to EstadoPedido.PENDIENTE.name,
    "sucursalId" to sucursalId,
    "sucursalNombre" to sucursal.nombre.trim(),
    "sucursalDireccion" to sucursal.direccion.trim(),
    "sucursalTelefono" to sucursal.telefono.trim(),
    "cliente" to cliente.trim(),
    "descripcion" to descripcion.trim(),
    // En un envío a cliente se recoge en la propia sucursal.
    "direccionRecoleccion" to if (tipo == TipoPedido.ENTREGA) sucursal.direccion.trim() else direccionRecoleccion.trim(),
    "direccionEntrega" to direccionEntrega.trim(),
    "monto" to if (tipo == TipoPedido.ENTREGA) ValidadorPedido.parsearMonto(montoTexto) else null,
)
