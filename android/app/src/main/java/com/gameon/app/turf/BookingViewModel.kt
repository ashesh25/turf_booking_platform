package com.gameon.app.turf

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Booking(
    val id: String,
    val turfId: String,
    val turfName: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val price: Int,
    val sport: String,
    val status: String,
) {
    val startsAt: LocalDateTime get() = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(startTime))
    val endsAt: LocalDateTime get() = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(endTime))
}

private fun DocumentSnapshot.toBooking(): Booking? {
    return Booking(
        id = id,
        turfId = getString("turfId") ?: return null,
        turfName = getString("turfName").orEmpty(),
        date = getString("date") ?: return null,
        startTime = getString("startTime") ?: return null,
        endTime = getString("endTime") ?: return null,
        price = getDouble("price")?.toInt() ?: 0,
        sport = getString("sport").orEmpty(),
        status = getString("status").orEmpty(),
    )
}

/** Start times (HH:mm) of every slot a turf offers in one day. */
fun slotStarts(turf: Turf): List<String> {
    val step = turf.slotMinutes.coerceAtLeast(15)
    val close = LocalTime.parse(turf.closeTime)
    var cur = LocalTime.parse(turf.openTime)
    val out = mutableListOf<String>()
    while (!cur.plusMinutes(step.toLong()).isAfter(close) && !cur.plusMinutes(step.toLong()).isBefore(cur)) {
        out += cur.format(TIME_FMT)
        cur = cur.plusMinutes(step.toLong())
    }
    return out
}

fun slotEnd(turf: Turf, start: String): String = LocalTime.parse(start).plusMinutes(turf.slotMinutes.toLong()).format(TIME_FMT)

/** Picks the most specific matching rule (sport match beats day match); falls back to the turf's base rates. */
fun hourlyRate(turf: Turf, date: LocalDate, sport: String, start: String): Int {
    val weekend = date.dayOfWeek.value >= 6
    val t = LocalTime.parse(start)
    val best = turf.pricing
        .filter { r ->
            (r.sport.isBlank() || r.sport == sport) &&
                (r.day == "all" || (r.day == "weekend") == weekend) &&
                !t.isBefore(LocalTime.parse(r.from)) && t.isBefore(LocalTime.parse(r.to))
        }
        .maxByOrNull { (if (it.sport.isNotBlank()) 2 else 0) + (if (it.day != "all") 1 else 0) }
    return best?.pricePerHour ?: if (weekend) turf.weekendPricePerHour else turf.pricePerHour
}

fun slotPrice(turf: Turf, date: LocalDate, sport: String, start: String): Int =
    hourlyRate(turf, date, sport, start) * turf.slotMinutes / 60

val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

class BookingViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val uid = FirebaseAuth.getInstance().currentUser?.uid

    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    private val _bookedStarts = MutableStateFlow<Set<String>>(emptySet())
    val bookedStarts: StateFlow<Set<String>> = _bookedStarts.asStateFlow()

    private var slotsReg: ListenerRegistration? = null

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val bookingsReg: ListenerRegistration? = uid?.let {
        db.collection("bookings").whereEqualTo("userId", it).addSnapshotListener { snap, _ ->
            if (snap == null) return@addSnapshotListener
            _bookings.value = snap.documents.mapNotNull { d -> d.toBooking() }
            // Only server-side status changes (the owner's decision) should notify the player.
            if (!snap.metadata.hasPendingWrites()) {
                snap.documentChanges.filter { c -> c.type == DocumentChange.Type.MODIFIED }.forEach { c ->
                    val b = c.document.toBooking() ?: return@forEach
                    when (b.status) {
                        "confirmed" -> _events.tryEmit("Booking successful: ${b.turfName} on ${b.date} at ${b.startTime} is confirmed.")
                        "declined" -> _events.tryEmit("Booking declined: ${b.turfName} on ${b.date} at ${b.startTime} wasn't accepted.")
                    }
                }
            }
        }
    }

    fun watchSlots(turfId: String, date: LocalDate) {
        slotsReg?.remove()
        _bookedStarts.value = emptySet()
        slotsReg = db.collection("turfs").document(turfId).collection("slots")
            .whereEqualTo("date", date.toString())
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                _bookedStarts.value = snap.documents.mapNotNull { it.getString("startTime") }.toSet()
            }
    }

    fun stopWatching() {
        slotsReg?.remove()
        slotsReg = null
    }

    /** Books atomically: the slot doc must not exist yet, so a race loses cleanly. Result is null on success, else a message. */
    fun book(turf: Turf, date: LocalDate, start: String, sport: String, onResult: (String?) -> Unit) {
        val user = uid ?: return onResult("Please sign in again.")
        val key = "${date}_${start.replace(":", "")}"
        val slotRef = db.collection("turfs").document(turf.id).collection("slots").document(key)
        val bookingRef = db.collection("bookings").document("${turf.id}_$key")
        val end = slotEnd(turf, start)
        db.runTransaction { tx ->
            if (tx.get(slotRef).exists()) throw SlotTakenException()
            tx.set(slotRef, mapOf("userId" to user, "date" to date.toString(), "startTime" to start))
            tx.set(
                bookingRef,
                mapOf(
                    "turfId" to turf.id,
                    "turfName" to turf.name,
                    "ownerId" to turf.ownerId,
                    "userId" to user,
                    "date" to date.toString(),
                    "startTime" to start,
                    "endTime" to end,
                    "sport" to sport,
                    "rate" to hourlyRate(turf, date, sport, start),
                    "price" to slotPrice(turf, date, sport, start),
                    "status" to "pending",
                    "payment" to "pay_at_venue",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            null
        }.addOnSuccessListener { onResult(null) }
            .addOnFailureListener { e ->
                onResult(
                    if (e is SlotTakenException || e.cause is SlotTakenException) "Someone just booked that slot. Pick another one."
                    else "Couldn't complete the booking (${e.message ?: "unknown error"}).",
                )
            }
    }

    fun cancel(booking: Booking, onResult: (String?) -> Unit) {
        val slotKey = "${booking.date}_${booking.startTime.replace(":", "")}"
        val batch = db.batch()
        batch.update(
            db.collection("bookings").document(booking.id),
            mapOf("status" to "cancelled", "cancelledAt" to FieldValue.serverTimestamp()),
        )
        batch.delete(db.collection("turfs").document(booking.turfId).collection("slots").document(slotKey))
        batch.commit()
            .addOnSuccessListener { onResult(null) }
            .addOnFailureListener { onResult("Couldn't cancel (${it.message ?: "unknown error"}).") }
    }

    override fun onCleared() {
        slotsReg?.remove()
        bookingsReg?.remove()
    }
}

private class SlotTakenException : RuntimeException()
