/*
 * Copyright (c) 2026 Abu Sufyan
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.login.impl.screens.phonelogin


enum class PhoneLoginStep { Phone, Otp }

data class PhoneLoginState(
    val step: PhoneLoginStep,
    val phone: String,
    val otp: String,
    val isLoading: Boolean,
    val error: String?,
    val eventSink: (PhoneLoginEvent) -> Unit,
) {
    val fullPhoneNumber: String
        get() = "+92" + phone.filter { it.isDigit() }.removePrefix("0")
    val phoneValid: Boolean
        get() = phone.filter { it.isDigit() }.removePrefix("0").length == 10
    val otpValid: Boolean
        get() = otp.filter { it.isDigit() }.length == 6
}
