using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Runtime.InteropServices;

static class ValthyronLauncher {
    const string ConfigUrl =
        "http://127.0.0.2:8950/jav_config.ws?binaryType=2&baseConfigSource=patched&localRewrite=1&hostRewrite=0&lobbyHostRewrite=1&gameHostOverride=127.0.0.2&gamePortOverride=43650&contentRouteRewrite=0&worldUrlRewrite=0&codebaseRewrite=0&downloadMetadataSource=patched";

    [STAThread]
    static int Main(string[] args) {
        bool prepareOnly = args.Length == 1 && args[0] == "--prepare-only";
        try {
            string data = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Valthyron");
            string storage = Path.Combine(data, "client-state");
            string gameDirectory = Path.Combine(data, "client");
            string game = Path.Combine(gameDirectory, "rs2client.exe");
            Directory.CreateDirectory(storage);
            Directory.CreateDirectory(gameDirectory);
            byte[] seed = ReadSeed();
            Bundle950.PatchResult patched = Bundle950.ClientStoragePatcherV1.Build(seed, storage, false);
            byte[] gameBytes = patched.Bytes;
            string hash = Bundle950.ClientStoragePatcherV1.Hash(gameBytes);
            bool current = File.Exists(game)
                && string.Equals(Bundle950.ClientStoragePatcherV1.Hash(File.ReadAllBytes(game)), hash, StringComparison.Ordinal);
            if (!current) {
                if (GameAlreadyOpen(game)) {
                    Fail("Valthyron is already open. Close it before updating the client.");
                    return 1;
                }
                string temporary = game + "." + Guid.NewGuid().ToString("N") + ".tmp";
                File.WriteAllBytes(temporary, gameBytes);
                if (File.Exists(game)) File.Replace(temporary, game, null);
                else File.Move(temporary, game);
            }
            if (prepareOnly) {
                Console.WriteLine(hash);
                Console.WriteLine(storage);
                return 0;
            }
            Process.Start(new ProcessStartInfo {
                FileName = game,
                Arguments = "\"" + ConfigUrl + "\"",
                WorkingDirectory = gameDirectory,
                UseShellExecute = false
            });
            return 0;
        } catch (Exception failure) {
            Fail(failure.Message);
            return 1;
        }
    }

    static byte[] ReadSeed() {
        return ReadResource("Valthyron.ClientSeed", "The game client is missing from this file.");
    }

    static byte[] ReadIcon() {
        return ReadResource("Valthyron.Icon", "The Valthyron logo is missing from this file.");
    }

    static byte[] ReadResource(string name, string missing) {
        using (Stream stream = Assembly.GetExecutingAssembly().GetManifestResourceStream(name)) {
            if (stream == null) throw new InvalidOperationException(missing);
            byte[] data = new byte[stream.Length];
            int read = 0;
            while (read < data.Length) {
                int count = stream.Read(data, read, data.Length - read);
                if (count <= 0) throw new EndOfStreamException(missing);
                read += count;
            }
            return data;
        }
    }

    static bool GameAlreadyOpen(string game) {
        foreach (Process process in Process.GetProcessesByName("rs2client")) {
            try {
                if (string.Equals(process.MainModule.FileName, game, StringComparison.OrdinalIgnoreCase)) return true;
            } catch (Exception) {
            }
        }
        return false;
    }

    static void Fail(string message) {
        Console.Error.WriteLine(message);
        System.Windows.Forms.MessageBox.Show(message, "Valthyron");
    }
}

static class GameIcon {
    const int IconType = 3;
    const int GroupType = 14;
    const int GroupId = 31337;

    [DllImport("kernel32.dll", SetLastError = true, CharSet = CharSet.Unicode)]
    static extern IntPtr BeginUpdateResource(string file, bool deleteExisting);

    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool UpdateResource(IntPtr update, IntPtr type, IntPtr name, ushort language, byte[] data, uint size);

    [DllImport("kernel32.dll", SetLastError = true)]
    static extern bool EndUpdateResource(IntPtr update, bool discard);

    public static byte[] Apply(byte[] executable, byte[] icon) {
        string temporary = Path.Combine(Path.GetTempPath(), "valthyron-icon-" + Guid.NewGuid().ToString("N") + ".exe");
        File.WriteAllBytes(temporary, executable);
        try {
            Stamp(temporary, icon);
            return File.ReadAllBytes(temporary);
        } finally {
            File.Delete(temporary);
        }
    }

    static void Stamp(string executable, byte[] icon) {
        int count = BitConverter.ToUInt16(icon, 4);
        byte[] group = new byte[6 + count * 14];
        group[2] = 1;
        group[4] = (byte)count;
        group[5] = (byte)(count >> 8);
        IntPtr handle = BeginUpdateResource(executable, false);
        if (handle == IntPtr.Zero) throw new InvalidOperationException("The game icon could not be opened.");
        try {
            for (int i = 0; i < count; i++) {
                int entry = 6 + i * 16;
                int size = BitConverter.ToInt32(icon, entry + 8);
                int offset = BitConverter.ToInt32(icon, entry + 12);
                byte[] image = new byte[size];
                Buffer.BlockCopy(icon, offset, image, 0, size);
                int id = i + 1;
                Buffer.BlockCopy(icon, entry, group, 6 + i * 14, 12);
                group[6 + i * 14 + 12] = (byte)id;
                group[6 + i * 14 + 13] = (byte)(id >> 8);
                if (!UpdateResource(handle, (IntPtr)IconType, (IntPtr)id, 1033, image, (uint)image.Length))
                    throw new InvalidOperationException("The game icon could not be written.");
            }
            if (!UpdateResource(handle, (IntPtr)GroupType, (IntPtr)GroupId, 1033, group, (uint)group.Length))
                throw new InvalidOperationException("The game icon could not be written.");
        } catch {
            EndUpdateResource(handle, true);
            throw;
        }
        if (!EndUpdateResource(handle, false)) throw new InvalidOperationException("The game icon could not be saved.");
    }
}

// A double-clicked client has no config address, so it asks Windows to open rs-launch://.
// This turns that path into "start this same exe again, with the server address" and then exits.
// The second process is the one that downloads the cache and joins the world.
static class DirectLaunchPatch {
    const string ConfigUrl = "http://127.0.0.2:8950/jav_config.ws?binaryType=2&localRewrite=0";
    const int UrlRva = 0xB55370;
    const int OpenVerbRva = 0xB553B8;
    const int PathBufferRva = 0xED9000;
    const int GetCommandLineA = 0x7F53C8;
    const int ExitProcess = 0x7F5598;
    const int GetModuleFileNameA = 0x7F5710;
    const int ShellExecuteA = 0x7F5928;

    static readonly byte[] LaunchSite = new byte[] {
        0xC7, 0x44, 0x24, 0x28, 0x0A, 0x00, 0x00, 0x00, 0x4C, 0x8D, 0x05, 0xDD, 0x54, 0xB3, 0x00,
        0x45, 0x33, 0xC9, 0x48, 0xC7, 0x44, 0x24, 0x20, 0x00, 0x00, 0x00, 0x00, 0x48, 0x8D, 0x15,
        0x12, 0x55, 0xB3, 0x00, 0x33, 0xC9, 0xFF, 0x15, 0x7A, 0x5A, 0x7D, 0x00
    };

    public static void Apply(byte[] image) {
        int url = FileOffset(image, UrlRva);
        if (url < 0 || url + 72 > image.Length) throw new InvalidOperationException("The client launch address is not in this executable.");
        byte[] urlBytes = System.Text.Encoding.ASCII.GetBytes(ConfigUrl);
        if (urlBytes.Length > 71) throw new InvalidOperationException("The server address does not fit in the client.");
        for (int i = 0; i < urlBytes.Length; i++) image[url + i] = urlBytes[i];
        image[url + urlBytes.Length] = 0;

        int site = IndexOf(image, LaunchSite);
        if (site < 0) throw new InvalidOperationException("The client launch sequence was not found.");
        int siteRva = Rva(image, site);
        if (image[site + LaunchSite.Length + 13] != 0x48)
            throw new InvalidOperationException("The client launch sequence is not the expected length.");

        int stubFile = TextSlack(image);
        int stubRva = Rva(image, stubFile);
        byte[] stub = BuildStub(stubRva);
        int rawLeft = TextRawSize(image) - (stubFile - TextRaw(image));
        if (stub.Length > rawLeft) throw new InvalidOperationException("There is no room in the client for direct launch.");
        for (int i = 0; i < stub.Length; i++) {
            if (image[stubFile + i] != 0) throw new InvalidOperationException("The client launch area is already in use.");
        }
        Buffer.BlockCopy(stub, 0, image, stubFile, stub.Length);
        SetTextVirtualSize(image, (stubFile - TextRaw(image)) + stub.Length);

        int displacement = stubRva - (siteRva + 5);
        image[site] = 0xE9;
        Write32(image, site + 1, displacement);
        for (int i = 5; i < LaunchSite.Length + 13; i++) image[site + i] = 0x90;
    }

    static byte[] BuildStub(int stubRva) {
        Asm asm = new Asm(stubRva);
        asm.XorEcx();
        asm.CallIat(GetCommandLineA);
        asm.TestRax();
        asm.Jz("relaunch");
        asm.MovRcxRax();
        asm.LeaRdx(UrlRva);
        asm.Mark("scan");
        asm.Emit(0x8A, 0x01);
        asm.TestAl();
        asm.Jz("relaunch");
        asm.Emit(0x49, 0x89, 0xC8);
        asm.Emit(0x49, 0x89, 0xD1);
        asm.Mark("cmp");
        asm.Emit(0x41, 0x8A, 0x01);
        asm.TestAl();
        asm.Jz("exit");
        asm.Emit(0x41, 0x3A, 0x00);
        asm.Jne("next");
        asm.Emit(0x49, 0xFF, 0xC0);
        asm.Emit(0x49, 0xFF, 0xC1);
        asm.Jmp("cmp");
        asm.Mark("next");
        asm.Emit(0x48, 0xFF, 0xC1);
        asm.Jmp("scan");
        asm.Mark("relaunch");
        asm.XorEcx();
        asm.LeaRdx(PathBufferRva);
        asm.Emit(0x41, 0xB8, 0x04, 0x01, 0x00, 0x00);
        asm.CallIat(GetModuleFileNameA);
        asm.Emit(0x85, 0xC0);
        asm.Jz("exit");
        asm.Emit(0x3D, 0x04, 0x01, 0x00, 0x00);
        asm.Jae("exit");
        asm.Emit(0xC7, 0x44, 0x24, 0x28, 0x0A, 0x00, 0x00, 0x00);
        asm.LeaR9(UrlRva);
        asm.Emit(0x48, 0xC7, 0x44, 0x24, 0x20, 0x00, 0x00, 0x00, 0x00);
        asm.LeaR8(PathBufferRva);
        asm.LeaRdx(OpenVerbRva);
        asm.XorEcx();
        asm.CallIat(ShellExecuteA);
        asm.Mark("exit");
        asm.XorEcx();
        asm.CallIat(ExitProcess);
        return asm.Finish();
    }

    sealed class Asm {
        readonly int origin;
        readonly List<byte> code = new List<byte>();
        readonly Dictionary<string, int> labels = new Dictionary<string, int>();
        readonly List<int> jumpAt = new List<int>();
        readonly List<string> jumpTo = new List<string>();
        readonly List<int> ripAt = new List<int>();
        readonly List<int> ripTarget = new List<int>();

        public Asm(int origin) { this.origin = origin; }
        public void Mark(string name) { labels[name] = code.Count; }
        public void Emit(params byte[] bytes) { code.AddRange(bytes); }
        public void XorEcx() { Emit(0x33, 0xC9); }
        public void TestRax() { Emit(0x48, 0x85, 0xC0); }
        public void TestAl() { Emit(0x84, 0xC0); }
        public void MovRcxRax() { Emit(0x48, 0x89, 0xC1); }
        public void Jz(string name) { Jump(0x74, name); }
        public void Jne(string name) { Jump(0x75, name); }
        public void Jae(string name) { Jump(0x73, name); }
        public void Jmp(string name) { Jump(0xEB, name); }
        void Jump(byte opcode, string name) {
            Emit(opcode, 0);
            jumpAt.Add(code.Count - 1);
            jumpTo.Add(name);
        }
        public void LeaRdx(int rva) { Rip(new byte[] { 0x48, 0x8D, 0x15 }, rva); }
        public void LeaR8(int rva) { Rip(new byte[] { 0x4C, 0x8D, 0x05 }, rva); }
        public void LeaR9(int rva) { Rip(new byte[] { 0x4C, 0x8D, 0x0D }, rva); }
        public void CallIat(int rva) { Rip(new byte[] { 0xFF, 0x15 }, rva); }
        void Rip(byte[] prefix, int rva) {
            Emit(prefix);
            ripAt.Add(code.Count);
            ripTarget.Add(rva);
            Emit(0, 0, 0, 0);
        }
        public byte[] Finish() {
            for (int i = 0; i < jumpAt.Count; i++) {
                int at = jumpAt[i];
                int disp = labels[jumpTo[i]] - (at + 1);
                if (disp < -128 || disp > 127) throw new InvalidOperationException("Direct-launch branch does not fit.");
                code[at] = (byte)disp;
            }
            for (int i = 0; i < ripAt.Count; i++) {
                int at = ripAt[i];
                int disp = ripTarget[i] - (origin + at + 4);
                code[at] = (byte)disp;
                code[at + 1] = (byte)(disp >> 8);
                code[at + 2] = (byte)(disp >> 16);
                code[at + 3] = (byte)(disp >> 24);
            }
            return code.ToArray();
        }
    }

    static int IndexOf(byte[] image, byte[] needle) {
        int found = -1;
        for (int i = 0; i <= image.Length - needle.Length; i++) {
            bool match = true;
            for (int j = 0; j < needle.Length; j++) if (image[i + j] != needle[j]) { match = false; break; }
            if (!match) continue;
            if (found >= 0) throw new InvalidOperationException("The client launch sequence appears more than once.");
            found = i;
        }
        return found;
    }

    static int TextRaw(byte[] image) { return Section(image, 20); }
    static int TextRawSize(byte[] image) { return Section(image, 16); }
    static int TextSlack(byte[] image) {
        int raw = TextRaw(image);
        int virtualSize = Section(image, 8);
        int rawSize = TextRawSize(image);
        if (virtualSize < 0 || virtualSize >= rawSize) throw new InvalidOperationException("The client has no launch padding.");
        return raw + virtualSize;
    }
    static void SetTextVirtualSize(byte[] image, int virtualSize) {
        int header = SectionHeader(image);
        int next = NextSectionRva(image, header);
        int rva = BitConverter.ToInt32(image, header + 12);
        if (rva + virtualSize > next) throw new InvalidOperationException("Direct launch would overlap the next part of the client.");
        Write32(image, header + 8, virtualSize);
    }
    static int Section(byte[] image, int field) {
        return BitConverter.ToInt32(image, SectionHeader(image) + field);
    }
    static int SectionHeader(byte[] image) {
        int pe = BitConverter.ToInt32(image, 0x3C);
        int size = BitConverter.ToUInt16(image, pe + 20);
        int count = BitConverter.ToUInt16(image, pe + 6);
        int first = pe + 24 + size;
        for (int i = 0; i < count; i++) {
            int header = first + i * 40;
            if (image[header] == (byte)'.' && image[header + 1] == (byte)'t') return header;
        }
        throw new InvalidOperationException("The client executable has no code section.");
    }
    static int NextSectionRva(byte[] image, int header) {
        int pe = BitConverter.ToInt32(image, 0x3C);
        int size = BitConverter.ToUInt16(image, pe + 20);
        int count = BitConverter.ToUInt16(image, pe + 6);
        int first = pe + 24 + size;
        int index = (header - first) / 40;
        if (index + 1 >= count) return int.MaxValue;
        return BitConverter.ToInt32(image, first + (index + 1) * 40 + 12);
    }
    static int FileOffset(byte[] image, int rva) {
        int pe = BitConverter.ToInt32(image, 0x3C);
        int size = BitConverter.ToUInt16(image, pe + 20);
        int count = BitConverter.ToUInt16(image, pe + 6);
        int first = pe + 24 + size;
        for (int i = 0; i < count; i++) {
            int header = first + i * 40;
            int virtualSize = BitConverter.ToInt32(image, header + 8);
            int section = BitConverter.ToInt32(image, header + 12);
            int rawSize = BitConverter.ToInt32(image, header + 16);
            int raw = BitConverter.ToInt32(image, header + 20);
            int span = virtualSize > rawSize ? virtualSize : rawSize;
            if (rva >= section && rva < section + span) return raw + (rva - section);
        }
        return -1;
    }
    static int Rva(byte[] image, int fileOffset) {
        int pe = BitConverter.ToInt32(image, 0x3C);
        int size = BitConverter.ToUInt16(image, pe + 20);
        int count = BitConverter.ToUInt16(image, pe + 6);
        int first = pe + 24 + size;
        for (int i = 0; i < count; i++) {
            int header = first + i * 40;
            int section = BitConverter.ToInt32(image, header + 12);
            int rawSize = BitConverter.ToInt32(image, header + 16);
            int raw = BitConverter.ToInt32(image, header + 20);
            if (fileOffset >= raw && fileOffset < raw + rawSize) return section + (fileOffset - raw);
        }
        throw new InvalidOperationException("The launch code is outside the client file.");
    }
    static void Write32(byte[] image, int offset, int value) {
        image[offset] = (byte)value;
        image[offset + 1] = (byte)(value >> 8);
        image[offset + 2] = (byte)(value >> 16);
        image[offset + 3] = (byte)(value >> 24);
    }
}
