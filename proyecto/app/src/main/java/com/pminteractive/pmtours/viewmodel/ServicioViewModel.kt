/**
- OBJETIVO DEL SCRIPT:
- Gestionar la lógica de negocio, trazabilidad operativa y liquidación mensual de servicios para el operador.
 *
- RESUMEN:
- Expone la lista de viajes asignados de forma dinámica según el usuario autenticado,
- filtra los servicios finalizados históricos para mantener limpia la agenda de trabajo,
- procesa los hitos de Check-in y Check-out con validación horaria, y calcula el resumen financiero del mes.
 */
package com.pminteractive.pmtours.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pminteractive.pmtours.model.servicio.EstadoServicio
import com.pminteractive.pmtours.model.servicio.RegistroHitoGps
import com.pminteractive.pmtours.model.servicio.Servicio
import com.pminteractive.pmtours.repository.AppContainer
import com.pminteractive.pmtours.repository.ServicioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class ResumenLiquidacion(
    val totalAcumulado: Double = 0.0,
    val serviciosCompletados: Int = 0,
    val serviciosCanceladosConPago: Int = 0,
    val nombreMes: String = ""
)

class ServicioViewModel(
    private val repository: ServicioRepository = AppContainer.servicioRepository,
    trabajadorIdInicial: String? = null,
    scope: CoroutineScope? = null
) : ViewModel() {

    private val coroutineScope: CoroutineScope = scope ?: viewModelScope

    // Lista COMPLETA de servicios del usuario (usada por el Calendario y Perfil)
    private val _servicios = MutableStateFlow<List<Servicio>>(emptyList())
    val servicios: StateFlow<List<Servicio>> = _servicios.asStateFlow()

    private val _fechaSeleccionada = MutableStateFlow(LocalDate.now())
    val fechaSeleccionada: StateFlow<LocalDate> = _fechaSeleccionada.asStateFlow()

    // Lista filtrada por la fecha seleccionada (usada exclusivamente por ServiciosScreen)
    val serviciosDelDia: StateFlow<List<Servicio>> = combine(_servicios, _fechaSeleccionada) { lista, fecha ->
        lista.filter { it.fecha == fecha.toString() }
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private var jobObservador: Job? = null
    private var trabajadorActual: String? = null

    init {
        trabajadorIdInicial?.let { cargarServiciosDelUsuario(it) }
    }

    fun seleccionarFecha(nuevaFecha: LocalDate) {
        _fechaSeleccionada.value = nuevaFecha
    }

    /**
    - Conecta la vista con el repositorio filtrando únicamente los viajes pertinentes a la agenda:
    - - Servicios activos/futuros: Siempre visibles (ASIGNADO, CONFIRMADO, EN_RUTA, CANCELADO).
    - - Servicios FINALIZADOS: Solo visibles si fueron ejecutados en el mes actual.
     */
    fun cargarServiciosDelUsuario(trabajadorId: String, forzarRecarga: Boolean = false) {
        if (trabajadorId.isBlank()) {
            limpiar()
            return
        }
        if (trabajadorId == trabajadorActual && !forzarRecarga) return

        trabajadorActual = trabajadorId
        jobObservador?.cancel()
        if (!forzarRecarga) {
            _servicios.value = emptyList()
        }

        jobObservador = coroutineScope.launch {
            repository.obtenerServiciosPorTrabajador(trabajadorId).collect { listaBruta ->
                val mesActual = YearMonth.now()

                val listaDepurada = listaBruta.filter { servicio ->
                    if (servicio.estado != EstadoServicio.FINALIZADO) {
                        true
                    } else {
                        try {
                            val fechaServicio = YearMonth.from(LocalDate.parse(servicio.fecha))
                            fechaServicio == mesActual
                        } catch (e: Exception) {
                            true
                        }
                    }
                }

                _servicios.value = listaDepurada
            }
        }
    }

    fun limpiar() {
        jobObservador?.cancel()
        jobObservador = null
        trabajadorActual = null
        _servicios.value = emptyList()
    }

    // Cálculo reactivo mensual para la pantalla de Perfil (utiliza la lista completa)
    val resumenMesActual: StateFlow<ResumenLiquidacion> = servicios.map { lista ->
        val mesActual = YearMonth.now()

        // CORRECCIÓN I18N: Adaptarse al idioma del sistema (Locale.getDefault())
        val nombreMesFormateado = mesActual.format(
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
        ).replaceFirstChar { it.uppercase() }

        var total = 0.0
        var completados = 0
        var canceladosPagados = 0

        lista.forEach { servicio ->
            try {
                val fechaServicio = YearMonth.from(LocalDate.parse(servicio.fecha))
                if (fechaServicio == mesActual) {
                    when (servicio.estado) {
                        EstadoServicio.FINALIZADO -> {
                            total += servicio.tarifaAcordada
                            completados++
                        }
                        EstadoServicio.CANCELADO -> {
                            // Política de resguardo: cancelaciones por no-show se abonan al operador
                            total += servicio.tarifaAcordada
                            canceladosPagados++
                        }
                        else -> Unit
                    }
                }
            } catch (e: Exception) {
                // Fechas con formato anómalo se descartan del cálculo
            }
        }

        ResumenLiquidacion(
            totalAcumulado = total,
            serviciosCompletados = completados,
            serviciosCanceladosConPago = canceladosPagados,
            nombreMes = nombreMesFormateado
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ResumenLiquidacion()
    )

    fun obtenerServicioPorId(id: String): Servicio? {
        // Buscar en la lista completa para asegurarse de encontrarlo incluso si no es de hoy
        return servicios.value.find { it.id == id }
    }

    fun responderAsignacion(servicioId: String, aceptar: Boolean) {
        coroutineScope.launch {
            repository.responderAsignacion(servicioId, aceptar)
        }
    }

    fun realizarCheckIn(
        servicioId: String,
        latitud: Double = -33.3934,
        longitud: Double = -70.7956
    ) {
        val servicio = obtenerServicioPorId(servicioId) ?: return

        val aTiempo = try {
            val ahora = LocalDateTime.now()
            val fechaPactada = LocalDate.parse(servicio.fecha)
            val horaPactada = LocalTime.parse(servicio.horaInicio)
            val momentoPactado = LocalDateTime.of(fechaPactada, horaPactada)

            val minutosRestantes = ChronoUnit.MINUTES.between(ahora, momentoPactado)
            minutosRestantes >= 15
        } catch (e: Exception) {
            true
        }

        val hito = RegistroHitoGps(
            timestamp = System.currentTimeMillis(),
            latitud = latitud,
            longitud = longitud,
            direccionReferencia = servicio.lugarPickup,
            aTiempo = aTiempo
        )

        coroutineScope.launch {
            repository.registrarCheckIn(servicioId, hito)
        }
    }

    fun realizarCheckOut(
        servicioId: String,
        latitud: Double = -33.4372,
        longitud: Double = -70.6506
    ) {
        val servicio = obtenerServicioPorId(servicioId) ?: return

        val hito = RegistroHitoGps(
            timestamp = System.currentTimeMillis(),
            latitud = latitud,
            longitud = longitud,
            direccionReferencia = servicio.lugarDropOff,
            aTiempo = true
        )

        coroutineScope.launch {
            repository.registrarCheckOut(servicioId, hito)
        }
    }
}