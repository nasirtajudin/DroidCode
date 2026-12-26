package com.droidc.ui.preview

import android.webkit.WebView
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcButton
import com.droidc.core.design.DcButtonKind
import com.droidc.core.design.DcCode
import com.droidc.core.design.DcCodeSmallStyle
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcIconButton
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.data.MockContent

private val WebCard = Color(0xFFF0F1EB)
private val WebInk = Color(0xFF232721)
private val WebSub = Color(0xFF566750)
private val WebLine = Color(0xFFD5D9CF)
private val WebGreen = Color(0xFF506A46)

/**
 * Loopback preview surface (Phase 7): a real WebView over the loopback
 * server that serves the active project's files, with the server's log
 * streaming into the console block. The task board stays as the idle
 * visual until the Bionic dev servers arrive (5 b).
 */
@Composable
fun PreviewScreen(vm: PreviewViewModel, project: String) {
    val dc = LocalDcColors.current
    val state by vm.state.collectAsState()
    var reload by rememberSaveable { mutableIntStateOf(0) }
    val webViewRef = remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(project) { vm.onProjectChanged(project) }
    LaunchedEffect(reload) {
        if (reload > 0 && state.state == PreviewState.RUNNING) webViewRef.value?.reload()
    }

    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar(
            "Preview",
            "Loopback WebView · 127.0.0.1",
            actions = {
                DcIconButton(DcIcons.Refresh, "Reload", { reload++ })
            },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DcBadge("127.0.0.1:${state.port}", tone = if (state.state == PreviewState.RUNNING) DcTone.RUN else DcTone.NEUTRAL)
                when (state.state) {
                    PreviewState.RUNNING -> DcBadge("Server running", tone = DcTone.GOOD)
                    PreviewState.FAILED -> DcBadge("Server failed", tone = DcTone.BAD)
                    PreviewState.IDLE -> DcBadge("Server stopped", tone = DcTone.WARN)
                }
                Spacer(Modifier.weight(1f))
                DcBadge("reload #$reload", tone = DcTone.NEUTRAL)
            }
            Spacer(Modifier.height(12.dp))

            if (state.state == PreviewState.RUNNING) {
                // Real WebView over the loopback server.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(WebCard)
                        .border(1.dp, WebLine, RoundedCornerShape(17.dp)),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewRef.value = this
                                loadUrl(state.url)
                            }
                        },
                        update = { view ->
                            if (view.url != state.url) view.loadUrl(state.url)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Serving $project from the workspace · tap reload after edits",
                    style = TextStyle(fontSize = 11.sp),
                    color = dc.dim,
                )
            } else {
                // Idle visual: the prototype task board, until dev servers land.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(17.dp))
                        .background(WebCard)
                        .border(1.dp, WebLine, RoundedCornerShape(17.dp))
                        .padding(14.dp),
                ) {
                    Text("TASK BOARD", style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp), color = WebSub)
                    Spacer(Modifier.height(6.dp))
                    Text("Today", style = TextStyle(fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp), color = WebInk)
                    Spacer(Modifier.height(6.dp))
                    MockContent.previewTasks.forEach { (label, done) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (done) WebGreen else Color.Transparent)
                                    .border(1.dp, if (done) WebGreen else WebLine, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (done) {
                                    Icon(DcIcons.Check, null, Modifier.size(11.dp), tint = Color.White)
                                }
                            }
                            Text(label, style = TextStyle(fontSize = 12.sp), color = WebInk)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Static preview runs now; dev servers (uvicorn) arrive with the Bionic userspace.",
                    style = TextStyle(fontSize = 11.sp),
                    color = dc.dim,
                )
            }

            Spacer(Modifier.height(14.dp))
            if (state.console.isEmpty()) {
                DcCode(
                    "[preview console]\nStart the server — requests, served files and errors stream here in real time.",
                    style = DcCodeSmallStyle,
                )
            } else {
                DcCode(state.console.joinToString("\n"), style = DcCodeSmallStyle)
            }
            Spacer(Modifier.height(4.dp))
            Text("The agent reads this console to debug.", style = TextStyle(fontSize = 11.sp), color = dc.dim)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                when (state.state) {
                    PreviewState.RUNNING -> DcButton(
                        "Stop server",
                        { vm.stop() },
                        kind = DcButtonKind.DANGER,
                        leading = DcIcons.Terminal,
                    )
                    else -> DcButton(
                        "Serve $project",
                        { vm.serve(project) },
                        kind = DcButtonKind.PRIMARY,
                        leading = DcIcons.Cloud,
                    )
                }
                DcButton("Send screenshot to AI", {}, enabled = false, leading = DcIcons.Spark)
                DcBadge("with engine", tone = DcTone.WARN)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
