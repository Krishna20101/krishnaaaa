package com.vyra.browser.ads

import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.vyra.browser.BuildConfig

/**
 * Banner ad. IDs BuildConfig se aate hain (GitHub Secrets / gradle se badlo).
 * Default me Google ke TEST ids hain — live ads nahi.
 */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        factory = { context ->
            FrameLayout(context).apply {
                val adView = AdView(context)
                adView.setAdSize(AdSize.BANNER)
                adView.adUnitId = BuildConfig.ADMOB_BANNER_ID
                addView(adView)
                adView.loadAd(AdRequest.Builder().build())
            }
        }
    )
}
