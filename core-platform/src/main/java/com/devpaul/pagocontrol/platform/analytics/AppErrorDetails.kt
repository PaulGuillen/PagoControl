package com.devpaul.pagocontrol.platform.analytics

import android.content.ActivityNotFoundException
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.TimeoutException
import javax.net.ssl.SSLException
import kotlinx.coroutines.TimeoutCancellationException

/** Only fixed identifiers belong in operation/stage; never pass notification or account data. */
data class ErrorContext(
    val stage: String = "unspecified",
    val attempt: Int? = null,
    val retryScheduled: Boolean? = null,
    val flowId: String? = null,
    val provider: String? = null,
    val profileState: String? = null,
    val elapsedMs: Long? = null,
)

data class AppErrorDetails(
    val operation: String,
    val code: String,
    val category: String,
    val severity: String,
    val summary: String,
    val recovery: String,
    val retryability: String,
    val errorType: String,
    val rootCauseType: String,
    val screen: String,
    val context: ErrorContext,
) {
    fun parameters(): Map<String, String> = buildMap {
        put("operation", operation)
        put("error_code", code)
        put("error_category", category)
        put("error_severity", severity)
        put("retryability", retryability)
        put("error_type", errorType)
        put("root_cause_type", rootCauseType)
        put("screen_name", screen)
        put("stage", context.stage)
        context.flowId?.let { put("flow_id", it) }
        context.provider?.let { put("auth_provider", it) }
        context.profileState?.let { put("profile_state", it) }
        context.elapsedMs?.let { put("elapsed_ms", it.toString()) }
        context.attempt?.let { put("attempt", it.toString()) }
        context.retryScheduled?.let { put("retry_scheduled", it.toString()) }
    }
}

private enum class ErrorReason(
    val code: String,
    val category: String,
    val summary: String,
    val recovery: String,
    val retryability: String = "requires_action",
    val severity: String = "error",
) {
    NETWORK("network_unreachable", "network", "No se pudo establecer comunicación con el servicio.", "Comprobar conexión y DNS; reintentar al recuperar conectividad.", "transient", "warning"),
    TIMEOUT("timeout", "network", "La operación superó el tiempo de espera.", "Comprobar conectividad y latencia; reintentar con espera progresiva.", "transient", "warning"),
    TLS("secure_connection_failed", "network", "Falló la conexión segura con el servicio.", "Revisar certificados, fecha del dispositivo y configuración de red."),
    UNAVAILABLE("service_unavailable", "service", "El servicio remoto no está disponible temporalmente.", "Reintentar con espera progresiva y revisar el estado del servicio.", "transient", "warning"),
    PERMISSION("permission_denied", "permission", "La operación fue rechazada por permisos insuficientes.", "Revisar permisos Android o, para Firebase, sesión, reglas y App Check. El código no identifica por sí solo cuál de ellos falló."),
    UNSAFE_RULES("server_rules_unsafe", "security", "El servidor permitió consultar una ruta que no pertenece a la cuenta autenticada.", "Detener el respaldo y publicar reglas de aislamiento por UID; volver a verificar antes de reanudar."),
    AUTH("authentication_required", "authentication", "La operación requiere una sesión válida.", "Restaurar o renovar la sesión antes de reintentar."),
    CREDENTIALS("invalid_credentials", "authentication", "Las credenciales fueron rechazadas.", "Solicitar al usuario revisar sus credenciales o recuperar el acceso.", severity = "warning"),
    DISABLED("user_disabled", "authentication", "La cuenta está deshabilitada.", "Revisar el estado de la cuenta en Firebase Authentication."),
    PROFILE("profile_incomplete", "authentication", "No se pudo completar o recuperar el perfil autenticado.", "Revisar la etapa de creación/lectura del perfil, reglas y conectividad."),
    RATE_LIMIT("rate_limited", "service", "Se alcanzó un límite de solicitudes o cuota.", "Esperar antes de reintentar; revisar cuotas y el límite local de intentos.", "transient", "warning"),
    INPUT("invalid_input", "validation", "La entrada no cumple los requisitos de la operación.", "Corregir los campos indicados antes de reintentar.", severity = "warning"),
    EMAIL_EXISTS("email_already_in_use", "validation", "El correo ya está asociado a una cuenta.", "Usar el método de acceso existente o recuperar el acceso.", severity = "warning"),
    STORAGE_FULL("storage_full", "storage", "El dispositivo no tiene espacio suficiente para guardar datos.", "Liberar espacio y volver a intentar; no borrar los movimientos pendientes."),
    STORAGE_CORRUPT("storage_corrupt", "storage", "La base de datos local reportó corrupción.", "Investigar la integridad y migraciones; preservar los datos antes de cualquier recuperación."),
    STORAGE_CONFLICT("storage_constraint", "storage", "Una escritura incumplió una restricción de la base local.", "Revisar claves, duplicados y la transacción indicada por la pila."),
    STORAGE_IO("storage_io", "storage", "Falló una operación de entrada/salida del almacenamiento.", "Revisar almacenamiento, permisos e integridad del dispositivo."),
    STORAGE("storage_failure", "storage", "Falló una operación de la base de datos local.", "Revisar la pila, consultas y migraciones de Room."),
    IO("io_failure", "io", "Falló una operación de entrada/salida; no se pudo determinar si fue red o disco.", "Revisar la etapa y la pila antes de decidir si corresponde reintentar.", "unknown"),
    DATA("invalid_data", "data", "Los datos no cumplen el contrato o esquema esperado.", "Revisar versión de esquema, decodificación y validaciones de la etapa."),
    STATE("state_conflict", "state", "El estado actual no permite completar la operación.", "Revisar sesión, concurrencia y precondiciones; no asumir un fallo de red."),
    ABORTED("transaction_aborted", "service", "La transacción remota fue abortada.", "Reintentar con espera y revisar contención de escrituras.", "transient", "warning"),
    INTERNAL("backend_internal", "service", "El servicio remoto reportó un fallo interno.", "Revisar estado del servicio y registros del backend; conservar la etapa y reintentar con espera.", "transient"),
    PRECONDITION("failed_precondition", "configuration", "No se cumple una precondición requerida por el servicio.", "Revisar índices y configuración de Firestore y las precondiciones de la etapa."),
    UNSUPPORTED("operation_unsupported", "configuration", "La operación o el proveedor no está habilitado o soportado.", "Revisar proveedores de Authentication, configuración del proyecto y compatibilidad de la operación."),
    MISSING("remote_record_missing", "data", "El servicio indicó que el recurso solicitado no existe.", "Revisar el flujo de creación y las referencias; no asumir que los datos locales deben eliminarse."),
    VOICE("voice_engine_unavailable", "voice", "No se pudo inicializar el motor de texto a voz.", "Comprobar que exista un motor TTS habilitado en Android."),
    LANGUAGE("voice_language_unavailable", "voice", "El motor de voz no ofrece el idioma solicitado.", "Instalar o habilitar una voz en español compatible."),
    SPEAK("voice_request_rejected", "voice", "El motor de voz rechazó la solicitud de reproducción.", "Revisar disponibilidad y estado del motor TTS; no se confirmó reproducción."),
    ACTIVITY("external_activity_unavailable", "platform", "Android no encontró una aplicación para abrir el destino solicitado.", "Comprobar la disponibilidad de Ajustes o de la tienda y ofrecer un destino alternativo."),
    UNEXPECTED("unexpected_failure", "unexpected", "Se produjo una excepción sin clasificación específica.", "Revisar operación, etapa, tipo raíz y pila sanitizada.", "unknown"),
}

internal fun errorChain(error: Throwable): List<Throwable> {
    val seen = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
    val chain = mutableListOf<Throwable>()
    var current: Throwable? = error
    while (current != null && chain.size < 16 && seen.add(current)) {
        chain += current
        current = current.cause
    }
    return chain
}

internal fun diagnosticIdentifier(value: String): String =
    value.takeIf { it.matches(Regex("[A-Za-z][A-Za-z0-9_]{0,99}")) } ?: "redacted"

internal fun describeAppError(
    operation: String,
    error: Throwable?,
    code: String,
    screen: String,
    context: ErrorContext,
): AppErrorDetails {
    val explicit = when (code) {
        "network", "network_error", "network_unreachable" -> ErrorReason.NETWORK
        "timeout", "deadline_exceeded" -> ErrorReason.TIMEOUT
        "unavailable", "service_unavailable" -> ErrorReason.UNAVAILABLE
        "permission_denied" -> ErrorReason.PERMISSION
        "server_rules_unsafe" -> ErrorReason.UNSAFE_RULES
        "unauthenticated", "session_expired", "authentication_required" -> ErrorReason.AUTH
        "invalid_credentials" -> ErrorReason.CREDENTIALS
        "user_disabled" -> ErrorReason.DISABLED
        "profile_incomplete" -> ErrorReason.PROFILE
        "too_many_requests", "attempt_limit_reached", "resource_exhausted", "rate_limited" -> ErrorReason.RATE_LIMIT
        "invalid_fields", "invalid_email", "empty_password", "invalid_name", "short_password", "weak_password", "invalid_input" -> ErrorReason.INPUT
        "invalid_argument", "out_of_range", "data_loss", "invalid_data" -> ErrorReason.DATA
        "not_found" -> ErrorReason.MISSING
        "email_already_in_use" -> ErrorReason.EMAIL_EXISTS
        "failed_precondition" -> ErrorReason.PRECONDITION
        "already_exists", "state_conflict" -> ErrorReason.STATE
        "internal" -> ErrorReason.INTERNAL
        "unimplemented", "operation_not_allowed" -> ErrorReason.UNSUPPORTED
        "aborted" -> ErrorReason.ABORTED
        "engine_unavailable", "engine_or_language_unavailable" -> ErrorReason.VOICE
        "language_unavailable" -> ErrorReason.LANGUAGE
        "speak_rejected" -> ErrorReason.SPEAK
        else -> null
    }
    val chain = error?.let(::errorChain).orEmpty()
    val typed = chain.asReversed().firstNotNullOfOrNull { cause ->
        when (cause) {
            is SocketTimeoutException, is TimeoutException, is TimeoutCancellationException -> ErrorReason.TIMEOUT
            is UnknownHostException, is ConnectException -> ErrorReason.NETWORK
            is SSLException -> ErrorReason.TLS
            is SQLiteFullException -> ErrorReason.STORAGE_FULL
            is SQLiteDatabaseCorruptException -> ErrorReason.STORAGE_CORRUPT
            is SQLiteConstraintException -> ErrorReason.STORAGE_CONFLICT
            is SQLiteDiskIOException -> ErrorReason.STORAGE_IO
            is SQLiteException -> ErrorReason.STORAGE
            is ActivityNotFoundException -> ErrorReason.ACTIVITY
            is SecurityException -> ErrorReason.PERMISSION
            else -> null
        }
    }
    val fallback = when {
        chain.any { it is IOException } -> ErrorReason.IO
        chain.any { it is IllegalArgumentException } -> ErrorReason.DATA
        chain.any { it is IllegalStateException } -> ErrorReason.STATE
        else -> ErrorReason.UNEXPECTED
    }
    val reason = explicit ?: typed ?: fallback
    return AppErrorDetails(
        operation = diagnosticIdentifier(operation),
        code = if (explicit != null) code else reason.code,
        category = reason.category,
        severity = reason.severity,
        summary = reason.summary,
        recovery = reason.recovery,
        retryability = reason.retryability,
        errorType = error?.javaClass?.simpleName ?: "HandledError",
        rootCauseType = chain.lastOrNull()?.javaClass?.simpleName ?: "HandledError",
        screen = diagnosticIdentifier(screen),
        context = context.copy(
            stage = diagnosticIdentifier(context.stage),
            flowId = context.flowId?.takeIf { it.matches(Regex("[a-f0-9]{32}")) },
            provider = context.provider?.takeIf { it in setOf("google", "password", "registration") },
            profileState = context.profileState?.takeIf { it in setOf("unknown", "missing", "existing", "created") },
            elapsedMs = context.elapsedMs?.takeIf { it in 0..86_400_000L },
            attempt = context.attempt?.takeIf { it in 1..100 },
        ),
    )
}
