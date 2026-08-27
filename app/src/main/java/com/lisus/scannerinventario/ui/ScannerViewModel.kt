package com.lisus.scannerinventario.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lisus.scannerinventario.data.Lectura
import com.lisus.scannerinventario.data.LecturaRepository
import com.lisus.scannerinventario.data.ResultadoSync
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ScannerViewModel(
    private val repository: LecturaRepository
) : ViewModel() {

    val lecturas: Flow<List<Lectura>> = repository.lecturas
    val pendientes: Flow<Int> = repository.pendientes

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    fun onCodigoLeido(codigo: String, formato: String) {
        viewModelScope.launch {
            repository.registrar(codigo, formato)
        }
    }

    fun sincronizar() {
        viewModelScope.launch {
            _mensaje.value = when (val r = repository.sincronizar()) {
                is ResultadoSync.Exito ->
                    "Enviadas ${r.confirmadas}" +
                        if (r.rechazadas > 0) " · ${r.rechazadas} rechazadas" else ""
                ResultadoSync.SinPendientes -> "No hay lecturas pendientes"
                is ResultadoSync.Error -> "Sin sincronizar: ${r.mensaje}"
            }
        }
    }
}
