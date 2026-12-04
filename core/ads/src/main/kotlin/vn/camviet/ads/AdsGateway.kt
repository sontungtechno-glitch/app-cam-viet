package vn.camviet.ads

import android.app.Activity
import android.content.Context
import android.telephony.TelephonyManager
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AgeRestrictedTreatment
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
import vn.camviet.domain.ads.AdPersonalizationPolicy
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Ads entry point (ADS_CONSENT_REVIEW.md §3, P-008, P-010, P-012). Never blocks learning:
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

    /** P-010 / P-012: non-personalized in EEA/UK/CH and Vietnam (users 13–15, age never asked). */
    fun treatment(): AdPersonalizationPolicy.Treatment =
        AdPersonalizationPolicy.decide(gdprApplies(), countryIso())

    private fun requestConfiguration(): RequestConfiguration {
        val builder = RequestConfiguration.Builder()
            // P-012: G matches the app's expected IARC "Everyone" rating.
            .setMaxAdContentRating(RequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_G)
        if (treatment() == AdPersonalizationPolicy.Treatment.NON_PERSONALIZED) {
            // Teen treatment: no personalized ads or remarketing, teen ad-serving protections.
            builder.setAgeRestrictedTreatment(AgeRestrictedTreatment.TEEN)
        }
        return builder.build()
    }

    private fun initIfAllowed() {
        if (!consent.canRequestAds()) return
        if (!initStarted.compareAndSet(false, true)) {
            // Region may only be known after the consent update: refresh the configuration.
            if (_canRequestAds.value) MobileAds.setRequestConfiguration(requestConfiguration())
            return
        }
        scope.launch(Dispatchers.IO) {
            MobileAds.initialize(
                appContext,
                InitializationConfig.Builder(admobAppId).setRequestConfiguration(requestConfiguration()).build(),
            ) { _canRequestAds.value = true }
        }
    }

    /** IABTCF_gdprApplies stored by UMP in the default SharedPreferences (1 = applies). */
    private fun gdprApplies(): Boolean? {
        val prefs = appContext.getSharedPreferences(appContext.packageName + "_preferences", Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_GDPR_APPLIES)) return null
        return runCatching { prefs.getInt(KEY_GDPR_APPLIES, 0) == 1 }
            .getOrElse { prefs.getString(KEY_GDPR_APPLIES, null) == "1" }
    }

    /** SIM country, then network country, then locale. No permission needed. */
    private fun countryIso(): String? {
        val tm = appContext.getSystemService(TelephonyManager::class.java)
        return listOf(tm?.simCountryIso, tm?.networkCountryIso, Locale.getDefault().country)
            .firstOrNull { !it.isNullOrBlank() }
    }

    private companion object {
        const val KEY_GDPR_APPLIES = "IABTCF_gdprApplies"
    }
}
