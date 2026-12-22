package es.altamirano.bird

import es.altamirano.bird.core.Labels
import es.altamirano.bird.data.Detection
import es.altamirano.bird.listen.ListenBus
import es.altamirano.bird.listen.ListenService
import es.altamirano.bird.ui.MainActivity
import es.altamirano.common.jarvis.JarvisLink
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Lo que Jarvis (el asistente) puede pedirle a la app: ponerla a escuchar o pararla, qué está oyendo,
 * qué pájaros ha identificado (el historial) y la ficha de cualquier ave. Ver `JarvisLink` en
 * droid-common: sólo contesta a la app de Jarvis, comprobando su firma.
 *
 * Empezar a escuchar no se puede hacer desde aquí: desde Android 14 el servicio del micrófono sólo
 * arranca con la app delante. Se le devuelve a Jarvis la pantalla que tiene que abrir (`abrir`), que
 * es la misma acción del widget y del acceso directo.
 */
class JarvisDoor : JarvisLink() {
    override val app = "BirdDroid"
    override val about = "Identifica aves por el canto (BirdNET, con el micrófono) y por foto. Sirve para ponerla a escuchar, saber qué pájaro suena o cuáles ha oído Bruno, y para dar la ficha de cualquier ave."

    override val orders = listOf(
        Order("escuchar", "Pone la app a escuchar los pájaros que canten (abre su pantalla: sólo si Bruno tiene Jarvis a la vista). Sigue escuchando con la app minimizada."),
        Order("parar", "Deja de escuchar."),
        Order("oyendo", "Si está escuchando, qué pájaro suena ahora mismo y los identificados en los últimos minutos.", mapOf("minutos" to "cuánto mirar atrás (por defecto 15)")),
        Order(
            "historial", "Los pájaros identificados (por el canto o por foto), los últimos primero, y cuántas especies distintas.",
            mapOf("horas" to "sólo los de las últimas N horas (opcional)", "ave" to "sólo los de esa especie, por cualquier nombre (opcional)", "cuantos" to "máximo (por defecto 15, máx. 50)"),
        ),
        Order(
            "ave", "La ficha de un ave: nombre, nombre científico, otros nombres, el resumen de Wikipedia y si Bruno la ha identificado alguna vez. Vale cualquier nombre (español, popular, inglés o latín).",
            mapOf("nombre" to "el ave por la que pregunta"),
        ),
    )

    override fun run(order: String, args: JSONObject): JSONObject = runBlocking {
        val context = context!!
        val app = context.app
        when (order) {
            "escuchar" ->
                if (ListenBus.state.value.listening) JSONObject().put("ok", true).put("estado", "ya estaba escuchando")
                else JSONObject().put("ok", true).put("abrir", JSONObject().put("accion", MainActivity.ACTION_LISTEN))
                    .put("nota", "pregunta luego con «oyendo» qué ha identificado")
            "parar" -> {
                val was = ListenBus.state.value.listening
                if (was) ListenService.stop(context)
                JSONObject().put("ok", true).put("estado", if (was) "ha dejado de escuchar" else "no estaba escuchando")
            }
            "oyendo" -> {
                val state = ListenBus.state.value
                val since = System.currentTimeMillis() - args.optInt("minutos", 15).coerceIn(1, 240) * 60_000L
                JSONObject().put("escuchando", state.listening)
                    .put("ahora", JSONArray(state.candidates.take(3).map { JSONObject().put("ave", it.name).put("cientifico", it.scientific).put("confianza_pct", pct(it.confidence)) }))
                    .put("recientes", JSONArray(app.history.items.value.filter { !it.photo && it.at >= since }.map(::seen)))
                    .apply { state.error?.let { put("error_de_la_app", it) } }
            }
            "historial" -> {
                val wanted = args.optString("ave").takeIf { it.isNotBlank() }?.let { name -> app.models.search.search(name, 5).map { it.scientific }.toSet() }
                val since = if (args.has("horas")) System.currentTimeMillis() - (args.optDouble("horas", 24.0) * 3_600_000).toLong() else 0L
                val all = app.history.items.value.filter { it.at >= since && (wanted == null || it.scientific in wanted) }
                JSONObject().put("avistamientos", all.size).put("especies_distintas", all.map { it.scientific }.distinct().size)
                    .put("ultimos", JSONArray(all.take(args.optInt("cuantos", 15).coerceIn(1, 50)).map(::seen)))
            }
            "ave" -> bird(app, args.optString("nombre"))
            else -> JSONObject().put("error", "no sé qué es «$order»")
        }
    }

    private suspend fun bird(app: BirdApp, name: String): JSONObject {
        val hits = app.models.search.search(name, 6)
        val hit = hits.firstOrNull() ?: return JSONObject().put("error", "no conozco ningún ave «$name»")
        val wiki = Wikipedia.summary(hit.scientific)
        val mine = app.history.items.value.filter { Labels.binomial(it.scientific) == Labels.binomial(hit.scientific) }
        return JSONObject().put("ave", hit.name).put("cientifico", hit.scientific)
            .apply { hit.alias?.let { put("tambien_llamada", it) } }
            .put("resumen", wiki?.extract ?: JSONObject.NULL).put("wikipedia", wiki?.url ?: JSONObject.NULL)
            .put("identificada_por_bruno", mine.size)
            .apply { mine.firstOrNull()?.let { put("ultima_vez", WHEN.format(Instant.ofEpochMilli(it.at).atZone(ZoneId.systemDefault()))) } }
            // Por si el nombre era ambiguo («carbonero»): las otras que casan.
            .put("otras_que_casan", JSONArray(hits.drop(1).map { it.name }))
    }

    private fun seen(d: Detection) = JSONObject().put("ave", d.name).put("cientifico", d.scientific).put("confianza_pct", pct(d.confidence))
        .put("cuando", WHEN.format(Instant.ofEpochMilli(d.at).atZone(ZoneId.systemDefault()))).put("por", if (d.photo) "foto" else "canto")
        .apply { if (d.alternatives.isNotEmpty()) put("o_quiza", JSONArray(d.alternatives.map { it.name })) }

    private fun pct(x: Double) = (x * 100).roundToInt()

    private companion object {
        val WHEN: DateTimeFormatter = DateTimeFormatter.ofPattern("d/M/yyyy HH:mm")
    }
}
