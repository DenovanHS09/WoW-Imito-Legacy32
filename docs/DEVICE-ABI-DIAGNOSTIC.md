# Diagnóstico de ABI del dispositivo Android

Este diagnóstico permite comprobar desde el propio teléfono si Android declara soporte para `armeabi-v7a`, sin Termux, root ni comandos de consola.

## Uso

1. Ejecutar el workflow **Android Device ABI Diagnostic** desde GitHub Actions.
2. Descargar el artefacto `legacy32-device-abi-diagnostic`.
3. Instalar `Legacy32-Device-ABI-Diagnostic.apk` en el teléfono.
4. Abrir la aplicación y compartir una captura donde se vean las listas de ABI y el resultado para `armeabi-v7a`.

## Qué informa

- Modelo, fabricante, versión y API de Android.
- `Build.SUPPORTED_ABIS`, `Build.SUPPORTED_32_BIT_ABIS` y `Build.SUPPORTED_64_BIT_ABIS`.
- Arquitectura del proceso que ejecuta el diagnóstico.
- Memoria RAM total y disponible aproximada.

## Alcance y límites

La aplicación no necesita bibliotecas nativas, por lo que no queda limitada a ARM32 y puede instalarse también en sistemas Android de 64 bits. El resultado indica lo que Android declara como ABI soportadas; no demuestra por sí solo que Winlator, Box86, Wine o WoW funcionen. La compatibilidad gráfica y la ejecución real se validarán por separado.

No requiere Termux, acceso root ni permisos especiales.
