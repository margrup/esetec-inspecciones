package com.example.inspectrack.data.auth

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.inspectrack.domain.model.Rol
import com.example.inspectrack.domain.model.Usuario
import com.example.inspectrack.domain.model.Zona
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.dataStoreSesion: DataStore<Preferences> by preferencesDataStore(name = "sesion")

/**
 * Copia del perfil del usuario logueado (uid, nombre, rol y zona) en DataStore.
 * Permite arrancar la app en modo avión: no depende de que Firestore tenga el perfil en su caché.
 */
class PerfilGuardado(context: Context) {

    private val dataStore = context.applicationContext.dataStoreSesion

    suspend fun leer(): Usuario? {
        val prefs = dataStore.data
            .catch { e ->
                if (e is IOException) {
                    Log.w(TAG, "No se pudo leer el perfil guardado", e)
                    emit(emptyPreferences())
                } else {
                    throw e
                }
            }
            .first()

        val id = prefs[UID] ?: return null
        val nombre = prefs[NOMBRE] ?: return null
        val rol = prefs[ROL]?.let { valor -> Rol.entries.find { it.name == valor } } ?: return null
        val zona = prefs[ZONA]?.let { valor -> Zona.entries.find { it.name == valor } } ?: return null
        return Usuario(id = id, nombre = nombre, rol = rol, zona = zona)
    }

    suspend fun guardar(usuario: Usuario) {
        dataStore.edit { prefs ->
            prefs[UID] = usuario.id
            prefs[NOMBRE] = usuario.nombre
            prefs[ROL] = usuario.rol.name
            prefs[ZONA] = usuario.zona.name
        }
    }

    suspend fun borrar() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        const val TAG = "InspecTrackAuth"
        val UID = stringPreferencesKey("uid")
        val NOMBRE = stringPreferencesKey("nombre")
        val ROL = stringPreferencesKey("rol")
        val ZONA = stringPreferencesKey("zona")
    }
}
