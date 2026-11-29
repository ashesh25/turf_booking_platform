package com.gameon.app.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

enum class AuthStep { Phone, Otp }

data class AuthUiState(
    val step: AuthStep = AuthStep.Phone,
    val phone: String = "",
    val otp: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val resendSeconds: Int = 0,
    val signedIn: Boolean = false,
)

const val PHONE_LENGTH = 10
const val OTP_LENGTH = 6
private const val RESEND_SECONDS = 30
private const val COUNTRY_CODE = "+91"

class AuthViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _state = MutableStateFlow(AuthUiState(signedIn = auth.currentUser != null))
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
    private var timerJob: Job? = null

    fun signOut() {
        timerJob?.cancel()
        auth.signOut()
        _state.value = AuthUiState()
    }

    fun onPhoneChange(value: String) {
        _state.update { it.copy(phone = value.filter(Char::isDigit).take(PHONE_LENGTH), error = null) }
    }

    fun onOtpChange(value: String) {
        _state.update { it.copy(otp = value.filter(Char::isDigit).take(OTP_LENGTH), error = null) }
    }

    fun sendOtp(activity: Activity, resend: Boolean = false) {
        val current = _state.value
        if (current.phone.length != PHONE_LENGTH || current.loading) return
        _state.update { it.copy(loading = true, error = null) }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signIn(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                _state.update { it.copy(loading = false, error = describe(e)) }
            }

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = id
                resendToken = token
                _state.update { it.copy(step = AuthStep.Otp, otp = "", loading = false) }
                startResendTimer()
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(COUNTRY_CODE + current.phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resend) resendToken?.let { builder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    fun verifyOtp() {
        val current = _state.value
        val id = verificationId
        if (current.otp.length != OTP_LENGTH || current.loading || id == null) return
        _state.update { it.copy(loading = true, error = null) }
        signIn(PhoneAuthProvider.getCredential(id, current.otp))
    }

    fun changeNumber() {
        timerJob?.cancel()
        verificationId = null
        resendToken = null
        _state.update { it.copy(step = AuthStep.Phone, otp = "", error = null, loading = false, resendSeconds = 0) }
    }

    private fun signIn(credential: PhoneAuthCredential) {
        auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                result.user?.let(::ensureProfile) ?: _state.update { it.copy(loading = false, signedIn = true) }
            }
            .addOnFailureListener { e ->
                _state.update { it.copy(loading = false, error = describe(e)) }
            }
    }

    // Creates users/{uid} on first sign-in. A Firestore failure must not block login.
    private fun ensureProfile(user: FirebaseUser) {
        val ref = db.collection("users").document(user.uid)
        ref.get()
            .continueWithTask { task ->
                if (task.result?.exists() == true) {
                    Tasks.forResult(null)
                } else {
                    ref.set(
                        mapOf(
                            "phone" to user.phoneNumber,
                            "role" to "player",
                            "status" to "active",
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            .addOnCompleteListener {
                timerJob?.cancel()
                _state.update { it.copy(loading = false, signedIn = true) }
            }
    }

    private fun startResendTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (remaining in RESEND_SECONDS downTo 0) {
                _state.update { it.copy(resendSeconds = remaining) }
                delay(1000)
            }
        }
    }

    private fun describe(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException ->
            if (_state.value.step == AuthStep.Otp) "That code is incorrect. Please try again."
            else "Enter a valid mobile number."
        is FirebaseTooManyRequestsException -> "Too many attempts. Please try again later."
        else -> e.localizedMessage ?: "Something went wrong. Please try again."
    }
}
