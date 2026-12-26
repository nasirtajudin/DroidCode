package com.droidc.ui.onboarding

import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcBrandMark
import com.droidc.core.design.DcButton
import com.droidc.core.design.DcButtonKind
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcCodeSmallStyle
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcField
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcProgressBar
import com.droidc.core.design.DcRow
import com.droidc.core.design.DcSwitchRow
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.core.design.statusTone
import com.droidc.ui.AppViewModel

private val providers = listOf("OpenRouter", "OpenAI-compatible", "Gemini")

/** Five-step first run: hero → Bionic bootstrap → permissions → BYOK → GitHub. */
@Composable
fun OnboardingScreen(vm: AppViewModel, onDone: () -> Unit) {
    val dc = LocalDcColors.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var boot by rememberSaveable { mutableIntStateOf(0) }
    var provider by rememberSaveable { mutableIntStateOf(0) }
    var key by rememberSaveable { mutableStateOf("") }
    var pat by rememberSaveable { mutableStateOf("") }
    var notify by rememberSaveable { mutableStateOf(true) }
    var battery by rememberSaveable { mutableStateOf(true) }
    var installPerm by rememberSaveable { mutableStateOf(false) }
    var connState by remember { mutableStateOf("") }

    LaunchedEffect(step) {
        if (step == 1) {
            boot = 0
            for (s in 1..3) {
                kotlinx.coroutines.delay(720)
                boot = s
            }
        }
    }

    LaunchedEffect(connState) {
        if (connState == "Testing") {
            kotlinx.coroutines.delay(900)
            connState = "Connected"
        }
    }

    fun finish() {
        vm.completeOnboarding()
        onDone()
    }

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                DcBrandMark()
                Text("DroidCode", style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.35).sp), color = dc.ink)
            }
            Text(
                if (step == 1) "Cancel setup" else "Skip",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = dc.sub,
                modifier = Modifier.clickable { finish() },
            )
        }

        Box(Modifier.weight(1f)) {
            Crossfade(targetState = step, label = "onboarding") { s ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    when (s) {
                        0 -> HeroStep()
                        1 -> BootstrapStep(boot)
                        2 -> PermissionsStep(
                            notify, battery, installPerm,
                            onNotify = { notify = it },
                            onBattery = { battery = it },
                            onInstall = { installPerm = it },
                        )
                        3 -> KeyStep(
                            provider, key, connState,
                            onProvider = { provider = it; connState = "" },
                            onKey = { key = it },
                            onTest = { connState = "Testing" },
                        )
                        else -> GitHubStep(pat, onPat = { pat = it })
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(5) { i ->
                    Box(
                        Modifier
                            .size(width = if (i == step) 16.dp else 6.dp, height = 6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (i == step) dc.accent else dc.line),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (step > 0) {
                DcButton("Back", { if (step > 0) step-- })
                Spacer(Modifier.width(8.dp))
            }
            DcButton(
                if (step == 4) "Enter DroidCode" else "Continue",
                {
                    if (step == 4) finish() else step++
                },
                enabled = step != 1 || boot == 3,
                kind = DcButtonKind.PRIMARY,
                leading = if (step == 0) DcIcons.Right else null,
            )
        }
    }
}

@Composable
private fun Eyebrow(text: String) {
    val dc = LocalDcColors.current
    Text(
        text,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp),
        color = dc.accent,
    )
    Spacer(Modifier.height(7.dp))
}

@Composable
private fun StepTitle(text: String) {
    val dc = LocalDcColors.current
    Text(
        text,
        style = TextStyle(fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.2).sp, lineHeight = 31.sp),
        color = dc.ink,
    )
}

@Composable
private fun Subtitle(text: String) {
    val dc = LocalDcColors.current
    Text(text, style = TextStyle(fontSize = 13.sp, lineHeight = 19.sp), color = dc.sub)
    Spacer(Modifier.height(14.dp))
}

@Composable
private fun HeroStep() {
    val dc = LocalDcColors.current
    val heroShape = RoundedCornerShape(27.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(heroShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF14161A), dc.bluewash)))
                .border(1.dp, dc.line, heroShape)
                .height(205.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniCard(DcIcons.Terminal, "pytest · 18 passed", Modifier.graphicsLayerX(-1.5f))
                MiniCard(DcIcons.Code, "main · 2 files changed", Modifier.graphicsLayerX(1.4f))
                MiniCard(DcIcons.Check, "push → origin", Modifier.graphicsLayerX(-0.8f))
            }
        }
        Spacer(Modifier.height(26.dp))
        Eyebrow("DroidCode for Android")
        Text(
            "Make things.\nFrom your phone.",
            style = TextStyle(fontSize = 37.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.8).sp, lineHeight = 38.sp),
            color = dc.ink,
        )
        Spacer(Modifier.height(14.dp))
        Subtitle(
            "A coding agent, a real Linux workspace, a terminal and a preview — " +
                "built as a native Android app. You approve every sensitive action."
        )
    }
}

private fun Modifier.graphicsLayerX(deg: Float): Modifier =
    this.then(Modifier.graphicsLayer(rotationZ = deg))

@Composable
private fun MiniCard(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val dc = LocalDcColors.current
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(dc.surface.copy(alpha = 0.92f))
            .border(1.dp, dc.line, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DcTile(icon, size = 30.dp, iconSize = 15.dp)
        Text(label, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = dc.ink)
    }
}

@Composable
private fun BootstrapStep(boot: Int) {
    val dc = LocalDcColors.current
    val stages = listOf("Downloading bootstrap (24 MB)", "Extracting Bionic userspace", "Linking pkg + oc-box")
    Column {
        Eyebrow("01 / Local environment")
        StepTitle("Set up Linux.")
        Spacer(Modifier.height(10.dp))
        Subtitle("DroidCode installs a Bionic Linux userspace in app-private storage — no root, no PRoot, nothing leaves the device.")
        DcCard {
            Text("Bootstrap progress", style = MaterialTheme.typography.titleMedium, color = dc.ink)
            Spacer(Modifier.height(6.dp))
            stages.forEachIndexed { i, name ->
                val state = when {
                    boot > i -> "Complete"
                    boot == i -> "Working"
                    else -> "Waiting"
                }
                DcRow(
                    name,
                    leading = { DcTile(if (i == 0) DcIcons.Download else DcIcons.Grid, size = 28.dp, iconSize = 14.dp) },
                    end = { DcBadge(state, tone = statusTone(state), spinner = state == "Working") },
                )
            }
            Spacer(Modifier.height(6.dp))
            DcProgressBar(listOf(0.12f, 0.48f, 0.78f, 1f)[boot])
            Spacer(Modifier.height(6.dp))
            Text("24 MB · GitHub Release bootstrap", style = TextStyle(fontSize = 11.sp), color = dc.dim)
        }
    }
}

@Composable
private fun PermissionsStep(
    notify: Boolean,
    battery: Boolean,
    install: Boolean,
    onNotify: (Boolean) -> Unit,
    onBattery: (Boolean) -> Unit,
    onInstall: (Boolean) -> Unit,
) {
    val dc = LocalDcColors.current
    Column {
        Eyebrow("02 / Android permissions")
        StepTitle("Stay in control.")
        Spacer(Modifier.height(10.dp))
        Subtitle("Three switches decide how alive DroidCode is when you leave the app. Everything can change later in Settings.")
        DcCard {
            DcSwitchRow("Allow notifications", notify, onNotify, subtitle = "Job and approval alerts")
            DcSwitchRow("Keep engine running", battery, onBattery, subtitle = "Background health · whitelist via ADB")
            DcSwitchRow("Install packages", install, onInstall, subtitle = "pkg install needs approval first")
        }
        Spacer(Modifier.height(10.dp))
        DcCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                DcTile(DcIcons.Shield)
                Text(
                    "You approve sensitive actions — review a diff before it lands.",
                    style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
                    color = dc.sub,
                )
            }
        }
    }
}

@Composable
private fun KeyStep(
    provider: Int,
    key: String,
    connState: String,
    onProvider: (Int) -> Unit,
    onKey: (String) -> Unit,
    onTest: () -> Unit,
) {
    val dc = LocalDcColors.current
    Column {
        Eyebrow("03 / Bring your own key")
        StepTitle("Connect your AI.")
        Spacer(Modifier.height(10.dp))
        Subtitle("Keys are stored on-device only and sent straight to the provider over HTTPS.")
        providers.forEachIndexed { i, name ->
            val selected = i == provider
            val shape = RoundedCornerShape(13.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(shape)
                    .background(if (selected) dc.bluewash else dc.surface)
                    .border(1.dp, if (selected) dc.accent else dc.line, shape)
                    .clickable { onProvider(i) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DcTile(if (i == 2) DcIcons.Spark else DcIcons.Bolt, tint = if (selected) dc.accent else dc.sub)
                Column(Modifier.weight(1f)) {
                    Text(name, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = dc.ink)
                    Text(
                        when (i) {
                            0 -> "One key, many models"
                            1 -> "Any /v1/chat endpoint"
                            else -> "Gemini API key"
                        },
                        style = TextStyle(fontSize = 11.sp),
                        color = dc.sub,
                    )
                }
                Text(
                    if (selected) "Selected" else "Select",
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = if (selected) dc.accent else dc.dim,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        DcField("API key", key, onKey, hint = "sk-or-v1 …", password = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            DcButton("Test connection", onTest, enabled = key.isNotBlank())
            when {
                connState == "Testing" -> DcBadge("Testing", tone = DcTone.RUN, spinner = true)
                connState == "Connected" -> DcBadge("Connected", tone = DcTone.GOOD)
            }
        }
    }
}

@Composable
private fun GitHubStep(pat: String, onPat: (String) -> Unit) {
    val dc = LocalDcColors.current
    Column {
        Eyebrow("04 / Optional connection")
        StepTitle("Connect GitHub.")
        Spacer(Modifier.height(10.dp))
        Subtitle("Clone, push and trigger remote builds. You can skip this and paste a token later in Settings.")
        DcField("Personal access token", pat, onPat, hint = "ghp … · scope: repo + workflow", password = true)
        Spacer(Modifier.height(8.dp))
        DcCard {
            DcEmpty(
                DcIcons.Cloud,
                "Skip for now",
                "Without a token you can still code locally, run tests and preview. Git stays local until you connect.",
            )
        }
    }
}
