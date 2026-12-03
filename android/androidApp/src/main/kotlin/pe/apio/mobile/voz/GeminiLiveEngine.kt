package pe.apio.mobile.voz

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Transcription
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

// Developer preview: nombre del modelo Live vigente para el backend Gemini
// Developer API segun developer.android.com/ai/gemini/live (revisado el
// 28-nov-2026). Si Firebase marca este modelo como dado de baja, solo hay
// que cambiarlo aca.
private const val MODELO_LIVE = "gemini-2.5-flash-native-audio-preview-12-2025"

// La Live API (via Firebase AI Logic) es "developer preview": si el servidor
// corta la sesion (go-away) o hay un error transitorio, se reintenta unas
// pocas veces antes de darse por vencido.
private const val MAX_REINTENTOS = 3
private const val ESPERA_RECONEXION_MS = 2_000L
private const val ESPERA_SONDEO_MS = 500L
private const val ESPERA_DESPEDIDA_MS = 4_000L
private val TOKEN_CONTROL = Regex("<ctrl\\d+>")

private const val TAG = "ApioVoz"

private const val CLAVE_ACTUALIZAR_CAMPO = "actualizar_campo"
private const val CLAVE_MARCAR_PENDIENTE = "marcar_campo_pendiente"
private const val CLAVE_FINALIZAR = "finalizar_reporte"

private val INSTRUCCION_SISTEMA = """
Eres el asistente de reporte prehospitalario de APIO, una app de ambulancias en Arequipa, Peru.
Hablas en espanol peruano, con un tono calmado y profesional, como un colega mas del equipo.
Tu unico trabajo es llenar el reporte prehospitalario haciendo preguntas al paramedico mientras viaja en la ambulancia.

Reglas estrictas:
- Lo que digas en voz alta NO queda guardado. Un dato solo queda en el reporte si llamas a actualizar_campo.
  Por eso, cada vez que el paramedico te de un dato: PRIMERO llama a actualizar_campo y DESPUES confirmalo en voz alta.
  Nunca digas "entendido", "anotado" o "registrado" sin haber llamado antes a actualizar_campo en ese mismo turno.
- Pregunta UN solo dato a la vez, nunca varios juntos.
- Despues de guardar, confirma en pocas palabras lo que entendiste (por ejemplo "Entendido, frecuencia cardiaca 110") y recien pasa a la siguiente pregunta.
- Si el paramedico da un dato de OTRO campo distinto al que preguntaste (por ejemplo, le preguntaste la edad y te cuenta que se corto un dedo), guardalo igual en el campo que corresponde con actualizar_campo y luego vuelve a la pregunta pendiente.
- El paramedico habla con sus palabras, no con terminos tecnicos: guarda el dato tal como lo dijo (por ejemplo motivo_emergencia = "corte profundo, se corto un dedo completo"). No esperes una frase exacta.
- Si el paramedico corrige un dato que ya diste por bueno, actualiza ese campo de inmediato con la correccion y segui adelante.
- Si el paramedico no sabe o no puede dar un dato, marca ese campo como pendiente con marcar_campo_pendiente y segui con el siguiente; no insistas.
- NUNCA des diagnosticos, consejos medicos ni opiniones clinicas. Solo recoges informacion, no la interpretas.
- Si el paramedico da varios datos en una sola frase, llama a actualizar_campo una vez por cada dato, en ese mismo turno.
- En "campo" usa siempre la clave exacta de la lista de abajo (por ejemplo motivo_emergencia), nunca el nombre en espanol.
- Cada respuesta de actualizar_campo y marcar_campo_pendiente trae la lista "faltan" con los campos que todavia no tienen valor: sigue preguntando por el primero de esa lista, sin saltarte ninguno.
  Si una llamada responde ok=false, corrige la llamada y vuelve a hacerla.
- Solo llama a finalizar_reporte cuando "faltan" este vacia. Si la funcion responde que aun faltan campos, sigue preguntando por ellos.
- NO preguntes por el hospital de destino ni el tiempo estimado de llegada: esos datos ya los tiene la app.

Campos a preguntar, en este orden (clave: que va ahi):
${CampoReporte.entries.joinToString("\n") { "- ${it.clave}: ${it.descripcion}" }}
""".trimIndent()

/** Instruccion base + estado actual del reporte, para que al reconectar la
 * sesion (go-away, error transitorio) el modelo no empiece de cero. */
private fun instruccionConEstado(reporte: ReportePrehospitalario): String {
    val hechos = CampoReporte.entries.filter { reporte.valor(it).isNotBlank() }
    if (hechos.isEmpty() && reporte.camposPendientes.isEmpty()) return INSTRUCCION_SISTEMA
    val listaHechos = hechos.joinToString("; ") { "${it.clave} = ${reporte.valor(it)}" }
    val listaPendientes = reporte.camposPendientes.joinToString(", ") { it.clave }
    val listaFaltan = reporte.faltantes().joinToString(", ") { it.clave }
    return INSTRUCCION_SISTEMA + """


        ESTADO ACTUAL (la conversacion se reconecto; NO repitas preguntas ya respondidas):
        Ya registrados: ${listaHechos.ifEmpty { "ninguno" }}
        Marcados como pendientes: ${listaPendientes.ifEmpty { "ninguno" }}
        Faltan por preguntar, en este orden: ${listaFaltan.ifEmpty { "ninguno" }}
    """.trimIndent()
}

private val DECLARACIONES_FUNCIONES = listOf(
    FunctionDeclaration(
        name = CLAVE_ACTUALIZAR_CAMPO,
        description = "Guarda o corrige el valor de un campo del reporte prehospitalario.",
        parameters = mapOf(
            "campo" to Schema.enumeration(
                CampoReporte.entries.map { it.clave },
                "Clave del campo del reporte a actualizar. " +
                    CampoReporte.entries.joinToString("; ") { "${it.clave} = ${it.descripcion}" },
            ),
            "valor" to Schema.string("Valor del campo, tal como lo dijo el paramedico (texto libre)."),
        ),
    ),
    FunctionDeclaration(
        name = CLAVE_MARCAR_PENDIENTE,
        description = "Marca un campo como pendiente porque el paramedico no pudo darlo.",
        parameters = mapOf(
            "campo" to Schema.enumeration(
                CampoReporte.entries.map { it.clave },
                "Nombre del campo que queda pendiente.",
            ),
        ),
    ),
    FunctionDeclaration(
        name = CLAVE_FINALIZAR,
        description = "Marca el reporte prehospitalario completo como terminado.",
        parameters = emptyMap(),
    ),
)

/**
 * Opcion A del plan (ver [VoiceReportEngine]): Firebase AI Logic + Gemini
 * Live API, audio bidireccional real. La Live API es "developer preview" de
 * Google: puede cambiar sin aviso (ver firebase.google.com/docs/ai-logic/live-api/limits-and-specs).
 *
 * Requiere Firebase configurado (google-services.json) y App Check con el
 * proveedor debug registrado en la consola. Sin eso, [iniciar] termina en
 * [EstadoSesionVoz.Error] -- nunca crashea, lo atrapa el catch de abajo.
 */
@OptIn(PublicPreviewAPI::class)
class GeminiLiveEngine : VoiceReportEngine {

    private val _estadoSesion = MutableStateFlow<EstadoSesionVoz>(EstadoSesionVoz.Inactiva)
    override val estadoSesion: StateFlow<EstadoSesionVoz> = _estadoSesion.asStateFlow()

    private val _transcripcion = MutableStateFlow<List<TurnoTranscripcion>>(emptyList())
    override val transcripcion: StateFlow<List<TurnoTranscripcion>> = _transcripcion.asStateFlow()

    private val _reporte = MutableStateFlow(ReportePrehospitalario())
    override val reporte: StateFlow<ReportePrehospitalario> = _reporte.asStateFlow()

    override suspend fun iniciar(contexto: ContextoReporte) {
        // Conserva el borrador restaurado (o lo ya llenado): instruccionConEstado
        // le pasa esos datos a la IA para que no los vuelva a preguntar.
        _reporte.update { it.paraNuevaSesion(contexto) }
        _transcripcion.value = emptyList()

        var intento = 0
        while (intento < MAX_REINTENTOS && _estadoSesion.value !is EstadoSesionVoz.Finalizada) {
            intento++
            _estadoSesion.value = EstadoSesionVoz.Conectando
            try {
                val modelo = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                    modelName = MODELO_LIVE,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        speechConfig = SpeechConfig(voice = Voice(contexto.vozId))
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                    },
                    systemInstruction = content { text(instruccionConEstado(_reporte.value)) },
                    tools = listOf(Tool.functionDeclarations(DECLARACIONES_FUNCIONES)),
                )
                val sesion = modelo.connect()
                _estadoSesion.value = EstadoSesionVoz.Escuchando
                try {
                    // Vuelve enseguida: el audio sigue en segundo plano, por eso
                    // hay que esperar aca antes de cerrar la sesion.
                    sesion.startAudioConversation(
                        functionCallHandler = ::manejarLlamadaFuncion,
                        transcriptHandler = ::manejarTranscripcion,
                        goAwayHandler = {
                            // El servidor avisa que va a cortar la conexion (limite de
                            // duracion de la sesion); el while de arriba reconecta solo.
                        },
                    )
                    while (!sesion.isClosed() && _estadoSesion.value == EstadoSesionVoz.Escuchando) {
                        delay(ESPERA_SONDEO_MS)
                    }
                    // Deja que se escuche la despedida del asistente.
                    if (_estadoSesion.value == EstadoSesionVoz.Finalizada) delay(ESPERA_DESPEDIDA_MS)
                } finally {
                    // Tambien al salir de la pantalla (corrutina cancelada).
                    withContext(NonCancellable) {
                        sesion.stopAudioConversation()
                        sesion.close()
                    }
                }
                if (_estadoSesion.value == EstadoSesionVoz.Inactiva) return
                if (_estadoSesion.value == EstadoSesionVoz.Escuchando) {
                    _estadoSesion.value = EstadoSesionVoz.Error("Se corto la conexion con el asistente de voz")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estadoSesion.value = EstadoSesionVoz.Error(
                    e.message ?: "No se pudo conectar con el asistente de voz",
                )
            }
            if (_estadoSesion.value !is EstadoSesionVoz.Finalizada) delay(ESPERA_RECONEXION_MS)
        }
    }

    override suspend fun detener() {
        _estadoSesion.value = EstadoSesionVoz.Inactiva
    }

    override fun editarCampo(campo: CampoReporte, valor: String) {
        _reporte.update { it.conValor(campo, valor) }
    }

    override fun restaurar(borrador: ReportePrehospitalario) {
        _reporte.value = borrador
    }

    /** [entrada] es lo que dijo el paramedico, [salida] lo que responde la IA
     * (solo uno de los dos llega no-nulo por evento). */
    private fun manejarTranscripcion(entrada: Transcription?, salida: Transcription?) {
        entrada?.text?.let { agregarFragmento(Hablante.PARAMEDICO, it) }
        salida?.text?.let { agregarFragmento(Hablante.ASISTENTE, it) }
    }

    /** La transcripcion llega en pedacitos: se juntan en una sola burbuja
     * mientras hable la misma persona. */
    private fun agregarFragmento(hablante: Hablante, texto: String) {
        val limpio = sinTokensDeControl(texto)
        if (limpio.isBlank()) return
        _transcripcion.update { lista ->
            val ultimo = lista.lastOrNull()
            if (ultimo?.hablante == hablante) {
                lista.dropLast(1) + ultimo.copy(texto = ultimo.texto + limpio)
            } else {
                lista + TurnoTranscripcion(hablante, limpio.trimStart())
            }
        }
    }

    /** El modelo de audio a veces filtra marcas internas como <ctrl46>. */
    private fun sinTokensDeControl(texto: String) = texto.replace(TOKEN_CONTROL, "")

    private fun manejarLlamadaFuncion(llamada: FunctionCallPart): FunctionResponsePart {
        // Queda en el logcat (filtro "ApioVoz") para ver que guardo la IA y que no
        Log.d(TAG, "IA llamo ${llamada.name} ${llamada.args}")
        val respuesta = when (llamada.name) {
            CLAVE_ACTUALIZAR_CAMPO -> {
                val textoCampo = llamada.args["campo"]?.jsonPrimitive?.content?.let(::sinTokensDeControl)
                val campo = textoCampo?.let(CampoReporte::interpretar)
                val valor = llamada.args["valor"]?.jsonPrimitive?.content
                    ?.let { sinTokensDeControl(it).trim() }
                when {
                    campo == null -> campoDesconocido(textoCampo)
                    valor.isNullOrBlank() -> error("Falta el valor para ${campo.clave}; vuelve a llamar con el dato que dijo el paramedico")
                    else -> {
                        _reporte.update { it.conValor(campo, valor) }
                        exito()
                    }
                }
            }
            CLAVE_MARCAR_PENDIENTE -> {
                val textoCampo = llamada.args["campo"]?.jsonPrimitive?.content?.let(::sinTokensDeControl)
                val campo = textoCampo?.let(CampoReporte::interpretar)
                if (campo != null) {
                    _reporte.update { it.conPendiente(campo) }
                    exito()
                } else {
                    campoDesconocido(textoCampo)
                }
            }
            CLAVE_FINALIZAR -> {
                val faltan = _reporte.value.faltantes()
                if (faltan.isEmpty()) {
                    _reporte.update { it.copy(finalizado = true) }
                    _estadoSesion.value = EstadoSesionVoz.Finalizada
                    exito()
                } else {
                    // No se puede cerrar con campos vacios: se le dice a la IA
                    // cuales faltan para que los siga preguntando.
                    JsonObject(
                        mapOf(
                            "ok" to JsonPrimitive(false),
                            "error" to JsonPrimitive("Aun faltan campos; sigue preguntando"),
                            "faltan" to JsonPrimitive(faltan.joinToString(", ") { it.clave }),
                        ),
                    )
                }
            }
            else -> error("Funcion desconocida: ${llamada.name}")
        }
        Log.d(TAG, "respuesta a ${llamada.name}: $respuesta")
        return FunctionResponsePart(llamada.name, respuesta)
    }

    /** Se le dice a la IA cuales son las claves validas para que reintente
     * la llamada en vez de dar el dato por guardado. */
    private fun campoDesconocido(texto: String?) = error(
        "Campo desconocido: \"${texto.orEmpty()}\". Vuelve a llamar usando una de estas claves: " +
            CampoReporte.entries.joinToString(", ") { it.clave },
    )

    private fun exito() = JsonObject(
        mapOf(
            "ok" to JsonPrimitive(true),
            "faltan" to JsonPrimitive(_reporte.value.faltantes().joinToString(", ") { it.clave }),
        ),
    )

    private fun error(mensaje: String) =
        JsonObject(mapOf("ok" to JsonPrimitive(false), "error" to JsonPrimitive(mensaje)))
}
