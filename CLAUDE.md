# BirdDroid — contexto del repositorio

Versión para Android de **BirdApp** (iOS), escrita **desde cero en Kotlin + Jetpack Compose**. Lo
común a las apps de Android (firma, `versionCode`, secretos, distribución) está en el `CLAUDE.md` de
la carpeta de proyectos; aquí va lo propio de esta.

## Estado (22-dic-2026)

**0.7.2 (22-dic-2026; sin probar en el móvil): puerta para Jarvis.** Bruno: «que pueda ponerla a escuchar o me dé
información de pájaros que le pregunte». `JarvisDoor.kt` (`JarvisLink` de droid-common; ver el `CLAUDE.md` de la
carpeta de proyectos): `escuchar` (devuelve `abrir` con `ACTION_LISTEN`, la acción del widget: Jarvis abre la
pantalla, porque el micrófono no arranca desde el fondo), `parar`, `oyendo` (lo que suena ahora y lo de los
últimos minutos), `historial` (por horas o por especie) y `ave` (la ficha: `SpeciesSearch` + Wikipedia, y si
Bruno la ha identificado). No identifica por foto desde Jarvis.

**0.7.1 (20-dic-2026; sin probar en el móvil): arreglos de la revisión general del código.**
- **Vistas previas de los widgets: en el selector del launcher salían en blanco porque sólo tenían el hueco de «cargando». Cada widget da ahora un `providePreview` con datos de ejemplo y `publishWidgetPreviews` lo registra con `setWidgetPreviews` (Android 15 o posterior; una vez por versión, y lo que el sistema no admita por su límite se reintenta en otro arranque).** «Último pájaro» enseña un petirrojo de ejemplo.
- **El historial sólo se escribe cuando cambia**: mientras cantaba un pájaro se reescribía entero cada ventana (~0,8 s) aunque la detección se fundiera con la que ya había. Y tiene tope: las 5.000 últimas (`MAX_HISTORY`).
- **Micrófono**: un error de lectura (otra app se lo queda) dejaba el bucle girando a tope de CPU; ahora espera 200 ms y, si en 5 s no se arregla, deja de escuchar.
- **Fotos de Wikipedia**: un fallo de red ya no se guarda como «no hay foto» hasta cerrar la app, y la caché es segura entre hilos.
- La posición para el filtro de lugar se pide al sistema cada 30 s, no en cada ventana.
- Sin tocar: con historial, las etiquetas se siguen cargando en el hilo principal al arrancar.

**0.7.0 (1-dic-2026): widgets y accesos directos, como en BirdApp.** APK en `~/Documentos/Software/BirdDroid-0.7.0.apk` y release `v0.7.0`; **en Play (prueba interna) desde la tarde del 1-dic-2026** (el AAB de 88 MB, en trozos de 9 MB juntados en la página: ver la memoria de Claude sobre Play). Bruno: «vamos con widget y acceso directo» (el
modelo ibérico de fotos, descartado: «olvídate»).
- **Widgets** (`widget/Widgets.kt`, Glance): «Identificar un ave» (2×2: pájaro y «Identificar un ave» / «Escuchando…»; un toque
  abre la app y se pone a escuchar) y «Último pájaro» (4×2: el último del historial con su foto de Wikipedia si la tiene
  —Coil, 256 px—, nombre, científico, % y hora, y «Escuchar» / «Parar»). **Empezar abre la app**: desde Android 14 el servicio
  del micrófono no puede arrancar desde segundo plano; **parar** va sin abrirla (`StopListening`, `actionRunCallback`; regla de
  R8 para el constructor en `proguard-rules.pro`). Se repintan desde `BirdApp` al cambiar el último pájaro o empezar/parar
  (`refreshWidgets`), y mientras viven leen `history.items` y `ListenBus.state`. Colores de la app (`BirdLight`/`BirdDark`).
- **Accesos directos** (`res/xml/shortcuts.xml`): Escuchar, Cámara y Galería, con iconos verdes. Mandan a `MainActivity` las
  acciones `ESCUCHAR`/`CAMARA`/`GALERIA` (`MainActivity.ACTION_*`): `Root` cambia de pestaña y sube un contador que
  `ListenScreen` (pide el micrófono si falta) o `PhotoScreen` (cámara, o galería con `ACCESS_MEDIA_LOCATION`) ven una vez.
  El widget usa la misma acción de escuchar.
- Textos en los seis idiomas. Cámara y galería ya no cierran la app si no hay quien las abra (`runCatching`: pasaba en el AVD).
- **Probado en el emulador `prueba`** (depuración): los tres accesos directos registrados (`dumpsys shortcut`), «Escuchar» arranca
  el servicio del micrófono, «Galería» y «Cámara» sin cierres. Los widgets, no (sin escritorio en el AVD). **Sin probar en el móvil.**

**En Google Play desde el 27-nov-2026** (prueba interna, la 0.6.1 sin cambios de código): app dada de
alta ese día en la cuenta «brunoalt» (`es.altamirano.bird`), firma de aplicaciones cambiada a la clave de
siempre (`bird-release.jks`, por PEPK; huella SHA-256 `5B:EB:B4:5F…7B:44` comprobada en la consola), sin
la comprobación del instalador y con la lista de testers «Bruno». El AAB (88 MB) no cabía en la subida del
navegador (10 MB): ver el `CLAUDE.md` de `~/Proyectos`. Las siguientes versiones, igual que las demás apps
(subir `versionCode`, AAB a Play y APK a `~/Documentos/Software`).

**0.6.1 (25-nov-2026): la 0.6.0 no escuchaba.** En el móvil, «El análisis ha fallado: escucha
detenida» a la primera ventana. Las dos salidas del modelo se creaban del mismo tamaño: en
`Array(1) { FloatArray(…shape(it)…) }` el `it` es el índice del array (siempre 0), no el de la
salida, y LiteRT no podía copiar el embebido (1.280) en un hueco de 11.725. En Python no se veía
porque allí se leen las salidas de otra forma. **Ahora hay prueba instrumentada**
(`app/src/androidTest/…/ModelsTest.kt`) con el LiteRT de la app: la versión de depuración lleva
también x86_64 para el emulador (la release sigue sólo arm64), y con el AVD `prueba` arrancado
`./gradlew connectedDebugAndroidTest` carga los dos modelos, mira el Geomodel en Madrid y, si se
deja un audio en `/sdcard/Android/data/es.altamirano.bird/files/robin48.f32` (mono, float32,
48 kHz; con `ffmpeg -i canto.ogg -ac 1 -ar 48000 -f f32le robin48.f32`), lo pasa por el mismo
camino que el micrófono. Con un petirrojo de Wikimedia (XC124862, 12 s): 12 ventanas de 12
«Erithacus rubecula», ~290 ms por ventana en caliente (la primera, ~900) en el emulador del
portátil con 2 hilos. **Probada en el móvil (25-nov-2026):** Bruno mide **menos de 100 ms por ventana**, de sobra para escuchar en directo: V3 se queda y no hace falta volver a V2.4 (la batería escuchando no la ha medido). También confirma que **la pestaña Buscar funciona** (0.5). APK en `~/Documentos/Software/BirdDroid-0.6.1.apk`.

**0.6.0 (25-nov-2026): BirdNET+ V3.** (En el móvil fallaba al analizar: ver la 0.6.1.) Lo pidió Bruno («dale») tras ver que había modelo nuevo: el
plan es medir en el móvil cuánto tarda y cuánta batería gasta escuchando y, si es demasiado,
volver a V2.4 (`git revert` y los modelos viejos en `~/Documentos/Software/ModelosBirdDroid/v2.4`).
- **Modelo**: BirdNET+ V3.0.1 Global 12K, **versión recortada FP16** para móviles (71 MB; una de
  sus tres cabezas), de Zenodo (registro 24362980; la 3.0 del 13-nov daba NaN con silencio).
  11.725 clases (9.788 aves, más insectos, anfibios, mamíferos y 16 sonidos), **Apache 2.0** (V2.4
  era CC BY-NC-SA). En la prueba WABAD de sus autores, AP 0,55 frente a 0,27 de V2.4, pero **unas
  10 veces más cálculo** (1,38 GMAC por segundo de audio). Aquí, en Python con LiteRT y 2 hilos,
  ~100 ms por ventana en el portátil; en el móvil, la pantalla de escuchar enseña los ms de cada
  ventana (`inferenceMs`: con una cada 0,8 s, por encima de ~800 ms no da abasto y se saltan).
- **Entrada**: audio tal cual a **32 kHz** (V2.4: 48 kHz), 3 s = 96.000 muestras; la entrada viene
  como [1, 1] y hay que hacer `resizeInput` antes de usarla. **Salida: probabilidades** (V2.4 daba
  logits) y un segundo tensor con el embebido de 1.280; se busca el de las puntuaciones por tamaño.
  `Scorer` las vuelve a logit para que la sensibilidad siga haciendo lo mismo.
- **El micrófono sigue a 48 kHz** y `Resampler` (`core/`, con pruebas) lo pasa a 32 kHz: pedir
  32 kHz a `AudioRecord` con la fuente UNPROCESSED no lo aceptan todos los móviles, y la caída a
  `MIC` trae la supresión de ruido, que se come los cantos.
- **V3 sí depende del volumen** (V2.4 no): con el audio a 1/10.000 un mirlo bajaba de 0,87 a 0,31.
  Cada ventana se normaliza a pico 0,5 (`Signal.normalized`), y el silencio digital ni se analiza:
  el modelo recortado da 0,25 a algo con silencio puro.
- **Filtro de lugar**: el **Geomodel V3.0.5** (7,7 MB, LiteRT; [lat, lon, semana 1–48] → 14.057
  especies), que va en el zip de Zenodo. El 3.0.4 de GitHub **no sirve**: usa la operación `Erf`
  de TensorFlow (haría falta `tensorflow-lite-select-tf-ops`, decenas de MB). Se casa con el audio
  por nombre científico (~10.900 de 11.725; lo que no tiene queda a 0,5). Es muy tajante (en
  Madrid lo de allí sale > 0,9 y lo de América < 0,001), así que los escalones de whoBIRD suben a
  0,1 / 0,03 / 0,01. Sustituye a `meta_weights.bin` y a su red en Kotlin.
- **Nombres**: del CSV del modelo (36 idiomas), que `Tools/descargar-modelos.sh` convierte en
  `labels3*.txt` (es: el de España si lo hay; pt: el de Portugal). Ahora manda la etiqueta y lo
  completado de Wikidata sólo cubre lo que quede en inglés. Sonidos nuevos traducidos (avión,
  tren, claxon…); los de V2.4 siguen por el historial.
- Comprobado en Python con cantos de Wikimedia: mirlo, petirrojo y pinzón, cada uno el primero en
  la mayoría de las ventanas. 37 pruebas y lint. APK de 98 MB (antes 66). Se aparta de BirdApp
  (iOS), que sigue con V2.4. APK en `~/Documentos/Software/BirdDroid-0.6.0.apk`. **Sin probar en el
  móvil** (no se instala en el emulador: sólo arm64).

**0.5.3 (22-nov-2026): aspecto Material 3 Expressive, como GpsDroid.** Lo pidió Bruno («dale una vuelta al aspecto del resto de apps con este lenguaje de diseño; lo seleccionado debería estar en un verde clarito, no en el mismo gris»). El tema sale de `droid-common` (`ui/Expressive.kt`: `AppTheme` = `MaterialExpressiveTheme` + `MotionScheme.expressive()` + esquinas grandes, y `withBrandSelection`, que pone `secondaryContainer` —chips, indicador de la barra, botones segmentados— en un tono clarito del color de la app). material3 1.5.0-rc01 en todas. Igual que Letras, `secondaryContainer` era el lila por defecto: ahora verde clarito; barra inferior de cristal. APK en `~/Documentos/BirdDroid-0.5.3.apk`. **Sin probar en el móvil.**

**0.5.2 (13-nov-2026): la escucha ya no se queda muda sin avisar.** Si el modelo lanzaba una excepción, el análisis moría callado mientras el micrófono seguía grabando y la cola de audio crecía sin fin; ahora se dice («El análisis ha fallado: escucha detenida», `analysis_failed`) y se para. De paso, el error (también el de «no se pudo abrir el micrófono») **ya no se borra al parar el servicio**: antes `onDestroy` lo quitaba antes de que se viera. La fecha de la foto sale de `TAG_DATETIME_ORIGINAL` (`exifDate` en `core/Core.kt`, con pruebas) en vez de `ExifInterface.dateTimeOriginal`, que es de uso interno de la librería. LiteRT 1.0.1 → 1.4.2 (**comprobar en el móvil que los modelos dan lo mismo**; la 2.x cambia de API y se deja). APK en `~/Documentos/BirdDroid-0.5.2.apk`.

**Común a las cinco apps (13-nov-2026):** dependencias al día (Gradle 9.9.1, AGP 9.5.1 con Kotlin integrado —ya no se aplica `kotlin.android`—, Kotlin 2.4.21, Compose BOM 2026.09, `compileSdk` 37, `targetSdk` 36); **código compartido en `../droid-common`** (aquí: las piezas de modo escritorio; `ui/Adaptive.kt` se queda con el riel y su `gutter`), que hay que tener clonado al lado (`includeBuild` en `settings.gradle.kts`); **CI** en GitHub Actions (`.github/workflows/android.yml`: pruebas, lint y APK de depuración en cada push); `lintDebug` pasa sin errores y forma parte de la comprobación (`./gradlew testDebugUnitTest lintDebug`). `NonObservableLocale` va como aviso: al cambiar el idioma Android recrea la actividad. **Nada de esto está probado en el móvil.**

**0.5.1 (9-nov-2026):** los títulos de las pestañas ya no se montan con la barra de estado. `AdaptiveNavigation` hacía `consumeWindowInsets(padding)` aplicando sólo el margen inferior: la parte de arriba quedaba consumida y el `windowInsetsPadding` siguiente daba 0. Sin probar en el móvil.

**0.5 (9-nov-2026): pestaña Buscar.** Se escribe el nombre con el que se conoce un ave y sale su foto, su descripción y su canto (`SearchScreen` y `SpeciesScreen` en `ui/Main.kt`, `SpeciesSearch` en `core/Core.kt`). Busca en local, sin acentos y con palabras a medias, en el idioma del móvil, español, inglés, latín y los nombres populares de `assets/nombres/es-espana.txt`, que sí va en el repositorio y sale de `Tools/nombres-populares.py` (Anexo:Aves de España de la Wikipedia, modelo de lugar de BirdNET, alias de Wikidata y redirecciones de la Wikipedia en español). Las especies de España salen antes. Ese fichero incluye las ~30 aves de España que BirdNET no tiene (quebrantahuesos, avutarda, alimoche…). Si en local no hay nada, mira qué artículos de aves de la Wikipedia citan ese nombre («pitita» → lavandera blanca). El canto prefiere una grabación de tipo «song». Sin probar en el móvil; el canto tampoco aquí, porque hace falta la clave de xeno-canto.

**0.4 (9-nov-2026): la foto, como en iOS.** Toda foto pasa por una pantalla de encuadre (`ui/Photo.kt`, copia de `PhotoFramingView`) con el pájaro ya seleccionado, y el resultado sale bajo una vista previa de 200 dp (antes quedaba por debajo de la foto, fuera de la pantalla). El recuadro salía negro por usar `BlendMode.Clear` sin capa propia: borraba la ventana. El pájaro se busca solo con AIY Birds en ventanas de 5 tamaños (lado corto reducido a 896 px, parando al llegar a 0,9) y luego **Magic Touch** (`magic_touch.tflite`, 6 MB, con LiteRT tal cual: sin MediaPipe ni Google Play) ciñe el recuadro; un toque recorta por la silueta. El recorte ahora es cuadrado y se reduce promediando (`core/Framing.kt`): con `createScaledBitmap` había aliasing. Comprobado en Python con el mismo flujo: 20 de 20 en pájaros de entre el 50 y el 12 % del encuadre pegados sobre un paisaje. **AIY no sabe si hay pájaro**: ve patos en un coche (0,94) y su clase `None` casi nunca gana, así que su nota sólo sirve para localizar; en una foto sin aves preselecciona algo y da una especie al azar (también en iOS). Sin probar en el móvil.

**0.3.3 (8-nov-2026):** las filas de «Últimas» y del historial muestran fecha y hora, no sólo la hora.

**0.3.2 (8-nov-2026): imágenes y traducciones.** Coil usa ya el cliente con User-Agent propio: `thumb.wikimedia.org` da 403 al de serie de OkHttp, y por eso no salía ninguna foto. Los 11 sonidos de BirdNET (`Labels.NON_SPECIES`: perro, motor, sirena…) se traducen en `res` y no tienen nombre científico, ficha ni canto. Lo que las etiquetas oficiales dejan en inglés (el italiano, casi todo) se completa desde Wikidata en `assets/nombres/<idioma>.txt`, que sí va en el repositorio y sale de `Tools/completar-nombres.py`; en español quedan 80 en inglés, casi todos grillos y ranas de Norteamérica sin nombre común. Los nombres del historial se rehacen al cargar. La interfaz está también en de, fr, it y pt. La barra de estado la reserva `AdaptiveNavigation`, y las listas se borran deslizando a la izquierda. Sin probar en el móvil.

**0.3.1 (6-nov-2026): modo escritorio** — en ventana ancha (modo escritorio, tableta) el contenido se centra a 720 dp con el margen como `contentPadding` (la rueda del ratón desplaza también sobre él), y la actividad no se recrea al redimensionar (`configChanges`). Piezas en `ui/Adaptive.kt`; probado en modo escritorio por Bruno (25-nov-2026: funciona en todas). En ventana ancha la barra inferior pasa a riel a la izquierda (`AdaptiveNavigation`). APK en `~/Documentos/BirdDroid-0.3.1.apk`.

**0.3: compila y pasan 9 pruebas.** APK en `~/Documentos/BirdDroid-0.3.apk` (66 MB, casi todo
modelos; sólo arm64). En el móvil, la 0.2 oía pájaros cerca pero se quedaba en «¿quizá…?». La 0.3:
- **La sensibilidad iba al revés** (también en iOS): se usaba como pendiente de la sigmoide, y con
  el umbral por debajo del 50 % una pendiente mayor exige más. Ahora es como en BirdNET-Analyzer:
  pendiente = 2 − sensibilidad (`Settings.slope`).
- **La ganancia no importa** (con V2.4): BirdNET normalizaba cada ventana (mismo logit con el audio
  a 1/10.000, comprobado en Python). Con V3 sí importa: ver la 0.6.0.
- La captura ya no espera al modelo (antes se analizaba dentro del bucle de lectura con un búfer
  de 1 s y se perdían muestras); el medidor va en dB; Ajustes comparte los últimos 15 s en WAV
  para analizarlos aquí con `Tools/referencia/birdnet_check.py`.

Comprobado aquí, en Python con LiteRT (`Tools/referencia/`):
- **BirdNET completo en TFLite** (FP16, del repo oficial de BirdNET-Analyzer) con audio tal cual,
  48 kHz y 3 s, sin espectrograma: un mirlo de Wikimedia sale «Turdus merula» al 100 %.
- **AIY Birds V1** (Kaggle, 224×224 RGB uint8; salida uint8 con escala 1/256): una foto de mirlo,
  97 %. **Su clase de fondo se llama `None`** (en la conversión de iOS era `__background__`).
- **El filtro por lugar y semana** con `meta_weights.bin` de iOS: correlación 0,9997 con el modelo
  oficial MData de BirdNET; la traducción a Kotlin daba los mismos números (hasta la 0.5; desde la
  0.6, el Geomodel de BirdNET+ V3).

Hecho, traducido de BirdApp: escucha en un servicio de tipo micrófono (ventanas de 3 s cada
0,8 s, puertas de saturación y de señal, paso alto, sigmoide con sensibilidad, filtro suave de
lugar al estilo whoBIRD, suavizado), candidatos y «pensando», historial sin repetir la misma
especie en 10 min, **desempate** cuando el segundo queda al 65 % o más, fotos (galería con
`ACCESS_MEDIA_LOCATION` y `setRequireOriginal`, cámara, compartir desde otra app), encuadre
arrastrando un recuadro, EXIF (sitio y fecha para el filtro), **fusión audio↔foto** (lo oído en
10 min sube y se renormaliza), ficha de Wikipedia, canto de xeno-canto (con clave), ajustes.

Falta: nada. El modelo ibérico de fotos de iOS lo descartó Bruno el 1-dic-2026; widgets y accesos directos, en la 0.7.0. Lo demás, probado por Bruno el 25-nov-2026; si la
ubicación del EXIF llega con fotos compartidas desde Google Fotos no se ha comprobado y Bruno no lo necesita (28-nov-2026).

**Los modelos no van en el repositorio** (decidido el 5-nov-2026; el plan era Git LFS, pero aquí
no había `git-lfs` y se prefirió no instalar binarios de fuera): `Tools/descargar-modelos.sh`
los baja de sus fuentes oficiales a `app/src/main/assets/models/` (en `.gitignore`), y la
compilación avisa si faltan.
**Git LFS descartado del todo el 25-nov-2026** (Bruno): el script y la caché de CI bastan. Por si
alguna fuente desaparece (Kaggle es la más frágil), hay copia de los modelos en
`~/Documentos/Software/ModelosBirdDroid` (Syncthing la lleva a `plex`): si `descargar-modelos.sh`
falla, copiar de ahí a `app/src/main/assets/models/`. Si se cambia de modelo, actualizar la copia.

## La especificación es el original

`../BirdApp` (`github.com/baltamir1978/BirdApp`): leer su `README.md` y su `REVISION.md`. Qué
hace, todo **en el dispositivo**:

- **Identificación por el canto** con BirdNET (GLOBAL_6K V2.4), en directo desde el micrófono y
  también en segundo plano (opcional, con auto-apagado).
- **Identificación por foto** con Google AIY Birds V1 (964 especies), con las especies traducidas a
  la taxonomía de BirdNET.
- **Encuadre manual del ave**: un toque sobre el pájaro lo recorta (segmentación de sujetos) o se
  arrastra un recuadro a mano.
- **Compartir desde la galería** (y otras apps) con el EXIF intacto.
- **Fusión audio↔foto**: al identificar una foto, se prefieren las especies oídas en los últimos
  minutos.
- **Filtro por ubicación y temporada**, con la ubicación y la fecha **del EXIF** en las fotos de la
  galería.
- **Desempate manual** cuando el segundo candidato queda a menos del 35 % del primero.
- Cantos de xeno-canto (clave en Ajustes), ficha con imagen de Wikipedia, historial sin duplicados,
  nombres en muchos idiomas, widgets y ajustes avanzados de detección.

## Cómo se hace en Android

| En iOS | Aquí |
|---|---|
| Core ML | **LiteRT** (antes TensorFlow Lite), **con el runtime empaquetado en la app**, no la versión de Google Play Services (GrapheneOS). BirdNET nació en TFLite: `../BirdApp/_modelos/` ya tiene `BirdNET_classifier_only.tflite` |
| `MelSpectrogramExtractor` + `filterbank1/2.bin` | Dos caminos: el modelo *classifier only* con el espectrograma calculado en Kotlin (como en iOS), o **el modelo completo oficial de BirdNET**, que recibe el audio tal cual (48 kHz, 3 s) y se ahorra el espectrograma. Probar primero el completo |
| `meta_weights.bin` (filtro por lugar y semana) | El modelo de metadatos oficial de BirdNET en TFLite |
| Modelo de fotos en Core ML | Google AIY Birds V1 existe en TFLite (Kaggle) |
| Segmentación de sujetos de Vision | **No ML Kit**: su segmentación de sujetos se descarga por Google Play Services, que GrapheneOS no tiene. Se usa **Magic Touch**, el modelo de MediaPipe Interactive Image Segmenter, directamente con LiteRT: RGB en 0–1 más un cuarto canal con un disco blanco donde se tocó |
| Extensión de compartir `BirdShare` | `intent-filter` con `ACTION_SEND` de `image/*`: mucho más sencillo que en iOS |
| Escucha en segundo plano | Servicio en primer plano de tipo `microphone`, con notificación fija. **Desde Android 14 sólo se puede arrancar con la app delante** |
| WidgetKit + notificaciones Darwin | Glance; el botón de escuchar habla con el servicio |
| App Shortcuts / Siri | Accesos directos de la app |

## Trampas conocidas

- **La ubicación del EXIF viene borrada** salvo que la app tenga `ACCESS_MEDIA_LOCATION` y pida el
  original (`MediaStore.setRequireOriginal`). Con fotos compartidas desde Google Fotos puede llegar
  sin ubicación igualmente: comprobarlo en el móvil, porque el filtro por lugar depende de ello.
- **Los modelos pesan** (71 MB el de BirdNET+ V3): el original recomendaba Git LFS; aquí se bajan con
  `Tools/descargar-modelos.sh` (ver arriba).
- **Licencias**: BirdNET+ V3 y su Geomodel, Apache 2.0 (desde la 0.6; V2.4 era CC BY-NC-SA 4.0).
  Leer su `ACCEPTABLE_USE.txt` del zip de Zenodo si se publica algo.
- **La clave de xeno-canto** en `local.properties` para desarrollo, nunca en el repositorio.
