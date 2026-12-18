package com.enfa.repartidor.ui

import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.enfa.core.modelo.EstadoPedido

// Colores del logo de ENFA
val RojoEnfa = Color(0xFFC3352B)
val AmarilloEnfa = Color(0xFFEED22F)
val AzulPuntoAPunto = Color(0xFF0B4DA2)
val VerdeEntrega = Color(0xFF2E9E2E)

@Composable
fun TemaEnfa(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = RojoEnfa,
            onPrimary = Color.White,
            secondary = AmarilloEnfa,
            onSecondary = Color.Black,
        ),
        content = content,
    )
}

@Composable
fun ChipEstado(estado: EstadoPedido) {
    val color = when (estado) {
        EstadoPedido.PENDIENTE -> Color(0xFFB26A00)
        EstadoPedido.ACEPTADO -> AzulPuntoAPunto
        EstadoPedido.ENTREGADO -> VerdeEntrega
        EstadoPedido.CANCELADO -> Color.Gray
    }
    AssistChip(
        onClick = {},
        label = { Text(estado.titulo) },
        colors = AssistChipDefaults.assistChipColors(labelColor = color),
    )
}
