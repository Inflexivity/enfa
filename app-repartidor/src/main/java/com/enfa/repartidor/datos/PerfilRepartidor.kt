package com.enfa.repartidor.datos

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.enfa.core.modelo.Repartidor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface PerfilRepartidorRepository {
    val perfil: Flow<Repartidor?>
    suspend fun guardar(repartidor: Repartidor)
}

private val Context.dataStore by preferencesDataStore(name = "perfil_repartidor")

@Singleton
class DataStorePerfilRepartidor @Inject constructor(
    @ApplicationContext private val context: Context,
) : PerfilRepartidorRepository {

    private val nombre = stringPreferencesKey("nombre")
    private val telefono = stringPreferencesKey("telefono")

    override val perfil: Flow<Repartidor?> = context.dataStore.data.map { prefs ->
        prefs[nombre]?.let { Repartidor(it, prefs[telefono].orEmpty()) }
    }

    override suspend fun guardar(repartidor: Repartidor) {
        context.dataStore.edit {
            it[nombre] = repartidor.nombre
            it[telefono] = repartidor.telefono
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloRepartidor {
    @Binds abstract fun perfil(impl: DataStorePerfilRepartidor): PerfilRepartidorRepository
}
