package com.lisus.scannerinventario.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.http.Body
import retrofit2.http.POST
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

interface LecturaApi {
    @POST("api/v1/lecturas")
    suspend fun enviarLote(@Body lote: LoteRequest): LoteResponse
}

sealed interface ResultadoSync {
    data class Exito(val confirmadas: Int, val rechazadas: Int) : ResultadoSync
    data object SinPendientes : ResultadoSync
    data class Error(val mensaje: String) : ResultadoSync
}

class LecturaRepository(
    private val dao: LecturaDao,
    private val api: LecturaApi,
    private val dispositivoId: String
) {

    val lecturas: Flow<List<Lectura>> = dao.observarTodas()
    val pendientes: Flow<Int> = dao.contarPendientes()

    suspend fun registrar(codigo: String, formato: String) = withContext(Dispatchers.IO) {
        dao.insertar(
            Lectura(
                codigo = codigo,
                formato = formato,
                capturadoEn = marcaDeTiempoIso()
            )
        )
    }

    /**
     * Envía las lecturas pendientes en un solo lote.
     *
     * Solo se marcan como sincronizadas las que el servidor confirma en
     * `aceptadas`. Las rechazadas se quedan pendientes a propósito: si se
     * marcaran igual, un error de validación en el backend se traduciría en
     * pérdida silenciosa de datos capturados en campo.
     */
    suspend fun sincronizar(): ResultadoSync = withContext(Dispatchers.IO) {
        val porEnviar = dao.pendientes()
        if (porEnviar.isEmpty()) return@withContext ResultadoSync.SinPendientes

        try {
            val respuesta = api.enviarLote(
                LoteRequest(
                    dispositivo_id = dispositivoId,
                    lecturas = porEnviar.map {
                        LecturaDto(it.codigo, it.formato, it.capturadoEn)
                    }
                )
            )

            if (respuesta.aceptadas.isNotEmpty()) {
                dao.marcarSincronizadas(respuesta.aceptadas)
            }

            ResultadoSync.Exito(
                confirmadas = respuesta.aceptadas.size,
                rechazadas = respuesta.rechazadas.size
            )
        } catch (e: Exception) {
            // Sin conexión o error del servidor: las lecturas siguen en local
            // y se reintentan en la siguiente sincronización.
            ResultadoSync.Error(e.message ?: "Fallo de red")
        }
    }

    private fun marcaDeTiempoIso(): String {
        val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        formato.timeZone = TimeZone.getTimeZone("UTC")
        return formato.format(Date())
    }
}
