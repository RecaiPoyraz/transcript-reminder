package app.transcriptreminder.notifications

interface Notifier { fun remind(title: String, body: String, sound: Boolean = true) }
