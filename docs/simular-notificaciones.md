# Simular movimientos desde PowerShell

## Diagnosticar una notificacion real que no se registra

Instala la debug actualizada en el dispositivo afectado y ejecuta
`.\scripts\Watch-PaymentMonitoring.ps1` (con `-Serial` si hay varios dispositivos).
El script muestra el modelo conectado y escucha solo etiquetas de diagnostico,
sin nombres, importes ni contenido de pagos. No simula pagos ni modifica ajustes.
Mantenlo abierto antes de reproducir el fallo.

- `yape_event: posted`: el capturador recibio un evento de Yape.
- `group_summary_skipped`: se omite el resumen del grupo; debe llegar tambien el aviso individual.
- `ongoing_skipped`, `session_unavailable` o `source_disabled`: motivo de descarte.
- `wallet_not_candidate`: el contenido no cumple las reglas de una transaccion.
- `yape_recognition: needs_review`: el formato no se reconoce como ingreso automatico.
- `notification_capture: automatic`: se guardo un nuevo pago automatico.
- `notification_listener: disconnected` o `destroyed`: el servicio perdio la conexion o se destruyo.

La ausencia de eventos no demuestra por si sola una restriccion del fabricante:
comprueba dispositivo, version debug, acceso a notificaciones y conexion ADB.
El simulador que se describe abajo omite el capturador Android y no reproduce
una desconexion del servicio.

Requiere la app debug actualizada e instalada, ADB conectado y una sesion iniciada en PagoControl. Para los escenarios de correo, activa **Monitorear Gmail**. Para `yape`, activa **Yape**; para `plin`, activa **Interbank**; para `bim`, activa **Bim** en las fuentes de PagoControl. Estos tres escenarios no requieren Monitorear Gmail.
Desde la carpeta del proyecto:

```powershell
.\scripts\Simulate-Payment.ps1 -Scenario yape -Amount 1.00
.\scripts\Simulate-Payment.ps1 -Scenario plin -Amount 2.00
.\scripts\Simulate-Payment.ps1 -Scenario bim -Amount 3.00
.\scripts\Simulate-Payment.ps1 -Scenario sip -Amount 1.00
.\scripts\Simulate-Payment.ps1 -Scenario bcp -Amount 12.34
.\scripts\Simulate-Payment.ps1 -Scenario steam -Amount 12.34
.\scripts\Simulate-Payment.ps1 -Scenario pair -Amount 27.89
.\scripts\Simulate-Payment.ps1 -Scenario income -Amount 100.00
.\scripts\Simulate-Payment.ps1 -Scenario rejected -Amount 15.00
.\scripts\Simulate-Payment.ps1 -Scenario clear
```

- `yape`: ingreso automatico Yape con remitente "Cliente de prueba"; activa el anuncio "¡Recibiste un pago por Yape!" si las notificaciones y el sonido estan habilitados.
- `plin`: ingreso automatico Plin mediante Interbank; activa el anuncio "¡Recibiste un pago por Plin!" si las notificaciones y el sonido estan habilitados.
- `bim`: ingreso automatico con el formato real "Hola! El [numero] te mando S/[importe]. Ahora tienes S/[saldo] en tu Bim.". Registra solo el importe recibido y anuncia Bim.
- `sip`: ingreso automatico con el formato "Tarjeta de Debito | Recibiste un pago" y "Cliente de prueba te pago S/1.00". Requiere Sip activado como fuente y anuncia "Recibiste un pago por Sip".
- `bcp`: consumo bancario automatico, salvo posible duplicado.
- `steam`: recibo pendiente de confirmar.
- `pair`: BCP automatico y recibo Steam pendiente marcado como posible duplicado.
- `income`: ingreso Interbank automatico, salvo posible duplicado.
- `rejected`: operacion rechazada que no debe registrarse.
- `clear`: retira del balance y de pendientes los datos creados por el simulador, incluso si fueron confirmados. Conserva los movimientos reales.

Los ejemplos de correo llevan fuente `Gmail (prueba)` y los de billeteras, `Yape (prueba)`, `Plin (prueba)` o `Bim (prueba)`. Todos usan identificadores `debug-sim-`. Se mezclan temporalmente con el balance y el grafico: ejecuta `clear` al terminar. Cada ejecucion crea avisos nuevos; repetir el mismo importe en menos de 24 horas puede activar la regla de duplicados. Se usa la fecha actual del celular.

Esto inyecta ejemplos en el mismo repositorio que usa el capturador: prueba reconocimiento, guardado, duplicados, UI y graficos. No envia correos, push de Gmail ni operaciones bancarias, y no prueba la lectura de notificaciones de Android. El receptor solo existe en debug, nunca en release.

Con varios dispositivos, agrega `-Serial <identificador-adb>`.

## Probar la voz de Yape

1. Instala la version debug que incluye el escenario `yape`. Desde la raiz del proyecto, con el celular conectado: `./gradlew.bat :app:installDebug`.
2. Abre PagoControl, inicia sesion y activa Yape en las fuentes.
3. Permite las notificaciones de Android y habilitalas en PagoControl. Comprueba que el canal de movimientos este habilitado.
4. Usa el modo de sonido normal, sube el volumen de notificaciones y desactiva No molestar. El celular debe tener un motor de texto a voz con espanol disponible. Se prioriza una voz femenina cuando el motor la identifica; el resultado depende de las voces instaladas.
5. Ejecuta `.\scripts\Simulate-Payment.ps1 -Scenario yape -Amount 1.00` desde PowerShell en la carpeta del proyecto.
6. Debes ver un ingreso de prueba de S/ 1.00 y escuchar "¡Recibiste un pago por Yape!". El ingreso se registra aun si el sonido esta desactivado. Si repites la prueba, usa otro importe o limpia primero para evitar posibles duplicados.
7. Al terminar, ejecuta `.\scripts\Simulate-Payment.ps1 -Scenario clear` para retirar los datos de prueba del balance y pendientes.

La simulacion no genera una notificacion dentro de la app oficial Yape: inyecta el ejemplo en PagoControl, que registra el ingreso y emite su propio aviso y voz. No mueve dinero. Para comprobar la captura real desde Android se necesita una notificacion autentica de Yape.

## Probar Plin y Bim

Instala la debug actualizada con `.\gradlew.bat :app:installDebug` antes de usar los nuevos escenarios.

### Plin por Interbank

Activa **Interbank** en las fuentes de PagoControl y ejecuta:

```powershell
.\scripts\Simulate-Payment.ps1 -Scenario plin -Amount 2.00
```

Debe aparecer un ingreso automatico de S/ 2.00 y escucharse "¡Recibiste un pago por Plin!", con las mismas condiciones de sonido de Yape.

### Bim

Activa **Bim** (paquete `com.pdp.bim`) en las fuentes de PagoControl y ejecuta:

```powershell
.\scripts\Simulate-Payment.ps1 -Scenario bim -Amount 3.00
```

El simulador reproduce el formato de la captura y lo registra por reconocimiento automatico. El importe recibido se extrae despues de "te mando"; el saldo que aparece despues de "Ahora tienes" no se suma como ingreso. Se acepta el paquete de produccion `com.pdp.bim`, mostrado como **Bim** en PagoControl. Los pendientes anteriores se mantienen para revision manual.

Para probar la eliminacion, mantén presionado el movimiento registrado, pulsa **Eliminar** junto a **Cerrar** y confirma. El balance y los reportes se actualizan automaticamente.

Al terminar, retira los datos de prueba:

```powershell
.\scripts\Simulate-Payment.ps1 -Scenario clear
```

## Nombre de la app en el anuncio

La voz obtiene el nombre de la app instalada a partir del paquete de la notificacion. Usa el nombre instalado, excepto Interbank, que se anuncia siempre como Plin, y los mensajes Plin reconocidos de otros bancos compatibles. Si la app ya no esta disponible, utiliza la fuente guardada con el movimiento.

El anuncio dice "Recibiste un pago por [nombre de la app]". El paquete de Interbank siempre se anuncia como Plin. Para otros bancos compatibles, anuncia Plin cuando reconoce el mensaje como una operacion Plin. Bim se anuncia cuando se confirma un ingreso reciente (hasta 60 segundos desde la notificacion); el formato de ingreso reconocido se registra automaticamente. Los pendientes sin confirmar, egresos, transferencias propias, correos de Gmail y movimientos antiguos no se anuncian. Reconocer el nombre de una app no agrega reglas de registro automatico para sus mensajes.

## Probar Sip

Instala la debug actualizada, agrega **Sip** a las fuentes monitoreadas y ejecuta:

```powershell
.\scripts\Simulate-Payment.ps1 -Scenario sip -Amount 1.00
```

El paquete es `pe.solera.tarjetaoh`, segun la [ficha oficial de Sip en Google Play](https://play.google.com/store/apps/details?id=pe.solera.tarjetaoh). El ejemplo reproduce el formato de ingreso de la captura: titulo "Tarjeta de Debito | Recibiste un pago" y texto "Cliente de prueba te pago S/1.00" (con las tildes correspondientes). Debe sumar S/ 1.00 al balance, actualizar Movimientos y Reportes y anunciar "Recibiste un pago por Sip" si el sonido esta habilitado.

El reconocimiento comprueba paquete, titulo, remitente e importe. Otros formatos quedan para revision. Sip debe estar instalado para seleccionarlo en las fuentes. Limpia los datos de prueba al terminar con `-Scenario clear`.
