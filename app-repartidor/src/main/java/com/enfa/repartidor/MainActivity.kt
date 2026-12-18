package com.enfa.repartidor

import android.Manifest
import com.enfa.ui.TemaEnfa
import android.app.Application
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enfa.repartidor.ui.PerfilScreen
import com.enfa.repartidor.ui.PrincipalScreen
import com.enfa.repartidor.ui.RepartidorViewModel
import com.enfa.ui.sesion.PuertaDeSesion
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RepartidorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notificador.crearCanal(this)
        // La Cloud Function avisa a este tema cada vez que una sucursal publica un pedido.
        FirebaseMessaging.getInstance().subscribeToTopic(Notificador.TEMA_PEDIDOS)
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaEnfa {
                PuertaDeSesion(nombreApp = "Repartidores") { cerrarSesion -> AppRepartidor(cerrarSesion) }
            }
        }
    }
}

@Composable
private fun AppRepartidor(cerrarSesion: () -> Unit, viewModel: RepartidorViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var editandoPerfil by rememberSaveable { mutableStateOf(false) }

    val pedirNotificaciones = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedirNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    when {
        !estado.perfilCargado -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        estado.perfil == null || editandoPerfil -> PerfilScreen(
            inicial = estado.perfil,
            guardar = viewModel::guardarPerfil,
            cancelar = if (estado.perfil != null) ({ editandoPerfil = false }) else null,
        )
        else -> PrincipalScreen(
            estado = estado,
            eventos = viewModel.eventos,
            aceptar = viewModel::aceptar,
            entregar = viewModel::marcarEntregado,
            mensajeMostrado = viewModel::mensajeMostrado,
            editarPerfil = { editandoPerfil = true },
            cerrarSesion = cerrarSesion,
        )
    }
}
