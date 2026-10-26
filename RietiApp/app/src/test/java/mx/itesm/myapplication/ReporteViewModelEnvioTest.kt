package mx.itesm.myapplication

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.CompletableDeferred
import mx.itesm.myapplication.data.network.ApiService
import mx.itesm.myapplication.data.network.FotoReporte
import mx.itesm.myapplication.data.network.models.Actividad
import mx.itesm.myapplication.data.network.models.CantidadNna
import mx.itesm.myapplication.data.network.models.MunicipioResponse
import mx.itesm.myapplication.data.network.models.RangoEdad
import mx.itesm.myapplication.data.network.models.ReporteCreateRequest
import mx.itesm.myapplication.data.network.models.ReporteResponse
import mx.itesm.myapplication.data.network.models.Riesgo
import mx.itesm.myapplication.viewModel.EnvioUiState
import mx.itesm.myapplication.viewModel.ReporteViewModel
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class ReporteViewModelEnvioTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val api = mockk<ApiService>()
    private val urlsSubidas = mutableListOf<String>()
    private var resultadoSubida = true

    @Before
    fun preparar() {
        // El ViewModel pide el catálogo de municipios al crearse.
        coEvery { api.obtenerMunicipios() } returns Response.success(
            listOf(MunicipioResponse(1, "Naucalpan de Juárez"),
                MunicipioResponse(2, "Atizapán de Zaragoza")
            )
        )
    }

    private fun crearVm() = ReporteViewModel(
        api = api,
        subir = { url, _ -> urlsSubidas.add(url); resultadoSubida }
    )

    private fun ReporteViewModel.llenar(anonimo: Boolean, conRiesgo: Boolean = true) {
        setEsAnonimo(anonimo)
        setCantidad(CantidadNna.UNO)
        setEdad(RangoEdad.DE_0_A_5)
        setActividad(Actividad.VENTA_AMBULANTE)
        if (conRiesgo) setRiesgo(Riesgo.BAJO)
        setMunicipio("Naucalpan de Juárez")
        setColonia("Centro")
        setCalle("Calle Prueba")
        setCoordenadas(19.4785, -99.2396)
        setDescripcion("Prueba")
        if (!anonimo) {
            setNombre("Ana"); setApellidos("Pérez"); setTelefono("5512345678")
        }
    }

    private fun respuesta(folio: String? = "RIETI-NAU-2026-000001", url: String? = null) =
        Response.success(
            ReporteResponse(
                idReporte = 6,
                folioReporte = folio,
                urlSubidaImagen = url
            )
        )

    private fun <T> errorHttp(codigo: Int): Response<T> =
        Response.error(codigo, "{}".toResponseBody("application/json".toMediaType()))

    private fun mensajeDeError(vm: ReporteViewModel) =
        (vm.uiState.value.envio as EnvioUiState.Error).message

    // ---- CB-03: ramas de enviarReporte() ----

    @Test
    fun `CB-03-1 con seguimiento muestra el folio`() {
        val peticion = slot<ReporteCreateRequest>()
        coEvery { api.crearReporte(capture(peticion)) } returns respuesta()
        val vm = crearVm().apply { llenar(anonimo = false) }

        vm.enviarReporte()

        val exito = vm.uiState.value.envio as EnvioUiState.Success
        assertEquals("RIETI-NAU-2026-000001", exito.folio)
        assertFalse(exito.fotoPendiente)
        assertTrue(peticion.captured.conSeguimiento)
    }

    @Test
    fun `CB-03-2 anonimo no muestra folio`() {
        val peticion = slot<ReporteCreateRequest>()
        coEvery { api.crearReporte(capture(peticion)) } returns respuesta() // el backend aún devuelve folio
        val vm = crearVm().apply { llenar(anonimo = true) }

        vm.enviarReporte()

        val exito = vm.uiState.value.envio as EnvioUiState.Success
        assertNull(exito.folio)
        assertFalse(peticion.captured.conSeguimiento)
    }

    @Test
    fun `CB-03-3a con foto sube la imagen a la URL prefirmada`() {
        val peticion = slot<ReporteCreateRequest>()
        coEvery { api.crearReporte(capture(peticion)) } returns respuesta(url = "https://s3.ejemplo/6.jpg")
        resultadoSubida = true
        val vm = crearVm().apply { llenar(anonimo = false); setFoto(FotoReporte(ByteArray(10))) }

        vm.enviarReporte()

        val exito = vm.uiState.value.envio as EnvioUiState.Success
        assertFalse(exito.fotoPendiente)
        assertEquals(listOf("https://s3.ejemplo/6.jpg"), urlsSubidas)
        assertEquals("image/jpeg", peticion.captured.imagenContentType)
    }

    @Test
    fun `CB-03-3b si la subida falla el reporte queda registrado con aviso`() {
        coEvery { api.crearReporte(any()) } returns respuesta(url = "https://s3.ejemplo/6.jpg")
        resultadoSubida = false
        val vm = crearVm().apply { llenar(anonimo = false); setFoto(FotoReporte(ByteArray(10))) }

        vm.enviarReporte()

        assertTrue((vm.uiState.value.envio as EnvioUiState.Success).fotoPendiente)
    }

    @Test
    fun `CB-03-3c con foto pero sin URL de subida avisa que la foto quedo pendiente`() {
        coEvery { api.crearReporte(any()) } returns respuesta(url = null)
        val vm = crearVm().apply { llenar(anonimo = false); setFoto(FotoReporte(ByteArray(10))) }

        vm.enviarReporte()

        assertTrue((vm.uiState.value.envio as EnvioUiState.Success).fotoPendiente)
        assertTrue(urlsSubidas.isEmpty())
    }

    @Test
    fun `CB-03-4 el codigo 401 indica sesion expirada`() {
        coEvery { api.crearReporte(any()) } returns errorHttp(401)
        val vm = crearVm().apply { llenar(anonimo = false) }

        vm.enviarReporte()

        assertTrue(mensajeDeError(vm), mensajeDeError(vm).contains("sesión"))
    }

    @Test
    fun `CB-03-5 el codigo 422 pide revisar los datos`() {
        coEvery { api.crearReporte(any()) } returns errorHttp(422)
        val vm = crearVm().apply { llenar(anonimo = true) }

        vm.enviarReporte()

        assertTrue(mensajeDeError(vm), mensajeDeError(vm).contains("datos"))
    }

    @Test
    fun `CB-03-5b el codigo 404 termina en error sin cerrar la app`() {
        coEvery { api.crearReporte(any()) } returns errorHttp(404)
        val vm = crearVm().apply { llenar(anonimo = true) }

        vm.enviarReporte()

        assertTrue(vm.uiState.value.envio is EnvioUiState.Error)
    }

    @Test
    fun `CB-03-6 el codigo 500 informa el error del servidor`() {
        coEvery { api.crearReporte(any()) } returns errorHttp(500)
        val vm = crearVm().apply { llenar(anonimo = true) }

        vm.enviarReporte()

        assertTrue(mensajeDeError(vm), mensajeDeError(vm).contains("500"))
    }

    @Test
    fun `CB-03-7 sin conexion informa el error de conexion`() {
        coEvery { api.crearReporte(any()) } throws IOException("sin red")
        val vm = crearVm().apply { llenar(anonimo = true) }

        vm.enviarReporte()

        assertTrue(mensajeDeError(vm), mensajeDeError(vm).contains("conexión"))
    }

    // ---- TD-01: no se envía si falta algo o si ya se está enviando ----

    @Test
    fun `TD-01-3 seguimiento sin telefono valido no envia`() {
        val vm = crearVm().apply { llenar(anonimo = false); setTelefono("123") }

        vm.enviarReporte()

        coVerify(exactly = 0) { api.crearReporte(any()) }
        assertTrue(vm.uiState.value.envio is EnvioUiState.Idle)
    }

    @Test
    fun `TD-01-4 sin datos obligatorios no envia`() {
        val vm = crearVm()

        vm.enviarReporte()

        coVerify(exactly = 0) { api.crearReporte(any()) }
    }

    @Test
    fun `TD-01-6 mientras envia un segundo toque no duplica la peticion`() {
        val compuerta = CompletableDeferred<Response<ReporteResponse>>()
        coEvery { api.crearReporte(any()) } coAnswers { compuerta.await() }
        val vm = crearVm().apply { llenar(anonimo = true) }

        vm.enviarReporte()
        assertTrue(vm.uiState.value.envio is EnvioUiState.Loading)
        vm.enviarReporte() // segundo toque
        coVerify(exactly = 1) { api.crearReporte(any()) }

        compuerta.complete(respuesta())
        assertTrue(vm.uiState.value.envio is EnvioUiState.Success)
    }

    // ---- Riesgo obligatorio ----

    @Test
    fun `el riesgo elegido viaja en la peticion`() {
        val peticion = slot<ReporteCreateRequest>()
        coEvery { api.crearReporte(capture(peticion)) } returns respuesta()
        val vm = crearVm().apply { llenar(anonimo = true); setRiesgo(Riesgo.ALTO) }

        vm.enviarReporte()

        assertEquals("Alto", peticion.captured.riesgo)
    }

    @Test
    fun `TD-01-4b sin riesgo no envia`() {
        val vm = crearVm().apply { llenar(anonimo = true, conRiesgo = false) }

        vm.enviarReporte()

        coVerify(exactly = 0) { api.crearReporte(any()) }
    }

    // ---- Privacidad: el estado anónimo no conserva datos de contacto ----

    @Test
    fun `cambiar a anonimo borra el contacto capturado`() {
        val vm = crearVm().apply { llenar(anonimo = false) }

        vm.setEsAnonimo(true)

        val s = vm.uiState.value
        assertEquals("", s.nombre)
        assertEquals("", s.apellidos)
        assertEquals("", s.telefono)
    }

}