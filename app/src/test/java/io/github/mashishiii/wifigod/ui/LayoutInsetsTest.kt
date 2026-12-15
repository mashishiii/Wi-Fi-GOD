package io.github.mashishiii.wifigod.ui

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import io.github.mashishiii.wifigod.ui.gauge.TAG_THEORETICAL
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import io.github.mashishiii.wifigod.data.glossary.Term
import io.github.mashishiii.wifigod.ui.glossary.*
import io.github.mashishiii.wifigod.ui.mobile.*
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
        Tab.MOBILE to listOf(TAG_MOBILE_SIM, TAG_MOBILE_METER, TAG_MOBILE_SERVING, TAG_MOBILE_GRAPH, TAG_MOBILE_NEIGHBORS, TAG_MOBILE_NOTE),
        Tab.GLOSSARY to listOf(TAG_GLOSSARY_INDEX, glossaryTag(Term.RSSI), TAG_PHY, glossaryTag(Term.CA), TAG_CELL_PEAK),
    )

    private fun check(state: WifiUiState = SampleData.state) {
        var tab by mutableStateOf(Tab.GAUGE)
        rule.setContent { WifiGodTheme { AppContent(state, tab, { tab = it }, mobile = MobileSampleData.nsa) } }
        for ((t, list) in tags) {
            // 7 タブは折りたたみ時に横スクロールなので、見える位置まで寄せてから押す
            clickNav(t)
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
        rule.onNodeWithTag(TAG_RTT_RESULT).assertIsDisplayed()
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

    private fun clickNav(t: Tab) {
        val node = rule.onNodeWithTag("nav-" + t.name)
        try { node.performScrollTo() } catch (_: AssertionError) { /* 展開幅ではスクロールしない */ }
        node.performClick()
    }

    private fun rightEdge(tag: String): Float {
        val n = rule.onNodeWithTag(tag).fetchSemanticsNode()
        return n.positionInRoot.x + n.size.width
    }

    /** ？ をタップすると用語タブの該当項目に飛ぶ。 */
    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun helpMarkJumpsToGlossary() {
        var tab by mutableStateOf(Tab.GAUGE)
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, tab, { tab = it }) } }
        rule.onNodeWithTag("help-RSSI").performClick()
        rule.waitForIdle()
        assertEquals(Tab.GLOSSARY, tab)
        rule.onNodeWithTag(glossaryTag(Term.RSSI)).assertIsDisplayed()
        rule.onNodeWithTag("nav-GLOSSARY").assertIsSelected()
    }

    /** モバイルタブの ？（SINR）から、下の方にある SINR の項目まで自動でスクロールする。 */
    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun helpMarkScrollsToCellularEntry() {
        var tab by mutableStateOf(Tab.MOBILE)
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, tab, { tab = it }, mobile = MobileSampleData.nsa) } }
        rule.onAllNodesWithTag("help-SINR")[0].performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        assertEquals(Tab.GLOSSARY, tab)
        rule.onNodeWithTag(glossaryTag(Term.SINR)).assertIsDisplayed()
    }

    /** 折りたたみ幅では 7 タブが入らないので横スクロール。選んだタブは見える位置に来る。 */
    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun tabBarScrollsOnNarrowScreen() {
        var tab by mutableStateOf(Tab.GAUGE)
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, tab, { tab = it }) } }
        val bar = rule.onNodeWithTag(TAG_TAB_BAR).fetchSemanticsNode().boundsInRoot
        assertTrue("最初は 用語 タブが画面外にはみ出している", rightEdge("nav-GLOSSARY") > bar.right + 1f)
        tab = Tab.GLOSSARY
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        val left = rule.onNodeWithTag("nav-GLOSSARY").fetchSemanticsNode().positionInRoot.x
        assertTrue("選ぶと見える位置までスクロールする", rightEdge("nav-GLOSSARY") <= bar.right + 1f && left >= bar.left - 1f)
    }

    /** 展開幅では 7 タブが均等に並び、スクロールしない。 */
    @Test @Config(qualifiers = "w841dp-h650dp-xhdpi")
    fun tabBarFitsOnWideScreen() {
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, Tab.GAUGE, {}) } }
        val bar = rule.onNodeWithTag(TAG_TAB_BAR).fetchSemanticsNode().boundsInRoot
        Tab.entries.forEach { t ->
            val left = rule.onNodeWithTag("nav-" + t.name).fetchSemanticsNode().positionInRoot.x
            assertTrue(t.name, left >= bar.left - 1f && rightEdge("nav-" + t.name) <= bar.right + 1f)
        }
    }

    /** 電話の権限が無い・拒否されたときも、案内と各パネルが隠れない。 */
    @Test @Config(qualifiers = "w411dp-h700dp-xxhdpi")
    fun mobilePermissionDenied() {
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, Tab.MOBILE, {}, mobile = MobileSampleData.denied) } }
        val navTop = rule.onNodeWithTag("nav-MOBILE").fetchSemanticsNode().positionInRoot.y
        for (tag in listOf(TAG_MOBILE_PERMISSION, TAG_MOBILE_SERVING, TAG_MOBILE_NOTE)) {
            rule.onNodeWithTag(tag).performScrollTo()
            rule.waitForIdle()
            assertTrue(tag, rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.bottom <= navTop + 0.5f)
        }
        rule.onNodeWithText("アプリの設定を開く").performScrollTo().assertIsDisplayed()
    }

    /** モバイル（展開時 2 段組み）。 */
    @Test @Config(qualifiers = "w841dp-h650dp-xhdpi")
    fun mobileUnfolded() {
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, Tab.MOBILE, {}, mobile = MobileSampleData.sim2) } }
        val meter = rule.onNodeWithTag(TAG_MOBILE_METER).fetchSemanticsNode().boundsInRoot
        val graph = rule.onNodeWithTag(TAG_MOBILE_GRAPH).fetchSemanticsNode().boundsInRoot
        assertTrue("メーターとグラフが左右に並ぶ", graph.left >= meter.right)
    }

    /** v0.3.1: ゲージの接続情報に「理論速度」行があり、？ から用語の理論速度へ飛ぶ。 */
    @Test @Config(qualifiers = "w411dp-h900dp-xxhdpi")
    fun gaugeTheoreticalRow() {
        var tab by mutableStateOf(Tab.GAUGE)
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, tab, { tab = it }) } }
        rule.onNodeWithTag(TAG_THEORETICAL).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("理論最大 2,402 Mbps").assertIsDisplayed()
        rule.onNodeWithText("実効目安 約1,441〜1,681 Mbps").assertIsDisplayed()
    }

    /** v0.3.1: 未接続なら理論速度は ---。 */
    @Test @Config(qualifiers = "w411dp-h900dp-xxhdpi")
    fun gaugeTheoreticalDisconnected() {
        rule.setContent { WifiGodTheme { AppContent(SampleData.disconnected, Tab.GAUGE, {}) } }
        rule.onNodeWithTag(TAG_THEORETICAL).performScrollTo().assertIsDisplayed()
        rule.onNode(hasAnyAncestor(hasTestTag(TAG_THEORETICAL)) and hasText("---")).assertIsDisplayed()
        rule.onAllNodesWithText("理論最大", substring = true).assertCountEquals(0)
    }

    /** v0.3.1: 端末が最大リンク速度を返さないときは表（2 ストリーム想定）で出す。 */
    @Test @Config(qualifiers = "w411dp-h900dp-xxhdpi")
    fun gaugeTheoreticalEstimated() {
        val c = SampleData.connection.copy(maxSupportedTxMbps = null, maxSupportedRxMbps = null)
        rule.setContent { WifiGodTheme { AppContent(SampleData.state.copy(connection = c), Tab.GAUGE, {}) } }
        rule.onNodeWithTag(TAG_THEORETICAL).performScrollTo()
        rule.onNodeWithText("理論最大 2,402 Mbps").assertIsDisplayed()
        rule.onNodeWithText("（2ストリーム想定）", substring = true).assertIsDisplayed()
    }

    /** v0.3.1: 理論速度の ？ は用語の「理論速度」へ飛ぶ。 */
    @Test @Config(qualifiers = "w411dp-h900dp-xxhdpi")
    fun theoreticalHelpJumpsToPhyRate() {
        var tab by mutableStateOf(Tab.GAUGE)
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, tab, { tab = it }) } }
        rule.onNode(hasAnyAncestor(hasTestTag(TAG_THEORETICAL)) and hasTestTag("help-PHY_RATE")).performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        rule.mainClock.advanceTimeBy(2000)
        rule.waitForIdle()
        assertEquals(Tab.GLOSSARY, tab)
        rule.onNodeWithTag(glossaryTag(Term.PHY_RATE)).assertIsDisplayed()
    }

    /** v0.3.1: au の在圏 B3 は「au B3」。帯域幅が分かるので「理論ピーク目安」も出る。 */
    @Test @Config(qualifiers = "w411dp-h2000dp-xxhdpi")
    fun mobileAuServingLabelAndPeak() {
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, Tab.MOBILE, {}, mobile = MobileSampleData.au) } }
        rule.onAllNodesWithText("au B3").assertCountEquals(2)
        rule.onAllNodesWithText("B3").assertCountEquals(0)
        rule.onAllNodesWithText("au B18").assertCountEquals(2)
        rule.onNodeWithText("理論ピーク目安").assertIsDisplayed()
        rule.onNodeWithText("約 150〜392 Mbps（目安）").assertIsDisplayed()
    }

    /** v0.3.1: 帯域幅が分からなければ「理論ピーク目安」は出さない。 */
    @Test @Config(qualifiers = "w411dp-h2000dp-xxhdpi")
    fun mobilePeakHiddenWhenBandwidthUnknown() {
        val snap = MobileSampleData.au.snapshot.let { it.copy(serving = it.serving!!.copy(bandwidthKhz = null)) }
        rule.setContent { WifiGodTheme { AppContent(SampleData.state, Tab.MOBILE, {}, mobile = MobileSampleData.au.copy(snapshot = snap)) } }
        rule.onAllNodesWithText("理論ピーク目安").assertCountEquals(0)
    }
}
