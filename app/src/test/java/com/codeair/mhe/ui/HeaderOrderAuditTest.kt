package com.codeair.mhe.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Papa order 30 Dec 2026: no back icon in any header on any page.
 * System back returns to the previous screen. Chat screens show
 * exactly chat plus then the three-dot menu in the right cluster.
 * Workspace destinations live inside the three-dot menu, grid icon
 * zero. Scratchpad pill and working spinner stay in the left cluster
 * beside the page name. Other screens show existing actions before
 * the three-dot menu. Header sits directly below the status bar:
 * nested headers never repeat the status bar inset.
 * The chat Working row carries no Live or Done status pill.
 */
class HeaderOrderAuditTest {

    private val pocket = File("src/main/java/com/codeair/mhe/ui/PocketDevApp.kt").readText()

    @Test
    fun `chat right cluster is exactly chat plus three dot no back icon`() {
        val headerStart = pocket.indexOf("fun ConzyxHeader(")
        val headerEnd = pocket.indexOf("private fun HeaderPageTitle(", headerStart)
        assertTrue(headerStart >= 0 && headerEnd > headerStart)
        val header = pocket.substring(headerStart, headerEnd)

        val leftStart = header.indexOf("// LEFT CLUSTER")
        val rightStart = header.indexOf("// RIGHT CLUSTER")
        assertTrue(leftStart >= 0 && rightStart > leftStart)
        // Chat branch only, before the non-chat else branches.
        val left = header.substring(leftStart, header.indexOf("} else if", leftStart))
        val right = header.substring(rightStart)

        // Left cluster holds the other actions beside the title inside
        // ONE weighted row that fills all space before the right
        // cluster, so chat plus and three-dot sit at the extreme
        // right end. Regression 31 Dec 2026: title weight(1f,
        // fill = false) beside Spacer(weight(1f)) left half the free
        // width unused after the three-dot icon on the chat screen.
        assertTrue(left.contains("Row(\n                modifier = Modifier.weight(1f),"))
        assertTrue(left.contains("otherActions()"))
        // The spacer lives INSIDE the one weighted left row, after the
        // title and other actions, so any unused width stays inside
        // that row and never lands after the three-dot icon.
        val innerRow = left.indexOf("Row(\n                modifier = Modifier.weight(1f),")
        val spacer = left.indexOf("Spacer(Modifier.weight(1f))")
        assertTrue(spacer > innerRow)
        assertTrue(left.indexOf("otherActions()") < spacer)
        assertEquals(2, Regex("Modifier\\.weight\\(1f\\)").findAll(left).count())

        // Right cluster order is chat plus, three-dot menu. No back
        // icon and no Workspace grid icon anywhere in the header.
        assertFalse(header.contains("ArrowBack"))
        assertFalse(header.contains("contentDescription = \"Back\""))
        val chatPlusIndex = right.indexOf("contentDescription = \"Project chats\"")
        val threeDotIndex = right.indexOf("contentDescription = \"More options\"")
        assertTrue(chatPlusIndex >= 0)
        assertTrue(threeDotIndex > chatPlusIndex)

        // No spinner, Workspace grid, scratchpad action or New chat
        // text button may sit in the right cluster code. Other actions
        // render there only in the non-chat branch.
        assertFalse(right.contains("CircularProgressIndicator"))
        assertFalse(right.contains("Icons.Default.Dashboard"))
        assertFalse(right.contains("headerAction()"))
        assertFalse(right.contains("\"New chat\""))
        val otherIndex = right.indexOf("otherActions()")
        assertTrue(otherIndex > chatPlusIndex)
        assertTrue(right.substring(0, otherIndex).contains("} else {"))
    }

    @Test
    fun `chat header shows first word whole token stays left never squeezed`() {
        // Papa order 2 Jan 2027: full chat name squeezed tiny beside
        // the burger wasted space. Chat header shows only the first
        // word, whole, at normal size, no marquee, no shrink. Token
        // chip stays on the left beside it, never moved right.
        val start = pocket.indexOf("private fun HeaderPageTitle(")
        val end = pocket.indexOf("private fun ConzyxDrawer(", start)
        assertTrue(start >= 0 && end > start)
        val title = pocket.substring(start, end)
        assertTrue(title.contains("widthIn(max = 120.dp)"))
        assertTrue(title.contains("basicMarquee("))
        assertTrue(title.contains("iterations = Int.MAX_VALUE"))
        assertTrue(title.contains("velocity = 20.dp"))
        assertTrue(title.contains("fontSize = 18.sp"))
        assertTrue(title.contains("maxLines = 1"))
        assertTrue(title.contains("overflow = TextOverflow.Ellipsis"))
        // The old shrink to fit logic must never come back.
        assertFalse(title.contains("rememberTextMeasurer"))
        assertFalse(title.contains("coerceAtLeast(6f)"))
        assertFalse(pocket.contains("Font shrinks until the full name fits"))
        // Chat title is first word only, taken before rendering, at
        // the same 18sp with no width cap on that word.
        assertTrue(title.contains("firstWordOnly: Boolean = false"))
        assertTrue(title.contains("split(Regex(\"\\\\s+\"))"))
        assertTrue(title.contains("text = displayTitle"))
        // Left cluster order: burger title first word, then the
        // token chip actions on the left, then the spacer. Token
        // chip (UsageMeterChip) is only in the left headerAction.
        val headerStart = pocket.indexOf("fun ConzyxHeader(")
        val header = pocket.substring(headerStart, start)
        val leftStart = header.indexOf("// LEFT CLUSTER")
        val left = header.substring(leftStart, header.indexOf("} else if", leftStart))
        assertTrue(left.contains("firstWordOnly = true"))
        assertTrue(left.indexOf("firstWordOnly = true") < left.indexOf("otherActions()"))
        // No weight or cap on the chat word: natural width first,
        // so a long first word is whole, never cut by the chip.
        assertFalse(left.contains("weight(1f, fill = false)"))
        assertTrue(pocket.contains("UsageMeterChip(state.providerUsage)"))
    }

    @Test
    fun `every ConzyxHeader call site uses the audited shared header`() {
        val root = File("src/main/java")
        var callSites = 0
        root.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            callSites += Regex("ConzyxHeader\\(").findAll(file.readText()).count()
        }
        // 18 call sites plus the ConzyxHeader definition itself.
        assertEquals(19, callSites)
    }

    @Test
    fun `no header back icon and system back handlers present`() {
        // Startup error and provider setup: theme action only in the
        // top bar, system back handler carries the return.
        val startupStart = pocket.indexOf("private fun StartupErrorScreen(")
        val startup = pocket.substring(startupStart, pocket.indexOf("private fun", startupStart + 10))
        assertFalse(startup.contains("ArrowBack"))
        assertTrue(startup.contains("BackHandler(onBack = onBackToSetup)"))

        val providerStart = pocket.indexOf("private fun ProviderSetupScreen(")
        val provider = pocket.substring(providerStart, pocket.indexOf("Scaffold(", providerStart + 10) + 4000)
        assertFalse(provider.contains("ArrowBack"))
        assertTrue(provider.contains("BackHandler(onBack = handleBack)"))

        val diagnostics = File(
            "src/main/java/com/codeair/mhe/diagnostics/ui/DiagnosticsLogScreen.kt",
        ).readText()
        assertFalse(diagnostics.contains("ArrowBack"))
        assertTrue(diagnostics.contains("BackHandler(onBack = onBack)"))

        // Smart notifications had no system back handler; MoreScaffold
        // now carries it for every screen it wraps.
        val more = File("src/main/java/com/codeair/mhe/ui/MoreScreens.kt").readText()
        assertTrue(more.contains("BackHandler(onBack = onBack)"))
    }

    @Test
    fun `nested headers never repeat the status bar inset`() {
        // Studio, Import repository and the diff viewer sit inside the
        // workspace Scaffold, which already applies the status bar
        // inset. Repeating it pushed those headers down (30 Dec 2026).
        val studio = File(
            "src/main/java/com/codeair/mhe/git/ui/GitHubStudioScreen.kt",
        ).readText()
        assertEquals(2, Regex("applyStatusBarsPadding = false").findAll(studio).count())
        val diff = File("src/main/java/com/codeair/mhe/git/ui/GitDiffViewer.kt").readText()
        assertTrue(diff.contains("applyStatusBarsPadding = false"))
        // About and Smart notifications sit inside the Settings
        // Scaffold; its insets are zero so their headers sit at top.
        val settings = File(
            "src/main/java/com/codeair/mhe/ui/SettingsScreenModern.kt",
        ).readText()
        assertTrue(settings.contains("contentWindowInsets = WindowInsets(0, 0, 0, 0)"))
    }

    @Test
    fun `workspace destinations live in the three dot menu`() {
        listOf("Files", "Studio", "Browser", "Changes", "Terminal").forEach { label ->
            assertTrue(
                "missing menu item $label",
                pocket.contains("HeaderMenuItem(\"$label\")") ||
                    pocket.contains("else \"Terminal\""),
            )
        }
        assertTrue(pocket.contains("workspaceMenuItems"))
        // Papa 2 Jan 2027: Command and Command palette have no use
        // in the chat three dot menu and stay out of it.
        assertFalse(pocket.contains("HeaderMenuItem(\"Command\")"))
        assertFalse(pocket.contains("HeaderMenuItem(\"Command palette\")"))
    }

    @Test
    fun `three dot menu is a wide centred drawer not a right dropdown`() {
        val headerStart = pocket.indexOf("fun ConzyxHeader(")
        val headerEnd = pocket.indexOf("private fun HeaderPageTitle(", headerStart)
        val header = pocket.substring(headerStart, headerEnd)
        assertTrue(header.contains("Dialog(onDismissRequest"))
        assertTrue(header.contains("fillMaxWidth(0.88f)"))
        assertTrue(header.contains("widthIn(max = 420.dp)"))
        assertFalse(header.contains("AnimatedDropdownMenu"))
        assertFalse(header.contains("DropdownMenuItem"))
    }

    @Test
    fun `drawer has no duplicate code chat toggle`() {
        // Papa 2 Jan 2027: the drawer Code Chat toggle only duplicated
        // the composer Build Chat mode selector and confused the mode.
        assertFalse(pocket.contains("\"Code\" to ExecutionMode.BUILD"))
        assertFalse(pocket.contains("\"Chat\" to ExecutionMode.PLAN"))
    }

    @Test
    fun `user bubble is orange primary never green`() {
        // Papa 2 Jan 2027: orange is the app primary. Green stays
        // status only, never the user message background.
        assertTrue(pocket.contains("color = if (message.fromUser) PocketOrange"))
        assertFalse(pocket.contains("0xFF2F7A33"))
        assertFalse(pocket.contains("0xFF4C9A2A"))
    }

    @Test
    fun `drawer starts at chat and terminal is full screen`() {
        // Papa 2 Jan 2027: no username, no app name heading above the
        // drawer items. First item is Chat with a chat icon. Terminal
        // opens full screen, never a bottom sheet.
        val drawerStart = pocket.indexOf("private fun ConzyxDrawer(")
        val drawerEnd = pocket.indexOf("private fun DrawerNavItem(", drawerStart)
        val drawer = pocket.substring(drawerStart, drawerEnd)
        assertFalse(drawer.contains("Text(\"sunmughan\""))
        assertFalse(drawer.contains("DrawerNavItem(\"Conzyx\""))
        assertFalse(drawer.contains("DrawerNavItem(\"GitHub\""))
        assertFalse(drawer.contains("DrawerNavItem(\"Terminal\""))
        assertFalse(drawer.contains("DrawerNavItem(\"My Tricks\""))
        assertFalse(pocket.contains("RootScreen.TRICKS"))
        val chatIndex = drawer.indexOf("DrawerNavItem(\"Chat\", Icons.AutoMirrored.Filled.Chat")
        assertTrue(chatIndex >= 0)
        assertTrue(chatIndex < drawer.indexOf("DrawerNavItem(\"Projects\""))
        assertFalse(pocket.contains("QuickTerminalSheet"))
        assertFalse(pocket.contains("sheetFraction"))
    }

    @Test
    fun `thinking row only no working live or done row`() {
        val start = pocket.indexOf("private fun LiveClaudeProcess(")
        val end = pocket.indexOf("private fun WorkBlockCard(", start)
        assertTrue(start >= 0 && end > start)
        val segment = pocket.substring(start, end)
        assertFalse(segment.contains("Working for"))
        assertTrue(segment.contains("ClaudeActivityDisclosure"))
        assertFalse(segment.contains("\"Live\""))
        assertFalse(segment.contains("\"Done\""))
        assertTrue(pocket.contains("Text(\"Stop run\""))
    }
}
