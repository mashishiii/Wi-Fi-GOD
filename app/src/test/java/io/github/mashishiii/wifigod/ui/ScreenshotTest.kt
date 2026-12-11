package io.github.mashishiii.wifigod.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import io.github.mashishiii.wifigod.data.Band
import io.github.mashishiii.wifigod.data.WifiUiState
import io.github.mashishiii.wifigod.ui.nearby.NearbyOptions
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

    private fun shot(name: String, tab: Tab, state: WifiUiState = SampleData.state, opts: NearbyOptions = NearbyOptions()) {
        assumeTrue("shotsDir 未指定", dir != null)
        rule.setContent { WifiGodTheme { AppContent(state, tab, {}, opts) } }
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
}
