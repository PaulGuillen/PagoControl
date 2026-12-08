---
name: android-maintenance
description: Planificar actualizaciones, migraciones e incidentes de un proyecto Android multimódulo y Firebase. Usar para evolucionar el stack o resolver regresiones sin perder compatibilidad.
---

# Mantener y evolucionar

## Procedimiento

1. Identifica el problema observado, versiones instaladas y alcance. Consulta notas oficiales de los componentes que cambien; distingue actualización necesaria de limpieza opcional.
2. Para migraciones, registra compatibilidad de toolchain, procesadores, Compose, Firebase y backend. Cambia grupos relacionados en pasos verificables en vez de actualizar todo sin diagnóstico.
3. Versiona esquemas y conserva lectura de datos anteriores mientras existan clientes compatibles. Evita migraciones destructivas sin una estrategia explícita de conservación/recuperación.
4. En incidentes, reproduce con datos controlados, recoge señales sin contenido privado y limita el cambio a la causa. Considera flags y rollout como mitigación cuando existan.
5. Actualiza decisiones de arquitectura, instrucciones de ejecución y ownership cuando cambie el comportamiento real. El código y los builds prevalecen sobre README obsoletos.
6. Retira dependencias y parámetros muertos después de comprobar consumidores, versiones antiguas y configuración remota.

## Comprobar y entregar

Entrega causa o motivación, cambio, pruebas dirigidas y riesgos residuales. Registra migraciones pendientes y compatibilidad de clientes anteriores. Una corrección local no cierra un incidente remoto hasta verificar su entrega y señales de recuperación.

## Documentación y cambios revisables

Si se solicita limpiar comentarios, aplica [comentarios con propósito](../android-modular/SKILL.md#comentarios-con-propósito). Elimina redundancias tras revisar el contexto, conserva motivos e invariantes útiles y comprueba que no cambió la lógica. No confundas documentación operativa del repositorio con comentarios innecesarios del código.

Contrasta afirmaciones antiguas del README con el código actual: aislamiento por cuenta, datos enviados al servidor, personalizaciones locales, formatos reconocidos y límites de voz/telemetría. Actualiza también las guías operativas enlazadas para no dejar instrucciones contradictorias. Conserva UTF-8 y revisa el diff; con PowerShell, no asumas que un script pasado por una tubería preservó los acentos o que un reemplazo textual encontró su destino.

Cuando se soliciten commits, agrupa por responsabilidad y usa el idioma pedido: reconocimiento, presentación de avisos, estilos y documentación pueden ser cambios independientes. Evita incluir APK/AAB, metadatos generados o cambios ajenos mediante un `git add .` indiscriminado. Si también se solicita push, comprueba su resultado y qué quedó sin versionar; no confundas push con despliegue de Firebase o instalación.

Al convertir una corrección en aprendizaje, actualiza la skill responsable y referencias condicionales. Conserva AndroidBase como referencia si ese es su papel; una mejora de instrucciones no autoriza modificar el proyecto de referencia ni instalar skills globalmente. Los ejemplos de una app no se convierten en políticas universales.
