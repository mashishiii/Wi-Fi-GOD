package io.github.mashishiii.wifigod.data.speed

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File

/**
 * 同梱の iperf3（jniLibs/arm64-v8a/libiperf3.so → nativeLibraryDir に展開される）を子プロセスで動かす。
 * 出力は --json-stream で 1 行ずつ受け取る。
 */
class IperfRunner(private val binary: File, private val tmpDir: File) {
    @Volatile private var process: Process? = null

    val available: Boolean get() = binary.isFile && binary.canExecute()

    /** 実行中のプロセスを止める。 */
    fun cancel() {
        process?.destroy()
    }

    fun run(address: String, port: Int, direction: Direction, durationSec: Int, streams: Int): Flow<IperfEvent> = flow {
        if (!available) {
            emit(IperfEvent.Error("iperf3 が見つかりません（この APK は arm64-v8a 端末専用です）"))
            return@flow
        }
        val pb = ProcessBuilder(listOf(binary.absolutePath) + args(address, port, direction, durationSec, streams))
            .redirectErrorStream(true)
        // iperf3 は送信バッファ用の一時ファイルを TMPDIR に作る
        pb.environment()["TMPDIR"] = tmpDir.absolutePath
        val p = pb.start()
        process = p
        var finished = false
        val other = StringBuilder()
        try {
            p.inputStream.bufferedReader().useLines { lines ->
                for (line in lines) {
                    val ev = IperfParser.parseLine(line)
                    if (ev == null) {
                        if (line.isNotBlank() && other.length < 2000) other.appendLine(line.trim())
                        continue
                    }
                    if (ev is IperfEvent.End || ev is IperfEvent.Error) finished = true
                    emit(ev)
                }
            }
            val code = p.waitFor()
            if (!finished && code != 0) {
                emit(IperfEvent.Error(other.toString().trim().ifEmpty { "iperf3 が終了コード $code で止まりました" }))
            }
        } finally {
            p.destroy()
            process = null
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        const val CONNECT_TIMEOUT_MS = 3000

        /** iperf3 の引数。 */
        fun args(address: String, port: Int, direction: Direction, durationSec: Int, streams: Int): List<String> = buildList {
            addAll(listOf("-c", address, "-p", port.toString()))
            addAll(listOf("-t", durationSec.toString(), "-P", streams.toString(), "-i", "1"))
            if (direction == Direction.DOWN) add("-R")
            addAll(listOf("-J", "--json-stream", "--forceflush", "--connect-timeout", CONNECT_TIMEOUT_MS.toString()))
        }
    }
}
