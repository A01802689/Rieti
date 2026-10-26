package mx.itesm.myapplication

import junit.framework.TestCase.assertEquals
import mx.itesm.myapplication.data.network.models.ReporteListadoResponse
import mx.itesm.myapplication.data.network.models.UbicacionResumenResponse
import mx.itesm.myapplication.viewModel.toResumen
import org.junit.Test


class ToResumenTest {

    @Test
    fun `CB-02-1 datos completos`() {
        val r = ReporteListadoResponse(
            idReporte = 6,
            folioReporte = "RIETI-NAU-2026-000001",
            fechaReporte = "2026-01-15T14:22:00Z",
            estatusSeguimiento = "Recibido",
            cantidadNna = "1",
            edadAproximada = "0-5",
            tipoTrabajo = "Venta ambulante",
            ubicacion = UbicacionResumenResponse(
                municipio = "Naucalpan de Juárez", colonia = "Centro", calle = "Calle Prueba"
            )
        ).toResumen()

        assertEquals("RIETI-NAU-2026-000001", r.folio)
        assertEquals("Naucalpan de Juárez", r.ciudad)
        assertEquals("Calle Prueba, Centro", r.ubicacion)
        assertEquals(listOf("Venta ambulante", "1 NNA · 0-5 años"), r.etiquetas)
        assertEquals("Recibido", r.estatus)
    }

    @Test
    fun `CB-02-2 la opcion No se usa textos por defecto`() {
        val r = ReporteListadoResponse(
            idReporte = 1, cantidadNna = "No sé", edadAproximada = "No sé", tipoTrabajo = "No sé"
        ).toResumen()

        assertEquals(listOf("Actividad no especificada", "Cantidad no especificada"), r.etiquetas)
    }

    @Test
    fun `CB-02-2b cantidad desconocida con edad conocida`() {
        val r = ReporteListadoResponse(
            idReporte = 1, cantidadNna = "No sé", edadAproximada = "0-5", tipoTrabajo = "Campo"
        ).toResumen()

        assertEquals(listOf("Campo", "Cantidad no especificada · 0-5 años"), r.etiquetas)
    }

    @Test
    fun `CB-02-3 campos nulos no provocan errores`() {
        val r = ReporteListadoResponse(idReporte = 1).toResumen()

        assertEquals("", r.folio)
        assertEquals("", r.ciudad)
        assertEquals("", r.ubicacion)
        assertEquals("", r.fecha)
        assertEquals(listOf("Actividad no especificada", "Cantidad no especificada"), r.etiquetas)
    }
}