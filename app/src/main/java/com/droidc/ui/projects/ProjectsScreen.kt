package com.droidc.ui.projects

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcCardVariant
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcFab
import com.droidc.core.design.DcField
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcIconButton
import com.droidc.core.design.DcRow
import com.droidc.core.design.DcSectionLabel
import com.droidc.core.design.DcSeg
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.project.DcProject
import com.droidc.project.ProjectTemplate
import com.droidc.ui.AppViewModel

/**
 * Project list on the real workspace scan (Phase 6): the FAB opens the
 * actual new-project wizard (name + template), each row has an actions
 * dialog (set active / rename / delete). Visual language unchanged.
 */
@Composable
fun ProjectsScreen(appVm: AppViewModel, onOpenEditor: () -> Unit) {
    val dc = LocalDcColors.current
    val projects by appVm.projectList.collectAsState()
    val activeName by appVm.project.collectAsState()
    var showWizard by remember { mutableStateOf(false) }
    var wizardName by rememberSaveable { mutableStateOf("") }
    var wizardTemplate by rememberSaveable { mutableIntStateOf(0) }
    var wizardError by remember { mutableStateOf<String?>(null) }
    var actionsFor by remember { mutableStateOf<DcProject?>(null) }
    var renameText by rememberSaveable { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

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
                projects.forEachIndexed { i, project ->
                    val active = project.name == activeName
                    DcRow(
                        project.name,
                        subtitle = project.meta,
                        leading = { DcTile(DcIcons.Folder) },
                        end = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                DcBadge(
                                    if (active) "Active" else "Clean",
                                    tone = if (active) DcTone.GOOD else DcTone.NEUTRAL,
                                )
                                DcIconButton(DcIcons.More, "Project actions") {
                                    renameText = project.name
                                    actionsFor = project
                                }
                            }
                        },
                        onClick = if (active) onOpenEditor else null,
                        divider = i < projects.lastIndex,
                    )
                }
            }
            DcSectionLabel("Coming up")
            DcCard(variant = DcCardVariant.FLAT) {
                DcEmpty(
                    DcIcons.Branch,
                    "Git integration — Phase 8",
                    "Clone from GitHub with your PAT; branches, staging and diffs arrive with the git panel.",
                )
            }
        }
        DcFab(
            "New project",
            DcIcons.Plus,
            {
                wizardName = ""
                wizardError = null
                showWizard = true
            },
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
            title = { Text("New project", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    DcField("Project name", wizardName, { wizardName = it; wizardError = null }, hint = "my-api")
                    Spacer(Modifier.height(10.dp))
                    DcSeg(ProjectTemplate.entries.map { it.label }, wizardTemplate) { wizardTemplate = it }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        templateHint(wizardTemplate),
                        style = TextStyle(fontSize = 11.sp),
                        color = dc.dim,
                    )
                    wizardError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = TextStyle(fontSize = 11.sp), color = dc.red)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    appVm.createProject(wizardName, ProjectTemplate.entries[wizardTemplate.coerceIn(0, ProjectTemplate.entries.lastIndex)]) { result ->
                        if (result.ok) {
                            showWizard = false
                        } else {
                            wizardError = result.message
                        }
                    }
                }) { Text("Create", color = dc.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showWizard = false }) { Text("Cancel", color = dc.sub) }
            },
        )
    }

    actionsFor?.let { project ->
        AlertDialog(
            onDismissRequest = { actionsFor = null },
            containerColor = dc.surface,
            titleContentColor = dc.ink,
            textContentColor = dc.sub,
            title = { Text(project.name, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    if (project.name != activeName) {
                        TextButton(onClick = {
                            appVm.setActiveProject(project.name)
                            actionsFor = null
                        }) { Text("Set as active project", color = dc.accent) }
                    }
                    DcField("Rename to", renameText, { renameText = it }, hint = project.name)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                appVm.renameProject(project.name, renameText) { result ->
                                    if (result.ok) {
                                        actionsFor = null
                                    } else {
                                        notice = result.message
                                    }
                                }
                            },
                            enabled = renameText.isNotBlank() && renameText != project.name,
                        ) { Text("Rename", color = dc.accent) }
                        TextButton(onClick = { confirmDelete = true }) {
                            Text("Delete…", color = dc.red)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionsFor = null }) { Text("Close", color = dc.sub) }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = dc.surface,
            titleContentColor = dc.ink,
            textContentColor = dc.sub,
            title = { Text("Delete ${actionsFor?.name}?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("This removes the project's files from the device. Engine checkpoints cannot restore them.") },
            confirmButton = {
                TextButton(onClick = {
                    val target = actionsFor?.name
                    actionsFor = null
                    confirmDelete = false
                    if (target != null) {
                        appVm.deleteProject(target) { result -> if (!result.ok) notice = result.message }
                    }
                }) { Text("Delete", color = dc.red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = dc.sub) }
            },
        )
    }

    notice?.let { message ->
        AlertDialog(
            onDismissRequest = { notice = null },
            containerColor = dc.surface,
            titleContentColor = dc.ink,
            textContentColor = dc.sub,
            title = { Text("Heads up", style = MaterialTheme.typography.titleLarge) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { notice = null }) { Text("OK", color = dc.accent) }
            },
        )
    }
}

private fun templateHint(index: Int): String = when (ProjectTemplate.entries[index.coerceIn(0, ProjectTemplate.entries.lastIndex)]) {
    ProjectTemplate.EMPTY -> "Empty directory with a README — structure it yourself."
    ProjectTemplate.PYTHON_CLI -> "main.py + README — a runnable Python CLI scaffold."
    ProjectTemplate.FASTAPI -> "FastAPI service: app, routes, in-memory store, tests, requirements."
}
