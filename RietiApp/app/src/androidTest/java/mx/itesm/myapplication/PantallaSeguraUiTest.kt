package mx.itesm.myapplication

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.itesm.myapplication.view.PantallaSegura
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas del bloqueo de capturas de pantalla (FLAG_SECURE) de [PantallaSegura] */
@RunWith(AndroidJUnit4::class)
class PantallaSeguraUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun ventanaSegura(): Boolean =
        (rule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0

    @Test
    fun activoBloqueaLasCapturas() {
        rule.setContent { PantallaSegura(activo = true) }
        rule.waitForIdle()

        assertTrue(ventanaSegura())
    }

    @Test
    fun noActivoNoBloquea() {
        rule.setContent { PantallaSegura(activo = false) }
        rule.waitForIdle()

        assertFalse(ventanaSegura())
    }

    @Test
    fun alDesactivarSeQuitaElBloqueo() {
        val activo = mutableStateOf(true)
        rule.setContent { PantallaSegura(activo = activo.value) }
        rule.waitForIdle()
        assertTrue(ventanaSegura())

        rule.runOnIdle { activo.value = false }
        rule.waitForIdle()

        assertFalse(ventanaSegura())
    }
}
