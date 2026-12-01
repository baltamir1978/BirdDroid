# Glance y LiteRT traen sus reglas.
-keep class org.tensorflow.lite.** { *; }
# Las acciones de los widgets las crea Glance por reflexión (desde AGP 9 R8 ya no guarda el constructor solo).
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
