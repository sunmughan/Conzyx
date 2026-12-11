package com.codeair.mhe.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.data.AppPreferences
import com.codeair.mhe.ui.theme.PocketOrange


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreScaffold(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = emptyList(),
                onBack = onBack,
            )
        },
    ) { padding -> content(padding) }
}

@Composable
private fun MoreFooter(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 12.dp),
    )
}

@Composable
fun SmartNotificationsScreen(
    runTitle: String?,
    runDetail: String?,
    runTimeLabel: String?,
    runUpdates: List<RunStepUpdate>,
    needsYouTitle: String?,
    needsYouDetail: String?,
    needsYouTimeLabel: String?,
    onOpenRun: () -> Unit,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    var groupSteps by rememberSaveable { mutableStateOf(prefs.groupStepUpdates) }
    val groupedLines = remember(runUpdates, groupSteps) { groupRunUpdates(runUpdates, groupSteps) }

    MoreScaffold(title = "Smart notifications", onBack = onBack, onOpenDrawer = onOpenDrawer) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (runTitle == null) {
                item {
                    Text(
                        "No run has happened yet. Run summaries and alerts will appear here after the first agent run.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Run summary", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (runTimeLabel != null) {
                                    Text(runTimeLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                }
                            }
                            Text(runTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            if (runDetail != null) {
                                Text(runDetail, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            groupedLines.forEach { line ->
                                Text(line, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (needsYouTitle != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Needs you", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (needsYouTimeLabel != null) {
                                    Text(needsYouTimeLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(needsYouTitle, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                            if (needsYouDetail != null) {
                                Text(needsYouDetail, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                Button(
                                    onClick = onOpenRun,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                                ) {
                                    Text("Open run", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Group step updates", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Switch(
                        checked = groupSteps,
                        onCheckedChange = { checked ->
                            groupSteps = checked
                            prefs.groupStepUpdates = checked
                        },
                    )
                }
                MoreFooter("Smart notifications send one grouped alert for a run, and a separate alert only when the agent truly needs you.")
            }
        }
    }
}


@Composable
