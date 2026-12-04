package vn.camviet.domain.ads

/**
 * P-010 / P-012: the app has users aged 13–15 and never asks age (D-013), so
 * personalized ads are switched off wherever a minor's consent may be invalid:
 * GDPR region (EEA, UK, Switzerland) and Vietnam. Elsewhere UMP decides.
 */
object AdPersonalizationPolicy {
    enum class Treatment { STANDARD, NON_PERSONALIZED }

    /** EEA (EU 27 + IS, LI, NO), UK, CH: fallback when UMP has not stored IABTCF_gdprApplies yet. */
    val GDPR_COUNTRIES = setOf(
        "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT", "LV", "LT",
        "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE", "IS", "LI", "NO", "GB", "CH",
    )

    /** Countries where all users get non-personalized ads regardless of consent. */
    val ALWAYS_NON_PERSONALIZED = setOf("VN")

    /**
     * @param gdprApplies IABTCF_gdprApplies written by UMP (null if unknown).
     * @param countryIso best offline guess, e.g. SIM country, then network country, then locale (no permission needed).
     */
    fun decide(gdprApplies: Boolean?, countryIso: String?): Treatment {
        val country = countryIso?.trim()?.uppercase()
        return when {
            gdprApplies == true -> Treatment.NON_PERSONALIZED
            country != null && country in ALWAYS_NON_PERSONALIZED -> Treatment.NON_PERSONALIZED
            gdprApplies == null && country != null && country in GDPR_COUNTRIES -> Treatment.NON_PERSONALIZED
            // Unknown country and unknown GDPR status: be conservative.
            gdprApplies == null && country.isNullOrEmpty() -> Treatment.NON_PERSONALIZED
            else -> Treatment.STANDARD
        }
    }
}
