package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.i18n.AppStrings
import com.example.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Manbaul Khairath", appName)
    }

    @Test
    fun `bilingual strings resolve Arabic header and Tamil English labels`() {
        val ta = AppStrings(AppLanguage.TAMIL)
        val en = AppStrings(AppLanguage.ENGLISH)
        assertEquals("المدرسة المنبع الخيرات", ta.arabicTitle)
        assertEquals("المدرسة المنبع الخيرات", en.arabicTitle)
        assertEquals("மன்பஉல் கைராத் இஸ்லாமியக் கல்லூரி", ta.collegeName)
        assertEquals("Manbaul Khairath Islamic College", en.collegeName)
    }
}
