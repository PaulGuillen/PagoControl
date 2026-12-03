# Mejoras pendientes de PagoControl

Última revisión: 27 de noviembre de 2026.

Este documento es el backlog de referencia para futuras consultas. Las propuestas surgen de revisar el código actual; no implican que deban implementarse todas. Antes de trabajar en un punto, comprobar si ya se resolvió y actualizar su estado aquí.

## Evaluación general

PagoControl ya tiene una base amplia. Mi prioridad sería hacer que cada movimiento sea corregible, que los totales sean confiables y que toda la información acompañe al usuario al cambiar de teléfono. Después añadiría presupuestos y recordatorios, que convierten el historial en una herramienta de uso diario.

Alcance de esta revisión: lectura de código y documentación. No se ejecutó la app ni se verificó el despliegue de Firebase o la recepción de notificaciones en dispositivos reales. «Existente» significa que hay implementación, no que esté validada en producción.

## Lo que ya existe y debemos aprovechar

- Autenticación con correo y contraseña, registro, recuperación y sesión Firebase.
- Interfaz Compose modular, temas claro/oscuro/sistema, onboarding y guía de Inicio.
- Selección de apps a monitorear y captura de notificaciones con persistencia Room.
- Secciones de billeteras y Gmail, revisión de pendientes y descarte.
- Reglas de reconocimiento automático para formatos de Yape, bancos/billeteras y Gmail; identificación de transferencias propias y avisos de posibles duplicados en Gmail.
- Historial compartido mediante `MovementHistoryRepository`; Movimientos permite búsqueda y filtros por canal y mes.
- Reportes que consumen ese historial, categorías personalizadas, gastos manuales y reglas de suscripciones.
- Exportación de reportes a PDF, CSV y Excel.
- Separación de registros por usuario y motor de sincronización Room–Firestore con reintentos y política de conflictos.
- Preferencias de perfil, control de avisos y valoración local.
- Pruebas unitarias e instrumentadas para varios flujos, reconocimiento, almacenamiento, sincronización y exportación.

**Documentación desactualizada:** `README.md` y algunos apartados de `ARCHITECTURE.md` todavía describen Movimientos/Reportes como ilustrativos y los registros como independientes de la cuenta. El código actual ya incorpora historial real, propietario por cuenta y sincronización. Para futuras decisiones, contrastar esos textos con la implementación.

## Prioridad P0: confianza y continuidad de los datos

### PC-01 — Corregir movimientos ya registrados

- [ ] Pendiente.
- **Base actual:** se pueden confirmar pendientes; los gastos manuales de Reportes tienen guardado y eliminación. El contrato del historial capturado solo expone lectura.
- **Mejora:** permitir corregir importe, fecha, descripción y tipo de un movimiento automático o confirmado, excluir un registro erróneo y deshacer una exclusión.
- **Criterio de cierre:** el cambio actualiza Inicio, Movimientos, Reportes y sincronización; conserva el texto original y distingue la corrección del dato capturado. No reaparece el registro excluido al sincronizar.

### PC-02 — Reconciliar una operación recibida por varias fuentes

- [ ] Ampliación pendiente.
- **Base actual:** hay deduplicación de eventos y detección de posibles duplicados en Gmail. Esto no equivale a reconciliar todos los canales.
- **Mejora:** agrupar candidatos por importe, dirección, cercanía temporal y referencia disponible; permitir marcar «misma operación» o «operaciones distintas».
- **Criterio de cierre:** un pago avisado por billetera y correo se contabiliza una sola vez cuando el usuario los vincula. Dos pagos legítimos del mismo importe siguen pudiendo conservarse. No borrar automáticamente coincidencias ambiguas.

### PC-03 — Completar el respaldo de la información financiera

- [ ] Ampliación pendiente.
- **Base actual:** existe sincronización de pagos. `DataStoreReportRepository` guarda localmente por usuario gastos manuales, categorías, asignaciones y reglas de suscripciones.
- **Mejora:** incluir esos datos en la recuperación entre dispositivos y ofrecer un estado de respaldo comprensible: pendientes, último éxito y errores recuperables.
- **Criterio de cierre:** iniciar sesión en otro dispositivo recupera movimientos y personalizaciones sin pérdida ni duplicación; probar también cambios sin conexión y cambios concurrentes. Verificar qué estado de sincronización ya muestra la UI antes de añadir otro.

### PC-04 — Diagnóstico del monitoreo

- [ ] Ampliación pendiente.
- **Base actual:** Inicio comprueba acceso a notificaciones y disponibilidad de Gmail.
- **Mejora:** mostrar última notificación procesada por fuente, estado del servicio y una ayuda para resolver interrupciones de captura.
- **Criterio de cierre:** el usuario identifica permiso revocado, fuente desactivada o falta de actividad sin confundir «sin pagos» con «monitoreo detenido». Validar reinicio, cierre del proceso y restricciones de batería en teléfonos reales.

### PC-05 — Gestión de datos y cuenta

- [ ] Pendiente de diseñar y verificar el alcance actual.
- **Mejora:** dar controles claros para borrar historial local, eliminar datos remotos y solicitar/eliminar la cuenta, explicando el alcance de cada acción. Añadir opciones para ocultar importes o contenido sensible de avisos.
- **Criterio de cierre:** el borrado requiere confirmación, respeta la cuenta activa y se propaga sin que otro dispositivo restaure los datos eliminados. Las preferencias de privacidad se aplican de forma consistente.

## Prioridad P1: utilidad cotidiana

| ID | Estado | Mejora | Resultado esperado |
| --- | --- | --- | --- |
| PC-06 | Pendiente | Presupuestos por mes y categoría | Definir un límite, consultar disponible y recibir avisos configurables al acercarse o superarlo. |
| PC-07 | Pendiente | Vencimientos y recordatorios de pagos | Ampliar las suscripciones existentes con próxima fecha, frecuencia, importe esperado y estado pagado; distinguir proyección de gasto realizado. |
| PC-08 | Ampliación | Registro manual unificado | Aprovechar los gastos manuales actuales para registrar también ingresos y efectivo desde un acceso común; reflejarlos en las pantallas correspondientes. |
| PC-09 | Ampliación | Reglas personales de clasificación | Aplicar categorías por comercio o texto y permitir corregir excepciones; aprovechar categorías y reglas existentes. |
| PC-10 | Pendiente | Metas de ahorro | Establecer objetivo, fecha y aportes; mostrar progreso sin confundir ingreso registrado con dinero disponible para ahorrar. |
| PC-11 | Ampliación | Transferencias propias y devoluciones corregibles | Ampliar el reconocimiento actual con clasificación manual y vínculo entre operaciones; evitar que distorsionen ingresos y gastos. |
| PC-12 | Pendiente | Protección de acceso con biometría | Bloquear la app al volver del fondo, con alternativa segura; el botón visual de huella del login todavía no implementa este flujo. |

## Prioridad P2: comodidad y expansión

| ID | Estado | Mejora | Resultado esperado |
| --- | --- | --- | --- |
| PC-13 | Ampliación | Exportación de movimientos detallados | Mantener los reportes existentes y añadir filas de operaciones con fecha, categoría, canal e importe; útil para revisión y conciliación. |
| PC-14 | Pendiente | Importación de CSV con vista previa | Mapear columnas, validar fechas/importes y resolver duplicados antes de guardar. No requiere conectar cuentas bancarias. |
| PC-15 | Pendiente | Acceso con Google | Completar el proveedor actualmente anunciado en el login y definir cómo vincularlo a una cuenta existente. |
| PC-16 | Ampliación | Búsqueda avanzada | Sumar rango de fechas, importes, categoría y tipo a los filtros actuales; permitir combinar filtros y limpiarlos fácilmente. |
| PC-17 | Pendiente | Widget y acceso rápido | Consultar el resumen o registrar un movimiento desde el inicio del teléfono, con opción de ocultar importes. |
| PC-18 | Pendiente | Varias monedas | Incorporar moneda por movimiento y una política explícita de conversión antes de sumar totales; priorizar solo si hay demanda. |
| PC-19 | Ampliación | Ayuda y comentarios útiles | Aprovechar soporte y valoración actuales para facilitar diagnóstico y envío voluntario de comentarios; la valoración local no constituye envío a soporte o Google Play. |

## Calidad que conviene revisar en cada entrega

- [ ] **Consistencia:** mismo período, cuenta y reglas de inclusión entre historial, gráficos y exportaciones; documentar las diferencias intencionales entre billeteras y correo.
- [ ] **Volumen:** comprobar navegación y consultas con miles de registros; medir antes de decidir paginación o cambios de almacenamiento.
- [ ] **Accesibilidad:** revisar TalkBack, texto grande, contraste, áreas táctiles y gráficos que también se puedan entender con texto.
- [ ] **Reconocimiento:** mantener ejemplos anonimizados de formatos reales, incluidos mensajes truncados, rechazados y ambiguos; añadir pruebas al cambiar reglas.
- [ ] **Sincronización:** comprobar aislamiento entre cuentas, migración de datos antiguos, desconexión, reinstalación y recuperación en un segundo dispositivo.
- [ ] **Documentación:** actualizar README y arquitectura para que reflejen el producto actual y no orienten futuras tareas hacia funciones ya construidas.

Estas son verificaciones pendientes de esta revisión, no afirmaciones de fallos ni de ausencia de pruebas existentes.

## Orden sugerido

1. Actualizar la documentación y validar con datos reales la consistencia entre pantallas.
2. PC-01: corrección de movimientos.
3. PC-02: reconciliación de duplicados entre fuentes.
4. PC-03: respaldo completo y recuperación comprobada.
5. PC-04 y PC-05: diagnóstico y gestión de datos.
6. PC-06 y PC-07: presupuestos y vencimientos.
7. Elegir el resto según uso real y comentarios de usuarios.

## Referencias para retomar el trabajo

- Historial: [`MovementHistoryRepository.kt`](../core-domain/src/main/kotlin/com/devpaul/pagocontrol/domain/MovementHistoryRepository.kt).
- Captura, cuentas e historial: [`RoomPaymentRepository.kt`](../features/home/src/main/java/com/devpaul/pagocontrol/features/home/data/repository/RoomPaymentRepository.kt).
- Sincronización: [`FirestorePaymentSyncRepository.kt`](../features/home/src/main/java/com/devpaul/pagocontrol/features/home/data/repository/FirestorePaymentSyncRepository.kt).
- Personalización local de reportes: [`DataStoreReportRepository.kt`](../core-data/src/main/java/com/devpaul/pagocontrol/data/local/DataStoreReportRepository.kt).
- Reportes e integración: [`ReportsViewModel.kt`](../features/reports/src/main/java/com/devpaul/pagocontrol/features/reports/ui/reports/ReportsViewModel.kt).
- Exportación: [`AndroidReportExporter.kt`](../features/reports/src/main/java/com/devpaul/pagocontrol/features/reports/export/AndroidReportExporter.kt).

Para futuras consultas: «Revisa `docs/MEJORAS_PAGOCONTROL.md` e implementa PC-XX, comprobando primero qué partes ya existen».

Al completar una mejora, marcarla como terminada, registrar fecha y validación realizada, y ajustar los puntos relacionados. Mantener los identificadores PC-XX para conservar la referencia entre conversaciones.
