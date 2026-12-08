# Captura real, permisos y voz

## Un check no es un permiso único

Separa `POST_NOTIFICATIONS`, acceso a `NotificationListenerService`, avisos habilitados en Android, importancia del canal y preferencia de la app por cuenta. La autorización para leer otras apps no autoriza por sí sola a publicar avisos. Conceder un permiso tampoco debe sobrescribir automáticamente una preferencia que el usuario desactivó.

Comprueba el predicado que pinta el control, sus valores iniciales y su actualización al volver de Ajustes o del launcher de permisos. Si hay un dispositivo autorizado, usa lecturas ADB acotadas al paquete y a los campos necesarios; evita imprimir todas las notificaciones o preferencias privadas. Ver un permiso concedido no reproduce un defecto visual. Un callback vacío merece revisión, pero no demuestra por sí solo la causa si el estado se vuelve a consultar al reanudar.

## Incorporar un formato observado

Lee primero la captura y distingue notificación original, vista de revisión y aviso generado por la propia app. Registra como fixture el paquete/título/cuerpo relevantes con nombres y teléfonos sintéticos. Una imagen no demuestra por sí sola cuál es el package del emisor: compruébalo en la captura técnica o en la integración existente.

Comprueba el texto completo antes de decidir dirección o importe. Un título ambiguo no siempre tiene prioridad sobre una frase explícita. Casos observados en PagoControl que sirven como regresiones, no como regla universal para todas las apps:

| Caso | Decisión a validar |
| --- | --- |
| BIM: título «¡Envío exitoso!»; cuerpo «PERSONA DE PRUEBA te envió S/ 1.00» | El cuerpo expresa un ingreso; no descartarlo solo por «envío» en el título |
| BIM: «Has enviado S/ 1.00 a PERSONA DE PRUEBA» | No reconocerlo como ingreso |
| Interbank: «Te plinearon S/ 0.20» | Puede ser ingreso sin remitente; no inventar un nombre |
| Mensaje con importe y saldo disponible | Extraer el importe de operación; evitar usar el saldo como pago |

Mantén la lista de paquetes confiables y las validaciones de importes. Normaliza espacios y acentos sin perder el nombre original que se muestra. Consume el formato de forma suficientemente estricta para no aceptar promociones, solicitudes, operaciones fallidas, monedas distintas o importes ambiguos. Un eslogan solo debe retirarse si es un sufijo conocido del formato.

Revisa toda la cadena: candidato, sugerencia de importe, reconocimiento automático, escritura idempotente, entidad mostrada y aviso. Modificar solo una expresión regular puede dejar un filtro anterior rechazando el evento. Añade negativos cercanos al caso positivo: emisor distinto, frase de salida, cero/negativo, moneda incorrecta y varios importes. Define con el producto qué queda para revisión manual.

## Avisos de voz y evidencia

Emite voz después de persistir una captura o confirmación nueva, no al restaurar historial. Respeta la configuración real del producto sobre antigüedad, cuenta, preferencias, silencio y No molestar. No copies un límite temporal o política de voz de otro proyecto sin verificar su contrato.

Distingue elegibilidad, inicialización de TTS, idioma, solicitud aceptada y reproducción confirmada. Si solo se conoce el retorno de `speak`, registra «en cola»; para afirmar reproducción se necesita evidencia adicional apropiada. Una captura de pantalla prueba avisos visuales, no que el teléfono haya hablado. Un fallo al notificar o hablar no debe revertir el movimiento ya guardado.

Al entregar, separa código/pruebas locales, artefacto generado, versión instalada, evento capturado y voz verificada. No digas que un cambio ya funciona en el teléfono si solo pasó una prueba JVM.
