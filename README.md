<p align="center"><img src="docs/icono.png" width="96" alt="Icono de BirdDroid"></p>

<h1 align="center">BirdDroid</h1>

<p align="center"><b>Identifica aves por su canto y por foto, con todos los modelos en el móvil</b></p>

<p align="center"><img alt="versión: 0.7.1" src="https://img.shields.io/badge/versi%C3%B3n-0.7.1-2E7D32"> <img alt="Android: 12+" src="https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white"> <img alt="GrapheneOS: sin Google" src="https://img.shields.io/badge/GrapheneOS-sin%20Google-1A73E8"> <img alt="Kotlin: Compose" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white"></p>

<p align="center">
  <img src="docs/capturas/birddroid-escuchar.webp" width="220" alt="Escuchar y últimas identificaciones">
  <img src="docs/capturas/birddroid-ficha.webp" width="220" alt="Ficha de un ave">
</p>

Es la versión para Android de [BirdApp](https://github.com/baltamir1978/BirdApp) (iOS), escrita desde cero en Kotlin + Jetpack Compose. Funciona sin conexión y sin Google Play (GrapheneOS): BirdNET+ y LiteRT van dentro de la app. Se reparte por Google Play (prueba interna) y como APK firmado.

## Descargar

El APK firmado de la última versión está en **[Releases](../../releases/latest)**: se descarga y se abre en el móvil.

El APK de Releases va **sin la clave de xeno-canto**: para oír los cantos de referencia, pon la tuya en Ajustes (gratis en [xeno-canto.org](https://xeno-canto.org)). Identificar por canto y por foto funciona igual.

## Qué hace

- **Por el canto** con BirdNET+ V3 (11.725 clases: aves, también insectos, anfibios y mamíferos), en directo y también con la app minimizada. La pantalla dice cuánto tarda el modelo en cada ventana.
  Mientras escucha, un pájaro en el centro se llena de verde con el volumen, como en BirdApp. Si
  el micrófono o el modelo fallan, lo dice y deja de escuchar.
- **Por foto** con Google AIY Birds V1, con las especies pasadas a la taxonomía de BirdNET. La app busca el pájaro en la foto; con un toque se recorta por su silueta (MediaPipe Magic Touch) y también se puede arrastrar un recuadro.
- **Filtro por lugar y temporada** con el Geomodel de BirdNET+, con el sitio y la fecha **del EXIF** en las fotos.
- **Fusión**: al identificar una foto, se prefieren las especies oídas hace poco.
- **Desempate**: si el segundo candidato queda cerca del primero, pregunta.
- **Buscar** un ave por su nombre, también el popular («lavandera», «pajarita de las nieves»): foto, descripción y canto.
- Historial (se borra deslizando a la izquierda), ficha de Wikipedia y canto de xeno-canto.
- **Widgets**: «Identificar un ave» (un toque abre la app y se pone a escuchar) y «Último pájaro» (el último identificado, con su foto, y un botón para escuchar o parar).
- **Accesos directos** (pulsación larga en el icono): Escuchar, Cámara y Galería.
- **Idiomas**: interfaz en español, inglés, alemán, francés, italiano y portugués, con los nombres
  de las especies y los sonidos (sirena, tren…) en cada idioma.

## Compatible con Jarvis

La app tiene una puerta para [Jarvis](https://github.com/baltamir1978/droid-common) (un asistente personal): desde él se puede ponerla a escuchar o pararla, saber qué pájaro suena, repasar lo identificado y pedir la ficha de cualquier ave. Es un proveedor de contenido (`JarvisDoor`, sobre `JarvisLink` de droid-common) que sólo contesta a la app del asistente, comprobando su firma; sin ella instalada no hace nada.

## Compilar

```sh
Tools/instalar-entorno.sh       # JDK 17, Android SDK y Gradle en ~/Android, sin sudo
Tools/descargar-modelos.sh      # ~90 MB de modelos (no están en el repositorio)
./gradlew testDebugUnitTest lintDebug assembleRelease
./gradlew connectedDebugAndroidTest   # los modelos con el LiteRT de la app, en un emulador x86_64
```

Hace falta clonar también [droid-common](https://github.com/baltamir1978/droid-common) **en la
carpeta de al lado** (`../droid-common`): el código que comparten las apps de Android, que Gradle
incluye desde ahí. En cada push, GitHub Actions pasa las pruebas y el lint
(`.github/workflows/android.yml`).

Los nombres que las etiquetas de BirdNET dejan en inglés se completan en
`app/src/main/assets/nombres/`, que sí está en el repositorio. Para regenerarlos desde Wikidata:
`python3 Tools/completar-nombres.py`.

## Licencias

BirdNET+ V3 y su Geomodel: Apache 2.0 (Cornell Lab of Ornithology y TU Chemnitz). Google AIY Birds V1: Apache 2.0. Wikipedia: CC BY-SA. Wikidata: CC0. xeno-canto: según cada grabación.
