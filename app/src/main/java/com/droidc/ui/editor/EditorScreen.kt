package com.droidc.ui.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcChip
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcIconButton
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors

private val keywords = setOf(
    "from", "import", "def", "return", "class", "if", "else", "elif",
    "for", "in", "not", "and", "or", "assert", "with", "as", "while",
)

private fun highlight(line: String, kwColor: androidx.compose.ui.graphics.Color, strColor: androidx.compose.ui.graphics.Color): AnnotatedString {
    val b = AnnotatedString.Builder()
    b.append(line)
    Regex("\"[^\"]*\"|[A-Za-z_][A-Za-z0-9_]*").findAll(line).forEach { m ->
        val v = m.value
        val style = when {
            v.startsWith("\"") -> SpanStyle(color = strColor)
            v in keywords -> SpanStyle(color = kwColor, fontWeight = FontWeight.SemiBold)
            else -> null
        }
        if (style != null) b.addStyle(style, m.range)
    }
    return b.toAnnotatedString()
}

/**
 * Editor over real workspace files (Phase 4): tabs, content, active line and
 * save are backed by [EditorViewModel] + [com.droidc.project.FileRepository].
 * Visual surface unchanged from the approved prototype — tap selects the
 * active line, long-press opens the inline line editor, Save writes to disk.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorScreen(vm: EditorViewModel, project: String) {
    val dc = LocalDcColors.current
    val state by vm.state.collectAsState()
    var editingLine by remember { mutableStateOf<Int?>(null) }
    var editText by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar(
            project,
            "UTF-8 · workspace",
            actions = {
                DcBadge(
                    if (state.isDirty) "Unsaved" else "Saved",
                    tone = if (state.isDirty) DcTone.WARN else DcTone.GOOD,
                )
            },
        )
        // File tabs
        Row(
            Modifier
                .fillMaxWidth()
                .background(dc.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.tabs.forEachIndexed { i, name ->
                val selected = state.active == i
                val dirty = name in state.dirtyPaths
                val shape = RoundedCornerShape(10.dp)
                Box(
                    Modifier
                        .clip(shape)
                        .background(if (selected) dc.code else Color.Transparent)
                        .border(1.dp, if (selected) dc.line else Color.Transparent, shape)
                        .clickable { vm.selectTab(i) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        if (dirty) "$name ·" else name,
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = if (selected) dc.ink else dc.sub,
                    )
                }
            }
        }
        // Toolbar
        Row(
            Modifier
                .fillMaxWidth()
                .background(dc.bg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DcIconButton(DcIcons.Undo, "Undo", {})
            DcIconButton(DcIcons.Redo, "Redo", {})
            DcIconButton(DcIcons.Search, "Search", {})
            DcIconButton(DcIcons.Save, "Save", { vm.save() })
            Spacer(Modifier.weight(1f))
            DcChip("Ln ${state.activeLine + 1}")
        }
        // Code area
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(dc.code)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 9.dp),
        ) {
            state.lines.forEachIndexed { i, line ->
                val isActive = i == state.activeLine
                Row(
                    Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { vm.setActiveLine(i) },
                            onLongClick = {
                                editingLine = i
                                editText = line
                            },
                        )
                        .background(if (isActive) dc.bluewash else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 1.dp),
                ) {
                    Text(
                        (i + 1).toString().padStart(3, ' '),
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 19.sp),
                        color = dc.dim,
                        modifier = Modifier.width(34.dp),
                    )
                    Text(
                        highlight(line, dc.violet, dc.green),
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 19.sp),
                        color = dc.ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        // Key strip
        Row(
            Modifier
                .fillMaxWidth()
                .background(dc.raised)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Tab", "Esc", "^C", "^S").forEach { key ->
                DcChip(key)
            }
            Spacer(Modifier.weight(1f))
            DcChip("Save", selected = true)
        }
    }

    editingLine?.let { index ->
        AlertDialog(
            onDismissRequest = { editingLine = null },
            containerColor = dc.surface,
            titleContentColor = dc.ink,
            textContentColor = dc.sub,
            title = { Text("Edit line ${index + 1}", style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold)) },
            text = {
                BasicTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = dc.ink),
                    cursorBrush = SolidColor(dc.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(dc.code)
                        .border(1.dp, dc.line, RoundedCornerShape(13.dp))
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateLine(index, editText)
                    editingLine = null
                }) { Text("Apply", color = dc.accent) }
            },
            dismissButton = {
                TextButton(onClick = { editingLine = null }) { Text("Cancel", color = dc.sub) }
            },
        )
    }
}
