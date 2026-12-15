package io.github.mashishiii.wifigod.ui

import io.github.mashishiii.wifigod.data.glossary.Term
import io.github.mashishiii.wifigod.ui.glossary.GlossaryTarget
import io.github.mashishiii.wifigod.ui.mobile.MobileUiState
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import io.github.mashishiii.wifigod.data.Band
import io.github.mashishiii.wifigod.data.WifiUiState
import io.github.mashishiii.wifigod.ui.nearby.NearbyOptions
import io.github.mashishiii.wifigod.ui.speed.SpeedUiState
import io.github.mashishiii.wifigod.ui.theme.WifiGodTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * サンプルデータで主要画面の PNG を書き出す。
 * ./gradlew testDebugUnitTest -PshotsDir=/path --tests '*ScreenshotTest*' のときだけ動く。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private val dir = System.getProperty("shotsDir")?.let(::File)

    private fun shot(name: String, tab: Tab, state: WifiUiState = SampleData.state, opts: NearbyOptions = NearbyOptions(), speed: SpeedUiState = SpeedUiState(), mobile: MobileUiState = MobileUiState(), target: GlossaryTarget? = null) {
        assumeTrue("shotsDir 未指定", dir != null)
        rule.setContent { WifiGodTheme { AppContent(state, tab, {}, opts, speed = speed, mobile = mobile, initialGlossaryTarget = target) } }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(2000) // 用語タブの自動スクロールを終わらせる
        rule.waitForIdle()
        dir!!.mkdirs()
        File(dir, "${name}.png").outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun gaugeFolded() = shot("v0.1-gauge-folded", Tab.GAUGE)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun graphFolded() = shot("v0.1-graph-folded", Tab.GRAPH)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun nearbyFolded() = shot("v0.1-nearby-folded", Tab.NEARBY)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun nearby24Folded() =
        shot("v0.1-nearby-2.4ghz-folded", Tab.NEARBY, opts = NearbyOptions(graphBand = Band.GHZ_2_4))
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun rttFolded() = shot("v0.1-rtt-folded", Tab.RTT)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun gaugeDisconnected() = shot("v0.1-gauge-disconnected", Tab.GAUGE, SampleData.disconnected)

    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun gaugeUnfolded() = shot("v0.1-gauge-unfolded", Tab.GAUGE)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun graphUnfolded() = shot("v0.1-graph-unfolded", Tab.GRAPH)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun nearbyUnfolded() =
        shot("v0.1-nearby-6ghz-unfolded", Tab.NEARBY, opts = NearbyOptions(graphBand = Band.GHZ_6))
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun rttUnfolded() = shot("v0.1-rtt-unfolded", Tab.RTT)

    // v0.2 スピード（模擬データ）
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun speedIdle() = shot("v0.2-speed-idle-folded", Tab.SPEED, speed = SpeedSampleData.idle)
    @Test @Config(qualifiers = "w411dp-h1500dp-xxhdpi") fun speedRunning() = shot("v0.2-speed-running-folded-full", Tab.SPEED, speed = SpeedSampleData.running)
    @Test @Config(qualifiers = "w411dp-h1900dp-xxhdpi") fun speedResult() = shot("v0.2-speed-result-folded-full", Tab.SPEED, speed = SpeedSampleData.result)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun speedHistory() = shot("v0.2-speed-history-folded", Tab.SPEED, speed = SpeedSampleData.historyState)
    @Test @Config(qualifiers = "w411dp-h1800dp-xxhdpi") fun speedGuide() = shot("v0.2-speed-guide-folded-full", Tab.SPEED, speed = SpeedSampleData.guide)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun speedRunningScreen() = shot("v0.2-speed-running-folded", Tab.SPEED, speed = SpeedSampleData.running)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun speedRunningUnfolded() = shot("v0.2-speed-running-unfolded", Tab.SPEED, speed = SpeedSampleData.running)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun speedResultUnfolded() = shot("v0.2-speed-result-unfolded", Tab.SPEED, speed = SpeedSampleData.result)
    // v0.3 モバイル・用語・タブバー（模擬データ）
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun mobileNsa() = shot("v0.3-mobile-nsa-folded", Tab.MOBILE, mobile = MobileSampleData.nsa)
    @Test @Config(qualifiers = "w411dp-h2000dp-xxhdpi") fun mobileNsaFull() = shot("v0.3-mobile-nsa-folded-full", Tab.MOBILE, mobile = MobileSampleData.nsa)
    @Test @Config(qualifiers = "w411dp-h2000dp-xxhdpi") fun mobileSim2Full() = shot("v0.3-mobile-sim2-folded-full", Tab.MOBILE, mobile = MobileSampleData.sim2)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun mobileDenied() = shot("v0.3-mobile-permission-folded", Tab.MOBILE, mobile = MobileSampleData.denied)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun mobileUnfolded() = shot("v0.3-mobile-nsa-unfolded", Tab.MOBILE, mobile = MobileSampleData.nsa)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun glossaryTop() = shot("v0.3-glossary-folded", Tab.GLOSSARY)
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun glossaryRsrp() = shot("v0.3-glossary-rsrp-folded", Tab.GLOSSARY, target = GlossaryTarget(Term.RSRP))
    @Test @Config(qualifiers = "w411dp-h1400dp-xxhdpi") fun glossaryPhy() = shot("v0.3-glossary-phy-folded", Tab.GLOSSARY, target = GlossaryTarget(Term.PHY_RATE))
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun glossaryUnfolded() = shot("v0.3-glossary-unfolded", Tab.GLOSSARY, target = GlossaryTarget(Term.RSRQ))
    @Test @Config(qualifiers = "w411dp-h841dp-xxhdpi") fun gaugeHelpFolded() = shot("v0.3-gauge-help-tabbar-folded", Tab.GAUGE)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun gaugeHelpUnfolded() = shot("v0.3-gauge-help-tabbar-unfolded", Tab.GAUGE)
    // v0.3.1 理論速度・au のバンド表示（模擬データ）
    @Test @Config(qualifiers = "w411dp-h1500dp-xxhdpi") fun gaugeTheoreticalFull() = shot("v0.3.1-gauge-theoretical-folded-full", Tab.GAUGE)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun gaugeTheoreticalUnfolded() = shot("v0.3.1-gauge-theoretical-unfolded", Tab.GAUGE)
    @Test @Config(qualifiers = "w411dp-h1500dp-xxhdpi") fun gaugeFallbackFull() = shot("v0.3.1-gauge-theoretical-estimated-folded-full", Tab.GAUGE, state = SampleData.state.copy(connection = SampleData.connection.copy(maxSupportedTxMbps = null, maxSupportedRxMbps = null)))
    @Test @Config(qualifiers = "w411dp-h1500dp-xxhdpi") fun gaugeDisconnectedFull() = shot("v0.3.1-gauge-disconnected-folded-full", Tab.GAUGE, state = SampleData.disconnected)
    @Test @Config(qualifiers = "w411dp-h2000dp-xxhdpi") fun mobileAuFull() = shot("v0.3.1-mobile-au-b3-folded-full", Tab.MOBILE, mobile = MobileSampleData.au)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun mobileAuUnfolded() = shot("v0.3.1-mobile-au-b3-unfolded", Tab.MOBILE, mobile = MobileSampleData.au)
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun speedHistoryUnfolded() = shot("v0.2-speed-history-unfolded", Tab.SPEED, speed = SpeedSampleData.historyState)
}
