/*
 * Copyright (c) 2026 Abu Sufyan
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.login.impl.screens.phonelogin


import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.zacsweers.metro.Inject
import io.element.android.appconfig.AuthenticationConfig
import io.element.android.features.login.impl.accountprovider.SaveAccountProviderToHistory
import io.element.android.libraries.architecture.Presenter
import io.element.android.libraries.matrix.api.auth.MatrixAuthenticationService
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber

@Inject
class PhoneLoginPresenter(
    private val authenticationService: MatrixAuthenticationService,
    private val saveAccountProviderToHistory: SaveAccountProviderToHistory,
) : Presenter<PhoneLoginState> {
    @Composable
    override fun present(): PhoneLoginState {
        var step by remember { mutableStateOf(PhoneLoginStep.Phone) }
        var phone by remember { mutableStateOf("") }
        var otp by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()

        fun sha256(value: String): String =
            MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
                .joinToString("") { "%02x".format(it) }

        suspend fun tryRegister(username: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject()
                    .put("username", username)
                    .put("password", password)
                    .put("auth", JSONObject().put("type", "m.login.dummy"))
                    .put("inhibit_login", true)
                    .toString()
                val connection = (URL("${AuthenticationConfig.SUFYAN_HOMESERVER}/_matrix/client/v3/register").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 30_000
                    readTimeout = 30_000
                }
                connection.outputStream.use { it.write(body.toByteArray()) }
                val code = connection.responseCode
                if (code !in 200..299) {
                    val text = connection.errorStream?.bufferedReader()?.readText().orEmpty()
                    error("Matrix registration failed ($code): $text")
                }
            }
        }

        fun matrixLogin(uid: String) {
            val fullPhone = "+92" + phone.filter { it.isDigit() }.removePrefix("0")
            val username = "sc_" + sha256(fullPhone).take(16)
            val password = sha256("sufyan-chat:$fullPhone:$uid")
            scope.launch {
                isLoading = true
                error = null
                authenticationService.setHomeserver(AuthenticationConfig.SUFYAN_HOMESERVER)
                    .onFailure {
                        isLoading = false
                        error = it.message ?: "Could not reach server"
                        return@launch
                    }
                var result = authenticationService.login(username, password)
                if (result.isFailure) {
                    // First time for this number: create the Matrix account, then log in.
                    // matrix.org may require captcha/email UIA; that failure is shown honestly.
                    tryRegister(username, password).onFailure { registerFailure ->
                        isLoading = false
                        error = registerFailure.message
                        return@launch
                    }
                    result = authenticationService.login(username, password)
                }
                isLoading = false
                result.onSuccess {
                    saveAccountProviderToHistory()
                    // Session stored + listeners notified by authentication service;
                    // parent flow moves to signed-in area like password login.
                }.onFailure {
                    Timber.e(it, "Phone login Matrix login failed")
                    error = it.message ?: "Matrix login failed"
                }
            }
        }

        fun handleEvent(event: PhoneLoginEvent) {
            when (event) {
                is PhoneLoginEvent.PhoneChanged -> { phone = event.value; error = null }
                is PhoneLoginEvent.OtpChanged -> { otp = event.value.filter { it.isDigit() }.take(6); error = null }
                PhoneLoginEvent.CodeSent -> { step = PhoneLoginStep.Otp; isLoading = false; error = null }
                is PhoneLoginEvent.FirebaseFailed -> { isLoading = false; error = event.message }
                is PhoneLoginEvent.FirebaseVerified -> matrixLogin(event.uid)
                PhoneLoginEvent.BackToPhone -> { step = PhoneLoginStep.Phone; otp = ""; error = null }
                PhoneLoginEvent.ClearError -> error = null
            }
        }

        return PhoneLoginState(step, phone, otp, isLoading, error, ::handleEvent)
    }
}
