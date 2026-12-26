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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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
import com.droidc.core.design.DcSpinner
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.core.design.statusTone
import com.droidc.data.MockContent

/**
 * Terminal surface (Phase 5): one real app-scoped shell session next to the
 * scripted demo session, plus the agent job monitor. Visual language
 * unchanged from the approved prototype.
 */
@Composable
fun TerminalScreen(vm: TerminalViewModel) {
    val dc = LocalDcColors.current
    val state by vm.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var session by rememberSaveable { mutableIntStateOf(0) }
    var openJob by remember { mutableStateOf(-1) }
    var command by remember { mutableStateOf("") }
    val scroll = rememberScrollState()

    // Keep the newest command in view while output streams.
    LaunchedEffect(state.blocks.size, state.blocks.lastOrNull()?.lines?.size) {
        if (tab == 0 && session == 0) scroll.animateScrollTo(scroll.maxValue)
    }

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar("Terminal", "My sessions · AI tasks")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(16.dp),
        ) {
            DcSeg(listOf("My sessions", "AI tasks"), tab) { tab = it }
            Spacer(Modifier.height(12.dp))
            if (tab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SessionChip("shell", session == 0) { session = 0 }
                    SessionChip("server (demo)", session == 1) { session = 1 }
                }
                Spacer(Modifier.height(10.dp))
                if (session == 0) {
                    // Real app-scoped shell.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(dc.code)
                            .border(1.dp, dc.line, RoundedCornerShape(13.dp))
                            .heightIn(min = 200.dp)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                    ) {
                        if (state.blocks.isEmpty()) {
                            Text(
                                "droidc@android:${state.cwd}$ _",
                                style = DcCodeStyle,
                                color = dc.dim,
                            )
                        }
                        state.blocks.forEach { block ->
                            Text(
                                "droidc@android:${state.cwd}$ ${block.command}",
                                style = DcCodeStyle,
                                color = dc.accent,
                            )
                            block.lines.forEach { line ->
                                Text(line, style = DcCodeStyle, color = dc.ink)
                            }
                            when {
                                block.running -> Row(
                                    Modifier.padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    DcSpinner(10.dp)
                                }
                                else -> Text("exit ${block.exit}", style = DcCodeStyle, color = dc.dim)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    CommandInput(
                        value = command,
                        onChange = { command = it },
                        onSend = {
                            vm.run(command)
                            command = ""
                        },
                        enabled = !state.running,
                    )
                } else {
                    val term = MockContent.termSessions[1]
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
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    DcButton(
                        "New session",
                        {
                            vm.newSession()
                            session = 0
                        },
                        kind = DcButtonKind.GHOST,
                        leading = DcIcons.Plus,
                    )
                    DcBadge("shell over pipes · PTY with engine", tone = DcTone.WARN)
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

/** Composer-style input for the real shell, using the chat composer's language. */
@Composable
private fun CommandInput(
    value: String,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
    enabled: Boolean,
) {
    val dc = LocalDcColors.current
    val shape = RoundedCornerShape(23.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(shape)
                .background(dc.surface)
                .border(1.dp, dc.line, shape)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$ ", style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = dc.accent)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = dc.ink),
                cursorBrush = SolidColor(dc.accent),
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            Modifier
                .size(37.dp)
                .clip(CircleShape)
                .background(if (enabled && value.isNotBlank()) dc.primary else dc.raised)
                .clickable(enabled = enabled && value.isNotBlank()) { onSend() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                DcIcons.Up,
                "Run",
                Modifier.size(18.dp),
                tint = if (enabled && value.isNotBlank()) dc.onPrimary else dc.dim,
            )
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
