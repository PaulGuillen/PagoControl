package com.devpaul.pagocontrol.features.auth.data.datasource.remote

import com.devpaul.pagocontrol.platform.analytics.ErrorContext

open class AuthFlowException(cause: Throwable, val diagnosticContext: ErrorContext) :
    Exception("Authentication stage failed", cause)

class ProfileSetupException(cause: Throwable, context: ErrorContext = ErrorContext("complete_auth_profile")) :
    AuthFlowException(cause, context)
