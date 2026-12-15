package io.github.mashishiii.wifigod.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.mashishiii.wifigod.data.WifiUiState
import io.github.mashishiii.wifigod.ui.gauge.TAG_CONNECTION
import io.github.mashishiii.wifigod.ui.gauge.TAG_LATENCY
import io.github.mashishiii.wifigod.ui.gauge.TAG_METER
import io.github.mashishiii.wifigod.ui.graph.TAG_GRAPH_LATENCY
import io.github.mashishiii.wifigod.ui.graph.TAG_GRAPH_LINK
import io.github.mashishiii.wifigod.ui.graph.TAG_GRAPH_RSSI
import io.github.mashishiii.wifigod.ui.nearby.TAG_AP_LIST
import io.github.mashishiii.wifigod.ui.nearby.TAG_CHANNEL_GRAPH
import io.github.mashishiii.wifigod.ui.nearby.TAG_SCAN
import io.github.mashishiii.wifigod.ui.rtt.TAG_RTT_RESULT
import io.github.mashishiii.wifigod.ui.rtt.TAG_RTT_TARGETS
import io.github.mashishiii.wifigod.ui.theme.WifiGodTheme
import io.github.mashishiii.wifigod.ui.speed.SpeedActions
import io.github.mashishiii.wifigod.ui.speed.SpeedUiState
import io.github.mashishiii.wifigod.ui.speed.TAG_SPEED_CHART
import io.github.mashishiii.wifigod.ui.speed.TAG_SPEED_COMPARE
import io.github.mashishiii.wifigod.ui.speed.TAG_SPEED_GAUGE
import io.github.mashishiii.wifigod.ui.speed.TAG_SPEED_GUIDE
import io.github.mashishiii.wifigod.ui.speed.TAG_SPEED_HISTORY
import io.github.mashishiii.wifigod.ui.speed.TAG_SPEED_RESULT
import io.github.mashishiii.wifigod.ui.speed.TAG_SPEED_SETTINGS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** どのタブでも、スクロールすれば各パネルの下端がボトムナビより上に出る（重ならない）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LayoutInsetsTest {
    @get:Rule val rule = createComposeRule()

    private val tags = mapOf(
        Tab.GAUGE to listOf(TAG_METER, TAG_LATENCY, TAG_CONNECTION),
        Tab.GRAPH to listOf(TAG_GRAPH_RSSI, TAG_GRAPH_LINK, TAG_GRAPH_LATENCY),
        Tab.NEARBY to listOf(TAG_SCAN, TAG_CHANNEL_GRAPH, TAG_AP_LIST),
        Tab.RTT to listOf(TAG_RTT_RESULT, TAG_RTT_TARGETS),
        Tab.SPEED to listOf(TAG_SPEED_SETTINGS, TAG_SPEED_GAUGE, TAG_SPEED_CHART, TAG_SPEED_RESULT),
    )

    private fun check(state: WifiUiState = SampleData.state) {
        var tab by mutableStateOf(Tab.GAUGE)
        rule.setContent { WifiGodTheme { AppContent(state, tab, { tab = it }) } }
        for ((t, list) in tags) {
            rule.onNodeWithTag("nav-${t.name}").performClick()
            rule.waitForIdle()
            assertEquals(t, tab)
            val navTop = rule.onNodeWithTag("nav-${t.name}").fetchSemanticsNode().positionInRoot.y
            for (tag in list) {
                // 長いパネル（AP 一覧など）は下端が見えるまでスクロールしてから比べる
                rule.onNodeWithTag(tag).performScrollTo()
                rule.waitForIdle()
                val n = rule.onNodeWithTag(tag).fetchSemanticsNode()
                val visibleBottom = n.boundsInRoot.bottom
                assertTrue("${t}/${tag} の見えている下端 ${visibleBottom} がボタン ${navTop} より上", visibleBottom <= navTop + 0.5f)
                assertTrue("${t}/${tag} が見えている", n.boundsInRoot.height > 0f)
            }
        }
    }

    /** Pixel Fold 折りたたみ時（外画面・縦）。 */
    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun foldedPortrait() = check()

    /** 低い画面。 */
    @Test @Config(qualifiers = "w411dp-h520dp-xxhdpi")
    fun shortPortrait() = check()

    /** Pixel Fold 展開時（内画面・横）。2 段組みになる。 */
    @Test @Config(qualifiers = "w841dp-h650dp-xhdpi")
    fun unfoldedLandscape() = check()

    /** 未接続でも落ちずに --- を出す。 */
    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun disconnectedState() = check(SampleData.disconnected.copy(rtt = SampleData.disconnected.rtt.copy(supported = true)))

    /** RTT 非対応端末の案内。 */
    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun rttUnsupported() {
        rule.setContent { WifiGodTheme { AppContent(SampleData.disconnected, Tab.RTT, {}) } }
        rule.onNodeWithTag(TAG_RTT_RESULT).assertExists()
    }

    /** スピードタブ: 測定中・履歴・ガイドの各画面でもパネルがボトムナビに隠れない。 */
    private fun checkSpeed(speed: SpeedUiState, tags: List<String>) {
        var view by mutableStateOf(speed.view)
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, Tab.SPEED, {}, speed = speed.copy(view = view), speedActions = SpeedActions(onView = { view = it })) } }
        val navTop = rule.onNodeWithTag("nav-SPEED").fetchSemanticsNode().positionInRoot.y
        for (tag in tags) {
            rule.onNodeWithTag(tag).performScrollTo()
            rule.waitForIdle()
            val n = rule.onNodeWithTag(tag).fetchSemanticsNode()
            assertTrue("SPEED/" + tag, n.boundsInRoot.bottom <= navTop + 0.5f && n.boundsInRoot.height > 0f)
        }
    }

    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun speedRunningFolded() = checkSpeed(SpeedSampleData.running, listOf(TAG_SPEED_SETTINGS, TAG_SPEED_GAUGE, TAG_SPEED_CHART, TAG_SPEED_RESULT))

    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun speedHistoryFolded() = checkSpeed(SpeedSampleData.historyState, listOf(TAG_SPEED_HISTORY, TAG_SPEED_COMPARE))

    @Test @Config(qualifiers = "w841dp-h650dp-xhdpi")
    fun speedHistoryUnfolded() = checkSpeed(SpeedSampleData.historyState, listOf(TAG_SPEED_HISTORY, TAG_SPEED_COMPARE))

    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun speedGuideFolded() = checkSpeed(SpeedSampleData.guide, listOf(TAG_SPEED_GUIDE))
}
