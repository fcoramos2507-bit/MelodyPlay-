# =========================================================================
#  PROYECTO:     MelodyPlay - Reproductor de Musica Android
#  AUTOR:        Jose Francisco Ramos Espinosa
#  DESCRIPCION:  Reglas de ProGuard (ofuscacion/optimizacion de codigo).
#                Protege las clases del paquete principal de la app.
# =========================================================================

# Mantener todas las clases del paquete de la app
-keep class com.melodyplay.app.** { *; }

# Mantener los metadatos de los modelos de datos (canciones)
-keep class com.melodyplay.app.data.Song { *; }
