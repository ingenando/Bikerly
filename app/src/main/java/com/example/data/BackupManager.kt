package com.example.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Respaldo manual compatible con Drive: JSON que el usuario guarda donde quiera
 * mediante el selector de archivos de Android (Drive, Descargas, etc.).
 * No usa OAuth ni credenciales. Las fotos de documentos/recibos no viajan en
 * el JSON; solo viajan sus metadatos.
 */
object BackupManager {
    const val FORMAT = "copiloto-nx-backup"
    const val VERSION = 3

    fun exportJson(
        bikes: List<BikeProfile>, activeBikeId: Int = 1,
        fuel: List<FuelLogEntity>,
        services: List<ServiceLogEntity>,
        reminders: List<MaintenanceReminderEntity>,
        issues: List<IssueEntity>,
        trips: List<TripEntity>,
        checkIns: List<DailyCheckInEntity>,
        expenses: List<ExpenseEntity>,
        documents: List<DocumentEntity>
    ): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("activeBikeId", activeBikeId)
        fun bikeJson(bike: BikeProfile) = JSONObject().apply {
            put("id", bike.id); put("brand", bike.brand); put("model", bike.model); put("displacementCc", bike.displacementCc)
            put("nickname", bike.nickname); put("colorName", bike.colorName); put("colorHex", bike.colorHex)
            put("plate", bike.plate); put("odometerKm", bike.odometerKm)
            put("tankCapacityLiters", bike.tankCapacityLiters); put("reserveLiters", bike.reserveLiters)
            put("wearCostPerKm", bike.wearCostPerKm); put("fuelFloatReliable", bike.fuelFloatReliable)
        }
        bikes.firstOrNull { it.id == activeBikeId }?.let { root.put("bike", bikeJson(it)) }
        root.put("bikes", JSONArray().apply { bikes.forEach { put(bikeJson(it)) } })
        root.put("fuelLogs", JSONArray().apply { fuel.forEach { f -> put(JSONObject().apply {
            put("bikeId", f.bikeId); put("dateMillis", f.dateMillis); put("liters", f.liters); put("pricePerLiter", f.pricePerLiter)
            put("totalPaid", f.totalPaid); if (f.odometerKm != null) put("odometerKm", f.odometerKm)
            put("isFullTank", f.isFullTank); put("notes", f.notes); put("fuelType", f.fuelType); put("stationName", f.stationName); put("gaugeState", f.gaugeState)
        }) } })
        root.put("serviceLogs", JSONArray().apply { services.forEach { s -> put(JSONObject().apply {
            put("bikeId", s.bikeId); put("dateMillis", s.dateMillis); put("odometerKm", s.odometerKm); put("cost", s.cost)
            put("shopName", s.shopName); put("parts", s.parts); put("serviceType", s.serviceType)
            if (s.tireFrontBeforePsi != null) put("tireFrontBeforePsi", s.tireFrontBeforePsi)
            if (s.tireFrontAfterPsi != null) put("tireFrontAfterPsi", s.tireFrontAfterPsi)
            if (s.tireRearBeforePsi != null) put("tireRearBeforePsi", s.tireRearBeforePsi)
            if (s.tireRearAfterPsi != null) put("tireRearAfterPsi", s.tireRearAfterPsi)
            put("notes", s.notes)
        }) } })
        root.put("reminders", JSONArray().apply { reminders.forEach { r -> put(JSONObject().apply {
            put("bikeId", r.bikeId); put("title", r.title); put("type", r.type)
            if (r.intervalKm != null) put("intervalKm", r.intervalKm)
            if (r.intervalDays != null) put("intervalDays", r.intervalDays)
            if (r.lastDoneKm != null) put("lastDoneKm", r.lastDoneKm)
            if (r.nextDueKm != null) put("nextDueKm", r.nextDueKm)
            if (r.nextDueDateMillis != null) put("nextDueDateMillis", r.nextDueDateMillis)
            put("notes", r.notes); put("isActive", r.isActive)
        }) } })
        root.put("issues", JSONArray().apply { issues.forEach { i -> put(JSONObject().apply {
            put("bikeId", i.bikeId); put("title", i.title); put("severity", i.severity); put("dateMillis", i.dateMillis)
            put("odometerKm", i.odometerKm); put("notes", i.notes); put("isResolved", i.isResolved)
            if (i.resolvedDateMillis != null) put("resolvedDateMillis", i.resolvedDateMillis)
        }) } })
        root.put("trips", JSONArray().apply { trips.forEach { t -> put(JSONObject().apply {
            put("bikeId", t.bikeId); put("dateMillis", t.dateMillis); put("origin", t.origin); put("destination", t.destination)
            put("distanceKm", t.distanceKm); put("purpose", t.purpose); put("estimatedCost", t.estimatedCost)
            put("notes", t.notes); put("startTimeMillis", t.startTimeMillis); put("endTimeMillis", t.endTimeMillis)
            put("totalTimeSeconds", t.totalTimeSeconds); put("movingTimeSeconds", t.movingTimeSeconds)
            put("avgSpeedKmh", t.avgSpeedKmh); put("maxSpeedKmh", t.maxSpeedKmh); put("stopCount", t.stopCount)
            put("stoppedTimeSeconds", t.stoppedTimeSeconds); put("urbanDistanceKm", t.urbanDistanceKm)
            put("urbanTimeSeconds", t.urbanTimeSeconds); put("highwayDistanceKm", t.highwayDistanceKm)
            put("highwayTimeSeconds", t.highwayTimeSeconds); put("expresswayDistanceKm", t.expresswayDistanceKm)
            put("expresswayTimeSeconds", t.expresswayTimeSeconds)
            if (t.minAltitudeM != null) put("minAltitudeM", t.minAltitudeM)
            if (t.maxAltitudeM != null) put("maxAltitudeM", t.maxAltitudeM)
            put("hasGpsData", t.hasGpsData); put("isImportedGpx", t.isImportedGpx); put("isPrivate", t.isPrivate)
            put("pointsJson", t.pointsJson); put("hasPassenger", t.hasPassenger)
            put("odometerAdjustmentKm", t.odometerAdjustmentKm)
            if (t.confirmedOdometerKm != null) put("confirmedOdometerKm", t.confirmedOdometerKm)
            put("hasExtraLoad", t.hasExtraLoad); put("heavyTraffic", t.heavyTraffic)
        }) } })
        root.put("dailyCheckIns", JSONArray().apply { checkIns.forEach { c -> put(JSONObject().apply {
            put("bikeId", c.bikeId); put("dateMillis", c.dateMillis); if (c.odometerKm != null) put("odometerKm", c.odometerKm)
            put("distanceSource", c.distanceSource); put("distanceKm", c.distanceKm); put("didRefuel", c.didRefuel)
            put("hasPassenger", c.hasPassenger); put("heavyTraffic", c.heavyTraffic); put("hasExtraLoad", c.hasExtraLoad)
            put("routeType", c.routeType); put("stopsEstimate", c.stopsEstimate); put("notes", c.notes)
        }) } })
        root.put("expenses", JSONArray().apply { expenses.forEach { e -> put(JSONObject().apply {
            put("bikeId", e.bikeId); put("dateMillis", e.dateMillis); put("category", e.category); put("title", e.title)
            put("amount", e.amount); put("notes", e.notes)
        }) } })
        root.put("documents", JSONArray().apply { documents.forEach { d -> put(JSONObject().apply {
            put("bikeId", d.bikeId); put("type", d.type); put("title", d.title); put("referenceNumber", d.referenceNumber)
            if (d.expiresAtMillis != null) put("expiresAtMillis", d.expiresAtMillis)
            put("notes", d.notes)
        }) } })
        return root.toString(2)
    }

    data class Parsed(
        val bikes: List<BikeProfile>, val activeBikeId: Int = 1,
        val fuel: List<FuelLogEntity>,
        val services: List<ServiceLogEntity>,
        val reminders: List<MaintenanceReminderEntity>,
        val issues: List<IssueEntity>,
        val trips: List<TripEntity>,
        val checkIns: List<DailyCheckInEntity>,
        val expenses: List<ExpenseEntity>,
        val documents: List<DocumentEntity>
    )

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key) else null
    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key) else null
    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    fun parse(text: String): Parsed {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "Este archivo no es un respaldo de Copiloto NX" }
        fun parseBike(b: JSONObject) = BikeProfile(
            id = b.optInt("id", 1), brand = b.optString("brand"), model = b.optString("model"),
            displacementCc = b.optInt("displacementCc"), nickname = b.optString("nickname"),
            colorName = b.optString("colorName"), colorHex = b.optString("colorHex", "#0A84FF"),
            plate = b.optString("plate"), odometerKm = b.optDouble("odometerKm"),
            tankCapacityLiters = b.optDouble("tankCapacityLiters", 14.0),
            reserveLiters = b.optDouble("reserveLiters", 2.0),
            wearCostPerKm = b.optDouble("wearCostPerKm", 0.45), fuelFloatReliable = b.optBoolean("fuelFloatReliable", true), isExample = false
        )
        val bikesArray = root.optJSONArray("bikes")
        val bikes = if (bikesArray != null && bikesArray.length() > 0) {
            (0 until bikesArray.length()).mapNotNull { bikesArray.optJSONObject(it)?.let(::parseBike) }
        } else listOfNotNull(root.optJSONObject("bike")?.let(::parseBike))
        fun arr(key: String): List<JSONObject> {
            val a = root.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
        }
        return Parsed(
            bikes = bikes, activeBikeId = root.optInt("activeBikeId", bikes.firstOrNull()?.id ?: 1),
            fuel = arr("fuelLogs").map { f -> FuelLogEntity(bikeId = f.optInt("bikeId", 1),
                dateMillis = f.optLong("dateMillis"), liters = f.optDouble("liters"),
                pricePerLiter = f.optDouble("pricePerLiter"), totalPaid = f.optDouble("totalPaid"),
                odometerKm = f.optDoubleOrNull("odometerKm"), isFullTank = f.optBoolean("isFullTank", true),
                notes = f.optString("notes"), fuelType = f.optString("fuelType", "Magna"),
                stationName = f.optString("stationName"), gaugeState = f.optString("gaugeState").takeIf { it in setOf("", "RESERVA_PARPADEA", "RESERVA_ROJA", "LUCES_1", "LUCES_2", "LUCES_3", "LUCES_4") } ?: "") },
            services = arr("serviceLogs").map { s -> ServiceLogEntity(bikeId = s.optInt("bikeId", 1),
                dateMillis = s.optLong("dateMillis"), odometerKm = s.optDouble("odometerKm"),
                cost = s.optDouble("cost"), shopName = s.optString("shopName"),
                parts = s.optString("parts"), serviceType = s.optString("serviceType"),
                tireFrontBeforePsi = s.optDoubleOrNull("tireFrontBeforePsi"),
                tireFrontAfterPsi = s.optDoubleOrNull("tireFrontAfterPsi"),
                tireRearBeforePsi = s.optDoubleOrNull("tireRearBeforePsi"),
                tireRearAfterPsi = s.optDoubleOrNull("tireRearAfterPsi"),
                notes = s.optString("notes")) },
            reminders = arr("reminders").map { r -> MaintenanceReminderEntity(bikeId = r.optInt("bikeId", 1),
                title = r.optString("title"), type = r.optString("type", "KM"),
                intervalKm = r.optDoubleOrNull("intervalKm"), intervalDays = r.optIntOrNull("intervalDays"),
                lastDoneKm = r.optDoubleOrNull("lastDoneKm"), nextDueKm = r.optDoubleOrNull("nextDueKm"),
                nextDueDateMillis = r.optLongOrNull("nextDueDateMillis"), notes = r.optString("notes"),
                isActive = r.optBoolean("isActive", true)) },
            issues = arr("issues").map { i -> IssueEntity(bikeId = i.optInt("bikeId", 1),
                title = i.optString("title"), severity = i.optString("severity", "MEDIUM"),
                dateMillis = i.optLong("dateMillis"), odometerKm = i.optDouble("odometerKm"),
                notes = i.optString("notes"), isResolved = i.optBoolean("isResolved"),
                resolvedDateMillis = i.optLongOrNull("resolvedDateMillis")) },
            trips = arr("trips").map { t -> TripEntity(bikeId = t.optInt("bikeId", 1),
                dateMillis = t.optLong("dateMillis"), origin = t.optString("origin"),
                destination = t.optString("destination"), distanceKm = t.optDouble("distanceKm"),
                purpose = t.optString("purpose", "Personal"), estimatedCost = t.optDouble("estimatedCost"),
                notes = t.optString("notes"), startTimeMillis = t.optLong("startTimeMillis"),
                endTimeMillis = t.optLong("endTimeMillis"), totalTimeSeconds = t.optLong("totalTimeSeconds"),
                movingTimeSeconds = t.optLong("movingTimeSeconds"), avgSpeedKmh = t.optDouble("avgSpeedKmh"),
                maxSpeedKmh = t.optDouble("maxSpeedKmh"), stopCount = t.optInt("stopCount"),
                stoppedTimeSeconds = t.optLong("stoppedTimeSeconds"), urbanDistanceKm = t.optDouble("urbanDistanceKm"),
                urbanTimeSeconds = t.optLong("urbanTimeSeconds"), highwayDistanceKm = t.optDouble("highwayDistanceKm"),
                highwayTimeSeconds = t.optLong("highwayTimeSeconds"), expresswayDistanceKm = t.optDouble("expresswayDistanceKm"),
                expresswayTimeSeconds = t.optLong("expresswayTimeSeconds"), minAltitudeM = t.optDoubleOrNull("minAltitudeM"),
                maxAltitudeM = t.optDoubleOrNull("maxAltitudeM"), hasGpsData = t.optBoolean("hasGpsData"),
                isImportedGpx = t.optBoolean("isImportedGpx"), isPrivate = t.optBoolean("isPrivate", true),
                pointsJson = t.optString("pointsJson"), hasPassenger = t.optBoolean("hasPassenger"),
                odometerAdjustmentKm = t.optDouble("odometerAdjustmentKm", 0.0),
                confirmedOdometerKm = t.optDoubleOrNull("confirmedOdometerKm"),
                hasExtraLoad = t.optBoolean("hasExtraLoad"), heavyTraffic = t.optBoolean("heavyTraffic")) },
            checkIns = arr("dailyCheckIns").map { c -> DailyCheckInEntity(bikeId = c.optInt("bikeId", 1),
                dateMillis = c.optLong("dateMillis"), odometerKm = c.optDoubleOrNull("odometerKm"),
                distanceSource = c.optString("distanceSource", "MANUAL"), distanceKm = c.optDouble("distanceKm"),
                didRefuel = c.optBoolean("didRefuel"), hasPassenger = c.optBoolean("hasPassenger"),
                heavyTraffic = c.optBoolean("heavyTraffic"), hasExtraLoad = c.optBoolean("hasExtraLoad"),
                routeType = c.optString("routeType", "Ciudad"), stopsEstimate = c.optInt("stopsEstimate"),
                notes = c.optString("notes")) },
            expenses = arr("expenses").map { e -> ExpenseEntity(bikeId = e.optInt("bikeId", 1),
                dateMillis = e.optLong("dateMillis"), category = e.optString("category", "OTROS"),
                title = e.optString("title"), amount = e.optDouble("amount"), notes = e.optString("notes")) },
            documents = arr("documents").map { d -> DocumentEntity(bikeId = d.optInt("bikeId", 1),
                type = d.optString("type", "OTROS"), title = d.optString("title"),
                referenceNumber = d.optString("referenceNumber"), expiresAtMillis = d.optLongOrNull("expiresAtMillis"),
                notes = d.optString("notes")) }
        )
    }
}
