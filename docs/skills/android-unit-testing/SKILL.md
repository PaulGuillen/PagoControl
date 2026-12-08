---
name: android-unit-testing
description: Escribir pruebas unitarias de reglas, ViewModels, mapeos y repositorios Kotlin Android. Usar para validar comportamiento crítico y reproducir errores.
---

# Probar lógica local

## Procedimiento

1. Selecciona invariantes con riesgo real: límites, transiciones, pérdida de datos, autorización local de presentación y concurrencia. Evita pruebas que solo repliquen implementación.
2. Mantén dominio en JVM sin Android. Sustituye repositorios, reloj y servicios por fakes controlados cuando permitan observar comportamiento.
3. Para coroutines, usa `runTest`, scheduler compartido y dispatcher Main de prueba cuando lo requiera el ViewModel. Evita sleeps reales.
4. Verifica estados/resultados y efectos según su contrato. Incluye cancelación, doble solicitud y respuesta fuera de orden cuando importen.
5. En repositorios prueba mapeos corruptos, errores y consistencia; no presentes un fake en memoria como prueba de reglas Firestore desplegadas.
6. Reproduce un bug con un caso que falle antes del cambio cuando sea viable y ejecuta primero el módulo afectado.

## Comprobar y entregar

Ejecuta tareas existentes, por ejemplo `:core-domain:test` o una tarea `test<Variante>UnitTest` confirmada. Reporta comandos, resultado y dependencias externas no cubiertas; amplía el alcance solo si los cambios lo justifican.

## Regresiones de captura y diagnóstico

Para reconocimiento, usa fixtures sintéticos del formato real y negativos próximos: título ambiguo frente a dirección explícita, importe frente a saldo, remitente ausente, paquete ajeno y moneda incorrecta. Verifica los filtros que preceden al reconocedor y el importe que se persiste, no solo una regex aislada.

Para telemetría, prueba que mensajes, causas y excepciones suprimidas privadas no viajan al reporte; que la cancelación normal se ignora y el timeout se conserva; y que deduplicar una excepción propagada no elimina ocurrencias independientes ni el fallo final de reintentos. Un reporter que falla no debe bloquear la acción del usuario. Prueba que añadir diagnóstico de etapa no altera pendientes ni checkpoints.

Al dar cifras, toma tests/fallos/omitidos de los resultados generados, identifica los módulos incluidos y distingue checks reutilizados por Gradle de una prueba remota. Conserva las advertencias de lint en el informe; no las describas como anteriores sin haber comparado una línea base.
