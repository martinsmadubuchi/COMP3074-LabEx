package ca.gbc.comp3074.madubuchi_ihechu.lab5

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ca.gbc.comp3074.madubuchi_ihechu.lab5.ui.theme.Lab5Theme
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Lab5Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    LocationComponent(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun LocationComponent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val fusedClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }
    val location = remember { mutableStateOf<Location?>(null) }
    val status = remember { mutableStateOf("Tap button to get location") }
    val locationCallback = remember { mutableStateOf<LocationCallback?>(null) }
    val cameraPositionState = rememberCameraPositionState()

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    // Gets one location reading from the GPS
    fun fetchLocation() {
        if (!hasPermission()) {
            status.value = "No permission"
            return
        }
        status.value = "Getting location..."
        val tokenSource = CancellationTokenSource()
        fusedClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            tokenSource.token
        ).addOnSuccessListener { loc: Location? ->
            if (loc == null) {
                status.value = "Location unavailable. Turn on GPS and try again."
                return@addOnSuccessListener
            }
            location.value = loc
            status.value = String.format(
                Locale.US, "Got location: %.5f, %.5f", loc.latitude, loc.longitude
            )
        }.addOnFailureListener { error ->
            status.value = "Error: ${error.localizedMessage ?: "Unknown error"}"
        }
    }

    // Keeps getting new GPS readings every 2 seconds
    fun startTracking() {
        if (!hasPermission()) {
            status.value = "No permission"
            return
        }
        if (locationCallback.value != null) return

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc ->
                    location.value = loc
                    status.value = String.format(
                        Locale.US, "Tracking: %.5f, %.5f", loc.latitude, loc.longitude
                    )
                }
            }
        }
        locationCallback.value = callback
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        status.value = "Tracking started..."
    }

    fun stopTracking() {
        locationCallback.value?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback.value = null
        status.value = "Tracking stopped"
    }

    // Stop GPS updates when the screen closes
    DisposableEffect(Unit) {
        onDispose {
            locationCallback.value?.let { fusedClient.removeLocationUpdates(it) }
        }
    }

    // Move the map to the new location
    LaunchedEffect(location.value) {
        location.value?.let {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15f)
            )
        }
    }

    // Asks the user for location permission at runtime
    var afterPermission: () -> Unit = {}
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.any { it.value }) {
            afterPermission()
        } else {
            status.value = "Permission denied"
        }
    }

    fun withPermission(action: () -> Unit) {
        if (hasPermission()) {
            action()
        } else {
            afterPermission = action
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Button(
            onClick = { withPermission { fetchLocation() } },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Get Location")
        }
        Button(
            onClick = { withPermission { startTracking() } },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Start Tracking")
        }
        Button(
            onClick = { stopTracking() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Stop Tracking")
        }

        // Shows the latitude and longitude (required by the assignment)
        Text(
            text = status.value,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            location.value?.let {
                Marker(
                    state = MarkerState(position = LatLng(it.latitude, it.longitude)),
                    title = "You are here"
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    Lab5Theme {
        LocationComponent()
    }
}