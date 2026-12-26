package com.droidc.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcCardVariant
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcFab
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcRow
import com.droidc.core.design.DcSectionLabel
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.data.MockContent

/** Project list with active badge; the creation wizard lands in Phase 6. */
@Composable
fun ProjectsScreen(onOpenEditor: () -> Unit) {
    val dc = LocalDcColors.current
    var showWizard by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(dc.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            DcAppBar("Projects", "App-private workspace")
            DcSectionLabel("Local projects")
            DcCard {
                MockContent.projects.forEachIndexed { i, (name, meta, active) ->
                    DcRow(
                        name,
                        subtitle = meta,
                        leading = { DcTile(DcIcons.Folder) },
                        end = {
                            DcBadge(
                                if (active) "Active" else "Clean",
                                tone = if (active) DcTone.GOOD else DcTone.NEUTRAL,
                            )
                        },
                        onClick = if (active) onOpenEditor else null,
                        divider = i < MockContent.projects.lastIndex,
                    )
                }
            }
            DcSectionLabel("Coming up")
            DcCard(variant = DcCardVariant.FLAT) {
                DcEmpty(
                    DcIcons.Plus,
                    "New project wizard",
                    "Templates, git clone and import land in Phase 6.",
                )
            }
        }
        DcFab(
            "New project",
            DcIcons.Plus,
            { showWizard = true },
            Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }

    if (showWizard) {
        AlertDialog(
            onDismissRequest = { showWizard = false },
            containerColor = dc.surface,
            titleContentColor = dc.ink,
            textContentColor = dc.sub,
            title = { Text("Coming in Phase 6", style = androidx.compose.material3.MaterialTheme.typography.titleLarge) },
            text = { Text("The project wizard — templates, git clone, import from ZIP — ships with the real filesystem phase.") },
            confirmButton = {
                TextButton(onClick = { showWizard = false }) { Text("Got it", color = dc.accent) }
            },
        )
    }
}
