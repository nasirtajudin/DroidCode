package com.droidc

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.droidc.core.design.DcBadge
import com.droidc.core.design.DcBrandMark
import com.droidc.core.design.DcButton
import com.droidc.core.design.DcButtonKind
import com.droidc.core.design.DcDimens
import com.droidc.core.design.DcIcons
import com.droidc.core.design.DcSectionLabel
import com.droidc.core.design.DcTile
import com.droidc.core.design.DcTone
import com.droidc.core.design.LocalDcColors
import com.droidc.core.design.PillShape
import com.droidc.data.MockContent
import com.droidc.project.ProjectStore
import com.droidc.ui.AppViewModel
import com.droidc.ui.chat.ChatScreen
import com.droidc.ui.chat.ChatViewModel
import com.droidc.ui.editor.EditorScreen
import com.droidc.ui.editor.EditorViewModel
import com.droidc.ui.files.FilesScreen
import com.droidc.ui.files.FileTreeViewModel
import com.droidc.ui.git.GitScreen
import com.droidc.ui.git.GitViewModel
import com.droidc.ui.nav.DcRoutes
import com.droidc.ui.nav.DcTab
import com.droidc.ui.onboarding.OnboardingScreen
import com.droidc.ui.preview.PreviewScreen
import com.droidc.ui.preview.PreviewViewModel
import com.droidc.ui.projects.ProjectsScreen
import com.droidc.ui.settings.SettingsScreen
import com.droidc.ui.terminal.TerminalScreen
import com.droidc.ui.terminal.TerminalViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

/**
 * App shell: bottom nav (Chat · Terminal · Preview · Menu) + menu drawer that
 * holds chat history and the Projects / Files / Editor / Git / Settings
 * two-line rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DroidCodeApp(appVm: AppViewModel) {
    val dc = LocalDcColors.current
    val appContext = LocalContext.current.applicationContext
    val onboarded by appVm.onboarded.collectAsState()
    val sessions by appVm.sessionList.collectAsState()
    // Explicit factory: ChatViewModel takes a backend flow + a session-persist
    // hook, so it has no no-arg constructor for the default ViewModelProvider path.
    val chatVm: ChatViewModel = viewModel {
        ChatViewModel(onSessionComplete = { appVm.addSession(it) })
    }
    val editorVm: EditorViewModel = viewModel {
        EditorViewModel(ProjectStore(appContext))
    }
    val terminalVm: TerminalViewModel = viewModel {
        TerminalViewModel(
            workspace = File(appContext.filesDir, "workspace"),
            usrBin = File(appContext.filesDir, "usr/bin"),
        )
    }
    val filesVm: FileTreeViewModel = viewModel {
        FileTreeViewModel(ProjectStore(appContext))
    }
    val previewVm: PreviewViewModel = viewModel {
        PreviewViewModel(ProjectStore(appContext))
    }
    val gitVm: GitViewModel = viewModel {
        GitViewModel(ProjectStore(appContext))
    }
    val activeProject by appVm.project.collectAsState()
    val projectList by appVm.projectList.collectAsState()
    // Re-run once seeding has landed the workspace dirs (keyed on the list too).
    LaunchedEffect(activeProject, projectList) {
        editorVm.openDefault(activeProject)
        filesVm.setProject(activeProject)
        gitVm.load(activeProject)
    }
    val nav = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DcDrawer(currentRoute, nav, drawerState, scope, chatVm)
        },
    ) {
        Scaffold(
            containerColor = dc.bg,
            bottomBar = {
                if (currentRoute != DcRoutes.ONBOARDING) {
                    DcBottomNav(currentRoute) { tab ->
                        if (tab == DcTab.MENU) {
                            scope.launch { drawerState.open() }
                        } else {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                }
            },
        ) { pad ->
            NavHost(
                navController = nav,
                startDestination = if (onboarded) DcRoutes.CHAT else DcRoutes.ONBOARDING,
                modifier = Modifier.padding(pad).fillMaxSize(),
            ) {
                composable(DcRoutes.ONBOARDING) {
                    OnboardingScreen(
                        vm = appVm,
                        onDone = {
                            nav.navigate(DcRoutes.CHAT) {
                                popUpTo(DcRoutes.ONBOARDING) { inclusive = true }
                            }
                        },
                    )
                }
                composable(DcRoutes.CHAT) {
                    val project by appVm.project.collectAsState()
                    ChatScreen(
                        vm = chatVm,
                        project = project,
                        branch = "main",
                        onOpenTerminal = {
                            nav.navigate(DcRoutes.TERMINAL) { launchSingleTop = true }
                        },
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                    )
                }
                composable(DcRoutes.TERMINAL) { TerminalScreen(vm = terminalVm) }
                composable(DcRoutes.PREVIEW) { PreviewScreen(vm = previewVm, project = activeProject) }
                composable(DcRoutes.PROJECTS) {
                    ProjectsScreen(appVm, onOpenEditor = {
                        nav.navigate(DcRoutes.EDITOR) { launchSingleTop = true }
                    })
                }
                composable(DcRoutes.EDITOR) {
                    EditorScreen(vm = editorVm, project = activeProject)
                }
                composable(DcRoutes.FILES) {
                    FilesScreen(vm = filesVm, onOpenFile = { path ->
                        editorVm.openFile(activeProject, path)
                        nav.navigate(DcRoutes.EDITOR) { launchSingleTop = true }
                    })
                }
                composable(DcRoutes.GIT) {
                    GitScreen(vm = gitVm, project = activeProject)
                }
                composable(DcRoutes.SETTINGS) { SettingsScreen(appVm) }
            }
        }
    }
}

@Composable
private fun DcBottomNav(currentRoute: String?, onSelect: (DcTab) -> Unit) {
    val dc = LocalDcColors.current
    Column(Modifier.fillMaxWidth().background(dc.bg).navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            DcTab.entries.forEach { tab ->
                val selected = tab.route == currentRoute
                Column(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(tab) }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .width(64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        Modifier
                            .clip(PillShape)
                            .background(if (selected) dc.bluewash else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                    ) {
                        Icon(tab.icon, tab.label, Modifier.size(17.dp), tint = if (selected) dc.accent else dc.sub)
                    }
                    Text(
                        tab.label,
                        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = if (selected) dc.ink else dc.sub,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DcDrawer(
    currentRoute: String?,
    nav: NavHostController,
    drawerState: DrawerState,
    scope: CoroutineScope,
    chatVm: ChatViewModel,
) {
    val dc = LocalDcColors.current
    ModalDrawerSheet(
        drawerContainerColor = dc.surface,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 14.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DcBrandMark()
                Column {
                    Text("DroidCode", style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.35).sp), color = dc.ink)
                    Text("task-api · main", style = TextStyle(fontSize = 11.sp), color = dc.sub)
                }
            }
            Spacer(Modifier.height(14.dp))
            DcButton(
                "New chat",
                {
                    chatVm.newChat()
                    nav.navigate(DcRoutes.CHAT) { launchSingleTop = true }
                    scope.launch { drawerState.close() }
                },
                Modifier.padding(horizontal = 16.dp),
                kind = DcButtonKind.PRIMARY,
                leading = DcIcons.Plus,
            )
            DcSectionLabel("Chat history", Modifier.padding(horizontal = 16.dp))
            sessions.forEach { s ->
                DrawerHistoryRow(
                    s.title,
                    "${s.date} · ${s.cost}",
                    DcRoutes.CHAT,
                    nav,
                    drawerState,
                    scope,
                )
            }
            DcSectionLabel("Workspace", Modifier.padding(horizontal = 16.dp))
            DrawerItem(DcIcons.Folder, "Projects", "Local projects · task-api", DcRoutes.PROJECTS, currentRoute, nav, drawerState, scope)
            DrawerItem(DcIcons.File, "Files", "Workspace tree", DcRoutes.FILES, currentRoute, nav, drawerState, scope)
            DrawerItem(DcIcons.Code, "Editor", MockContent.editorFile, DcRoutes.EDITOR, currentRoute, nav, drawerState, scope)
            DrawerItem(DcIcons.Branch, "Git panel", "Status · log · branches", DcRoutes.GIT, currentRoute, nav, drawerState, scope)
            DrawerItem(DcIcons.Settings, "Settings", "Appearance · Models · Security", DcRoutes.SETTINGS, currentRoute, nav, drawerState, scope)
            DcSectionLabel("Coming soon", Modifier.padding(horizontal = 16.dp))
            DrawerSoonItem(DcIcons.Cloud, "Remote builds", "GitHub Actions APKs — Phase 9")
            DrawerSoonItem(DcIcons.Grid, "Tools & MCP", "Native tools and servers — Phase 9")
        }
    }
}

@Composable
private fun DrawerHistoryRow(
    title: String,
    meta: String,
    route: String,
    nav: NavHostController,
    drawerState: DrawerState,
    scope: CoroutineScope,
) {
    val dc = LocalDcColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                nav.navigate(route) { launchSingleTop = true }
                scope.launch { drawerState.close() }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DcTile(DcIcons.Clock, tint = dc.sub)
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = dc.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(meta, style = TextStyle(fontSize = 11.sp), color = dc.sub)
        }
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    route: String,
    currentRoute: String?,
    nav: NavHostController,
    drawerState: DrawerState,
    scope: CoroutineScope,
) {
    val dc = LocalDcColors.current
    val selected = currentRoute == route
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) dc.hover else Color.Transparent)
            .clickable {
                nav.navigate(route) { launchSingleTop = true }
                scope.launch { drawerState.close() }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DcTile(icon, tint = if (selected) dc.accent else dc.sub)
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = dc.ink)
            Text(subtitle, style = TextStyle(fontSize = 11.sp), color = dc.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) DcBadge("Here", tone = DcTone.RUN)
    }
}

@Composable
private fun DrawerSoonItem(icon: ImageVector, title: String, subtitle: String) {
    val dc = LocalDcColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(DcDimens.tile)
                .clip(RoundedCornerShape(11.dp))
                .background(Color.Transparent)
                .border(1.dp, dc.line, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(17.dp), tint = dc.dim)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = dc.dim)
            Text(subtitle, style = TextStyle(fontSize = 11.sp), color = dc.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
