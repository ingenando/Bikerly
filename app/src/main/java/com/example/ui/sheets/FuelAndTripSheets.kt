package com.example.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.FuelLogEntity
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.ui.components.IosDateField
import com.example.ui.components.IosTextField
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.SheetHeader
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosBlueSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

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

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = "Odómetro actual",
                subtitle = "Mantenerlo actualizado mejora las estimaciones de combustible y recordatorios.",
                onCancel = onDismiss,
                confirmEnabled = isValid,
                missingHint = "Escribe un odómetro válido en kilómetros.",
                onConfirm = {
                    if (parsed != null) {
                        onSave(parsed)
                        onDismiss()
                    }
                }
            )
            IosTextField(
                value = value,
                onValueChange = { value = it },
                label = "Kilometraje en tablero",
                suffix = "km",
                keyboardType = KeyboardType.Decimal,
                testTag = "odometer_sheet_input"
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    var timeText by remember {
        mutableStateOf(
            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(existing?.dateMillis ?: System.currentTimeMillis()))
        )
    }

    val litersNum = Formatters.parseNumber(liters) ?: 0.0
    val totalNum = Formatters.parseNumber(total) ?: 0.0
    val priceNum = Formatters.parseNumber(price) ?: 0.0
    val isValid = litersNum > 0.0 && (totalNum > 0.0 || priceNum > 0.0)

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = if (existing == null) "Registrar gasolina" else "Editar carga",
                subtitle = "El rendimiento exacto se calcula con cargas marcadas como tanque lleno.",
                onCancel = onDismiss,
                confirmEnabled = isValid,
                missingHint = when { litersNum <= 0.0 -> "Faltan los litros cargados."; totalNum <= 0.0 && priceNum <= 0.0 -> "Falta el total pagado o el precio por litro."; else -> null },
                onConfirm = {
                    val finalPrice = if (priceNum > 0) priceNum else (totalNum / litersNum)
                    val finalTotal = if (totalNum > 0) totalNum else (litersNum * finalPrice)
                    onSave(
                        FuelLogEntity(
                            id = existing?.id ?: 0L,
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
                            isExample = existing?.isExample ?: false
                        )
                    )
                    onDismiss()
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it }, modifier = Modifier.weight(1.4f))
                IosTextField(
                    value = timeText,
                    onValueChange = { timeText = it },
                    label = "Hora",
                    placeholder = "13:00",
                    modifier = Modifier.weight(1f),
                    testTag = "fuel_time_input"
                )
            }
            Text("Tipo de gasolina", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Magna", "Premium").forEach { option ->
                    val selected = fuelType == option
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) IosBlue else GlassSurfaceElevated,
                        modifier = Modifier.weight(1f).clickable { fuelType = option }
                    ) {
                        Text(
                            text = if (option == "Magna") "Magna (verde)" else "Premium (roja)",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = if (selected) Color.White else TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }
            IosTextField(
                value = stationName,
                onValueChange = { stationName = it },
                label = "Gasolinera (opcional)",
                placeholder = "Ej. Pemex Tenango",
                testTag = "fuel_station_input"
            )
            if (favoriteStations.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    favoriteStations.take(6).forEach { station ->
                        Surface(
                            shape = CircleShape,
                            color = if (stationName == station) IosBlueSoft else GlassSurfaceElevated,
                            modifier = Modifier.clickable { stationName = station }
                        ) {
                            Text(station, style = MaterialTheme.typography.labelLarge, color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }
            }
            if (defaultOdometer != null && existing == null) {
                Text(
                    text = "Último odómetro conocido: ${Formatters.kmInt(defaultOdometer)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosTextField(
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
                    testTag = "fuel_liters_input"
                )
                IosTextField(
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
                    testTag = "fuel_price_input"
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosTextField(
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
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "fuel_total_input"
                )
                IosTextField(
                    value = odometer,
                    onValueChange = { odometer = it },
                    label = "Odómetro",
                    placeholder = "Opcional",
                    suffix = "km",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "fuel_odometer_input"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFullTank) "Tanque lleno" else "Carga parcial",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary
                    )
                    Text(
                        text = if (isFullTank) "Se usará como punto confirmado lleno a lleno" else "Se acumulará hasta tu próximo tanque lleno",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextTertiary
                    )
                }
                Switch(
                    checked = isFullTank,
                    onCheckedChange = { isFullTank = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = IosBlue)
                )
            }
            IosTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notas (opcional)",
                placeholder = "Observación opcional",
                singleLine = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = if (existing == null) "Nuevo viaje manual" else "Editar viaje",
                subtitle = "Sin rastreo GPS ni rutas automáticas.",
                onCancel = onDismiss,
                confirmEnabled = isValid,
                missingHint = when { origin.isBlank() -> "Falta el origen."; destination.isBlank() -> "Falta el destino."; distNum <= 0.0 -> "Falta la distancia en kilómetros."; else -> null },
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
            IosDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosTextField(origin, { origin = it }, "Origen", placeholder = "Ej. Casa", modifier = Modifier.weight(1f), testTag = "trip_origin_input")
                IosTextField(destination, { destination = it }, "Destino", placeholder = "Ej. Centro", modifier = Modifier.weight(1f), testTag = "trip_dest_input")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IosTextField(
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
                    testTag = "trip_distance_input"
                )
                IosTextField(
                    value = estCost,
                    onValueChange = { estCost = it },
                    label = "Costo estimado",
                    prefix = "$",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Motivo", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                purposes.forEach { p ->
                    val selected = p == purpose
                    Surface(
                        shape = CircleShape,
                        color = if (selected) IosBlueSoft else TextPrimary.copy(alpha = 0.06f),
                        onClick = { purpose = p },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = p,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) IosBlue else TextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
            IosTextField(notes, { notes = it }, "Notas (opcional)", singleLine = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    IosBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = if (existing == null) "Registrar gasto" else "Editar gasto",
                subtitle = "Gasolina y servicios se suman solos desde sus secciones.",
                onCancel = onDismiss,
                confirmEnabled = isValid,
                missingHint = when { title.isBlank() -> "Falta el concepto del gasto."; amtNum <= 0.0 -> "Falta el monto."; else -> null },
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
            IosDateField("Fecha", dateMillis, onDateSelected = { dateMillis = it })
            Text("Categoría", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    val selected = cat == selectedCategory
                    Surface(
                        shape = CircleShape,
                        color = if (selected) IosBlueSoft else TextPrimary.copy(alpha = 0.06f),
                        onClick = { selectedCategory = cat },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) IosBlue else TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }
            }
            IosTextField(title, { title = it }, "Concepto", placeholder = "Ej. Casco, bujía, mensualidad seguro", testTag = "expense_title_input")
            IosTextField(amount, { amount = it }, "Monto", prefix = "$", keyboardType = KeyboardType.Decimal, testTag = "expense_amount_input")
            IosTextField(notes, { notes = it }, "Notas (opcional)", singleLine = false)
        }
    }
}
