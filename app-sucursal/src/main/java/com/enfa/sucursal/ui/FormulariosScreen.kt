package com.enfa.sucursal.ui

import androidx.compose.foundation.layout.Arrangement
import com.enfa.ui.RojoEnfa
import com.enfa.ui.AzulPuntoAPunto
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enfa.core.modelo.Campo
import com.enfa.core.modelo.TipoPedido
import com.enfa.core.modelo.ValidadorPedido

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantallaFormulario(
    titulo: String,
    colorBarra: Color,
    volver: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    IconButton(onClick = volver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorBarra,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { contenido() }
    }
}

@Composable
private fun CampoTexto(
    valor: String,
    onValor: (String) -> Unit,
    etiqueta: String,
    error: String?,
    lineas: Int = 1,
    teclado: KeyboardType = KeyboardType.Text,
    mayusculas: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    ayuda: String? = null,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = if (error != null || ayuda != null) {
            { Text(error ?: ayuda.orEmpty()) }
        } else {
            null
        },
        singleLine = lineas == 1,
        minLines = lineas,
        keyboardOptions = KeyboardOptions(capitalization = mayusculas, keyboardType = teclado),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BotonPrincipal(texto: String, ocupado: Boolean, color: Color, onClick: () -> Unit) {
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = onClick,
        enabled = !ocupado,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        if (ocupado) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp) else Text(texto)
    }
}

@Composable
fun PerfilScreen(volver: () -> Unit, viewModel: PerfilViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.guardado) { if (estado.guardado) volver() }

    PantallaFormulario("Datos de la sucursal", RojoEnfa, volver) {
        Text(
            "Se guardan en este teléfono y se mandan con cada solicitud.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CampoTexto(estado.nombre, viewModel::onNombre, "Nombre de la sucursal", if (estado.errorNombre) "Escribe el nombre" else null,
            mayusculas = KeyboardCapitalization.Words)
        CampoTexto(estado.direccion, viewModel::onDireccion, "Dirección", if (estado.errorDireccion) "Escribe la dirección" else null, lineas = 2)
        CampoTexto(estado.telefono, viewModel::onTelefono, "Teléfono (WhatsApp)", if (estado.errorTelefono) "Debe tener 10 dígitos" else null,
            teclado = KeyboardType.Phone, ayuda = "Los repartidores te escribirán a este número")
        BotonPrincipal("Guardar", ocupado = false, color = RojoEnfa, onClick = viewModel::guardar)
    }
}

@Composable
fun NuevoPedidoScreen(
    snackbar: SnackbarHostState,
    alEnviar: (String) -> Unit,
    volver: () -> Unit,
    viewModel: NuevoPedidoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val f = estado.formulario
    val esEnvio = f.tipo == TipoPedido.ENTREGA

    LaunchedEffect(estado.enviado) { estado.enviado?.let(alEnviar) }
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    val color = if (esEnvio) RojoEnfa else AzulPuntoAPunto
    PantallaFormulario(if (esEnvio) "Quiero un envío" else "Del punto 1 al punto 2", color, volver) {
        val e = estado.errores
        CampoTexto(f.cliente, { viewModel.editar(Campo.CLIENTE, it) },
            if (esEnvio) "Nombre del cliente" else "Nombre de quien recibe", e[Campo.CLIENTE],
            mayusculas = KeyboardCapitalization.Words)
        if (!esEnvio) {
            CampoTexto(f.direccionRecoleccion, { viewModel.editar(Campo.RECOLECCION, it) }, "Punto de recolección", e[Campo.RECOLECCION], lineas = 2)
        }
        CampoTexto(f.direccionEntrega, { viewModel.editar(Campo.ENTREGA, it) },
            if (esEnvio) "Dirección del cliente" else "Punto de entrega", e[Campo.ENTREGA], lineas = 2)
        CampoTexto(f.descripcion, { viewModel.editar(Campo.DESCRIPCION, it) }, "Descripción del pedido", e[Campo.DESCRIPCION],
            lineas = 3, ayuda = "${f.descripcion.length}/${ValidadorPedido.MAX_DESCRIPCION}")
        if (esEnvio) {
            CampoTexto(f.montoTexto, { viewModel.editar(Campo.MONTO, it) }, "Monto a cobrar", e[Campo.MONTO],
                teclado = KeyboardType.Decimal, ayuda = "Lo que el repartidor cobra al cliente")
        }
        BotonPrincipal("Enviar solicitud", estado.enviando, color, viewModel::enviar)
    }
}
