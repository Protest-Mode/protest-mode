package app.protestmode.setting

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.protestmode.R

enum class SettingState { ON, OFF, UNKNOWN }

enum class SettingCategory { TRACKING, SECURITY, ANONYMITY }

enum class RiskLevel { CRITICAL, HIGH, MODERATE }

enum class ExposureLabel { DEVICE_ACCESS, LOCATION_TRACKING, FINGERPRINTING, ACTIVITY_HISTORY }

private typealias L = ExposureLabel

/** Declaration order is the display order of the list. */
enum class SettingId(
    val category: SettingCategory,
    val risk: RiskLevel,
    val labels: Set<ExposureLabel>,
    val desiredEnabled: Boolean = false
) {
    AIRPLANE(
        SettingCategory.TRACKING,
        RiskLevel.CRITICAL,
        setOf(L.LOCATION_TRACKING, L.FINGERPRINTING),
        desiredEnabled = true
    ),
    LOCATION(SettingCategory.TRACKING, RiskLevel.CRITICAL, setOf(L.LOCATION_TRACKING, L.ACTIVITY_HISTORY)),
    WIFI(SettingCategory.TRACKING, RiskLevel.HIGH, setOf(L.LOCATION_TRACKING, L.FINGERPRINTING)),
    BLUETOOTH(SettingCategory.TRACKING, RiskLevel.HIGH, setOf(L.LOCATION_TRACKING, L.FINGERPRINTING)),
    WIFI_SCAN(SettingCategory.TRACKING, RiskLevel.HIGH, setOf(L.LOCATION_TRACKING, L.ACTIVITY_HISTORY)),
    HOTSPOT(SettingCategory.TRACKING, RiskLevel.HIGH, setOf(L.LOCATION_TRACKING, L.FINGERPRINTING)),

    MOBILE_DATA(SettingCategory.TRACKING, RiskLevel.MODERATE, setOf(L.ACTIVITY_HISTORY)),
    BLE_SCAN(SettingCategory.TRACKING, RiskLevel.MODERATE, setOf(L.LOCATION_TRACKING, L.ACTIVITY_HISTORY)),
    NFC(SettingCategory.TRACKING, RiskLevel.MODERATE, setOf(L.FINGERPRINTING)),
    UWB(SettingCategory.TRACKING, RiskLevel.MODERATE, setOf(L.LOCATION_TRACKING)),
    SCREEN_LOCK(SettingCategory.SECURITY, RiskLevel.CRITICAL, setOf(L.DEVICE_ACCESS), desiredEnabled = true),
    ENCRYPTION(SettingCategory.SECURITY, RiskLevel.CRITICAL, setOf(L.DEVICE_ACCESS), desiredEnabled = true),
    DEVELOPER_OPTIONS(SettingCategory.SECURITY, RiskLevel.CRITICAL, setOf(L.DEVICE_ACCESS)),
    LOCKSCREEN_NOTIFICATIONS(SettingCategory.SECURITY, RiskLevel.HIGH, setOf(L.DEVICE_ACCESS)),
    SECURITY_PATCH(SettingCategory.SECURITY, RiskLevel.HIGH, setOf(L.DEVICE_ACCESS), desiredEnabled = true),
    BIOMETRICS(SettingCategory.SECURITY, RiskLevel.MODERATE, setOf(L.DEVICE_ACCESS)),
    LOCK_DELAY(SettingCategory.SECURITY, RiskLevel.MODERATE, setOf(L.DEVICE_ACCESS)),
    ADVANCED_PROTECTION(
        SettingCategory.SECURITY,
        RiskLevel.MODERATE,
        setOf(L.DEVICE_ACCESS, L.FINGERPRINTING),
        desiredEnabled = true
    ),
    DEVICE_NAME(SettingCategory.ANONYMITY, RiskLevel.HIGH, setOf(L.FINGERPRINTING)),
    VOICE_ASSISTANT(SettingCategory.ANONYMITY, RiskLevel.MODERATE, setOf(L.ACTIVITY_HISTORY)),
    AD_ID(SettingCategory.ANONYMITY, RiskLevel.MODERATE, setOf(L.FINGERPRINTING, L.ACTIVITY_HISTORY))
}

val SettingId.protectiveState: SettingState get() = if (desiredEnabled) SettingState.ON else SettingState.OFF

fun SettingId.isSatisfiedBy(state: SettingState) = state == protectiveState

data class Reading(
    val state: SettingState,
    val detail: String? = null,
    /** A manual confirmation is dropped as soon as this value changes. Null means that nothing can be compared. */
    val confirmationKey: String? = null,
    /** Replaces the setting's own texts when the advice depends on the phone. */
    val guidance: Guidance? = null
)

/**
 * A string resource whose %1$s, %2$s… are filled with other string resources: the names Android gives to
 * its settings (aosp_*, generated from AOSP by scripts/aosp-labels.py, and sys_* for Google or vendor
 * screens), so that they always match the phone's language and version.
 */
data class TextRes(@get:StringRes val id: Int, val args: List<Int> = emptyList()) {
    fun resolve(resources: Resources): String = if (args.isEmpty()) {
        resources.getString(id)
    } else {
        resources.getString(id, *args.map(resources::getString).toTypedArray())
    }
}

/** Advice that differs from the setting's default one; null fields keep the setting's text. */
data class Guidance(
    val instruction: TextRes,
    @get:StringRes val whyRes: Int,
    @get:StringRes val actionRes: Int? = null,
    @get:StringRes val unknownLabelRes: Int? = null,
    @get:StringRes val confirmRes: Int? = null,
    /** Shown once confirmed, with a grey mark: the protection then depends on the user. */
    val confirmedLabel: TextRes? = null,
    /** False when the advice is a gesture, not a settings screen: the dialog then only offers to confirm. */
    val opensSettings: Boolean = true
)

class Probe(val context: Context) {
    val screenLock: SettingState by lazy { ScreenLockSetting.readScreenLock(context) }
    val airplane: SettingState by lazy { AirplaneSetting.readAirplane(context) }
}

inline fun <reified T : Enum<T>> enumByName(name: String?): T? = enumValues<T>().firstOrNull { it.name == name }

fun Boolean?.toSettingState(): SettingState = when (this) {
    true -> SettingState.ON
    false -> SettingState.OFF
    null -> SettingState.UNKNOWN
}

interface Setting {
    val id: SettingId

    @get:StringRes val titleRes: Int

    @get:DrawableRes val iconRes: Int

    /** Steps shown in the setting's dialog, one per line. */
    val instruction: TextRes

    /** Why the setting is a risk while it is not protected. */
    @get:StringRes val whyRes: Int

    /** What to do while it is not protected, without repeating the state. */
    @get:StringRes val actionRes: Int get() = if (id.desiredEnabled) R.string.target_enable else R.string.target_disable

    @get:StringRes val onLabelRes: Int get() = R.string.setting_state_on

    @get:StringRes val offLabelRes: Int get() = R.string.setting_state_off

    @get:StringRes val unknownLabelRes: Int get() = R.string.setting_state_unknown

    val observedUris: List<Uri> get() = emptyList()

    fun isAvailable(context: Context): Boolean = true

    fun read(probe: Probe): Reading

    fun tryProtect(context: Context): Boolean = false

    fun guideIntents(context: Context): List<Intent>
}

@StringRes
fun Setting.labelRes(state: SettingState) = when (state) {
    SettingState.ON -> onLabelRes
    SettingState.OFF -> offLabelRes
    SettingState.UNKNOWN -> unknownLabelRes
}
