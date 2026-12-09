# Validación de PagoControl

Fecha: 9 de diciembre de 2026, America/Lima.

## Avisos de Google Play

El mapping local revisado al iniciar la validación relacionaba las clases de la captura con AndroidX:

| Nombre de la captura | Clase original |
| --- | --- |
| `nw0` | `androidx.activity.EdgeToEdgeApi23` |
| `ow0` | `androidx.activity.EdgeToEdgeApi26` |
| `qw0` | `androidx.activity.EdgeToEdgeApi29` |
| `sw0` | `androidx.activity.EdgeToEdgeApi35` |

Las llamadas `setStatusBarColor` y `setNavigationBarColor` señaladas pertenecen a esa biblioteca de compatibilidad. `MainActivity` ya invoca `enableEdgeToEdge()` y adapta el color de los iconos de las barras al tema.

La alerta general sobre borde a borde requiere comprobar también los márgenes reales de las pantallas. Se añadieron pruebas que abren `MainActivity`, renderizan Reportes en claro y oscuro y comparan la altura del contenido con la ventana y los límites del encabezado y del dock con los insets del sistema. Pasaron en Android 13 y Android 16.

Las utilidades oficiales de AndroidX siguen incluyendo los setters de colores en su implementación; también se verificó su presencia en el código fuente de Core 1.19.1 instalado en el proyecto. Referencias: [comportamiento de Android 15](https://developer.android.com/about/versions/15/behavior-changes-15), [implementación de WindowCompat](https://raw.githubusercontent.com/androidx/androidx/androidx-main/core/core/src/main/java/androidx/core/view/WindowCompat.java).

Estas comprobaciones acreditan el comportamiento probado; la desaparición de los avisos depende del análisis que Google Play haga del siguiente AAB. La advertencia de APIs de AndroidX puede persistir.

## Correcciones realizadas durante esta revisión

- Diálogos de confirmación y selector de apps: altura calculada desde `LocalWindowInfo`, usando el tamaño real de la ventana.
- Permiso de rastreo: comprobación de Android 11 antes de usar la pantalla de detalle; Android anteriores conservan la pantalla general de permisos.
- Visibilidad de paquetes: declaraciones `<queries>` en los módulos que consultan servicios o actividades.
- Receptor de simulación de debug: exige `android.permission.DUMP`. No aparece en el manifiesto de release.
- Manifiesto: etiqueta redundante de la actividad retirada; hereda el nombre de la aplicación.
- Captura de notificaciones: retirada una escritura duplicada en Log; se conserva el reporte centralizado del error.
- Actualizaciones de Play: edición de preferencias mediante KTX, conservando la escritura asíncrona.

## Resultados

| Comprobación | Resultado |
| --- | --- |
| Compilación de distribución con R8 y App Bundle | Correcta |
| Lint debug de todos los módulos | Sin errores |
| Lint release de la aplicación | Sin errores |
| Pruebas unitarias JVM | 178 aprobadas |
| Reglas de Firestore en emulador local | 11 aprobadas |
| Pruebas instrumentadas seleccionadas en Android 13, API 33 | 7 aprobadas |
| Pruebas instrumentadas seleccionadas en Android 16, API 36 | 50 aprobadas |
| Regresión final del acceso de rastreo y borde a borde, API 36 | 3 aprobadas |
| Librerías nativas del AAB | 8; alineación ELF mínima de 16.384 bytes |
| Alineación del APK debug | `zipalign -c -P 16 4` correcto |

Las pruebas instrumentadas incluyen acceso de rastreo y coach mark, inicio y apariencia, onboarding, actualización obligatoria, notificaciones, permisos, preferencias, respaldo, reportes, persistencia y migración de movimientos, aislamiento por cuenta y transferencias propias. La selección completa está en los registros de ejecución; las pruebas de borde a borde cubren los límites del encabezado y del dock.

El informe Lint de la aplicación conserva 41 advertencias: 26 sobre versiones disponibles y 15 sobre recursos sin uso. Los informes de módulos también incluyen recomendaciones de estilo, plurales y rendimiento. No equivalen a errores de compilación. Las versiones de dependencias se mantuvieron durante esta validación.

## Reproducción y evidencias

```powershell
.\gradlew.bat lintDebug :app:lintRelease test :app:bundleRelease -x :app:uploadCrashlyticsMappingFileRelease --max-workers=2
```

Las reglas se comprueban con `npm test` dentro de `firebase/rules-tests`; ese script usa el proyecto local `demo-pagocontrol-sync`.

- Informes Lint: `app/build/reports/lint-results-debug.html`, `app/build/reports/lint-results-release.html` y `build/reports/lint-results-debug.html` de cada módulo Android.
- Pruebas JVM: `build/test-results` de cada módulo.
- Resultados instrumentados conservados: `app/build/reports/validation/api33-results.xml`, `api36-results.xml` y `final-regression-results.xml`.
- Bundle: `app/build/outputs/bundle/release/app-release.aab`.

## Alcance pendiente de comprobar en Google Play

- El bundle de validación usa `versionCode = 1`, `versionName = 1.0` y no contiene firma de carga. Para una entrega nueva se necesita un código de versión superior al publicado y generar el AAB firmado con la clave de carga correspondiente.
- La aprobación y los avisos de Play Console deben revisarse después de subir esa nueva entrega.
- La validación local de reglas no acredita qué reglas están desplegadas actualmente en Firebase. El acceso real con Google, Play Integrity y la restauración desde producción requieren probar la versión distribuida con una cuenta autorizada.
- Los dispositivos probados fueron emuladores API 33 y API 36. No se ejecutó una matriz de todos los fabricantes ni de todas las versiones desde el mínimo soportado, API 24; Android 15/API 35 no se probó directamente.
- La prueba del selector que exige Yape, Bim o Interbank instalados no forma parte de las 50 pruebas seleccionadas del emulador.
