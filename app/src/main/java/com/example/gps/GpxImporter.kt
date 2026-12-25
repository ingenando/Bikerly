package com.example.gps

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.TripEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class GpxImportResult(
    val trip: TripEntity,
    val pointCount: Int,
    val trackName: String?
)

object GpxImporter {
    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        estimatedCostPerKm: Double
    ): Result<GpxImportResult> = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalArgumentException("No se pudo abrir el archivo GPX."))

            stream.use { input ->
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(input, "UTF-8")

                val points = mutableListOf<TripPoint>()
                var trackName: String? = null
                var curLat: Double? = null
                var curLon: Double? = null
                var curEle: Double? = null
                var curTime: Long? = null
                var curSpeedMs: Double? = null
                var currentTag: String? = null
                var inPoint = false

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            val name = parser.name?.lowercase(Locale.US)
                            currentTag = name
                            if (name == "trkpt" || name == "rtept") {
                                inPoint = true
                                curLat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                                curLon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                                curEle = null
                                curTime = null
                                curSpeedMs = null
                            }
                        }
                        XmlPullParser.TEXT -> {
                            val text = parser.text?.trim().orEmpty()
                            if (text.isNotEmpty()) {
                                when {
                                    inPoint && currentTag == "ele" -> curEle = text.toDoubleOrNull()
                                    inPoint && currentTag == "time" -> curTime = parseIsoTime(text)
                                    inPoint && currentTag == "speed" -> curSpeedMs = text.toDoubleOrNull()
                                    !inPoint && currentTag == "name" && trackName == null -> trackName = text
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            val name = parser.name?.lowercase(Locale.US)
                            if ((name == "trkpt" || name == "rtept") && inPoint) {
                                val lat = curLat
                                val lon = curLon
                                if (lat != null && lon != null) {
                                    val fallbackTime = points.lastOrNull()?.timestampMillis?.plus(5000L)
                                        ?: System.currentTimeMillis()
                                    points.add(
                                        TripPoint(
                                            timestampMillis = curTime ?: fallbackTime,
                                            latitude = lat,
                                            longitude = lon,
                                            speedKmh = ((curSpeedMs ?: 0.0) * 3.6).coerceIn(0.0, 220.0),
                                            altitudeM = curEle
                                        )
                                    )
                                }
                                inPoint = false
                            }
                            currentTag = null
                        }
                    }
                    event = parser.next()
                }

                if (points.size < 2) {
                    return@withContext Result.failure(
                        IllegalArgumentException("El archivo GPX no contiene suficientes puntos de ruta.")
                    )
                }

                val trip = TripMetricsAnalyzer.toTripEntity(
                    points = points,
                    estimatedCostPerKm = estimatedCostPerKm,
                    purpose = "Trabajo",
                    notes = if (!trackName.isNullOrBlank()) "Importado desde GPX: $trackName" else "Importado desde archivo GPX",
                    isImportedGpx = true,
                    originOverride = trackName?.takeIf { it.isNotBlank() }?.let { "$it (inicio)" }
                )

                Result.success(GpxImportResult(trip = trip, pointCount = points.size, trackName = trackName))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseIsoTime(raw: String): Long? {
        val cleaned = raw.trim()
            .replace(Regex("\\.\\d+(?=Z|[+-])"), "") // drop fractional seconds for SimpleDateFormat compatibility
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(cleaned)?.time?.let { return it }
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }
}
