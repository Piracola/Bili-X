package com.android.bilix.app.core.network.policy

import java.net.InetSocketAddress
import java.net.Proxy

enum class ProxyRouteMode {
    /** 所有流量都走应用代理（历史行为）。 */
    GLOBAL,

    /** 仅命中 [AppHttpProxySettings.proxiedDomains] 的域名走代理，其余直连。 */
    SPLIT,
}

/**
 * App-level HTTP proxy settings for API traffic (login, feed, passport).
 * Distinct from cast [LocalProxyServer], which only rewrites media URLs for DLNA.
 */
data class AppHttpProxySettings(
    val enabled: Boolean = false,
    val host: String = "",
    val portText: String = "",
    val routeMode: ProxyRouteMode = ProxyRouteMode.GLOBAL,
    /** 分流模式的域名规则，每条形如 "aicu.cc"；后缀匹配其子域。 */
    val proxiedDomains: List<String> = emptyList(),
)

fun parseProxyPort(portText: String): Int? {
    val port = portText.trim().toIntOrNull() ?: return null
    return port.takeIf { it in 1..65535 }
}

fun isValidProxyHost(host: String): Boolean {
    val normalized = host.trim()
    if (normalized.isEmpty() || normalized.length > 253) return false
    if (normalized.any { it.isWhitespace() }) return false
    return true
}

fun isAppHttpProxyConfigured(settings: AppHttpProxySettings): Boolean {
    return isValidProxyHost(settings.host) && parseProxyPort(settings.portText) != null
}

fun resolveAppHttpProxyOrNull(settings: AppHttpProxySettings): Proxy? {
    if (!settings.enabled) return null
    val host = settings.host.trim()
    val port = parseProxyPort(settings.portText) ?: return null
    if (!isValidProxyHost(host)) return null
    return Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
}

/**
 * 粘贴进来的 URL 里的 www. 只是噪声："https://www.aicu.cc/feed" 要还原成主域 aicu.cc。
 * 剩余部分必须仍含点号，避免 "www.com" 退化成公共后缀 "com" 而误命中所有 .com 站点。
 * 已知局限：没有公共后缀清单就识别不了多标签公共后缀，粘贴 "www.co.uk" 会存成 "co.uk"，
 * 命中所有 .co.uk 站点（它和 "www.aicu.cc" 结构完全相同，无法区分）；存下的规则文本在设置页可见。
 */
private fun stripWwwPrefix(host: String): String {
    if (!host.regionMatches(0, "www.", 0, 4, ignoreCase = true)) return host
    val remainder = host.substring(4)
    return if (remainder.contains('.')) remainder else host
}

/** 剥掉 URL 协议头，大小写不敏感："HTTPS://x" 与 "https://x" 同样处理。 */
private fun stripUrlScheme(value: String): String = when {
    value.regionMatches(0, "https://", 0, 8, ignoreCase = true) -> value.substring(8)
    value.regionMatches(0, "http://", 0, 7, ignoreCase = true) -> value.substring(7)
    else -> value
}

/**
 * 从粘贴进来的 URL 里取出主机：先切路径，再去账号密码，最后切端口。
 * 顺序不能换：路径里也可能有 @（"https://aicu.cc/@user"），先切路径才不会被当成账号密码。
 */
private fun extractUrlHost(value: String): String = stripUrlScheme(value)
    .substringBefore('/')
    .substringAfterLast('@')
    .substringBefore(':')

/**
 * 域名规则匹配：后缀匹配，规则 "aicu.cc" 命中 "aicu.cc" 与 "www.aicu.cc"。
 * 忽略大小写、协议前缀、账号密码、路径与端口混入；host 为空或规则为空一律不命中。
 */
fun matchesProxyDomain(rules: List<String>, host: String?): Boolean {
    val target = host?.trim()?.lowercase()?.substringBefore(':')?.removeSuffix(".") ?: return false
    if (target.isEmpty()) return false
    return rules.any { raw ->
        val normalized = raw.trim().lowercase()
        // 只有粘贴进来的整条 URL（带协议、路径或端口）才把 www. 视作噪声；
        // 手写的纯主机规则保持原样，避免静默放大代理范围。
        val looksLikeUrl = normalized.contains("://") || normalized.contains('/') || normalized.contains(':')
        val rule = (if (looksLikeUrl) extractUrlHost(normalized) else normalized)
            .removePrefix("*.")
            .let { if (looksLikeUrl) stripWwwPrefix(it) else it }
            .removeSuffix(".")
            .trim()
        rule.isNotEmpty() && (target == rule || target.endsWith(".$rule"))
    }
}

private fun resolveDirectProxies(systemProxies: List<Proxy>): List<Proxy> =
    systemProxies.ifEmpty { listOf(Proxy.NO_PROXY) }

/**
 * Prefer configured app proxy; otherwise fall back to system proxy list
 * (VPN / Android system proxy). Empty system list becomes [Proxy.NO_PROXY].
 *
 * - GLOBAL：所有请求走应用代理（保持历史行为）。
 * - SPLIT：仅 [host] 命中域名规则时走应用代理。代理之后追加 [Proxy.NO_PROXY]，
 *   OkHttp 按路由列表依次尝试，代理不可用时自动回落直连；未命中的请求直连。
 */
fun selectAppHttpProxies(
    settings: AppHttpProxySettings,
    systemProxies: List<Proxy>,
    host: String? = null,
): List<Proxy> {
    val custom = resolveAppHttpProxyOrNull(settings)
    if (custom == null) return resolveDirectProxies(systemProxies)
    val useProxy = when (settings.routeMode) {
        ProxyRouteMode.GLOBAL -> true
        ProxyRouteMode.SPLIT -> matchesProxyDomain(settings.proxiedDomains, host)
    }
    if (!useProxy) return resolveDirectProxies(systemProxies)
    return if (settings.routeMode == ProxyRouteMode.SPLIT) {
        listOf(custom, Proxy.NO_PROXY)
    } else {
        listOf(custom)
    }
}

fun formatAppHttpProxyEndpoint(settings: AppHttpProxySettings): String {
    val host = settings.host.trim()
    val port = parseProxyPort(settings.portText)
    return if (host.isNotEmpty() && port != null) {
        "$host:$port"
    } else {
        "未配置"
    }
}

fun formatAppHttpProxySummary(settings: AppHttpProxySettings): String {
    val endpoint = formatAppHttpProxyEndpoint(settings)
    return if (settings.enabled) {
        when (settings.routeMode) {
            ProxyRouteMode.GLOBAL -> "已开启 · $endpoint"
            ProxyRouteMode.SPLIT -> "已开启（仅指定域名） · $endpoint"
        }
    } else {
        "已关闭 · $endpoint"
    }
}

/**
 * 把多行输入解析成去重后的规则列表（空行跳过）。
 *
 * 大小写按原样保留，`distinct()` 也区分大小写，所以 `AICU.CC` 与 `aicu.cc` 是两条规则。
 * 这不影响生效结果：`matchesProxyDomain` 两端都转小写，`NetworkProxyStore` 存盘时也转小写并去重。
 */
fun parseProxyDomainRules(raw: String): List<String> = raw.lineSequence()
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .map { line ->
        // 原始行还带着协议、路径或端口时才是粘贴进来的 URL，此时把 www. 当噪声去掉；
        // 手写的纯主机规则保持原样，避免静默放大代理范围。
        val looksLikeUrl = line.contains("://") || line.contains('/') || line.contains(':')
        if (looksLikeUrl) stripWwwPrefix(extractUrlHost(line)) else line
    }
    .distinct()
    .toList()

fun sanitizeProxyHostInput(raw: String): String = raw.trim().removePrefix("http://").removePrefix("https://")
    .substringBefore('/')
    .substringBefore(':')
    .trim()

fun sanitizeProxyPortInput(raw: String): String = raw.filter { it.isDigit() }.take(5)
