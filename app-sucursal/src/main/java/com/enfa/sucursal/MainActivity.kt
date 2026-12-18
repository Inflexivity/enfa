package com.enfa.sucursal

import android.app.Application
import com.enfa.ui.TemaEnfa
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.enfa.sucursal.ui.InicioScreen
import com.enfa.sucursal.ui.NuevoPedidoScreen
import com.enfa.sucursal.ui.NuevoPedidoViewModel
import com.enfa.sucursal.ui.PerfilScreen
import com.enfa.ui.sesion.PuertaDeSesion
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.launch

@HiltAndroidApp
class SucursalApp : Application()

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TemaEnfa {
                PuertaDeSesion(nombreApp = "Sucursales") { cerrarSesion -> AppSucursal(cerrarSesion) }
            }
        }
    }
}

@Composable
private fun AppSucursal(cerrarSesion: () -> Unit) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        NavHost(navController = nav, startDestination = "inicio") {
            composable("inicio") {
                InicioScreen(
                    snackbar = snackbar,
                    irAPerfil = { nav.navigate("perfil") },
                    irANuevo = { tipo -> nav.navigate("nuevo/${tipo.name}") },
                    cerrarSesion = cerrarSesion,
                )
            }
            composable("perfil") { PerfilScreen(volver = { nav.popBackStack() }) }
            composable("nuevo/{${NuevoPedidoViewModel.ARG_TIPO}}") {
                NuevoPedidoScreen(
                    snackbar = snackbar,
                    alEnviar = { mensaje ->
                        nav.popBackStack()
                        alcance.launch { snackbar.showSnackbar(mensaje) }
                    },
                    volver = { nav.popBackStack() },
                )
            }
        }
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(8.dp),
        )
    }
}
