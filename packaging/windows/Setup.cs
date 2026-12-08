using System;
using System.Diagnostics;
using System.Drawing;
using System.Globalization;
using System.IO;
using System.Runtime.InteropServices;
using System.Threading.Tasks;
using System.Windows.Forms;

internal sealed class Setup : Form
{
    private const string AppName = "Transcript Reminder";
    private const string LauncherName = AppName + ".exe";
    private static readonly Guid DownloadsFolder = new Guid("374DE290-123F-4565-9164-39C4925E467B");
    private readonly bool swedish = CultureInfo.CurrentUICulture.TwoLetterISOLanguageName == "sv";
    private readonly Label message = new Label { AutoSize = true, MaximumSize = new Size(420, 0) };
    private readonly CheckBox launch = new CheckBox { AutoSize = true, Checked = true, Visible = false };
    private readonly ProgressBar progress = new ProgressBar { Width = 420, Height = 4, Style = ProgressBarStyle.Marquee, Visible = false };
    private readonly Button action = new Button { Size = new Size(174, 36) };
    private string logPath;
    private bool installing;
    private bool finished;

    [STAThread]
    private static void Main()
    {
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        Application.Run(new Setup());
    }

    private Setup()
    {
        Text = AppName;
        AutoScaleMode = AutoScaleMode.Dpi;
        ClientSize = new Size(480, 270);
        StartPosition = FormStartPosition.CenterScreen;
        FormBorderStyle = FormBorderStyle.FixedDialog;
        MaximizeBox = false;
        MinimizeBox = false;
        BackColor = Color.White;
        Font = new Font("Segoe UI", 9F);

        var layout = new TableLayoutPanel {
            Dock = DockStyle.Fill, ColumnCount = 1, RowCount = 3,
            Margin = Padding.Empty, Padding = Padding.Empty
        };
        layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 72));
        layout.RowStyles.Add(new RowStyle(SizeType.Percent, 100));
        layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 60));

        var header = new Panel { Dock = DockStyle.Fill, BackColor = Color.FromArgb(29, 42, 63), Margin = Padding.Empty };
        var emblem = new PictureBox { Location = new Point(20, 19), Size = new Size(34, 34), SizeMode = PictureBoxSizeMode.Zoom };
        using (var icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath)) {
            if (icon != null) emblem.Image = icon.ToBitmap();
        }
        header.Controls.Add(emblem);
        header.Controls.Add(new Label {
            Text = AppName, Location = new Point(66, 14), Size = new Size(380, 28),
            Font = new Font("Segoe UI", 14F, FontStyle.Bold), ForeColor = Color.White
        });
        header.Controls.Add(new Label {
            Text = T("Påminnelser om transkribering", "Transcription reminders"),
            Location = new Point(68, 43), Size = new Size(380, 20),
            ForeColor = Color.FromArgb(193, 205, 222)
        });

        var content = new FlowLayoutPanel {
            Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false,
            Padding = new Padding(20, 18, 20, 8), AutoScroll = true, Margin = Padding.Empty
        };
        message.Margin = new Padding(0, 0, 0, 12);
        message.ForeColor = Color.FromArgb(45, 54, 68);
        message.Text = T("Installera för ditt Windows-konto.", "Install for your Windows account.");
        launch.Margin = new Padding(0, 0, 0, 8);
        launch.Text = T("Starta Transcript Reminder", "Start Transcript Reminder");
        progress.Margin = new Padding(0, 0, 0, 8);

        var footer = new FlowLayoutPanel {
            Dock = DockStyle.Fill, FlowDirection = FlowDirection.RightToLeft,
            Padding = new Padding(14, 11, 14, 9), Margin = Padding.Empty,
            BackColor = Color.FromArgb(244, 246, 249)
        };
        action.FlatStyle = FlatStyle.Flat;
        action.FlatAppearance.BorderSize = 0;
        action.FlatAppearance.MouseOverBackColor = Color.FromArgb(68, 119, 204);
        action.BackColor = Color.FromArgb(50, 100, 188);
        action.ForeColor = Color.White;
        action.Font = new Font("Segoe UI", 9F, FontStyle.Bold);
        action.Text = T("Installera", "Install");
        action.Click += async (sender, args) => {
            if (finished) Finish();
            else await Install();
        };
        launch.CheckedChanged += (sender, args) => UpdateFinishButton();
        content.Controls.Add(message);
        content.Controls.Add(progress);
        content.Controls.Add(launch);
        footer.Controls.Add(action);
        layout.Controls.Add(header, 0, 0);
        layout.Controls.Add(content, 0, 1);
        layout.Controls.Add(footer, 0, 2);
        Controls.Add(layout);
        AcceptButton = action;
        FormClosing += (sender, args) => { args.Cancel = installing; };
    }

    private static string InstalledLauncherPath()
    {
        return Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), AppName, LauncherName);
    }

    private async Task Install()
    {
        installing = true;
        action.Text = T("Installerar…", "Installing…");
        action.Enabled = false;
        progress.Visible = true;
        message.Text = T("Installerar…", "Installing…");
        try {
            logPath = GetLogPath();
            File.WriteAllText(logPath, "Transcript Reminder setup " + DateTimeOffset.Now.ToString("O") + Environment.NewLine);
            int result = await Task.Run((Func<int>)InstallMsi);
            if (result != 0 && result != 3010 && result != 1641) {
                ShowFailure(T("Installationen misslyckades.", "Installation failed.") + " (" + result + ")");
                return;
            }

            finished = true;
            ControlBox = false;
            progress.Visible = false;
            if (result == 0) {
                message.Text = T("Installationen är klar. Loggfil:", "Installation complete. Log file:") + Environment.NewLine + logPath;
                launch.Visible = true;
            } else {
                message.Text = T("Installationen är klar. Starta om Windows innan du öppnar appen. Loggfil:",
                                 "Installation is complete. Restart Windows before opening the app. Log file:") + Environment.NewLine + logPath;
            }
            UpdateFinishButton();
        } catch (Exception exception) {
            AppendLog(exception.ToString());
            ShowFailure(T("Installationen kunde inte slutföras.", "Installation could not finish."));
        } finally {
            installing = false;
            progress.Visible = false;
            action.Enabled = true;
        }
    }

    private int InstallMsi()
    {
        var temp = Path.Combine(Path.GetTempPath(), "TranscriptReminder-Setup-" + Guid.NewGuid().ToString("N"));
        Directory.CreateDirectory(temp);
        var msi = Path.Combine(temp, "TranscriptReminder.msi");
        var msiLog = Path.Combine(temp, "msi.log");
        try {
            using (var payload = typeof(Setup).Assembly.GetManifestResourceStream("Payload.msi"))
            using (var target = File.Create(msi)) {
                if (payload == null) throw new InvalidOperationException("The MSI payload is missing.");
                payload.CopyTo(target);
            }
            RunningInstallation.Stop(InstalledLauncherPath(), AppendLog);
            var command = new ProcessStartInfo(Path.Combine(Environment.SystemDirectory, "msiexec.exe"),
                "/i \"" + msi + "\" /qn /norestart /L*v! \"" + msiLog + "\"") { UseShellExecute = false };
            using (var process = Process.Start(command)) {
                process.WaitForExit();
                AppendLog("Windows Installer exit code: " + process.ExitCode);
                return process.ExitCode;
            }
        } finally {
            try {
                if (File.Exists(msiLog)) AppendLog(File.ReadAllText(msiLog));
            } finally {
                try { Directory.Delete(temp, true); } catch (IOException) { } catch (UnauthorizedAccessException) { }
            }
        }
    }

    private void Finish()
    {
        if (launch.Visible && launch.Checked) {
            var installed = InstalledLauncherPath();
            try {
                var app = new ProcessStartInfo(installed, "--show-panel") { UseShellExecute = false };
                app.EnvironmentVariables["TRANSCRIPT_REMINDER_SETUP_LOG"] = logPath;
                AppendLog("Launching installed application.");
                using (Process.Start(app)) { }
            } catch (Exception exception) {
                AppendLog(exception.ToString());
                ShowFailure(T("Appen är installerad men kunde inte startas.", "The app is installed, but could not be started."));
                return;
            }
        }
        Close();
    }

    private void UpdateFinishButton()
    {
        action.Text = T("Avsluta", "Finish");
    }

    private void ShowFailure(string text)
    {
        finished = true;
        ControlBox = false;
        launch.Visible = false;
        progress.Visible = false;
        message.Text = text + (File.Exists(logPath)
            ? Environment.NewLine + T("Loggfil: ", "Log file: ") + logPath : "");
        UpdateFinishButton();
    }

    private static string GetLogPath()
    {
        IntPtr path;
        Guid folder = DownloadsFolder;
        int result = SHGetKnownFolderPath(ref folder, 0, IntPtr.Zero, out path);
        if (result != 0) Marshal.ThrowExceptionForHR(result);
        try {
            string downloads = Marshal.PtrToStringUni(path);
            Directory.CreateDirectory(downloads);
            return Path.Combine(downloads, "TranscriptReminder-install-" + DateTime.Now.ToString("yyyyMMdd-HHmmss-fff") + ".log");
        } finally {
            Marshal.FreeCoTaskMem(path);
        }
    }

    private void AppendLog(string text)
    {
        if (logPath == null) return;
        try { File.AppendAllText(logPath, text + Environment.NewLine); }
        catch (IOException) { }
        catch (UnauthorizedAccessException) { }
    }

    private string T(string sv, string en) { return swedish ? sv : en; }

    [DllImport("shell32.dll")]
    private static extern int SHGetKnownFolderPath(ref Guid folderId, uint flags, IntPtr token, out IntPtr path);
}
