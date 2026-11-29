package com.gameon.app.turf

import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TurfUiState(
    val turfs: List<Turf> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

class TurfViewModel : ViewModel() {
    private val _state = MutableStateFlow(TurfUiState())
    val state: StateFlow<TurfUiState> = _state.asStateFlow()

    // Rules only allow reading approved turfs, so the query must filter on status.
    private val registration: ListenerRegistration = FirebaseFirestore.getInstance()
        .collection("turfs")
        .whereEqualTo("status", "active")
        .addSnapshotListener { snapshot, error ->
            _state.value = when {
                error != null -> TurfUiState(loading = false, error = "Couldn’t load turfs. Check your connection.")
                snapshot != null -> TurfUiState(
                    turfs = snapshot.documents.mapNotNull { it.toTurf() }.sortedBy { it.name },
                    loading = false,
                )
                else -> _state.value
            }
        }

    override fun onCleared() {
        registration.remove()
    }
}
