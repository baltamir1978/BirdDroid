package es.altamirano.bird.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import es.altamirano.bird.R
import es.altamirano.bird.app
import es.altamirano.bird.data.Detection
import es.altamirano.bird.listen.ListenBus
import es.altamirano.bird.listen.ListenService
import es.altamirano.bird.ui.BirdDark
import es.altamirano.bird.ui.BirdLight
import es.altamirano.bird.ui.MainActivity
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

/**
 * Los dos widgets de BirdApp (iOS): «Identificar un ave» (pequeño: un toque abre la app y se pone a
 * escuchar) y «Último pájaro» (mediano: el último identificado, con su foto, y Escuchar / Parar).
 *
 * Empezar a escuchar abre la app: desde Android 14 el servicio del micrófono sólo puede arrancar con
 * la app delante. Parar sí se hace desde el widget, sin abrirla.
 */
private val Colors = ColorProviders(light = BirdLight, dark = BirdDark)
private val Red = ColorProvider(androidx.compose.ui.graphics.Color(0xFFFF3B30))

/** Abrir la app y ponerse a escuchar (lo recoge `MainActivity`). */
private fun listenIntent(c: Context) = Intent(c, MainActivity::class.java).setAction(MainActivity.ACTION_LISTEN)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

class ListenWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val state by ListenBus.state.collectAsState()
            GlanceTheme(colors = Colors) { ListenContent(state.listening) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { GlanceTheme(colors = Colors) { ListenContent(false) } }
    }
}

@Composable
private fun ListenContent(listening: Boolean) {
    val c = LocalContext.current
    // Escuchando, el toque sólo abre la app (ya está escuchando).
    val open = if (listening) actionStartActivity<MainActivity>() else actionStartActivity(listenIntent(c))
    Box(
        GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(20.dp)
            .background(GlanceTheme.colors.primaryContainer).clickable(open),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier.padding(8.dp)) {
            Image(ImageProvider(R.drawable.ic_bird), null, GlanceModifier.size(40.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.primary))
            Spacer(GlanceModifier.height(8.dp))
            Text(c.getString(if (listening) R.string.listening else R.string.widget_listen_label), maxLines = 2,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 13.sp,
                    textAlign = TextAlign.Center))
        }
    }
}

class LastBirdWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val history = context.app.history
        provideContent {
            val items by history.items.collectAsState()
            val state by ListenBus.state.collectAsState()
            GlanceTheme(colors = Colors) { LastBirdContent(items.firstOrNull(), state.listening) }
        }
    }

    /** En el selector de widgets: un petirrojo de ejemplo, no lo último que se oyó. */
    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val name = if (java.util.Locale.getDefault().language == "es") "Petirrojo europeo" else "European Robin"
        val sample = Detection(scientific = "Erithacus rubecula", name = name, confidence = 0.92)
        provideContent { GlanceTheme(colors = Colors) { LastBirdContent(sample, false) } }
    }
}

@Composable
private fun LastBirdContent(d: Detection?, listening: Boolean) {
    val c = LocalContext.current
    val photo by produceState<Bitmap?>(null, d?.imageUrl) { value = d?.imageUrl?.let { loadBitmap(c, it) } }
    Box(
        GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(20.dp)
            .background(GlanceTheme.colors.background).clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(GlanceModifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Photo(photo, 84.dp)
            Spacer(GlanceModifier.width(12.dp))
            Column(GlanceModifier.defaultWeight()) {
                if (d != null) {
                    Text(d.name, maxLines = 2, style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp))
                    Text(d.scientific, maxLines = 1, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontStyle = FontStyle.Italic, fontSize = 12.sp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${(d.confidence * 100).roundToInt()} %", style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp))
                        Text("  " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(d.at)),
                            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp))
                    }
                } else {
                    Text(c.getString(R.string.no_birds_yet), maxLines = 1, style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 15.sp))
                    Text(c.getString(R.string.tap_to_start, c.getString(R.string.tab_listen)), maxLines = 2,
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp))
                }
                Spacer(GlanceModifier.height(8.dp))
                ToggleButton(listening)
            }
        }
    }
}

@Composable
private fun Photo(bitmap: Bitmap?, size: Dp) {
    Box(GlanceModifier.size(size).cornerRadius(16.dp).background(GlanceTheme.colors.primaryContainer), contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(ImageProvider(bitmap), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Image(ImageProvider(R.drawable.ic_bird), null, GlanceModifier.size(size * 0.45f), colorFilter = ColorFilter.tint(GlanceTheme.colors.primary))
    }
}

@Composable
private fun ToggleButton(listening: Boolean) {
    val c = LocalContext.current
    val color = if (listening) Red else GlanceTheme.colors.primary
    Row(
        GlanceModifier.cornerRadius(16.dp).background(GlanceTheme.colors.primaryContainer).padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(if (listening) actionRunCallback<StopListening>() else actionStartActivity(listenIntent(c))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(ImageProvider(if (listening) R.drawable.ic_stop else R.drawable.ic_mic), null, GlanceModifier.size(16.dp), colorFilter = ColorFilter.tint(color))
        Spacer(GlanceModifier.width(6.dp))
        Text(c.getString(if (listening) R.string.stop else R.string.tab_listen),
            style = TextStyle(color = color, fontWeight = FontWeight.Medium, fontSize = 13.sp))
    }
}

/** La foto de Wikipedia del pájaro, pequeña (los widgets tienen un tope de memoria para imágenes). */
private suspend fun loadBitmap(c: Context, url: String): Bitmap? = runCatching {
    val r = c.imageLoader.execute(ImageRequest.Builder(c).data(url).size(256).allowHardware(false).build())
    (r as? SuccessResult)?.drawable?.toBitmap()
}.getOrNull()

class StopListening : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) { ListenService.stop(context) }
}

class ListenWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = ListenWidget() }
class LastBirdWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = LastBirdWidget() }

/** Repinta los dos widgets (al cambiar el último pájaro o empezar/parar de escuchar). */
suspend fun refreshWidgets(c: Context) {
    runCatching { ListenWidget().updateAll(c) }
    runCatching { LastBirdWidget().updateAll(c) }
}


/**
 * Registra en el sistema las vistas previas de los widgets (Android 15 o posterior; antes no
 * existe y el selector enseñaba el hueco de «cargando», en blanco). El sistema limita las
 * llamadas: una vez por versión instalada, y lo que no entre se reintenta en otro arranque.
 */
suspend fun publishWidgetPreviews(c: Context) {
    if (android.os.Build.VERSION.SDK_INT < 35) return
    val prefs = c.getSharedPreferences("widget_previews", Context.MODE_PRIVATE)
    val version = c.packageManager.getPackageInfo(c.packageName, 0).longVersionCode.toInt()
    val manager = androidx.glance.appwidget.GlanceAppWidgetManager(c)
    listOf(ListenWidgetReceiver::class, LastBirdWidgetReceiver::class).forEach { r ->
        val key = r.java.simpleName
        if (prefs.getInt(key, 0) == version) return@forEach
        val ok = runCatching { manager.setWidgetPreviews(r) }.getOrNull() ==
            androidx.glance.appwidget.GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
        if (ok) prefs.edit().putInt(key, version).apply()
    }
}
