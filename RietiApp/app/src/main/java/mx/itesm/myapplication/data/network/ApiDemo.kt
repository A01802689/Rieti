package mx.itesm.myapplication.data.network

import kotlinx.coroutines.delay
import mx.itesm.myapplication.data.network.models.MunicipioResponse
import mx.itesm.myapplication.data.network.models.ReporteCreateRequest
import mx.itesm.myapplication.data.network.models.ReporteListadoResponse
import mx.itesm.myapplication.data.network.models.ReporteResponse
import mx.itesm.myapplication.data.network.models.UbicacionResumenResponse
import mx.itesm.myapplication.data.network.models.UsuarioCreateRequest
import mx.itesm.myapplication.data.network.models.UsuarioLoginRequest
import mx.itesm.myapplication.data.network.models.UsuarioResponse
import retrofit2.Response
import java.time.Instant
import java.time.Year
import java.util.Locale

/**
 * [ApiService] falso que responde con datos de ejemplo guardados en memoria
 *
 * Sirve para probar y mostrar la app sin servidor. Solo se usa en versiones de depuración, cuando se
 * activa el interruptor Modo demostración del inicio de sesión (ver [ApiClient.modoDemo])
 *
 * - El inicio de sesión y el registro aceptan cualquier dato.
 * - Los reportes con seguimiento se guardan y aparecen en [obtenerMisReportes]; los anónimos no.
 * - Las respuestas tardan [retardoMs] milisegundos, para poder ver los indicadores de carga.
 */
object ApiDemo : ApiService {

    /** Pausa que simula la espera de la red, en milisegundos */
    @Volatile
    var retardoMs: Long = 400

    private val usuarioDemo = UsuarioResponse(
        idUsuario = 1,
        nombre = "Persona",
        apellido = "Demo",
        correo = "demo@rieti.mx"
    )

    private val municipios = listOf(
        MunicipioResponse(idMunicipio = 1, nombre = "Atizapán de Zaragoza", clave = "ATZ"),
        MunicipioResponse(idMunicipio = 2, nombre = "Naucalpan de Juárez", clave = "NAU")
    )

    private val reportes = mutableListOf<ReporteListadoResponse>()
    private var siguienteId = 1

    init {
        reiniciar()
    }

    /** Borra los reportes creados y vuelve a dejar solo los dos de ejemplo */
    @Synchronized
    fun reiniciar() {
        reportes.clear()
        reportes.add(
            ReporteListadoResponse(
                idReporte = 1, idCaso = 1, folioReporte = folio(1), fechaReporte = "2026-11-18T16:40:00Z",
                descripcion = "Niño vendiendo dulces en el crucero", estatusSeguimiento = "Recibido",
                cantidadNna = "1", edadAproximada = "6-11", tipoTrabajo = "Venta ambulante",
                ubicacion = UbicacionResumenResponse("Atizapán de Zaragoza", "Centro", "Calle Prueba", 19.5598, -99.2152)
            )
        )
        reportes.add(
            ReporteListadoResponse(
                idReporte = 2, idCaso = 2, folioReporte = folio(2), fechaReporte = "2026-11-25T19:05:00Z",
                descripcion = "Jóvenes limpiando parabrisas", estatusSeguimiento = "En revisión",
                cantidadNna = "2", edadAproximada = "12-14", tipoTrabajo = "Limpieza de parabrisas",
                ubicacion = UbicacionResumenResponse("Naucalpan de Juárez", "Satélite", "Periférico", 19.4785, -99.2396)
            )
        )
        siguienteId = 3
    }

    private fun folio(id: Int): String = String.format(Locale.US, "RIETI-DEMO-%d-%06d", Year.now().value, id)

    private suspend fun esperar() {
        if (retardoMs > 0) delay(retardoMs)
    }

    @Synchronized
    private fun registrar(datos: ReporteCreateRequest): ReporteResponse {
        val id = siguienteId++
        val folio = folio(id)
        if (datos.conSeguimiento) {
            reportes.add(
                ReporteListadoResponse(
                    idReporte = id, idCaso = id, folioReporte = folio,
                    fechaReporte = Instant.now().toString(), descripcion = datos.descripcion,
                    estatusSeguimiento = "Recibido", cantidadNna = datos.cantidadNna,
                    edadAproximada = datos.edadAproximada, tipoTrabajo = datos.tipoTrabajo,
                    ubicacion = UbicacionResumenResponse(
                        datos.ubicacion.municipio, datos.ubicacion.colonia, datos.ubicacion.calle,
                        datos.ubicacion.latitud, datos.ubicacion.longitud
                    )
                )
            )
        }
        val conImagen = datos.imagenContentType != null
        return ReporteResponse(
            idReporte = id,
            folioReporte = folio,
            idUsuario = if (datos.conSeguimiento) usuarioDemo.idUsuario else null,
            idCaso = id,
            idUbicacion = id,
            urlSubidaImagen = if (conImagen) "demo://imagen/$id" else null,
            urlSubidaExpiraEn = if (conImagen) "300" else null
        )
    }

    override suspend fun checkRoot(): Response<Map<String, String>> =
        Response.success(mapOf("mensaje" to "Modo demostración"))

    override suspend fun healthCheck(): Response<Map<String, String>> =
        Response.success(mapOf("estado" to "ok"))

    override suspend fun login(datos: UsuarioLoginRequest): Response<UsuarioResponse> {
        esperar()
        return Response.success(usuarioDemo.copy(correo = datos.correo))
    }

    override suspend fun crearUsuario(datos: UsuarioCreateRequest): Response<UsuarioResponse> {
        esperar()
        return Response.success(
            usuarioDemo.copy(nombre = datos.nombre, apellido = datos.apellido, correo = datos.correo)
        )
    }

    override suspend fun logout(): Response<Map<String, String>> =
        Response.success(mapOf("mensaje" to "Sesión cerrada (demostración)"))

    override suspend fun crearReporte(datos: ReporteCreateRequest): Response<ReporteResponse> {
        esperar()
        return Response.success(registrar(datos))
    }

    override suspend fun obtenerMunicipios(): Response<List<MunicipioResponse>> {
        esperar()
        return Response.success(municipios)
    }

    override suspend fun obtenerMisReportes(): Response<List<ReporteListadoResponse>> {
        esperar()
        return Response.success(synchronized(this) { reportes.toList() })
    }
}
