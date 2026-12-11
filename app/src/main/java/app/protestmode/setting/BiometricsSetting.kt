package app.protestmode.setting

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.provider.Settings
import app.protestmode.R

/**
 * Some vendor face unlocks of the "convenience" class are not declared to Android and stay invisible.
 * When Lockdown is offered, using it replaces removing biometrics: the row then waits for the user to confirm
 * that they know the gesture, a confirmation kept across launches.
 */
object BiometricsSetting : Setting {
    override val id = SettingId.BIOMETRICS
    override val titleRes = R.string.setting_biometrics
    override val iconRes = R.drawable.ic_fingerprint
    override val whyRes = R.string.why_biometrics
    override val actionRes = R.string.target_remove
    override val instruction = TextRes(R.string.instruction_biometrics)
    override val onLabelRes = R.string.state_enrolled
    override val offLabelRes = R.string.state_none
    override val observedUris = listOf(secureUri(HiddenKeys.LOCKDOWN_IN_POWER_MENU))

    override fun isAvailable(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        biometricStatus(context).let { it != null && it != BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE }
    } else {
        legacyFingerprint(context, "isHardwareDetected") == true
    }

    override fun read(probe: Probe): Reading {
        val context = probe.context
        val enrolled =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                when (biometricStatus(context)) {
                    BiometricManager.BIOMETRIC_SUCCESS -> SettingState.ON
                    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> SettingState.OFF
                    else -> SettingState.UNKNOWN
                }
            } else {
                legacyFingerprint(context, "hasEnrolledFingerprints").toSettingState()
            }
        if (enrolled != SettingState.ON) return Reading(enrolled)
        return when (lockdown(context, probe.screenLock)) {
            Lockdown.AVAILABLE -> Reading(SettingState.UNKNOWN, confirmationKey = LOCKDOWN_KEY, guidance = USE_LOCKDOWN)
            Lockdown.HIDDEN -> Reading(SettingState.ON, guidance = SHOW_LOCKDOWN)
            Lockdown.ABSENT -> Reading(SettingState.ON)
        }
    }

    override fun guideIntents(context: Context): List<Intent> =
        if (lockdown(context, ScreenLockSetting.readScreenLock(context)) == Lockdown.HIDDEN) {
            lockScreenPreferences(Build.VERSION.SDK_INT).map(::Intent)
        } else {
            listOf(Intent(HiddenActions.FINGERPRINT), Intent(Settings.ACTION_SECURITY_SETTINGS))
        }

    internal enum class Lockdown { AVAILABLE, HIDDEN, ABSENT }

    /** "Show lockdown option" sits in the lock screen preferences: under Security on API 28, Display on 29-30. */
    internal fun lockScreenPreferences(sdk: Int): List<String> = if (sdk >= Build.VERSION_CODES.Q) {
        listOf(Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SECURITY_SETTINGS)
    } else {
        listOf(Settings.ACTION_SECURITY_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS)
    }

    /**
     * Lockdown (power menu, API 28+) blocks biometric unlock until the code is entered. AOSP SystemUI only offers
     * it with a secure lock screen; on API 28-30 it also needs "Show lockdown option" (LOCKDOWN_IN_POWER_MENU).
     * Vendor skins drop or move it (OxygenOS 14 has none, One UI up to 8.0 hides it behind its own option): there,
     * it is only offered when that key says so, otherwise removing biometrics stays the advice.
     */
    internal fun lockdownFor(sdk: Int, screenLock: SettingState, inPowerMenu: Int?, vendor: Boolean): Lockdown = when {
        sdk < Build.VERSION_CODES.P || screenLock != SettingState.ON -> Lockdown.ABSENT
        inPowerMenu == 1 -> Lockdown.AVAILABLE
        vendor -> Lockdown.ABSENT
        sdk >= Build.VERSION_CODES.S -> Lockdown.AVAILABLE
        else -> Lockdown.HIDDEN
    }

    private fun lockdown(context: Context, screenLock: SettingState): Lockdown {
        val vendor = VendorSkin.matches()
        val inPowerMenu =
            if (vendor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                SettingsReader.secure(context.contentResolver, HiddenKeys.LOCKDOWN_IN_POWER_MENU)
            } else {
                null
            }
        return lockdownFor(Build.VERSION.SDK_INT, screenLock, inPowerMenu, vendor)
    }

    private const val LOCKDOWN_KEY = "lockdown"

    internal val USE_LOCKDOWN =
        Guidance(
            instruction = TextRes(R.string.instruction_lockdown, listOf(R.string.aosp_lockdown)),
            whyRes = R.string.why_lockdown,
            unknownLabelRes = R.string.state_lockdown_available,
            confirmRes = R.string.action_understood,
            confirmedLabel = TextRes(R.string.state_lockdown_confirmed, listOf(R.string.aosp_lockdown)),
            opensSettings = false
        )

    internal val SHOW_LOCKDOWN =
        Guidance(
            instruction = TextRes(R.string.instruction_lockdown_option, listOf(R.string.aosp_lockdown_option)),
            whyRes = R.string.why_biometrics,
            actionRes = R.string.target_secure
        )

    // BiometricManager.canAuthenticate(int) appears in API 30; API 29 only offers the strong-only variant.
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun biometricStatus(context: Context): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val manager = context.getSystemService(BiometricManager::class.java) ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            } else {
                manager.canAuthenticate()
            }
        } catch (_: SecurityException) {
            null
        }
    }

    // FingerprintManager is absent from the SDK 37 stubs but public on the API 23-28 devices that use
    // this branch, so its methods are called by reflection.
    private fun legacyFingerprint(context: Context, method: String): Boolean? {
        val manager = context.getSystemService("fingerprint") ?: return null
        return try {
            manager.javaClass.getMethod(method).invoke(manager) as? Boolean
        } catch (_: ReflectiveOperationException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }
}
