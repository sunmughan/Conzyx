package com.codeair.mhe.ui

import android.widget.Toast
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.ui.theme.PocketOrange

/**
 * Blueprint: two screens, exactly as the design shows. Blueprint Setup
 * picks a provider and a goal and generates a plan; Blueprint Plan shows
 * the inputs, the generated plan, and runs it. Setup picks one of three
 * providers (Conzyx Agent built in,
 * GitHub MCP tools only when actually installed, No provider blocked),
 * takes the real goal text plus the real project, and generates a plan
 * from them. The output shows the real inputs, the numbered plan, a
 * button to run the plan, and a Back button to the setup screen. A saved
 * generation is shown on reopen; an empty setup state is just the setup phone.
 */
@Composable
fun BlueprintScreen(
    currentProfile: ProviderProfile = ProviderProfile(ProviderKind.CLAUDE),
    projectName: String = "",
    branch: String = "",
    githubMcpAvailable: Boolean = false,
    generation: BlueprintGeneration? = null,
    onGenerate: (goal: String, provider: BlueprintProviderChoice) -> Unit = { _, _ -> },
    onRunPlan: (() -> Unit)? = null,
    canRunPlan: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var provider by rememberSaveable {
        mutableStateOf(
            if (generation?.input?.providerLabel == blueprintProviderLabel(BlueprintProviderChoice.WITH_GITHUB_MCP)) {
                BlueprintProviderChoice.WITH_GITHUB_MCP
            } else {
                BlueprintProviderChoice.CONZYX_AGENT
            },
        )
    }
    var goal by rememberSaveable { mutableStateOf(generation?.input?.goal.orEmpty()) }
    var showOutput by rememberSaveable { mutableStateOf(generation != null) }
    var validationHint by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(generation) { if (generation != null) showOutput = true }

    // A saved GitHub-MCP choice outlives a removed server: fall back to
    // the built-in agent rather than generating with a dead provider.
    val effectiveProvider = if (provider == BlueprintProviderChoice.WITH_GITHUB_MCP && !githubMcpAvailable) {
        BlueprintProviderChoice.CONZYX_AGENT
    } else {
        provider
    }
    // Enabled whenever a provider other than "No provider" is picked;
    // goal/project are validated on tap instead of disabling the button.
    val canContinue = effectiveProvider != BlueprintProviderChoice.NONE

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!showOutput || generation == null) {
            BlueprintSetupScreen(
                projectName = projectName,
                provider = effectiveProvider,
                githubMcpAvailable = githubMcpAvailable,
                goal = goal,
                validationHint = validationHint,
                canContinue = canContinue,
                onProviderSelected = { provider = it },
                onGoalChange = { goal = it },
                onContinue = {
                    when {
                        goal.isBlank() -> validationHint = "Enter a goal for the blueprint first."
                        projectName.isBlank() -> validationHint = "Open a project to generate a blueprint."
                        else -> {
                            validationHint = null
                            onGenerate(goal.trim(), effectiveProvider)
                        }
                    }
                },
            )
        } else {
            BlueprintPlanScreen(
                generation = generation,
                canRunPlan = canRunPlan,
                onRunPlan = onRunPlan,
                onBack = { showOutput = false },
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * Entry screen: Blueprint Setup. Picks a provider and a goal, then
 * generates a plan. Generation state stays in the caller.
 */
@Composable
private fun BlueprintSetupScreen(
    projectName: String,
    provider: BlueprintProviderChoice,
    githubMcpAvailable: Boolean,
    goal: String,
    validationHint: String?,
    canContinue: Boolean,
    onProviderSelected: (BlueprintProviderChoice) -> Unit,
    onGoalChange: (String) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Blueprint setup",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "A blueprint needs a provider before it can generate anything. Pick one to continue.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ProviderRow(
                    title = "Conzyx Agent",
                    subtitle = "Built in, ready to use",
                    detail = null,
                    selected = provider == BlueprintProviderChoice.CONZYX_AGENT,
                    enabled = true,
                    onClick = { onProviderSelected(BlueprintProviderChoice.CONZYX_AGENT) },
                )
                ProviderRow(
                    title = "GitHub MCP tools",
                    subtitle = "Adds repo context to the output",
                    detail = null,
                    selected = provider == BlueprintProviderChoice.WITH_GITHUB_MCP,
                    enabled = true,
                    onClick = {
                        if (githubMcpAvailable) {
                            onProviderSelected(BlueprintProviderChoice.WITH_GITHUB_MCP)
                        } else {
                            Toast.makeText(
                                context,
                                "Not installed — install GitHub MCP in Skills to add repo context",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
                ProviderRow(
                    title = "No provider",
                    subtitle = "Blueprint cannot run in this state",
                    detail = null,
                    selected = provider == BlueprintProviderChoice.NONE,
                    enabled = true,
                    blockedBadge = true,
                    onClick = { onProviderSelected(BlueprintProviderChoice.NONE) },
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Project",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = projectName.ifBlank { "No project open" },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        OutlinedTextField(
            value = goal,
            onValueChange = onGoalChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5,
            label = { Text("Goal") },
            placeholder = { Text("What should the blueprint build?") },
            shape = RoundedCornerShape(12.dp),
            colors = searchFieldColors(),
        )
        Button(
            onClick = onContinue,
            enabled = canContinue,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PocketOrange,
                contentColor = Color.Black,
            ),
        ) {
            Text("Continue", maxLines = 1, softWrap = false)
        }
        validationHint?.let {
            Text(
                text = it,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Output screen: Blueprint Plan. Shows the inputs and the generated
 * plan; Back returns to Blueprint Setup.
 */
@Composable
private fun BlueprintPlanScreen(
    generation: BlueprintGeneration,
    canRunPlan: Boolean,
    onRunPlan: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val output = generation
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
            Text("‹ Back to setup", maxLines = 1, softWrap = false)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Blueprint output",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(
                    text = "Done",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Text(
            text = "Your inputs",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InputRow("Goal", output.input.goal)
                InputRow(
                    "Project",
                    if (output.input.branch.isNotBlank()) {
                        "${output.input.projectName}, ${output.input.branch} branch"
                    } else {
                        output.input.projectName
                    },
                )
                InputRow("Provider", output.input.providerLabel)
            }
        }
        Text(
            text = "Generated plan",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                output.steps.forEachIndexed { index, step ->
                    Text(text = "${index + 1}. $step", fontSize = 13.sp)
                }
            }
        }
        Button(
            onClick = { onRunPlan?.invoke() },
            enabled = onRunPlan != null && canRunPlan,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = PocketOrange,
                contentColor = Color.Black,
            ),
        ) {
            Text("Run this plan", maxLines = 1, softWrap = false)
        }
        if (!canRunPlan) {
            Text(
                text = "Open a project to run this plan.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProviderRow(
    title: String,
    subtitle: String,
    detail: String?,
    selected: Boolean,
    enabled: Boolean,
    blockedBadge: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (blockedBadge) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFF79009),
            ) {
                Text(
                    text = "Blocked",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        } else if (selected) {
            Text(
                text = "✓",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun InputRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(text = value, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

