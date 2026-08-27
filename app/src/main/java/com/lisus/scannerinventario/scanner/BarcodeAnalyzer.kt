package com.lisus.scannerinventario.scanner

import android.annotation.SuppressLint
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * Analiza cada frame de CameraX y reporta los códigos decodificados.
 *
 * La cámara entrega frames a ~30 fps, así que un mismo código se decodifica
 * decenas de veces mientras está encuadrado. [ventanaDescarteMs] define cuánto
 * tiempo se ignora un código ya leído antes de aceptarlo de nuevo, que es lo
 * que evita duplicados sin bloquear la relectura intencional del operador.
 */
class BarcodeAnalyzer(
    private val ventanaDescarteMs: Long = 2_000L,
    private val onLectura: (codigo: String, formato: String) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_QR_CODE
            )
            .build()
    )

    private val ultimaLectura = mutableMapOf<String, Long>()

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val imagen = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )

        scanner.process(imagen)
            .addOnSuccessListener { codigos ->
                val ahora = System.currentTimeMillis()
                codigos.forEach { barcode ->
                    val valor = barcode.rawValue ?: return@forEach
                    if (esDuplicadoReciente(valor, ahora)) return@forEach

                    ultimaLectura[valor] = ahora
                    onLectura(valor, nombreFormato(barcode.format))
                }
                purgarExpirados(ahora)
            }
            .addOnCompleteListener {
                // Cerrar siempre: si el ImageProxy no se libera, CameraX deja de
                // entregar frames y la vista previa se congela.
                imageProxy.close()
            }
    }

    private fun esDuplicadoReciente(codigo: String, ahora: Long): Boolean {
        val previa = ultimaLectura[codigo] ?: return false
        return ahora - previa < ventanaDescarteMs
    }

    /** Evita que el mapa crezca sin límite en jornadas largas de captura. */
    private fun purgarExpirados(ahora: Long) {
        if (ultimaLectura.size < 200) return
        ultimaLectura.entries.removeAll { ahora - it.value > ventanaDescarteMs * 5 }
    }

    private fun nombreFormato(formato: Int): String = when (formato) {
        Barcode.FORMAT_EAN_13 -> "EAN_13"
        Barcode.FORMAT_EAN_8 -> "EAN_8"
        Barcode.FORMAT_CODE_128 -> "CODE_128"
        Barcode.FORMAT_CODE_39 -> "CODE_39"
        Barcode.FORMAT_UPC_A -> "UPC_A"
        Barcode.FORMAT_UPC_E -> "UPC_E"
        Barcode.FORMAT_QR_CODE -> "QR_CODE"
        else -> "DESCONOCIDO"
    }

    fun liberar() = scanner.close()
}
