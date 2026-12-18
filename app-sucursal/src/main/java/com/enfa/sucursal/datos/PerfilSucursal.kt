package com.enfa.sucursal.datos

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.enfa.core.modelo.Sucursal
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Datos de la sucursal guardados en el teléfono (antes vivían en SharedPreferences). */
interface PerfilSucursalRepository {
    val perfil: Flow<Sucursal?>
    suspend fun guardar(sucursal: Sucursal)
}

private val Context.dataStore by preferencesDataStore(name = "perfil_sucursal")

@Singleton
class DataStorePerfilSucursal @Inject constructor(
    @ApplicationContext private val context: Context,
) : PerfilSucursalRepository {

    private val nombre = stringPreferencesKey("nombre")
    private val direccion = stringPreferencesKey("direccion")
    private val telefono = stringPreferencesKey("telefono")

    override val perfil: Flow<Sucursal?> = context.dataStore.data.map { prefs ->
        val n = prefs[nombre] ?: return@map null
        Sucursal(n, prefs[direccion].orEmpty(), prefs[telefono].orEmpty())
    }

    override suspend fun guardar(sucursal: Sucursal) {
        context.dataStore.edit {
            it[nombre] = sucursal.nombre
            it[direccion] = sucursal.direccion
            it[telefono] = sucursal.telefono
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloSucursal {
    @Binds abstract fun perfil(impl: DataStorePerfilSucursal): PerfilSucursalRepository
}
