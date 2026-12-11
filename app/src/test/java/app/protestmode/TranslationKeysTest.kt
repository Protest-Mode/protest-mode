package app.protestmode

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** Canadian French is a full translation, not a few overrides: it must follow every French string. */
class TranslationKeysTest {
    private fun names(dir: String) = Regex("""<(?:string|plurals) name="([^"]+)"""")
        .findAll(File("src/main/res/$dir/strings.xml").readText())
        .map { it.groupValues[1] }
        .toSortedSet()

    @Test
    fun canadianFrenchHasEveryFrenchString() = assertEquals(names("values-fr"), names("values-fr-rCA"))
}
