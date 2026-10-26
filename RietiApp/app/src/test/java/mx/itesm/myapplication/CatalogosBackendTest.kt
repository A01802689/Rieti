package mx.itesm.myapplication

import junit.framework.TestCase.assertEquals
import mx.itesm.myapplication.data.network.models.Actividad
import mx.itesm.myapplication.data.network.models.CantidadNna
import mx.itesm.myapplication.data.network.models.RangoEdad
import mx.itesm.myapplication.data.network.models.Riesgo
import org.junit.Test

class CatalogosBackendTest {

    @Test
    fun `cantidad coincide con los valores del backend`() = assertEquals(
        listOf("1", "2", "3", "4", "5 o más", "No sé").sorted(),
        CantidadNna.entries.map { it.etiqueta }.sorted()
    )

    @Test
    fun `edad coincide con los valores del backend`() = assertEquals(
        listOf("0-5", "6-11", "12-14", "15-17", "No sé").sorted(),
        RangoEdad.entries.map { it.etiqueta }.sorted()
    )

    @Test
    fun `actividad coincide con los valores del backend`() = assertEquals(
        listOf(
            "Venta ambulante", "Limpieza de parabrisas", "Mendicidad", "Carga y descarga",
            "Trabajo en comercio", "Campo", "Construcción", "Trabajo doméstico",
            "Recolección de residuos", "Otra actividad", "No sé"
        ).sorted(),
        Actividad.entries.map { it.etiqueta }.sorted()
    )

    @Test
    fun `riesgo coincide con los valores del backend`() = assertEquals(
        listOf("Alto", "Medio", "Bajo").sorted(),   // confirmar con el Schema de Swagger
        Riesgo.entries.map { it.etiqueta }.sorted()
    )
}