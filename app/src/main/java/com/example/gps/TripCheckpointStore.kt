package com.example.gps

import android.content.Context
import com.example.data.BikerlyDatabase
import com.example.logging.AppLog
import java.io.File

/** Checkpoint privado de una grabación en curso. Si Android mata el proceso,
 * el siguiente arranque recupera el viaje parcial en vez de perderlo todo. */
object TripCheckpointStore {
    private fun file(context: Context) = File(context.filesDir, "trip_checkpoint.txt")

    fun save(context: Context, startMillis: Long, bikeId: Int, points: List<TripPoint>) {
        runCatching {
            val tmp = File(context.filesDir, "trip_checkpoint.tmp")
            tmp.writeText("$startMillis\n$bikeId\n${TripMetricsAnalyzer.encodePoints(points, maxPoints = 5000)}")
            if (!tmp.renameTo(file(context))) {
                file(context).writeText(tmp.readText()); tmp.delete()
            }
        }.onFailure { AppLog.warn("gps", "checkpoint no guardado tipo=${it.javaClass.simpleName}") }
    }

    data class Checkpoint(val startMillis: Long, val bikeId: Int, val points: List<TripPoint>)

    fun read(context: Context): Checkpoint? = runCatching {
        val f = file(context); if (!f.exists() || f.length() == 0L) return null
        val lines = f.readText().lines(); if (lines.size < 3) return null
        Checkpoint(lines[0].toLong(), lines[1].toIntOrNull() ?: 1, TripMetricsAnalyzer.decodePoints(lines[2]))
    }.getOrNull()

    fun clear(context: Context) { runCatching { file(context).delete() } }

    suspend fun recoverIfNeeded(context: Context): Boolean {
        if (TripRecordingStateHolder.state.value.isRecording) return false
        val cp = read(context) ?: return false
        if (cp.points.size < 2) { clear(context); return false }
        val dao = BikerlyDatabase.getInstance(context.applicationContext).bikerlyDao()
        val trip = TripMetricsAnalyzer.toTripEntity(
            points = cp.points,
            originOverride = "Inicio del viaje",
            destinationOverride = "Viaje recuperado",
            estimatedCostPerKm = 0.0,
            purpose = "Trabajo",
            notes = "Viaje parcial recuperado tras cierre de la app en segundo plano"
        ).copy(bikeId = cp.bikeId, dateMillis = cp.startMillis)
        val id = dao.insertTrip(trip)
        clear(context)
        AppLog.log("gps", "viaje parcial recuperado id=$id puntos=${cp.points.size} distanciaKm=${"%.2f".format(trip.distanceKm)}")
        return id > 0
    }
}
