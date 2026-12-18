package com.enfa.core.datos

import com.enfa.core.modelo.EstadoPedido
import com.enfa.core.modelo.NuevoPedido
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.Repartidor
import com.enfa.core.modelo.ResultadoAceptar
import com.enfa.core.modelo.Sucursal
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Query
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

interface SesionRepository {
    /** Identificador del dispositivo en Firebase (sesión anónima). */
    suspend fun uid(): String
}

interface PedidosRepository {
    fun observarPendientes(): Flow<List<Pedido>>
    fun observarDeSucursal(sucursalId: String): Flow<List<Pedido>>
    fun observarDeRepartidor(repartidorId: String): Flow<List<Pedido>>
    suspend fun crear(pedido: NuevoPedido, sucursal: Sucursal): String
    suspend fun aceptar(pedidoId: String, repartidor: Repartidor): ResultadoAceptar
    suspend fun marcarEntregado(pedidoId: String)
    suspend fun cancelar(pedidoId: String)
}

@Singleton
class FirebaseSesion @Inject constructor(
    private val auth: FirebaseAuth,
) : SesionRepository {
    private val candado = Mutex()

    override suspend fun uid(): String = candado.withLock {
        auth.currentUser?.uid
            ?: auth.signInAnonymously().await().user?.uid
            ?: error("No se pudo iniciar sesión en Firebase")
    }
}

@Singleton
class FirebasePedidosRepository @Inject constructor(
    private val db: FirebaseDatabase,
    private val sesion: SesionRepository,
) : PedidosRepository {

    private val pedidos get() = db.getReference(NODO)

    override fun observarPendientes(): Flow<List<Pedido>> =
        escuchar(pedidos.orderByChild("estado").equalTo(EstadoPedido.PENDIENTE.name))
            .map { lista -> lista.sortedBy { it.creadoEn } } // el más antiguo primero

    override fun observarDeSucursal(sucursalId: String): Flow<List<Pedido>> =
        escuchar(pedidos.orderByChild("sucursalId").equalTo(sucursalId))
            .map { lista -> lista.sortedByDescending { it.creadoEn } }

    override fun observarDeRepartidor(repartidorId: String): Flow<List<Pedido>> =
        escuchar(pedidos.orderByChild("repartidorId").equalTo(repartidorId))
            .map { lista -> lista.sortedByDescending { it.aceptadoEn ?: it.creadoEn } }

    override suspend fun crear(pedido: NuevoPedido, sucursal: Sucursal): String {
        val nodo = pedidos.push()
        val valores = pedido.aMapa(sucursal, sesion.uid()) + ("creadoEn" to ServerValue.TIMESTAMP)
        nodo.setValue(valores).await()
        return nodo.key ?: error("Firebase no generó un id")
    }

    /**
     * Usa una transacción: si dos repartidores tocan "Aceptar" al mismo tiempo,
     * solo uno gana y el otro recibe [ResultadoAceptar.YaNoDisponible].
     * (La versión original borraba el pedido y no evitaba este choque.)
     */
    override suspend fun aceptar(pedidoId: String, repartidor: Repartidor): ResultadoAceptar {
        val uid = sesion.uid()
        return suspendCancellableCoroutine { continuacion ->
            pedidos.child(pedidoId).runTransaction(object : Transaction.Handler {
                override fun doTransaction(actual: MutableData): Transaction.Result {
                    val estado = actual.child("estado").getValue(String::class.java)
                        // Con caché vacía el primer intento llega en null; Firebase repite con el dato real.
                        ?: return Transaction.success(actual)
                    if (estado != EstadoPedido.PENDIENTE.name) return Transaction.abort()
                    actual.child("estado").value = EstadoPedido.ACEPTADO.name
                    actual.child("repartidorId").value = uid
                    actual.child("repartidorNombre").value = repartidor.nombre.trim()
                    actual.child("repartidorTelefono").value = repartidor.telefono.trim()
                    actual.child("aceptadoEn").value = System.currentTimeMillis()
                    return Transaction.success(actual)
                }

                override fun onComplete(error: DatabaseError?, confirmado: Boolean, dato: DataSnapshot?) {
                    val resultado = when {
                        error != null -> ResultadoAceptar.Error(error.message)
                        !confirmado -> ResultadoAceptar.YaNoDisponible
                        dato?.child("repartidorId")?.getValue(String::class.java) != uid -> ResultadoAceptar.YaNoDisponible
                        else -> ResultadoAceptar.Aceptado
                    }
                    if (continuacion.isActive) continuacion.resume(resultado)
                }
            })
        }
    }

    override suspend fun marcarEntregado(pedidoId: String) {
        pedidos.child(pedidoId).updateChildren(
            mapOf("estado" to EstadoPedido.ENTREGADO.name, "entregadoEn" to ServerValue.TIMESTAMP),
        ).await()
    }

    override suspend fun cancelar(pedidoId: String) {
        pedidos.child(pedidoId).updateChildren(mapOf("estado" to EstadoPedido.CANCELADO.name)).await()
    }

    private fun escuchar(consulta: Query): Flow<List<Pedido>> = callbackFlow {
        val oyente = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lista = snapshot.children.mapNotNull { hijo ->
                    val id = hijo.key ?: return@mapNotNull null
                    hijo.getValue(PedidoDto::class.java)?.aDominio(id)
                }
                trySend(lista)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        consulta.addValueEventListener(oyente)
        awaitClose { consulta.removeEventListener(oyente) }
    }

    companion object {
        const val NODO = "pedidos"
    }
}
