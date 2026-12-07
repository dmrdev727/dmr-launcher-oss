package com.example

import com.example.util.WebSearchHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebSearchHelperTest {

    @Test
    fun testIsDirectUrl_ipAddresses() {
        assertTrue(WebSearchHelper.isDirectUrl("192.168.1.1"))
        assertTrue(WebSearchHelper.isDirectUrl("10.0.0.1:8080"))
        assertTrue(WebSearchHelper.isDirectUrl("127.0.0.1/admin"))
        assertTrue(WebSearchHelper.isDirectUrl("172.16.0.2:443/login"))
    }

    @Test
    fun testIsDirectUrl_localhost() {
        assertTrue(WebSearchHelper.isDirectUrl("localhost"))
        assertTrue(WebSearchHelper.isDirectUrl("localhost:3000"))
        assertTrue(WebSearchHelper.isDirectUrl("localhost:8080/api/v1"))
    }

    @Test
    fun testIsDirectUrl_explicitSchemes() {
        assertTrue(WebSearchHelper.isDirectUrl("http://internal-host"))
        assertTrue(WebSearchHelper.isDirectUrl("https://my-service/dashboard"))
        assertTrue(WebSearchHelper.isDirectUrl("ftp://files.example.org"))
    }

    @Test
    fun testIsDirectUrl_standardDomains() {
        assertTrue(WebSearchHelper.isDirectUrl("google.com"))
        assertTrue(WebSearchHelper.isDirectUrl("reddit.com/r/android"))
        assertTrue(WebSearchHelper.isDirectUrl("subdomain.example.co.uk"))
        assertTrue(WebSearchHelper.isDirectUrl("developer.android.com:443"))
    }

    @Test
    fun testIsDirectUrl_modernGtlds() {
        assertTrue(WebSearchHelper.isDirectUrl("portfolio.photography"))
        assertTrue(WebSearchHelper.isDirectUrl("innovate.technology"))
        assertTrue(WebSearchHelper.isDirectUrl("studio.design"))
        assertTrue(WebSearchHelper.isDirectUrl("service.cloud"))
    }

    @Test
    fun testIsDirectUrl_searchQueries_areNotDirectUrls() {
        assertFalse(WebSearchHelper.isDirectUrl("weather in London"))
        assertFalse(WebSearchHelper.isDirectUrl("how to make soup"))
        assertFalse(WebSearchHelper.isDirectUrl("version 1.0.0"))
        assertFalse(WebSearchHelper.isDirectUrl("Dr. Jekyll"))
        assertFalse(WebSearchHelper.isDirectUrl("singleword"))
        assertFalse(WebSearchHelper.isDirectUrl("1.2.3"))
        assertFalse(WebSearchHelper.isDirectUrl(""))
        assertFalse(WebSearchHelper.isDirectUrl("   "))
    }

    @Test
    fun testLaunchBrowserOrWebSearch_fallbackUsesDuckDuckGo() {
        val baseContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val capturedIntents = mutableListOf<android.content.Intent>()
        val throwingWebSearchContext = object : android.content.ContextWrapper(baseContext) {
            override fun startActivity(intent: android.content.Intent) {
                if (intent.action == android.content.Intent.ACTION_WEB_SEARCH) {
                    throw android.content.ActivityNotFoundException("No ACTION_WEB_SEARCH handler")
                }
                capturedIntents.add(intent)
            }
        }

        WebSearchHelper.launchBrowserOrWebSearch(throwingWebSearchContext, "open source launcher")

        assertTrue("Expected fallback ACTION_VIEW intent", capturedIntents.isNotEmpty())
        val fallback = capturedIntents.last()
        org.junit.Assert.assertEquals(android.content.Intent.ACTION_VIEW, fallback.action)
        org.junit.Assert.assertEquals(
            "https://duckduckgo.com/?q=open+source+launcher",
            fallback.dataString
        )
    }
}
