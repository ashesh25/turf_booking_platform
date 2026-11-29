package com.gameon.app.turf

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserUiState(
    val name: String = "",
    val phone: String = "",
    val favorites: Set<String> = emptySet(),
)

class UserViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val docRef = auth.currentUser?.uid?.let { FirebaseFirestore.getInstance().collection("users").document(it) }

    private val _state = MutableStateFlow(
        UserUiState(
            name = auth.currentUser?.displayName.orEmpty(),
            phone = auth.currentUser?.phoneNumber.orEmpty(),
        ),
    )
    val state: StateFlow<UserUiState> = _state.asStateFlow()

    private val registration: ListenerRegistration? = docRef?.addSnapshotListener { snap, _ ->
        if (snap == null || !snap.exists()) return@addSnapshotListener
        _state.value = UserUiState(
            name = snap.getString("name").orEmpty(),
            phone = snap.getString("phone") ?: auth.currentUser?.phoneNumber.orEmpty(),
            favorites = (snap.get("favorites") as? List<*>)?.filterIsInstance<String>()?.toSet().orEmpty(),
        )
    }

    fun toggleFavorite(turfId: String) {
        val ref = docRef ?: return
        val op = if (turfId in _state.value.favorites) FieldValue.arrayRemove(turfId) else FieldValue.arrayUnion(turfId)
        ref.update("favorites", op)
    }

    fun updateName(name: String) {
        docRef?.update("name", name.trim())
    }

    override fun onCleared() {
        registration?.remove()
    }
}
