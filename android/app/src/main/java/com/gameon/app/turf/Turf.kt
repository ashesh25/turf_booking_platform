package com.gameon.app.turf

import android.location.Location
import com.google.firebase.firestore.DocumentSnapshot

data class Turf(
    val id: String,
    val ownerId: String,
    val name: String,
    val description: String,
    val address: String,
    val city: String,
    val lat: Double?,
    val lng: Double?,
    val sports: List<String>,
    val amenities: List<String>,
    val photos: List<String>,
    val pricePerHour: Int,
    val weekendPricePerHour: Int,
    val openTime: String,
    val closeTime: String,
    val slotMinutes: Int,
) {
    fun distanceKmFrom(latitude: Double, longitude: Double): Double? {
        if (lat == null || lng == null) return null
        val out = FloatArray(1)
        Location.distanceBetween(latitude, longitude, lat, lng, out)
        return out[0] / 1000.0
    }
}

private fun DocumentSnapshot.strings(field: String): List<String> =
    (get(field) as? List<*>)?.filterIsInstance<String>().orEmpty()

fun DocumentSnapshot.toTurf(): Turf? {
    val name = getString("name") ?: return null
    val price = getDouble("pricePerHour")?.toInt() ?: return null
    return Turf(
        id = id,
        ownerId = getString("ownerId").orEmpty(),
        name = name,
        description = getString("description").orEmpty(),
        address = getString("address").orEmpty(),
        city = getString("city").orEmpty(),
        lat = getDouble("lat"),
        lng = getDouble("lng"),
        sports = strings("sports"),
        amenities = strings("amenities"),
        photos = strings("photos"),
        pricePerHour = price,
        weekendPricePerHour = getDouble("weekendPricePerHour")?.toInt() ?: price,
        openTime = getString("openTime") ?: "06:00",
        closeTime = getString("closeTime") ?: "23:00",
        slotMinutes = getDouble("slotMinutes")?.toInt() ?: 60,
    )
}
