package com.enfa.repartidor

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.enfa.core.modelo.Mapas
import com.enfa.core.modelo.Telefono

object Notificador {
    private const val CANAL = "pedidos_nuevos"
    private const val ID = 1001

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(CANAL, "Pedidos nuevos", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisa cuando una sucursal publica un pedido"
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    @SuppressLint("MissingPermission")
    fun avisar(context: Context, cantidad: Int) {
        val permitido = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!permitido) return

        val abrir = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("ENFA")
            .setContentText(if (cantidad == 1) "Hay un pedido nuevo" else "Hay $cantidad pedidos nuevos")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID, notificacion)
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
