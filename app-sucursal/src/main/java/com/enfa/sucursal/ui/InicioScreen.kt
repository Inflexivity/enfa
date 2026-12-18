package com.enfa.sucursal.ui

import androidx.compose.foundation.Image
import com.enfa.ui.ChipEstado
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enfa.core.modelo.EstadoPedido
import com.enfa.core.modelo.Formatos
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.TipoPedido
import com.enfa.sucursal.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    snackbar: SnackbarHostState,
    irAPerfil: () -> Unit,
    irANuevo: (TipoPedido) -> Unit,
    cerrarSesion: () -> Unit,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var porCancelar by remember { mutableStateOf<Pedido?>(null) }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("ENFA", fontWeight = FontWeight.Bold)
                        estado.perfil?.let { Text(it.nombre, style = MaterialTheme.typography.bodySmall) }
                    }
                },
                actions = {
                    IconButton(onClick = irAPerfil) { Icon(Icons.Default.Edit, contentDescription = "Datos de la sucursal") }
                    IconButton(onClick = cerrarSesion) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Image(
                    painter = painterResource(com.enfa.ui.R.drawable.enfa_logo),
                    contentDescription = "ENFA Entregas y Envíos",
                    modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
                )
            }

            if (!estado.cargando && estado.perfil == null) {
                item { AvisoRegistro(irAPerfil) }
            }

            item {
                val habilitado = estado.perfil != null
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotonTipo(R.drawable.enfa_quiero_un_envio, "Quiero un envío", habilitado, Modifier.weight(1f)) {
                        irANuevo(TipoPedido.ENTREGA)
                    }
                    BotonTipo(R.drawable.enfa_punto_a_punto, "Del punto 1 al punto 2", habilitado, Modifier.weight(1f)) {
                        irANuevo(TipoPedido.PUNTO_A_PUNTO)
                    }
                }
            }

            item { Text("Mis solicitudes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }

            when {
                estado.cargando -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                estado.error != null -> item { Text(estado.error!!, color = MaterialTheme.colorScheme.error) }
                estado.pedidos.isEmpty() -> item {
                    Text("Todavía no has enviado solicitudes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> items(estado.pedidos, key = { it.id }) { pedido ->
                    TarjetaSolicitud(pedido, onCancelar = { porCancelar = pedido })
                }
            }
        }
    }

    porCancelar?.let { pedido ->
        AlertDialog(
            onDismissRequest = { porCancelar = null },
            title = { Text("¿Cancelar la solicitud?") },
            text = { Text("Los repartidores dejarán de verla.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cancelar(pedido)
                    porCancelar = null
                }) { Text("Cancelar solicitud") }
            },
            dismissButton = { TextButton(onClick = { porCancelar = null }) { Text("Volver") } },
        )
    }
}

@Composable
private fun BotonTipo(imagen: Int, descripcion: String, habilitado: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Image(
        painter = painterResource(imagen),
        contentDescription = descripcion,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .alpha(if (habilitado) 1f else 0.4f)
            .clickable(enabled = habilitado, onClick = onClick),
    )
}

@Composable
private fun AvisoRegistro(irAPerfil: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Registra tu sucursal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Los repartidores usan estos datos para saber dónde recoger y a quién avisar.")
            Button(onClick = irAPerfil) { Text("Registrar") }
        }
    }
}

@Composable
private fun TarjetaSolicitud(pedido: Pedido, onCancelar: () -> Unit) {
    val ahora = remember(pedido.id) { System.currentTimeMillis() }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pedido.cliente, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${pedido.tipo.titulo} · ${Formatos.hace(pedido.creadoEn, ahora)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ChipEstado(pedido.estado)
            }
            Text(pedido.descripcion, style = MaterialTheme.typography.bodyMedium)
            Text("Entregar en: ${pedido.direccionEntrega}", style = MaterialTheme.typography.bodySmall)
            pedido.monto?.let { Text("Cobrar: ${Formatos.moneda(it)}", style = MaterialTheme.typography.bodySmall) }
            pedido.repartidor?.let { Text("Repartidor: ${it.nombre}", style = MaterialTheme.typography.bodySmall) }
            if (pedido.estado == EstadoPedido.PENDIENTE) {
                OutlinedButton(onClick = onCancelar, modifier = Modifier.padding(top = 4.dp)) { Text("Cancelar") }
            }
        }
    }
}
