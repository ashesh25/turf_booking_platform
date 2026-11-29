package com.gameon.app.turf

import android.location.Location
import com.google.firebase.firestore.DocumentSnapshot

/** Owner-defined price override. Blank sport means every sport; day is "all", "weekday" or "weekend". */
data class PriceRule(val sport: String, val day: String, val from: String, val to: String, val pricePerHour: Int)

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
    val pricing: List<PriceRule>,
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
        pricing = (get("pricing") as? List<*>).orEmpty().mapNotNull { raw ->
            val m = raw as? Map<*, *> ?: return@mapNotNull null
            PriceRule(
                sport = m["sport"] as? String ?: "",
                day = m["day"] as? String ?: "all",
                from = m["from"] as? String ?: return@mapNotNull null,
                to = m["to"] as? String ?: return@mapNotNull null,
                pricePerHour = (m["pricePerHour"] as? Number)?.toInt() ?: return@mapNotNull null,
            )
        },
    )
}
