# APPJugger — Aplicación Android de Arbitraje y Estadísticas de Jugger

Aplicación nativa para Android (Kotlin + Jetpack Compose + Room) diseñada para arbitrar partidos de Jugger de forma confiable sin cortes de audio ni pérdida de datos.

## Funcionalidades incluidas
- **Contador de piedras sin desfase (drift-free):** usa reloj monotónico (`SystemClock.elapsedRealtime()`) dentro de un `ForegroundService` con `WakeLock` parcial para que no se detenga ni se silencie al apagar la pantalla.
- **Pitido de baja latencia:** reproduce tonos generados con `SoundPool` en cada piedra, tono de alerta en las últimas 5 piedras y tono de fin de mitad.
- **Equipos y jugadores:** gestión local (SQLite/Room) de equipos con color y listas de jugadores (nombre, dorsal, rol).
- **Validación por firma del capitán:** lienzo táctil obligatorio para que el capitán de cada equipo firme la lista de jugadores presentes antes de iniciar el partido.
- **Marcador en vivo:** registro de puntos para ambos equipos, pausa automática opcional al anotar, bloqueo táctil anti-accidentes y botón de deshacer.
- **Reporte PDF automático:** al finalizar el partido genera y comparte un PDF con el marcador final, las alineaciones, las **firmas digitales de ambos capitanes**, el detalle cronológico de cuántas piedras se jugaron entre cada punto y el **promedio de piedras por punto de cada equipo**.

## Cómo compilar y ejecutar en Android
1. Instala **Android Studio** (incluye el JDK 17 y el Android SDK 35).
2. Abre la carpeta `APPJugger` en Android Studio (`File -> Open`).
3. Espera a que termine **Gradle Sync** (descargará las dependencias automáticamente).
4. Conecta tu celular Android por USB (con Depuración USB activada) o crea un emulador, y pulsa **Run ▶**.
5. Para generar el APK instalable: `Build -> Build Bundle(s) / APK(s) -> Build APK(s)`.
