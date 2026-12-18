package com.enfa.core.modelo

enum class TipoPedido(val titulo: String) {
    /** "Quiero un envío": se recoge en la sucursal y se lleva al cliente; el repartidor cobra el monto. */
    ENTREGA("Envío a cliente"),
    /** "Del punto 1 al punto 2": se recoge en un lugar y se entrega en otro. */
    PUNTO_A_PUNTO("Punto a punto"),
}

enum class EstadoPedido(val titulo: String) {
    PENDIENTE("Esperando repartidor"),
    ACEPTADO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado"),
}

data class Sucursal(
    val nombre: String,
    val direccion: String,
    val telefono: String,
)

data class Repartidor(
    val nombre: String,
    val telefono: String,
)

data class Pedido(
    val id: String,
    val tipo: TipoPedido,
    val estado: EstadoPedido,
    val sucursalId: String,
    val sucursal: Sucursal,
    val cliente: String,
    val descripcion: String,
    val direccionRecoleccion: String,
    val direccionEntrega: String,
    val monto: Double?,
    val creadoEn: Long,
    val repartidorId: String? = null,
    val repartidor: Repartidor? = null,
    val aceptadoEn: Long? = null,
    val entregadoEn: Long? = null,
)

/** Lo que captura la sucursal en el formulario, antes de validarlo. */
data class NuevoPedido(
    val tipo: TipoPedido,
    val cliente: String = "",
    val descripcion: String = "",
    val direccionRecoleccion: String = "",
    val direccionEntrega: String = "",
    val montoTexto: String = "",
)

sealed interface ResultadoAceptar {
    data object Aceptado : ResultadoAceptar
    /** Otro repartidor lo tomó primero, o la sucursal lo canceló. */
    data object YaNoDisponible : ResultadoAceptar
    data class Error(val mensaje: String) : ResultadoAceptar
}
