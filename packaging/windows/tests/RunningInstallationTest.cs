using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Threading;

internal static class RunningInstallationTest
{
    private static int Main(string[] args)
    {
        if (args.Length != 0 && args[0] == "--fixture") {
            Thread.Sleep(TimeSpan.FromSeconds(30));
            return 0;
        }

        string root = Path.Combine(Path.GetTempPath(), "TranscriptReminder-stop-test-" + Guid.NewGuid().ToString("N"));
        string installed = CopyFixture(Path.Combine(root, "installed"));
        string other = CopyFixture(Path.Combine(root, "other"));
        try {
            using (Process launcher = StartFixture(installed))
            using (Process child = StartFixture(installed))
            using (Process unrelated = StartFixture(other)) {
                try {
                    RunningInstallation.Stop(installed, Console.WriteLine);
                    if (!launcher.HasExited || !child.HasExited || unrelated.HasExited) {
                        throw new InvalidOperationException("Setup must stop only processes from the installed path.");
                    }
                    RunningInstallation.Stop(installed, Console.WriteLine);
                } finally {
                    Cleanup(launcher);
                    Cleanup(child);
                    Cleanup(unrelated);
                }
            }
        } finally {
            DeleteFixtures(root);
        }
        return 0;
    }

    private static string CopyFixture(string directory)
    {
        Directory.CreateDirectory(directory);
        string launcher = Path.Combine(directory, "Transcript Reminder.exe");
        File.Copy(Assembly.GetExecutingAssembly().Location, launcher);
        return launcher;
    }

    private static Process StartFixture(string path)
    {
        return Process.Start(new ProcessStartInfo(path, "--fixture") {
            UseShellExecute = false, CreateNoWindow = true
        });
    }

    private static void DeleteFixtures(string path)
    {
        Stopwatch wait = Stopwatch.StartNew();
        while (true) {
            try {
                Directory.Delete(path, true);
                return;
            } catch (IOException) {
                if (wait.ElapsedMilliseconds >= 5000) throw;
            } catch (UnauthorizedAccessException) {
                if (wait.ElapsedMilliseconds >= 5000) throw;
            }
            Thread.Sleep(100);
        }
    }

    private static void Cleanup(Process process)
    {
        if (!process.HasExited) process.Kill();
        process.WaitForExit(5000);
    }
}
