package mx.itesm.myapplication

import io.mockk.coEvery
import io.mockk.mockk
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import mx.itesm.myapplication.data.network.ApiService
import mx.itesm.myapplication.data.network.models.ReporteListadoResponse
import mx.itesm.myapplication.viewModel.ReporteResumen
import mx.itesm.myapplication.viewModel.ReportesViewModel
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class ReportesViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = mockk<ApiService>()

    private fun reporte(id: Int) =
        ReporteListadoResponse(idReporte = id, folioReporte = "RIETI-$id")

    private fun <T> errorHttp(codigo: Int): Response<T> =
        Response.error(codigo, "{}".toResponseBody("application/json".toMediaType()))

    @Test
    fun `TD-03-1 muestra los reportes del mas reciente al mas antiguo`() {
        coEvery { api.obtenerMisReportes() } returns Response.success(listOf(reporte(1), reporte(2)))
        val vm = ReportesViewModel(api)

        vm.cargar()

        val s = vm.uiState.value
        assertEquals(listOf(2, 1), s.reportes!!.map { it.idReporte })
        assertFalse(s.cargando)
        assertNull(s.error)
    }

    @Test
    fun `TD-03-2 sin reportes devuelve una lista vacia`() {
        coEvery { api.obtenerMisReportes() } returns Response.success(emptyList())
        val vm = ReportesViewModel(api)

        vm.cargar()

        assertEquals(emptyList<ReporteResumen>(), vm.uiState.value.reportes)
    }

    @Test
    fun `TD-03-3 sin red y sin lista previa muestra el error`() {
        coEvery { api.obtenerMisReportes() } throws IOException("sin red")
        val vm = ReportesViewModel(api)

        vm.cargar()

        val s = vm.uiState.value
        assertNull(s.reportes)
        assertTrue(s.error!!.contains("conexión"))
    }

    @Test
    fun `TD-03-4 sin red con lista previa conserva la lista y avisa`() {
        coEvery { api.obtenerMisReportes() } returns Response.success(listOf(reporte(1))) andThenThrows IOException("sin red")
        val vm = ReportesViewModel(api)

        vm.cargar()
        vm.cargar()

        val s = vm.uiState.value
        assertEquals(1, s.reportes!!.size)
        assertNotNull(s.error)
    }

    @Test
    fun `TD-03-5 el codigo 401 indica sesion vencida`() {
        coEvery { api.obtenerMisReportes() } returns errorHttp(401)
        val vm = ReportesViewModel(api)

        vm.cargar()

        assertTrue(vm.uiState.value.error!!.contains("sesión"))
    }

    @Test
    fun `TD-03-6 el codigo 403 indica falta de permiso`() {
        coEvery { api.obtenerMisReportes() } returns errorHttp(403)
        val vm = ReportesViewModel(api)

        vm.cargar()

        assertTrue(vm.uiState.value.error!!.contains("permiso"))
    }
}