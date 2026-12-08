package app.transcriptreminder.detection

import kotlin.test.*

class CsvTest {
    @Test fun parsesQuotedTasklistRow() {
        val row = Csv.parse("\"ms-teams.exe\",\"123\",\"Console\",\"1\",\"100 K\",\"Running\",\"user\",\"0:01:00\",\"Weekly, meeting | Microsoft Teams\"")
        assertEquals("ms-teams.exe", row.first())
        assertEquals("Weekly, meeting | Microsoft Teams", row.last())
    }
    @Test fun mainTeamsWindowIsNotMeeting() {
        assertFalse(TeamsEvidence.score("ms-teams.exe", "Microsoft Teams").active)
        assertTrue(TeamsEvidence.score("ms-teams.exe", "Project meeting | Microsoft Teams").active)
    }
}
