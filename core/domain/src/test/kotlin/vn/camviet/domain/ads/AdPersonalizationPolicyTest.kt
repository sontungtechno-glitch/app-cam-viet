package vn.camviet.domain.ads

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.camviet.domain.ads.AdPersonalizationPolicy.Treatment.NON_PERSONALIZED
import vn.camviet.domain.ads.AdPersonalizationPolicy.Treatment.STANDARD

class AdPersonalizationPolicyTest {
    private fun d(gdpr: Boolean?, c: String?) = AdPersonalizationPolicy.decide(gdpr, c)

    @Test fun `gdpr region is non personalized`() {
        assertEquals(NON_PERSONALIZED, d(true, "KH"))
        assertEquals(NON_PERSONALIZED, d(null, "de"))
        assertEquals(NON_PERSONALIZED, d(null, "GB"))
    }

    @Test fun `vietnam is always non personalized`() {
        assertEquals(NON_PERSONALIZED, d(false, "VN"))
        assertEquals(NON_PERSONALIZED, d(null, "vn"))
    }

    @Test fun `cambodia and others follow consent`() {
        assertEquals(STANDARD, d(false, "KH"))
        assertEquals(STANDARD, d(null, "US"))
    }

    @Test fun `unknown everything is conservative`() = assertEquals(NON_PERSONALIZED, d(null, null))
}
