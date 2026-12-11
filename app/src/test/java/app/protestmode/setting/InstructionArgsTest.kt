package app.protestmode.setting

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Every quoted name of an Android setting must appear in the sentence, in every language. */
@RunWith(AndroidJUnit4::class)
class InstructionArgsTest {
    private val resources get() = ApplicationProvider.getApplicationContext<Context>().resources

    private fun texts(): List<TextRes> = SettingCatalog.all.map { it.instruction } +
        listOfNotNull(
            BiometricsSetting.USE_LOCKDOWN.instruction,
            BiometricsSetting.USE_LOCKDOWN.confirmedLabel,
            BiometricsSetting.SHOW_LOCKDOWN.instruction
        )

    private fun checkEveryText() {
        texts().forEach { text ->
            val name = resources.getResourceEntryName(text.id)
            val sentence = text.resolve(resources)
            assertFalse(name, sentence.contains("%"))
            text.args.forEach { arg ->
                assertTrue("$name lacks ${resources.getResourceEntryName(arg)}", resources.getString(arg) in sentence)
            }
        }
    }

    @Test
    @Config(qualifiers = "en")
    fun english() = checkEveryText()

    @Test
    @Config(qualifiers = "fr")
    fun french() = checkEveryText()

    @Test
    @Config(qualifiers = "fr-rCA")
    fun canadianFrench() = checkEveryText()

    @Test
    @Config(qualifiers = "es")
    fun spanish() = checkEveryText()

    @Test
    @Config(qualifiers = "b+es+419")
    fun latinAmericanSpanish() = checkEveryText()

    @Test
    @Config(qualifiers = "it")
    fun italian() = checkEveryText()

    @Test
    @Config(qualifiers = "fr", sdk = [23])
    fun frenchOnAndroid6() = checkEveryText()

    @Test
    @Config(qualifiers = "it", sdk = [26])
    fun italianOnAndroid8() = checkEveryText()
}
