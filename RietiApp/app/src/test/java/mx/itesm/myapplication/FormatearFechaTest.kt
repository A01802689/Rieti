package mx.itesm.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import mx.itesm.myapplication.viewModel.formatearFecha
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class FormatearFechaTest {

    private lateinit var zonaOriginal: TimeZone

    @Before
    fun fijarZona() {
        zonaOriginal = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Mexico_City"))
    }

    @After
    fun restaurarZona() = TimeZone.setDefault(zonaOriginal)

    @Test
    fun `CB-01-1 fecha con zona UTC se convierte a la hora local`() {
        val texto = formatearFecha("2026-01-15T14:22:00Z")
        assertTrue(texto, texto.contains("08:22 hrs"))
    }

    @Test
    fun `CB-01-1b fecha con desfase explicito`() {
        val texto = formatearFecha("2026-01-15T08:22:00-06:00")
        assertTrue(texto, texto.contains("08:22 hrs"))
    }

    @Test
    fun `CB-01-2 fecha sin zona se interpreta en la zona del backend`() {
        val texto = formatearFecha("2026-10-17T08:22:00.512752")
        assertTrue(texto, texto.contains("08:22 hrs"))
    }

    @Test
    fun `CB-01-3 texto que no es fecha se devuelve sin cambios`() {
        assertEquals("no-es-una-fecha", formatearFecha("no-es-una-fecha"))
    }

    @Test
    fun `INC-002 la hora no se desplaza seis horas`() {
        assertFalse(formatearFecha("2026-10-17T08:22:00").contains("02:22"))
    }
}