package com.example.data.network

import android.net.Uri

object PopupGuard {

    private val blockedDomainKeywords = listOf(
        "doubleclick.",
        "googlesyndication.",
        "googleadservices.",
        "popads.",
        "popcash.",
        "propellerads.",
        "adsterra.",
        "clickadu.",
        "exoclick.",
        "juicyads.",
        "taboola.",
        "outbrain.",
        "mgid.",
        "pushnami.",
        "onclickalgo.",
        "highperformanceformat.",
        "profitablegate",
        "effectivegatecpm",
        "acscdn.",
        "tsyndicate.",
        "hilltopads.",
        "admaven.",
        "monetag.",
        "ad-maven.",
        "stripchat.",
        "chaturbate.",
        "bongacams.",
        "cam4.",
        "1xbet.",
        "bet365.",
        "melbet.",
        "mostbet.",
        "linebet.",
        "parimatch.",
        "22bet.",
        "adf.ly",
        "bit.ly/ad",
        "shorte.st",
        "ouo.io",
        "linkvertise.",
        "histats.",
        "revcontent.",
        "trafficjunky.",
        "trafficstars.",
        "adnxs.",
        "rubiconproject.",
        "pubmatic.",
        "criteo.",
        "scorecardresearch.",
        "quantserve.",
        "yandex.ru/ads",
    )

    private val allowedSchemes = setOf("http", "https")

    fun isAllowedScheme(url: String): Boolean {
        val scheme = runCatching { Uri.parse(url).scheme?.lowercase() }.getOrNull()
        return scheme in allowedSchemes
    }

    fun isBlockedAdOrTrackerUrl(url: String): Boolean {
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull() ?: return false
        val full = url.lowercase()
        return blockedDomainKeywords.any { keyword ->
            host.contains(keyword) || full.contains("://$keyword")
        }
    }

    fun extractHost(url: String): String? =
        runCatching { Uri.parse(url).host?.lowercase()?.removePrefix("www.") }.getOrNull()

    fun extractRootDomain(url: String): String? {
        val host = extractHost(url) ?: return null
        val parts = host.split(".")
        return if (parts.size >= 2) {
            parts.takeLast(2).joinToString(".")
        } else {
            host
        }
    }

    fun shouldBlockNavigation(
        targetUrl: String,
        currentPageUrl: String?,
        portalUrl: String,
        popupShieldEnabled: Boolean,
        strictDomainLock: Boolean,
    ): Boolean {
        if (!isAllowedScheme(targetUrl)) return true
        if (!popupShieldEnabled) return false
        if (isBlockedAdOrTrackerUrl(targetUrl)) return true

        if (strictDomainLock) {
            val targetRoot = extractRootDomain(targetUrl) ?: return true
            val portalRoot = extractRootDomain(portalUrl)
            val currentRoot = currentPageUrl?.let { extractRootDomain(it) }
            val matchesAllowedRoot = targetRoot == portalRoot || targetRoot == currentRoot
            val looksLikeEmbed = targetUrl.lowercase().let {
                it.contains("/embed") ||
                    it.contains("/stream") ||
                    it.contains("/watch") ||
                    it.contains("player") ||
                    it.contains(".m3u8")
            }
            if (!matchesAllowedRoot && !looksLikeEmbed) {
                return true
            }
        }
        return false
    }

    /**
     * Lightweight JavaScript guard injected after page load to neutralize window.open popups
     * and common transparent full-screen click-hijack overlays without breaking video players.
     */
    const val POPUP_SHIELD_JS = """
        (function() {
            try {
                window.open = function() { return null; };
                if (typeof Notification !== 'undefined') {
                    Object.defineProperty(Notification, 'permission', { get: function() { return 'denied'; } });
                }
                document.querySelectorAll('a[target="_blank"]').forEach(function(a) {
                    var href = (a.getAttribute('href') || '').toLowerCase();
                    if (href.indexOf('http') === 0 && a.closest && !a.closest('nav')) {
                        a.removeAttribute('target');
                    }
                });
            } catch (e) {}
        })();
    """

    /**
     * Extracts candidate channel links directly from the live rendered WebView DOM
     * as a JSON array of { name, url }.
     */
    const val EXTRACT_CHANNELS_JS = """
        (function() {
            try {
                var results = [];
                var seen = {};
                var links = document.querySelectorAll('a[href]');
                for (var i = 0; i < links.length; i++) {
                    var a = links[i];
                    var href = a.href || '';
                    if (!href || href.indexOf('http') !== 0) continue;
                    var text = (a.innerText || a.textContent || a.getAttribute('title') || a.getAttribute('aria-label') || '').replace(/\s+/g, ' ').trim();
                    if (!text || text.length < 2 || text.length > 90) continue;
                    var key = href.toLowerCase();
                    if (seen[key]) continue;
                    seen[key] = true;
                    results.push({ name: text, url: href });
                }
                return JSON.stringify(results);
            } catch (e) {
                return '[]';
            }
        })();
    """
}
