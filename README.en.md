# Transcript Reminder

[English](README.en.md) · [Svenska](README.md)

Transcript Reminder reminds you to start transcription when you join a meeting. Its icon appears in the Windows notification area or the macOS menu bar. You start transcription in the meeting app yourself.

The app and Windows installer use Swedish when your user interface language is Swedish. They use English for English and other languages.

## Reminder preview

<img src="docs/screenshots/reminder-panel-en.png" alt="English preview of the reminder during a meeting" width="360">

The panel lets you confirm transcription, postpone the question or skip it for this meeting.

## Meeting support in 0.3.5

| Service | Desktop app on Windows and macOS | Web in Chrome and Edge |
| --- | --- | --- |
| Microsoft Teams | Included | Requires the browser extension |
| Zoom | Included | Requires the browser extension |
| Google Meet | Installed web app (PWA) in Chrome or Edge with the extension | Requires the browser extension |

Detection depends on the controls exposed by the meeting service and can change when the service updates or a window is minimized. The extension supports desktop Chrome and Edge. Safari, Firefox and mobile browsers are outside the 0.3.5 coverage.

Left-click the icon to show or hide the panel. Clicking elsewhere hides it. **Quit** is in the icon's right-click menu.

With multiple displays, the app tries to place its reminder panel on the display containing the meeting window. If that window cannot be located, it uses the usual placement. For browser meetings, it can use the active Chrome or Edge window when identifiable. The operating system controls the system icon and system notification placement. The reminder sound plays twice in succession, and clicks in the app make a short sound.

## Install the app

Download the files under **Assets** in [version 0.3.5](https://github.com/RecaiPoyraz/transcript-reminder/releases/tag/v0.3.5). Keep the app running when a meeting starts. After installation, you can select **Start at login** in its panel. These test packages are unsigned.

The [complete package](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-complete.zip) contains source code, guides, checksums and every installer. You can also download only the file for your platform.

### Windows 11

1. Download [Windows-Setup.exe](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-Windows-Setup.exe) for Windows 11 x64.
2. If Windows offers **Unblock** for the file you downloaded, right-click the EXE and open **Properties → General**. Select **Unblock** near the bottom, then **Apply** or **OK**. Continue if that option is absent.
3. Open the EXE and select **Install**. The button shows **Installing…** and is disabled during installation. At the end, **Start Transcript Reminder** is checked. Select **Finish** to close the installer and start the app.
4. Find the app icon in the notification area near the clock and click it to open the panel.

The installer writes `TranscriptReminder-install-*.log` to **Downloads** for troubleshooting. A separate [Windows.msi](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-Windows.msi) is also available. You can log an MSI installation with `msiexec /i "<package.msi>" /L*v "<log path>"`.

**If the icon is hidden:** Click **^** near the clock and look among the hidden icons. You can drag it into the visible notification area. To keep it visible, open **Settings → Personalization → Taskbar → Other system tray icons** and turn on **Transcript Reminder**. Some Windows 11 versions call this section **Taskbar corner overflow**. If the icon is absent from the hidden icons too, launch the app from Start and check Task Manager for its process. The installation log in Downloads can help diagnose the problem.

### Mac with Apple silicon

1. Download [macOS.dmg](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-macOS.dmg). Open it and drag **Transcript Reminder** to **Applications**.
2. Open the app from **Applications**. Its icon appears in the menu bar at the top of the screen.
3. If macOS blocks the unsigned app, try opening it once, then go to **System Settings → Privacy & Security**. Scroll to the security section and select **Open Anyway** for Transcript Reminder. Confirm with your password or Touch ID if prompted, then open the app again.
4. To detect meetings in the Teams or Zoom desktop app, go to **System Settings → Privacy & Security → Accessibility**. Use **+** to add **Transcript Reminder** from **Applications** if needed, turn on its switch and restart the app if prompted.

**FileVault** controls disk encryption. The controls for opening the app and allowing meeting detection are under **Privacy & Security**. Accessibility access lets the app recognize meeting controls in Teams and Zoom on Mac.

### Browser extension for Chrome and Edge

The extension enables **Teams, Zoom and Google Meet in a browser**, including Google Meet installed as a web app. It works in **Google Chrome and Microsoft Edge on a computer**. Safari, Firefox and mobile browsers are outside the 0.3.5 coverage.

1. Install and open Transcript Reminder using the steps above.
2. Download [Browser.zip](https://github.com/RecaiPoyraz/transcript-reminder/releases/download/v0.3.5/TranscriptReminder-0.3.5-Browser.zip) and extract it to a folder you will keep.
3. Open `chrome://extensions` in Chrome or `edge://extensions` in Edge. Enable **Developer mode**, select **Load unpacked**, then choose the extracted folder containing `manifest.json`.
4. Open or reload the meeting tab and join the meeting. For an installed Google Meet web app, install the extension in the same browser profile. Close and reopen the web app if it was already running.

Install the extension in every Chrome or Edge profile used for meetings. On a managed computer, your organization's extension policy may control installation.

## Respond to a reminder

| Choice | Result |
| --- | --- |
| **Yes** | Confirms that you started transcription. Reminders stop for this meeting. |
| **No, remind me in 2 min** | Closes the panel. The question returns after two minutes if the same meeting is still active. |
| **Not needed** | Skips transcription for this meeting. The next detected meeting gets a new question. |
| **Remind me in** | Delays the question by the selected number of minutes. |

## Development

Use JDK 21 and Gradle 8.10.2. These commands run the app and extension tests and start the app with a simulated meeting.

```bash
./gradlew test
node --test browser-extension/tests/*.test.js
./gradlew run --args="--allow-without-autostart --simulate-meeting"
```

On Windows, run `./gradlew packageReleaseMsi`, then `./packaging/windows/build-setup.ps1` to build the EXE installer. On macOS, run `./gradlew packageReleaseDmg`. The macOS package metadata uses `1.0.0` to satisfy Compose's version validation. The app's About panel shows the project version.

Meeting detection, reminders and the user interface are under `src/main/kotlin`. The web extension is in `browser-extension`. The test plan covers manual checks with real meetings on each platform. [Manual test plan](TEST_PLAN.md) · [Security and privacy](SECURITY_PRIVACY.md)

## License

The project's own code is available under the [MIT License](LICENSE). You may use, copy, modify and distribute your own copies under its terms. The license does not grant write access to this GitHub repository; the repository owner controls that separately. The license text is also bundled with the app and browser extension. Third-party components retain their own licenses.
