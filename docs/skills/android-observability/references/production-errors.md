# Errores útiles para operar una app

Aplica estas decisiones al ampliar el reporter existente. Los nombres siguientes ilustran un contrato; conserva los equivalentes ya usados por el proyecto. No copies todos los campos si el flujo no puede proporcionarlos con certeza.

## Información por incidente

| Dato | Criterio |
| --- | --- |
| Operación | Identificador fijo de la acción, no un ID de documento o dato escrito por el usuario |
| Código y categoría | Causa reconocida: permisos, autenticación, red, almacenamiento, esquema, voz o fallo sin clasificar |
| Resumen | Texto fijo legible para quien investiga; no copiar el mensaje original de la excepción |
| Recuperación | Revisión sugerida; no afirmar que esa revisión ya se hizo o solucionará el caso |
| Tipos original y raíz | Inspeccionar clases sin transportar sus mensajes, causas ni excepciones suprimidas |
| Etapa | Paso conocido del flujo; dejar ausente o sin especificar cuando no se conoce |
| Intento y reintento programado | Tomarlos de la lógica que ejecuta el trabajo; no inferirlos de la clase de excepción |
| Pantalla y entorno | Contexto de navegación y configuración de la variante; un fallo de fondo puede conservar la última pantalla |

Un ejemplo útil es `payment_sync / permission_denied / download_payments / attempt=1 / retry_scheduled=false`. Expresa rechazo de permisos durante la descarga, sin asegurar si lo causaron sesión, reglas o App Check. Una recomendación de reintento no significa que exista un trabajo programado ni ejecución con el proceso muerto.

## Clasificar sin inventar una causa

- Da prioridad a códigos estructurados y confiables del adaptador del proveedor. Mantén el SDK fuera del dominio puro; no agregues dependencias Firebase a un módulo solo para clasificarlo.
- Distingue timeout, DNS/conexión, TLS y servicio no disponible. Un `IOException` sin más evidencia puede ser red o disco: usa una clasificación genérica y la etapa conocida.
- Distingue almacenamiento lleno, corrupción, restricción de SQLite y fallo general cuando el tipo real lo permita. Un error de validación del usuario y un documento remoto incompatible no son la misma situación.
- Conserva causas técnicas específicas dentro de wrappers de sesión/perfil. Recorre cadenas con límite y detección de ciclos; no analices mensajes privados para extraer códigos.
- Ignora la cancelación normal por navegación o cambio de cuenta. Trata un timeout de una operación con plazo explícito según su contrato; no lo pierdas al filtrar toda `CancellationException`.
- En TTS, separa inicialización del motor, disponibilidad del idioma y rechazo de la solicitud. Aceptación en cola no demuestra audio reproducido ni escuchado.

## Responsabilidad y ruido

Elige un punto de reporte técnico por flujo. Si el repositorio ya reporta la excepción y devuelve un resultado tipado, la pantalla puede registrar el resultado sin fabricar otra excepción mediante `check(result == Success)`. Conserva el estado de error y la posibilidad de reintentar en la UI.

Las validaciones y rechazos esperados de negocio normalmente son eventos, no incidentes técnicos. Define esa política según el producto; no ocultes toda excepción de autenticación como si fuera una contraseña incorrecta.

Si varias capas pueden recibir la misma excepción, deduplica su propagación por identidad o correlación técnica segura. Usa memoria acotada y no retengas objetos con mensajes privados indefinidamente. No agrupes todas las excepciones de una clase: perderías ocurrencias independientes. Los límites concretos dependen del proyecto.

En un ciclo con reintentos, conserva la visibilidad de los intentos y evita llenar Crashlytics con incidentes intermedios equivalentes. El fallo final debe seguir siendo reportable, incluso si se reutilizó la misma instancia de excepción. La instrumentación no debe cambiar el algoritmo de sincronización ni sus condiciones de reintento de manera incidental.

## Entrega y comprobación

Prueba con reporter en memoria: sanitización de mensajes/causas/suppressed, timeout frente a cancelación, wrappers, ciclos, duplicados frente a fallos independientes, fallo intermedio frente a final y fallo del propio reporter. Para sincronización, verifica que el diagnóstico de etapa no altera outbox, checkpoints o reanudación.

Adjunta metadatos por excepción cuando el SDK lo permita para evitar que informes concurrentes compartan por accidente claves globales de otra operación. Usa mensajes estables para agrupar y mantén IDs, fechas únicas y contenido personal fuera del título del incidente.

Documenta qué habilitar en la consola, variante y entorno que envían datos, campos disponibles y prueba remota efectivamente realizada. Las claves por incidente no requieren creación manual; registrar dimensiones de Analytics no activa Crashlytics. Confirma los pasos actuales del proveedor al configurar servicios. Referencias oficiales: [Crashlytics Android](https://firebase.google.com/docs/crashlytics/android/customize-crash-reports), [eventos Analytics](https://firebase.google.com/docs/analytics/android/events) y [DebugView](https://firebase.google.com/docs/analytics/debugview).
