package com.example.ui.sheets

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.FuelLogEntity
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.logging.AppLog
import com.example.ui.components.NxBottomSheet
import com.example.ui.components.NxChoiceChips
import com.example.ui.components.NxDateField
import com.example.ui.components.NxHeroNumberField
import com.example.ui.components.NxSectionLabel
import com.example.ui.components.NxSegment
import com.example.ui.components.NxSegmentedControl
import com.example.ui.components.NxSheetFooter
import com.example.ui.components.NxTextField
import com.example.ui.components.NxToggleCard
import com.example.ui.components.NxWavyCircularProgressIndicator
import com.example.ui.components.SheetHeader
import com.example.ui.components.nxOnColor
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxCard
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxOutline
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxSurfaceSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextTertiary
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Tasks
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OdometerSheet(
    currentOdometerKm: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var value by remember { mutableStateOf(Formatters.plainNumber(currentOdometerKm)) }
    val parsed = Formatters.parseNumber(value)
    val isValid = parsed != null && parsed >= 0.0

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = "Odómetro actual",
            subtitle = "Mantenerlo actualizado mejora las estimaciones de combustible y recordatorios.",
            onCancel = onDismiss,
            icon = Icons.Rounded.Speed
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NxHeroNumberField(
                value = value,
                onValueChange = { value = it },
                label = "Kilometraje en tablero",
                suffix = "km",
                placeholder = "0",
                icon = Icons.Rounded.Speed,
                testTag = "odometer_sheet_input"
            )
        }
        NxSheetFooter(
            confirmEnabled = isValid,
            missingHint = "Escribe un odómetro válido en kilómetros.",
            onConfirm = {
                if (parsed != null) {
                    onSave(parsed)
                    onDismiss()
                }
            }
        )
    }
}

private data class StationSuggestion(val name: String, val distanceMeters: Int)

private fun formatStationDistance(meters: Int): String =
    if (meters < 1000) "$meters m" else String.format(java.util.Locale.US, "%.1f km", meters / 1000.0)

/**
 * Solicita una ubicación FRESCA al abrir registrar gasolina (`getCurrentLocation`),
 * con respaldo a `lastLocation` reciente si el GPS tarda en fijar, y devuelve varias
 * estaciones cercanas ordenadas por distancia. Nunca bloquea guardar si falta GPS o red.
 */
private fun fetchNearbyStations(context: Context): List<StationSuggestion> = runCatching {
    val fine = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return emptyList()

    val fused = LocationServices.getFusedLocationProviderClient(context)
    val cts = CancellationTokenSource()
    val freshLocation = runCatching {
        Tasks.await(
            fused.getCurrentLocation(
                if (fine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cts.token
            ),
            6, TimeUnit.SECONDS
        )
    }.getOrNull()
    cts.cancel()

    val location = freshLocation ?: runCatching {
        Tasks.await(fused.lastLocation, 3, TimeUnit.SECONDS)?.takeIf { loc ->
            System.currentTimeMillis() - loc.time <= 30 * 60_000L &&
                (!loc.hasAccuracy() || loc.accuracy <= 500f)
        }
    }.getOrNull() ?: return emptyList()

    val query = "[out:json][timeout:8];" +
        "(node[\"amenity\"=\"fuel\"](around:1800,${location.latitude},${location.longitude});" +
        "way[\"amenity\"=\"fuel\"](around:1800,${location.latitude},${location.longitude}););" +
        "out center tags 30;"
    val connection = (URL("https://overpass-api.de/api/interpreter").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        doOutput = true
        connectTimeout = 5_000
        readTimeout = 9_000
        setRequestProperty("User-Agent", "CopilotoNX/${BuildConfig.VERSION_NAME} (Android)")
        setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
    }
    try {
        connection.outputStream.use { out ->
            out.write(("data=" + URLEncoder.encode(query, "UTF-8")).toByteArray(Charsets.UTF_8))
        }
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val elements = JSONObject(body).optJSONArray("elements") ?: return emptyList()
        val byName = LinkedHashMap<String, StationSuggestion>()
        for (i in 0 until elements.length()) {
            val element = elements.optJSONObject(i) ?: continue
            val center = element.optJSONObject("center")
            val lat = if (element.has("lat")) element.optDouble("lat") else center?.optDouble("lat") ?: continue
            val lon = if (element.has("lon")) element.optDouble("lon") else center?.optDouble("lon") ?: continue
            if (lat.isNaN() || lon.isNaN()) continue
            val tags = element.optJSONObject("tags") ?: continue
            val name = listOf("name", "brand", "operator")
                .firstNotNullOfOrNull { key -> tags.optString(key).trim().takeIf { it.isNotEmpty() } }
                ?: continue
            val distance = haversineMeters(location.latitude, location.longitude, lat, lon).toInt()
            if (distance <= 2_000) {
                val key = name.lowercase(java.util.Locale.getDefault())
                val prev = byName[key]
                if (prev == null || distance < prev.distanceMeters) {
                    byName[key] = StationSuggestion(name, distance)
                }
            }
        }
        byName.values.sortedBy { it.distanceMeters }.take(6)
    } finally {
        connection.disconnect()
    }
}.getOrDefault(emptyList())

private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return earthRadius * 2 * atan2(sqrt(a), sqrt(1 - a))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FuelLogSheet(
    existing: FuelLogEntity?,
    defaultOdometer: Double?,
    defaultPrice: Double?,
    favoriteStations: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (FuelLogEntity) -> Unit
) {
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: Formatters.todayMillis()) }
    var liters by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.liters) } ?: "") }
    var price by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.pricePerLiter) } ?: defaultPrice?.let { Formatters.plainNumber(it) } ?: "") }
    var total by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.totalPaid) } ?: "") }
    var odometer by remember { mutableStateOf(existing?.odometerKm?.let { Formatters.plainNumber(it) } ?: (if (existing == null) defaultOdometer?.let { Formatters.plainNumber(it) } ?: "" else "")) }
    var isFullTank by remember { mutableStateOf(existing?.isFullTank ?: true) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var fuelType by remember { mutableStateOf(existing?.fuelType?.ifBlank { "Magna" } ?: "Magna") }
    var stationName by remember { mutableStateOf(existing?.stationName ?: "") }
    var gaugeState by remember { mutableStateOf(existing?.gaugeState ?: "") }
    var timeText by remember {
        mutableStateOf(
            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(existing?.dateMillis ?: System.currentTimeMillis()))
        )
    }

    // Ubicación fresca al abrir registrar gasolina; nunca bloquea guardar si no hay GPS o red.
    val context = LocalContext.current
    var nearbyStations by remember { mutableStateOf<List<StationSuggestion>>(emptyList()) }
    var searchingStation by remember { mutableStateOf(false) }
    var stationSearchAttempt by remember { mutableIntStateOf(0) }
    val hasLocationPermission = remember(context) {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
    LaunchedEffect(stationSearchAttempt) {
        if ((existing == null || stationSearchAttempt > 0) && hasLocationPermission) {
            searchingStation = true
            nearbyStations = withContext(Dispatchers.IO) { fetchNearbyStations(context) }
            searchingStation = false
            AppLog.init(context)
            AppLog.log("gasolinera", "estaciones cercanas encontradas=${nearbyStations.size}")
        }
    }

    val litersNum = Formatters.parseNumber(liters) ?: 0.0
    val totalNum = Formatters.parseNumber(total) ?: 0.0
    val priceNum = Formatters.parseNumber(price) ?: 0.0
    val isValid = litersNum > 0.0 && (totalNum > 0.0 || priceNum > 0.0)

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (existing == null) "Registrar gasolina" else "Editar carga",
            subtitle = "Solo necesitas litros y total; lo demás es opcional y puedes corregirlo después.",
            onCancel = onDismiss,
            icon = Icons.Rounded.LocalGasStation
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NxSegmentedControl(
                options = listOf(
                    NxSegment("Magna", accent = NxMint),
                    NxSegment("Premium", accent = NxRed)
                ),
                selectedIndex = if (fuelType == "Premium") 1 else 0,
                onSelect = { fuelType = if (it == 1) "Premium" else "Magna" }
            )
            NxHeroNumberField(
                value = total,
                onValueChange = { raw ->
                    total = raw
                    val l = Formatters.parseNumber(liters)
                    val t = Formatters.parseNumber(raw)
                    if (l != null && t != null && l > 0) {
                        price = Formatters.plainNumber(t / l)
                    }
                },
                label = "Total pagado",
                prefix = "$",
                icon = Icons.Rounded.AttachMoney,
                testTag = "fuel_total_input"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NxTextField(
                    value = liters,
                    onValueChange = { raw ->
                        liters = raw
                        val l = Formatters.parseNumber(raw)
                        val p = Formatters.parseNumber(price)
                        if (l != null && p != null && p > 0) {
                            total = Formatters.plainNumber(l * p)
                        }
                    },
                    label = "Litros",
                    suffix = "L",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "fuel_liters_input",
                    icon = Icons.Rounded.WaterDrop,
                    emphasized = true
                )
                NxTextField(
                    value = price,
                    onValueChange = { raw ->
                        price = raw
                        val l = Formatters.parseNumber(liters)
                        val p = Formatters.parseNumber(raw)
                        if (l != null && p != null && l > 0) {
                            total = Formatters.plainNumber(l * p)
                        }
                    },
                    label = "Precio / L",
                    prefix = "$",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "fuel_price_input",
                    icon = Icons.Rounded.AttachMoney,
                    emphasized = true
                )
            }
            NxTextField(
                value = odometer,
                onValueChange = { odometer = it },
                label = "Odómetro",
                placeholder = "Opcional",
                suffix = "km",
                keyboardType = KeyboardType.Decimal,
                testTag = "fuel_odometer_input",
                icon = Icons.Rounded.Speed,
                emphasized = true
            )
            if (defaultOdometer != null && existing == null) {
                Text(
                    text = "Último odómetro conocido: ${Formatters.kmInt(defaultOdometer)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            NxToggleCard(
                title = if (isFullTank) "Tanque lleno" else "Carga parcial",
                subtitle = if (isFullTank) {
                    "Se usará como punto confirmado lleno a lleno"
                } else {
                    "Se acumulará hasta tu próximo tanque lleno"
                },
                icon = Icons.Rounded.LocalGasStation,
                checked = isFullTank,
                onCheckedChange = { isFullTank = it }
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NxSectionLabel("Luces del tablero antes de cargar (opcional)")
                NxChoiceChips(
                    options = listOf("", "RESERVA_PARPADEA", "RESERVA_ROJA", "LUCES_1", "LUCES_2", "LUCES_3", "LUCES_4"),
                    selected = gaugeState,
                    label = { value -> when (value) {
                        "" -> "No registrar"
                        "RESERVA_PARPADEA" -> "Reserva parpadea"
                        "RESERVA_ROJA" -> "Reserva roja"
                        else -> value.removePrefix("LUCES_") + " luz" + if (value == "LUCES_1") "" else "ces"
                    } },
                    onSelect = { gaugeState = it }
                )
                Text(
                    "Es una señal manual débil; no cambia el cálculo lleno a lleno ni se presenta como nivel real.",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NxDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.weight(1.4f))
                NxTextField(
                    value = timeText,
                    onValueChange = { timeText = it },
                    label = "Hora",
                    placeholder = "13:00",
                    modifier = Modifier.weight(1f),
                    testTag = "fuel_time_input",
                    icon = Icons.Rounded.Schedule
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val scheme = MaterialTheme.colorScheme
                NxTextField(
                    value = stationName,
                    onValueChange = { stationName = it },
                    label = "Gasolinera (opcional)",
                    placeholder = "Buscar o escribir ej. Pemex Tenango",
                    testTag = "fuel_station_input",
                    icon = Icons.Rounded.LocationOn
                )

                val trimmedInput = stationName.trim()
                val filteredNearby = remember(nearbyStations, trimmedInput) {
                    if (trimmedInput.isBlank()) nearbyStations
                    else nearbyStations.filter { it.name.contains(trimmedInput, ignoreCase = true) }
                }
                val filteredFavorites = remember(favoriteStations, trimmedInput) {
                    if (trimmedInput.isBlank()) favoriteStations
                    else favoriteStations.filter { it.contains(trimmedInput, ignoreCase = true) }
                }
                val exactMatchExists = remember(nearbyStations, favoriteStations, trimmedInput) {
                    trimmedInput.isNotBlank() && (
                        nearbyStations.any { it.name.equals(trimmedInput, ignoreCase = true) } ||
                            favoriteStations.any { it.equals(trimmedInput, ignoreCase = true) }
                        )
                }

                // Confirmación explícita para selección manual cuando el usuario escribe un nombre nuevo
                if (trimmedInput.isNotBlank() && !exactMatchExists) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.primaryContainer,
                        onClick = { stationName = trimmedInput },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Seleccionada: \"$trimmedInput\"",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (hasLocationPermission) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (searchingStation) {
                                NxWavyCircularProgressIndicator(
                                    size = 20.dp,
                                    strokeWidth = 2.5.dp,
                                    amplitude = 1.2.dp,
                                    waveCount = 8,
                                    color = scheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                text = when {
                                    searchingStation -> "Buscando gasolineras cercanas…"
                                    nearbyStations.isNotEmpty() -> "Cerca de ti (${nearbyStations.size})"
                                    else -> "Sin estaciones cercanas detectadas"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh,
                            enabled = !searchingStation,
                            onClick = { stationSearchAttempt++ },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Actualizar ubicación",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Actualizar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.primary
                                )
                            }
                        }
                    }
                }

                if (filteredNearby.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredNearby.forEach { suggestion ->
                            val selected = stationName.trim().equals(suggestion.name, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) scheme.primaryContainer else scheme.surfaceContainer,
                                onClick = { stationName = suggestion.name },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) scheme.primary else scheme.surfaceContainerHigh
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.LocalGasStation,
                                            contentDescription = null,
                                            tint = if (selected) scheme.onPrimary else scheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.name,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) scheme.onPrimaryContainer else scheme.onSurface
                                        )
                                        Text(
                                            text = "A ${formatStationDistance(suggestion.distanceMeters)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (selected) "Elegida" else "Elegir",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) scheme.onPrimaryContainer else scheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredFavorites.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredFavorites.take(6).forEach { station ->
                            val selected = stationName.trim().equals(station, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
                                onClick = { stationName = station },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        station,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) scheme.onPrimary else scheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
            NxTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notas (opcional)",
                placeholder = "Observación opcional",
                singleLine = false,
                icon = Icons.Rounded.Edit
            )
        }
        NxSheetFooter(
            confirmEnabled = isValid,
            missingHint = when {
                litersNum <= 0.0 -> "Faltan los litros cargados."
                totalNum <= 0.0 && priceNum <= 0.0 -> "Falta el total pagado o el precio por litro."
                else -> null
            },
            onConfirm = {
                val finalPrice = if (priceNum > 0) priceNum else (totalNum / litersNum)
                val finalTotal = if (totalNum > 0) totalNum else (litersNum * finalPrice)
                onSave(
                    FuelLogEntity(
                        id = existing?.id ?: 0L,
                        bikeId = existing?.bikeId ?: 1,
                        dateMillis = run {
                            val parts = timeText.split(":")
                            val cal = java.util.Calendar.getInstance().apply { timeInMillis = dateMillis }
                            val hh = parts.getOrNull(0)?.toIntOrNull()
                            val mm = parts.getOrNull(1)?.toIntOrNull()
                            if (hh != null && mm != null && hh in 0..23 && mm in 0..59) {
                                cal.set(java.util.Calendar.HOUR_OF_DAY, hh)
                                cal.set(java.util.Calendar.MINUTE, mm)
                            }
                            cal.timeInMillis
                        },
                        liters = litersNum,
                        pricePerLiter = finalPrice,
                        totalPaid = finalTotal,
                        odometerKm = Formatters.parseNumber(odometer),
                        isFullTank = isFullTank,
                        notes = notes.trim(),
                        fuelType = fuelType,
                        stationName = stationName.trim(),
                        gaugeState = gaugeState,
                        isExample = existing?.isExample ?: false
                    )
                )
                onDismiss()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripSheet(
    existing: TripEntity?,
    defaultCostPerKm: Double,
    onDismiss: () -> Unit,
    onSave: (TripEntity) -> Unit
) {
    val purposes = listOf("Trabajo", "Entrega", "Mandado", "Personal", "Otro")
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: Formatters.todayMillis()) }
    var origin by remember { mutableStateOf(existing?.origin ?: "") }
    var destination by remember { mutableStateOf(existing?.destination ?: "") }
    var distance by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.distanceKm) } ?: "") }
    var purpose by remember { mutableStateOf(existing?.purpose ?: "Trabajo") }
    var estCost by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.estimatedCost) } ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    val distNum = Formatters.parseNumber(distance) ?: 0.0
    val isValid = origin.isNotBlank() && destination.isNotBlank() && distNum > 0.0

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (existing == null) "Nuevo viaje manual" else "Editar viaje",
            subtitle = "Anota lo que recuerdes; puedes editarlo después. Sin GPS y sin presión.",
            onCancel = onDismiss,
            icon = Icons.Rounded.Route
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NxTextField(
                origin, { origin = it }, "Origen",
                placeholder = "Ej. Casa",
                testTag = "trip_origin_input",
                icon = Icons.Rounded.MyLocation,
                emphasized = true
            )
            NxTextField(
                destination, { destination = it }, "Destino",
                placeholder = "Ej. Centro",
                testTag = "trip_dest_input",
                icon = Icons.Rounded.Flag,
                emphasized = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NxTextField(
                    value = distance,
                    onValueChange = { raw ->
                        distance = raw
                        val d = Formatters.parseNumber(raw)
                        if (d != null && d > 0) {
                            estCost = Formatters.plainNumber(d * defaultCostPerKm)
                        }
                    },
                    label = "Kilómetros",
                    suffix = "km",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "trip_distance_input",
                    icon = Icons.Rounded.Route,
                    emphasized = true
                )
                NxTextField(
                    value = estCost,
                    onValueChange = { estCost = it },
                    label = "Costo estimado",
                    prefix = "$",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.AttachMoney,
                    emphasized = true
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NxSectionLabel("Motivo")
                NxChoiceChips(
                    options = purposes,
                    selected = purpose,
                    label = { it },
                    onSelect = { purpose = it }
                )
            }
            NxDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it })
            NxTextField(
                notes, { notes = it }, "Notas (opcional)",
                singleLine = false,
                icon = Icons.Rounded.Edit
            )
        }
        NxSheetFooter(
            confirmEnabled = isValid,
            missingHint = when {
                origin.isBlank() -> "Falta el origen."
                destination.isBlank() -> "Falta el destino."
                distNum <= 0.0 -> "Falta la distancia en kilómetros."
                else -> null
            },
            onConfirm = {
                val cost = Formatters.parseNumber(estCost) ?: (distNum * defaultCostPerKm)
                onSave(
                    TripEntity(
                        id = existing?.id ?: 0L,
                        dateMillis = dateMillis,
                        origin = origin.trim(),
                        destination = destination.trim(),
                        distanceKm = distNum,
                        purpose = purpose,
                        estimatedCost = cost,
                        notes = notes.trim(),
                        isExample = existing?.isExample ?: false
                    )
                )
                onDismiss()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseSheet(
    existing: ExpenseEntity?,
    onDismiss: () -> Unit,
    onSave: (ExpenseEntity) -> Unit
) {
    // Gasolina & Servicios auto-aggregate from their logs, so default manual expenses to Refacciones
    val categories = ExpenseCategory.entries
    var dateMillis by remember { mutableLongStateOf(existing?.dateMillis ?: Formatters.todayMillis()) }
    var selectedCategory by remember {
        mutableStateOf(
            existing?.let { runCatching { ExpenseCategory.valueOf(it.category) }.getOrNull() }
                ?: ExpenseCategory.REFACCIONES
        )
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amount by remember { mutableStateOf(existing?.let { Formatters.plainNumber(it.amount) } ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    val amtNum = Formatters.parseNumber(amount) ?: 0.0
    val isValid = title.isNotBlank() && amtNum > 0.0

    NxBottomSheet(onDismiss = onDismiss) {
        SheetHeader(
            title = if (existing == null) "Registrar gasto" else "Editar gasto",
            subtitle = "Solo extras: gasolina y servicios ya se suman solos.",
            onCancel = onDismiss,
            icon = Icons.Rounded.AccountBalanceWallet
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NxHeroNumberField(
                value = amount,
                onValueChange = { amount = it },
                label = "Monto",
                prefix = "$",
                icon = Icons.Rounded.AttachMoney,
                testTag = "expense_amount_input"
            )
            NxTextField(
                title, { title = it }, "Concepto",
                placeholder = "Ej. Casco, bujía, mensualidad seguro",
                testTag = "expense_title_input",
                icon = Icons.Rounded.Receipt,
                emphasized = true
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NxSectionLabel("Categoría")
                NxChoiceChips(
                    options = categories,
                    selected = selectedCategory,
                    label = { it.label },
                    onSelect = { selectedCategory = it },
                    icon = { category ->
                        when (category) {
                            ExpenseCategory.GASOLINA -> Icons.Rounded.LocalGasStation
                            ExpenseCategory.SERVICIOS -> Icons.Rounded.Build
                            ExpenseCategory.REFACCIONES -> Icons.Rounded.Handyman
                            ExpenseCategory.ACCESORIOS -> Icons.Rounded.Star
                            ExpenseCategory.MULTAS -> Icons.Rounded.WarningAmber
                            ExpenseCategory.SEGURO -> Icons.Rounded.Shield
                            ExpenseCategory.OTROS -> Icons.Rounded.Receipt
                        }
                    }
                )
            }
            NxDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it })
            NxTextField(
                notes, { notes = it }, "Notas (opcional)",
                singleLine = false,
                icon = Icons.Rounded.Edit
            )
        }
        NxSheetFooter(
            confirmEnabled = isValid,
            missingHint = when {
                title.isBlank() -> "Falta el concepto del gasto."
                amtNum <= 0.0 -> "Falta el monto."
                else -> null
            },
            onConfirm = {
                onSave(
                    ExpenseEntity(
                        id = existing?.id ?: 0L,
                        dateMillis = dateMillis,
                        category = selectedCategory.name,
                        title = title.trim(),
                        amount = amtNum,
                        notes = notes.trim(),
                        isExample = existing?.isExample ?: false
                    )
                )
                onDismiss()
            }
        )
    }
}
