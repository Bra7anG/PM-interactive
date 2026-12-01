package com.pminteractive.pmtours.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File

private const val REQUEST_LOCATION = 1001

/** Devuelve true si el operador ya concedio algun permiso de ubicacion. */
fun tienePermisoUbicacion(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Solicita permiso de ubicacion en primer plano (solo al entrar a la pantalla) y
 * entrega la ubicacion GPS en tiempo real del operador.
 */
@Composable
fun rememberUserLocation(): Location? {
    val context = LocalContext.current
    var ubicacion by remember { mutableStateOf<Location?>(null) }
    var permisoConcedido by remember { mutableStateOf(tienePermisoUbicacion(context)) }

    LaunchedEffect(Unit) {
        if (!tienePermisoUbicacion(context)) {
            context.findActivity()?.let { activity ->
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    REQUEST_LOCATION
                )
            }
            // Espera breve a que el operador responda al dialogo
            for (i in 0 until 20) {
                if (tienePermisoUbicacion(context)) break
                delay(500)
            }
            permisoConcedido = tienePermisoUbicacion(context)
        }
    }

    DisposableEffect(permisoConcedido) {
        if (!permisoConcedido) return@DisposableEffect onDispose { }

        val client = runCatching {
            LocationServices.getFusedLocationProviderClient(context)
        }.getOrNull() ?: return@DisposableEffect onDispose { }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
            .setMinUpdateIntervalMillis(2000L)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { ubicacion = it }
            }
        }

        @SuppressLint("MissingPermission")
        runCatching {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
            client.lastLocation.addOnSuccessListener { loc -> if (loc != null) ubicacion = loc }
        }

        onDispose { runCatching { client.removeLocationUpdates(callback) } }
    }

    return ubicacion
}

/**
 * Tarjeta compacta de minimapa con:
 * - marcador del punto objetivo
 * - circulo semitransparente de [radiusMeters] (geocerca)
 * - ubicacion en tiempo real del operador
 */
@Composable
fun GeofenceMiniMap(
    targetLat: Double,
    targetLon: Double,
    userLat: Double?,
    userLon: Double?,
    modifier: Modifier = Modifier,
    radiusMeters: Double = 150.0
) {
    var mapView by remember { mutableStateOf<MapView?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Configuration.getInstance().apply {
                userAgentValue = ctx.packageName
                osmdroidBasePath = File(ctx.cacheDir, "osmdroid")
                osmdroidTileCache = File(ctx.cacheDir, "osmdroid/tiles")
            }
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                controller.setZoom(16.5)
                controller.setCenter(GeoPoint(targetLat, targetLon))
                mapView = this
            }
        },
        update = { map ->
            map.overlays.clear()

            // Circulo de geocerca
            val circulo = Polygon(map).apply {
                points = Polygon.pointsAsCircle(GeoPoint(targetLat, targetLon), radiusMeters)
                fillColor = 0x2A00A3E0
                strokeColor = 0x9900A3E0.toInt()
                strokeWidth = 4f
            }
            map.overlays.add(circulo)

            // Marcador del punto objetivo
            val objetivo = Marker(map).apply {
                position = GeoPoint(targetLat, targetLon)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Objetivo"
            }
            map.overlays.add(objetivo)

            // Ubicacion actual del operador
            if (userLat != null && userLon != null) {
                val usuario = Marker(map).apply {
                    position = GeoPoint(userLat, userLon)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    title = "Tu ubicacion"
                }
                map.overlays.add(usuario)
                map.controller.setCenter(GeoPoint((targetLat + userLat) / 2, (targetLon + userLon) / 2))
            } else {
                map.controller.setCenter(GeoPoint(targetLat, targetLon))
            }
            map.invalidate()
        }
    )

    DisposableEffect(Unit) {
        mapView?.onResume()
        onDispose {
            mapView?.onPause()
            mapView?.onDetach()
        }
    }
}
