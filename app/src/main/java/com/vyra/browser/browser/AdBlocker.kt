package com.vyra.browser.browser

import android.net.Uri

/**
 * Halka ad/tracker blocker — host matching.
 * Rule list chhoti hai (fast), aur sirf known ad/tracker hosts block karti hai.
 */
object AdBlocker {

    private val blockedHosts = setOf(
        "doubleclick.net", "googleadservices.com", "googlesyndication.com",
        "google-analytics.com", "googletagmanager.com", "adservice.google.com",
        "amazon-adsystem.com", "adnxs.com", "ads.yahoo.com", "criteo.com",
        "criteo.net", "taboola.com", "outbrain.com", "scorecardresearch.com",
        "quantserve.com", "moatads.com", "pubmatic.com", "rubiconproject.com",
        "openx.net", "smartadserver.com", "adcolony.com", "applovin.com",
        "unityads.unity3d.com", "mopub.com", "inmobi.com", "flurry.com",
        "adform.net", "adsrvr.org", "casalemedia.com", "sharethrough.com",
        "zedo.com", "media.net", "propellerads.com", "popads.net",
        "onclickads.net", "adsterra.com", "hilltopads.net", "exoclick.com"
    )

    private val blockedPaths = listOf(
        "/ads/", "/adserver/", "/advert/", "/banner/", "/pagead/",
        "/analytics.js", "/gtag/js", "/collect?", "/beacon?"
    )

    fun shouldBlock(url: String): Boolean {
        if (url.startsWith("data:") || url.startsWith("blob:")) return false

        val host = try {
            Uri.parse(url).host?.lowercase() ?: return false
        } catch (t: Throwable) {
            return false
        }

        if (blockedHosts.any { host == it || host.endsWith(".$it") }) return true
        val path = url.lowercase()
        return blockedPaths.any { path.contains(it) }
    }
}
