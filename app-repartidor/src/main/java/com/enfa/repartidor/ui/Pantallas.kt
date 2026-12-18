package com.enfa.repartidor.ui

import androidx.compose.foundation.Image
import com.enfa.ui.RojoEnfa
import com.enfa.ui.AzulPuntoAPunto
import com.enfa.ui.VerdeEntrega
import com.enfa.ui.ChipEstado
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.enfa.core.modelo.EstadoPedido
import com.enfa.core.modelo.Formatos
import com.enfa.core.modelo.Mensajes
import com.enfa.core.modelo.Pedido
import com.enfa.core.modelo.Repartidor
import com.enfa.core.modelo.Telefono
import com.enfa.core.modelo.TipoPedido
import com.enfa.repartidor.Acciones
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(inicial: Repartidor?, guardar: (String, String) -> Boolean, cancelar: (() -> Unit)?) {
    var nombre by rememberSaveable { mutableStateOf(inicial?.nombre.orEmpty()) }
    var telefono by rememberSaveable { mutableStateOf(inicial?.telefono.orEmpty()) }
    var intentado by rememberSaveable { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("Tus datos") }) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(com.enfa.ui.R.drawable.enfa_logo),
                contentDescription = "ENFA",
                modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
            )
            Text("La sucursal verá tu nombre y podrá llamarte cuando aceptes un pedido.")
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                isError = intentado && nombre.isBlank(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it },
                label = { Text("Teléfono") },
                isError = intentado && !Telefono.esValido(telefono),
                supportingText = { Text("10 dígitos") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    intentado = true
                    if (guardar(nombre, telefono)) cancelar?.invoke()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Guardar") }
            if (cancelar != null) {
                OutlinedButton(onClick = cancelar, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrincipalScreen(
    estado: RepartidorUiState,
    eventos: Flow<EventoRepartidor>,
    aceptar: (Pedido) -> Unit,
    entregar: (Pedido) -> Unit,
    mensajeMostrado: () -> Unit,
    editarPerfil: () -> Unit,
    cerrarSesion: () -> Unit,
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var pestana by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        eventos.collect { evento ->
            when (evento) {
                // Con la app abierta basta un aviso en pantalla; con la app cerrada avisa Firebase Cloud Messaging.
                is EventoRepartidor.PedidosNuevos -> launch {
                    snackbar.showSnackbar(if (evento.cantidad == 1) "Llegó un pedido nuevo" else "Llegaron ${evento.cantidad} pedidos nuevos")
                }
                EventoRepartidor.IrAMisPedidos -> pestana = 1
            }
        }
    }
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("ENFA Repartidores", fontWeight = FontWeight.Bold)
                        estado.perfil?.let { Text(it.nombre, style = MaterialTheme.typography.bodySmall) }
                    }
                },
                actions = {
                    IconButton(onClick = editarPerfil) { Icon(Icons.Default.Edit, contentDescription = "Editar mis datos") }
                    IconButton(onClick = cerrarSesion) { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = pestana) {
                Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Disponibles (${estado.disponibles.size})") })
                Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Mis pedidos") })
            }
            when {
                estado.cargando -> Centro { CircularProgressIndicator() }
                estado.error != null -> Centro { Text(estado.error, color = MaterialTheme.colorScheme.error) }
                pestana == 0 -> ListaPedidos(
                    pedidos = estado.disponibles,
                    vacio = "No hay pedidos esperando. Te avisaremos cuando llegue uno.",
                ) { pedido ->
                    TarjetaPedido(pedido) {
                        Button(
                            onClick = { aceptar(pedido) },
                            enabled = estado.ocupadoId == null,
                            colors = ButtonDefaults.buttonColors(containerColor = VerdeEntrega),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (estado.ocupadoId == pedido.id) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("Aceptar pedido")
                            }
                        }
                    }
                }
                else -> ListaPedidos(
                    pedidos = estado.mios,
                    vacio = "Aquí verás los pedidos que aceptes.",
                ) { pedido ->
                    TarjetaPedido(pedido) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                Acciones.whatsApp(context, pedido.sucursal.telefono, Mensajes.aSucursal(pedido))
                            }) { Icon(Icons.Default.Chat, contentDescription = "WhatsApp a la sucursal") }
                            IconButton(onClick = { Acciones.llamar(context, pedido.sucursal.telefono) }) {
                                Icon(Icons.Default.Call, contentDescription = "Llamar a la sucursal")
                            }
                            IconButton(onClick = {
                                Acciones.ruta(context, pedido.direccionRecoleccion, pedido.direccionEntrega)
                            }) {
                                Icon(Icons.Default.Directions, contentDescription = "Cómo llegar")
                            }
                            if (pedido.estado == EstadoPedido.ACEPTADO) {
                                Button(
                                    onClick = { entregar(pedido) },
                                    enabled = estado.ocupadoId == null,
                                    modifier = Modifier.weight(1f),
                                ) { Text("Entregado") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Centro(contenido: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) { contenido() }
}

@Composable
private fun ListaPedidos(pedidos: List<Pedido>, vacio: String, tarjeta: @Composable (Pedido) -> Unit) {
    if (pedidos.isEmpty()) {
        Centro { Text(vacio, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(pedidos, key = { it.id }) { tarjeta(it) }
    }
}

@Composable
private fun TarjetaPedido(pedido: Pedido, acciones: @Composable () -> Unit) {
    val ahora = remember(pedido.id, pedido.estado) { System.currentTimeMillis() }
    val colorTipo = if (pedido.tipo == TipoPedido.ENTREGA) RojoEnfa else AzulPuntoAPunto
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pedido.tipo.titulo, color = colorTipo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${pedido.sucursal.nombre} · ${Formatos.hace(pedido.creadoEn, ahora)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (pedido.estado != EstadoPedido.PENDIENTE) ChipEstado(pedido.estado)
            }
            Text(pedido.descripcion, style = MaterialTheme.typography.bodyLarge)
            Dato("Recoger en", pedido.direccionRecoleccion)
            Dato("Entregar a", "${pedido.cliente} — ${pedido.direccionEntrega}")
            pedido.monto?.let { Dato("Cobrar", Formatos.moneda(it)) }
            acciones()
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Text("$etiqueta: $valor", style = MaterialTheme.typography.bodyMedium)
}
