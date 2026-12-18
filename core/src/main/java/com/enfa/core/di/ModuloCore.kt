package com.enfa.core.di

import com.enfa.core.datos.FirebasePedidosRepository
import com.enfa.core.datos.FirebaseSesion
import com.enfa.core.datos.PedidosRepository
import com.enfa.core.datos.SesionRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloCoreEnlaces {
    @Binds abstract fun pedidos(impl: FirebasePedidosRepository): PedidosRepository
    @Binds abstract fun sesion(impl: FirebaseSesion): SesionRepository
}

@Module
@InstallIn(SingletonComponent::class)
object ModuloFirebase {
    @Provides
    @Singleton
    fun baseDeDatos(): FirebaseDatabase = FirebaseDatabase.getInstance().apply {
        // Los pedidos se ven y se pueden crear aunque se vaya la señal; se sincronizan al volver.
        setPersistenceEnabled(true)
    }

    @Provides
    @Singleton
    fun auth(): FirebaseAuth = FirebaseAuth.getInstance()
}
