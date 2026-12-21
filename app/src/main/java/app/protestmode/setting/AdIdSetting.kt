package app.protestmode.setting

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import app.protestmode.R

/**
 * The advertising ID belongs to Google Play services. Reading it needs Google's library or the AD_ID
 * permission, both ruled out: the row stays to check until the user confirms it for the session.
 */
object AdIdSetting : Setting {
    /** Must stay in sync with the <queries> block of the manifest. */
    internal const val GOOGLE_PLAY_SERVICES = "com.google.android.gms"

    override val id = SettingId.AD_ID
    override val titleRes = R.string.setting_ad_id
    override val iconRes = R.drawable.ic_ad_id
    override val whyRes = R.string.why_ad_id
    override val actionRes = R.string.target_remove
    override val instruction = TextRes(
        R.string.instruction_ad_id,
        listOf(
            R.string.sys_delete_ad_id,
            R.string.sys_google,
            R.string.sys_all_services,
            R.string.sys_privacy_security,
            R.string.sys_ads
        )
    )

    override fun isAvailable(context: Context) = try {
        context.packageManager.getApplicationInfo(GOOGLE_PLAY_SERVICES, 0).enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    // Never readable: the list states the risk itself rather than the generic "cannot read".
    override fun read(probe: Probe) = Reading(SettingState.UNKNOWN, guidance = Guidance(instruction, whyRes))

    // The older ADS_PRIVACY screen of Google Play services has no delete option: it is not offered.
    override fun guideIntents(context: Context): List<Intent> =
        listOf(Intent(HiddenActions.ADS_IDENTITY).setPackage(GOOGLE_PLAY_SERVICES), Intent(Settings.ACTION_SETTINGS))
}
