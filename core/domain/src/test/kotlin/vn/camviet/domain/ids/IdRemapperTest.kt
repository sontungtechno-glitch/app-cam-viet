package vn.camviet.domain.ids

import org.junit.Assert.assertEquals
import org.junit.Test

class IdRemapperTest {
    private val r = IdRemapper(
        redirects = mapOf("les_a0_001" to "les_a0_010", "les_a0_010" to "les_a0_011"),
        tombstones = setOf("les_a0_099"),
    )

    @Test fun same() = assertEquals(IdRemapper.Result.Same("les_a0_002"), r.resolve("les_a0_002"))
    @Test fun chained() = assertEquals(IdRemapper.Result.Moved("les_a0_001", "les_a0_011"), r.resolve("les_a0_001"))
    @Test fun removed() = assertEquals(IdRemapper.Result.Removed("les_a0_099"), r.resolve("les_a0_099"))

    @Test(expected = IllegalArgumentException::class)
    fun cycle() { IdRemapper(mapOf("a" to "b", "b" to "a"), emptySet()).resolve("a") }
}
