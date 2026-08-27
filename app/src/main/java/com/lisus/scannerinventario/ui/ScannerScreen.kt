package com.lisus.scannerinventario.ui

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.lisus.scannerinventario.data.Lectura
import com.lisus.scannerinventario.scanner.BarcodeAnalyzer
import java.util.concurrent.Executors

@Composable
fun ScannerScreen(viewModel: ScannerViewModel) {
    val lecturas by viewModel.lecturas.collectAsState(initial = emptyList())
    val pendientes by viewModel.pendientes.collectAsState(initial = 0)
    val mensaje by viewModel.mensaje.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        CameraPreview(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),
            onLectura = viewModel::onCodigoLeido
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pendientes de enviar: $pendientes")
            Button(
                onClick = viewModel::sincronizar,
                enabled = pendientes > 0
            ) {
                Text("Sincronizar")
            }
        }

        mensaje?.let {
            Text(it, modifier = Modifier.padding(horizontal = 16.dp))
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(lecturas, key = { it.id }) { lectura ->
                LecturaItem(lectura)
            }
        }
    }
}

@Composable
private fun LecturaItem(lectura: Lectura) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(lectura.codigo)
            Text(
                "${lectura.formato} · ${if (lectura.sincronizada) "enviada" else "pendiente"}"
            )
        }
    }
}

@Composable
private fun CameraPreview(
    modifier: Modifier = Modifier,
    onLectura: (String, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Un executor dedicado mantiene la decodificación fuera del hilo principal.
    val executor = remember { Executors.newSingleThreadExecutor() }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val providerFuture = ProcessCameraProvider.getInstance(ctx)

                providerFuture.addListener({
                    val provider = providerFuture.get()

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val analysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(1280, 720))
                        // Descartar frames atrasados en lugar de encolarlos:
                        // en captura continua interesa el frame actual, no el
                        // de hace medio segundo.
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also {
                            it.setAnalyzer(executor, BarcodeAnalyzer(onLectura = onLectura))
                        }

                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }, androidx.core.content.ContextCompat.getMainExecutor(ctx))

                previewView
            }
        )
    }
}
