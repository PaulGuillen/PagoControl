# Monitoreo de pagos en segundo plano

## Análisis y causas

La aplicación mantiene módulos Gradle para `app`, `features:home`, `features:auth`, `session` y `core-platform`. El listener del sistema vive en `app`; el reconocimiento y la persistencia Room pertenecen a Home; Firebase y su adaptador de sesión pertenecen a Auth; TTS y las integraciones Android pertenecen a Platform. El registro ya ocurría fuera de Compose y se mantiene así.

Hallazgos del código anterior:

- `onNotificationPosted()` retornaba inmediatamente con sesión nula, sin distinguir restauración inicial de cierre de sesión. Firebase ya inicializa desde `currentUser`: no se demostró que esta carrera fuera la causa del Redmi, pero faltaba una protección explícita.
- La desconexión solo se registraba; no había solicitud de reconexión ni recuperación de notificaciones activas.
- Room ya tenía deduplicación transaccional mediante `INSERT IGNORE` y clave primaria `(ownerId, id)`. El listener calcula `id` con SHA-256 de `notification.key` y `postTime`; se conserva esa identidad.
- No había detección ni orientación de batería.
- TTS liberaba el motor 15 segundos después del último anuncio solicitado, aunque una ráfaga pudiera seguir en la cola.

Que Yape reciba su notificación no demuestra que Android haya entregado el mismo evento al listener de PagoControl. Las restricciones de HyperOS son una causa compatible con el síntoma y con la mejora observada al elegir «Sin restricciones», pendiente de reproducción en ese dispositivo.

## Comportamiento implementado

La solicitud de excepción de batería usa únicamente el diálogo oficial de Android, sin explicación modal previa. En onboarding aparece después de resolver notificaciones; en Perfil se abre directamente al activar el switch. Rechazarla permite continuar y no genera nuevas solicitudes automáticas. Se conserva la confirmación de advertencia al intentar desactivar la excepción desde Perfil.

### Batería y fabricantes

Se comprueba `PowerManager.isIgnoringBatteryOptimizations()` y, desde API 28, `ActivityManager.isBackgroundRestricted()`. El mínimo actual del proyecto es API 24.

La secuencia de permisos se coordina en `app`, exclusivamente en el onboarding inicial después de Splash: primero se resuelve el diálogo nativo de notificaciones y después se permite lanzar `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Configurar batería no requiere iniciar sesión ni habilitar todavía la lectura de notificaciones. No autoriza el monitoreo: las verificaciones de cuenta, consentimiento y acceso al listener siguen siendo obligatorias para procesar pagos. Ambos diálogos conservan el estilo nativo del dispositivo. La batería se solicita como máximo una vez por instalación y se omite si la excepción ya existe. El intento se guarda antes de abrir el sistema: rechazar o volver de Ajustes no crea un bucle. Las instalaciones que ya completaron el onboarding pueden gestionarla desde el switch de Perfil. Home no dispara este permiso durante la guía de rastreo.

Justificación del permiso de manifiesto: el monitoreo y aviso oportuno de pagos es una función central afectada; sus eventos pertenecen a otras aplicaciones y no pueden reemplazarse por FCM propio. La documentación permite la solicitud directa cuando las restricciones afectan la función central. Esto no equivale a una garantía de aprobación de Google Play ni demuestra que Doze sea la única causa del problema. Fuente: [Android: Doze y excepciones](https://developer.android.com/training/monitoring-device-state/doze-standby).

Si la actividad nativa no está disponible, se intenta la lista estándar de optimización y luego la ficha de la aplicación. Home no muestra una tarjeta de batería; conserva la comprobación y los diagnósticos en `ON_RESUME` mediante `ObserveBackgroundMonitoring`. La configuración visible pertenece a Perfil y al onboarding.

Perfil incluye el switch «Excepción de batería» en Movimientos y respaldo, reutilizando `MonitoringPreferenceRow`. Su estado corresponde a `isIgnoringBatteryOptimizations()`, no a una preferencia simulada. Activarlo solicita la excepción nativa. Al intentar desactivarlo se muestra `MonitoringConfirmationDialog`, con el mismo estilo de las confirmaciones de rastreo y respaldo: advierte que podrían retrasarse o perderse la detección y los avisos con pantalla bloqueada. «Mantener activada» cancela; «Continuar a Ajustes» permite que el usuario retire la excepción en Android. Se vuelve a consultar al regresar. Una acción manual cuenta como decisión para evitar solicitudes automáticas posteriores. Si Android detecta restricción adicional de segundo plano, la fila lo indica aunque la excepción estándar exista. Los textos están en `app/src/main/res/values/strings_battery_preferences.xml` y la integración en `MonitoringPreferencesCard.kt` y `MonitoringPreferencesRoute.kt`.

La familia se obtiene de fabricante y marca; el diálogo muestra también modelo, versión y API. Se reconocen Xiaomi/Redmi/POCO, Huawei/Honor, Samsung, Oppo/Realme/OnePlus, Vivo y Motorola. Las instrucciones usan ajustes públicos y avisan que sus nombres varían; no se lanzan componentes privados del fabricante. Referencias: [Huawei](https://consumer.huawei.com/ca/support/content/en-us00428704/), [Samsung](https://www.samsung.com/us/support/answer/ANS10003442/), [manual HyperOS 2](https://gl123.alsgp0.mi-fds.com/gl123/Generic%20User%20Guide%20for%20HyperOS%202/Generic%20User%20Guide%20for%20HyperOS%202.pdf).

### Listener, sesión y recuperación

- Cola serial de hasta 256 eventos, supervisada y ajena al ciclo de vida de las pantallas. Se registra saturación; no se crea trabajo periódico.
- Si no hay sesión y terminó la restauración inicial, el evento se descarta. Si aún se restaura, se espera hasta tres segundos por la primera respuesta de Firebase; nunca por un futuro inicio de sesión interactivo. Se vuelve a comprobar la cuenta antes de persistir.
- Se mantienen las comprobaciones de consentimiento, origen seleccionado, acceso al listener y propietario. No se consulta Firestore para restaurar el perfil antes de guardar un pago local.
- En desconexión se pide `requestRebind()` únicamente si el acceso continúa habilitado. Hay un límite de una solicitud cada 30 segundos; no hay bucle ni temporizador de reintentos. Home y Perfil pueden pedir recuperación al reanudarse. Android decide cuándo reconecta.
- En conexión se consulta `activeNotifications` en el hilo principal. Android permite esta consulta después de conectarse: [contrato de NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService).
- Solo se recuperan eventos activos de las últimas 24 horas, posteriores al comienzo del período actual de consentimiento. Para instalaciones antiguas sin esa fecha, se establece al primer uso del nuevo flujo, sin importar historial anterior. Desactivar y volver a activar monitoreo inicia un período nuevo.
- Los eventos recuperados usan la misma identidad que los eventos en vivo. Se guardan con reconocimiento habitual, pero no se invoca al notificador: no hay voz ni alertas retrospectivas. La marca `recovered` es transitoria; no requiere migración de Room.
- `onDestroy()` cierra la cola y cancela el alcance. No se reinicia el propio servicio desde destrucción. Una muerte abrupta puede omitir este callback; al reconectar se intenta recuperar lo que siga activo.

### Voz y diagnóstico

Se conserva la política existente de voz para ingresos recientes, preferencias, modo de sonido y No molestar. Se añaden callbacks de inicio, finalización y error de TTS. El motor se libera al finalizar el último anuncio y dispone de un watchdog limitado para motores que no responden.

Los diagnósticos usan estados fijos de conexión, recepción, restauración, recuperación, procesamiento, batería y TTS. No añaden montos, códigos, identidades, claves de notificación ni contenido. En debug se pueden revisar `PaymentMonitoring` y `PagoAnalytics`; en producción se reutiliza el reportero existente. `no_new_automatic_payment` significa que no hubo un nuevo registro automático notificable; también puede corresponder a pendiente, duplicado o fuente deshabilitada, no necesariamente a un fallo.

## Archivos de esta implementación

Rutas bajo `src/main` salvo las pruebas indicadas; los paquetes conservan `com/devpaul/pagocontrol`.

| Módulo y archivos | Motivo |
| --- | --- |
| `app/src/main/AndroidManifest.xml` | Declarar la solicitud de excepción justificada. |
| `app/.../notifications/PaymentNotificationListener.kt` | Cola, sesión, comprobaciones, reconexión, snapshot y diagnóstico. |
| `app/.../notifications/NotificationSessionGate.kt`, `NotificationRecoveryPolicy.kt` | Aislar y probar límites de sesión y recuperación. |
| `app/.../MainGraph.kt`, `notifications/FirstNotificationPermissionRequest.kt`, `FirstBatteryOptimizationRequest.kt` | Limitar la solicitud automática al onboarding inicial y secuenciar los diálogos nativos mediante el resultado del permiso de notificaciones y el ciclo de vida. |
| `app/.../ui/MonitoringPreferencesRoute.kt` | Reconexión al reanudar Perfil; la solicitud de batería pertenece al coordinador común. |
| `session/src/main/kotlin/.../session/AuthRepository.kt` | Contrato explícito de restauración inicial. |
| `features/auth/.../data/datasource/AuthRemoteDataSource.kt`, `remote/FirebaseAuthDataSource.kt` | Publicar finalización y resultado de la primera restauración de Firebase. |
| `features/auth/.../data/repository/FirebaseSessionRepository.kt` | Adaptar el contrato de sesión existente. |
| `features/home/.../domain/entity/PaymentNotification.kt` | Marcar captura recuperada para suprimir alertas. |
| `features/home/.../domain/repository/MonitoringConsentRepository.kt` | Exponer inicio del período recuperable. |
| `features/home/.../data/datasource/local/DataStoreMonitoringConsentRepository.kt` | Persistir el período de consentimiento y migrar instalaciones anteriores. |
| `features/home/.../data/repository/RoomPaymentRepository.kt` | Guardar recuperaciones sin notificador, conservando deduplicación. |
| `features/home/.../ui/home/HomeScreen.kt`, `util/ObserveBackgroundMonitoring.kt` | Diagnóstico y reconexión al reanudar, sin tarjeta de batería en Home. |
| `features/home/src/main/res/values/strings_background_monitoring.xml` | Textos e instrucciones localizables. |
| `core-platform/.../notifications/BackgroundMonitoringSettings.kt` | Estado, preferencias y apertura segura de ajustes públicos. |
| `core-platform/.../notifications/DeviceBatteryPolicy.kt` | Detección por marca/fabricante y condición de solicitud. |
| `core-platform/.../notifications/NotificationListenerConnection.kt` | Autorización y límite de solicitudes de reconexión. |
| `core-platform/.../notifications/MonitoringDiagnostics.kt` | Diagnóstico con estados fijos mediante Timber y analítica existente. |
| `core-platform/.../speech/PaymentVoice.kt` | Seguimiento del progreso y liberación de TTS. |
| `app/src/test/.../notifications/NotificationSessionGateTest.kt`, `NotificationRecoveryPolicyTest.kt` | Espera, timeout, cierre/cambio de cuenta y límites temporales. |
| `core-platform/src/test/.../notifications/DeviceBatteryPolicyTest.kt` | Fabricantes, finalización del primer diálogo, excepción previa y rechazo previo. |
| `features/home/src/androidTest/.../data/sync/NotificationRecoveryStorageTest.kt` | Room real, concurrencia, persistencia, silencio, consentimiento y cierre de sesión. |
| `docs/background-payment-monitoring.md` | Análisis, decisiones y matriz de validación. |

## Validación ejecutada

- 140 pruebas unitarias entre `app`, `core-platform`, `features:auth` y `features:home`: cero fallos y cero errores.
- `:app:assembleDebug`: APK generado correctamente. También compiló `:app:compileDebugAndroidTestKotlin`.
- Una prueba instrumentada en Samsung SM-S916B, Android 16: 20 capturas concurrentes con el mismo ID produjeron un único ingreso sin alertas; al cerrar/reabrir Room se mantuvo la deduplicación; un evento nuevo generó una sola alerta. Revocar consentimiento o cerrar sesión impidió nuevas capturas.
- Los escenarios de 5, 15 y 30 minutos están cubiertos como límites de antigüedad en pruebas unitarias. Esto no es una prueba real de suspensión del dispositivo ni de reproducción audible.

Comandos principales:

```powershell
.\gradlew.bat :app:testDebugUnitTest :core-platform:testDebugUnitTest :features:auth:testDebugUnitTest :features:home:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin
.\gradlew.bat :features:home:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.devpaul.pagocontrol.features.home.data.sync.NotificationRecoveryStorageTest"
```

## Matriz pendiente en el Redmi y otros fabricantes

Usar una instalación de pruebas y notificaciones de prueba; no hacer pagos reales para validar el software. Comprobar por separado entrega al listener, registro local y voz.

| Escenario | Comprobación manual pendiente |
| --- | --- |
| Primer plano y minimizada | Un evento nuevo seleccionado genera un movimiento y, si corresponde, un anuncio. |
| Pantalla bloqueada 5, 15 y 30 minutos | Repetir cada período; revisar registro inmediato y tras desbloquear. |
| Batería optimizada / excepción estándar / Sin restricciones de HyperOS | Registrar cada combinación; no inferir el estado OEM a partir de la excepción estándar. |
| Rechazo del diálogo | Continuar usando la app, volver a Home y reiniciar el proceso: sin solicitudes automáticas repetidas. |
| Retirada de recientes | Comprobar entrega y reconexión según el fabricante. No equivale a forzar detención. |
| Muerte de proceso | Confirmar restauración de cuenta y recuperación silenciosa de notificaciones todavía activas, sin duplicados. |
| Reinicio del teléfono y primer desbloqueo | Comprobar que Android vuelve a enlazar el listener; no se añadió receptor de arranque. |
| Revocar acceso al listener | No pedir reconexión ni guardar nuevos eventos; Home muestra el flujo de permiso existente. |
| Varios pagos consecutivos | IDs distintos se registran; callbacks repetidos del mismo ID no duplican. Escuchar finalización de la cola TTS. |
| Cambio de cuenta y monitoreo pausado | No atribuir eventos en curso a otra cuenta ni importar eventos anteriores al nuevo período de consentimiento. |

## Límites

La excepción de Android no acredita que HyperOS, EMUI u otro fabricante permita inicio automático o ejecución continua. No hay API pública universal para verificar esos controles. Tampoco se garantiza ejecutar después de forzar detención: el usuario debe volver a abrir la app.

La recuperación solo ve notificaciones que Android mantiene activas. No reconstruye las ya descartadas o eliminadas por la app emisora, ni eventos fuera de la ventana o del consentimiento. La cola en memoria no es durable: una muerte antes del commit requiere que el evento siga activo. Los IDs repetidos se deduplican; dos notificaciones recreadas por el emisor con distinta clave/fecha no se pueden equiparar con certeza sin un identificador de operación fiable.

No se añadieron ForegroundService, WorkManager, alarmas de repetición, WakeLock, permisos privilegiados ni APIs privadas. No se cambiaron parsers financieros, esquema Room ni reglas de sincronización. El Redmi 13C/HyperOS 2.0.210.0/Android 15 y los períodos reales de bloqueo siguen pendientes de validación física.
