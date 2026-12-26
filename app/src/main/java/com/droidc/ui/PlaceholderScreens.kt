package com.droidc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.droidc.core.design.DcAppBar
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcCard
import com.droidc.core.design.DcCardVariant
import com.droidc.core.design.DcEmpty
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors

/** Styled empty state used until a surface gets its real implementation phase. */
@Composable
fun DcPlaceholderScreen(
    title: String,
    phase: Int,
    note: String,
    icon: ImageVector,
) {
    val dc = LocalDcColors.current
    Column(Modifier.fillMaxSize().background(dc.bg)) {
        DcAppBar(title, "DroidCode · Android")
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            DcCard {
                DcEmpty(icon, title, note) {
                    DcBadge("Phase $phase", tone = DcTone.WARN)
                }
            }
        }
    }
}
