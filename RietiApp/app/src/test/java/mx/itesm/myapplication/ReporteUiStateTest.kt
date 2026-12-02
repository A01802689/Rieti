package mx.itesm.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import mx.itesm.myapplication.data.network.models.Actividad
import mx.itesm.myapplication.data.network.models.CantidadNna
import mx.itesm.myapplication.data.network.models.RangoEdad
import mx.itesm.myapplication.data.network.models.Riesgo
import mx.itesm.myapplication.viewModel.EnvioUiState
import mx.itesm.myapplication.viewModel.ReporteUiState
import mx.itesm.myapplication.viewModel.normalizarTelefono
import org.junit.Test


class ReporteUiStateTest {

    private fun anonimoCompleto() = ReporteUiState(
        esAnonimo = true,
        cantidad = CantidadNna.UNO,
        edad = RangoEdad.DE_0_A_5,
        actividad = Actividad.VENTA_AMBULANTE,
        riesgo = Riesgo.BAJO,
        municipio = "Naucalpan de Juárez",
        colonia = "Centro",
        calle = "Av. Juárez",
        latitud = 19.4785,
        longitud = -99.2396,
        descripcion = "Prueba"
    )

    private fun seguimientoCompleto() = anonimoCompleto().copy(
        esAnonimo = false, nombre = "Ana", apellidos = "Pérez", telefono = "5512345678"
    )

    // ---- TD-01: habilitación del botón Enviar ----

    @Test
    fun `TD-01-1 anonimo completo habilita el envio`() =
        assertTrue(anonimoCompleto().puedeEnviar)

    @Test fun `TD-01-2 seguimiento con contacto valido habilita el envio`() =
        assertTrue(seguimientoCompleto().puedeEnviar)

    @Test fun `TD-01-3 seguimiento con contacto invalido lo deshabilita`() =
        assertFalse(seguimientoCompleto().copy(telefono = "123456789").puedeEnviar)

    @Test fun `TD-01-4 formulario incompleto lo deshabilita`() =
        assertFalse(anonimoCompleto().copy(cantidad = null).puedeEnviar)

    @Test fun `TD-01-4b sin riesgo no habilita el envio`() =
        assertFalse(anonimoCompleto().copy(riesgo = null).puedeEnviar)

    @Test fun `TD-01-5a sin coordenadas lo deshabilita`() =
        assertFalse(anonimoCompleto().copy(latitud = null, longitud = null).puedeEnviar)

    @Test fun `TD-01-5b sin municipio lo deshabilita`() =
        assertFalse(anonimoCompleto().copy(municipio = "").puedeEnviar)

    @Test fun `TD-01-6 mientras envia lo deshabilita`() =
        assertFalse(anonimoCompleto().copy(envio = EnvioUiState.Loading).puedeEnviar)

    @Test fun `TD-01-6b mientras sube la imagen lo deshabilita`() =
        assertFalse(anonimoCompleto().copy(envio = EnvioUiState.SubiendoImagen).puedeEnviar)

    @Test fun `TD-01-7 despues de enviar lo deshabilita`() =
        assertFalse(anonimoCompleto().copy(envio = EnvioUiState.Success("RIETI-1")).puedeEnviar)

    @Test fun `TD-01-8 todo invalido en seguimiento lo deshabilita`() =
        assertFalse(ReporteUiState(esAnonimo = false).puedeEnviar)

    // ---- PE-03 / TC-09: el formulario exige las cuatro respuestas (riesgo incluido) ----

    @Test fun `PE-03 cualquier nivel de riesgo es valido`() =
        Riesgo.entries.forEach { assertTrue(anonimoCompleto().copy(riesgo = it).formularioValido) }

    @Test fun `el formulario exige las cuatro respuestas`() {
        assertFalse(anonimoCompleto().copy(cantidad = null).formularioValido)
        assertFalse(anonimoCompleto().copy(edad = null).formularioValido)
        assertFalse(anonimoCompleto().copy(actividad = null).formularioValido)
        assertFalse(anonimoCompleto().copy(riesgo = null).formularioValido)
    }

    // ---- VL-01: límites del teléfono (validación de la interfaz) ----

    @Test fun `VL-01 telefono de 0 y 9 digitos no es valido`() {
        assertFalse(seguimientoCompleto().copy(telefono = "").contactoValido)
        assertFalse(seguimientoCompleto().copy(telefono = "551234567").contactoValido)
    }

    @Test fun `VL-01-3 telefono de 10 digitos es valido`() =
        assertTrue(seguimientoCompleto().copy(telefono = "5512345678").contactoValido)

    // ---- PE-01: limpieza del teléfono ----

    @Test fun `PE-01-V1 diez digitos se conservan`() =
        assertEquals("5512345678", normalizarTelefono("5512345678"))

    @Test fun `PE-01-V2 se eliminan los separadores`() =
        assertEquals("5512345678", normalizarTelefono("55-1234-5678"))

    @Test fun `PE-01-I1 menos de diez digitos no se rellena`() =
        assertEquals("551234567", normalizarTelefono("551234567"))

    @Test fun `PE-01-I2 mas de diez digitos se recorta`() =
        assertEquals("5512345678", normalizarTelefono("55123456789"))

    @Test fun `PE-01-I3 se descartan letras y simbolos`() =
        assertEquals("555678", normalizarTelefono("55abcd5678"))

    @Test fun `PE-01-I4 vacio sigue vacio`() =
        assertEquals("", normalizarTelefono(""))

    // ---- Aviso antes de salir del reporte ----

    @Test fun `un reporte vacio no tiene datos capturados`() =
        assertFalse(ReporteUiState().hayDatosCapturados)

    @Test fun `el nombre y los apellidos precargados no cuentan como datos capturados`() =
        assertFalse(ReporteUiState(esAnonimo = false, nombre = "Ana", apellidos = "Pérez").hayDatosCapturados)

    @Test fun `responder cualquier pregunta cuenta como dato capturado`() {
        assertTrue(ReporteUiState(cantidad = CantidadNna.UNO).hayDatosCapturados)
        assertTrue(ReporteUiState(riesgo = Riesgo.ALTO).hayDatosCapturados)
    }

    @Test fun `marcar la ubicacion o escribir la direccion cuenta como dato capturado`() {
        assertTrue(ReporteUiState(latitud = 19.4785, longitud = -99.2396).hayDatosCapturados)
        assertTrue(ReporteUiState(calle = "Av. Juárez").hayDatosCapturados)
    }

    @Test fun `la descripcion y el telefono cuentan como datos capturados`() {
        assertTrue(ReporteUiState(descripcion = "Prueba").hayDatosCapturados)
        assertTrue(ReporteUiState(telefono = "5512").hayDatosCapturados)
    }

    @Test fun `un reporte completo tiene datos capturados`() =
        assertTrue(anonimoCompleto().hayDatosCapturados)
}