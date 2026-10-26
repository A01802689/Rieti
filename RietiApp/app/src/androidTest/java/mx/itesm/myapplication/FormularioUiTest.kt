package mx.itesm.myapplication

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import mx.itesm.myapplication.data.network.models.CantidadNna
import mx.itesm.myapplication.data.network.models.Riesgo
import mx.itesm.myapplication.ui.theme.MyApplicationTheme
import mx.itesm.myapplication.view.general.BotonPrincipal
import mx.itesm.myapplication.view.general.Formulario
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FormularioUiTest {
    @get:Rule
    val rule = createComposeRule()

    private fun mostrarFormulario(
        onCantidad: (CantidadNna) -> Unit = {},
        onRiesgo: (Riesgo) -> Unit = {}
    ) = rule.setContent {
        MyApplicationTheme {
            Formulario(
                cantidad = null, edad = null, actividad = null, riesgo = null,
                onCantidadSeleccionada = onCantidad,
                onEdadSeleccionada = {}, onActividadSeleccionada = {},
                onRiesgoSeleccionado = onRiesgo
            )
        }
    }

    @Test
    fun tocarUnaOpcionNotificaLaSeleccion() {
        var elegida: CantidadNna? = null
        mostrarFormulario(onCantidad = { elegida = it })

        rule.onNodeWithText("5 o más").performScrollTo().performClick()

        assertEquals(CantidadNna.CINCO_O_MAS, elegida)
    }

    @Test
    fun tocarUnNivelDeRiesgoNotificaLaSeleccion() {
        var elegido: Riesgo? = null
        mostrarFormulario(onRiesgo = { elegido = it })

        rule.onNodeWithText("Alto").performScrollTo().performClick()

        assertEquals(Riesgo.ALTO, elegido)
    }

    @Test
    fun elBotonContinuarEstaDeshabilitadoHastaCompletarElPaso() {
        rule.setContent {
            MyApplicationTheme { BotonPrincipal(texto = "Continuar", onClick = {}, enabled = false) }
        }

        rule.onNodeWithText("Continuar").assertIsNotEnabled()
    }

    @Test
    fun elBotonHabilitadoEjecutaSuAccion() {
        var tocado = false
        rule.setContent {
            MyApplicationTheme { BotonPrincipal(texto = "Continuar", onClick = { tocado = true }, enabled = true) }
        }

        rule.onNodeWithText("Continuar").assertIsEnabled().performClick()

        assertTrue(tocado)
    }
}