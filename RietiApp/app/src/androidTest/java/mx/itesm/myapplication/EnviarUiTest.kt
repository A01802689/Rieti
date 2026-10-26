package mx.itesm.myapplication

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import mx.itesm.myapplication.ui.theme.MyApplicationTheme
import mx.itesm.myapplication.view.general.Enviar
import mx.itesm.myapplication.viewModel.EnvioUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EnviarUiTest {

    @get:Rule
    val rule = createComposeRule()

    private fun mostrar(
        envio: EnvioUiState = EnvioUiState.Idle,
        puedeEnviar: Boolean = true,
        onEnviar: () -> Unit = {}
    ) = rule.setContent {
        MyApplicationTheme {
            Enviar(
                descripcion = "", onDescripcionChange = {},
                foto = null, onFotoSeleccionada = {},
                envio = envio, puedeEnviar = puedeEnviar, onEnviar = onEnviar
            )
        }
    }

    @Test
    fun elBotonEstaDeshabilitadoSiNoSePuedeEnviar() {
        mostrar(puedeEnviar = false)
        rule.onNodeWithText("Enviar Reporte").assertIsNotEnabled()
    }

    @Test
    fun elBotonEjecutaElEnvio() {
        var tocado = false
        mostrar(onEnviar = { tocado = true })

        rule.onNodeWithText("Enviar Reporte").performClick()

        assertTrue(tocado)
    }

    @Test
    fun unErrorDeEnvioSeMuestraEnPantalla() {
        val mensaje = "Error de conexión. Verifica tu red o servidor."
        mostrar(envio = EnvioUiState.Error(mensaje))

        rule.onNodeWithText(mensaje).assertIsDisplayed()
    }

    @Test
    fun elAvisoDeLaFotoApareceAntesDeAbrirLaGaleria() {
        mostrar()

        rule.onNodeWithText("Adjuntar fotografía (Opcional)").performClick()
        rule.onNodeWithText("Antes de adjuntar una foto").assertIsDisplayed()

        rule.onNodeWithText("Cancelar").performClick()
        rule.onNodeWithText("Antes de adjuntar una foto").assertDoesNotExist()
    }
}