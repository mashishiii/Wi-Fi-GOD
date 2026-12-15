package io.github.mashishiii.wifigod.data.speed

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** iperf3 の JSON 出力を読んだ結果。 */
sealed interface IperfEvent {
    data class Start(val numStreams: Int?, val reverse: Boolean?, val durationSec: Int?, val version: String?) : IperfEvent

    /** 1 秒ごとの合計（全ストリームの sum）。 */
    data class Interval(
        val startSec: Double,
        val endSec: Double,
        val mbps: Double,
        val retransmits: Int?,
        val omitted: Boolean,
    ) : IperfEvent {
        val seconds: Double get() = endSec - startSec
    }

    /** 最終集計。receivedMbps（受信側）が iperf3 の表示する「結果」。 */
    data class End(val sentMbps: Double?, val receivedMbps: Double?, val retransmits: Int?) : IperfEvent {
        val mbps: Double? get() = receivedMbps ?: sentMbps
    }

    data class Error(val message: String) : IperfEvent
}

/** サーバーに届かなかった理由。 */
enum class ErrorKind(val label: String, val showGuide: Boolean) {
    REFUSED("接続を拒否されました（サーバーが起動していない／ポート違い）", true),
    TIMEOUT("タイムアウトしました（ファイアウォール／IP 違い）", true),
    UNREACHABLE("サーバーに到達できません（IP 違い／別のネットワーク）", true),
    BUSY("サーバーが別の測定中です。少し待ってからやり直してください", false),
    OTHER("iperf3 がエラーを返しました", false),
}

object IperfParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** --json-stream の 1 行を読む。JSON でない行・知らないイベントは null。 */
    fun parseLine(line: String): IperfEvent? {
        val t = line.trim()
        if (!t.startsWith("{")) return null
        val obj = try { json.parseToJsonElement(t) as? JsonObject } catch (_: Exception) { null } ?: return null
        val event = obj.str("event") ?: return null
        val data = obj["data"]
        return when (event) {
            "start" -> (data as? JsonObject)?.let { parseStart(it) }
            "interval" -> (data as? JsonObject)?.let { parseInterval(it) }
            "end" -> (data as? JsonObject)?.let { parseEnd(it) }
            "error" -> IperfEvent.Error((data as? JsonPrimitive)?.content ?: data.toString())
            else -> null
        }
    }

    /** -J（ストリームでない）1 つの JSON 文書を読む。 */
    fun parseDocument(text: String): List<IperfEvent> {
        val obj = try { json.parseToJsonElement(text) as? JsonObject } catch (_: Exception) { null } ?: return emptyList()
        val out = mutableListOf<IperfEvent>()
        (obj["start"] as? JsonObject)?.let { out += parseStart(it) }
        (obj["intervals"] as? JsonArray)?.forEach { (it as? JsonObject)?.let { o -> parseInterval(o)?.let(out::add) } }
        (obj["end"] as? JsonObject)?.let { e -> parseEnd(e)?.let(out::add) }
        obj.str("error")?.let { out += IperfEvent.Error(it) }
        return out
    }

    private fun parseStart(d: JsonObject): IperfEvent.Start {
        val ts = d.obj("test_start")
        return IperfEvent.Start(
            numStreams = ts?.int("num_streams"),
            reverse = ts?.int("reverse")?.let { it != 0 },
            durationSec = ts?.int("duration"),
            version = d.str("version"),
        )
    }

    private fun parseInterval(d: JsonObject): IperfEvent.Interval? {
        val sum = d.obj("sum") ?: return null
        val bps = sum.dbl("bits_per_second") ?: return null
        return IperfEvent.Interval(
            startSec = sum.dbl("start") ?: 0.0,
            endSec = sum.dbl("end") ?: 0.0,
            mbps = bps / 1e6,
            retransmits = sum.int("retransmits"),
            omitted = sum.bool("omitted") ?: false,
        )
    }

    private fun parseEnd(d: JsonObject): IperfEvent.End? {
        val sent = d.obj("sum_sent")
        val recv = d.obj("sum_received")
        if (sent == null && recv == null) return null
        return IperfEvent.End(
            sentMbps = sent?.dbl("bits_per_second")?.div(1e6),
            receivedMbps = recv?.dbl("bits_per_second")?.div(1e6),
            retransmits = sent?.int("retransmits"),
        )
    }

    /** エラー文から理由を分ける。 */
    fun classify(message: String): ErrorKind {
        val m = message.lowercase()
        return when {
            "connection refused" in m -> ErrorKind.REFUSED
            "timed out" in m || "timeout" in m -> ErrorKind.TIMEOUT
            "no route to host" in m || "network is unreachable" in m || "host is unreachable" in m ||
                "unable to resolve" in m || "name or service not known" in m -> ErrorKind.UNREACHABLE
            "busy" in m -> ErrorKind.BUSY
            else -> ErrorKind.OTHER
        }
    }

    private fun JsonObject.obj(k: String): JsonObject? = this[k] as? JsonObject
    private fun JsonObject.prim(k: String): JsonPrimitive? = this[k] as? JsonPrimitive
    private fun JsonObject.str(k: String): String? = prim(k)?.takeIf { it.isString }?.content
    private fun JsonObject.dbl(k: String): Double? = prim(k)?.doubleOrNull
    private fun JsonObject.int(k: String): Int? = prim(k)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() }
    private fun JsonObject.bool(k: String): Boolean? = prim(k)?.booleanOrNull
    @Suppress("unused") private fun JsonElement.asObj(): JsonObject? = try { jsonObject } catch (_: Exception) { null }
}
