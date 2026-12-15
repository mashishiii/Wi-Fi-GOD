package io.github.mashishiii.wifigod.ui.speed

import io.github.mashishiii.wifigod.data.speed.DirResult
import io.github.mashishiii.wifigod.data.speed.Direction
import io.github.mashishiii.wifigod.data.speed.ErrorKind
import io.github.mashishiii.wifigod.data.speed.RadioSnapshot
import io.github.mashishiii.wifigod.data.speed.SpeedRecord
import io.github.mashishiii.wifigod.data.speed.SpeedSettings

enum class SpeedView(val label: String) { MEASURE("測定"), HISTORY("履歴"), GUIDE("サーバーの立て方") }

/** サーバーに届かなかったときの情報（ガイド画面の見出しに出す）。 */
data class GuideReason(val kind: ErrorKind, val detail: String, val target: String)

data class SpeedUiState(
    val settings: SpeedSettings = SpeedSettings(),
    val view: SpeedView = SpeedView.MEASURE,
    val running: Boolean = false,
    /** 今測っている向き。 */
    val current: Direction? = null,
    val elapsedSec: Double = 0.0,
    val liveMbps: Double? = null,
    /** 向きごとの 1 秒ごとの Mbps。 */
    val live: Map<Direction, List<Double>> = emptyMap(),
    /** 今回の測定で終わった向きの結果。 */
    val results: List<DirResult> = emptyList(),
    val radio: RadioSnapshot? = null,
    /** 最後に保存した測定。 */
    val last: SpeedRecord? = null,
    val message: String? = null,
    val error: String? = null,
    val guide: GuideReason? = null,
    val history: List<SpeedRecord> = emptyList(),
    val selected: Set<Long> = emptySet(),
    val binaryAvailable: Boolean = true,
)

class SpeedActions(
    val onSettings: (SpeedSettings) -> Unit = {},
    val onStart: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onView: (SpeedView) -> Unit = {},
    val onToggleSelect: (Long) -> Unit = {},
    val onClearSelection: () -> Unit = {},
    val onDelete: (Long) -> Unit = {},
)
