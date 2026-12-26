package com.droidc.ui.nav

import androidx.compose.ui.graphics.vector.ImageVector
import com.droidc.core.design.DcIcons

object DcRoutes {
    const val ONBOARDING = "onboarding"
    const val CHAT = "chat"
    const val TERMINAL = "terminal"
    const val PREVIEW = "preview"
    const val PROJECTS = "projects"
    const val EDITOR = "editor"
    const val FILES = "files"
    const val GIT = "git"
    const val SETTINGS = "settings"
}

/**
 * Bottom navigation is deliberately chat-first: Chat, Terminal, Preview and the
 * menu drawer. Projects / Files / Editor / Git / Settings live inside the
 * drawer as two-line rows together with chat history (user requirement).
 */
enum class DcTab(val route: String, val label: String, val icon: ImageVector) {
    CHAT(DcRoutes.CHAT, "Chat", DcIcons.Chat),
    TERMINAL(DcRoutes.TERMINAL, "Terminal", DcIcons.Terminal),
    PREVIEW(DcRoutes.PREVIEW, "Preview", DcIcons.Eye),
    MENU("menu", "Menu", DcIcons.List),
}
