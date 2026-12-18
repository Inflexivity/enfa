package com.enfa.repartidor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.enfa.core.modelo.Mapas
import com.enfa.core.modelo.Telefono

object Notificador {
    /** Debe coincidir con `channelId` en functions/index.js. */
    const val CANAL = "pedidos_nuevos"
    const val TEMA_PEDIDOS = "pedidos"

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(CANAL, "Pedidos nuevos", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisa cuando una sucursal publica un pedido"
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }
}

/** Acciones que abren otras apps; si no hay una que las atienda, se avisa en vez de cerrar la app. */
object Acciones {
    fun whatsApp(context: Context, telefono: String, mensaje: String) =
        abrir(context, Intent(Intent.ACTION_VIEW, Uri.parse(Telefono.urlWhatsApp(telefono, mensaje))))

    fun llamar(context: Context, telefono: String) =
        abrir(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Telefono.digitos(telefono)}")))

    fun ruta(context: Context, origen: String, destino: String) =
        abrir(context, Intent(Intent.ACTION_VIEW, Uri.parse(Mapas.urlRuta(origen, destino))))

    private fun abrir(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "No hay una app para abrir esto", Toast.LENGTH_SHORT).show() }
    }
}
