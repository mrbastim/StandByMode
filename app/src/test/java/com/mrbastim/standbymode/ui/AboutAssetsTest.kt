package com.mrbastim.standbymode.ui

import android.content.Context
import android.content.res.Configuration
import org.robolectric.RuntimeEnvironment
import com.mrbastim.standbymode.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class AboutAssetsTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test
    fun bundledMitRetainsBothAuthorsAndFullPermission() {
        val mit = context.assets.open("licenses/MIT.txt").bufferedReader().use { it.readText() }
        assertTrue(mit.contains("Copyright (c) 2026 emretenoz"))
        assertTrue(mit.contains("Copyright (c) 2026 mrbastim (StandByMode modifications)"))
        assertTrue(mit.contains("Permission is hereby granted, free of charge"))
        assertTrue(mit.contains("SOFTWARE."))
    }

    @Test
    fun runtimeNoticesIncludeTransitiveLibrariesAndExcludeTestTools() {
        val notices = context.assets.open("licenses/THIRD_PARTY.txt").bufferedReader().use { it.readText() }
        listOf("com.squareup.okio:okio-jvm:3.4.0", "com.google.guava:listenablefuture:1.0",
            "org.jetbrains.kotlin:kotlin-stdlib:2.0.21", "org.jetbrains:annotations:23.0.0",
            "END OF TERMS AND CONDITIONS").forEach { assertTrue(it, notices.contains(it)) }
        assertFalse(notices.contains("org.robolectric:"))
        assertFalse(notices.contains("junit:junit:"))
    }

    @Test
    fun versionFormatAndLicenseLabelsExistInEverySupportedLocale() {
        listOf("en", "ru", "tr").forEach { language ->
            val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale(language)) }
            val localized = context.createConfigurationContext(configuration)
            val version = localized.getString(R.string.about_version, "9.8.7-test", 42)
            assertTrue(version.contains("9.8.7-test"))
            assertTrue(version.contains("42"))
            assertTrue(localized.getString(R.string.about_mit).contains("MIT"))
            assertTrue(localized.getString(R.string.about_license_scope).isNotBlank())
            val expectedProject = mapOf("en" to "Project", "ru" to "Проект", "tr" to "Proje")
            org.junit.Assert.assertEquals(expectedProject[language], localized.getString(R.string.about_project))
            listOf(R.string.about_back, R.string.about_authors_heading, R.string.about_licenses,
                R.string.about_link_unavailable).forEach { assertTrue(localized.getString(it).isNotBlank()) }
        }
    }
}
