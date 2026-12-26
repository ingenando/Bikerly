package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BikeProfile
import com.example.data.FuelLogEntity
import com.example.domain.Formatters
import com.example.ui.components.AmbientOledBackdrop
import com.example.ui.components.BikeColorSwatchPicker
import com.example.ui.components.NxCard
import com.example.ui.components.NxDateField
import com.example.ui.components.NxTextField
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.SecondaryNxButton
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun OnboardingScreen(
    onComplete: (BikeProfile, FuelLogEntity?) -> Unit,
    onRestoreBackup: (Uri) -> Unit
) {
    // Step 0 = Bienvenida, Step 1 = Datos de tu moto, Step 2 = Primera carga (opcional)
    var step by remember { mutableIntStateOf(0) }

    // Bike profile fields (empty initially — zero pre-seeded personal data)
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var cc by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var colorName by remember { mutableStateOf("Verde oscuro") }
    var colorHex by remember { mutableStateOf("#2D6A4F") }
    var plate by remember { mutableStateOf("") }
    var odometer by remember { mutableStateOf("") }
    var tankCapacity by remember { mutableStateOf("14") }
    var reserveLiters by remember { mutableStateOf("2") }

    // Optional first fuel log fields
    var fuelDate by remember { mutableLongStateOf(Formatters.todayMillis()) }
    var fuelLiters by remember { mutableStateOf("") }
    var fuelPrice by remember { mutableStateOf("") }
    var fuelTotal by remember { mutableStateOf("") }
    var fuelOdo by remember { mutableStateOf("") }
    var fuelFull by remember { mutableStateOf(true) }

    BackHandler(enabled = step > 0) {
        step -= 1
    }

    fun buildBike(): BikeProfile {
        return BikeProfile(
            id = 1,
            brand = brand.trim().ifBlank { "Mi Moto" },
            model = model.trim().ifBlank { "Urbana" },
            displacementCc = cc.trim().toIntOrNull()?.coerceIn(49, 2500) ?: 150,
            nickname = nickname.trim().ifBlank { model.trim().ifBlank { brand.trim().ifBlank { "Mi Moto" } } },
            colorName = colorName,
            colorHex = colorHex,
            plate = plate.trim().uppercase(),
            odometerKm = Formatters.parseNumber(odometer) ?: 0.0,
            tankCapacityLiters = (Formatters.parseNumber(tankCapacity) ?: 14.0).coerceIn(3.0, 40.0),
            reserveLiters = (Formatters.parseNumber(reserveLiters) ?: 2.0).coerceIn(0.5, 8.0),
            isExample = false
        )
    }

    val bikeValid = brand.isNotBlank() && model.isNotBlank() && (Formatters.parseNumber(odometer) != null)

    AmbientOledBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut())
                    }
                },
                label = "onboardingStep"
            ) { currentStep ->
                when (currentStep) {
                    0 -> WelcomeStep(
                        onStart = { step = 1 },
                        onRestoreBackup = onRestoreBackup
                    )
                    1 -> BikeSetupStep(
                        brand = brand,
                        onBrand = { brand = it },
                        model = model,
                        onModel = { model = it },
                        cc = cc,
                        onCc = { cc = it },
                        nickname = nickname,
                        onNickname = { nickname = it },
                        colorHex = colorHex,
                        onColor = { name, hex ->
                            colorName = name
                            colorHex = hex
                        },
                        plate = plate,
                        onPlate = { plate = it },
                        odometer = odometer,
                        onOdometer = { odometer = it },
                        tankCapacity = tankCapacity,
                        onTankCapacity = { tankCapacity = it },
                        reserveLiters = reserveLiters,
                        onReserveLiters = { reserveLiters = it },
                        isValid = bikeValid,
                        onBack = { step = 0 },
                        onNext = {
                            if (fuelOdo.isBlank()) fuelOdo = odometer
                            step = 2
                        }
                    )
                    2 -> FirstFuelStep(
                        dateMillis = fuelDate,
                        onDate = { fuelDate = it },
                        liters = fuelLiters,
                        onLiters = { raw ->
                            fuelLiters = raw
                            val l = Formatters.parseNumber(raw)
                            val p = Formatters.parseNumber(fuelPrice)
                            if (l != null && p != null) {
                                fuelTotal = Formatters.plainNumber(l * p)
                            }
                        },
                        pricePerLiter = fuelPrice,
                        onPrice = { raw ->
                            fuelPrice = raw
                            val l = Formatters.parseNumber(fuelLiters)
                            val p = Formatters.parseNumber(raw)
                            if (l != null && p != null) {
                                fuelTotal = Formatters.plainNumber(l * p)
                            }
                        },
                        totalPaid = fuelTotal,
                        onTotal = { fuelTotal = it },
                        odometer = fuelOdo,
                        onOdometer = { fuelOdo = it },
                        isFullTank = fuelFull,
                        onFullTank = { fuelFull = it },
                        onBack = { step = 1 },
                        onSkip = { onComplete(buildBike(), null) },
                        onSave = {
                            val l = Formatters.parseNumber(fuelLiters) ?: 0.0
                            val t = Formatters.parseNumber(fuelTotal) ?: 0.0
                            val p = Formatters.parseNumber(fuelPrice) ?: (if (l > 0) t / l else 0.0)
                            val finalTotal = if (t > 0) t else l * p
                            val odo = Formatters.parseNumber(fuelOdo)
                            val fuel = if (l > 0 && finalTotal > 0) {
                                FuelLogEntity(
                                    dateMillis = fuelDate,
                                    liters = l,
                                    pricePerLiter = p,
                                    totalPaid = finalTotal,
                                    odometerKm = odo,
                                    isFullTank = fuelFull,
                                    notes = "",
                                    isExample = false
                                )
                            } else null
                            onComplete(buildBike(), fuel)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    onStart: () -> Unit,
    onRestoreBackup: (Uri) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_onboarding_moto) else null
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) onRestoreBackup(uri) }
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = NxMintSoft,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = NxMint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "100% local y privado",
                    style = MaterialTheme.typography.labelLarge,
                    color = NxMint
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Copiloto NX",
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Control sereno y exacto de gasolina, servicios, gastos, viajes y documentos de tu moto. Todo guardado en tu teléfono.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(28.dp))
        ) {
            AsyncImage(
                model = R.drawable.img_onboarding_moto,
                contentDescription = "Ilustración minimalista de motocicleta",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, OledBlack.copy(alpha = 0.55f))
                        )
                    )
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryNxButton(
                text = "Registrar mi moto",
                icon = Icons.Rounded.TwoWheeler,
                onClick = onStart,
                testTag = "onboarding_start_button"
            )
            SecondaryNxButton(
                text = "¿Tienes una copia de seguridad? Restaurarla",
                onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                tint = TextSecondary,
                testTag = "onboarding_restore_button"
            )
            Text(
                text = "Restaura tu respaldo JSON de Copiloto NX o empieza desde cero registrando tu moto.",
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun BikeSetupStep(
    brand: String,
    onBrand: (String) -> Unit,
    model: String,
    onModel: (String) -> Unit,
    cc: String,
    onCc: (String) -> Unit,
    nickname: String,
    onNickname: (String) -> Unit,
    colorHex: String,
    onColor: (String, String) -> Unit,
    plate: String,
    onPlate: (String) -> Unit,
    odometer: String,
    onOdometer: (String) -> Unit,
    tankCapacity: String,
    onTankCapacity: (String) -> Unit,
    reserveLiters: String,
    onReserveLiters: (String) -> Unit,
    isValid: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepProgressBar(current = 1, total = 2)
        Column {
            Text(
                text = "Tu motocicleta",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Estos datos se guardan solo en este dispositivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        NxCard(
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        value = brand,
                        onValueChange = onBrand,
                        label = "Marca",
                        placeholder = "Ej. Italika",
                        modifier = Modifier.weight(1f),
                        testTag = "onboarding_brand_input"
                    )
                    NxTextField(
                        value = model,
                        onValueChange = onModel,
                        label = "Modelo",
                        placeholder = "Ej. FT200 GTS",
                        modifier = Modifier.weight(1f),
                        testTag = "onboarding_model_input"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        value = cc,
                        onValueChange = onCc,
                        label = "Cilindrada",
                        placeholder = "200",
                        suffix = "cc",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(0.9f),
                        testTag = "onboarding_cc_input"
                    )
                    NxTextField(
                        value = nickname,
                        onValueChange = onNickname,
                        label = "Apodo (opcional)",
                        placeholder = "Cómo la llamas",
                        modifier = Modifier.weight(1.3f),
                        testTag = "onboarding_nickname_input"
                    )
                }
                BikeColorSwatchPicker(selectedHex = colorHex, onSelect = onColor)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        value = odometer,
                        onValueChange = onOdometer,
                        label = "Odómetro actual",
                        placeholder = "0",
                        suffix = "km",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1.1f),
                        testTag = "onboarding_odometer_input"
                    )
                    NxTextField(
                        value = plate,
                        onValueChange = onPlate,
                        label = "Placa (opcional)",
                        placeholder = "Sin placa",
                        modifier = Modifier.weight(1f),
                        testTag = "onboarding_plate_input"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        value = tankCapacity,
                        onValueChange = onTankCapacity,
                        label = "Tanque aprox.",
                        placeholder = "14",
                        suffix = "L",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    NxTextField(
                        value = reserveLiters,
                        onValueChange = onReserveLiters,
                        label = "Reserva aprox.",
                        placeholder = "2",
                        suffix = "L",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isValid) {
                Text(
                    text = "Completa marca, modelo y odómetro para continuar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            PrimaryNxButton(
                text = "Continuar",
                enabled = isValid,
                onClick = onNext,
                testTag = "onboarding_next_button"
            )
            SecondaryNxButton(text = "Atrás", onClick = onBack)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FirstFuelStep(
    dateMillis: Long,
    onDate: (Long) -> Unit,
    liters: String,
    onLiters: (String) -> Unit,
    pricePerLiter: String,
    onPrice: (String) -> Unit,
    totalPaid: String,
    onTotal: (String) -> Unit,
    odometer: String,
    onOdometer: (String) -> Unit,
    isFullTank: Boolean,
    onFullTank: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onSave: () -> Unit
) {
    val canSave = (Formatters.parseNumber(liters) ?: 0.0) > 0.0 &&
        ((Formatters.parseNumber(totalPaid) ?: 0.0) > 0.0 || (Formatters.parseNumber(pricePerLiter) ?: 0.0) > 0.0)

    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepProgressBar(current = 2, total = 2)
        Column {
            Text(
                text = "Primera carga",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Puedes registrar tu última recarga ahora para empezar a estimar tu rendimiento, o saltar este paso.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        NxCard(contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NxDateField(label = "Fecha", dateMillis = dateMillis, onDateSelected = onDate)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        value = liters,
                        onValueChange = onLiters,
                        label = "Litros",
                        placeholder = "0.0",
                        suffix = "L",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    NxTextField(
                        value = pricePerLiter,
                        onValueChange = onPrice,
                        label = "Precio por litro",
                        placeholder = "0.00",
                        prefix = "$",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(
                        value = totalPaid,
                        onValueChange = onTotal,
                        label = "Total pagado",
                        placeholder = "0.00",
                        prefix = "$",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    NxTextField(
                        value = odometer,
                        onValueChange = onOdometer,
                        label = "Odómetro",
                        placeholder = "Opcional",
                        suffix = "km",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tanque lleno",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = TextPrimary
                        )
                        Text(
                            text = "Necesario para cálculo lleno a lleno",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextTertiary
                        )
                    }
                    Switch(
                        checked = isFullTank,
                        onCheckedChange = onFullTank,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NxBlue
                        )
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!canSave) {
                Text(
                    text = "Para guardar la carga faltan los litros y el total pagado o el precio por litro. También puedes saltar este paso.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            PrimaryNxButton(
                text = "Guardar y comenzar",
                icon = Icons.Rounded.LocalGasStation,
                enabled = canSave,
                onClick = onSave,
                testTag = "onboarding_save_fuel_button"
            )
            SecondaryNxButton(
                text = "Saltar por ahora",
                onClick = onSkip,
                tint = NxBlue,
                testTag = "onboarding_skip_fuel_button"
            )
            SecondaryNxButton(text = "Atrás", onClick = onBack)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StepProgressBar(current: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(total) { idx ->
            val filled = idx < current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (filled) NxBlue else TextPrimary.copy(alpha = 0.14f))
            )
        }
    }
}
