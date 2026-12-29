package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BikeProfile
import com.example.domain.Formatters
import com.example.ui.components.BikeColorSwatchPicker
import com.example.ui.components.GroupCaption
import com.example.ui.components.GroupedRow
import com.example.ui.components.NxCard
import com.example.ui.components.NxGroupedCard
import com.example.ui.components.NxTextField
import com.example.ui.components.NxTopBar
import com.example.ui.components.PrimaryNxButton
import com.example.ui.components.SecondaryNxButton
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.NxSurfaceSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun BikeProfileScreen(
    bike: BikeProfile?,
    bikes: List<BikeProfile> = emptyList(),
    onAddBike: () -> Unit = {},
    onSwitchBike: (Int) -> Unit = {},
    bikePhotoPath: String? = null,
    onBack: () -> Unit,
    onSave: (BikeProfile) -> Unit,
    onSavePhoto: (Uri, Float) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }

    var brand by remember(bike) { mutableStateOf(bike?.brand ?: "") }
    var model by remember(bike) { mutableStateOf(bike?.model ?: "") }
    var cc by remember(bike) { mutableStateOf(bike?.displacementCc?.toString() ?: "") }
    var nickname by remember(bike) { mutableStateOf(bike?.nickname ?: "") }
    var colorName by remember(bike) { mutableStateOf(bike?.colorName ?: "Verde oscuro") }
    var colorHex by remember(bike) { mutableStateOf(bike?.colorHex ?: "#2D6A4F") }
    var plate by remember(bike) { mutableStateOf(bike?.plate ?: "") }
    var odometer by remember(bike) { mutableStateOf(bike?.let { Formatters.plainNumber(it.odometerKm) } ?: "") }
    var tankCap by remember(bike) { mutableStateOf(bike?.let { Formatters.plainNumber(it.tankCapacityLiters) } ?: "14") }
    var reserve by remember(bike) { mutableStateOf(bike?.let { Formatters.plainNumber(it.reserveLiters) } ?: "2") }
    var wearCost by remember(bike) { mutableStateOf(bike?.let { Formatters.plainNumber(it.wearCostPerKm) } ?: "0.45") }
    var pickedPhoto by remember { mutableStateOf<Uri?>(null) }
    var photoZoom by remember { mutableStateOf(1f) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedPhoto = uri
    }

    val context = LocalContext.current
    val emergencyPrefs = remember { context.getSharedPreferences("copiloto_nx", Context.MODE_PRIVATE) }
    var emergencyContact by remember { mutableStateOf(emergencyPrefs.getString("emergency_contact", "") ?: "") }
    var emergencyBlood by remember { mutableStateOf(emergencyPrefs.getString("emergency_blood", "") ?: "") }
    var emergencyNotes by remember { mutableStateOf(emergencyPrefs.getString("emergency_notes", "") ?: "") }
    val isValid = brand.isNotBlank() && model.isNotBlank() && Formatters.parseNumber(odometer) != null
    val initial = remember(bike) {
        listOf(
            bike?.brand ?: "", bike?.model ?: "", bike?.displacementCc?.toString() ?: "",
            bike?.nickname ?: "", bike?.colorName ?: "Verde oscuro", bike?.colorHex ?: "#2D6A4F",
            bike?.plate ?: "", bike?.let { Formatters.plainNumber(it.odometerKm) } ?: "",
            bike?.let { Formatters.plainNumber(it.tankCapacityLiters) } ?: "14",
            bike?.let { Formatters.plainNumber(it.reserveLiters) } ?: "2",
            bike?.let { Formatters.plainNumber(it.wearCostPerKm) } ?: "0.45"
        )
    }
    val isDirty = listOf(brand, model, cc, nickname, colorName, colorHex, plate, odometer, tankCap, reserve, wearCost) != initial
    val missingHint = when {
        brand.isBlank() -> "Falta la marca."
        model.isBlank() -> "Falta el modelo."
        Formatters.parseNumber(odometer) == null -> "Falta un odómetro válido."
        !isDirty -> "No hay cambios por guardar."
        else -> null
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NxTopBar(
                title = "Perfil y motos",
                onBack = onBack,
                backTestTag = "profile_back_button"
            )

            // Bike switcher in clean Lector NX grouped card
            Column {
                GroupCaption("Tus motos")
                NxGroupedCard {
                    bikes.forEachIndexed { index, item ->
                        val active = item.id == bike?.id
                        GroupedRow(
                            title = item.nickname.ifBlank { "Moto ${item.id}" },
                            subtitle = listOf(item.brand, item.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Moto registrada" } +
                                if (active) " · Activa" else "",
                            leadingIcon = Icons.Rounded.TwoWheeler,
                            leadingTint = if (active) NxMint else NxBlue,
                            leadingBg = if (active) NxMintSoft else NxBlueSoft,
                            showDivider = index < bikes.lastIndex,
                            standalone = false,
                            onClick = if (!active) ({ onSwitchBike(item.id) }) else null,
                            testTag = "profile_switch_bike_${item.id}",
                            trailingContent = if (active) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Moto activa",
                                        tint = NxMint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SecondaryNxButton(
                    text = "Agregar otra moto",
                    icon = Icons.Rounded.Add,
                    tint = NxBlue,
                    onClick = onAddBike,
                    testTag = "profile_add_bike"
                )
            }

            // Photo card
            NxCard(contentPadding = PaddingValues(18.dp)) {
                Text("Foto de tu moto", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Opcional. Elige una foto horizontal, moto completa; se recorta 16:9 para Inicio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(NxSurfaceSubtle)
                ) {
                    when {
                        pickedPhoto != null -> AsyncImage(model = pickedPhoto, contentDescription = "Vista previa", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        !bikePhotoPath.isNullOrBlank() -> AsyncImage(model = File(bikePhotoPath), contentDescription = "Foto actual", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else -> Text("Sin foto · se usa la imagen genérica", color = TextSecondary, modifier = Modifier.align(Alignment.Center))
                    }
                }
                if (pickedPhoto != null) {
                    Spacer(Modifier.height(10.dp))
                    Text("Zoom del recorte", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Slider(value = photoZoom, onValueChange = { photoZoom = it }, valueRange = 1f..2.5f)
                    PrimaryNxButton(
                        text = "Usar esta foto",
                        enabled = true,
                        onClick = { pickedPhoto?.let { onSavePhoto(it, photoZoom) } },
                        testTag = "profile_photo_save"
                    )
                }
                Spacer(Modifier.height(10.dp))
                SecondaryNxButton(
                    text = if (bikePhotoPath.isNullOrBlank()) "Elegir foto" else "Cambiar foto",
                    icon = Icons.Rounded.PhotoCamera,
                    tint = NxBlue,
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    testTag = "profile_photo_pick"
                )
            }

            // Bike details card
            NxCard(contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NxTextField(brand, { brand = it }, "Marca", modifier = Modifier.weight(1f))
                        NxTextField(model, { model = it }, "Modelo", modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NxTextField(cc, { cc = it }, "Cilindrada", suffix = "cc", keyboardType = KeyboardType.Number, modifier = Modifier.weight(0.9f))
                        NxTextField(nickname, { nickname = it }, "Apodo", modifier = Modifier.weight(1.3f))
                    }
                    BikeColorSwatchPicker(
                        selectedHex = colorHex,
                        onSelect = { name, hex ->
                            colorName = name
                            colorHex = hex
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NxTextField(odometer, { odometer = it }, "Odómetro actual", suffix = "km", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1.1f))
                        NxTextField(plate, { plate = it }, "Placa (opcional)", modifier = Modifier.weight(1f))
                    }
                }
            }

            // Estimation parameters card
            NxCard(contentPadding = PaddingValues(18.dp)) {
                Text("Parámetros de estimación", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Usados para calcular combustible estimado, margen de reserva y costo por recorrido.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NxTextField(tankCap, { tankCap = it }, "Capacidad tanque", suffix = "L", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        NxTextField(reserve, { reserve = it }, "Reserva aprox.", suffix = "L", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    NxTextField(wearCost, { wearCost = it }, "Desgaste estimado por km", prefix = "$", suffix = "/km", keyboardType = KeyboardType.Decimal)
                }
            }

            // Emergency info card
            NxCard(contentPadding = PaddingValues(18.dp)) {
                Text("Información de emergencia", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text("Opcional y solo en este teléfono. No se sube en respaldos.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NxTextField(emergencyContact, { emergencyContact = it }, "Contacto de emergencia")
                    NxTextField(emergencyBlood, { emergencyBlood = it }, "Tipo de sangre")
                    NxTextField(emergencyNotes, { emergencyNotes = it }, "Alergias o notas")
                    SecondaryNxButton(
                        text = "Guardar emergencia",
                        tint = NxBlue,
                        onClick = {
                            emergencyPrefs.edit()
                                .putString("emergency_contact", emergencyContact)
                                .putString("emergency_blood", emergencyBlood)
                                .putString("emergency_notes", emergencyNotes)
                                .apply()
                        },
                        testTag = "profile_emergency_save"
                    )
                }
            }

            if (missingHint != null) {
                Text(
                    text = missingHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            PrimaryNxButton(
                text = "Guardar cambios",
                enabled = isValid && isDirty,
                onClick = {
                    onSave(
                        BikeProfile(
                            id = bike?.id ?: 1,
                            brand = brand.trim(),
                            model = model.trim(),
                            displacementCc = cc.trim().toIntOrNull()?.coerceIn(49, 2500) ?: 150,
                            nickname = nickname.trim().ifBlank { model.trim() },
                            colorName = colorName,
                            colorHex = colorHex,
                            plate = plate.trim().uppercase(),
                            odometerKm = Formatters.parseNumber(odometer) ?: 0.0,
                            tankCapacityLiters = (Formatters.parseNumber(tankCap) ?: 14.0).coerceIn(3.0, 40.0),
                            reserveLiters = (Formatters.parseNumber(reserve) ?: 2.0).coerceIn(0.5, 8.0),
                            wearCostPerKm = (Formatters.parseNumber(wearCost) ?: 0.45).coerceIn(0.0, 10.0),
                            fuelFloatReliable = bike?.fuelFloatReliable ?: true,
                            isExample = false
                        )
                    )
                    onBack()
                },
                testTag = "profile_save_button"
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
