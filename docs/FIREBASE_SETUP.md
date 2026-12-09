# Firebase y arranque de PagoControl

## Estructura aplicada desde AndroidBase

`app/AndroidApplication` inicializa Timber, `AppAnalytics`, App Check y Koin en ese orden. `AppModule` ensambla los módulos propios de PagoControl. `MainActivity` concentra el tema, las barras del sistema y la creación del controlador de navegación. `MainGraph` ensambla los destinos y observa `AuthSessionViewModel`, que refresca el perfil al volver a primer plano.

La integración conserva los módulos y el diseño de PagoControl. No incorpora los planes de acceso, facturación, currículums ni la comprobación de actualizaciones de CV Free. Google permite iniciar sesión con Credential Manager y Firebase Auth.

El paquete principal de `app` contiene únicamente `AndroidApplication`, `AppModule`, `MainActivity` y `MainGraph`. La carpeta `ui` replica los componentes de AndroidBase con los colores y tipografía de PagoControl: `LogoutConfirmationDialog`, `MainScreenBackHandler`, `ForceUpdateScreen`, `ForceUpdateColors` y `UpdateState`. La pantalla de actualización queda preparada, sin bloquear el arranque ni consultar Play Store hasta implementar ese flujo. Atrás en las cuatro secciones principales solicita confirmar el cierre de sesión; las pantallas secundarias conservan su navegación habitual.

Las integraciones Firebase de Analytics y App Check viven en `core-platform`; `AndroidApplication` solo las configura e inicializa. No se agregan otras carpetas de AndroidBase dentro de `app`.

`features/auth` contiene:

- `domain/entity`: identidad autenticada (`AuthUser`).
- `domain/repository`: contrato de autenticación.
- `domain/usecase`: acceso, registro, recuperación, sesión, perfil y actualización de nombre.
- `domain/exception` y `domain/mapper`: fallos tipados, separados entre validación y operación.
- `data/datasource`: Firebase Auth y el documento `users/{uid}` de Firestore.
- `data/repository`: adaptación de errores de Firebase y puente a los contratos compartidos de `session`.
- `data/security`: límite de tres intentos por acción en quince minutos, persistido como en AndroidBase.
- `ui`: ViewModels conectados a los casos de uso, conservando las pantallas, campos y callbacks de PagoControl.

Los contratos compartidos permiten que Inicio y Perfil usen la sesión sin depender directamente de la feature Auth. Los eventos de Analytics describen operaciones y pantallas, sin correos ni contraseñas; las excepciones se sanitizan antes de enviarlas a Crashlytics. La colección de Analytics y Crashlytics está desactivada en debug y habilitada en release.

## Configuración del proyecto Firebase

`app/google-services.json` corresponde a `com.devpaul.pagocontrol`. La compilación normal lo utiliza con los plugins Google Services y Crashlytics y el BoM de Firebase centralizado en el catálogo.

En Firebase Console:

1. Habilitar Authentication → Email/Password.
2. Crear la base Cloud Firestore.
3. Revisar y publicar las reglas de `firebase/firestore.rules`; cada cuenta solo puede leer y actualizar su propio perfil.
4. Configurar App Check para Android: proveedor debug durante desarrollo y Play Integrity en release. Registrar el token debug antes de exigir App Check en desarrollo.
5. Habilitar Analytics en el proyecto si se van a consultar los eventos de release.

No se publican reglas ni se modifican servicios remotos automáticamente. App Check incluye el proveedor adecuado por variante; su registro y la política de enforcement se gestionan en la consola.

## Comportamiento de autenticación

Login exige correo válido y contraseña no vacía. Registro exige nombre de 2 a 80 caracteres, correo válido, contraseña de al menos ocho caracteres y aceptación del consentimiento que ya muestra la UI. Firebase restaura la sesión del dispositivo; cerrar sesión limpia la navegación autenticada.

El registro completa el nombre y el documento de Firestore antes de publicar la nueva sesión. Si falla esa fase, se cierra la sesión y se permite recuperar la cuenta iniciando sesión otra vez; no se elimina automáticamente la cuenta creada. Las contraseñas no se guardan en DataStore ni en SavedStateHandle.

Recuperación utiliza el enlace de Firebase por correo y confirma el resultado sin revelar si existe una cuenta. Perfil actualiza el nombre en Firebase; el correo autenticado es de solo lectura. Las preferencias de apariencia, notificaciones y valoración siguen siendo locales. Los movimientos capturados se guardan en Room por cuenta y se sincronizan en `users/{uid}/payments`, con revisiones en `users/{uid}/paymentSync/state`. Las categorías, gastos manuales y reglas de suscripciones de Reportes permanecen en DataStore por cuenta y no se sincronizan.

## Pruebas locales con Firebase Emulator Suite

Requiere JDK 21 y Node.js. En una terminal:

```powershell
npx --yes firebase-tools@15.35.0 emulators:start --only auth,firestore --project demo-pagocontrol
```

Compilar para el emulador Android:

```powershell
.\gradlew.bat '-PfirebaseEmulatorHost=10.0.2.2' :app:assembleDebug :app:assembleDebugAndroidTest
```

Esta configuración debug utiliza una instancia Firebase separada con el proyecto `demo-pagocontrol`, sin cuentas ni correos de producción. Auth escucha en 9099 y Firestore en 8080. No se instala App Check ni se recolecta telemetría en esta configuración. Release siempre utiliza la configuración normal.

`AuthHomeFlowTest` y `AccountScreensFlowTest` solo ejecutan operaciones de cuenta con el modo de emuladores habilitado. Sus preparaciones reinician únicamente el contador local de intentos del dispositivo de pruebas para mantener independencia entre casos.

Validación:

```powershell
.\gradlew.bat :features:auth:testDebugUnitTest :core-data:testDebugUnitTest :features:profile:testDebugUnitTest
.\gradlew.bat :app:assembleDebug :app:compileReleaseKotlin :app:lintDebug
```


## Acceso con Google

Google usa el cliente OAuth web generado como `default_web_client_id` desde `app/google-services.json`. Habilitar el proveedor en Firebase Auth y registrar las SHA de los certificados que firman cada distribución. La configuración local validada tiene los clientes Android y web y la SHA-1 de desarrollo. Para Play se deben registrar también los certificados de Play App Signing. El flujo solicita identidad básica, sin acceso al buzón de Gmail. El perfil existente `users/{uid}` se conserva; para un usuario nuevo se crea antes de publicar la sesión. Ante un conflicto de credenciales, usar el método de acceso original; no se fusionan cuentas manualmente sin acreditar ambas identidades.

El acceso admite Google y correo con contraseña. No solicita huella ni muestra ofertas de activación biométrica. La guía de Inicio conserva su flujo normal.

El botón Cerrar sesión de Perfil y Atrás en las secciones principales abren el mismo LogoutConfirmationDialog en MainGraph. La operación se ejecuta solo al confirmar, bloquea envíos duplicados y limpia Firebase Auth y Credential Manager. Cancelar conserva la sesión.

## Aceptación del respaldo y comprobación del proyecto real

Perfil separa Notificaciones (avisos propios), Rastrear transferencias (lectura de las apps elegidas) y Respaldo de información (sincronización). El coach mark abre el permiso del listener de PagoControl y activa el rastreo para la cuenta solicitante al concederse el acceso. El respaldo está activado por defecto cuando la cuenta no tiene una preferencia local guardada; respeta una pausa explícita y exige confirmar un modal para desactivarlo. Las preferencias son locales por cuenta y están excluidas de las transferencias de Android: al reinstalar se vuelve al respaldo activado por defecto. Se pueden recuperar movimientos existentes con el rastreo apagado. El listener conserva la cuenta original para rechazar cambios de sesión durante el procesamiento.

Pausar no borra información ni garantiza cancelar solicitudes ya enviadas. Descartar/excluir no equivale a borrado: se conservan estados para evitar que reaparezcan registros. Los datos de Reportes almacenados en DataStore todavía no tienen respaldo remoto; la información de privacidad lo indica expresamente. Borrar almacenamiento no elimina Firebase. La app todavía necesita un flujo de eliminación de cuenta/datos y una política pública para completar su preparación de publicación; no se presenta esta explicación interna como certificación de cumplimiento de Google Play.

Los backups automáticos y transferencias de Android excluyen la base de movimientos, las preferencias de Reportes/Perfil, credenciales en SharedPreferences y la decisión de consentimiento. No se usa el backup del sistema como un respaldo financiero alternativo no explicado al usuario.

Antes de iniciar una sincronización, el cliente comprueba con el servidor que se rechaza una consulta a una ruta que no puede pertenecer a un UID Firebase válido. Si la consulta se permite, genera `server_rules_unsafe`, conserva la outbox y no descarga ni sube movimientos en ese ciclo. Perfil muestra el bloqueo cuando el respaldo está activado. Esta comprobación detecta una configuración permisiva como la observada; no demuestra que todas las reglas o rutas estén protegidas ni corrige las reglas desplegadas. Supone una consulta adicional por ciclo de sincronización, sin polling nuevo.

`ProductionFirebaseReadOnlyTest` es una comprobación optativa que usa la cuenta ya iniciada en el teléfono. Consulta el servidor con `Source.SERVER`, restaura una muestra de hasta veinte movimientos en una base Room temporal y verifica rechazo de una ruta de otro UID. No crea cuentas, no modifica documentos y no imprime nombres, mensajes ni identificadores. Se omite salvo que se active expresamente:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r -e class com.devpaul.pagocontrol.ProductionFirebaseReadOnlyTest -e verifyProductionFirebase true com.devpaul.pagocontrol.test/androidx.test.runner.AndroidJUnitRunner
```

Si no hay movimientos en el servidor, la prueba no certifica restauración. Una lectura correcta tampoco certifica nuevas escrituras ni App Check con la firma de Play. Para inspeccionar reglas desplegadas o desplegar cambios se necesita una sesión válida de Firebase CLI; no se sustituyen silenciosamente las reglas remotas sin compararlas con las versionadas y probarlas.

En la comprobación realizada desde el teléfono conectado se leyeron y reconstruyeron veinte registros del servidor, pero una consulta a una ruta de otro UID no fue rechazada. No se leyeron registros de otra persona ni se escribieron documentos. La auditoría remota se considera fallida por aislamiento, aunque la lectura/restauración de la cuenta funcionó. Las reglas del repositorio pasaron once pruebas en el emulador, incluida la ruta de comprobación del cliente. La CLI respondió que no estaba autenticada, de modo que no se publicaron reglas remotas. Para cerrar este hallazgo es necesario desplegar las reglas revisadas de `firebase/firestore.rules` y repetir la comprobación; no basta con instalar el bloqueo del cliente.

## Analytics y Crashlytics: patrón de AndroidBase

Se reutilizan `AppAnalytics`, `AnalyticsReporter` y las excepciones sanitizadas de `docs/skills/AndroidBase`, manteniendo las integraciones compartidas en `core-platform`. No hay una segunda plataforma de monitoreo ni colecciones Firestore para telemetría.

| Evento | Uso y parámetros |
| --- | --- |
| `screen_view` | Pantalla de navegación: `screen_name`, `screen_class` |
| `component_view` | Diálogos de Perfil y secciones de Reportes: `component` |
| `ui_click` | Acciones de cada feature: `action` |
| `ui_selection` | Acceso a notificaciones, apariencia y gráfico de reportes: `control`, `option` |
| `operation_result` | Resultado de autenticación, guardados, captura, sincronización, notificación y voz: `operation`, `result` |
| `app_error` | Error clasificado: operación, código, categoría, severidad, tipo original/raíz, etapa y política de recuperación |

Los eventos llevan el contexto `screen_name`. Los valores son nombres de operaciones y estados definidos en código; no se envían consultas de búsqueda, nombres, correos, contraseñas, tokens, importes, identificadores de movimientos ni contenido de notificaciones como parámetros de Analytics. Las cancelaciones normales de coroutines se propagan y no se reportan como errores. Un `TimeoutCancellationException` sí se clasifica como tiempo agotado; no se confunde con abandonar una pantalla o cambiar de cuenta.

Como en AndroidBase, una validación con `AppAnalytics.error(operation, code = ...)` genera un evento, sin crear un incidente de Crashlytics. Las excepciones técnicas manejadas también generan un informe no fatal con el tipo y la pila originales, sin copiar mensaje, causa ni excepciones suprimidas. Los cierres inesperados los captura automáticamente el SDK de Crashlytics; esa captura automática es distinta de los errores sanitizados explícitamente por la app. Se adjuntan las claves `app_environment` y `screen_name`.

### Lectura de errores en producción

`AppAnalytics.error` conserva el contrato de la base y añade clasificación compartida y contexto opcional. Los mensajes de diagnóstico son textos fijos; se inspeccionan los tipos de las causas anidadas sin copiar sus mensajes. El recorrido de causas está limitado y tolera ciclos. Las etiquetas de operación/etapa malformadas se sustituyen por `redacted`; los códigos no reconocidos se clasifican por la excepción en vez de copiar texto arbitrario.

| Campo en Analytics / claves de Crashlytics | Interpretación |
| --- | --- |
| `operation` | Acción concreta: `payment_sync`, `profile_identity`, `confirm_payment`, etc. |
| `error_code` | Causa estable: `permission_denied`, `timeout`, `storage_full`, `network_unreachable`, etc. |
| `error_category` | Familia: red, servicio, autenticación, permisos, almacenamiento, datos, voz o fallo inesperado |
| `error_severity` | Prioridad diagnóstica `warning` o `error`; no sustituye la severidad del incidente del SDK |
| `error_type` / `root_cause_type` | Tipo recibido y tipo más profundo observado; no contienen el mensaje privado |
| `retryability` | Orientación: `transient`, `requires_action` o `unknown`. No implica que se haya programado otro intento |
| `stage` | Etapa explícita cuando el flujo la conoce; `unspecified` cuando no se suministró |
| `attempt` | Intento actual, cuando el flujo lo suministra |
| `retry_scheduled` | Si el control de flujo decidió programar otro intento; ausente si no hay información |
| `error_summary` | Descripción en español, solo en el informe de Crashlytics |
| `recovery_action` | Revisión sugerida en español, solo en el informe de Crashlytics |

Ejemplo de un fallo definitivo de sincronización:

```text
payment_sync [permission_denied]: La operación fue rechazada por permisos insuficientes.
stage = download_payments
error_category = permission
retryability = requires_action
attempt = 1
retry_scheduled = false
```

Para investigarlo, abrir el incidente, revisar las claves, la pila, versión y dispositivo, y contrastar con las reglas desplegadas, sesión y App Check. Un `permission_denied` no demuestra por sí solo cuál de esos controles rechazó la petición.

Las etapas de sincronización distinguen preparación de Room, lectura de revisión remota, descarga, validación, aplicación local, lectura de pendientes, subida y confirmación local. La instrumentación observa el flujo; no cambia sus límites ni condiciones de reintento. Un `IOException` genérico se clasifica `io_failure`: no se etiqueta como ausencia de internet sin evidencia adicional. Los errores de SQLite distinguen espacio agotado, corrupción, restricciones, entrada/salida y fallo general.

Para voz se diferencian motor no disponible (`engine_unavailable`), idioma no disponible (`language_unavailable`) y solicitud rechazada (`speak_rejected`). Estos fallos técnicos generan excepciones controladas con textos fijos para poder verlos también en Crashlytics.

La misma excepción propagada entre capas se registra una sola vez mediante referencias débiles y acotadas a 128 entradas; esto no combina excepciones nuevas con la misma clase. Cada reintento de sincronización mantiene su evento en Analytics; los intentos con otro reintento programado no generan no fatales. Si se agotan los intentos, se registra el fallo técnico final. Las credenciales rechazadas, cuentas deshabilitadas, validaciones y el límite local de acceso quedan como eventos, sin llenar Crashlytics de incidencias esperadas. Authentication reporta en su repositorio; las pantallas registran el resultado sin repetir el mismo error técnico. Perfil conserva el diálogo ante un rechazo remoto sin fabricar una segunda excepción.

La clasificación y deduplicación corresponden a los reportes manejados por la app; no modifican la agrupación ni la captura automática de cierres inesperados del SDK. Los informes conservan la pila del error recibido; la causa raíz se expone por su tipo, sin adjuntar su objeto ni contenido.

Cobertura: arranque, onboarding, Google/correo y recuperación, Inicio, fuentes y permisos, confirmación/descarte, captura del listener, sincronización Firestore, corrección/exclusión de movimientos, guardados de Reportes, Perfil, apariencia, notificaciones locales y fallos de inicialización/envío de voz. El resultado `payment_voice=queued` confirma que el motor aceptó el envío, no que el usuario escuchó el audio.

### Qué habilitar en Firebase

1. En el mismo proyecto de `app/google-services.json`, vincular o habilitar **Google Analytics** desde la configuración de integraciones. No se necesita agregar otra app Android si `com.devpaul.pagocontrol` ya está registrada.
2. Abrir **Crashlytics** y completar la activación para esa app Android. Los SDK de Analytics/Crashlytics y los plugins Google Services/Crashlytics ya están integrados en Gradle; no hace falta agregar otra dependencia ni una colección o regla de Firestore para recibir eventos.
3. Para desglosar parámetros en los informes de Google Analytics, registrar dimensiones personalizadas de ámbito **Evento**: `action`, `control`, `option`, `operation`, `result`, `error_code`, `error_type` y `component`. Usar los nombres de parámetro exactos de la tabla. `screen_name` y `screen_class` corresponden al evento estándar de pantallas. No es necesario crear cada evento manualmente antes de emitirlo.
4. Usar `app_environment` para distinguir el entorno; registrar esa propiedad como dimensión de usuario si se necesita en exploraciones. Configurar alertas de Crashlytics para problemas nuevos y regresiones según los destinatarios del proyecto.
5. Si una futura distribución usa ofuscación, comprobar la subida del archivo de mapeo mediante el plugin de Crashlytics. No se necesita subir símbolos NDK porque esta integración no incorpora el SDK NDK.

Las claves de Crashlytics se adjuntan por informe y no requieren crearlas manualmente en Firebase. Para explorar la nueva clasificación en Analytics, agregar opcionalmente dimensiones de evento `error_category`, `error_severity`, `retryability`, `root_cause_type`, `stage` y `retry_scheduled`. `attempt` puede registrarse como dimensión si se necesita desglosar sus valores; se envía como texto. No registrar `error_summary` ni `recovery_action`: son detalles de Crashlytics, no parámetros del evento.

### Comprobar la recepción

La configuración actual envía datos a Firebase únicamente en **release** y sin emuladores Firebase. En **debug**, `PagoAnalytics` muestra eventos y parámetros en Logcat, pero la colección remota está desactivada. Activar DebugView con ADB no anula esa decisión del código.

Para comprobar Analytics con una compilación release instalada en un dispositivo de pruebas:

```powershell
adb shell setprop debug.firebase.analytics.app com.devpaul.pagocontrol
# Abrir la app, recorrer pantallas y realizar acciones; revisar Analytics > DebugView.
adb shell setprop debug.firebase.analytics.app .none.
```

Para comprobar Crashlytics, seguir el procedimiento oficial de un fallo de prueba en una compilación de pruebas con colección habilitada, fuera del depurador, volver a abrir la app y comprobar la recepción en la consola. No se agregó un botón de crash ni un fallo intencional al producto. Las pruebas unitarias usan un reporter en memoria; no envían incidentes al proyecto real. La compilación y los tests no certifican la recepción remota ni el estado de la consola Firebase.

Referencias oficiales: [eventos y dimensiones](https://firebase.google.com/docs/analytics/android/events), [DebugView](https://firebase.google.com/docs/analytics/debugview), [inicio de Crashlytics](https://firebase.google.com/docs/crashlytics/android/get-started) y [errores no fatales y personalización](https://firebase.google.com/docs/crashlytics/android/customize-crash-reports).
