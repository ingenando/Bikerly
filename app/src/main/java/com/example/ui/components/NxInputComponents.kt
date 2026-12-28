package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.Formatters
import com.example.ui.theme.BikeSwatchPresets
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxCard
import com.example.ui.theme.NxOutline
import com.example.ui.theme.NxOutlineStrong
import com.example.ui.theme.NxRed
import com.example.ui.theme.NxSurfaceElevated
import com.example.ui.theme.NxSurfaceSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.tabular
import java.util.Calendar
import java.util.TimeZone

/**
 * Material 3 Expressive data-entry language for Copiloto NX (1.6.1):
 * big hero amount, pill segmented controls, icon-chip fields, tonal toggle
 * cards and one large save button pinned at the bottom of every sheet.
 * Visual only — every callback, validation rule and testTag is preserved.
 */

/** Readable text/icon color on top of [container] in both appearances. */
fun nxOnColor(container: Color): Color =
    if (container.luminance() > 0.45f) Color(0xFF0B1B33) else Color.White

@Composable
private fun FieldLabel(label: String, icon: ImageVector? = null, accent: Color = NxBlue) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextSecondary
        )
    }
}

@Composable
fun NxTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    suffix: String? = null,
    prefix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    isError: Boolean = false,
    testTag: String? = null,
    icon: ImageVector? = null,
    accent: Color = NxBlue,
    emphasized: Boolean = false
) {
    Column(modifier = modifier.fillMaxWidth()) {
        FieldLabel(label, icon, accent)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, color = TextTertiary, style = MaterialTheme.typography.bodyLarge) }
            } else null,
            leadingIcon = if (icon != null && emphasized) {
                {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            } else null,
            prefix = if (prefix != null) {
                {
                    Text(
                        prefix,
                        color = TextSecondary,
                        style = if (emphasized) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge
                    )
                }
            } else null,
            suffix = if (suffix != null) {
                { Text(suffix, color = TextTertiary, style = MaterialTheme.typography.bodyMedium) }
            } else null,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 2,
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = if (emphasized) {
                MaterialTheme.typography.titleLarge.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                ).tabular()
            } else {
                MaterialTheme.typography.bodyLarge.copy(color = TextPrimary)
            },
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NxSurfaceSubtle,
                unfocusedContainerColor = NxSurfaceSubtle,
                focusedBorderColor = accent,
                unfocusedBorderColor = NxOutline,
                errorBorderColor = NxRed,
                cursorColor = accent,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (emphasized) 64.dp else 56.dp)
                .let { if (testTag != null) it.testTag(testTag) else it }
        )
    }
}

/** Lista desplegable NX: superficie pill, menú tonal y palomita en la opción elegida. */
@Composable
fun NxDropdownField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = NxBlue,
    testTag: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        FieldLabel(label, icon, accent)
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .let { if (testTag != null) it.testTag(testTag) else it },
                shape = RoundedCornerShape(20.dp),
                color = NxSurfaceSubtle,
                border = BorderStroke(1.dp, if (expanded) accent else NxOutline),
                onClick = { expanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = selected.ifBlank { "Selecciona una opción" },
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected.isBlank()) TextTertiary else TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Abrir lista",
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(NxCard)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (option == selected) accent else TextPrimary
                            )
                        },
                        leadingIcon = if (option == selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = accent) }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelect(option)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Hero number entry (total paid, expense amount, odometer): one large tonal
 * card with the value set big and tabular, like the fuel mockup. The string
 * state and parsing stay exactly as the caller had them.
 */
@Composable
fun NxHeroNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    suffix: String? = null,
    placeholder: String = "0.00",
    icon: ImageVector? = null,
    accent: Color = NxBlue,
    testTag: String? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = NxCard,
        border = BorderStroke(1.dp, NxOutline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = TextSecondary
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (prefix != null) {
                    Text(
                        text = prefix,
                        style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                        color = accent
                    )
                    Spacer(Modifier.width(4.dp))
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        fontSize = 46.sp,
                        lineHeight = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    ).tabular(),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .widthIn(min = 90.dp, max = 240.dp)
                        .let { if (testTag != null) it.testTag(testTag) else it },
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = TextStyle(
                                        fontSize = 46.sp,
                                        lineHeight = 52.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ).tabular(),
                                    color = TextTertiary.copy(alpha = 0.55f)
                                )
                            }
                            inner()
                        }
                    }
                )
                if (suffix != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = suffix,
                        style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                        color = TextTertiary
                    )
                }
            }
        }
    }
}

data class NxSegment(
    val label: String,
    val icon: ImageVector? = null,
    /** Semantic dot / selected fill, e.g. green Magna, red Premium. */
    val accent: Color? = null
)

/** Expressive pill segmented control: filled selected segment, spring color. */
@Composable
fun NxSegmentedControl(
    options: List<NxSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = NxSurfaceSubtle,
        border = BorderStroke(1.dp, NxOutline)
    ) {
        Row(
            modifier = Modifier.padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                val fill = option.accent ?: NxBlue
                val container by animateColorAsState(
                    targetValue = if (selected) fill else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "segmentFill"
                )
                val content by animateColorAsState(
                    targetValue = if (selected) nxOnColor(fill) else TextSecondary,
                    label = "segmentContent"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(container)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        when {
                            option.icon != null -> {
                                Icon(
                                    option.icon,
                                    contentDescription = null,
                                    tint = content,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                            }
                            option.accent != null && !selected -> {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(option.accent)
                                )
                                Spacer(Modifier.width(7.dp))
                            }
                        }
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = content,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Wrap-around choice chips with a check on the selected one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> NxChoiceChips(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: (T) -> ImageVector? = { null }
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val container by animateColorAsState(
                targetValue = if (isSelected) NxBlue else NxSurfaceSubtle,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "chipFill"
            )
            val content = if (isSelected) nxOnColor(NxBlue) else TextSecondary
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = container,
                border = if (isSelected) null else BorderStroke(1.dp, NxOutline),
                onClick = { onSelect(option) },
                modifier = Modifier.heightIn(min = 46.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)
                ) {
                    val optionIcon = icon(option)
                    when {
                        isSelected -> {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = content, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        optionIcon != null -> {
                            Icon(optionIcon, contentDescription = null, tint = content, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                    }
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = content
                    )
                }
            }
        }
    }
}

/** Tonal toggle card (full tank, passenger, remember last date, …). */
@Composable
fun NxToggleCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accent: Color = NxBlue
) {
    val container by animateColorAsState(
        targetValue = if (checked) accent.copy(alpha = 0.14f) else NxCard,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggleCard"
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = container,
        border = BorderStroke(1.dp, if (checked) accent.copy(alpha = 0.45f) else NxOutline),
        onClick = { onCheckedChange(!checked) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(13.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextTertiary
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                thumbContent = if (checked) {
                    {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = nxOnColor(accent),
                    checkedTrackColor = accent,
                    uncheckedThumbColor = TextTertiary,
                    uncheckedTrackColor = NxSurfaceSubtle,
                    uncheckedBorderColor = NxOutlineStrong
                )
            )
        }
    }
}

@Composable
fun NxSectionLabel(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 4.dp, top = 4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = NxBlue, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NxDateField(
    label: String,
    dateMillis: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = false,
    onClear: (() -> Unit)? = null
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FieldLabel(label, Icons.Rounded.CalendarToday)
            if (allowClear && onClear != null) {
                Text(
                    text = "Quitar",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = NxRed,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onClear() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(20.dp),
            color = NxSurfaceSubtle,
            border = BorderStroke(1.dp, NxOutline),
            onClick = { showPicker = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(NxBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = NxBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(11.dp))
                Text(
                    text = Formatters.date(dateMillis),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = TextPrimary
                )
            }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = localToUtcNoon(dateMillis))
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            colors = DatePickerDefaults.colors(containerColor = NxSurfaceElevated),
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { utcMs ->
                            onDateSelected(utcToLocalNoon(utcMs))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Aceptar", color = NxBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        ) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(
                    containerColor = NxSurfaceElevated,
                    selectedDayContainerColor = NxBlue,
                    todayDateBorderColor = NxBlue,
                    todayContentColor = NxBlue
                )
            )
        }
    }
}

private fun localToUtcNoon(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    }.timeInMillis
}

private fun utcToLocalNoon(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    }.timeInMillis
}

@Composable
fun BikeColorSwatchPicker(
    selectedHex: String,
    onSelect: (colorName: String, colorHex: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        val currentName = BikeSwatchPresets.firstOrNull { it.second.equals(selectedHex, true) }?.first ?: "Personalizado"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Color",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextSecondary
            )
            Text(
                text = currentName,
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Desliza para ver más colores",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BikeSwatchPresets) { (name, hex) ->
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                val color = parseHexColor(hex)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) NxBlueSoft else NxSurfaceSubtle)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) NxBlue else NxOutlineStrong,
                            shape = CircleShape
                        )
                        .clickable { onSelect(name, hex) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = name,
                                tint = if (hex.equals("#E5E5EA", true)) Color.Black else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NxConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NxSurfaceElevated,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDestructive) NxRed else NxBlue
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
        }
    )
}

/**
 * Sheet header: icon chip + big title + close. The confirm action moved to
 * [NxSheetFooter] — one large save button pinned at the bottom, per mockup.
 */
@Composable
fun SheetHeader(
    title: String,
    subtitle: String? = null,
    onCancel: () -> Unit,
    icon: ImageVector? = null,
    accent: Color = NxBlue
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(25.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 23.sp),
                color = TextPrimary
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(NxSurfaceSubtle)
                .border(1.dp, NxOutline, CircleShape)
                .clickable { onCancel() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Cancelar",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Pinned bottom save bar. Keeps the `sheet_save_button` testTag and the
 * missing-field hint the old header showed, now right above the button.
 */
@Composable
fun NxSheetFooter(
    onConfirm: () -> Unit,
    confirmLabel: String = "Guardar",
    confirmEnabled: Boolean = true,
    missingHint: String? = null,
    icon: ImageVector = Icons.Rounded.Check,
    accent: Color = NxBlue
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 18.dp)
    ) {
        AnimatedVisibility(visible = !confirmEnabled && !missingHint.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                Icon(
                    Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = NxRed,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = missingHint.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = NxRed
                )
            }
        }
        val container by animateColorAsState(
            targetValue = if (confirmEnabled) accent else NxSurfaceSubtle,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "saveFill"
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .testTag("sheet_save_button"),
            shape = RoundedCornerShape(20.dp),
            color = container,
            border = if (confirmEnabled) null else BorderStroke(1.dp, NxOutline),
            onClick = onConfirm,
            enabled = confirmEnabled
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (confirmEnabled) nxOnColor(accent) else TextTertiary,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (confirmEnabled) nxOnColor(accent) else TextTertiary
                )
            }
        }
    }
}
