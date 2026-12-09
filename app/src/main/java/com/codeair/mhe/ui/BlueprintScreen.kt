package com.codeair.mhe.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.ui.theme.PocketGreen

/** The real inputs that produced a generated blueprint. */
data class BlueprintInput(
    val prompt: String,
    val providerLabel: String,
    val model: String,
    val files: List<String> = emptyList(),
)

/** A generated blueprint together with the inputs that produced it. Null means none yet. */
data class BlueprintGeneration(
    val input: BlueprintInput,
    val outputText: String,
)

/**
 * Blueprint: provider setup (the AI provider blueprint generation uses) and
 * generated output shown with the real inputs that produced it.
 * The parent wires [currentProfile], [onSaveProvider], [generation] and
 * [onGenerate] to the real provider store and generator; with no generation
 * yet the screen honestly says so instead of showing sample output.
 */
@Composable
fun BlueprintScreen(
    currentProfile: ProviderProfile = ProviderProfile(ProviderKind.CLAUDE),
    availableKinds: List<ProviderKind> = ProviderKind.entries,
    onSaveProvider: (ProviderProfile) -> Unit = {},
    generation: BlueprintGeneration? = null,
    onGenerate: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var selectedKind by rememberSaveable(currentProfile.kind) { mutableStateOf(currentProfile.kind) }
    var baseUrl by rememberSaveable(currentProfile.baseUrl) { mutableStateOf(currentProfile.baseUrl) }
    var model by rememberSaveable(currentProfile.model) { mutableStateOf(currentProfile.model) }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Blueprint",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )

        // ── Provider setup ──
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Provider setup",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Choose the AI provider for blueprint generation.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                availableKinds.forEach { kind ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedKind = kind
                                baseUrl = kind.defaultBaseUrl
                                model = kind.defaultModel
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(
                            selected = selectedKind == kind,
                            onClick = {
                                selectedKind = kind
                                baseUrl = kind.defaultBaseUrl
                                model = kind.defaultModel
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.onSurface,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = kind.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = kind.subtitle,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Model") },
                    shape = RoundedCornerShape(12.dp),
                    colors = searchFieldColors(),
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Base URL") },
                    enabled = !selectedKind.fixedBaseUrl,
                    shape = RoundedCornerShape(12.dp),
                    colors = searchFieldColors(),
                )
                if (selectedKind == currentProfile.kind) {
                    Text(
                        text = if (currentProfile.hasSecret) "Key saved" else "No key saved",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = {
                        // Same kind: keep the saved provider settings (e.g.
                        // OpenRouter order); new kind: start from its defaults.
                        val profile = if (selectedKind == currentProfile.kind) {
                            currentProfile.copy(baseUrl = baseUrl, model = model)
                        } else {
                            ProviderProfile(kind = selectedKind, baseUrl = baseUrl, model = model)
                        }
                        onSaveProvider(profile)
                    },
                    enabled = model.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PocketGreen,
                        contentColor = Color.Black,
                    ),
                ) {
                    Text("Save provider", maxLines = 1, softWrap = false)
                }
            }
        }

        // ── Generated output / real inputs ──
        Text(
            text = "Generated output",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (generation == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "No blueprint generated yet.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Generate a blueprint to see its output here with the inputs that produced it.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onGenerate != null) {
                        Button(
                            onClick = onGenerate,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketGreen,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Text("Generate blueprint", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Inputs",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(text = generation.input.prompt, fontSize = 13.sp)
                    Text(
                        text = "${generation.input.providerLabel} · ${generation.input.model}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    generation.input.files.forEach { file ->
                        Text(
                            text = file,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Output",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = generation.outputText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
            if (onGenerate != null) {
                Button(
                    onClick = onGenerate,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PocketGreen,
                        contentColor = Color.Black,
                    ),
                ) {
                    Text("Generate again", maxLines = 1, softWrap = false)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
