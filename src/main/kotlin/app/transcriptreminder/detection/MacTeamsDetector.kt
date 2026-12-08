package app.transcriptreminder.detection

class MacTeamsDetector : MeetingDetector by MacDesktopCallProbe(
    source = "teams",
    processes = {
        MacBundleProcesses.find(
            bundleIds = listOf("com.microsoft.teams2", "com.microsoft.teams"),
            executableNames = setOf("msteams", "teams", "microsoft teams", "microsoft teams (work or school)"),
        )
    },
    windowControls = ::TeamsWindowControls,
    meetingTitle = MacCallControls::isMeetingTitle,
)

internal class TeamsWindowControls : MacWindowControls {
    private var leave = false
    private var media = false
    override var hasJoinButton = false
        private set

    override fun observe(identifier: String, labels: List<String>): Boolean {
        leave = leave || MacCallControls.isLeave(identifier, labels)
        media = media || MacCallControls.isMedia(identifier, labels)
        hasJoinButton = hasJoinButton || MacCallControls.isJoin(identifier, labels)
        return leave && media
    }
}
