package mx.itesm.myapplication

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.itesm.myapplication.data.network.models.Riesgo
import mx.itesm.myapplication.ui.theme.MyApplicationTheme
import mx.itesm.myapplication.view.ayuda.AyudaScreen
import mx.itesm.myapplication.view.general.Formulario
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz de la pantalla de ayuda (TC-22) y del aviso de emergencia con riesgo Alto */
@RunWith(AndroidJUnit4::class)
class AyudaUiTest {

    @get:Rule
    val rule = createComposeRule()

    private fun mostrarAyuda() = rule.setContent {
        MyApplicationTheme { AyudaScreen(rememberNavController()) }
    }

    private fun mostrarFormulario(riesgo: Riesgo?) = rule.setContent {
        MyApplicationTheme {
            Formulario(
                cantidad = null, edad = null, actividad = null, riesgo = riesgo,
                onCantidadSeleccionada = {}, onEdadSeleccionada = {},
                onActividadSeleccionada = {}, onRiesgoSeleccionado = {}
            )
        }
    }

    @Test
    fun laAyudaMuestraElAvisoDeEmergenciaConElBotonDel911() {
        mostrarAyuda()

        rule.onNodeWithText("Si hay peligro inmediato").assertIsDisplayed()
        rule.onNodeWithText("Llamar al 911").assertIsDisplayed()
    }

    @Test
    fun laAyudaListaLaLineaDeDenunciaAnonima() {
        mostrarAyuda()

        rule.onNodeWithText("Llamar al 089").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun unaPreguntaFrecuenteSeDespliegaAlTocarla() {
        mostrarAyuda()

        rule.onNodeWithText("¿Puedo adjuntar una foto?").performScrollTo().performClick()

        rule.onNodeWithText("Sí, es opcional", substring = true).assertIsDisplayed()
    }

    @Test
    fun conRiesgoAltoElFormularioMuestraElAvisoDeEmergencia() {
        mostrarFormulario(Riesgo.ALTO)

        rule.onNodeWithText("Llamar al 911").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun conRiesgoBajoElFormularioNoMuestraElAviso() {
        mostrarFormulario(Riesgo.BAJO)

        rule.onNodeWithText("Llamar al 911").assertDoesNotExist()
    }
}
