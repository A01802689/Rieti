package mx.itesm.myapplication.view.ayuda

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import mx.itesm.myapplication.view.general.PasoReporte

/** Dirección web del aviso de privacidad completo. Déjala vacía hasta que esté publicado */
private const val URL_POLITICA_PRIVACIDAD = ""

/** Correo de contacto para dudas de privacidad. Déjalo vacío hasta definirlo */
private const val CORREO_CONTACTO = ""

/** Versión de la app (`versionName`), o "desconocida" si no se puede leer */
private fun versionDeLaApp(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "desconocida"
} catch (e: PackageManager.NameNotFoundException) {
    "desconocida"
}

/** Abre [intent] y, si no hay ninguna app que lo atienda, muestra [mensajeError] */
private fun abrir(context: Context, intent: Intent, mensajeError: String) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, mensajeError, Toast.LENGTH_LONG).show()
    }
}

/**
 * Pantalla Acerca de la app
 *
 * Muestra la versión, un resumen de qué datos usa la app y para qué, los permisos que puede pedir y, si están
 * definidos, los botones para leer el aviso de privacidad completo y escribir al contacto de privacidad
 *
 * @param navController Controlador de navegación usado para regresar a la pantalla anterior
 */
@Composable
fun AcercaDeScreen(navController: NavController) {
    val context = LocalContext.current

    PasoReporte(
        titulo = "Acerca de la app",
        subtitulo = "Versión ${versionDeLaApp(context)}",
        onVolver = { navController.popBackStack() }
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SeccionAyuda(
                "Sistema RIETI",
                "Aplicación para reportar situaciones de trabajo infantil que observes, de forma anónima o con seguimiento."
            )

            SeccionAyuda(
                "Qué datos usa la app",
                "Tu cuenta: nombre, apellido, correo y contraseña, para que puedas iniciar sesión.",
                "Tus reportes: lo que respondes y describes, el lugar (lo que marcas en el mapa o tu ubicación " +
                        "actual, si pulsas ese botón) y la foto, si decides adjuntarla.",
                "La foto se vuelve a guardar antes de enviarse, para quitarle datos como la ubicación o el modelo del teléfono.",
                "Reporte anónimo: no se envía junto con los datos de tu cuenta y no genera folio.",
                "Reporte con seguimiento: queda ligado a tu cuenta y genera un folio para consultar su avance."
            )

            SeccionAyuda(
                "Permisos",
                "Ubicación: solo se pide si pulsas Usar mi ubicación actual. Es opcional, porque también puedes marcar el " +
                        "lugar en el mapa.",
                "Fotos: la app no pide acceso a tu galería; la foto la eliges con el selector del sistema."
            )

            SeccionAyuda(
                "Aviso de privacidad",
                "Este es un resumen de cómo funciona la app. El aviso de privacidad completo corresponde a la " +
                        "institución que opera el sistema."
            )

            if (URL_POLITICA_PRIVACIDAD.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        abrir(
                            context,
                            Intent(Intent.ACTION_VIEW, Uri.parse(URL_POLITICA_PRIVACIDAD)),
                            "No hay un navegador para abrir el aviso de privacidad."
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Leer el aviso de privacidad completo")
                }
            }

            if (CORREO_CONTACTO.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        abrir(
                            context,
                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CORREO_CONTACTO")),
                            "No hay una app de correo para escribir al contacto."
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Escribir al contacto de privacidad")
                }
            }
        }
    }
}
