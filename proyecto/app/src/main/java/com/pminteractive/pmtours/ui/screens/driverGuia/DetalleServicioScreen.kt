/**
- OBJETIVO DEL SCRIPT:
- Pantalla de visualización detallada y gestión operativa de un servicio turístico para Driver o Guía.
 *
- RESUMEN:
- Renderiza la ficha técnica completa del servicio con lenguaje accesible,
- ilustración gráfica de la ruta en Canvas, apertura de navegación externa con botones
- anchos e íconos vectoriales, y validación estricta de Check-in para el mismo día del servicio
- incorporando indicador visual de bloqueo mediante vector nativo.
 *
- DETALLE:
- - Refleja la transición de asignación (statusPL "RQ" a "CF") mediante el botón de confirmación de recepción.
- - Traduce la nomenclatura técnica de pasajeros ('paxTexto') a español legible (adultos y niños).
- - Utiliza Vector Drawables nativos ('ic_location_pin', 'ic_map' e 'ic_lock') para la iconografía.
- - Restringe la activación del Check-in únicamente a la fecha en curso, mostrando tarjeta informativa con candado si es a futuro.
 */
package com.pminteractive.pmtours.ui.screens.driverGuia

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource // <-- IMPORT AÑADIDO
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pminteractive.pmtours.R
import com.pminteractive.pmtours.model.datosoperativos.Sede
import com.pminteractive.pmtours.model.servicio.EstadoServicio
import com.pminteractive.pmtours.repository.AppContainer
import com.pminteractive.pmtours.ui.components.GeofenceMiniMap
import com.pminteractive.pmtours.ui.components.rememberUserLocation
import com.pminteractive.pmtours.ui.theme.*
import com.pminteractive.pmtours.util.GeoUtils
import com.pminteractive.pmtours.viewmodel.ServicioViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DetalleServicioScreen(
    servicioId: String,
    usuarioId: String,
    onVolver: () -> Unit,
    viewModel: ServicioViewModel = viewModel()
) {
    LaunchedEffect(usuarioId) {
        viewModel.cargarServiciosDelUsuario(usuarioId)
    }

    val context = LocalContext.current
    val servicios by viewModel.servicios.collectAsState()
    val servicio = servicios.find { it.id == servicioId }

    Scaffold(
        containerColor = LinceBackground
    ) { innerPadding ->
        if (servicio == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(id = R.string.detalle_no_encontrado),
                    color = LinceTextSecondary,
                    modifier = Modifier.testTag("detalle_no_encontrado")
                )
            }
            return@Scaffold
        }

        // Formato numérico universal de fecha: DD-MM-YYYY
        val fechaChilena = remember(servicio.fecha) {
            try {
                val fechaParsed = LocalDate.parse(servicio.fecha)
                fechaParsed.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
            } catch (e: Exception) {
                servicio.fecha
            }
        }

        // Validación: Solo habilitar Check-in si el servicio corresponde al día de hoy
        val esHoy = remember(servicio.fecha) {
            try {
                LocalDate.now() == LocalDate.parse(servicio.fecha)
            } catch (e: Exception) {
                true
            }
        }

        // Usuarios/equipo. Seguro aunque AppContainer no este inicializado (tests de UI).
        val usuariosEquipo = remember {
            runCatching { AppContainer.authRepository.obtenerUsuarios() }.getOrDefault(emptyList())
        }
        // Sede del operador para contextualizar la geocodificacion
        val sedeOperador: Sede = remember(usuarioId, usuariosEquipo) {
            usuariosEquipo.find { it.id == usuarioId }?.sede ?: Sede.SANTIAGO
        }

        // Punto objetivo activo: pickup para Check-in, dropoff para Check-out
        val puntoObjetivo: String? = when (servicio.estado) {
            EstadoServicio.CONFIRMADO -> servicio.lugarPickup
            EstadoServicio.EN_RUTA -> servicio.lugarDropOff
            else -> null
        }

        // Ubicacion GPS real del operador (el permiso se solicita solo en esta pantalla)
        val ubicacionActual = rememberUserLocation()
        val userLat = ubicacionActual?.latitude
        val userLon = ubicacionActual?.longitude

        // Geocodificacion del objetivo con sede + pais (fallback si falla)
        var targetLatLng by remember(puntoObjetivo, sedeOperador) {
            mutableStateOf<Pair<Double, Double>?>(null)
        }
        LaunchedEffect(puntoObjetivo, sedeOperador) {
            targetLatLng = if (puntoObjetivo != null) {
                GeoUtils.geocodificar(context, puntoObjetivo, sedeOperador.nombreCiudad)
            } else {
                null
            }
        }

        // Distancia real al punto objetivo en metros
        val distanciaMetros: Float? =
            if (targetLatLng != null && userLat != null && userLon != null) {
                GeoUtils.distanciaMetros(
                    userLat, userLon,
                    targetLatLng!!.first, targetLatLng!!.second
                )
            } else {
                null
            }

        // Geocerca: se permite si no hay dato (fallback) o si esta dentro de 150 m
        val dentroDeGeocerca = distanciaMetros == null || distanciaMetros <= 150.0f

        // Equipo del servicio (conductor / guia) para saber con quien se comparte
        fun nombreDe(id: String?): String? = id?.let { uid ->
            usuariosEquipo.find { it.id == uid }?.nombreCompleto ?: uid
        }
        val nombreConductor = nombreDe(servicio.driverId)
        val nombreGuia = nombreDe(servicio.guiaId)

        // Traducción de pasajeros conectada a strings.xml
        val paxFullString = stringResource(id = R.string.detalle_pax_full, 0, 0, 0)
        val paxAdultosString = stringResource(id = R.string.detalle_pax_adultos, 0)
        val paxGeneralString = stringResource(id = R.string.detalle_pax_general, 0)

        val textoPasajeros = remember(servicio.cantidadPasajeros, servicio.paxTexto, paxFullString, paxAdultosString, paxGeneralString) {
            val partes = servicio.paxTexto.split("+")
            if (partes.size == 2) {
                val adultos = partes[0].toIntOrNull() ?: servicio.cantidadPasajeros
                val ninos = partes[1].toIntOrNull() ?: 0
                if (ninos > 0) {
                    paxFullString.replaceFirst("0", servicio.cantidadPasajeros.toString())
                        .replaceFirst("0", adultos.toString())
                        .replaceFirst("0", ninos.toString())
                } else {
                    paxAdultosString.replaceFirst("0", servicio.cantidadPasajeros.toString())
                }
            } else {
                paxGeneralString.replaceFirst("0", servicio.cantidadPasajeros.toString())
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Barra superior
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onVolver() }
            ) {
                Text(
                    text = "‹",
                    fontSize = 32.sp,
                    color = LinceTextPrimary,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = stringResource(id = R.string.detalle_titulo),
                    color = LinceTextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("detalle_titulo")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Curva gráfica de ruta (Canvas nativo)
            Surface(
                color = LinceRouteSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    val startPoint = Offset(16f, h * 0.75f)
                    val endPoint = Offset(w - 16f, h * 0.25f)
                    val control1 = Offset(w * 0.35f, 0f)
                    val control2 = Offset(w * 0.65f, h)

                    val path = Path().apply {
                        moveTo(startPoint.x, startPoint.y)
                        cubicTo(control1.x, control1.y, control2.x, control2.y, endPoint.x, endPoint.y)
                    }

                    drawPath(
                        path = path,
                        color = LinceRouteStart,
                        style = Stroke(
                            width = 6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )

                    drawCircle(color = LinceRouteStart, radius = 10f, center = startPoint)
                    drawCircle(color = LinceRouteEnd, radius = 10f, center = endPoint)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Ficha con datos operativos generales
            Surface(
                color = LinceSurface,
                shape = RoundedCornerShape(18.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(LinceSurfaceBorder)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FilaDetalle(etiqueta = stringResource(id = R.string.detalle_ficha_reserva), valor = servicio.numeroReserva)
                    FilaDetalle(etiqueta = stringResource(id = R.string.detalle_ficha_fecha), valor = fechaChilena, destacado = true)
                    FilaDetalle(
                        etiqueta = stringResource(id = R.string.detalle_ficha_hora),
                        valor = stringResource(id = R.string.detalle_ficha_hora_formato, servicio.horaInicio, servicio.horaFinEstimada)
                    )
                    FilaDetalle(etiqueta = stringResource(id = R.string.detalle_ficha_tipo), valor = servicio.tipo.descripcion) // 'descripcion' podría necesitar ser un ID de String a futuro si el enum cambia
                    FilaDetalle(etiqueta = stringResource(id = R.string.detalle_ficha_pax), valor = textoPasajeros, destacado = true)
                    FilaDetalle(etiqueta = stringResource(id = R.string.detalle_ficha_tarifa), valor = "$${servicio.tarifaAcordada.toInt()}")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Bloques de Ubicación con botones amplios e íconos vectoriales
            Text(
                text = stringResource(id = R.string.detalle_ruta_titulo),
                color = LinceTextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Tarjeta de Pickup
            Surface(
                color = LinceSurface,
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(LinceSurfaceBorder)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_location_pin),
                            contentDescription = null,
                            tint = LinceCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.detalle_ruta_pickup),
                            color = LinceCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = servicio.lugarPickup,
                        color = LinceTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { abrirMapaExterno(servicio.lugarPickup, context) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_map),
                            contentDescription = null,
                            tint = LinceCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.detalle_btn_mapa),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = LinceTextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tarjeta de Destino
            Surface(
                color = LinceSurface,
                shape = RoundedCornerShape(16.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(LinceSurfaceBorder)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_location_pin),
                            contentDescription = null,
                            tint = LinceRouteEnd,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.detalle_ruta_dropoff),
                            color = LinceRouteEnd,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = servicio.lugarDropOff,
                        color = LinceTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { abrirMapaExterno(servicio.lugarDropOff, context) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_map),
                            contentDescription = null,
                            tint = LinceRouteEnd,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.detalle_btn_mapa),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = LinceTextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 5. Observaciones
            Text(
                text = stringResource(id = R.string.detalle_obs_titulo),
                color = LinceTextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = LinceSurface,
                shape = RoundedCornerShape(14.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(LinceSurfaceBorder)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (servicio.notasAgencia.isNotBlank()) servicio.notasAgencia else stringResource(id = R.string.detalle_obs_vacia),
                    color = LinceTextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }

            // Equipo del servicio (con quien compartes el servicio)
            if (nombreConductor != null || nombreGuia != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(id = R.string.detalle_equipo_titulo),
                    color = LinceTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = LinceSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(LinceSurfaceBorder)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detalle_equipo")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val etiquetaTu = stringResource(id = R.string.detalle_equipo_tu)
                        if (nombreConductor != null) {
                            val esTu = servicio.driverId == usuarioId
                            Text(
                                text = stringResource(id = R.string.detalle_equipo_conductor, nombreConductor) +
                                        if (esTu) " · $etiquetaTu" else "",
                                color = if (esTu) LinceCyan else LinceTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (esTu) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                        if (nombreGuia != null) {
                            val esTu = servicio.guiaId == usuarioId
                            Text(
                                text = stringResource(id = R.string.detalle_equipo_guia, nombreGuia) +
                                        if (esTu) " · $etiquetaTu" else "",
                                color = if (esTu) LinceCyan else LinceTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (esTu) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                        val companero = when {
                            servicio.driverId == usuarioId -> nombreGuia
                            servicio.guiaId == usuarioId -> nombreConductor
                            else -> null
                        }
                        if (companero != null) {
                            Text(
                                text = stringResource(id = R.string.detalle_equipo_compartes, companero),
                                color = LinceCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Indicador de Check-in registrado
            if (servicio.checkIn != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = if (servicio.checkIn.aTiempo) LinceSuccessContainer else LinceErrorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detalle_checkin")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (servicio.checkIn.aTiempo) "✓" else "!",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (servicio.checkIn.aTiempo) LinceSuccessAccent else LinceError
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (servicio.checkIn.aTiempo) {
                                stringResource(id = R.string.detalle_checkin_ok)
                            } else {
                                stringResource(id = R.string.detalle_checkin_tarde)
                            },
                            color = if (servicio.checkIn.aTiempo) LinceSuccessAccent else LinceError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 5b. Mini-mapa con geocerca de 150 m (Check-in / Check-out)
            if (puntoObjetivo != null &&
                (servicio.estado == EstadoServicio.CONFIRMADO || servicio.estado == EstadoServicio.EN_RUTA)
            ) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(id = R.string.detalle_geocerca_titulo),
                    color = LinceTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = LinceSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(LinceSurfaceBorder)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detalle_geocerca")
                ) {
                    Column {
                        if (targetLatLng != null) {
                            GeofenceMiniMap(
                                targetLat = targetLatLng!!.first,
                                targetLon = targetLatLng!!.second,
                                userLat = userLat,
                                userLon = userLon,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp
                                        )
                                    )
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(id = R.string.detalle_geocerca_sin_destino),
                                    color = LinceTextSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        val textoDistancia: String
                        val colorDistancia: androidx.compose.ui.graphics.Color
                        when {
                            distanciaMetros != null && dentroDeGeocerca -> {
                                textoDistancia = stringResource(
                                    id = R.string.detalle_geocerca_dentro,
                                    distanciaMetros.toInt()
                                )
                                colorDistancia = LinceSuccessAccent
                            }
                            distanciaMetros != null -> {
                                textoDistancia = stringResource(
                                    id = R.string.detalle_geocerca_fuera,
                                    distanciaMetros.toInt()
                                )
                                colorDistancia = LincePending
                            }
                            targetLatLng == null -> {
                                textoDistancia = stringResource(id = R.string.detalle_geocerca_sin_destino)
                                colorDistancia = LinceTextSecondary
                            }
                            else -> {
                                textoDistancia = stringResource(id = R.string.detalle_geocerca_sin_gps)
                                colorDistancia = LinceTextSecondary
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(colorDistancia)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = textoDistancia,
                                color = colorDistancia,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("detalle_geocerca_texto")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 6. Botones operativos dinámicos
            when (servicio.estado) {
                EstadoServicio.ASIGNADO -> {
                    Button(
                        onClick = { viewModel.responderAsignacion(servicio.id, aceptar = true) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LinceCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_confirmar")
                    ) {
                        Text(stringResource(id = R.string.detalle_btn_confirmar_recepcion), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = { /* Contacto con coordinación */ },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(id = R.string.detalle_contacto_coordinacion),
                            color = LinceTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                EstadoServicio.CONFIRMADO -> {
                    if (esHoy) {
                        Button(
                            onClick = {
                                if (userLat != null && userLon != null) {
                                    viewModel.realizarCheckIn(servicio.id, userLat, userLon)
                                } else {
                                    viewModel.realizarCheckIn(servicio.id)
                                }
                            },
                            enabled = dentroDeGeocerca,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LinceCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_checkin")
                        ) {
                            Text(stringResource(id = R.string.detalle_btn_iniciar_checkin), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    } else {
                        // Tarjeta con vector de candado para fechas futuras
                        Surface(
                            color = LinceSurfaceBorder.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(LinceSurfaceBorder)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_lock),
                                    contentDescription = null,
                                    tint = LinceTextSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = stringResource(id = R.string.detalle_lock_checkin_titulo),
                                        color = LinceTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(id = R.string.detalle_lock_checkin_desc, fechaChilena),
                                        color = LinceTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                EstadoServicio.EN_RUTA -> {
                    Button(
                        onClick = {
                            if (userLat != null && userLon != null) {
                                viewModel.realizarCheckOut(servicio.id, userLat, userLon)
                            } else {
                                viewModel.realizarCheckOut(servicio.id)
                            }
                        },
                        enabled = dentroDeGeocerca,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LinceSuccessAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_checkout")
                    ) {
                        Text(stringResource(id = R.string.detalle_btn_finalizar_checkout), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                EstadoServicio.FINALIZADO -> {
                    Surface(
                        color = LinceFinishedSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(id = R.string.detalle_estado_finalizado),
                            color = LinceTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(14.dp)
                                .testTag("detalle_estado"),
                            fontSize = 14.sp
                        )
                    }
                }

                EstadoServicio.CANCELADO -> {
                    Surface(
                        color = LinceErrorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(id = R.string.detalle_estado_cancelado),
                            color = LinceError,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(14.dp)
                                .testTag("detalle_estado"),
                            fontSize = 13.sp
                        )
                    }
                }

                else -> Unit
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun FilaDetalle(
    etiqueta: String,
    valor: String,
    destacado: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = etiqueta,
            color = LinceTextSecondary,
            fontSize = 14.sp
        )
        Text(
            text = valor,
            color = LinceTextPrimary,
            fontSize = 14.sp,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(0.60f)
        )
    }
}

private fun abrirMapaExterno(direccion: String, context: Context) {
    if (direccion.isBlank()) return

    val direccionLimpia = direccion.substringBefore("(").trim()
    val consulta = Uri.encode("$direccionLimpia, Chile")
    val gmmIntentUri = Uri.parse("geo:0,0?q=$consulta")
    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    try {
        context.startActivity(mapIntent)
    } catch (e: ActivityNotFoundException) {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$consulta")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(webIntent)
    }
}