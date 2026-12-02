package mx.itesm.myapplication

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import mx.itesm.myapplication.ui.theme.MyApplicationTheme
import mx.itesm.myapplication.view.general.PasoReporte
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz de la confirmación al salir de un reporte con datos capturados */
@RunWith(AndroidJUnit4::class)
class SalirReporteUiTest {

    @get:Rule
    val rule = createComposeRule()

    private fun mostrar(confirmar: Boolean, onVolver: () -> Unit) = rule.setContent {
        MyApplicationTheme {
            PasoReporte(titulo = "Reporte Anónimo", onVolver = onVolver, confirmarAlVolver = confirmar) { }
        }
    }

    @Test
    fun sinDatosElBotonVolverSaleDeInmediato() {
        var salio = false
        mostrar(confirmar = false) { salio = true }

        rule.onNodeWithContentDescription("Volver").performClick()

        assertTrue(salio)
        rule.onNodeWithText("¿Salir del reporte?").assertDoesNotExist()
    }

    @Test
    fun conDatosElBotonVolverPideConfirmacion() {
        var salio = false
        mostrar(confirmar = true) { salio = true }

        rule.onNodeWithContentDescription("Volver").performClick()

        rule.onNodeWithText("¿Salir del reporte?").assertIsDisplayed()
        assertFalse(salio)
    }

    @Test
    fun seguirEditandoCierraElAvisoSinSalir() {
        var salio = false
        mostrar(confirmar = true) { salio = true }
        rule.onNodeWithContentDescription("Volver").performClick()

        rule.onNodeWithText("Seguir editando").performClick()

        rule.onNodeWithText("¿Salir del reporte?").assertDoesNotExist()
        assertFalse(salio)
    }

    @Test
    fun salirConfirmaYSale() {
        var salio = false
        mostrar(confirmar = true) { salio = true }
        rule.onNodeWithContentDescription("Volver").performClick()

        rule.onNodeWithText("Salir").performClick()

        assertTrue(salio)
    }
}
