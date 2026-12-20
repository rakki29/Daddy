package com.example.data.network

import com.example.data.local.ChannelEntity
import com.example.data.model.ChannelCategory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import java.security.MessageDigest

object ChannelHtmlParser {

    private val anchorRegex = Regex(
        pattern = """<a\b([^>]*?)href\s*=\s*["']([^"']+)["']([^>]*)>(.*?)</a>""",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val tagRegex = Regex("""<[^>]+>""")
    private val whitespaceRegex = Regex("""\s+""")
    private val titleAttrRegex = Regex("""title\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val numericEntityRegex = Regex("""&#(x[0-9a-fA-F]+|\d+);""")

    private val ignoredUrlFragments = listOf(
        "javascript:",
        "mailto:",
        "tel:",
        "telegram",
        "t.me/",
        "discord",
        "twitter.com",
        "x.com/",
        "facebook.com",
        "instagram.com",
        "reddit.com",
        "privacy",
        "dmca",
        "terms",
        "contact",
        "about",
        "login",
        "register",
        "signup",
        "24-7-channels",
        "schedule",
        "index.php",
        "donate",
        "betting",
        "casino",
        "bonus",
    )

    private val ignoredLinkNames = setOf(
        "home",
        "menu",
        "schedule",
        "live schedule",
        "24/7 channels",
        "24/7",
        "channels",
        "extra",
        "back",
        "next",
        "previous",
        "prev",
        "login",
        "sign up",
        "register",
        "contact",
        "dmca",
        "privacy",
        "terms",
        "telegram",
        "discord",
        "twitter",
        "reddit",
        "watch",
        "watch now",
        "live",
        "click here",
        "here",
        "more",
        "close",
    )

    private val channelUrlHints = listOf(
        "watch",
        "stream",
        "channel",
        "ch-",
        "tv",
        "live",
        "player",
        "embed",
        "id=",
        ".php?",
        "/cast/",
        "/extra/",
    )

    fun parseFromHtml(html: String, basePortalUrl: String): List<ChannelEntity> {
        val baseUrl = basePortalUrl.toHttpUrlOrNull()
        val portalRoot = PopupGuard.extractRootDomain(basePortalUrl)
        val rawPairs = mutableListOf<Pair<String, String>>()

        anchorRegex.findAll(html).forEach { match ->
            val attrsBefore = match.groupValues[1]
            val hrefRaw = decodeHtmlEntities(match.groupValues[2]).trim()
            val attrsAfter = match.groupValues[3]
            val innerHtml = match.groupValues[4]

            val resolvedUrl = resolveUrl(hrefRaw, baseUrl, basePortalUrl) ?: return@forEach
            val innerText = cleanText(innerHtml)
            val titleAttr = titleAttrRegex.find("$attrsBefore $attrsAfter")
                ?.groupValues?.getOrNull(1)
                ?.let { cleanText(it) }
                .orEmpty()

            val displayName = when {
                innerText.length in 2..90 -> innerText
                titleAttr.length in 2..90 -> titleAttr
                else -> return@forEach
            }
            rawPairs.add(displayName to resolvedUrl)
        }

        return normalizeAndClassify(rawPairs, basePortalUrl, portalRoot)
    }

    fun parseFromDomJson(jsonString: String, basePortalUrl: String): List<ChannelEntity> {
        val cleaned = jsonString
            .trim()
            .let { raw ->
                if (raw.startsWith("\"") && raw.endsWith("\"")) {
                    // WebView.evaluateJavascript returns a JSON-escaped string literal
                    runCatching { JSONArray(raw.drop(1).dropLast(1).unescapeJsString()) }
                        .getOrNull()
                } else {
                    runCatching { JSONArray(raw) }.getOrNull()
                }
            } ?: return emptyList()

        val portalRoot = PopupGuard.extractRootDomain(basePortalUrl)
        val rawPairs = mutableListOf<Pair<String, String>>()
        for (i in 0 until cleaned.length()) {
            val obj = cleaned.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            val url = obj.optString("url").trim()
            if (name.isNotBlank() && url.isNotBlank()) {
                rawPairs.add(name to url)
            }
        }
        return normalizeAndClassify(rawPairs, basePortalUrl, portalRoot)
    }

    private fun normalizeAndClassify(
        rawPairs: List<Pair<String, String>>,
        basePortalUrl: String,
        portalRoot: String?,
    ): List<ChannelEntity> {
        val seenUrls = mutableSetOf<String>()
        val normalizedBase = basePortalUrl.trimEnd('/').lowercase()
        val result = mutableListOf<ChannelEntity>()

        rawPairs.forEach { (rawName, url) ->
            val cleanName = whitespaceRegex.replace(rawName, " ").trim()
            val lowerUrl = url.lowercase()
            val lowerName = cleanName.lowercase()

            if (!PopupGuard.isAllowedScheme(url)) return@forEach
            if (url.trimEnd('/').lowercase() == normalizedBase) return@forEach
            if (url.contains("#") && url.substringBefore("#").trimEnd('/').lowercase() == normalizedBase) {
                return@forEach
            }
            if (PopupGuard.isBlockedAdOrTrackerUrl(url)) return@forEach
            if (ignoredUrlFragments.any { lowerUrl.contains(it) }) return@forEach
            if (lowerName in ignoredLinkNames) return@forEach
            if (cleanName.length < 2 || cleanName.length > 85) return@forEach

            val linkRoot = PopupGuard.extractRootDomain(url)
            val isSameDomain = portalRoot != null && linkRoot == portalRoot
            val matchesChannelPattern = channelUrlHints.any { lowerUrl.contains(it) }
            val looksLikeChannelName = looksLikeBroadcastChannel(lowerName)

            if (!matchesChannelPattern && !(isSameDomain && looksLikeChannelName)) {
                return@forEach
            }

            val dedupeKey = lowerUrl.trimEnd('/')
            if (!seenUrls.add(dedupeKey)) return@forEach

            val category = classifyCategory(cleanName)
            result.add(
                ChannelEntity(
                    id = stableId(url),
                    name = cleanName,
                    url = url,
                    categoryId = category.id,
                    isFavorite = false,
                    isCustom = false,
                    sortOrder = result.size,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        return result
    }

    private fun looksLikeBroadcastChannel(lowerName: String): Boolean {
        val keywords = listOf(
            "sport", "bein", "sky", "espn", "fox", "tnt", "bt ", "dazn", "nba", "nfl",
            "mlb", "nhl", "ufc", "wwe", "euro", "ssc", "tv", "hd", "f1", "golf",
            "tennis", "cricket", "soccer", "football", "tsn", "cbs", "nbc", "abc",
            "usa", "tbs", "canal", "supersport", "eleven", "polsat", "arena", "kass",
            "dubai", "abu dhabi", "arryadia", "on time", "ontime", "mutv", "lfctv",
            "match", "premier", "network", "ppv", "ch ", "channel", "redzone",
        )
        return keywords.any { lowerName.contains(it) } || lowerName.any { it.isDigit() }
    }

    fun classifyCategory(name: String): ChannelCategory {
        val n = name.lowercase()
        return when {
            n.contains("bein") || n.contains("be in") -> ChannelCategory.BEIN
            n.contains("sky sport") || n.contains("sky main") || n.contains("sky premier") ||
                n.contains("sky f1") || n.contains("sky cricket") || n.contains("sky golf") ||
                n.contains("sky arena") || n.contains("sky action") || n.contains("sky mix") -> ChannelCategory.SKY
            n.contains("tnt sport") || n.contains("bt sport") || n.contains("tnt ") -> ChannelCategory.TNT
            n.contains("espn") -> ChannelCategory.ESPN
            n.contains("fox sport") || n.contains("fs1") || n.contains("fs2") ||
                n.contains("fox soccer") || n.contains("fox deportes") -> ChannelCategory.FOX
            n.contains("dazn") -> ChannelCategory.DAZN
            n.contains("ssc") || n.contains("abu dhabi") || n.contains("ad sport") ||
                n.contains("on time") || n.contains("ontime") || n.contains("alkass") ||
                n.contains("al kass") || n.contains("dubai sport") || n.contains("ksa sport") ||
                n.contains("sharjah") || n.contains("arryadia") || n.contains("mbc action") ||
                n.contains("nile sport") || n.contains("kuwait sport") || n.contains("bahrain sport") -> ChannelCategory.ARAB
            n.contains("nfl") || n.contains("nba") || n.contains("mlb") || n.contains("nhl") ||
                n.contains("ncaa") || n.contains("cbs sport") || n.contains("nbc sport") ||
                n.contains("redzone") || n.contains("golf channel") || n.contains("tennis channel") ||
                n.contains("sec network") || n.contains("acc network") || n.contains("big ten") ||
                n.contains("btn") || n.contains("yes network") || n.contains("nesn") ||
                n.contains("msg") -> ChannelCategory.US_LEAGUES
            else -> ChannelCategory.OTHER
        }
    }

    fun stableId(url: String): String {
        val normalized = url.trim().lowercase().trimEnd('/')
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun resolveUrl(
        rawHref: String,
        baseHttpUrl: okhttp3.HttpUrl?,
        basePortalUrl: String,
    ): String? {
        if (rawHref.isBlank() || rawHref.startsWith("#")) return null
        if (rawHref.startsWith("http://", ignoreCase = true) ||
            rawHref.startsWith("https://", ignoreCase = true)
        ) {
            return rawHref
        }
        if (rawHref.startsWith("//")) {
            val scheme = if (basePortalUrl.startsWith("http://", ignoreCase = true)) "http:" else "https:"
            return "$scheme$rawHref"
        }
        return baseHttpUrl?.resolve(rawHref)?.toString()
    }

    private fun cleanText(htmlFragment: String): String {
        val noTags = tagRegex.replace(htmlFragment, " ")
        val decoded = decodeHtmlEntities(noTags)
        return whitespaceRegex.replace(decoded, " ").trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        var result = input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&ndash;", "-")
            .replace("&mdash;", "—")
            .replace("&bull;", "•")

        result = numericEntityRegex.replace(result) { match ->
            val token = match.groupValues[1]
            val codePoint = if (token.startsWith("x", ignoreCase = true)) {
                token.drop(1).toIntOrNull(16)
            } else {
                token.toIntOrNull(10)
            }
            if (codePoint != null && codePoint in 32..0x10FFFF) {
                String(Character.toChars(codePoint))
            } else {
                " "
            }
        }
        return result
    }

    private fun String.unescapeJsString(): String =
        this
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\/", "/")
            .replace("\\n", "\n")
            .replace("\\t", "\t")
            .replace("\\r", "\r")
}
