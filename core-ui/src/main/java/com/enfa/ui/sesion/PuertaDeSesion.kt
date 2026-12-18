package com.enfa.ui.sesion

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enfa.ui.R

/**
 * Muestra el login hasta que hay sesión y luego el [contenido] de la app.
 * El contenido recibe una función para cerrar sesión.
 */
@Composable
fun PuertaDeSesion(
    nombreApp: String,
    viewModel: SesionViewModel = hiltViewModel(),
    contenido: @Composable (cerrarSesion: () -> Unit) -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when (estado) {
        EstadoSesion.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        EstadoSesion.SinSesion -> PantallaAcceso(nombreApp)
        is EstadoSesion.ConSesion -> contenido(viewModel::cerrarSesion)
    }
}

@Composable
fun PantallaAcceso(nombreApp: String, viewModel: AccesoViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val entrar = estado.modo == ModoAcceso.ENTRAR
    val errorCorreo = estado.errorCorreo
    val errorContrasena = estado.errorContrasena

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            snackbar.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.enfa_logo),
                contentDescription = "ENFA Entregas y Envíos",
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)),
            )
            Text(nombreApp, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(if (entrar) "Entra con tu cuenta" else "Crea tu cuenta", style = MaterialTheme.typography.bodyLarge)

            OutlinedTextField(
                value = estado.correo,
                onValueChange = viewModel::onCorreo,
                label = { Text("Correo") },
                isError = errorCorreo != null,
                supportingText = if (errorCorreo != null) {
                    { Text(errorCorreo) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.contrasena,
                onValueChange = viewModel::onContrasena,
                label = { Text("Contraseña") },
                isError = errorContrasena != null,
                supportingText = if (errorContrasena != null) {
                    { Text(errorContrasena) }
                } else {
                    null
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = viewModel::continuar,
                enabled = !estado.ocupado,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (estado.ocupado) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(if (entrar) "Entrar" else "Crear cuenta")
                }
            }
            TextButton(onClick = viewModel::cambiarModo, modifier = Modifier.fillMaxWidth()) {
                Text(if (entrar) "¿No tienes cuenta? Regístrate" else "¿Ya tienes cuenta? Entra")
            }
            if (entrar) {
                TextButton(onClick = viewModel::recuperarContrasena, modifier = Modifier.fillMaxWidth()) {
                    Text("Olvidé mi contraseña")
                }
            }
        }
    }
}
