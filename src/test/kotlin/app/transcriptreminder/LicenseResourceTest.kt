package app.transcriptreminder

import kotlin.test.Test
import kotlin.test.assertEquals

class LicenseResourceTest {
    @Test fun bundledAppContainsItsLicenseNotice() {
        val text = requireNotNull(javaClass.getResourceAsStream("/LICENSE"))
            .bufferedReader().use { it.readText() }
        assertEquals("MIT License", text.lineSequence().first())
    }
}
