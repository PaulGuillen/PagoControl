# 📱 PagoControl

Aplicación Android modular para registrar cobros, revisar movimientos y consultar reportes de ingresos y gastos:

- 💸 Monitoreo de notificaciones de apps seleccionadas, con registro automático de formatos reconocidos de Yape, Bim, Sip y Plin de bancos compatibles.
- 📬 Monitoreo opcional de notificaciones de Gmail, con revisión manual de ingresos y egresos.
- 🧾 Historial por mes y fuente, corrección de movimientos y consulta de registros excluidos.
- 📊 Reportes de flujo, categorías y bancos o billeteras, con detalle de operaciones.
- 🗂️ Clasificación de gastos, registro de gastos manuales y gestión de suscripciones.
- 🔊 Anuncios de cobros mediante el motor de texto a voz del dispositivo.
- 🔐 Inicio de sesión con Google o correo, registro y recuperación de contraseña.
- 🌗 Temas claro, oscuro y del sistema, perfil y preferencias por cuenta.

<br><br>

## 🧭 Tecnologías principales

- **Kotlin**, **Jetpack Compose** y **Material 3** — interfaz declarativa y componentes compartidos.
- **Arquitectura por capas** — presentación, dominio, datos e integraciones de plataforma.
- **MVVM / MVI**, **ViewModel**, **Coroutines** y **Flow** — estado observable y acciones de interfaz.
- **Koin** con **KSP** — inyección de dependencias entre módulos.
- **Navigation Compose** — grafos y rutas tipadas.
- **Room** — historial local de notificaciones y movimientos.
- **DataStore** — preferencias y progreso de las guías de Inicio.
- **Firebase Authentication** y **Cloud Firestore** — acceso, perfil y sincronización del historial por cuenta.
- **Firebase App Check**, **Analytics**, **Crashlytics** y **Timber** — protección de servicios y diagnóstico.
- **Telemetría al estilo AndroidBase** — pantallas, acciones, resultados y errores manejados por feature; excepciones técnicas sanitizadas en Crashlytics. Consulta [la configuración y verificación en Firebase](docs/FIREBASE_SETUP.md#analytics-y-crashlytics-patrón-de-androidbase).
- **NotificationListenerService** y **TextToSpeech** — captura de avisos y anuncios de cobros.
- **Gradle Kotlin DSL** y **buildSrc** — convenciones y dependencias compartidas.

<br><br>

## 🚀 Requisitos para ejecutar el proyecto

- **Android Studio** compatible con el Android Gradle Plugin del proyecto.
- **JDK 25** para el daemon de Gradle, según `gradle/gradle-daemon-jvm.properties`; compilación Java **21**.
- Android SDK con `minSdk 24`, `compileSdk 37` y `targetSdk 37`.
- Emulador o dispositivo con **API 24 (Android 7.0)** o superior.
- Proyecto **Firebase** configurado para `com.devpaul.pagocontrol`, con `google-services.json` en `app/`.
- **Email/Password** y **Google** habilitados en Firebase Authentication; Firestore configurado con sus reglas.
- Para acceder con Google, registrar el **SHA-1 del certificado de firma** usado en cada variante. Si se distribuye con Play App Signing, registrar también el certificado de Google Play.
- Para anunciar cobros, un motor de texto a voz con español disponible en el dispositivo.

Abre el proyecto, sincroniza Gradle y selecciona la variante **debug** para desarrollo.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

Consulta [la configuración de Firebase y sus emuladores](docs/FIREBASE_SETUP.md). Para probar el monitoreo, revisa y acepta la explicación de lectura y respaldo en Inicio, concede el acceso especial de Android y selecciona las fuentes; Gmail se activa por separado desde Correo. Puedes pausar la captura y el respaldo desde «Gestionar lectura y respaldo». El cliente bloquea la sincronización si detecta que el servidor permite consultar una ruta ajena; esto no sustituye desplegar y verificar reglas seguras.

El aviso inicial presenta un resumen con icono y botones compactos; «Ver detalles» despliega la explicación completa. La guía de Inicio pausa animaciones decorativas y evita recalcular el resumen al actualizar sus posiciones. La validación en emulador cubre Billeteras/Correo, gráficos semanales/mensuales y texto grande; las mediciones debug no certifican fluidez en producción.

---

<br><br>

## 🛠️ Estructura de módulos

| Módulo | Propósito |
|--------|-----------|
| `app` | Entrada, grafo principal, integraciones globales y notificaciones locales |
| `features/splash` | Arranque y resolución del destino inicial |
| `features/onboarding` | Presentación inicial en tres pasos |
| `features/auth` | Google, correo, registro y recuperación de contraseña |
| `features/home` | Billeteras, Correo, monitoreo, revisión de avisos y guías |
| `features/movements` | Historial, filtros, correcciones y exclusión de movimientos |
| `features/reports` | Flujo financiero, categorías, canales, gastos y suscripciones |
| `features/profile` | Perfil, apariencia, preferencias, ayuda y privacidad |
| `core-domain` | Modelos, contratos de repositorios y reglas de negocio |
| `core-data` | Repositorios, Room, DataStore y acceso a servicios de datos |
| `core-designsystem` | Tema, colores, marca y componentes Compose compartidos |
| `core-platform` | Integraciones Android, voz y utilidades comunes |
| `session` | Contratos y modelos de sesión |
| `navigation` | Rutas tipadas entre funcionalidades |
| `buildSrc` | Plugins de convención y configuración Gradle compartida |

---

<br><br>

## 🎨 Diseño y demostración

Capturas de la interfaz actual, organizadas por flujo en **modo claro (día)** y **modo oscuro (noche)**. Todas se muestran con una altura de **380 px**, igual que en la guía de CvFree, y fueron tomadas en el mismo emulador. Los nombres, correos e importes son datos de ejemplo para la documentación.

### 🚀 Inicio y bienvenida

Splash con fondo crema en modo claro y fondo oscuro adaptado al tema. La introducción presenta el registro de cobros, la privacidad y la consulta de movimientos; permite avanzar u omitirla.

**Modo claro**

<p align="center">
<img height="380" alt="Splash de PagoControl en modo claro" src="docs/screenshots/splash-claro.png" />
<img height="380" alt="Onboarding: registro de cobros en modo claro" src="docs/screenshots/onboarding-1-claro.png" />
<img height="380" alt="Onboarding: privacidad en modo claro" src="docs/screenshots/onboarding-2-claro.png" />
<img height="380" alt="Onboarding: claridad y control en modo claro" src="docs/screenshots/onboarding-3-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Splash de PagoControl en modo oscuro" src="docs/screenshots/splash-oscuro.png" />
<img height="380" alt="Onboarding: registro de cobros en modo oscuro" src="docs/screenshots/onboarding-1-oscuro.png" />
<img height="380" alt="Onboarding: privacidad en modo oscuro" src="docs/screenshots/onboarding-2-oscuro.png" />
<img height="380" alt="Onboarding: claridad y control en modo oscuro" src="docs/screenshots/onboarding-3-oscuro.png" />
</p>

### 🔐 Acceso y seguridad

Inicio de sesión con Google o correo, creación de cuenta y recuperación de contraseña. La confirmación de recuperación mantiene el flujo dentro de la aplicación.

**Modo claro**

<p align="center">
<img height="380" alt="Inicio de sesión en modo claro" src="docs/screenshots/login-claro.png" />
<img height="380" alt="Crear cuenta en modo claro" src="docs/screenshots/registro-claro.png" />
<img height="380" alt="Recuperar contraseña en modo claro" src="docs/screenshots/recuperar-claro.png" />
<img height="380" alt="Confirmación de recuperación en modo claro" src="docs/screenshots/recuperar-enviado-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Inicio de sesión en modo oscuro" src="docs/screenshots/login-oscuro.png" />
<img height="380" alt="Crear cuenta en modo oscuro" src="docs/screenshots/registro-oscuro.png" />
<img height="380" alt="Recuperar contraseña en modo oscuro" src="docs/screenshots/recuperar-oscuro.png" />
<img height="380" alt="Confirmación de recuperación en modo oscuro" src="docs/screenshots/recuperar-enviado-oscuro.png" />
</p>

### 🏠 Inicio y monitoreo

Billeteras muestra los cobros recibidos; Correo separa los ingresos y egresos registrados desde avisos de Gmail. La guía explica los controles de cada sección. El acceso especial a notificaciones se gestiona desde Inicio.

**Modo claro**

<p align="center">
<img height="380" alt="Inicio: billeteras digitales en modo claro" src="docs/screenshots/inicio-billeteras-claro.png" />
<img height="380" alt="Inicio: correo en modo claro" src="docs/screenshots/inicio-correo-claro.png" />
<img height="380" alt="Guía de Inicio en modo claro" src="docs/screenshots/guia-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Inicio: billeteras digitales en modo oscuro" src="docs/screenshots/inicio-billeteras-oscuro.png" />
<img height="380" alt="Inicio: correo en modo oscuro" src="docs/screenshots/inicio-correo-oscuro.png" />
<img height="380" alt="Guía de Inicio en modo oscuro" src="docs/screenshots/guia-oscuro.png" />
</p>

### 🧾 Movimientos e historial

Consulta por mes y fuente, balances mensuales y operaciones agrupadas por fecha. «Ver todos» abre el historial completo; la edición permite corregir o excluir un registro. «Excluidos» se inicia desmarcado y permite revisar los registros apartados.

**Modo claro**

<p align="center">
<img height="380" alt="Resumen de Movimientos en modo claro" src="docs/screenshots/movimientos-claro.png" />
<img height="380" alt="Historial completo en modo claro" src="docs/screenshots/historial-claro.png" />
<img height="380" alt="Corregir o excluir un movimiento en modo claro" src="docs/screenshots/editar-movimiento-claro.png" />
<img height="380" alt="Filtro de movimientos excluidos en modo claro" src="docs/screenshots/excluidos-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Resumen de Movimientos en modo oscuro" src="docs/screenshots/movimientos-oscuro.png" />
<img height="380" alt="Historial completo en modo oscuro" src="docs/screenshots/historial-oscuro.png" />
<img height="380" alt="Corregir o excluir un movimiento en modo oscuro" src="docs/screenshots/editar-movimiento-oscuro.png" />
<img height="380" alt="Filtro de movimientos excluidos en modo oscuro" src="docs/screenshots/excluidos-oscuro.png" />
</p>

### 📊 Reportes financieros

Explora el flujo de ingresos y egresos, la distribución de gastos por categoría y las operaciones por banco o billetera. Los reportes se calculan a partir del historial registrado y los gastos manuales.

**Modo claro**

<p align="center">
<img height="380" alt="Reporte de flujo en modo claro" src="docs/screenshots/reportes-claro.png" />
<img height="380" alt="Reporte por categorías en modo claro" src="docs/screenshots/reportes-categorias-claro.png" />
<img height="380" alt="Reporte por bancos y billeteras en modo claro" src="docs/screenshots/reportes-canales-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Reporte de flujo en modo oscuro" src="docs/screenshots/reportes-oscuro.png" />
<img height="380" alt="Reporte por categorías en modo oscuro" src="docs/screenshots/reportes-categorias-oscuro.png" />
<img height="380" alt="Reporte por bancos y billeteras en modo oscuro" src="docs/screenshots/reportes-canales-oscuro.png" />
</p>

### 🗓️ Detalle, periodos y suscripciones

Abre el detalle desde los gráficos, cambia el mes y consulta la sección de suscripciones. Reportes también permite clasificar gastos y gestionar registros manuales. El flujo de exportación PDF, Excel y CSV fue retirado.

**Modo claro**

<p align="center">
<img height="380" alt="Detalle del flujo financiero en modo claro" src="docs/screenshots/reporte-detalle-claro.png" />
<img height="380" alt="Selección del mes del reporte en modo claro" src="docs/screenshots/reporte-mes-claro.png" />
<img height="380" alt="Resumen de suscripciones en modo claro" src="docs/screenshots/suscripciones-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Detalle del flujo financiero en modo oscuro" src="docs/screenshots/reporte-detalle-oscuro.png" />
<img height="380" alt="Selección del mes del reporte en modo oscuro" src="docs/screenshots/reporte-mes-oscuro.png" />
<img height="380" alt="Resumen de suscripciones en modo oscuro" src="docs/screenshots/suscripciones-oscuro.png" />
</p>

### ⚙️ Perfil y apariencia

Consulta y edita tu identidad, cambia entre apariencia del sistema, clara u oscura y accede a las preferencias y al cierre de sesión.

**Modo claro**

<p align="center">
<img height="380" alt="Perfil y preferencias en modo claro" src="docs/screenshots/perfil-claro.png" />
<img height="380" alt="Selector de apariencia en modo claro" src="docs/screenshots/apariencia-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Perfil y preferencias en modo oscuro" src="docs/screenshots/perfil-oscuro.png" />
<img height="380" alt="Selector de apariencia en modo oscuro" src="docs/screenshots/apariencia-oscuro.png" />
</p>

### 🛟 Ayuda y privacidad

Consulta las preguntas frecuentes y el alcance del tratamiento de información desde Perfil.

**Modo claro**

<p align="center">
<img height="380" alt="Ayuda y preguntas frecuentes en modo claro" src="docs/screenshots/ayuda-claro.png" />
<img height="380" alt="Privacidad e información de datos en modo claro" src="docs/screenshots/privacidad-claro.png" />
</p>

**Modo oscuro**

<p align="center">
<img height="380" alt="Ayuda y preguntas frecuentes en modo oscuro" src="docs/screenshots/ayuda-oscuro.png" />
<img height="380" alt="Privacidad e información de datos en modo oscuro" src="docs/screenshots/privacidad-oscuro.png" />
</p>

### 🗺️ Mapa de navegación

| Flujo | Recorrido |
|-------|-----------|
| Primera apertura | Splash → Onboarding → Iniciar sesión o Crear cuenta |
| Acceso | Google o correo → Inicio; recuperación → confirmación → volver al acceso |
| Configurar monitoreo | Inicio → conceder acceso a notificaciones → seleccionar apps; Correo → activar Gmail |
| Revisar avisos | Inicio → pendientes → confirmar importe y dirección o descartar |
| Consultar movimientos | Movimientos → mes y fuente → Ver todos → detalle, corrección o exclusión |
| Consultar reportes | Reportes → Flujo / Categorías / Bancos y billeteras → detalle de operaciones |
| Gestionar gastos | Reportes → Clasificar gastos / Suscripciones → registros y configuración |
| Preferencias | Perfil → editar identidad / apariencia / notificaciones / ayuda / privacidad |
| Cerrar sesión | Perfil o acción Atrás de las secciones principales → confirmación → acceso |

### 🎬 Video de funcionalidades

_Video pendiente de agregar._

<br><br>

## 🔎 Alcance de los datos y del monitoreo

- **Billeteras y Correo mantienen fuentes y totales separados.** El resumen de cobros de Billeteras representa ingresos registrados, no el saldo de una cuenta bancaria.
- Los formatos reconocidos de Yape, Bim, Sip y Plin se registran automáticamente; los demás requieren revisión. Bim admite «te envió S/» incluso bajo el título «¡Envío exitoso!». Interbank admite «Te plinearon S/» sin nombre del remitente. El monitoreo depende de las notificaciones que Android entregue.
- Gmail se monitorea a través de sus **notificaciones nuevas**: no se conecta al buzón mediante OAuth, no se consulta la API de Gmail y no se importa correo antiguo.
- El historial se guarda primero en **Room, separado por cuenta**, y se sincroniza con **Cloud Firestore** en `users/{uid}/payments`, con revisiones en `users/{uid}/paymentSync/state`. Se conservan fuente, paquete, título y texto originales, fecha, importes, estado, correcciones y exclusiones para reconstruir la presentación local. No se guardan solo totales: también se sincroniza el contenido de las notificaciones capturadas. Las preferencias de apariencia y notificaciones permanecen locales.
- Desactivar una fuente detiene capturas futuras y conserva sus registros. La deduplicación del mismo evento no reconcilia una operación recibida desde distintas apps.

Consulta [el flujo detallado de notificaciones](docs/NOTIFICATION_FLOW.md) y [la simulación de pagos para desarrollo](docs/simular-notificaciones.md).

Las categorías, gastos manuales y reglas de suscripciones de Reportes se guardan en DataStore por cuenta y todavía no se sincronizan con Firestore. Restaurar el historial permite reconstruir los movimientos, pero no restaura esas personalizaciones.

### Avisos y colores de billeteras

Los ingresos registrados recientes pueden anunciarse con «¡Recibiste un pago por …!». Interbank se anuncia como Plin. La voz depende de permisos y preferencias, del motor de voz en español, del modo de sonido normal y de que No molestar permita interrupciones; los avisos de más de un minuto no se anuncian. Las etiquetas de Bim usan violeta y las de Sip celeste oscuro en Inicio y Movimientos.

### Alcance de la validación para producción

La sincronización implementa aislamiento por usuario, escrituras pendientes, revisiones y recuperación al volver a abrir la app o recuperar conexión. Tener el código y pruebas locales no confirma que Firebase de producción esté recibiendo datos. Antes de publicar, comprobar reglas desplegadas, App Check/Play Integrity con la firma de distribución y una prueba real de subida y restauración en otro dispositivo. Las pruebas con emuladores Firebase requieren su configuración específica y no prueban el entorno productivo.

## 🧪 Validación y capturas

```powershell
.\gradlew.bat :features:home:testDebugUnitTest :app:testDebugUnitTest :core-designsystem:testDebugUnitTest :features:movements:testDebugUnitTest :features:reports:testDebugUnitTest
.\gradlew.bat :app:compileReleaseKotlin :app:lintDebug
```

Las capturas se generan con `ReadmeScreenshotsTest`, que renderiza las pantallas reales con datos sintéticos en un emulador dedicado. Consulta [cómo regenerarlas](docs/screenshots/README.md).

<br><br>

## Autor ✒️

* **Paul Guillen Acuña** - *Mi Repositorio* - [PaulGuillen](https://github.com/PaulGuillen?tab=repositories)
