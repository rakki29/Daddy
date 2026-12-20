package com.example

import com.example.data.model.ChannelCategory
import com.example.data.network.ChannelHtmlParser
import com.example.data.network.PopupGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChannelParserAndGuardTest {

    private val portalUrl = "https://dlstreams.pk/24-7-channels.php"

    @Test
    fun parsesAndClassifiesSportsChannelsFromHtml() {
        val sampleHtml = """
            <nav>
                <a href="/index.php">Home</a>
                <a href="/24-7-channels.php">24/7 Channels</a>
                <a href="https://t.me/example">Telegram</a>
            </nav>
            <div class="grid">
                <a href="/watch.php?id=61">beIN Sports 1 HD</a>
                <a href="/stream/stream-31.php"><span>Sky Sports Main Event</span></a>
                <a href="https://dlstreams.pk/watch.php?id=44">ESPN 2 &amp; More</a>
                <a href="/watch.php?id=99">TNT Sports 1</a>
                <a href="/watch.php?id=61">beIN Sports 1 HD Duplicate</a>
            </div>
        """.trimIndent()

        val channels = ChannelHtmlParser.parseFromHtml(sampleHtml, portalUrl)

        assertEquals(4, channels.size)
        assertEquals(ChannelCategory.BEIN.id, channels[0].categoryId)
        assertEquals("https://dlstreams.pk/watch.php?id=61", channels[0].url)
        assertEquals(ChannelCategory.SKY.id, channels[1].categoryId)
        assertEquals("Sky Sports Main Event", channels[1].name)
        assertEquals(ChannelCategory.ESPN.id, channels[2].categoryId)
        assertEquals("ESPN 2 & More", channels[2].name)
        assertEquals(ChannelCategory.TNT.id, channels[3].categoryId)
    }

    @Test
    fun parsesDomJsonExtractedFromWebView() {
        val domJson = """[{"name":"Fox Sports 1","url":"https://dlstreams.pk/watch.php?id=39"},{"name":"SSC 1 HD","url":"https://dlstreams.pk/watch.php?id=108"}]"""

        val channels = ChannelHtmlParser.parseFromDomJson(domJson, portalUrl)

        assertEquals(2, channels.size)
        assertEquals(ChannelCategory.FOX.id, channels[0].categoryId)
        assertEquals(ChannelCategory.ARAB.id, channels[1].categoryId)
    }

    @Test
    fun blocksAdPopupsAndAllowsPortalStreams() {
        assertTrue(
            PopupGuard.shouldBlockNavigation(
                targetUrl = "https://popads.net/click?id=1",
                currentPageUrl = "https://dlstreams.pk/watch.php?id=61",
                portalUrl = portalUrl,
                popupShieldEnabled = true,
                strictDomainLock = false,
            )
        )
        assertTrue(
            PopupGuard.shouldBlockNavigation(
                targetUrl = "intent://open-something",
                currentPageUrl = "https://dlstreams.pk/watch.php?id=61",
                portalUrl = portalUrl,
                popupShieldEnabled = false,
                strictDomainLock = false,
            )
        )
        assertFalse(
            PopupGuard.shouldBlockNavigation(
                targetUrl = "https://dlstreams.pk/watch.php?id=62",
                currentPageUrl = "https://dlstreams.pk/watch.php?id=61",
                portalUrl = portalUrl,
                popupShieldEnabled = true,
                strictDomainLock = true,
            )
        )
        assertTrue(
            PopupGuard.shouldBlockNavigation(
                targetUrl = "https://random-redirect.example/promo",
                currentPageUrl = "https://dlstreams.pk/watch.php?id=61",
                portalUrl = portalUrl,
                popupShieldEnabled = true,
                strictDomainLock = true,
            )
        )
    }

    @Test
    fun androidTvBannerAndResourcesAreAvailable() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val banner = context.getDrawable(R.drawable.tv_banner)
        val hint = context.getString(R.string.tv_remote_hint)
        assertTrue("Expected non-null TV banner drawable", banner != null)
        assertTrue("Expected non-blank TV remote hint", hint.isNotBlank())
    }
}
