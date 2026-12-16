# Prueba de recepcion en Xiaomi (2026-12-16)

Dispositivo conectado por ADB: Xiaomi 23127PN0CG, Android 15.
No es el Redmi 13C de la captura original. No tenia PagoControl ni Yape
instalados al iniciar la prueba. Se instalo PagoControl debug 1.1.4.

## Evidencia observada

Con el permiso de acceso a notificaciones concedido, el listener no aparecia
entre los servicios activos. El registro del sistema mostro:

```text
AutoStartManagerService: MIUILOG- Reject service :Intent {
act=android.service.notification.NotificationListenerService
cmp=com.devpaul.pagocontrol/.notifications.PaymentNotificationListener ... }
NotificationListeners: AutStart Unable to bind notification listener service
```

En la pantalla de Xiaomi `Background autostart`, PagoControl estaba desactivado.
Se activo solo PagoControl y se desactivo/reactivo su permiso de listener para
provocar una nueva conexion. Despues se observo:

```text
PaymentMonitoring: notification_listener: connected
PaymentMonitoring: notification_callback: posted
```

El servicio tambien aparecio activo en `dumpsys activity services`.
Los avisos publicados con `cmd notification post` generaron callbacks con
PagoControl en segundo plano y con la pantalla apagada, incluido otro aviso
posterior. Se dejo inicio automatico y acceso a notificaciones habilitados.

## Alcance y pendientes

La prueba comprueba recepcion de notificaciones reales del sistema (emisor
ADB/shell). No inyecta movimientos en el repositorio. El callback de diagnostico
se emite antes de comprobar sesion, fuente y contenido, solo en debug, y no
incluye datos de la notificacion.

No valida reconocimiento, guardado ni voz de Yape: Yape no estaba instalado y
PagoControl permanecia en la pantalla de inicio de sesion. Tampoco reproduce
esperas largas, reinicios ni el segundo pago del Redmi original. El bloqueo de
inicio automatico es una causa comprobada en este equipo, pero aun no esta
confirmado como causa del incidente original.
