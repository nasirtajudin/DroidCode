package com.droidc.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PasswordVisualTransformation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class DcTone { GOOD, WARN, BAD, RUN, NEUTRAL }

@Composable
fun dcToneColor(tone: DcTone): Color {
    val c = LocalDcColors.current
    return when (tone) {
        DcTone.GOOD -> c.green
        DcTone.WARN -> c.amber
        DcTone.BAD -> c.red
        DcTone.RUN -> c.accent
        DcTone.NEUTRAL -> c.sub
    }
}

@Composable
fun statusTone(status: String): DcTone = when (status) {
    "Succeeded", "Success", "Connected", "Complete" -> DcTone.GOOD
    "Failed", "Failure", "Blocked" -> DcTone.BAD
    "Running", "Working", "In progress", "Testing" -> DcTone.RUN
    "Queued", "Waiting" -> DcTone.WARN
    else -> DcTone.NEUTRAL
}

enum class DcButtonKind { DEFAULT, PRIMARY, GHOST, DANGER }

@Composable
fun DcButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: DcButtonKind = DcButtonKind.DEFAULT,
    enabled: Boolean = true,
    leading: ImageVector? = null,
) {
    val dc = LocalDcColors.current
    val shape = PillShape
    val bg = when (kind) {
        DcButtonKind.GHOST -> Color.Transparent
        DcButtonKind.PRIMARY -> dc.primary
        DcButtonKind.DANGER -> dc.red.dcTintRow()
        else -> dc.raised
    }
    val content = when (kind) {
        DcButtonKind.PRIMARY -> dc.onPrimary
        DcButtonKind.DANGER -> dc.red
        else -> dc.ink
    }
    val border = BorderStroke(
        1.dp,
        when (kind) {
            DcButtonKind.GHOST, DcButtonKind.PRIMARY -> Color.Transparent
            DcButtonKind.DANGER -> dc.red.dcTintLine()
            else -> dc.line
        },
    )
    Box(
        modifier = modifier
            .shadow(if (kind == DcButtonKind.PRIMARY) 4.dp else 0.dp, shape, ambientColor = Color(0x80000000), spotColor = Color(0x80000000))
            .clip(shape)
            .background(bg)
            .border(border, shape)
            .clickable(enabled = enabled) { onClick() }
            .heightIn(min = DcDimens.buttonMin)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            leading?.let { Icon(it, null, Modifier.size(16.dp), tint = content) }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) content else content.copy(alpha = 0.43f),
            )
        }
    }
}

@Composable
fun DcIconButton(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = DcDimens.iconButton,
    iconSize: Dp = 18.dp,
) {
    val dc = LocalDcColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, desc, Modifier.size(iconSize), tint = tint ?: dc.sub)
    }
}

@Composable
fun DcChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val dc = LocalDcColors.current
    val shape = PillShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) dc.bluewash else Color.Transparent)
            .border(BorderStroke(1.dp, if (selected) Color.Transparent else dc.line), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .heightIn(min = DcDimens.chipMin)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
            color = if (selected) dc.accent else dc.sub,
        )
    }
}

@Composable
fun DcBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: DcTone = DcTone.NEUTRAL,
    spinner: Boolean = false,
) {
    val color = dcToneColor(tone)
    val shape = PillShape
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.dcTintBg())
            .border(BorderStroke(1.dp, color.dcTintLine()), shape)
            .padding(horizontal = 7.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (spinner) DcSpinner() else Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Text(text, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = color)
        }
    }
}

@Composable
fun DcSpinner(size: Dp = 12.dp, modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        strokeWidth = 1.5.dp,
        trackColor = Color.Transparent,
    )
}

enum class DcCardVariant { NORMAL, FLAT, ALERT, ERROR }

@Composable
fun DcCard(
    modifier: Modifier = Modifier,
    variant: DcCardVariant = DcCardVariant.NORMAL,
    radius: Dp = 19.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dc = LocalDcColors.current
    val shape = RoundedCornerShape(radius)
    val borderColor = when (variant) {
        DcCardVariant.ALERT -> dc.amber.dcTintBorder()
        DcCardVariant.ERROR -> dc.red.dcTintBorder()
        else -> dc.line
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (variant == DcCardVariant.FLAT) Color.Transparent else dc.surface)
            .border(BorderStroke(1.dp, borderColor), shape)
            .padding(13.dp),
        content = content,
    )
}

@Composable
fun DcTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = DcDimens.tile,
    iconSize: Dp = 17.dp,
) {
    val dc = LocalDcColors.current
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(dc.raised)
            .border(BorderStroke(1.dp, dc.line), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(iconSize), tint = tint ?: dc.accent)
    }
}

@Composable
fun DcBrandMark(size: Dp = 30.dp, iconSize: Dp = 17.dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size / 3)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF242925))
            .border(BorderStroke(1.dp, Color(0xFF3B423B)), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(DcIcons.Forge, null, Modifier.size(iconSize), tint = Color(0xFFC1D0FF))
    }
}

@Composable
fun DcRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    end: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    divider: Boolean = true,
) {
    val dc = LocalDcColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = dc.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = dc.sub, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        end?.invoke()
    }
    if (divider) HorizontalDivider(color = dc.line, thickness = 1.dp)
}

@Composable
fun DcSectionLabel(text: String, modifier: Modifier = Modifier) {
    val dc = LocalDcColors.current
    Text(
        text.uppercase(),
        modifier = modifier.padding(top = 18.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelSmall,
        color = dc.sub,
    )
}

@Composable
fun DcField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    password: Boolean = false,
    singleLine: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val dc = LocalDcColors.current
    Column(modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold), color = dc.sub)
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(fontSize = 13.sp, color = dc.ink),
                cursorBrush = SolidColor(dc.accent),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                singleLine = singleLine,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(dc.code)
                    .border(BorderStroke(1.dp, dc.line), RoundedCornerShape(13.dp))
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty() && hint.isNotEmpty()) {
                            Text(hint, style = TextStyle(fontSize = 13.sp), color = dc.dim, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
            trailing?.invoke()
        }
    }
}

@Composable
fun DcSwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val dc = LocalDcColors.current
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 42.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = dc.ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = dc.sub)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = dc.accent,
                checkedTrackColor = dc.bluewash,
                checkedBorderColor = dc.accent,
                uncheckedThumbColor = dc.dim,
                uncheckedTrackColor = dc.code,
                uncheckedBorderColor = dc.line,
            ),
        )
    }
}

@Composable
fun DcProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val dc = LocalDcColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(PillShape)
            .background(dc.line),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(PillShape)
                .background(dc.accent),
        )
    }
}

@Composable
fun DcEmpty(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val dc = LocalDcColors.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        DcTile(icon)
        Text(title, style = MaterialTheme.typography.titleMedium, color = dc.ink, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = dc.sub, textAlign = TextAlign.Center)
        if (actions != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
        }
    }
}

@Composable
fun DcAppBar(
    title: String,
    meta: String? = null,
    modifier: Modifier = Modifier,
    nav: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val dc = LocalDcColors.current
    Column(modifier.fillMaxWidth().background(dc.bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = DcDimens.appbar)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            nav?.invoke()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = dc.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (meta != null) {
                    Text(meta, style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp), color = dc.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        HorizontalDivider(color = dc.line, thickness = 1.dp)
    }
}

@Composable
fun DcSeg(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dc = LocalDcColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(dc.code)
            .border(BorderStroke(1.dp, dc.line), RoundedCornerShape(13.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sel) dc.raised else Color.Transparent)
                    .border(BorderStroke(1.dp, if (sel) dc.line else Color.Transparent), RoundedCornerShape(10.dp))
                    .clickable { onSelect(i) }
                    .heightIn(min = 34.dp)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    o,
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = if (sel) dc.ink else dc.sub,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun DcCode(text: String, modifier: Modifier = Modifier, style: TextStyle = DcCodeStyle) {
    val dc = LocalDcColors.current
    Text(
        text,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(dc.code)
            .border(BorderStroke(1.dp, dc.line), RoundedCornerShape(13.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        style = style,
        color = dc.ink,
    )
}

@Composable
fun DcFab(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    DcButton(text, onClick, modifier, kind = DcButtonKind.PRIMARY, leading = icon)
}
