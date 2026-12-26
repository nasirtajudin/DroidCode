package com.droidc.ui.files

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcCardVariant
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.project.FileNode

/**
 * Workspace file-tree browser (Phase 6): expandable directories, tap a file
 * to open it in the editor. Uses the drawer-row visual language so it sits
 * naturally next to Projects / Editor / Settings.
 */
@Composable
fun FilesScreen(vm: FileTreeViewModel, onOpenFile: (String) -> Unit) {
    val dc = LocalDcColors.current
    val state by vm.state.collectAsState()

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar(
            "Files",
            "Workspace tree",
            actions = {
                if (state.project.isNotBlank()) {
                    DcBadge("${state.fileCount} files", tone = DcTone.NEUTRAL)
                }
            },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            if (state.roots.isEmpty()) {
                DcCard(variant = DcCardVariant.FLAT) {
                    DcEmpty(
                        DcIcons.File,
                        "Nothing here yet",
                        "Create a project first — its files appear as a real tree.",
                    )
                }
            } else {
                DcCard {
                    TreeRows(
                        nodes = state.roots,
                        depth = 0,
                        expanded = state.expanded,
                        onToggle = vm::toggle,
                        onOpenFile = onOpenFile,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TreeRows(
    nodes: List<FileNode>,
    depth: Int,
    expanded: Set<String>,
    onToggle: (String) -> Unit,
    onOpenFile: (String) -> Unit,
) {
    val dc = LocalDcColors.current
    nodes.forEach { node ->
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    if (node.isDir) onToggle(node.path) else onOpenFile(node.path)
                }
                .padding(start = (8 + depth * 16).dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DcTile(
                if (node.isDir) DcIcons.Folder else DcIcons.File,
                size = 30.dp,
                iconSize = 15.dp,
                tint = if (node.isDir) dc.accent else dc.sub,
            )
            Text(
                node.name,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = if (node.isDir) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = dc.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (node.isDir) {
                Icon(
                    if (node.path in expanded) DcIcons.Up else DcIcons.Down,
                    null,
                    Modifier.padding(horizontal = 4.dp),
                    tint = dc.dim,
                )
            }
        }
        if (node.isDir && node.path in expanded) {
            TreeRows(node.children, depth + 1, expanded, onToggle, onOpenFile)
        }
    }
}
