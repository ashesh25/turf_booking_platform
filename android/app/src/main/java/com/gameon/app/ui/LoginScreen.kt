package com.gameon.app.ui

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gameon.app.R
import com.gameon.app.auth.AuthStep
import com.gameon.app.auth.AuthViewModel
import com.gameon.app.auth.OTP_LENGTH
import com.gameon.app.auth.PHONE_LENGTH

@Composable
fun LoginScreen(viewModel: AuthViewModel) {
    val state by viewModel.state.collectAsState()
    val activity = LocalContext.current as Activity

    Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.gameon_logo),
                contentDescription = "GameOn",
                modifier = Modifier
                    .padding(top = 24.dp, bottom = 32.dp)
                    .height(150.dp),
            )

            if (state.step == AuthStep.Phone) {
                Text(
                    "Welcome to GameOn",
                    color = GameOnColors.Navy,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Enter your mobile number to continue. We'll send you a verification code.",
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                    color = GameOnColors.Muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                OutlinedTextField(
                    value = state.phone,
                    onValueChange = viewModel::onPhoneChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Mobile number") },
                    prefix = { Text("+91  ") },
                    singleLine = true,
                    isError = state.error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors(),
                )
            } else {
                Text(
                    "Verify your number",
                    color = GameOnColors.Navy,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Enter the 6-digit code sent to +91 ${state.phone}.",
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                    color = GameOnColors.Muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                OutlinedTextField(
                    value = state.otp,
                    onValueChange = viewModel::onOtpChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Verification code") },
                    singleLine = true,
                    isError = state.error != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors(),
                )
            }

            state.error?.let {
                Text(
                    it,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    color = MaterialErrorColor,
                    fontSize = 13.sp,
                )
            }

            Spacer(Modifier.height(24.dp))

            val isPhoneStep = state.step == AuthStep.Phone
            val canSubmit = !state.loading &&
                if (isPhoneStep) state.phone.length == PHONE_LENGTH else state.otp.length == OTP_LENGTH
            Button(
                onClick = { if (isPhoneStep) viewModel.sendOtp(activity) else viewModel.verifyOtp() },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GameOnColors.Forest,
                    disabledContainerColor = GameOnColors.Border,
                ),
            ) {
                if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                    )
                } else {
                    Text(if (isPhoneStep) "Send code" else "Verify & continue", fontWeight = FontWeight.Bold)
                }
            }

            if (!isPhoneStep) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TextButton(onClick = viewModel::changeNumber) { Text("Change number") }
                    TextButton(
                        onClick = { viewModel.sendOtp(activity, resend = true) },
                        enabled = state.resendSeconds == 0 && !state.loading,
                    ) {
                        Text(if (state.resendSeconds > 0) "Resend in ${state.resendSeconds}s" else "Resend code")
                    }
                }
            }
        }
    }
}

private val MaterialErrorColor = Color(0xFFB3261E)

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GameOnColors.Green,
    unfocusedBorderColor = GameOnColors.Border,
    focusedContainerColor = GameOnColors.Surface,
    unfocusedContainerColor = GameOnColors.Surface,
)
