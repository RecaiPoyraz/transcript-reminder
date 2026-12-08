package app.transcriptreminder.detection

internal object MacCallControls {
    private val leaveIds = setOf("hangup-button", "hang-up-button", "leave-button", "end-call-button")
    private val mediaIds = setOf("microphone-button", "camera-button", "toggle-mute", "toggle-video", "mute-button", "video-button")
    private val leaveLabels = setOf(
        "leave", "leave call", "leave meeting", "hang up", "end call",
        "lämna", "lämna samtalet", "lämna mötet", "lägg på", "avsluta samtalet",
    )
    private val mediaLabels = setOf(
        "mute", "unmute", "mute mic", "unmute mic", "microphone", "camera",
        "mute microphone", "unmute microphone", "turn camera on", "turn camera off",
        "turn on camera", "turn off camera", "turn on microphone", "turn off microphone",
        "slå på mikrofonen", "stäng av mikrofonen", "slå av mikrofonen", "aktivera mikrofonen",
        "inaktivera mikrofonen", "slå på kameran", "stäng av kameran", "slå av kameran",
        "stäng av ljudet", "slå på ljudet", "mikrofon", "kamera",
    )

    private val joinIds = setOf("join-button", "join-now-button", "prejoin-join-button", "prejoin-join")
    private val joinLabels = setOf("join now", "join meeting", "anslut nu", "gå med nu", "gå med i mötet")
    private val meetingTitles = setOf(
        "meeting", "möte", "meet now", "möte nu", "möt nu", "träffas nu",
        "teams-möte", "teams meeting", "microsoft teams meeting", "microsoft teams-möte",
    )

    fun isMeetingTitle(title: String): Boolean {
        val sections = title.lowercase().split(Regex("""\s+[-–—|]\s+""")).map { it.trim() }
        if (sections.drop(1).any { it !in setOf("microsoft teams", "teams") }) return false
        val first = sections.first()
        return first in meetingTitles || first.startsWith("meeting with ") || first.startsWith("möte med ")
    }

    fun isJoin(identifier: String, labels: List<String>) = matches(identifier, labels, joinIds, joinLabels)
    fun isLeave(identifier: String, labels: List<String>) = matches(identifier, labels, leaveIds, leaveLabels)
    fun isMedia(identifier: String, labels: List<String>) = matches(identifier, labels, mediaIds, mediaLabels)

    private fun matches(identifier: String, labels: List<String>, ids: Set<String>, names: Set<String>): Boolean =
        identifier.lowercase() in ids || labels.any { it.substringBefore(" (").trim().lowercase() in names }
}
