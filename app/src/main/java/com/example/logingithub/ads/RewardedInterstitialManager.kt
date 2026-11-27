package com.example.logingithub.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAdEventCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig

class RewardedInterstitialManager(
    private val context: Context
) {

    companion object {
        private const val TAG = "RewardedInterstitial"

        // ⚠️ ID de prueba oficial de Google para Rewarded Interstitial.
        // Antes de publicar, reemplázalo por tu ID real de AdMob.
        private const val AD_UNIT_ID =
            "ca-app-pub-1561487144196279/1313158536"

        // App ID de prueba (debe coincidir con el del AndroidManifest)
        private const val APP_ID =
            "ca-app-pub-1561487144196279~8494487478"
    }

    private var isInitialized = false
    private var loadedAd: RewardedInterstitialAd? = null

    /**
     * Inicializa el SDK. Se debe llamar una sola vez.
     * Next-Gen exige que se ejecute fuera del hilo principal.
     */
    suspend fun initialize() {
        if (isInitialized) return
        withContext(Dispatchers.IO) {
            MobileAds.initialize(
                context,
                InitializationConfig.Builder(APP_ID).build()
            ) { /* initializationStatus -> 可选：处理初始化结果 */ }
        }
        isInitialized = true
        Log.d(TAG, "SDK inicializado")
    }

    /**
     * Carga un anuncio. Devuelve true si se cargó correctamente.
     * No lanza excepción si falla: devuelve false para que la UI
     * pueda seguir funcionando sin bloquearse.
     */
    suspend fun loadAd(): Boolean {
        if (!isInitialized) initialize()

        loadedAd?.let {
            Log.d(TAG, "Ya hay un anuncio cargado en memoria")
            return true
        }

        return suspendCancellableCoroutine { continuation ->
            RewardedInterstitialAd.load(
                AdRequest.Builder(AD_UNIT_ID).build(),
                object : AdLoadCallback<RewardedInterstitialAd> {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        loadedAd = ad
                        Log.d(TAG, "Anuncio cargado correctamente")
                        if (continuation.isActive) continuation.resume(true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.e(TAG, "Error al cargar: ${error.message}")
                        loadedAd = null
                        if (continuation.isActive) continuation.resume(false)
                    }
                }
            )
        }
    }

    /**
     * Muestra el anuncio cargado.
     *
     * @param activity Activity necesaria para el contexto de pantalla completa.
     * @param onRewardEarned SOLO se ejecuta si el usuario completó el anuncio.
     * @param onDismissed Se ejecuta siempre al cerrarse (con o sin recompensa).
     * @return true si se pudo mostrar; false si no había anuncio disponible.
     */
    fun showAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onDismissed: () -> Unit
    ): Boolean {
        val ad = loadedAd ?: run {
            Log.e(TAG, "No hay anuncio cargado para mostrar")
            return false
        }

        ad.adEventCallback = object : RewardedInterstitialAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Anuncio mostrado en pantalla completa")
            }

            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Anuncio cerrado")
                loadedAd = null
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {
                Log.e(TAG, "Error al mostrar: ${error.message}")
                loadedAd = null
                onDismissed()
            }

            override fun onAdImpression() {
                Log.d(TAG, "Impresión registrada")
            }

            override fun onAdClicked() {
                Log.d(TAG, "Click registrado")
            }
        }

        ad.show(activity) { rewardItem ->
            // ⚠️ Este callback SOLO se dispara cuando el usuario
            // completó el anuncio y ganó la recompensa.
            Log.d(TAG, "Recompensa obtenida: ${rewardItem.amount} ${rewardItem.type}")
            onRewardEarned()
        }

        return true
    }

    /**
     * Limpieza opcional al cerrar sesión o salir de la pantalla.
     */
    fun clear() {
        loadedAd = null
    }
}