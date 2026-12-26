/*
 * Copyright (c) 2026 Abu Sufyan
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.login.impl.screens.phonelogin

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

private val Gradient = Brush.verticalGradient(
    listOf(Color(0xFF072A33), Color(0xFF0A4D4A), Color(0xFF101840))
)
private val ElementGreen = Color(0xFF00A46E)

@Composable
fun PhoneLoginView(
    state: PhoneLoginState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
) {
    val activity = LocalActivity.current
    val context = LocalContext.current
    var verificationId by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }

    fun firebaseAuth(): FirebaseAuth {
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == "sufyan-chat" }
            ?: FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApiKey("AIzaSyD7mqmWeI5QDmMft1avR7kgiwEoddhN2JU")
                    .setApplicationId("1:310267765121:android:0ac35dbeae08584966c880")
                    .setProjectId("sufyan-chat-c523d")
                    .setStorageBucket("sufyan-chat-c523d.firebasestorage.app")
                    .setGcmSenderId("310267765121")
                    .build(),
                "sufyan-chat",
            )
        return FirebaseAuth.getInstance(app)
    }

    fun signInWithCredential(credential: PhoneAuthCredential) {
        sending = true
        firebaseAuth().signInWithCredential(credential)
            .addOnSuccessListener { result ->
                sending = false
                val uid = result.user?.uid
                if (uid != null) {
                    state.eventSink(PhoneLoginEvent.FirebaseVerified(uid))
                } else {
                    state.eventSink(PhoneLoginEvent.FirebaseFailed("Firebase login failed"))
                }
            }
            .addOnFailureListener { e ->
                sending = false
                state.eventSink(PhoneLoginEvent.FirebaseFailed(e.message ?: "Wrong code"))
            }
    }

    fun sendCode() {
        val act: Activity = activity ?: run {
            state.eventSink(PhoneLoginEvent.FirebaseFailed("Activity not available"))
            return
        }
        sending = true
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithCredential(credential)
            }

            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                sending = false
                state.eventSink(PhoneLoginEvent.FirebaseFailed(e.message ?: "Could not send code"))
            }

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = id
                sending = false
                state.eventSink(PhoneLoginEvent.CodeSent)
            }
        }
        val options = PhoneAuthOptions.newBuilder(firebaseAuth())
            .setPhoneNumber(state.fullPhoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(act)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    Box(
        modifier = modifier.fillMaxSize().background(Gradient).systemBarsPadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Glass tile with green circle + white S, like the Element X screenshot
            Box(
                modifier = Modifier.size(112.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.size(72.dp).clip(CircleShape).background(ElementGreen),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("S", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = if (state.step == PhoneLoginStep.Phone) "Welcome to Sufyan Chat" else "Enter the code",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (state.step == PhoneLoginStep.Phone) {
                    "Sign in with your phone number"
                } else {
                    "We sent a 6-digit code to ${state.fullPhoneNumber}"
                },
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(36.dp))

            if (state.step == PhoneLoginStep.Phone) {
                OutlinedTextField(
                    value = state.phone,
                    onValueChange = { state.eventSink(PhoneLoginEvent.PhoneChanged(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    prefix = { Text("🇵🇰 +92  ", color = Color.White) },
                    placeholder = { Text("3XX XXXXXXX", color = Color.White.copy(alpha = 0.6f)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(50),
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { sendCode() },
                    enabled = state.phoneValid && !sending && !state.isLoading,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                ) {
                    if (sending) CircularProgressIndicator(Modifier.size(22.dp)) else Text("Agree and continue", fontSize = 17.sp)
                }
                TextButton(onClick = onBackClick) { Text("Back", color = Color.White) }
            } else {
                // 6 OTP boxes
                Box(contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(6) { index ->
                            Box(
                                modifier = Modifier.size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = state.otp.getOrNull(index)?.toString() ?: "",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    BasicTextField(
                        value = state.otp,
                        onValueChange = { state.eventSink(PhoneLoginEvent.OtpChanged(it)) },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.Transparent),
                        cursorBrush = Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        val id = verificationId
                        if (id == null) {
                            state.eventSink(PhoneLoginEvent.FirebaseFailed("Code expired, resend it"))
                        } else {
                            signInWithCredential(PhoneAuthProvider.getCredential(id, state.otp))
                        }
                    },
                    enabled = state.otpValid && !sending && !state.isLoading,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                ) {
                    if (sending || state.isLoading) CircularProgressIndicator(Modifier.size(22.dp)) else Text("Verify", fontSize = 17.sp)
                }
                Row {
                    TextButton(onClick = { sendCode() }, enabled = !sending) {
                        Text("Resend code", color = Color.White)
                    }
                    TextButton(onClick = { state.eventSink(PhoneLoginEvent.BackToPhone) }) {
                        Text("Change number", color = Color.White)
                    }
                }
            }

            state.error?.let { error ->
                Spacer(Modifier.height(16.dp))
                Text(error, color = Color(0xFFFFB4A2), textAlign = TextAlign.Center, fontSize = 14.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("Version 1.0 · by Sufyan", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        }
    }
}
