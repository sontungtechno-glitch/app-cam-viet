package vn.camviet.ads

import android.app.Activity
import android.content.Context
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Ads entry point (ADS_CONSENT_REVIEW.md §3, P-008). Never blocks learning:
 * every failure leaves the app fully usable without ads.
 * Ad formats (banner/rewarded/interstitial) are added in Phase 5 (T5-01).
 */
class AdsGateway(
    private val appContext: Context,
    private val admobAppId: String,
    private val scope: CoroutineScope,
) {
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)
    private val initStarted = AtomicBoolean(false)
    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds

    /** Call from the Home screen only (never over lesson/listening/quiz screens). */
    fun gatherConsent(activity: Activity) {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ -> initIfAllowed() }
        }, { _ ->
            // Offline or error: use the stored consent state.
            initIfAllowed()
        })
        // Consent from a previous session lets ads start right away.
        initIfAllowed()
    }

    /** Settings › Privacy options button is shown only when this is true. */
    val privacyOptionsRequired: Boolean
        get() = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) =
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> initIfAllowed() }

    private fun initIfAllowed() {
        if (!consent.canRequestAds()) return
        if (!initStarted.compareAndSet(false, true)) { _canRequestAds.value = true; return }
        scope.launch(Dispatchers.IO) {
            val requestConfiguration = RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_T)
                .build()
            MobileAds.initialize(
                appContext,
                InitializationConfig.Builder(admobAppId).setRequestConfiguration(requestConfiguration).build(),
            ) { _canRequestAds.value = true }
        }
    }
}
