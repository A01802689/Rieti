package mx.itesm.myapplication

import io.mockk.coEvery
import io.mockk.mockk
import junit.framework.TestCase.assertEquals
import mx.itesm.myapplication.data.network.ApiService
import mx.itesm.myapplication.data.network.DireccionSugerida
import mx.itesm.myapplication.data.network.models.MunicipioResponse
import mx.itesm.myapplication.viewModel.ReporteViewModel
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Response

class ReporteViewModelUbicacionTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = mockk<ApiService>()

    @Before
    fun preparar() {
        coEvery { api.obtenerMunicipios() } returns Response.success(
            listOf(MunicipioResponse(1, "Naucalpan de Juárez"), MunicipioResponse(2, "Atizapán de Zaragoza"))
        )
    }

    private fun crearVm() = ReporteViewModel(api = api)

    @Test
    fun `TD-04-1 la sugerencia llena calle y colonia y elige el municipio del catalogo`() {
        val vm = crearVm()

        vm.aplicarDireccionSugerida(DireccionSugerida(municipio = "Naucalpan", colonia = "Satélite", calle = "Periférico"))

        val s = vm.uiState.value
        assertEquals("Naucalpan de Juárez", s.municipio)
        assertEquals("Satélite", s.colonia)
        assertEquals("Periférico", s.calle)
    }

    @Test
    fun `acentos y mayusculas no impiden la coincidencia`() {
        val vm = crearVm()

        vm.aplicarDireccionSugerida(DireccionSugerida("ATIZAPAN DE ZARAGOZA", "X", "Y"))

        assertEquals("Atizapán de Zaragoza", vm.uiState.value.municipio)
    }

    @Test
    fun `TD-04-2 si ningun municipio coincide conserva el elegido`() {
        val vm = crearVm().apply { setMunicipio("Atizapán de Zaragoza") }

        vm.aplicarDireccionSugerida(DireccionSugerida("Municipio inventado", "X", "Y"))

        assertEquals("Atizapán de Zaragoza", vm.uiState.value.municipio)
    }

    @Test
    fun `TD-04-2b sin geocodificacion calle y colonia quedan vacias`() {
        val vm = crearVm().apply { setCalle("Anterior"); setColonia("Anterior") }

        vm.aplicarDireccionSugerida(null)

        assertEquals("", vm.uiState.value.calle)
        assertEquals("", vm.uiState.value.colonia)
    }
}