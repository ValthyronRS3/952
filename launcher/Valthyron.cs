// Valthyron desktop launcher. One window, no consoles.
//
//  Opens a window with artwork, news and server status; Play Now then does the following.
//  1. Update check (only when a manifest address is configured): downloads the files whose size or
//     SHA-256 differs from the manifest, with a progress bar, speed, and resume of partial files.
//  2. Starts the local game server hidden if it is not already serving revision 952.
//  3. Prepares the client's game files if needed and opens the client.
//
// Settings live beside the exe in Valthyron.launcher.txt (key=value):
//     root=C:\path\to\ValthyronRS3          the game folder (default: the folder compiled in)
//     manifest=https://host/path/manifest.txt   optional; lines of "<sha256> <size> <relative path>"
//     renderer=vulkan|opengl                 default vulkan
// Build: launcher\Build-Launcher.ps1
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Windows.Forms;

static class Program {
    public const string DefaultRoot = @"__DEFAULT_ROOT__";
    [STAThread] static void Main() {
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        bool created;
        using (var mutex = new Mutex(true, "Valthyron.Launcher.952", out created)) {
            if (!created) { MessageBox.Show("Valthyron is already starting.", "Valthyron"); return; }
            Application.Run(new LauncherForm());
        }
    }
}

sealed class LauncherForm : Form {
    readonly Label title = new Label(), status = new Label(), detail = new Label();
    readonly ProgressBar bar = new ProgressBar();
    readonly Button close = new Button();
    readonly Dictionary<string, string> settings = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
    string root, logPath;
    volatile bool cancelled;
    Process child;

    // ---- the window: artwork, news, server status and one Play Now button ------------------------
    readonly List<string> art = new List<string>();
    readonly List<string[]> news = new List<string[]>();
    readonly Random random = new Random();
    readonly System.Windows.Forms.Timer rotate = new System.Windows.Forms.Timer();
    Image picture; int pictureIndex = -1;
    Rectangle play = new Rectangle(770, 516, 206, 58);
    bool hover, started; volatile int online = -1;   // -1 checking, 0 offline, 1 online

    public LauncherForm() {
        LoadSettings();
        Text = "Valthyron"; ClientSize = new Size(1000, 600); StartPosition = FormStartPosition.CenterScreen;
        FormBorderStyle = FormBorderStyle.FixedSingle; MaximizeBox = false; Font = new Font("Segoe UI", 9.5f);
        BackColor = Color.FromArgb(14, 16, 22); ForeColor = Color.Gainsboro; DoubleBuffered = true;
        try { string ico = Path.Combine(root, "player-client", "Valthyron.ico"); if (File.Exists(ico)) Icon = new Icon(ico); } catch (Exception) { }
        // Artwork: any picture in launcher\art, then the project's own promo art. One is picked at random
        // each time the launcher opens and it changes every 15 seconds.
        foreach (string folder in new[] { Path.Combine(root, "launcher", "art"), Path.Combine(root, "docs", "promo") })
            if (Directory.Exists(folder))
                foreach (string file in Directory.GetFiles(folder)) {
                    string ext = Path.GetExtension(file).ToLowerInvariant();
                    if (ext == ".png" || ext == ".jpg" || ext == ".jpeg" || ext == ".bmp") art.Add(file);
                }
        NextPicture();
        rotate.Interval = 15000; rotate.Tick += delegate { NextPicture(); Invalidate(); }; rotate.Start();
        LoadNews();
        status.Text = "Ready to play."; detail.Text = "";
        status.TextChanged += delegate { Invalidate(); }; detail.TextChanged += delegate { Invalidate(); };
        bar.SetBounds(370, 548, 380, 8); bar.Maximum = 1000; bar.Style = ProgressBarStyle.Marquee; bar.Visible = false;
        Controls.Add(bar);
        MouseMove += delegate(object s, MouseEventArgs e) {
            bool over = play.Contains(e.Location) && !started;
            if (over != hover) { hover = over; Cursor = over ? Cursors.Hand : Cursors.Default; Invalidate(play); }
        };
        MouseClick += delegate(object s, MouseEventArgs e) {
            if (e.Button != MouseButtons.Left) return;
            if (play.Contains(e.Location) && !started) StartPlaying();
            else if (e.Y < 500 && e.X > 372) { NextPicture(); Invalidate(); }   // click the artwork for another picture
        };
        KeyPreview = true;
        KeyDown += delegate(object s, KeyEventArgs e) { if ((e.KeyCode == Keys.Enter || e.KeyCode == Keys.Space) && !started) StartPlaying(); };
        Shown += delegate { var t = new Thread(WatchServer); t.IsBackground = true; t.Start(); };
        FormClosing += delegate { cancelled = true; };
    }

    void StartPlaying() {
        started = true; hover = false; Cursor = Cursors.Default; bar.Visible = true; status.Text = "Starting...";
        Invalidate();
        var t = new Thread(Run); t.IsBackground = true; t.Start();
    }

    void NextPicture() {
        if (art.Count == 0) return;
        int next = random.Next(art.Count);
        if (art.Count > 1 && next == pictureIndex) next = (next + 1) % art.Count;
        try {
            // Read through a copy so the file is not locked while the launcher is open.
            Image loaded; using (var stream = new MemoryStream(File.ReadAllBytes(art[next]))) loaded = new Bitmap(Image.FromStream(stream));
            if (picture != null) picture.Dispose();
            picture = loaded; pictureIndex = next;
        } catch (Exception) { }
    }

    /// launcher\news.txt: one "Title | text" per line. Missing file: the built-in list.
    void LoadNews() {
        string file = Path.Combine(root, "launcher", "news.txt");
        try {
            if (File.Exists(file))
                foreach (string line in File.ReadAllLines(file)) {
                    if (line.Trim().Length == 0 || line.TrimStart().StartsWith("#")) continue;
                    int bar_ = line.IndexOf('|');
                    news.Add(bar_ < 0 ? new[] { line.Trim(), "" } : new[] { line.Substring(0, bar_).Trim(), line.Substring(bar_ + 1).Trim() });
                }
        } catch (IOException) { }
        if (news.Count > 0) return;
        news.Add(new[] { "Valthyron 952 Is Live", "The world now runs on the 952 client. Log in and take a look." });
        news.Add(new[] { "Tutorial Island Reopens", "Chop, light, fish, cook, mine and smith your way to the mainland." });
        news.Add(new[] { "Skilling Fixes", "Woodcutting, Mining, Fishing, Cooking, Firemaking and Smithing work again." });
        news.Add(new[] { "Interface Refresh", "A cleaner default layout, ready to go the moment you log in." });
    }

    void WatchServer() {
        while (!IsDisposed && !cancelled) {
            int now = 0;
            try {
                var request = (HttpWebRequest)WebRequest.Create("http://127.0.0.1:8950/jav_config.ws?binaryType=2");
                request.Timeout = 1500; request.Proxy = null;
                using (var response = request.GetResponse())
                using (var reader = new StreamReader(response.GetResponseStream()))
                    if (reader.ReadToEnd().Contains("server_version=952")) now = 1;
            } catch (Exception) { }
            if (now != online) { online = now; Ui(delegate { Invalidate(); }); }
            Thread.Sleep(3000);
        }
    }

    static System.Drawing.Drawing2D.GraphicsPath Rounded(Rectangle r, int radius) {
        var path = new System.Drawing.Drawing2D.GraphicsPath(); int d = radius * 2;
        path.AddArc(r.X, r.Y, d, d, 180, 90); path.AddArc(r.Right - d, r.Y, d, d, 270, 90);
        path.AddArc(r.Right - d, r.Bottom - d, d, d, 0, 90); path.AddArc(r.X, r.Bottom - d, d, d, 90, 90);
        path.CloseFigure(); return path;
    }

    protected override void OnPaint(PaintEventArgs e) {
        Graphics g = e.Graphics; int w = ClientSize.Width, h = ClientSize.Height;
        g.SmoothingMode = System.Drawing.Drawing2D.SmoothingMode.AntiAlias;
        g.TextRenderingHint = System.Drawing.Text.TextRenderingHint.ClearTypeGridFit;
        g.InterpolationMode = System.Drawing.Drawing2D.InterpolationMode.HighQualityBicubic;
        // Artwork fills the area right of the news column and above the bottom bar, cropped to fit, so
        // text inside a picture never runs under the title or the news.
        var frame = new Rectangle(372, 0, w - 372, h - 100);
        if (picture != null) {
            double scale = Math.Max((double)frame.Width / picture.Width, (double)frame.Height / picture.Height);
            int pw = (int)Math.Ceiling(picture.Width * scale), ph = (int)Math.Ceiling(picture.Height * scale);
            g.SetClip(frame);
            g.DrawImage(picture, frame.X + (frame.Width - pw) / 2, frame.Y + (frame.Height - ph) / 2, pw, ph);
            g.ResetClip();
        }
        using (var fade = new System.Drawing.Drawing2D.LinearGradientBrush(new Rectangle(frame.X - 1, 0, 90, h), Color.FromArgb(255, 14, 16, 22), Color.FromArgb(0, 14, 16, 22), 0f))
            g.FillRectangle(fade, frame.X, 0, 88, frame.Height);
        using (var fade = new System.Drawing.Drawing2D.LinearGradientBrush(new Rectangle(0, frame.Bottom - 71, w, 72), Color.FromArgb(0, 14, 16, 22), Color.FromArgb(255, 14, 16, 22), 90f))
            g.FillRectangle(fade, frame.X, frame.Bottom - 70, frame.Width, 70);
        Color gold = Color.FromArgb(232, 190, 96);
        using (var big = new Font("Georgia", 34f, FontStyle.Bold))
        using (var shadow = new SolidBrush(Color.FromArgb(200, 0, 0, 0)))
        using (var goldBrush = new SolidBrush(gold)) {
            g.DrawString("VALTHYRON", big, shadow, 26, 24); g.DrawString("VALTHYRON", big, goldBrush, 24, 22);
        }
        using (var small = new Font("Segoe UI", 10f))
        using (var soft = new SolidBrush(Color.FromArgb(210, 214, 222)))
            g.DrawString("Build 952  -  local world", small, soft, 30, 80);
        // news
        var panel = new Rectangle(24, 118, 324, 372);
        using (var path = Rounded(panel, 10))
        using (var back = new SolidBrush(Color.FromArgb(255, 22, 25, 33)))
        using (var edge = new Pen(Color.FromArgb(90, gold))) { g.FillPath(back, path); g.DrawPath(edge, path); }
        using (var head = new Font("Segoe UI Semibold", 9f))
        using (var titleFont = new Font("Segoe UI Semibold", 11f))
        using (var body = new Font("Segoe UI", 9f))
        using (var goldBrush = new SolidBrush(gold))
        using (var white = new SolidBrush(Color.White))
        using (var soft = new SolidBrush(Color.FromArgb(190, 196, 206))) {
            g.DrawString("LATEST NEWS", head, goldBrush, panel.X + 16, panel.Y + 14);
            float y = panel.Y + 44;
            foreach (string[] item in news) {
                if (y > panel.Bottom - 60) break;
                g.DrawString(item[0], titleFont, white, new RectangleF(panel.X + 16, y, panel.Width - 32, 22)); y += 23;
                SizeF size = g.MeasureString(item[1], body, panel.Width - 32);
                g.DrawString(item[1], body, soft, new RectangleF(panel.X + 16, y, panel.Width - 32, size.Height + 2)); y += size.Height + 16;
            }
        }
        // server status
        Color dot = online == 1 ? Color.FromArgb(96, 210, 120) : online == 0 ? Color.FromArgb(224, 170, 70) : Color.Gray;
        string server = online == 1 ? "Server online" : online == 0 ? "Server offline - it starts when you press Play" : "Checking server...";
        using (var b = new SolidBrush(dot)) g.FillEllipse(b, 28, 541, 11, 11);
        using (var f = new Font("Segoe UI", 9.5f))
        using (var soft = new SolidBrush(Color.FromArgb(215, 220, 228))) {
            g.DrawString(server, f, soft, 46, 537);
            g.DrawString(status.Text, f, soft, new RectangleF(368, 522, 390, 20));
        }
        using (var f = new Font("Segoe UI", 8.5f))
        using (var gray = new SolidBrush(Color.FromArgb(150, 156, 166))) {
            g.DrawString(detail.Text, f, gray, new RectangleF(368, 562, 390, 18));
            g.DrawString("Click the picture for another one", f, gray, 46, 558);
        }
        // Play Now
        using (var path = Rounded(play, 8))
        using (var fill = new System.Drawing.Drawing2D.LinearGradientBrush(play,
                   started ? Color.FromArgb(92, 86, 70) : hover ? Color.FromArgb(255, 222, 120) : Color.FromArgb(240, 196, 84),
                   started ? Color.FromArgb(62, 58, 48) : hover ? Color.FromArgb(226, 160, 44) : Color.FromArgb(196, 132, 30), 90f))
        using (var edge = new Pen(Color.FromArgb(started ? 80 : 255, 255, 236, 170), 1.5f))
        using (var f = new Font("Georgia", 16f, FontStyle.Bold))
        using (var text = new SolidBrush(started ? Color.FromArgb(190, 186, 170) : Color.FromArgb(40, 26, 6))) {
            g.FillPath(fill, path); g.DrawPath(edge, path);
            var format = new StringFormat { Alignment = StringAlignment.Center, LineAlignment = StringAlignment.Center };
            g.DrawString(started ? "STARTING..." : "PLAY NOW", f, text, play, format);
        }
    }

    void Ui(Action a) { if (IsDisposed) return; try { BeginInvoke(a); } catch (InvalidOperationException) { } }
    void Status(string s) { Log(s); Ui(delegate { status.Text = s; }); }
    void Detail(string s) { Ui(delegate { detail.Text = s; }); }
    void Marquee() { Ui(delegate { bar.Style = ProgressBarStyle.Marquee; }); }
    void Progress(double fraction) {
        Ui(delegate { bar.Style = ProgressBarStyle.Continuous; bar.Value = (int)Math.Max(0, Math.Min(1000, fraction * 1000)); });
    }
    void Log(string s) {
        try { if (logPath != null) File.AppendAllText(logPath, DateTime.Now.ToString("HH:mm:ss ") + s + Environment.NewLine); } catch (IOException) { }
    }

    void Run() {
        try {
            LoadSettings();
            if (!Directory.Exists(root) || !File.Exists(Path.Combine(root, "Start-952.ps1")))
                throw new InvalidOperationException("The game folder was not found:\n" + root +
                    "\n\nPut the right path in Valthyron.launcher.txt next to this program (root=...).");
            Directory.CreateDirectory(Path.Combine(root, "logs"));
            logPath = Path.Combine(root, "logs", "launcher.log");
            try { File.WriteAllText(logPath, ""); } catch (IOException) { }
            string manifest;
            if (settings.TryGetValue("manifest", out manifest) && manifest.Trim().Length > 0) Update(manifest.Trim());
            if (cancelled) return;
            StartGame();
            if (cancelled) return;
            Status("Valthyron is open. Have fun.");
            Progress(1);
            Thread.Sleep(1200);
            Ui(Close);
        } catch (Exception e) {
            Log("FAILED " + e);
            string message = e.Message;
            Ui(delegate {
                bar.Style = ProgressBarStyle.Continuous; bar.Value = 0; bar.Visible = false; started = false; Invalidate();
                status.Text = "Could not start."; detail.Text = "Details: logs\\launcher.log";
                MessageBox.Show(this, message, "Valthyron could not start", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            });
        }
    }

    void LoadSettings() {
        string file = Path.Combine(Path.GetDirectoryName(Application.ExecutablePath), "Valthyron.launcher.txt");
        if (File.Exists(file))
            foreach (string line in File.ReadAllLines(file)) {
                int eq = line.IndexOf('=');
                if (eq > 0 && !line.TrimStart().StartsWith("#")) settings[line.Substring(0, eq).Trim()] = line.Substring(eq + 1).Trim();
            }
        string configured;
        root = settings.TryGetValue("root", out configured) && configured.Length > 0 ? configured : Program.DefaultRoot;
    }

    // ---- update check -------------------------------------------------------------------------

    sealed class Entry { public string Hash, Path; public long Size; }

    void Update(string manifestUrl) {
        Status("Checking for updates...");
        ServicePointManager.SecurityProtocol = (SecurityProtocolType)3072 | (SecurityProtocolType)12288;
        string text;
        using (var web = new WebClient()) text = web.DownloadString(manifestUrl);
        var entries = new List<Entry>();
        foreach (string raw in text.Split('\n')) {
            string line = raw.Trim();
            if (line.Length == 0 || line[0] == '#') continue;
            string[] parts = line.Split(new[] { ' ' }, 3);
            long size;
            if (parts.Length != 3 || parts[0].Length != 64 || !long.TryParse(parts[1], out size))
                throw new InvalidOperationException("The update list is not in the expected format.");
            string relative = parts[2].Replace('/', '\\');
            if (relative.Contains("..") || Path.IsPathRooted(relative)) throw new InvalidOperationException("The update list names a file outside the game folder.");
            entries.Add(new Entry { Hash = parts[0].ToLowerInvariant(), Size = size, Path = relative });
        }
        string baseUrl = manifestUrl.Substring(0, manifestUrl.LastIndexOf('/') + 1);
        string statePath = Path.Combine(root, "logs", "launcher-verified.txt");
        var verified = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        if (File.Exists(statePath))
            foreach (string line in File.ReadAllLines(statePath)) { int tab = line.IndexOf('\t'); if (tab > 0) verified[line.Substring(0, tab)] = line.Substring(tab + 1); }

        var needed = new List<Entry>();
        long total = 0;
        for (int i = 0; i < entries.Count && !cancelled; i++) {
            Entry e = entries[i];
            string local = Path.Combine(root, e.Path);
            var info = new FileInfo(local);
            bool ok = false;
            if (info.Exists && info.Length == e.Size) {
                // A file already checked keeps its stamp (size + time + hash) so later starts are quick.
                string stamp = e.Size + "|" + info.LastWriteTimeUtc.Ticks + "|" + e.Hash, seen;
                ok = verified.TryGetValue(e.Path, out seen) && seen == stamp;
                if (!ok && Sha256(local) == e.Hash) { verified[e.Path] = stamp; ok = true; }
            }
            if (!ok) { needed.Add(e); total += e.Size; }
            if (i % 50 == 0) { Progress((double)i / entries.Count); Detail("Checked " + i + " of " + entries.Count + " files"); }
        }
        if (cancelled) return;
        if (needed.Count == 0) { Status("Game files are up to date."); SaveState(statePath, verified); return; }

        long done = 0; var clock = Stopwatch.StartNew(); long lastBytes = 0; double lastTime = 0, speed = 0;
        byte[] buffer = new byte[1 << 16];
        for (int i = 0; i < needed.Count && !cancelled; i++) {
            Entry e = needed[i];
            string local = Path.Combine(root, e.Path), part = local + ".part";
            Directory.CreateDirectory(Path.GetDirectoryName(local));
            Status("Downloading " + (i + 1) + " of " + needed.Count + ": " + Path.GetFileName(e.Path));
            for (int attempt = 0; ; attempt++) {
                long have = File.Exists(part) ? new FileInfo(part).Length : 0;
                if (have > e.Size) { File.Delete(part); have = 0; }
                try {
                    if (have < e.Size) {
                        var request = (HttpWebRequest)WebRequest.Create(baseUrl + Uri.EscapeUriString(e.Path.Replace('\\', '/')));
                        request.UserAgent = "ValthyronLauncher";
                        if (have > 0) request.AddRange(have);
                        using (var response = (HttpWebResponse)request.GetResponse()) {
                            bool resumed = response.StatusCode == HttpStatusCode.PartialContent;
                            if (!resumed) have = 0;
                            using (Stream input = response.GetResponseStream())
                            using (var output = new FileStream(part, resumed ? FileMode.Append : FileMode.Create, FileAccess.Write)) {
                                int n;
                                while ((n = input.Read(buffer, 0, buffer.Length)) > 0) {
                                    if (cancelled) return;
                                    output.Write(buffer, 0, n); have += n;
                                    double now = clock.Elapsed.TotalSeconds;
                                    if (now - lastTime >= 0.5) {
                                        long current = done + have;
                                        speed = (current - lastBytes) / (now - lastTime); lastBytes = current; lastTime = now;
                                        Progress(total == 0 ? 1 : (double)current / total);
                                        double left = speed > 0 ? (total - current) / speed : 0;
                                        Detail(Mb(current) + " of " + Mb(total) + "  -  " + Mb((long)speed) + "/s  -  about " + (int)(left / 60) + ":" + ((int)left % 60).ToString("00") + " left");
                                    }
                                }
                            }
                        }
                    }
                    if (Sha256(part) != e.Hash) { File.Delete(part); throw new IOException("Downloaded file did not match: " + e.Path); }
                    if (File.Exists(local)) File.Delete(local);
                    File.Move(part, local);
                    verified[e.Path] = e.Size + "|" + new FileInfo(local).LastWriteTimeUtc.Ticks + "|" + e.Hash;
                    break;
                } catch (Exception ex) {
                    if (!(ex is IOException || ex is WebException) || attempt >= 4) throw;
                    Log("retry " + e.Path + ": " + ex.Message);
                    Thread.Sleep(1500 * (attempt + 1));
                }
            }
            done += e.Size;
            if (i % 20 == 0) SaveState(statePath, verified);
        }
        SaveState(statePath, verified);
    }

    static void SaveState(string path, Dictionary<string, string> verified) {
        var sb = new StringBuilder();
        foreach (var pair in verified) sb.Append(pair.Key).Append('\t').Append(pair.Value).Append("\r\n");
        File.WriteAllText(path, sb.ToString());
    }
    static string Mb(long bytes) { return bytes >= 1L << 30 ? (bytes / 1073741824.0).ToString("0.00") + " GB" : (bytes / 1048576.0).ToString("0.0") + " MB"; }
    static string Sha256(string file) {
        using (var sha = SHA256.Create()) using (var stream = new FileStream(file, FileMode.Open, FileAccess.Read, FileShare.Read, 1 << 20)) {
            var sb = new StringBuilder(64);
            foreach (byte b in sha.ComputeHash(stream)) sb.Append(b.ToString("x2"));
            return sb.ToString();
        }
    }

    // ---- server + client ----------------------------------------------------------------------

    void StartGame() {
        Marquee(); Detail("");
        Status("Starting the game server and client...");
        string renderer;
        bool openGl = settings.TryGetValue("renderer", out renderer) && renderer.Equals("opengl", StringComparison.OrdinalIgnoreCase);
        var psi = new ProcessStartInfo("powershell.exe",
            "-NoProfile -NonInteractive -ExecutionPolicy Bypass -File \"" + Path.Combine(root, "Start-952.ps1") + "\" -NoConsole" + (openGl ? " -OpenGL" : ""));
        psi.WorkingDirectory = root; psi.UseShellExecute = false; psi.CreateNoWindow = true;
        psi.RedirectStandardOutput = true; psi.RedirectStandardError = true;
        var errors = new StringBuilder(); string last = "";
        child = Process.Start(psi);
        child.ErrorDataReceived += delegate(object s, DataReceivedEventArgs e) { if (e.Data != null) { errors.AppendLine(e.Data); Log("ERR " + e.Data); } };
        child.BeginErrorReadLine();
        // The server and client inherit this pipe and keep it open, so the script's own exit (or its
        // last line) ends the wait, not end-of-stream.
        bool opened = false;
        child.OutputDataReceived += delegate(object s, DataReceivedEventArgs e) {
            if (e.Data == null) return;
            string line = e.Data.Trim();
            if (line.Length == 0) return;
            Log(line); last = line;
            if (line.StartsWith("950 world") || line.Contains("backend")) Status("Game server is starting...");
            else if (line.Contains("startup assets")) Status("Checking client files...");
            else if (line.Contains("game files")) Status("Checking game files...");
            else if (line.Contains("client started")) Status("Opening Valthyron...");
            if (line.StartsWith("Client opened")) opened = true;
            Detail(line.Length > 70 ? line.Substring(0, 70) + "..." : line);
        };
        child.BeginOutputReadLine();
        while (!child.HasExited && !opened) { if (cancelled) return; Thread.Sleep(200); }
        if (!child.HasExited) child.WaitForExit(15000);
        if (!child.HasExited) { if (!ClientRunning()) throw new InvalidOperationException("The start script did not finish. See logs\\launcher.log."); return; }
        if (child.ExitCode != 0 || errors.Length > 0 && !ClientRunning()) {
            string reason = errors.Length > 0 ? errors.ToString() : last;
            if (reason.Length > 900) reason = reason.Substring(0, 900) + "...";
            throw new InvalidOperationException(reason.Trim().Length > 0 ? reason.Trim() : "The start script stopped with code " + child.ExitCode + ".");
        }
        if (!ClientRunning()) throw new InvalidOperationException("The client did not stay open. See logs\\launcher.log.");
    }

    static bool ClientRunning() {
        foreach (string name in new[] { "rs2client-952-vulkan", "rs2client-952" })
            if (Process.GetProcessesByName(name).Length > 0) return true;
        return false;
    }
}
