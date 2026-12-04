package com.maximasoft.luminareef.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.maximasoft.luminareef.BuildConfig
import com.maximasoft.luminareef.di.AppScope
import com.maximasoft.luminareef.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AdMob, following Play's policies and the app's own promises:
 * - consent first (UMP), ads only after it allows requests;
 * - banners only on menu screens; never while watching, sleeping, focusing or breathing;
 * - interstitials only at natural breaks (saving a tank), at most once every 4 minutes and
 *   never in the first 90 seconds of a session;
 * - rewarded ads are always the user's choice.
 */
@Singleton
class AdsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    settings: SettingsRepository,
    @AppScope private val scope: CoroutineScope,
) {
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val initialized = AtomicBoolean(false)
    private val _canRequest = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequest.asStateFlow()

    val adFree: StateFlow<Boolean> = settings.entitlements.map { it.adFree() }
        .stateIn(scope, SharingStarted.Eagerly, false)

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var lastInterstitial = 0L
    private val sessionStart = SystemClock.elapsedRealtime()

    val privacyOptionsRequired: Boolean
        get() = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /** Call from the first activity: shows the consent form if needed, then starts the SDK. */
    fun gatherConsent(activity: Activity) {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ -> afterConsent() }
        }, { _ -> afterConsent() })
        if (consent.canRequestAds()) afterConsent()
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
    }

    private fun afterConsent() {
        if (!consent.canRequestAds()) return
        _canRequest.value = true
        if (!initialized.getAndSet(true)) {
            scope.launch(Dispatchers.IO) {
                MobileAds.initialize(context) {}
                launch(Dispatchers.Main) { preload() }
            }
        }
    }

    private fun preload() {
        loadRewarded()
        if (!adFree.value) loadInterstitial()
    }

    private fun loadInterstitial() {
        if (!_canRequest.value || interstitial != null) return
        InterstitialAd.load(context, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
            override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null }
        })
    }

    private fun loadRewarded() {
        if (!_canRequest.value || rewarded != null) return
        RewardedAd.load(context, BuildConfig.AD_REWARDED, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { rewarded = ad; _rewardedReady.value = true }
            override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null; _rewardedReady.value = false }
        })
    }

    /** Natural break (e.g. a tank was saved). Shows an interstitial only if every rule allows it. */
    fun onNaturalBreak(activity: Activity, then: () -> Unit) {
        val now = SystemClock.elapsedRealtime()
        val ad = interstitial
        val allowed = !adFree.value && _canRequest.value && ad != null &&
            now - sessionStart > 90_000 && (lastInterstitial == 0L || now - lastInterstitial > 240_000)
        if (!allowed || ad == null) { then(); loadInterstitial(); return }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { interstitial = null; loadInterstitial(); then() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { interstitial = null; loadInterstitial(); then() }
        }
        lastInterstitial = now
        ad.show(activity)
    }

    /** User-initiated rewarded ad. [onReward] runs only if the reward was earned. */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewarded
        if (ad == null) { onUnavailable(); loadRewarded(); return }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null; _rewardedReady.value = false; loadRewarded()
                if (earned) onReward()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null; _rewardedReady.value = false; loadRewarded(); onUnavailable()
            }
        }
        ad.show(activity) { earned = true }
    }
}
