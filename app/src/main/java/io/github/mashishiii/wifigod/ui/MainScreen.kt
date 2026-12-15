package io.github.mashishiii.wifigod.ui

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mashishiii.wifigod.data.WifiMonitor
import io.github.mashishiii.wifigod.data.WifiUiState
import io.github.mashishiii.wifigod.ui.gauge.GaugeScreen
import io.github.mashishiii.wifigod.ui.graph.GraphScreen
import io.github.mashishiii.wifigod.ui.nearby.NearbyActions
import io.github.mashishiii.wifigod.ui.nearby.NearbyOptions
import io.github.mashishiii.wifigod.ui.nearby.NearbyScreen
import io.github.mashishiii.wifigod.ui.mobile.MobileActions
import io.github.mashishiii.wifigod.ui.mobile.MobileScreen
import io.github.mashishiii.wifigod.ui.mobile.MobileUiState
import io.github.mashishiii.wifigod.ui.mobile.MobileViewModel
import io.github.mashishiii.wifigod.ui.glossary.GlossaryScreen
import io.github.mashishiii.wifigod.ui.glossary.GlossaryTarget
import io.github.mashishiii.wifigod.ui.theme.LocalHelp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import io.github.mashishiii.wifigod.ui.speed.SpeedActions
import io.github.mashishiii.wifigod.ui.speed.SpeedScreen
import io.github.mashishiii.wifigod.ui.speed.SpeedUiState
import io.github.mashishiii.wifigod.ui.speed.SpeedViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mashishiii.wifigod.ui.rtt.RttActions
import io.github.mashishiii.wifigod.ui.rtt.RttScreen
import io.github.mashishiii.wifigod.ui.theme.ActionButton
import io.github.mashishiii.wifigod.ui.theme.Gc
import io.github.mashishiii.wifigod.ui.theme.Mono

@Composable
fun MainScreen(vm: WifiViewModel) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(vm.hasPermission()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = vm.hasPermission()
        if (granted) vm.start()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        granted = vm.hasPermission()
        if (granted) vm.start()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stop() }
    val state by vm.state.collectAsStateWithLifecycle()
    val speedVm: SpeedViewModel = viewModel()
    val speed by speedVm.state.collectAsStateWithLifecycle()
    val mobileVm: MobileViewModel = viewModel()
    val mobile by mobileVm.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { mobileVm.stop() }
    val phoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        mobileVm.onPermissionResult(denied = !ok)
    }

    if (!granted) {
        PermissionRequest { launcher.launch(WifiMonitor.requiredPermissions()) }
        return
    }
    var tab by rememberSaveable { mutableStateOf(Tab.GAUGE) }
    var opts by remember { mutableStateOf(NearbyOptions()) }
    // モバイルタブを開いている間だけセル情報を読む
    LaunchedEffect(tab, granted) { if (tab == Tab.MOBILE && granted) mobileVm.start() else mobileVm.stop() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { if (tab == Tab.MOBILE) mobileVm.start() }
    AppContent(
        state, tab, { tab = it }, opts,
        NearbyActions(
            onScan = vm::scan,
            onOptions = { opts = it },
            onRttSelect = { vm.selectRttTarget(it); tab = Tab.RTT },
        ),
        RttActions(
            onSelect = vm::selectRttTarget,
            onOnce = vm::rangeOnce,
            onToggleContinuous = vm::toggleContinuous,
            onInterval = vm::setRttInterval,
        ),
        speed,
        SpeedActions(
            onSettings = speedVm::setSettings,
            onStart = { speedVm.start { vm.state.value.connection } },
            onCancel = speedVm::cancel,
            onView = speedVm::setView,
            onToggleSelect = speedVm::toggleSelect,
            onClearSelection = speedVm::clearSelection,
            onDelete = speedVm::delete,
        ),
        mobile,
        MobileActions(
            onSelectSim = mobileVm::selectSim,
            onRequestPermission = { phoneLauncher.launch(android.Manifest.permission.READ_PHONE_STATE) },
            onOpenSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            },
        ),
    )
}

/** 権限が揃ったあとの本体（スクショ・テストからも呼ぶ）。 */
@Composable
fun AppContent(
    state: WifiUiState,
    tab: Tab,
    onTab: (Tab) -> Unit,
    opts: NearbyOptions = NearbyOptions(),
    nearby: NearbyActions = NearbyActions(),
    rtt: RttActions = RttActions(),
    speed: SpeedUiState = SpeedUiState(),
    speedActions: SpeedActions = SpeedActions(),
    mobile: MobileUiState = MobileUiState(),
    mobileActions: MobileActions = MobileActions(),
    initialGlossaryTarget: GlossaryTarget? = null,
) {
    // ？ をタップしたら用語タブの該当項目へ
    var glossaryTarget by remember { mutableStateOf(initialGlossaryTarget) }
    CompositionLocalProvider(LocalHelp provides { t -> glossaryTarget = GlossaryTarget(t, (glossaryTarget?.nonce ?: 0) + 1); onTab(Tab.GLOSSARY) }) {
        AppBody(state, tab, onTab, opts, nearby, rtt, speed, speedActions, mobile, mobileActions, glossaryTarget)
    }
}

@Composable
private fun AppBody(
    state: WifiUiState,
    tab: Tab,
    onTab: (Tab) -> Unit,
    opts: NearbyOptions,
    nearby: NearbyActions,
    rtt: RttActions,
    speed: SpeedUiState,
    speedActions: SpeedActions,
    mobile: MobileUiState,
    mobileActions: MobileActions,
    glossaryTarget: GlossaryTarget?,
) {
    val c = state.connection
    val status = if (c.connected) c.rssi?.let { "${it} dBm" } else "未接続"
    AppScaffold(tab, onTab, status) { padding ->
        Column(Modifier.fillMaxSize()) {
            if (!state.locationEnabled) {
                Text(
                    "位置情報がオフです。SSID やスキャン結果が取れません。",
                    color = Color.Black, fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().background(Gc.Amber).padding(top = padding.calculateTopPadding()).padding(6.dp),
                )
            }
            val inner = if (!state.locationEnabled) PaddingValues(bottom = padding.calculateBottomPadding()) else padding
            when (tab) {
                Tab.GAUGE -> GaugeScreen(state, inner)
                Tab.GRAPH -> GraphScreen(state.history, inner)
                Tab.NEARBY -> NearbyScreen(state.scan, opts, state.rtt.targetBssid, inner, nearby)
                Tab.RTT -> RttScreen(state.rtt, state.scan.aps, inner, rtt)
                Tab.SPEED -> SpeedScreen(speed, state.connection, inner, speedActions)
                Tab.MOBILE -> MobileScreen(mobile, inner, mobileActions)
                Tab.GLOSSARY -> GlossaryScreen(glossaryTarget, inner)
            }
        }
    }
}

@Composable
private fun PermissionRequest(onRequest: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().background(Gc.Bg).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Wi-Fi GOD", color = Gc.Cyan, fontSize = 32.sp, fontWeight = FontWeight.Black, fontFamily = Mono)
        Text("Wi-Fi を観測するために権限が必要です", color = Gc.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(
            "・位置情報（正確）: Android では SSID・BSSID と周辺 AP のスキャン結果、RTT 測距に位置情報の権限が必要です。\n" +
                "・付近のデバイス: Android 13 以降で Wi-Fi のスキャンと RTT に必要です。\n\n" +
                "データは端末の中だけで処理し、外部へ送るのは遅延測定（ゲートウェイと 1.1.1.1 への応答確認）と、自分で指定した LAN 内 iperf3 サーバーへの速度測定だけです。",
            color = Gc.Dim, fontSize = 13.sp,
        )
        ActionButton("権限を許可する", onRequest)
        ActionButton("アプリの設定を開く", {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        })
        Text("一度拒否した場合は「アプリの設定を開く」から許可してください。", color = Gc.Faint, fontSize = 11.sp)
    }
}
