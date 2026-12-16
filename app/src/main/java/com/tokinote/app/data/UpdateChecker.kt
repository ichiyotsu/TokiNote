package com.tokinote.app.data

import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 从 GitHub Releases 拿到的一条版本信息。 */
data class ReleaseInfo(
    val tag: String,
    val version: String,
    val notes: String,
    val apkUrl: String?,
    val pageUrl: String,
    val isPrerelease: Boolean = false,
)

/**
 * 应用内更新：直接读 GitHub Releases API，不引入任何网络库，
 * 这样既能保持离线构建，也避免额外依赖。
 */
object UpdateChecker {

    private const val RELEASES_URL =
        "https://api.github.com/repos/ichiyotsu/TokiNote/releases?per_page=40"
    private const val USER_AGENT = "TokiNote-Android"

    /** 正式版：0.1.0 / v0.1.0。 */
    private val stableVersion = Regex("""^\d+(\.\d+)*$""")

    /** 测试版：0.1.1-b1。N 是整数。 */
    private val betaVersion = Regex("""^\d+(\.\d+)*-b\d+$""", RegexOption.IGNORE_CASE)

    /** 已发布 tag 仍是 0.3.7-beta.4 这种写法，继续认，比较时与 -bN 同一套序号。 */
    private val legacyBetaVersion = Regex("""^\d+(\.\d+)*-beta(\.\d+)?$""", RegexOption.IGNORE_CASE)

    /**
     * 最新版本：
     * - release 只看正式版；
     * - beta 同时看 beta 和正式版，选择版本号更高的一个；
     *   beta 可能领先正式版多个版本。
     */
    fun latest(channel: String = "release", testBuild: Boolean = false): ReleaseInfo? {
        // Test builds are installed alongside stable and must never offer a stable APK.
        if (testBuild) return null
        val array = JSONArray(httpGet(RELEASES_URL))
        val releases = buildList {
            for (index in 0 until array.length()) {
                val json = array.optJSONObject(index) ?: continue
                if (json.optBoolean("draft", false)) continue
                json.toReleaseInfo()?.let { add(it) }
            }
        }
        return pickLatest(releases, channel)
    }

    /** 从已拉取的 release 列表中挑选当前通道应展示的版本。 */
    internal fun pickLatest(releases: List<ReleaseInfo>, channel: String): ReleaseInfo? {
        var stable: ReleaseInfo? = null
        var beta: ReleaseInfo? = null
        releases.forEach { info ->
            if (info.apkUrl.isNullOrBlank()) return@forEach
            val version = info.version.trim().removePrefix("v").removePrefix("V")
            when {
                stableVersion.matches(version) -> {
                    if (stable == null || isNewer(info.version, stable!!.version)) stable = info
                }

                isBetaVersion(version) -> {
                    if (beta == null || isNewer(info.version, beta!!.version)) beta = info
                }
            }
        }
        if (!channel.equals("beta", ignoreCase = true)) return stable
        val stableInfo = stable ?: return beta
        val betaInfo = beta ?: return stableInfo
        return if (isNewer(betaInfo.version, stableInfo.version)) betaInfo else stableInfo
    }

    /** 通道匹配规则，单独提出来便于测试。beta 通道也允许正式版。 */
    internal fun matchesChannel(info: ReleaseInfo, channel: String): Boolean {
        val version = info.version.trim().removePrefix("v").removePrefix("V")
        return if (channel.equals("beta", ignoreCase = true)) {
            isBetaVersion(version) || stableVersion.matches(version)
        } else {
            stableVersion.matches(version)
        }
    }

    /**
     * 比较版本号。核心数字先比。
     * 同一核心版本里正式版高于测试版，所以 0.1.1-b1 < 0.1.1。
     * 测试版序号按整数比，0.1.1-b2 < 0.1.1-b10。
     * 更高的核心版本即使是测试版也更新：0.1.0 < 0.1.1-b1。
     */
    fun isNewer(remote: String, current: String): Boolean {
        val r = ParsedVersion.parse(remote)
        val c = ParsedVersion.parse(current)
        val core = compareCore(r.core, c.core)
        if (core != 0) return core > 0
        return comparePre(r.pre, c.pre) > 0
    }

    private fun isBetaVersion(version: String): Boolean =
        betaVersion.matches(version) || legacyBetaVersion.matches(version)

    private fun compareCore(a: List<Int>, b: List<Int>): Int {
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return 0
    }

    /**
     * 下载文件到 [destination]，进度回调用 0–100；总大小未知时不回传进度
     *（调用方在 progress 仍为 0 时显示不定进度），避免把 -1 传给
     * 其他同样用这个函数的 APK 更新进度条。
     *
     * GitHub 的 releases/download 固定先回 302，再跳到 release-assets 的签名地址，
     * 是跨域跳转。HttpURLConnection 的 instanceFollowRedirects 在跨协议 / 跨域时
     * 并不总能跟上，之前下载就可能在这里悄悄失败，随后校验一个不完整的文件
     * 也失败，用户只看到一句“下载或校验失败”。现在手动跟跳转（最多 5 次，
     * 301/302/303/307/308 都跟，相对 Location 也能解析），每跳都重新带上
     * User-Agent 和 Accept；下载完按 Content-Length 核对长度，截断的文件
     * 直接判失败，不让它走到校验那一步。
     */
    fun download(url: String, destination: File, onProgress: (Int) -> Unit): Boolean {
        var currentUrl = url
        repeat(6) { hop ->
            val connection = URL(currentUrl).openConnection() as HttpURLConnection
            // 手动跟跳转时必须关掉自动跟随，否则两边会抢。
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/octet-stream")
            try {
                val code = connection.responseCode
                if (code in 301..308 && code != 304) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("redirect without Location")
                    if (hop == 5) throw IOException("too many redirects")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    return@repeat
                }
                if (code !in 200..299) throw IOException("HTTP $code")
                val total = connection.contentLength.toLong()
                var read = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count <= 0) break
                            output.write(buffer, 0, count)
                            read += count
                            if (total > 0) {
                                onProgress(((read * 100) / total).toInt().coerceIn(0, 100))
                            }
                        }
                    }
                }
                if (total > 0 && read != total) throw IOException("truncated download")
                return destination.length() > 0
            } finally {
                connection.disconnect()
            }
        }
        return false
    }

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("User-Agent", USER_AGENT)
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun org.json.JSONObject.toReleaseInfo(): ReleaseInfo? {
        var apkUrl: String? = null
        val assets = optJSONArray("assets")
        if (assets != null) {
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val name = asset.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url")
                    break
                }
            }
        }
        if (apkUrl.isNullOrBlank()) return null
        val tag = optString("tag_name")
        val version = tag.removePrefix("v").removePrefix("V")
        return ReleaseInfo(
            tag = tag,
            version = version,
            notes = optString("body"),
            apkUrl = apkUrl,
            pageUrl = optString("html_url"),
            isPrerelease = optBoolean("prerelease", false) || isBetaVersion(version),
        )
    }

    private data class ParsedVersion(val core: List<Int>, val pre: PreRelease) {
        companion object {
            private val versionPattern = Regex("""^v?(\d+(?:\.\d+)*)(?:-(.+))?$""", RegexOption.IGNORE_CASE)
            private val bNumber = Regex("""^b(\d+)$""", RegexOption.IGNORE_CASE)
            private val betaNumber = Regex("""^beta(?:\.(\d+))?$""", RegexOption.IGNORE_CASE)

            fun parse(raw: String): ParsedVersion {
                val match = versionPattern.matchEntire(raw.trim())
                    ?: return ParsedVersion(listOf(0, 0, 0), PreRelease.Other(raw.trim()))
                val numbers = match.groupValues[1].split('.').map { it.toIntOrNull() ?: 0 }
                val core = List(3) { numbers.getOrElse(it) { 0 } }
                val suffix = match.groupValues[2]
                if (suffix.isEmpty()) return ParsedVersion(core, PreRelease.None)
                bNumber.matchEntire(suffix)?.let { found ->
                    return ParsedVersion(core, PreRelease.Build(found.groupValues[1].toIntOrNull() ?: 0))
                }
                betaNumber.matchEntire(suffix)?.let { found ->
                    return ParsedVersion(core, PreRelease.Build(found.groupValues[1].toIntOrNull() ?: 0))
                }
                return ParsedVersion(core, PreRelease.Other(suffix))
            }
        }
    }

    /** 正式版（None）高于任何测试版。-bN 与已发布的 -beta.N 按整数序号比较。 */
    private sealed interface PreRelease {
        data object None : PreRelease
        data class Build(val number: Int) : PreRelease
        data class Other(val text: String) : PreRelease
    }

    private fun comparePre(left: PreRelease, right: PreRelease): Int = when {
        left is PreRelease.None && right is PreRelease.None -> 0
        left is PreRelease.None -> 1
        right is PreRelease.None -> -1
        left is PreRelease.Build && right is PreRelease.Build -> left.number.compareTo(right.number)
        left is PreRelease.Other && right is PreRelease.Other -> left.text.compareTo(right.text)
        left is PreRelease.Build -> -1
        else -> 1
    }
}
