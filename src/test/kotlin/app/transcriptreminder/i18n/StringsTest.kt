package app.transcriptreminder.i18n

import java.util.Locale
import kotlin.test.*

class StringsTest {
    @Test fun swedishForSv() = assertEquals("Ja", Strings.forLocale(Locale("sv", "SE")).yes)
    @Test fun englishFallback() = assertEquals("Yes", Strings.forLocale(Locale("de", "DE")).yes)
}
