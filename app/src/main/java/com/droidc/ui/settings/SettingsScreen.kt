package com.droidc.ui.settings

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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcButton
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcChip
import com.droidc.core.design.DcCodeSmallStyle
import com.droidc.core.design.DcField
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcRow
import com.droidc.core.design.DcSectionLabel
import com.droidc.core.design.DcSeg
import com.droidc.core.design.DcSwitchRow
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.core.design.ThemeMode
import com.droidc.agent.EngineRuntime
import com.droidc.data.MockContent
import com.droidc.ui.AppViewModel

private val providers = listOf("OpenRouter", "OpenAI-compatible", "Gemini")

/** Settings: appearance, models, GitHub, security, background health, about. */
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val dc = LocalDcColors.current
    val theme by vm.theme.collectAsState()
    var provider by rememberSaveable { mutableIntStateOf(0) }
    var baseUrl by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf("") }
    var pat by rememberSaveable { mutableStateOf("") }
    var connState by remember { mutableStateOf("") }
    var approvals by rememberSaveable { mutableStateOf(true) }
    val clipboard = LocalClipboardManager.current
    val engine by EngineRuntime.health.collectAsState()

    LaunchedEffect(connState) {
        if (connState == "Testing") {
            kotlinx.coroutines.delay(900)
            connState = "Connected"
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(dc.bg)
            .verticalScroll(rememberScrollState()),
    ) {
        DcAppBar("Settings", "Appearance · Models · Security")

        DcSectionLabel("Appearance", Modifier.padding(horizontal = 16.dp))
        DcCard(Modifier.padding(horizontal = 16.dp)) {
            DcSeg(ThemeMode.entries.map { it.label }, theme.ordinal) { i ->
                vm.setTheme(ThemeMode.entries[i])
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Dark, Light and AMOLED keep the exact prototype palette.",
                style = TextStyle(fontSize = 11.sp),
                color = dc.dim,
            )
        }

        DcSectionLabel("Models", Modifier.padding(horizontal = 16.dp))
        DcCard(Modifier.padding(horizontal = 16.dp)) {
            DcSeg(providers, provider) { provider = it; connState = "" }
            if (provider != 0) {
                DcField("Base URL", baseUrl, { baseUrl = it }, hint = "https://your-endpoint/v1")
            }
            DcField("API key", key, { key = it }, hint = "sk-or-v1 …", password = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                DcButton("Test connection", { connState = "Testing" }, enabled = key.isNotBlank())
                when {
                    connState == "Testing" -> DcBadge("Testing", tone = DcTone.RUN, spinner = true)
                    connState == "Connected" -> DcBadge("Connected", tone = DcTone.GOOD)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Keys are stored on-device only.", style = TextStyle(fontSize = 11.sp), color = dc.dim)
        }

        DcSectionLabel("GitHub", Modifier.padding(horizontal = 16.dp))
        DcCard(Modifier.padding(horizontal = 16.dp)) {
            DcField("Personal access token", pat, { pat = it }, hint = "ghp …", password = true)
            Text(
                "scope: repo + workflow · used for clone, push and remote builds",
                style = TextStyle(fontSize = 11.sp),
                color = dc.dim,
            )
        }

        DcSectionLabel("Security", Modifier.padding(horizontal = 16.dp))
        DcCard(Modifier.padding(horizontal = 16.dp)) {
            DcSwitchRow(
                "Approve shell commands",
                approvals,
                { approvals = it },
                subtitle = "Tier 2 — one-time or remembered consent",
            )
            DcSwitchRow(
                "Denylist enforcement",
                true,
                { /* locked in Phase 2 */ },
                subtitle = "Recursive deletes require typed confirmation (Tier 3)",
            )
        }

        DcSectionLabel("Background health", Modifier.padding(horizontal = 16.dp))
        DcCard(Modifier.padding(horizontal = 16.dp)) {
            DcRow(
                "Keep the engine alive",
                subtitle = "Whitelist DroidCode from battery optimizations",
                leading = { DcTile(DcIcons.Bolt) },
                divider = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                DcChip("Copy ADB command") { clipboard.setText(AnnotatedString(MockContent.adbCommand)) }
                if (engine.online) {
                    DcBadge("Engine online", tone = DcTone.GOOD)
                } else {
                    DcBadge("Engine offline", tone = DcTone.WARN)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "supervisor probes http://127.0.0.1:${engine.port}/app every 5 s · " +
                    "Bionic userspace ships at filesDir/usr/bin",
                style = DcCodeSmallStyle,
                color = dc.sub,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                MockContent.adbCommand,
                style = DcCodeSmallStyle,
                color = dc.sub,
            )
        }

        DcSectionLabel("About", Modifier.padding(horizontal = 16.dp))
        DcCard(Modifier.padding(horizontal = 16.dp)) {
            DcRow("Version", subtitle = "0.1.0 · Phase 5", divider = true)
            DcRow("Engineering blueprint", subtitle = "v1.0 · 17 chapters", divider = true)
            DcRow(
                "Linux runtime",
                subtitle = "supervisor live · Bionic userspace pending",
                divider = false,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
