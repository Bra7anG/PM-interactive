package com.pminteractive.pmtours.util

import android.content.Context
import android.location.Geocoder
import android.location.Location
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Utilidades de geolocalizacion sin APIs de pago:
 * - distancia geodesica en linea recta (Location.distanceBetween)
 * - geocodificacion de texto a coordenadas (Geocoder nativo) con contexto de ciudad/pais
 */
object GeoUtils {

    /** Distancia en metros entre dos puntos (linea recta, calculo en dispositivo). */
    fun distanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val resultados = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, resultados)
        return resultados[0]
    }

    /**
     * Convierte una direccion a coordenadas, agregando siempre ciudad y pais para
     * evitar resultados erroneos en otras ciudades. Devuelve null si falla (sin red
     * o direccion no resoluble).
     */
    suspend fun geocodificar(
        context: Context,
        direccion: String,
        ciudad: String
    ): Pair<Double, Double>? {
        if (direccion.isBlank()) return null
        val consulta = "${direccion.trim()}, ${ciudad.trim()}, Chile"
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale("es", "CL"))
                @Suppress("DEPRECATION")
                val resultados = geocoder.getFromLocationName(consulta, 1)
                resultados?.firstOrNull()?.let { it.latitude to it.longitude }
            } catch (e: Exception) {
                null
            }
        }
    }
}
