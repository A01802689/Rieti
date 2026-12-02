package mx.itesm.myapplication.view

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Bloquea las capturas de pantalla y oculta el contenido en la miniatura de las apps recientes
 * mientras [activo] sea `true`
 *
 * Usa el indicador `FLAG_SECURE` de la ventana de la actividad. Al dejar de estar activo, o al salir de la
 * composición, lo quita
 *
 * @param activo Si es `true` la ventana se marca como segura
 */
@Composable
fun PantallaSegura(activo: Boolean) {
    val contexto = LocalContext.current
    DisposableEffect(activo) {
        val ventana = contexto.buscarActividad()?.window
        if (activo) ventana?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { ventana?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

/** Busca la [Activity] que contiene a este contexto, o `null` si no hay */
private tailrec fun Context.buscarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActividad()
    else -> null
}
