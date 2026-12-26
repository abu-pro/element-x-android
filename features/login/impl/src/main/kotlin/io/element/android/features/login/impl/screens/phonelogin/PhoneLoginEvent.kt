/*
 * Copyright (c) 2026 Abu Sufyan
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.login.impl.screens.phonelogin


sealed interface PhoneLoginEvent {
    data class PhoneChanged(val value: String) : PhoneLoginEvent
    data class OtpChanged(val value: String) : PhoneLoginEvent
    data object CodeSent : PhoneLoginEvent
    data class FirebaseFailed(val message: String) : PhoneLoginEvent
    data class FirebaseVerified(val uid: String) : PhoneLoginEvent
    data object BackToPhone : PhoneLoginEvent
    data object ClearError : PhoneLoginEvent
}
