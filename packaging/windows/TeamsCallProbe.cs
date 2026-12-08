using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;
using System.Windows.Automation;

internal static class TeamsCallProbe
{
    private static readonly string[] Processes = { "ms-teams", "Teams", "msteams" };
    private static readonly HashSet<string> EndIds = new HashSet<string>(StringComparer.OrdinalIgnoreCase) {
        "hangup-button", "hang-up-button", "leave-button", "end-call-button"
    };
    private static readonly HashSet<string> MediaIds = new HashSet<string>(StringComparer.OrdinalIgnoreCase) {
        "microphone-button", "camera-button", "toggle-mute", "toggle-video", "mute-button", "video-button"
    };
    private static readonly HashSet<string> EndNames = new HashSet<string>(StringComparer.OrdinalIgnoreCase) {
        "Leave", "Leave call", "Leave meeting", "Hang up", "End call",
        "Lämna", "Lämna samtalet", "Lämna mötet", "Lägg på", "Avsluta samtal", "Avsluta samtalet"
    };
    private static readonly HashSet<string> MediaNames = new HashSet<string>(StringComparer.OrdinalIgnoreCase) {
        "Mute", "Unmute", "Mute mic", "Unmute mic", "Mute microphone", "Unmute microphone", "Microphone", "Camera",
        "Turn microphone on", "Turn microphone off", "Turn camera on", "Turn camera off",
        "Turn on camera", "Turn off camera", "Turn on microphone", "Turn off microphone",
        "Mikrofon", "Kamera", "Aktivera mikrofonen", "Inaktivera mikrofonen", "Slå på mikrofonen",
        "Stäng av mikrofonen", "Slå av mikrofonen", "Slå på kameran", "Stäng av kameran", "Slå av kameran",
        "Stäng av ljudet", "Slå på ljudet"
    };

    [MTAThread]
    private static int Main(string[] args)
    {
        if (args.Length == 1 && args[0] == "--self-test") {
            return IsEnd("hangup-button", "") && IsEnd("", "Lämna (Ctrl+Skift+H)")
                && IsMedia("", "Turn camera off") && !IsEnd("", "Join now") ? 0 : 1;
        }

        try {
            var conditions = new List<Condition>();
            foreach (string name in Processes) {
                foreach (Process process in Process.GetProcessesByName(name)) {
                    using (process) {
                        conditions.Add(new PropertyCondition(AutomationElement.ProcessIdProperty, process.Id));
                    }
                }
            }

            string result = conditions.Count == 0 ? "idle" : ProbeWindows(conditions);
            using (var output = new StreamWriter(Console.OpenStandardOutput(), new UTF8Encoding(false))) {
                output.WriteLine(result);
            }
            return 0;
        } catch (Exception) {
            return 2;
        }
    }

    private static string ProbeWindows(List<Condition> conditions)
    {
        var roots = AutomationElement.RootElement.FindAll(TreeScope.Children,
            conditions.Count == 1 ? conditions[0] : new OrCondition(conditions.ToArray()));
        var buttonCondition = new PropertyCondition(AutomationElement.ControlTypeProperty, ControlType.Button);
        bool incomplete = roots.Count == 0;

        foreach (AutomationElement root in roots) {
            try {
                bool minimized = IsIconic(new IntPtr(root.Current.NativeWindowHandle));
                var buttons = root.FindAll(TreeScope.Descendants, buttonCondition);
                if (minimized && buttons.Count == 0) incomplete = true;

                bool foundEnd = false;
                bool foundMedia = false;
                foreach (AutomationElement button in buttons) {
                    var current = button.Current;
                    if ((!minimized && current.IsOffscreen) || !current.IsEnabled) continue;
                    string id = current.AutomationId;
                    string name = current.Name;
                    foundEnd |= IsEnd(id, name);
                    foundMedia |= IsMedia(id, name);
                    if (foundEnd && foundMedia) return "active";
                }
            } catch (ElementNotAvailableException) {
                incomplete = true;
            } catch (COMException) {
                incomplete = true;
            }
        }
        return incomplete ? "unavailable" : "idle";
    }

    private static bool IsEnd(string id, string name) {
        return EndIds.Contains(id) || EndNames.Contains(WithoutShortcut(name));
    }

    private static bool IsMedia(string id, string name) {
        return MediaIds.Contains(id) || MediaNames.Contains(WithoutShortcut(name));
    }

    private static string WithoutShortcut(string name) {
        if (name == null) return "";
        int suffix = name.IndexOf(" (", StringComparison.Ordinal);
        return (suffix < 0 ? name : name.Substring(0, suffix)).Trim();
    }

    [DllImport("user32.dll")]
    private static extern bool IsIconic(IntPtr hwnd);
}
