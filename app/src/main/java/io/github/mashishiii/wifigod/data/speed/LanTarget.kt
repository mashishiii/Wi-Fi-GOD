package io.github.mashishiii.wifigod.data.speed

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/** 測定相手を LAN 内だけに制限する。 */
object LanTarget {
    sealed interface Result {
        /** address は iperf3 に渡すアドレス文字列。 */
        data class Ok(val address: String) : Result
        data class Invalid(val reason: String) : Result
    }

    private val IPV4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")

    /** RFC1918・リンクローカル（169.254/16, fe80::/10）・IPv6 ULA（fc00::/7）なら true。 */
    fun isPrivate(addr: InetAddress): Boolean {
        val b = addr.address.map { it.toInt() and 0xFF }
        return when (addr) {
            is Inet4Address -> when {
                b[0] == 10 -> true
                b[0] == 172 && b[1] in 16..31 -> true
                b[0] == 192 && b[1] == 168 -> true
                b[0] == 169 && b[1] == 254 -> true
                else -> false
            }
            is Inet6Address -> when {
                b[0] == 0xFE && (b[1] and 0xC0) == 0x80 -> true
                (b[0] and 0xFE) == 0xFC -> true
                else -> false
            }
            else -> false
        }
    }

    /** DNS を引かずに IP リテラルだけを読む。IP でなければ null。 */
    fun parseLiteral(host: String): InetAddress? {
        val h = host.trim().removePrefix("[").removeSuffix("]")
        IPV4.matchEntire(h)?.let { m ->
            val parts = m.groupValues.drop(1).map { it.toInt() }
            if (parts.any { it > 255 }) return null
            return InetAddress.getByAddress(parts.map { it.toByte() }.toByteArray())
        }
        if (':' in h && h.all { it.isLetterOrDigit() || it == ':' || it == '.' || it == '%' }) {
            return try { InetAddress.getByName(h) } catch (_: Exception) { null }
        }
        return null
    }

    /**
     * 入力されたホストを確かめる。
     * - IP リテラル: プライベートなら OK
     * - .local（mDNS）: 名前解決した結果がすべてプライベートなら OK（IPv4 を優先）
     * - それ以外のホスト名は不可
     */
    fun validate(host: String, resolver: (String) -> List<InetAddress> = { InetAddress.getAllByName(it).toList() }): Result {
        val h = host.trim()
        if (h.isEmpty()) return Result.Invalid("サーバーの IP アドレスを入力してください")
        parseLiteral(h)?.let { a ->
            return if (isPrivate(a)) Result.Ok(h.removePrefix("[").removeSuffix("]"))
            else Result.Invalid("LAN 内のアドレス（192.168.x.x / 10.x.x.x / 172.16〜31.x.x など）だけ指定できます")
        }
        if (IPV4.matches(h)) return Result.Invalid("IP アドレスの形式が正しくありません")
        if (!h.lowercase().endsWith(".local") || h.length <= ".local".length) {
            return Result.Invalid("ホスト名は .local（mDNS）だけ使えます。IP アドレスで指定してください")
        }
        val addrs = try { resolver(h) } catch (_: Exception) { emptyList() }
        if (addrs.isEmpty()) return Result.Invalid("$h の名前解決ができませんでした。IP アドレスで指定してください")
        if (!addrs.all { isPrivate(it) }) return Result.Invalid("$h が LAN の外のアドレスに解決されたため使えません")
        val pick = addrs.firstOrNull { it is Inet4Address } ?: addrs.first()
        return Result.Ok(pick.hostAddress ?: h)
    }

    /** ポート番号（1〜65535）。 */
    fun parsePort(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..65535 }

    /** ゲートウェイ 192.168.10.1 → ヒント "192.168.10."。プライベートな IPv4 のときだけ。 */
    fun subnetHint(gateway: String?): String? {
        val a = gateway?.let { parseLiteral(it) } as? Inet4Address ?: return null
        if (!isPrivate(a)) return null
        return gateway.trim().substringBeforeLast('.') + "."
    }
}
