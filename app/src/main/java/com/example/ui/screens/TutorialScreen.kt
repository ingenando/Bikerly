package com.example.ui.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.AmbientOledBackdrop
import com.example.ui.components.PrimaryNxButton
import com.example.ui.theme.NxBlue
import com.example.ui.theme.NxBlueSoft
import com.example.ui.theme.NxCyan
import com.example.ui.theme.NxCyanSoft
import com.example.ui.theme.NxIndigo
import com.example.ui.theme.NxIndigoSoft
import com.example.ui.theme.NxMint
import com.example.ui.theme.NxMintSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class TutorialPage(
    val icon: ImageVector,
    val tint: Color,
    val tintBg: Color,
    val title: String,
    val body: String
)

private fun tutorialPages() = listOf(
    TutorialPage(
        icon = Icons.Rounded.LocalGasStation,
        tint = NxMint,
        tintBg = NxMintSoft,
        title = "Gasolina",
        body = "Registra cada carga con litros, precio y si llenaste el tanque. El rendimiento confiable sale de lleno a lleno."
    ),
    TutorialPage(
        icon = Icons.Rounded.Route,
        tint = NxBlue,
        tintBg = NxBlueSoft,
        title = "Viaje GPS",
        body = "Inicia el viaje antes de moverte. Puedes apagar la pantalla; al terminar confirma el odómetro de tu tablero."
    ),
    TutorialPage(
        icon = Icons.Rounded.Build,
        tint = NxCyan,
        tintBg = NxCyanSoft,
        title = "Servicios",
        body = "Al crear un recordatorio dime cuándo fue la última vez y yo calculo el próximo, sin asumir que fue hoy."
    ),
    TutorialPage(
        icon = Icons.Rounded.FolderShared,
        tint = NxIndigo,
        tintBg = NxIndigoSoft,
        title = "Documentos y respaldo",
        body = "Guarda seguro y licencia en la bóveda. Nada se sube sin que tú lo pidas."
    )
)

/**
 * Tutorial de primera apertura. Se muestra una sola vez (persistido por quien lo llama)
 * y se puede saltar en cualquier paso.
 */
@Composable
fun TutorialScreen(onDone: (skipped: Boolean) -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val pages = tutorialPages()
    val isLast = page == pages.lastIndex

    AmbientOledBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Copiloto NX",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                    if (!isLast) {
                        Surface(
                            shape = CircleShape,
                            color = NxBlueSoft,
                            onClick = { onDone(true) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Saltar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NxBlue
                                )
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 3 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 3 } + fadeOut())
                        }
                    },
                    label = "tutorialPage"
                ) { current ->
                    val item = pages[current]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .background(item.tintBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.tint,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = item.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        pages.indices.forEach { index ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (index == page) 10.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(if (index == page) NxBlue else NxBlueSoft)
                            )
                        }
                    }
                    PrimaryNxButton(
                        text = if (isLast) "Empezar" else "Siguiente",
                        onClick = {
                            if (isLast) onDone(false) else page += 1
                        },
                        testTag = "tutorial_next_button"
                    )
                    if (page > 0) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            onClick = { page -= 1 },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Atrás",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.height(48.dp))
                    }
                }
            }
        }
    }
}
