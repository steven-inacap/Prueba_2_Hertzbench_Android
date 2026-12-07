# MonitorIoT — EVA2 TI3V42

Integrante: Steven Stock

Reconstrucción completa basada en el protocolo y estructura descritos en el README público del repositorio. No es una copia byte a byte de los archivos originales no inspeccionados.

## Incluye
- Android Kotlin: login demo, consulta de lectura, control ON/OFF/AUTO, ajuste de umbral, SQLite y cola en memoria.
- ESP32: servidor HTTP `/lectura` y `/cmd`, HMAC-SHA256, checksum XOR y contador anti-repetición.
- Dos escenarios YAML de referencia para Hertzbench.

## Configuración
1. Abre `Android/MonitorIoT` en Android Studio (JDK 17, SDK 35).
2. Cambia `BOARD_BASE_URL` y `HMAC_SECRET` en `app/src/main/java/cl/inacap/monitoriot/Config.kt`.
3. Copia `firmware/secrets.example.h` a `firmware/secrets.h` y configura SSID, contraseña y el mismo secreto HMAC.
4. Compila el APK. Ruta esperada: `Android/MonitorIoT/app/build/outputs/apk/debug/app-debug.apk`.
5. Carga el `.ino` a ESP32 y mira la IP en Serial a 115200.
6. Ajusta `avd`, `board_url`, firmware y APK en el YAML según tu versión de Hertzbench.

Login demo: `demo` / `demo123`.

## Protocolo
`GET /lectura` devuelve `LEC;temperatura;umbral;ON|OFF;checksum`. El checksum es XOR de los bytes ASCII del prefijo anterior, expresado en hexadecimal de dos dígitos.

`GET /cmd?accion=...&n=...&sig=...` firma el texto exacto `CMD;{accion};{n}` con HMAC-SHA256 hexadecimal minúscula. Acciones: `UMBRAL:10..60`, `ACT:ON`, `ACT:OFF`, `ACT:AUTO`.

## Pruebas de seguridad
- Firma incorrecta: HTTP 401.
- Contador repetido o menor: HTTP 409.
- Acción o rango inválido: HTTP 422.
- Comando aceptado: HTTP 200.

## Limitaciones que deben declararse
HTTP no cifra el tráfico. HMAC autentica comandos, pero no aporta confidencialidad. El contador vive en RAM y se reinicia con la placa; para producción debe persistirse en NVS/Preferences. El login es demostrativo. El sensor usa lectura analógica simulada en GPIO34 y debes adaptarlo al sensor real del prototipo.

**No se declara `RESULT: PASS`**: debe obtenerse ejecutando y validando Hertzbench en el equipo real. Los YAML son plantillas y su sintaxis puede requerir adaptación a la versión instalada.
