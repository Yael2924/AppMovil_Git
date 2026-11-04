
package com.example.logingithub

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

@Composable
fun BannerAd(
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->

            AdView(context).apply {

                // ID de banner de prueba de Google
                adUnitId =
                    "ca-app-pub-3940256099942544/9214589741"

                // Tamaño estándar del banner
                setAdSize(AdSize.BANNER)

                // Solicitar anuncio de prueba
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}
