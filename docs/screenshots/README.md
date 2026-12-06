# Capturas del README

Las imágenes de esta carpeta muestran las pantallas Compose de PagoControl con datos sintéticos. No contienen movimientos, correos ni cuentas reales. El generador no autentica usuarios ni escribe en los repositorios de producción.

Se utiliza un emulador Pixel 7 con resolución de **1080 × 2400 px** para ambos temas. El README las presenta con `height="380"`, manteniendo sus proporciones. Se captura la pantalla completa para incluir también los diálogos de Android y Compose.

## Regenerar

Inicia un emulador dedicado y comprueba su identificador con `adb devices`. Los comandos siguientes usan `emulator-5554`; cámbialo si tu emulador tiene otro identificador. No ejecutes este flujo sobre un teléfono personal: instala la aplicación de desarrollo y su paquete de instrumentación.

Desde la raíz del proyecto, con `adb` disponible en el PATH:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -e class com.devpaul.pagocontrol.ReadmeScreenshotsTest com.devpaul.pagocontrol.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5554 pull /sdcard/Android/data/com.devpaul.pagocontrol/files/readme-screenshots/. docs/screenshots
```

Comprueba que la instrumentación termine con `OK (1 test)` y revisa las imágenes antes de publicarlas. El archivo [ReadmeScreenshotsTest.kt](../../app/src/androidTest/java/com/devpaul/pagocontrol/ReadmeScreenshotsTest.kt) define los estados de ejemplo, los nombres y el recorrido de captura. Los sufijos `-claro` y `-oscuro` forman pares de la misma pantalla.

Al actualizar el diseño, regenera ambos temas. Conserva `height="380"` en los elementos `<img>` del README principal para mantener el tamaño de la guía de referencia.
