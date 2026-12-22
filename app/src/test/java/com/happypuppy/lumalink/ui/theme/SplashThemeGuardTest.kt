package com.happypuppy.lumalink.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SplashThemeGuardTest {

    private fun assertStartingThemeBranding(themesPath: String) {
        val themesFile = File(themesPath)
        assertTrue("Missing ${themesFile.path}", themesFile.isFile)

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(themesFile)
        val styles = doc.getElementsByTagName("style")
        var startingStyle: Element? = null
        for (i in 0 until styles.length) {
            val style = styles.item(i) as Element
            if (style.getAttribute("name") == "Theme.LumaLink.Starting") {
                startingStyle = style
                break
            }
        }
        assertNotNull("Theme.LumaLink.Starting missing from $themesPath", startingStyle)

        val items = startingStyle!!.getElementsByTagName("item")
        var brandingValue: String? = null
        for (i in 0 until items.length) {
            val item = items.item(i) as Element
            if (item.getAttribute("name") == "android:windowSplashScreenBrandingImage") {
                brandingValue = item.textContent.trim()
                break
            }
        }
        assertEquals("@drawable/splash_branding_happy_puppy", brandingValue)
    }

    @Test
    fun startingTheme_lightAndNight_setWindowSplashScreenBrandingImage() {
        assertStartingThemeBranding("src/main/res/values/themes.xml")
        assertStartingThemeBranding("src/main/res/values-night/themes.xml")
    }

    @Test
    fun splashBrandingWebpAssets_existInBothXxxhdpiAndNightXxxhdpi() {
        val lightBranding = File("src/main/res/drawable-xxxhdpi/splash_branding_happy_puppy.webp")
        val darkBranding = File("src/main/res/drawable-night-xxxhdpi/splash_branding_happy_puppy.webp")
        assertTrue("Missing or empty ${lightBranding.path}", lightBranding.isFile && lightBranding.length() > 0L)
        assertTrue("Missing or empty ${darkBranding.path}", darkBranding.isFile && darkBranding.length() > 0L)
    }

    @Test
    fun androidManifest_hasNoInternetPermission() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(
            "Luma Link must stay 100% offline with zero INTERNET permission",
            "android.permission.INTERNET" !in manifest,
        )
    }
}
