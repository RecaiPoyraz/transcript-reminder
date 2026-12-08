using System;
using System.ComponentModel;
using System.Diagnostics;
using System.IO;
using System.Threading;

internal static class RunningInstallation
{
    internal static void Stop(string launcherPath, Action<string> log)
    {
        if (!File.Exists(launcherPath)) return;

        string path = Path.GetFullPath(launcherPath);
        string name = Path.GetFileNameWithoutExtension(path);
        bool stoppedAny = false;
        // jpackage may briefly have both a launcher and an app process.
        for (int attempt = 0; attempt <= 3; attempt++) {
            bool stopped = false;
            Process[] processes = Process.GetProcessesByName(name);
            try {
                foreach (Process process in processes) {
                    if (!IsInstalledLauncher(process, path, log)) continue;
                    if (attempt == 3) {
                        throw new IOException("Transcript Reminder restarted repeatedly while setup was closing it.");
                    }
                    StopProcess(process);
                    log("Stopped installed Transcript Reminder process (PID " + process.Id + ").");
                    stopped = true;
                    stoppedAny = true;
                }
            } finally {
                foreach (Process process in processes) process.Dispose();
            }
            if (!stopped) {
                if (stoppedAny) WaitUntilReleased(path);
                return;
            }
        }
    }

    private static void WaitUntilReleased(string path)
    {
        Stopwatch wait = Stopwatch.StartNew();
        while (true) {
            try {
                using (File.Open(path, FileMode.Open, FileAccess.ReadWrite, FileShare.None)) { }
                return;
            } catch (FileNotFoundException) {
                return;
            } catch (IOException) {
                if (wait.ElapsedMilliseconds >= 5000) throw;
            } catch (UnauthorizedAccessException) {
                if (wait.ElapsedMilliseconds >= 5000) throw;
            }
            Thread.Sleep(100);
        }
    }

    private static bool IsInstalledLauncher(Process process, string path, Action<string> log)
    {
        try {
            return string.Equals(process.MainModule.FileName, path, StringComparison.OrdinalIgnoreCase);
        } catch (InvalidOperationException) {
            // The process has already exited.
            return false;
        } catch (Win32Exception error) {
            log("Could not verify process " + process.Id + " (" + error.NativeErrorCode + "). It was left running.");
            return false;
        }
    }

    private static void StopProcess(Process process)
    {
        try {
            if (!process.HasExited) process.Kill();
        } catch (InvalidOperationException) {
            if (!process.HasExited) throw;
            return;
        } catch (Win32Exception) {
            if (!process.HasExited) throw;
        }

        if (!process.WaitForExit(5000)) {
            throw new IOException("Transcript Reminder did not exit within five seconds.");
        }
    }
}
