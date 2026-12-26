package com.droidc.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcButton
import com.droidc.core.design.DcButtonKind
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcCodeSmallStyle
import com.droidc.core.design.DcCodeStyle
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcSeg
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.core.design.statusTone
import com.droidc.data.MockContent

/** Terminal surface: interactive mock sessions + agent job monitor. */
@Composable
fun TerminalScreen() {
    val dc = LocalDcColors.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var session by rememberSaveable { mutableIntStateOf(0) }
    var openJob by remember { mutableStateOf(-1) }

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar("Terminal", "My sessions · AI tasks")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            DcSeg(listOf("My sessions", "AI tasks"), tab) { tab = it }
            Spacer(Modifier.height(12.dp))
            if (tab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MockContent.termSessions.forEachIndexed { i, s ->
                        SessionChip(s.name, i == session) { session = i }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val term = MockContent.termSessions[session.coerceIn(0, MockContent.termSessions.lastIndex)]
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(dc.code)
                        .border(1.dp, dc.line, RoundedCornerShape(13.dp))
                        .heightIn(min = 200.dp)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    term.lines.forEach { line ->
                        Text(line, style = DcCodeStyle, color = dc.ink)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    DcButton("New session", {}, kind = DcButtonKind.GHOST, leading = DcIcons.Plus)
                    DcBadge("PTY lands in Phase 5", tone = DcTone.WARN)
                }
            } else {
                if (MockContent.jobs.isEmpty()) {
                    DcCard { DcEmpty(DcIcons.Bolt, "Agent idle", "Agent commands appear here when they start.") }
                } else {
                    MockContent.jobs.forEachIndexed { i, job ->
                        val tone = statusTone(job.state)
                        val expanded = openJob == i
                        val shape = RoundedCornerShape(15.dp)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(shape)
                                .background(dc.surface)
                                .border(1.dp, dc.line, shape)
                                .clickable { openJob = if (expanded) -1 else i }
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DcTile(DcIcons.Bolt, size = 28.dp, iconSize = 14.dp)
                                Text(
                                    job.command,
                                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    color = dc.ink,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                DcBadge(job.state, tone = tone, spinner = job.state == "Running")
                            }
                            Text(
                                "task-api · ${job.time} · ${job.exit}",
                                style = TextStyle(fontSize = 11.sp),
                                color = dc.sub,
                                modifier = Modifier.padding(top = 4.dp, start = 36.dp),
                            )
                            if (expanded) {
                                Text(
                                    job.out,
                                    style = DcCodeSmallStyle,
                                    color = dc.ink,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(dc.code)
                                        .border(1.dp, dc.line, RoundedCornerShape(13.dp))
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SessionChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val dc = LocalDcColors.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) dc.bluewash else dc.surface)
            .border(1.dp, if (selected) Color.Transparent else dc.line, shape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(text, style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = if (selected) dc.accent else dc.sub)
    }
}
