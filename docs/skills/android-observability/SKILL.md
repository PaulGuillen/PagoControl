---
name: android-observability
description: Instrumentar Analytics, Crashlytics y logging con contratos estables, errores descriptivos y protección de datos. Usar para medir flujos, diagnosticar fallos o verificar recepción de telemetría.
---

# Instrumentar comportamiento y fallos

## Procedimiento

Si el proyecto incluye AndroidBase o un reporter existente, inspecciona primero sus contratos, consumidores, pruebas y controles de recopilación. Amplía ese patrón; no agregues una segunda plataforma, dependencias o un logger global que reenvíe indiscriminadamente datos privados.

1. Define preguntas operativas antes de eventos: conversión, fallo, duración y abandono. Usa nombres y parámetros de catálogo de cardinalidad acotada.
2. Expón un contrato de reporter sustituible para pruebas. Registra pantalla desde navegación y acciones en un único punto para evitar duplicados.
3. Separa resultado de negocio, validación y excepción técnica. No envíes nombres, correos, documentos, texto libre, tokens ni URLs privadas.
4. Revisa mensajes, causas y excepciones anidadas antes de enviarlas a Crashlytics; conserva información técnica útil sin contenido del usuario.
5. Inicializa logging y reporters de forma coherente, controla recopilación según ambiente y decisiones de privacidad del producto.
6. Define diagnóstico remoto y alertas sobre señales útiles. Un log de envío local no demuestra recepción en Analytics ni registro en Crashlytics.

## Comprobar y entregar

Usa reporter en memoria para contratos y una sesión controlada para verificar recepción remota cuando esté autorizada. Entrega catálogo de eventos, política de privacidad de parámetros y evidencia separada de verificación local/remota.

## Diagnóstico para producción

Para mejorar códigos genéricos, errores anidados, reintentos o reportes duplicados, lee [diagnóstico de producción](references/production-errors.md). Mantén separados el código de causa, la descripción fija, la orientación de recuperación y la decisión real de reintentar. No deduzcas falta de internet de cualquier `IOException`, ni atribuyas `permission_denied` a una regla concreta sin evidencia.

Al explicar Firebase, distingue Crashlytics de los eventos `app_error` en Analytics. Las claves de Crashlytics se adjuntan desde el SDK; las dimensiones personalizadas de Analytics sirven para explorar parámetros. No requieren una colección Firestore. Identifica la variante con recopilación habilitada antes de pedir una prueba remota: activar DebugView no habilita un SDK desactivado por la app. Una consola que detecta la app y espera una falla no prueba recepción de incidentes.
