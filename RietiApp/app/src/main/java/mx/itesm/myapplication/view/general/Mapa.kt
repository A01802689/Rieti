package mx.itesm.myapplication.view.general

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.rememberCameraState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.ClickResult
import org.maplibre.spatialk.geojson.Position
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Mapa interactivo de MapLibre con esquinas redondeadas y altura fija de 250 dp
 *
 * Cuando el composable se renderiza en el modo de inspección de Android Studio
 * ([LocalInspectionMode], por ejemplo en `@Preview`), no se carga el mapa real: se muestra
 * en su lugar un recuadro con el texto "Mapa Interactivo (Vista Previa)". Esto evita los
 * problemas de renderizado que tiene [MaplibreMap] en las vistas previas
 *
 * Cada vez que cambian las coordenadas, la cámara se acerca al punto con una animación de 1 s
 *
 * @param latitud Latitud del punto elegido, o `null` si no hay
 * @param longitud Longitud del punto elegido, o `null` si no hay
 * @param onUbicacionSeleccionada Se llama con latitud y longitud del punto que el usuario toca en el mapa
 * @param modifier Modificador opcional de diseño
 */
@Composable
fun MapaInteractivo(
    latitud: Double?,
    longitud: Double?,
    onUbicacionSeleccionada: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapModifier = modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(12.dp))

    if (LocalInspectionMode.current) {
        // Marcador de posición para la vista previa de Android Studio
        Box(
            modifier = mapModifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Mapa Interactivo (Vista Previa)") }
    } else {
        // posición inicial centrada en Atizapán de Zaragoza
        val camara = rememberCameraState(
            firstPosition = CameraPosition(
                target = Position(latitude = 19.5598, longitude = -99.2152),
                zoom = 12.5
            )
        )
        LaunchedEffect(latitud, longitud) {
            if (latitud != null && longitud != null) {
                camara.animateTo(
                    finalPosition = camara.position.copy(
                        target = Position(latitude = latitud, longitude = longitud), zoom = 16.0
                    ),
                    duration = 1.seconds
                )
            }
        }
        val scope = rememberCoroutineScope()
        val descripcionMapa = "Mapa para marcar el lugar. Toca un punto del mapa para elegirlo."
        Box(modifier = mapModifier.semantics { contentDescription = descripcionMapa }) {
            MaplibreMap(
                modifier = Modifier.matchParentSize(),
                baseStyle = BaseStyle.Uri("https://tiles.openfreemap.org/styles/liberty"),
                cameraState = camara,
                onMapClick = { posicion, _ ->
                    onUbicacionSeleccionada(posicion.latitude, posicion.longitude)
                    ClickResult.Consume
                },
                onMapLoadFailed = { motivo -> Log.e("Mapa", "Fallo al cargar el mapa: $motivo") },
                onMapLoadFinished = { Log.d("Mapa", "Mapa cargado") }
            )
            // Botones para acercar y alejar sin tener que pellizcar la pantalla
            Column(
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalIconButton(onClick = {
                    scope.launch {
                        camara.animateTo(
                            finalPosition = camara.position.copy(zoom = (camara.position.zoom + 1.0).coerceAtMost(20.0)),
                            duration = 300.milliseconds
                        )
                    }
                }) { Icon(Icons.Filled.Add, contentDescription = "Acercar el mapa") }
                FilledTonalIconButton(onClick = {
                    scope.launch {
                        camara.animateTo(
                            finalPosition = camara.position.copy(zoom = (camara.position.zoom - 1.0).coerceAtLeast(2.0)),
                            duration = 300.milliseconds
                        )
                    }
                }) { Icon(Icons.Filled.Remove, contentDescription = "Alejar el mapa") }
            }
        }
    }
}