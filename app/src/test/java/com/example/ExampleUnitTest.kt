package com.example

import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import com.example.model.AttendanceStatus
import com.example.model.FeeStatus
import com.example.model.MadrasaSection
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `bilingual strings resolve Arabic header and Tamil English labels`() {
        val ta = AppStrings(AppLanguage.TAMIL)
        val en = AppStrings(AppLanguage.ENGLISH)
        assertEquals("المدرسة المنبع الخيرات", ta.arabicTitle)
        assertEquals("المدرسة المنبع الخيرات", en.arabicTitle)
        assertEquals("மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி", ta.collegeName)
        assertEquals("Manbaul Khairath Islamic College", en.collegeName)
    }

    @Test
    fun `enum safe parsers fall back cleanly on unknown values`() {
        assertEquals(AttendanceStatus.PRESENT, AttendanceStatus.safeValueOf("UNKNOWN"))
        assertEquals(AttendanceStatus.ABSENT, AttendanceStatus.safeValueOf("ABSENT"))
        assertEquals(MadrasaSection.HIFZ, MadrasaSection.safeValueOf("LEGACY"))
        assertEquals(FeeStatus.PENDING, FeeStatus.safeValueOf(null))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
    }
}
