package com.example.practica14.ui

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.practica14.data.MarcadorDao
import com.example.practica14.data.MarcadorEntity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

// Coordenadas seleccionadas antes de confirmar un nuevo marcador.
private data class PuntoPendiente(val latitud: Double, val longitud: Double)

@Composable
fun MapaGoogleScreen(marcadorDao: MarcadorDao) {
    val context = LocalContext.current
    // Servicio de ubicación y observación de marcadores almacenados.
    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val marcadores by marcadorDao.observarTodos().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val cameraPositionState = rememberCameraPositionState()

    // Estado de permisos, ubicación y diálogos de la interfaz.
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var preciseLocation by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var initialCameraCentered by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Esperando permiso de ubicación.") }
    var pendingPoint by remember { mutableStateOf<PuntoPendiente?>(null) }
    var markerTitle by remember { mutableStateOf("") }
    var editingMarker by remember { mutableStateOf<MarcadorEntity?>(null) }
    var editingTitle by remember { mutableStateOf("") }

    // Centra el mapa de forma animada en las coordenadas indicadas.
    fun moveCamera(latitude: Double, longitude: Double, zoom: Float = 17f) {
        scope.launch {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), zoom)
            )
        }
    }

    // Gestiona los permisos de ubicación precisa y aproximada.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        preciseLocation = fine
        permissionGranted = fine || coarse
        status = when {
            fine -> "Permiso de ubicación precisa concedido."
            coarse -> "Permiso aproximado concedido. La precisión puede ser menor."
            else -> "Permiso denegado. Puedes habilitarlo en Ajustes."
        }
    }

    fun requestPermission() {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    LaunchedEffect(Unit) {
        if (!permissionGranted) requestPermission()
    }

    // Recibe actualizaciones de ubicación mientras la pantalla está activa.
    DisposableEffect(permissionGranted) {
        if (!permissionGranted) {
            onDispose { }
        } else {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                .setMinUpdateIntervalMillis(1500L)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val location = result.lastLocation ?: return
                    currentLocation = location
                    status = if (preciseLocation) "Ubicación GPS actualizada." else "Ubicación aproximada actualizada."
                    if (!initialCameraCentered) {
                        initialCameraCentered = true
                        moveCamera(location.latitude, location.longitude, 16f)
                    }
                }
            }

            try {
                fusedClient.lastLocation.addOnSuccessListener { location ->
                    if (location != null) {
                        currentLocation = location
                        status = "Última ubicación conocida recibida."
                        if (!initialCameraCentered) {
                            initialCameraCentered = true
                            moveCamera(location.latitude, location.longitude, 16f)
                        }
                    } else {
                        status = "Buscando ubicación actual..."
                    }
                }
                fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                    .addOnFailureListener { error ->
                        status = "No se pudo iniciar la localización: ${error.localizedMessage ?: "Error desconocido"}"
                    }
            } catch (_: SecurityException) {
                status = "No hay permiso de ubicación. Solicítalo para continuar."
            }

            // Detiene las actualizaciones al abandonar la pantalla.
            onDispose {
                fusedClient.removeLocationUpdates(callback)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Práctica 14 · GPS y Google Maps", style = MaterialTheme.typography.titleLarge)
        Text(status, style = MaterialTheme.typography.bodySmall)

        // Controles de permisos, ubicación y zoom.
        if (!permissionGranted) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Se necesita permiso de ubicación para mostrar tu posición en el mapa.")
                    Button(onClick = { requestPermission() }) { Text("Solicitar permisos") }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val location = currentLocation
                    if (location != null) {
                        moveCamera(location.latitude, location.longitude, 17f)
                        status = "Mostrando tu ubicación actual."
                    } else {
                        status = "Buscando tu ubicación. Intenta de nuevo en unos segundos."
                        try {
                            fusedClient.lastLocation.addOnSuccessListener { latest ->
                                if (latest != null) {
                                    currentLocation = latest
                                    moveCamera(latest.latitude, latest.longitude, 17f)
                                    status = "Mostrando tu ubicación actual."
                                } else {
                                    status = "Aún no hay una ubicación disponible."
                                }
                            }
                        } catch (_: SecurityException) {
                            status = "Permiso de ubicación no disponible."
                        }
                    }
                }) { Text("Mi ubicación") }

                OutlinedButton(onClick = {
                    scope.launch {
                        cameraPositionState.animate(CameraUpdateFactory.zoomIn())
                    }
                }) { Text("+") }

                OutlinedButton(onClick = {
                    scope.launch {
                        cameraPositionState.animate(CameraUpdateFactory.zoomOut())
                    }
                }) { Text("−") }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            // Una pulsación prolongada permite seleccionar una ubicación.
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = true,
                    mapToolbarEnabled = true
                ),
                onMapLongClick = { point ->
                    pendingPoint = PuntoPendiente(point.latitude, point.longitude)
                    markerTitle = ""
                }
            ) {
                // Representa la posición actual y las ubicaciones guardadas.
                currentLocation?.let { location ->
                    Marker(
                        state = MarkerState(position = LatLng(location.latitude, location.longitude)),
                        title = "Ubicación actual",
                        snippet = "Lat: ${location.latitude}, Lon: ${location.longitude}",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                    )
                }

                marcadores.forEach { saved ->
                    Marker(
                        state = MarkerState(position = LatLng(saved.latitud, saved.longitud)),
                        title = saved.titulo,
                        snippet = "Lat: ${saved.latitud}, Lon: ${saved.longitud}",
                        onClick = {
                            moveCamera(saved.latitud, saved.longitud, 17f)
                            status = "Mostrando: ${saved.titulo}"
                            true
                        }
                    )
                }
            }
        }

        currentLocation?.let {
            Text("Latitud: ${"%.6f".format(it.latitude)}    Longitud: ${"%.6f".format(it.longitude)}")
        } ?: Text("Latitud: --     Longitud: --")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Ubicaciones guardadas (${marcadores.size})", style = MaterialTheme.typography.titleMedium)
            Text("Mantén pulsado el mapa para agregar", style = MaterialTheme.typography.bodySmall)
        }

        // Lista de ubicaciones con opciones de consulta, edición y eliminación.
        if (marcadores.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(marcadores, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).clickable {
                                    moveCamera(item.latitud, item.longitud, 17f)
                                    status = "Mostrando: ${item.titulo}"
                                }.padding(vertical = 6.dp)
                            ) {
                                Text(item.titulo, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${"%.5f".format(item.latitud)}, ${"%.5f".format(item.longitud)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = {
                                editingMarker = item
                                editingTitle = item.titulo
                            }) { Text("Editar") }
                            TextButton(onClick = {
                                scope.launch {
                                    marcadorDao.eliminar(item)
                                    status = "Ubicación eliminada."
                                }
                            }) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
    }

    // Guarda las coordenadas seleccionadas con un nombre en Room.
    pendingPoint?.let { point ->
        AlertDialog(
            onDismissRequest = { pendingPoint = null },
            title = { Text("Nuevo marcador") },
            text = {
                Column {
                    Text("Latitud: ${point.latitud}")
                    Text("Longitud: ${point.longitud}")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = markerTitle,
                        onValueChange = { markerTitle = it },
                        label = { Text("Nombre del lugar") },
                        placeholder = { Text("Ej. Casa, trabajo, escuela") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        marcadorDao.insertar(
                            MarcadorEntity(
                                latitud = point.latitud,
                                longitud = point.longitud,
                                titulo = markerTitle.trim().ifBlank { "Lugar guardado" }
                            )
                        )
                        status = "Marcador guardado en el mapa."
                        pendingPoint = null
                    }
                }) { Text("Guardar marcador") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPoint = null }) { Text("Cancelar") }
            }
        )
    }

    // Actualiza el nombre de una ubicación sin modificar sus coordenadas.
    editingMarker?.let { selected ->
        AlertDialog(
            onDismissRequest = { editingMarker = null },
            title = { Text("Editar ubicación") },
            text = {
                OutlinedTextField(
                    value = editingTitle,
                    onValueChange = { editingTitle = it },
                    label = { Text("Nombre de la ubicación") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        marcadorDao.actualizar(
                            selected.copy(titulo = editingTitle.trim().ifBlank { selected.titulo })
                        )
                        status = "Nombre actualizado."
                        editingMarker = null
                    }
                }) { Text("Guardar cambios") }
            },
            dismissButton = {
                TextButton(onClick = { editingMarker = null }) { Text("Cancelar") }
            }
        )
    }
}
