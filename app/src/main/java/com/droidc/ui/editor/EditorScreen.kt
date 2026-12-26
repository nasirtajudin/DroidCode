package com.droidc.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.droidc.data.MockContent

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

/** Mock editor surface: tabs, toolbar, numbered code, key strip. Phase 4 swaps in sora-editor. */
@Composable
fun EditorScreen() {
    val dc = LocalDcColors.current
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val lines = if (tab == 0) MockContent.editorLines else MockContent.editorTestLines
    val activeLine = if (tab == 0) 8 else 0 // "offset" line / first test line

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar(
            "task-api",
            "Python · UTF-8 · preview build",
            actions = { DcBadge("Mock", tone = DcTone.NEUTRAL) },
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
            listOf(MockContent.editorFile, MockContent.editorOther).forEachIndexed { i, name ->
                val selected = tab == i
                val shape = RoundedCornerShape(10.dp)
                Box(
                    Modifier
                        .clip(shape)
                        .background(if (selected) dc.code else Color.Transparent)
                        .border(1.dp, if (selected) dc.line else Color.Transparent, shape)
                        .clickable { tab = i }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        name,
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
            DcIconButton(DcIcons.Save, "Save", {})
            Spacer(Modifier.weight(1f))
            DcChip("Ln ${activeLine + 1}")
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
            lines.forEachIndexed { i, line ->
                val isActive = i == activeLine
                Row(
                    Modifier
                        .fillMaxWidth()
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
}
