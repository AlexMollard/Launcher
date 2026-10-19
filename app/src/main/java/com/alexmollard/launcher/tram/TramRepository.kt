package com.alexmollard.launcher.tram

import android.content.Context
import com.alexmollard.launcher.content.fetch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException

/** Same public HTTPS JSON service used by tramtracker.com.au; no embedded credentials. */
class TramRepository(context: Context) {
    private val cache = context.applicationContext.getSharedPreferences("tram", Context.MODE_PRIVATE)
    private val base = "https://tramtracker.com.au/Controllers/"
    suspend fun directions(): List<TramDirection> = withContext(Dispatchers.IO) {
        val array = index("GetAllRoutes.ashx").getJSONArray("ResponseObject")
        (0 until array.length()).mapNotNull { index ->
            val row = array.getJSONObject(index)
            val route = row.optInt("InternalRouteNo")
            val destination = row.optString("Destination")
            if (route <= 0 || destination.isBlank()) null else TramDirection(route, destination, row.optBoolean("IsUpDestination"))
        }.distinctBy { "${it.route}:${it.up}" }
    }
    suspend fun stops(direction: TramDirection): List<TramStop> = withContext(Dispatchers.IO) {
        require(direction.route in 1..9999)
        val array = index("GetStopsByRouteAndDirection.ashx?r=${direction.route}&u=${direction.up}").getJSONArray("ResponseObject")
        (0 until array.length()).mapNotNull { index ->
            val row = array.getJSONObject(index)
            val number = row.optInt("StopNo")
            val name = row.optString("StopName")
            if (number <= 0 || name.isBlank()) null else TramStop(number, "Stop $name", direction.route, direction.destination, direction.up, row.optString("Suburb"))
        }.distinctBy { it.key }
    }
    private fun index(path: String): JSONObject {
        val key = "index:$path"
        val saved = cache.getString(key, null)
        val age = System.currentTimeMillis() - cache.getLong("time:$key", 0)
        if (saved != null && age in 0 until 86_400_000) return JSONObject(saved)
        return try {
            val body = fetch(base + path)
            val json = JSONObject(body)
            if (json.optBoolean("HasError")) throw IOException("Tram service unavailable")
            json.getJSONArray("ResponseObject")
            cache.edit().putString(key, body).putLong("time:$key", System.currentTimeMillis()).apply()
            json
        } catch (error: Exception) { saved?.let { JSONObject(it) } ?: throw error }
    }
    fun cached(stop: TramStop): TramSnapshot? = runCatching {
        cache.getString("departures:${stop.key}", null)?.let { decode(JSONObject(it), stop) }
    }.getOrNull()
    suspend fun departures(stop: TramStop): TramSnapshot = withContext(Dispatchers.IO) {
        require(stop.number in 1..999999 && stop.route in 1..9999)
        val body = fetch(base + "GetNextPredictionsForStop.ashx?stopNo=${stop.number}&routeNo=${stop.route}&isLowFloor=false&ts=${System.currentTimeMillis()}")
        val result = decode(JSONObject(body), stop)
        cache.edit().putString("departures:${stop.key}", body).apply()
        result
    }
    private fun decode(json: JSONObject, stop: TramStop): TramSnapshot {
        if (json.optBoolean("hasError") || !json.optBoolean("hasResponse")) throw IOException("Tram predictions unavailable")
        val array = json.getJSONArray("responseObject")
        val rows = (0 until array.length()).mapNotNull { index ->
            val row = array.getJSONObject(index)
            if (row.optInt("InternalRouteNo") != stop.route && row.optString("RouteNo") != stop.route.toString()) return@mapNotNull null
            val arrival = TramRules.timestamp(row.optString("PredictedArrivalDateTime")) ?: return@mapNotNull null
            val destination = row.optString("Destination").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            TramDeparture(row.optString("HeadBoardRouteNo").ifBlank { stop.route.toString() }, destination, arrival, row.optBoolean("IsTTAvailable"), row.optBoolean("HasDisruption") || row.optBoolean("HasPlannedOccupation"))
        }.sortedBy { it.arrival }.take(32)
        val fetched = TramRules.timestamp(json.optString("timeResponded")) ?: throw IOException("Missing tram update time")
        return TramSnapshot(rows, fetched)
    }
}
