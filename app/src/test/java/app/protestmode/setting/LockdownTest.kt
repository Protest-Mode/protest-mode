package app.protestmode.setting

import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.protestmode.setting.BiometricsSetting.Lockdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager

@RunWith(AndroidJUnit4::class)
class LockdownTest {
    private val on = SettingState.ON

    private fun lockdown(sdk: Int, screenLock: SettingState, inPowerMenu: Int?, vendor: Boolean = false) =
        BiometricsSetting.lockdownFor(sdk, screenLock, inPowerMenu, vendor)

    @Test
    fun lockdownNeedsAndroid9AndASecureLockScreen() {
        assertEquals(Lockdown.ABSENT, lockdown(Build.VERSION_CODES.O_MR1, on, 1))
        assertEquals(Lockdown.ABSENT, lockdown(Build.VERSION_CODES.S, SettingState.OFF, null))
        assertEquals(Lockdown.ABSENT, lockdown(Build.VERSION_CODES.S, SettingState.UNKNOWN, null))
    }

    @Test
    fun android9To11OnlyOfferItOnceShownInThePowerMenu() {
        assertEquals(Lockdown.AVAILABLE, lockdown(Build.VERSION_CODES.P, on, 1))
        assertEquals(Lockdown.HIDDEN, lockdown(Build.VERSION_CODES.R, on, 0))
        assertEquals(Lockdown.HIDDEN, lockdown(Build.VERSION_CODES.R, on, null))
    }

    @Test
    fun android12AlwaysOffersIt() {
        assertEquals(Lockdown.AVAILABLE, lockdown(Build.VERSION_CODES.S, on, null))
        assertEquals(Lockdown.AVAILABLE, lockdown(Build.VERSION_CODES.BAKLAVA, on, 0))
    }

    @Test
    fun vendorSkinsOnlyOfferItWhenTheyShowIt() {
        assertEquals(Lockdown.ABSENT, lockdown(Build.VERSION_CODES.UPSIDE_DOWN_CAKE, on, null, vendor = true))
        assertEquals(Lockdown.ABSENT, lockdown(Build.VERSION_CODES.R, on, 0, vendor = true))
        assertEquals(Lockdown.AVAILABLE, lockdown(Build.VERSION_CODES.UPSIDE_DOWN_CAKE, on, 1, vendor = true))
    }

    @Test
    fun theLockdownOptionMovedFromSecurityToDisplay() {
        assertEquals(
            Settings.ACTION_SECURITY_SETTINGS,
            BiometricsSetting.lockScreenPreferences(Build.VERSION_CODES.P).first()
        )
        assertEquals(
            Settings.ACTION_DISPLAY_SETTINGS,
            BiometricsSetting.lockScreenPreferences(Build.VERSION_CODES.Q).first()
        )
        assertEquals(
            Settings.ACTION_DISPLAY_SETTINGS,
            BiometricsSetting.lockScreenPreferences(Build.VERSION_CODES.R).first()
        )
    }

    private fun enroll(secure: Boolean) {
        Shadow.extract<ShadowBiometricManager>(context.getSystemService(BiometricManager::class.java))
            .setCanAuthenticate(true)
        shadowOf(context.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(secure)
    }

    @Test
    @Config(sdk = [33])
    fun enrolledBiometricsWaitForTheLockdownGestureToBeConfirmed() {
        enroll(secure = true)
        val reading = BiometricsSetting.read(Probe(context))
        assertEquals(SettingState.UNKNOWN, reading.state)
        assertEquals(BiometricsSetting.USE_LOCKDOWN, reading.guidance)
        assertEquals("lockdown", reading.confirmationKey)
    }

    @Test
    @Config(sdk = [30])
    fun aHiddenLockdownOptionIsToTurnOn() {
        enroll(secure = true)
        Settings.Secure.putInt(context.contentResolver, "lockdown_in_power_menu", 0)
        val reading = BiometricsSetting.read(Probe(context))
        assertEquals(SettingState.ON, reading.state)
        assertEquals(BiometricsSetting.SHOW_LOCKDOWN, reading.guidance)
        assertEquals(Settings.ACTION_DISPLAY_SETTINGS, BiometricsSetting.guideActions().first())

        Settings.Secure.putInt(context.contentResolver, "lockdown_in_power_menu", 1)
        assertEquals(SettingState.UNKNOWN, BiometricsSetting.state(context))
    }

    @Test
    @Config(sdk = [33])
    fun withoutScreenLockBiometricsAreStillToRemove() {
        enroll(secure = false)
        val reading = BiometricsSetting.read(Probe(context))
        assertEquals(SettingState.ON, reading.state)
        assertNull(reading.guidance)
    }
}
