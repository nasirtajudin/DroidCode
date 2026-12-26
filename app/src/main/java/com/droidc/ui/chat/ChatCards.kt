package com.droidc.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcButton
import com.droidc.core.design.DcButtonKind
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcCardVariant
import com.droidc.core.design.DcChip
import com.droidc.core.design.DcCodeSmallStyle
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcSpinner
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.core.design.statusTone
import com.droidc.data.ApprovalData
import com.droidc.data.ApprovalKind
import com.droidc.data.ApprovalState
import com.droidc.data.DiffLine
import com.droidc.data.ScriptStep

private fun toolIcon(tool: String) = when (tool) {
    "fs.read" -> DcIcons.File
    "fs.search" -> DcIcons.Search
    "fs.patch" -> DcIcons.Save
    "shell.exec" -> DcIcons.Terminal
    "git.commit" -> DcIcons.Branch
    "git.push" -> DcIcons.Cloud
    else -> DcIcons.Bolt
}

@Composable
fun DayChip(label: String) {
    Box(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        DcChip(label)
    }
}

/** Expandable tool-trace card with status badge and optional log. */
@Composable
fun TraceCard(step: ScriptStep.Trace) {
    val dc = LocalDcColors.current
    var open by remember { mutableStateOf(step.status == "Failed") }
    val tone = statusTone(step.status)
    val shape = RoundedCornerShape(15.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(dc.surface)
            .border(BorderStroke(1.dp, dc.line), shape),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (step.status == "Running") {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(dc.raised)
                        .border(BorderStroke(1.dp, dc.line), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    DcSpinner(13.dp)
                }
            } else {
                DcTile(toolIcon(step.tool), size = 28.dp, iconSize = 14.dp)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        step.tool,
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = dc.accent,
                    )
                    Text(
                        step.title,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = dc.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "${step.digest} · ${step.time}",
                    style = TextStyle(fontSize = 11.sp),
                    color = dc.sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            DcBadge(step.status, tone = tone, spinner = step.status == "Running")
            Icon(
                if (open) DcIcons.Up else DcIcons.Down,
                null,
                Modifier.size(15.dp),
                tint = dc.dim,
            )
        }
        if (open && step.log != null) {
            Row(Modifier.padding(horizontal = 10.dp)) {
                Text(
                    step.log,
                    style = DcCodeSmallStyle,
                    color = dc.ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(dc.code)
                        .border(BorderStroke(1.dp, dc.line), RoundedCornerShape(13.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                )
            }
        }
        if (open && step.badge != null) {
            Row(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 9.dp)) {
                DcBadge(step.badge, tone = if (step.badge!!.startsWith("Tier")) DcTone.RUN else DcTone.WARN)
            }
        }
    }
}

/** Tier-2 patch approval card with inline diff. */
@Composable
fun PatchApprovalCard(state: ApprovalState, onDecide: (ApprovalState) -> Unit) {
    val dc = LocalDcColors.current
    val haptic = LocalHapticFeedback.current
    val decided = state != ApprovalState.PENDING
    DcCard(variant = if (decided) DcCardVariant.NORMAL else DcCardVariant.ALERT) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            DcTile(DcIcons.Shield, tint = if (decided) dc.green else dc.amber)
            Column(Modifier.weight(1f)) {
                Text("Apply pagination patch", style = MaterialTheme.typography.titleMedium, color = dc.ink)
                Text("Tier 2 · One-time approval", style = TextStyle(fontSize = 11.sp), color = dc.sub)
            }
            if (decided) DcBadge(if (state == ApprovalState.APPROVED) "Approved" else "Rejected", tone = statusTone(if (state == ApprovalState.APPROVED) "Succeeded" else "Blocked"))
        }
        DiffView(ApprovalData.patchLines)
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                ApprovalData.patchMeta,
                style = TextStyle(fontSize = 11.sp),
                color = dc.sub,
                modifier = Modifier.weight(1f),
            )
        }
        if (!decided) {
            Row(
                Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DcButton("Approve", { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onDecide(ApprovalState.APPROVED) }, kind = DcButtonKind.PRIMARY)
                DcChip("Always for .py patches")
                DcButton("Reject", { onDecide(ApprovalState.REJECTED) }, kind = DcButtonKind.DANGER)
            }
        }
    }
}

/** Tier-2 push consent card. */
@Composable
fun PushApprovalCard(state: ApprovalState, onDecide: (ApprovalState) -> Unit) {
    val dc = LocalDcColors.current
    val haptic = LocalHapticFeedback.current
    val decided = state != ApprovalState.PENDING
    DcCard(variant = if (decided) DcCardVariant.NORMAL else DcCardVariant.ALERT) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            DcTile(DcIcons.Cloud, tint = if (decided) dc.green else dc.amber)
            Column(Modifier.weight(1f)) {
                Text("Push to GitHub", style = MaterialTheme.typography.titleMedium, color = dc.ink)
                Text("Tier 2 · Project consent", style = TextStyle(fontSize = 11.sp), color = dc.sub)
            }
            if (decided) DcBadge(if (state == ApprovalState.APPROVED) "Approved" else "Skipped", tone = statusTone(if (state == ApprovalState.APPROVED) "Succeeded" else "Waiting"))
        }
        Text(
            ApprovalData.pushCommand,
            style = DcCodeSmallStyle,
            color = dc.ink,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(dc.code)
                .border(BorderStroke(1.dp, dc.line), RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
        )
        Text(ApprovalData.pushNote, style = TextStyle(fontSize = 11.sp), color = dc.sub)
        if (!decided) {
            Row(
                Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DcButton("Approve once", { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onDecide(ApprovalState.APPROVED) }, kind = DcButtonKind.PRIMARY)
                DcChip("Always for this project")
                DcButton("Deny", { onDecide(ApprovalState.REJECTED) }, kind = DcButtonKind.DANGER)
            }
        }
    }
}

@Composable
fun DiffView(lines: List<DiffLine>) {
    val dc = LocalDcColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(dc.code)
            .border(BorderStroke(1.dp, dc.line), RoundedCornerShape(13.dp)),
    ) {
        lines.forEach { line ->
            val color = when (line.kind) {
                '+' -> dc.green
                '-' -> dc.red
                else -> dc.ink
            }
            val bg = when (line.kind) {
                '+' -> dc.green.dcTintBg()
                '-' -> dc.red.dcTintBg()
                else -> Color.Transparent
            }
            Text(
                line.text,
                style = DcCodeSmallStyle,
                color = color,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bg)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
fun BlockedCard(command: String, reason: String) {
    val dc = LocalDcColors.current
    DcCard(variant = DcCardVariant.ERROR) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            DcTile(DcIcons.Lock, tint = dc.red)
            Column(Modifier.weight(1f)) {
                Text("Command blocked", style = MaterialTheme.typography.titleMedium, color = dc.ink)
                Text("Tier 3 required", style = TextStyle(fontSize = 11.sp), color = dc.red)
            }
        }
        Text(
            command,
            style = DcCodeSmallStyle,
            color = dc.red,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(dc.red.dcTintBg())
                .border(BorderStroke(1.dp, dc.red.dcTintLine()), RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
        )
        Text(reason, style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp), color = dc.sub)
    }
}

@Composable
fun FootnoteRow(usage: String, checkpoint: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        DcBadge(usage, tone = DcTone.NEUTRAL)
        DcBadge("Checkpoint $checkpoint", tone = DcTone.RUN)
    }
}
