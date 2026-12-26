package com.droidc.ui.git

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcButton
import com.droidc.core.design.DcButtonKind
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcChip
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcField
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcIconButton
import com.droidc.core.design.DcRow
import com.droidc.core.design.DcSectionLabel
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.git.GitRepository

/**
 * Git panel (Phase 8 a): real status (working tree vs HEAD), real branch
 * refs and a real commit log read from the project's .git objects, plus a
 * commit action over the whole working tree (staging arrives with the
 * engine-era git binary).
 */
@Composable
fun GitScreen(vm: GitViewModel, project: String) {
    val dc = LocalDcColors.current
    val state by vm.state.collectAsState()
    var showCommit by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(project) { vm.load(project) }

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar(
            "Git panel",
            "$project · ${state.snapshot?.branch?.ifBlank { "no repo" } ?: "no repo"}",
            actions = {
                DcIconButton(DcIcons.Refresh, "Refresh", { vm.load(project, force = true) })
            },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            val snapshot = state.snapshot
            when {
                state.loading -> DcCard { DcEmpty(DcIcons.Branch, "Reading .git", "Walking objects and refs…") }
                snapshot == null || !snapshot.isRepo -> DcCard {
                    DcEmpty(
                        DcIcons.Branch,
                        "Not a git repository",
                        "Seeded and wizard projects carry a real .git. This one doesn't — commit here to create it.",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DcButton("Init + commit", { showCommit = true }, kind = DcButtonKind.PRIMARY, leading = DcIcons.Branch)
                    }
                }
                else -> {
                    // Status
                    DcSectionLabel("Status · working tree vs HEAD")
                    DcCard {
                        if (snapshot.status.isEmpty()) {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                DcTile(DcIcons.Check, size = 28.dp, iconSize = 14.dp, tint = dc.green)
                                Text("Clean — everything committed", style = TextStyle(fontSize = 13.sp), color = dc.ink)
                            }
                        } else {
                            snapshot.status.forEachIndexed { i, entry ->
                                DcRow(
                                    entry.path,
                                    subtitle = when (entry.state) {
                                        "M" -> "Modified"
                                        "D" -> "Deleted in working tree"
                                        else -> "Untracked"
                                    },
                                    leading = { DcTile(DcIcons.File, size = 28.dp, iconSize = 14.dp) },
                                    end = {
                                        DcBadge(
                                            entry.state,
                                            tone = when (entry.state) {
                                                "M" -> DcTone.WARN
                                                "D" -> DcTone.BAD
                                                else -> DcTone.NEUTRAL
                                            },
                                        )
                                    },
                                    divider = i < snapshot.status.lastIndex,
                                )
                            }
                        }
                    }

                    // Commit action
                    Spacer(Modifier.height(10.dp))
                    DcButton(
                        "Commit all changes",
                        { message = ""; showCommit = true },
                        kind = DcButtonKind.PRIMARY,
                        leading = DcIcons.Save,
                    )
                    if (snapshot.status.isNotEmpty()) {
                        Text(
                            "Phase 8 a commits the whole working tree — staging with the index arrives with the git binary.",
                            style = TextStyle(fontSize = 11.sp),
                            color = dc.dim,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    // Branches
                    DcSectionLabel("Branches")
                    DcCard {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            snapshot.branches.take(6).forEach { branch ->
                                DcChip(branch, selected = branch == snapshot.branch)
                            }
                        }
                    }

                    // Log
                    DcSectionLabel("Commits")
                    DcCard {
                        if (snapshot.log.isEmpty()) {
                            DcEmpty(DcIcons.Branch, "No commits yet", "Commit the working tree to create history.")
                        } else {
                            snapshot.log.forEachIndexed { i, entry ->
                                DcRow(
                                    entry.message.ifBlank { "(no message)" },
                                    subtitle = "${entry.author} · ${entry.date}",
                                    leading = {
                                        DcBadge(
                                            entry.sha.take(7),
                                            tone = if (i == 0) DcTone.RUN else DcTone.NEUTRAL,
                                        )
                                    },
                                    divider = i < snapshot.log.lastIndex,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showCommit) {
        AlertDialog(
            onDismissRequest = { showCommit = false },
            containerColor = dc.surface,
            titleContentColor = dc.ink,
            textContentColor = dc.sub,
            title = { Text("Commit — $project", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    DcField("Message", message, { message = it }, hint = "Add pagination to GET /tasks")
                    Text(
                        "Tree object + commit are written as real git loose objects.",
                        style = TextStyle(fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                        color = dc.dim,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val msg = message
                        showCommit = false
                        vm.commit(msg) { ok ->
                            if (!ok) notice = "Commit failed — check the project name and storage."
                        }
                    },
                    enabled = message.isNotBlank(),
                ) { Text("Commit", color = dc.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showCommit = false }) { Text("Cancel", color = dc.sub) }
            },
        )
    }

    notice?.let { msg ->
        AlertDialog(
            onDismissRequest = { notice = null },
            containerColor = dc.surface,
            titleContentColor = dc.ink,
            textContentColor = dc.sub,
            title = { Text("Heads up", style = MaterialTheme.typography.titleLarge) },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { notice = null }) { Text("OK", color = dc.accent) }
            },
        )
    }
}
