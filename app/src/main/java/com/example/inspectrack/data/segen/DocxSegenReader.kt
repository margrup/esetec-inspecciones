package com.example.inspectrack.data.segen

import android.util.Log
import com.example.inspectrack.domain.model.EstadoTrabajo
import com.example.inspectrack.domain.model.SegenLeido
import com.example.inspectrack.domain.segen.SegenReader
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.zip.ZipInputStream

/**
 * Lector real de documentos de inspección Word (.docx) del sistema SEGEN.
 *
 * Un archivo .docx es un paquete ZIP que contiene el documento principal en "word/document.xml".
 * Esta clase descomprime y parsea "word/document.xml" buscando las tablas y párrafos con las
 * claves estándar de SEGEN (PIT, Dirección, Servicio, Cliente, etc.) sin requerir librerías pesadas.
 */
class DocxSegenReader : SegenReader {

    override suspend fun leer(archivo: ByteArray): SegenLeido {
        if (archivo.isEmpty()) {
            throw IllegalArgumentException("El archivo está vacío")
        }

        val mapaCampos = mutableMapOf<String, String>()

        try {
            val zipStream = ZipInputStream(ByteArrayInputStream(archivo))
            var entry = zipStream.nextEntry
            var documentXmlEncontrado = false

            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    documentXmlEncontrado = true
                    parsearDocumentXml(zipStream, mapaCampos)
                    break
                }
                entry = zipStream.nextEntry
            }
            zipStream.close()

            if (!documentXmlEncontrado) {
                throw IllegalArgumentException("El archivo no es un documento .docx válido")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al descomprimir o parsear el archivo .docx SEGEN", e)
            throw IllegalArgumentException("No se pudo leer la estructura del documento .docx: ${e.message}", e)
        }

        return construirSegenLeido(mapaCampos)
    }

    private fun parsearDocumentXml(inputStream: java.io.InputStream, mapaOut: MutableMap<String, String>) {
        // XmlPullParserFactory existe en Android y, con kxml2 en los tests, también en la JVM.
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, "UTF-8")

        var eventType = parser.eventType
        val textosCeldaActuales = mutableListOf<String>()
        val celdasFilaActual = mutableListOf<String>()
        val textoParrafoActual = StringBuilder()
        var enParrafo = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "tr", "w:tr" -> {
                            celdasFilaActual.clear()
                        }
                        "tc", "w:tc" -> {
                            textosCeldaActuales.clear()
                        }
                        "p", "w:p" -> {
                            enParrafo = true
                            textoParrafoActual.setLength(0)
                        }
                        "t", "w:t" -> {
                            val texto = parser.nextText()
                            if (texto.isNotBlank()) {
                                if (enParrafo) textoParrafoActual.append(texto)
                                textosCeldaActuales.add(texto)
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "tc", "w:tc" -> {
                            val textoCelda = textosCeldaActuales.joinToString(" ").trim()
                            celdasFilaActual.add(textoCelda)
                        }
                        "tr", "w:tr" -> {
                            if (celdasFilaActual.size >= 2) {
                                val clave = celdasFilaActual[0].trim()
                                val valor = celdasFilaActual.subList(1, celdasFilaActual.size).joinToString(" ").trim()
                                if (clave.isNotBlank() && valor.isNotBlank()) {
                                    normalizarYAgregarClaveValor(clave, valor, mapaOut)
                                }
                            }
                        }
                        "p", "w:p" -> {
                            enParrafo = false
                            val parrafoTexto = textoParrafoActual.toString().trim()
                            if (parrafoTexto.contains(":")) {
                                val partes = parrafoTexto.split(":", limit = 2)
                                if (partes.size == 2) {
                                    normalizarYAgregarClaveValor(partes[0], partes[1], mapaOut)
                                }
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun normalizarTexto(texto: String): String {
        return java.text.Normalizer.normalize(texto.lowercase(), java.text.Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace(":", "")
            .replace("°", "")
            .replace("º", "")
            .trim()
    }

    private fun normalizarYAgregarClaveValor(claveRaw: String, valorRaw: String, mapaOut: MutableMap<String, String>) {
        val claveLimpia = normalizarTexto(claveRaw)
        val valorLimpio = valorRaw.trim()
        if (valorLimpio.isBlank()) return

        when {
            claveLimpia.contains("pit origen") || claveLimpia.contains("solicitud anterior") -> mapaOut["pitOrigen"] = valorLimpio
            claveLimpia.contains("pit") || claveLimpia.contains("solicitud") -> mapaOut["nroPit"] = valorLimpio
            claveLimpia.contains("servicio") -> mapaOut["servicio"] = valorLimpio
            claveLimpia.contains("tipo") || claveLimpia.contains("pedido") -> mapaOut["tipoPedido"] = valorLimpio
            claveLimpia.contains("entre calles") || claveLimpia.contains("entre calle") -> mapaOut["entreCalles"] = valorLimpio
            claveLimpia.contains("direccion") || claveLimpia.contains("domicilio") || claveLimpia.contains("calle") -> mapaOut["direccion"] = valorLimpio
            claveLimpia.contains("partido") || claveLimpia.contains("localidad") -> mapaOut["partido"] = valorLimpio

            // Regla específica para N° de cliente (evitando confundir con la letra 'n' dentro de la palabra 'cliente')
            claveLimpia.contains("nro cliente") || claveLimpia.contains("n° cliente") ||
                claveLimpia.contains("nº cliente") || claveLimpia.contains("numero cliente") ||
                claveLimpia.contains("n de cliente") || claveLimpia.contains("no cliente") ||
                claveLimpia.contains("nro. cliente") || claveLimpia.contains("n° de cliente") ||
                claveLimpia.contains("nº de cliente") || claveLimpia.contains("numero de cliente") -> mapaOut["nroCliente"] = valorLimpio

            claveLimpia.contains("cliente") || claveLimpia.contains("razon social") -> mapaOut["cliente"] = valorLimpio

            claveLimpia.contains("telefono") || claveLimpia.contains("contacto") || claveLimpia.contains("celular") || claveLimpia.contains("tel") -> mapaOut["telefono"] = valorLimpio
            claveLimpia.contains("representante") || claveLimpia.contains("tecnico") -> mapaOut["representanteTecnico"] = valorLimpio
        }
    }

    private fun construirSegenLeido(mapa: Map<String, String>): SegenLeido {
        val camposNoLeidos = mutableSetOf<String>()

        fun obtenerOAgregarFaltante(clave: String): String? {
            val valor = mapa[clave]
            if (valor.isNullOrBlank()) {
                camposNoLeidos.add(clave)
                return null
            }
            return valor
        }

        val nroPit = obtenerOAgregarFaltante("nroPit")
        val servicio = obtenerOAgregarFaltante("servicio")
        val tipoPedido = obtenerOAgregarFaltante("tipoPedido")
        val direccion = obtenerOAgregarFaltante("direccion")
        val entreCalles = mapa["entreCalles"]
        val partido = obtenerOAgregarFaltante("partido")
        val cliente = obtenerOAgregarFaltante("cliente")
        val nroCliente = obtenerOAgregarFaltante("nroCliente")
        val representanteTecnico = mapa["representanteTecnico"]

        val telefonoStr = mapa["telefono"]
        val telefonos = if (!telefonoStr.isNullOrBlank()) {
            listOf(telefonoStr)
        } else {
            camposNoLeidos.add("telefonos")
            null
        }

        val pitOrigen = mapa["pitOrigen"]

        val id = if (nroPit != null) "segen_$nroPit" else "segen_${System.currentTimeMillis()}"

        return SegenLeido(
            id = id,
            nroPit = nroPit,
            pitOrigen = pitOrigen,
            servicio = servicio,
            tipoPedido = tipoPedido,
            direccion = direccion,
            entreCalles = entreCalles,
            partido = partido,
            cliente = cliente,
            nroCliente = nroCliente,
            telefonos = telefonos,
            representanteTecnico = representanteTecnico,
            vencimiento = Instant.now().plus(3, ChronoUnit.DAYS),
            estado = EstadoTrabajo.PENDIENTE,
            inspectorId = null,
            latitud = null, // Las coordenadas las agrega ImportarSegenUseCase geocodificando la dirección.
            longitud = null,
            camposNoLeidos = camposNoLeidos
        )
    }

    private companion object {
        const val TAG = "InspecTrackDocxReader"
    }
}
