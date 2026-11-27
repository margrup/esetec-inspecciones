package com.example.inspectrack.presentation

/**
 * "Primer ingreso sin conexión": la pantalla todavía no mostró datos, no hay conexión y la caché
 * no tiene nada. En ese caso "No tenés trabajos" sería engañoso (puede que sí tenga, pero nunca se
 * descargaron), así que se pide conexión. Una vez que se mostró algo (o se confirmó con conexión
 * que no hay nada) ya no aplica: lo que haya en la caché es lo último sincronizado.
 *
 * Se usa en Lista y Mapa del inspector, en el Panel del supervisor y en la Lista del dibujante.
 */
class PrimerIngresoSinConexion(private val mensaje: String) {

    private var yaSeMostraronDatos = false

    /**
     * Devuelve el error a mostrar si es el primer ingreso sin conexión, o null si hay que mostrar
     * los datos (o el vacío) normalmente.
     */
    fun evaluar(enLinea: Boolean, sinDatos: Boolean): UiState.Error? {
        if (!enLinea && sinDatos && !yaSeMostraronDatos) {
            return UiState.Error(mensaje = mensaje, tipo = ErrorTipo.PRIMER_INGRESO_SIN_CONEXION)
        }
        yaSeMostraronDatos = true
        return null
    }
}
