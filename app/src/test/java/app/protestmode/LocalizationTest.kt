package app.protestmode

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.protestmode.setting.BiometricsSetting
import app.protestmode.setting.LockDelaySetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class LocalizationTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun label() = context.getString(R.string.label_location_tracking)

    @Test
    @Config(qualifiers = "en")
    fun english() = assertEquals("Location tracking", label())

    @Test
    @Config(qualifiers = "fr")
    fun french() = assertEquals("Suivi de la position", label())

    @Test
    @Config(qualifiers = "es")
    fun spanish() = assertEquals("Seguimiento de la ubicación", label())

    @Test
    @Config(qualifiers = "it")
    fun italian() = assertEquals("Tracciamento della posizione", label())

    @Test
    @Config(qualifiers = "de")
    fun unsupportedLanguageFallsBackToEnglish() = assertEquals("Location tracking", label())

    private fun appName() = context.getString(R.string.app_name)

    @Test
    @Config(qualifiers = "en")
    fun englishAppName() = assertEquals("Protest Mode", appName())

    @Test
    @Config(qualifiers = "fr")
    fun frenchAppName() = assertEquals("Mode Manif", appName())

    @Test
    @Config(qualifiers = "es")
    fun spanishAppName() = assertEquals("Modo Mani", appName())

    @Test
    @Config(qualifiers = "b+es+419")
    fun latinAmericanSpanishAppName() = assertEquals("Modo Protesta", appName())

    @Test
    @Config(qualifiers = "b+es+419")
    fun latinAmericanSpanishKeepsTheSpanishStrings() = assertEquals("Seguimiento de la ubicación", label())

    private fun lockdown() = BiometricsSetting.USE_LOCKDOWN.instruction.resolve(context.resources)

    @Test
    @Config(qualifiers = "fr-rCA", sdk = [35])
    fun canadianFrenchNamesTheLockdownButtonItsOwnWay() {
        assertEquals("Mode Manif", appName())
        assertTrue(lockdown(), lockdown().contains("« Verrouillage »"))
    }

    // The names come from AOSP for each version: Android 9 to 12L say "Verrouillé".
    @Test
    @Config(qualifiers = "fr", sdk = [30])
    fun frenchNamesTheLockdownButtonVerrouilleOnAndroid11() =
        assertTrue(lockdown(), lockdown().contains("« Verrouillé »"))

    @Test
    @Config(qualifiers = "fr", sdk = [33])
    fun frenchNamesTheLockdownButtonVerrouillerFromAndroid13() =
        assertTrue(lockdown(), lockdown().contains("« Verrouiller »"))

    @Test
    @Config(qualifiers = "es", sdk = [29])
    fun spanishNamesTheLockdownButtonByVersion() = assertTrue(lockdown(), lockdown().contains("«Bloqueo seguro»"))

    @Test
    @Config(qualifiers = "en", sdk = [28])
    fun englishNamesTheScreenTimeoutSleepUpToAndroid9() =
        assertTrue(LockDelaySetting.instruction.resolve(context.resources).startsWith("Shorten “Sleep”"))

    @Test
    @Config(qualifiers = "en", sdk = [35])
    fun englishQuotesEveryNameOfTheLockDelay() = assertEquals(
        "Shorten “Screen timeout”\nSet “Lock after screen timeout” to “Immediately”\n" +
            "Turn on “Power button instantly locks”",
        LockDelaySetting.instruction.resolve(context.resources)
    )

    @Test
    @Config(qualifiers = "it")
    fun italianAppName() = assertEquals("Modalità Manifestazione", appName())
}
