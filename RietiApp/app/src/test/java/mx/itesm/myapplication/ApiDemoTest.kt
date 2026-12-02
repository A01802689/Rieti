package mx.itesm.myapplication

import kotlinx.coroutines.runBlocking
import mx.itesm.myapplication.data.network.ApiDemo
import mx.itesm.myapplication.data.network.models.ReporteCreateRequest
import mx.itesm.myapplication.data.network.models.UbicacionCreateRequest
import mx.itesm.myapplication.data.network.models.UsuarioLoginRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Pruebas de [ApiDemo], la API falsa que se usa en el modo demostración (solo depuración) */
class ApiDemoTest {

    @Before
    fun preparar() {
        ApiDemo.retardoMs = 0
        ApiDemo.reiniciar()
    }

    private fun peticion(conSeguimiento: Boolean, conImagen: Boolean = false) = ReporteCreateRequest(
        ubicacion = UbicacionCreateRequest(
            municipio = "Atizapán de Zaragoza", colonia = "Centro", calle = "Calle Prueba",
            longitud = -99.2152, latitud = 19.5598
        ),
        cantidadNna = "1",
        edadAproximada = "0-5",
        tipoTrabajo = "Venta ambulante",
        imagenContentType = if (conImagen) "image/jpeg" else null,
        conSeguimiento = conSeguimiento,
        riesgo = "Bajo"
    )

    @Test
    fun elInicioDeSesionAceptaCualquierDato() {
        runBlocking {
            val respuesta = ApiDemo.login(UsuarioLoginRequest(correo = "alguien@correo.mx", contrasena = "x"))

            assertTrue(respuesta.isSuccessful)
            assertEquals("alguien@correo.mx", respuesta.body()!!.correo)
        }
    }

    @Test
    fun hayMunicipiosDeEjemplo() {
        runBlocking {
            val municipios = ApiDemo.obtenerMunicipios().body()!!

            assertTrue(municipios.any { it.nombre == "Atizapán de Zaragoza" })
            assertTrue(municipios.any { it.nombre == "Naucalpan de Juárez" })
        }
    }

    @Test
    fun unReporteConSeguimientoApareceEnLaLista() {
        runBlocking {
            val antes = ApiDemo.obtenerMisReportes().body()!!.size

            ApiDemo.crearReporte(peticion(conSeguimiento = true))

            assertEquals(antes + 1, ApiDemo.obtenerMisReportes().body()!!.size)
        }
    }

    @Test
    fun unReporteAnonimoNoApareceEnLaLista() {
        runBlocking {
            val antes = ApiDemo.obtenerMisReportes().body()!!.size

            ApiDemo.crearReporte(peticion(conSeguimiento = false))

            assertEquals(antes, ApiDemo.obtenerMisReportes().body()!!.size)
        }
    }

    @Test
    fun soloElReporteConSeguimientoQuedaLigadoAlUsuario() {
        runBlocking {
            val conSeguimiento = ApiDemo.crearReporte(peticion(conSeguimiento = true)).body()!!
            val anonimo = ApiDemo.crearReporte(peticion(conSeguimiento = false)).body()!!

            assertNotNull(conSeguimiento.idUsuario)
            assertNull(anonimo.idUsuario)
        }
    }

    @Test
    fun conImagenDevuelveUnaUrlDeSubidaDeDemostracion() {
        runBlocking {
            val con = ApiDemo.crearReporte(peticion(conSeguimiento = true, conImagen = true)).body()!!
            val sin = ApiDemo.crearReporte(peticion(conSeguimiento = true)).body()!!

            assertTrue(con.urlSubidaImagen!!.startsWith("demo://"))
            assertNull(sin.urlSubidaImagen)
        }
    }

    @Test
    fun reiniciarDejaSoloLosReportesDeEjemplo() {
        runBlocking {
            val ejemplo = ApiDemo.obtenerMisReportes().body()!!.size
            ApiDemo.crearReporte(peticion(conSeguimiento = true))

            ApiDemo.reiniciar()

            assertEquals(ejemplo, ApiDemo.obtenerMisReportes().body()!!.size)
        }
    }
}
