package mx.itesm.myapplication.view.ayuda

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import mx.itesm.myapplication.view.Pantalla
import mx.itesm.myapplication.view.general.PasoReporte

/** Datos de una línea telefónica de ayuda que se muestra en la pantalla de ayuda */
private data class LineaAyuda(val nombre: String, val descripcion: String, val numero: String)

/** Pregunta frecuente con su respuesta */
private data class PreguntaFrecuente(val pregunta: String, val respuesta: String)

/**
 * Líneas de ayuda que se muestran además del 911
 *
 * Todo número que se agregue aquí debe verificarse antes de publicar la app. Falta agregar la
 * Procuraduría de Protección de Niñas, Niños y Adolescentes (DIF) del estado o del municipio
 */
private val lineasAyuda = listOf(
    LineaAyuda(
        nombre = "Denuncia anónima",
        descripcion = "Para denunciar sin dar tu nombre. Atiende todos los días, a toda hora.",
        numero = "089"
    )
)

/** Preguntas frecuentes de la pantalla de ayuda */
private val preguntasFrecuentes = listOf(
    PreguntaFrecuente(
        pregunta = "¿Mi reporte anónimo es realmente anónimo?",
        respuesta = "El reporte anónimo no se vincula con tu cuenta y no genera folio. Aun así, la ubicación " +
                "que marques y la foto que adjuntes pueden dar pistas sobre quién reporta; por eso conviene " +
                "adjuntar solo fotos del lugar, sin personas."
    ),
    PreguntaFrecuente(
        pregunta = "¿Por qué no veo mi reporte anónimo en Mis reportes?",
        respuesta = "Porque los reportes anónimos no se ligan a tu cuenta. En Mis reportes solo aparecen " +
                "los reportes con seguimiento."
    ),
    PreguntaFrecuente(
        pregunta = "¿Puedo adjuntar una foto?",
        respuesta = "Sí, es opcional. Adjunta solo fotos del lugar (la calle, la fachada, el negocio); nunca " +
                "de niñas, niños ni adolescentes, ni de otras personas."
    ),
    PreguntaFrecuente(
        pregunta = "¿Por qué debo elegir el municipio de una lista?",
        respuesta = "Para que el reporte se asigne al municipio correcto. La lista se descarga del servidor; " +
                "si no carga, pulsa Reintentar."
    ),
    PreguntaFrecuente(
        pregunta = "¿Qué hago si falla el envío?",
        respuesta = "Revisa tu conexión y pulsa de nuevo Enviar reporte; lo que capturaste se conserva mientras " +
                "no salgas del reporte. Si la foto no se pudo subir, el reporte queda registrado sin ella."
    ),
    PreguntaFrecuente(
        pregunta = "¿Dónde veo el estatus de mi reporte?",
        respuesta = "En la pantalla principal, en Mis reportes, junto al folio de cada reporte con seguimiento."
    )
)

/**
 * Abre el marcador del teléfono con el [numero] ya escrito
 *
 * No llama directamente ni requiere permisos: la persona decide si pulsa el botón de llamar. Si el
 * dispositivo no tiene una app de teléfono, muestra un aviso
 *
 * @param context Contexto desde el que se abre el marcador
 * @param numero Número a marcar
 */
fun marcarNumero(context: Context, numero: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", numero, null)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "Este dispositivo no puede hacer llamadas. Marca el $numero desde otro teléfono.",
            Toast.LENGTH_LONG
        ).show()
    }
}

/**
 * Aviso de emergencia con un botón para llamar al 911
 *
 * Se usa en la pantalla de ayuda y en el formulario cuando se elige el riesgo Alto
 *
 * @param modifier Modificador opcional de diseño
 * @param titulo Título del aviso
 * @param texto Texto del aviso
 */
@Composable
fun AvisoEmergencia(
    modifier: Modifier = Modifier,
    titulo: String = "Si hay peligro inmediato",
    texto: String = "Si una niña, niño o adolescente está en peligro ahora mismo, llama al 911. No esperes a enviar un reporte."
) {
    val context = LocalContext.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(texto, style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = { marcarNumero(context, "911") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Llamar al 911")
            }
        }
    }
}

/**
 * Pantalla de ayuda
 *
 * Muestra, en este orden: el aviso de emergencia con el botón para llamar al 911, qué se puede
 * reportar, cómo enviar un reporte, la diferencia entre reporte anónimo y con seguimiento,
 * recomendaciones de seguridad, otras líneas de ayuda y preguntas frecuentes desplegables
 *
 * @param navController Controlador de navegación usado para regresar a la pantalla anterior
 */
@Composable
fun AyudaScreen(navController: NavController) {
    val context = LocalContext.current

    PasoReporte(
        titulo = "Ayuda",
        subtitulo = "Qué hacer y a quién llamar",
        onVolver = { navController.popBackStack() }
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            AvisoEmergencia()

            SeccionAyuda(
                "Qué puedes reportar",
                "Puedes reportar cuando veas a una niña, un niño o un adolescente realizando una actividad " +
                        "que le quita tiempo de estudiar, jugar o descansar, o que pone en riesgo su salud o su " +
                        "seguridad. Por ejemplo: vender en la calle, limpiar parabrisas, pedir dinero, cargar " +
                        "mercancía o trabajar en una construcción."
            )

            SeccionAyuda(
                "Cómo enviar un reporte",
                "1. En la pantalla principal elige Anónimo o Con seguimiento.",
                "2. Marca el lugar en el mapa o usa tu ubicación actual, y elige el municipio.",
                "3. Responde las preguntas sobre lo que observaste.",
                "4. Describe la situación y, si quieres, adjunta una foto del lugar.",
                "5. Pulsa Enviar reporte."
            )

            SeccionAyuda(
                "Reporte anónimo o con seguimiento",
                "Anónimo: no se te piden datos personales y el reporte no queda ligado a tu cuenta. No recibes " +
                        "folio, así que no podrás consultar su avance.",
                "Con seguimiento: el reporte queda ligado a tu cuenta. Recibes un folio y puedes ver su estatus " +
                        "en Mis reportes."
            )

            SeccionAyuda(
                "Cuida tu seguridad",
                "No te acerques ni confrontes a quienes estén con los menores. Reporta solo lo que viste y " +
                        "evita ponerte en riesgo.",
                "Si adjuntas una foto, que sea solo del lugar: nunca de niñas, niños ni adolescentes."
            )

            LineasDeAyuda(onLlamar = { numero -> marcarNumero(context, numero) })

            PreguntasFrecuentes()

            OutlinedButton(
                onClick = { navController.navigate(Pantalla.RUTA_ACERCA) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Acerca de la app y privacidad")
            }
        }
    }
}

/**
 * Sección de texto de la pantalla de ayuda: un título y uno o más párrafos
 *
 * @param titulo Título de la sección
 * @param parrafos Párrafos de la sección
 */
@Composable
fun SeccionAyuda(titulo: String, vararg parrafos: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        parrafos.forEach { parrafo ->
            Text(
                parrafo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Lista de otras líneas de ayuda, cada una con un botón para llamar
 *
 * No muestra nada si la lista de líneas está vacía
 *
 * @param onLlamar Se llama con el número de la línea que se quiere marcar
 */
@Composable
private fun LineasDeAyuda(onLlamar: (String) -> Unit) {
    if (lineasAyuda.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Más líneas de ayuda", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        lineasAyuda.forEach { linea ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(linea.nombre, style = MaterialTheme.typography.labelLarge)
                    Text(
                        linea.descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { onLlamar(linea.numero) }) {
                    Text("Llamar al ${linea.numero}")
                }
            }
        }
    }
}

/** Preguntas frecuentes: cada una se despliega al tocarla */
@Composable
private fun PreguntasFrecuentes() {
    Column {
        Text("Preguntas frecuentes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        preguntasFrecuentes.forEach { item ->
            PreguntaDesplegable(item.pregunta, item.respuesta)
        }
    }
}

/**
 * Pregunta que se despliega o se oculta al tocarla
 *
 * @param pregunta Texto de la pregunta
 * @param respuesta Respuesta que se muestra al desplegarla
 */
@Composable
private fun PreguntaDesplegable(pregunta: String, respuesta: String) {
    var abierta by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { abierta = !abierta }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                pregunta,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (abierta) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (abierta) "Ocultar la respuesta" else "Mostrar la respuesta"
            )
        }
        if (abierta) {
            Text(
                respuesta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
