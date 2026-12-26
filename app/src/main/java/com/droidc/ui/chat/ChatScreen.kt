package com.droidc.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcBrandMark
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcChip
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcIconButton
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcSpinner
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.data.ApprovalKind
import com.droidc.data.ApprovalState
import com.droidc.data.ChatPhase
import com.droidc.data.Role

@Composable
fun ChatScreen(
    vm: ChatViewModel,
    project: String,
    branch: String,
    onOpenTerminal: () -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val dc = LocalDcColors.current
    val state by vm.state
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.streamText, state.phase) {
        if (state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex)
        }
    }

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar(
            title = project,
            meta = "Project workspace · $branch",
            nav = { DcBrandMark() },
            actions = {
                if (state.running > 0) {
                    DcChip("${state.running} running", selected = true, onClick = onOpenTerminal)
                }
                if (state.phase == ChatPhase.AWAITING_APPROVAL) {
                    DcBadge("Needs approval", tone = DcTone.WARN)
                }
                DcIconButton(DcIcons.Terminal, "Open terminal", onOpenTerminal)
                DcIconButton(DcIcons.More, "Menu", onOpenDrawer)
            },
        )

        if (state.messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                DcCard {
                    DcEmpty(
                        DcIcons.Spark,
                        "Start a chat",
                        "Ask for a change in this project. The agent reads files, proposes diffs and asks before writing.",
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp),
            ) {
                item(key = "day") { DayChip("Today") }
                items(state.messages, key = { it.id }) { msg ->
                    MessageView(msg, state, vm)
                }
            }
        }

        Composer(
            enabled = state.phase != ChatPhase.THINKING && state.phase != ChatPhase.RUNNING && state.phase != ChatPhase.AWAITING_APPROVAL,
            onSend = { text, context -> vm.send(text, context) },
        )
    }
}

@Composable
private fun MessageView(msg: ChatMessageView, state: ChatUiState, vm: ChatViewModel) {
    val dc = LocalDcColors.current
    if (msg.role == Role.USER) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            val shape = RoundedCornerShape(topStart = 19.dp, topEnd = 19.dp, bottomEnd = 5.dp, bottomStart = 19.dp)
            Box(
                Modifier
                    .widthIn(max = 320.dp)
                    .clip(shape)
                    .background(dc.raised)
                    .border(1.dp, dc.line, shape)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(msg.text, style = TextStyle(fontSize = 13.sp, lineHeight = 19.sp), color = dc.ink)
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                DcBrandMark(size = 23.dp, iconSize = 13.dp)
                Text("DroidCode", style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = dc.ink)
                if (state.phase == ChatPhase.THINKING) {
                    DcBadge("Thinking", tone = DcTone.RUN, spinner = true)
                } else if (state.phase == ChatPhase.RUNNING) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        DcSpinner(11.dp)
                        Text("Working", style = TextStyle(fontSize = 11.sp), color = dc.sub)
                    }
                }
            }
            msg.segments.forEach { seg ->
                when (seg) {
                    is TextSeg -> Text(
                        seg.text,
                        style = TextStyle(fontSize = 13.sp, lineHeight = 21.sp),
                        color = dc.ink,
                    )
                    is TraceSeg -> TraceCard(seg.step)
                    is ApprovalSeg -> when (seg.kind) {
                        ApprovalKind.PATCH -> PatchApprovalCard(seg.state) { decision ->
                            vm.decide(decision)
                        }
                        ApprovalKind.PUSH -> PushApprovalCard(seg.state) { decision ->
                            vm.decide(decision)
                        }
                    }
                    is BlockedSeg -> BlockedCard(seg.command, seg.reason)
                    is FootnoteSeg -> FootnoteRow(seg.usage, seg.checkpoint)
                }
            }
            if (state.streamText.isNotEmpty() && msg == state.messages.lastOrNull { it.role == Role.ASSISTANT }) {
                Text(
                    state.streamText,
                    style = TextStyle(fontSize = 13.sp, lineHeight = 21.sp),
                    color = dc.ink,
                )
            }
        }
    }
}

@Composable
private fun Composer(enabled: Boolean, onSend: (String, String?) -> Unit) {
    val dc = LocalDcColors.current
    var text by remember { mutableStateOf("") }
    var useContext by remember { mutableStateOf(true) }
    val shape = RoundedCornerShape(23.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .background(dc.bg)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(dc.surface)
                .border(1.dp, dc.line, shape)
                .padding(horizontal = 9.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, color = dc.ink),
                    cursorBrush = SolidColor(dc.accent),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 24.dp, max = 96.dp),
                )
                Spacer(Modifier.size(8.dp))
                Box(
                    Modifier
                        .size(37.dp)
                        .clip(CircleShape)
                        .background(if (enabled && text.isNotBlank()) dc.primary else dc.raised)
                        .clickable(enabled = enabled && text.isNotBlank()) {
                            onSend(text.trim(), if (useContext) "@src/routes/tasks.py" else null)
                            text = ""
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(DcIcons.Up, "Send", Modifier.size(18.dp), tint = if (enabled && text.isNotBlank()) dc.onPrimary else dc.dim)
                }
            }
        }
        Row(
            Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DcChip("@src/routes/tasks.py", selected = useContext) { useContext = !useContext }
            DcChip("claude-sonnet", selected = false)
            DcChip("Agent", selected = true)
        }
    }
}
