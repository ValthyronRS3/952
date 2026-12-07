# 950 — Portable development snapshot

This Windows x64 bundle contains the current 950 server, both Windows client renderers, server source, gameplay data, Java runtimes and offline build dependencies. Supply the cache separately. Every launch enables all currently implemented content.

## Current update

Updated on **7 October 2026** with the fifteen-skill refinement pass, ten quests, boss mechanics and presentation improvements, and cache-based transport, quest and instance interfaces. This release uses the **traditional native 950.1 clients**; Unreal Engine 5 integrations are excluded. The paired cache remains **OpenRS2 2721**. See [update notes](docs/UPDATE-2026-10-07.md) and [validation results](VALIDATION.md).

This is an actively developed snapshot with documented gaps. Read [the privacy check](PRIVACY-CHECK.md) and LICENSING.md before sharing. **Public redistribution is not yet cleared:** Valthyron licensing and the bundled third-party client redistribution terms remain unresolved; see [LICENSING.md](LICENSING.md).

## Play

1. Keep the complete folder together on a local drive. Use a short path such as `C:\Games\950OpenSource`. The default Vulkan renderer needs the project folder path to be at most 78 characters; the initializer checks this before writing.
2. Download **Cache (Flat file)** from [OpenRS2 cache 2721 — English 950.1, September 28, 2026](https://archive.openrs2.org/caches/runescape/2721). [Direct download](https://archive.openrs2.org/caches/runescape/2721/flat-file.tar.gz).
3. Extract the archive **into this project folder**. It already contains `cache`. The result must include `cache\255\12.dat`, not `cache\cache\255\12.dat`. Allow about 24 GB for the extracted server cache, plus space for the download and the client's own local cache.
4. Double-click **Play.cmd**. No Java, Python, database, IDE or build-tool installation is required. If your graphics hardware lacks Vulkan support, use **Play-OpenGL.cmd**. A suitable installed graphics driver is required.
5. Enter a local username and a password, then press **Play Now**. The first login for that username stores the password. Every later login must use the same one. Characters are created automatically.

Do not enter a real Jagex password. An existing character has no password until the next login, and that login is the one that sets it. World 2 (Leagues) binds to `31.214.141.202`, on ports 80, 443, 8950 and 43650. World 1 binds to `87.237.52.10` on those same ports. Stop another copy using these ports first. The launcher identifies a conflicting server and its folder. Each folder's Stop button stops only its own copy. If another copy is running, use the Stop launcher in that other folder before Play.cmd here.

**Stop.cmd** closes this bundle's server and client. **Check-Setup.cmd** checks tools and cache compatibility. Launch errors remain visible; details are in `logs`.

With Windows' built-in extractor, run this from the project folder, replacing the archive path:

```powershell
tar -xzf "C:\Downloads\flat-file.tar.gz" -C .
```

Use cache **2721**. Caches **2691** and **2687** are also revision 950.1 but have different interfaces and scripts. Launch checks reject incompatible cache data.

## First launch and new areas

Play.cmd now prepares the client's startup assets directly from the supplied flat cache before opening the game. This is automatic, uses the bundled Java runtime and needs no internet. A fresh preparation imports 28,698 startup groups and 45 reference tables into roughly 40 MB of client databases. On the development machine it took about 27 seconds; the isolated prepared client then reached the login screen within 11 seconds. Timings vary with the device and filesystem cache.

Later launches use a completion marker and skip the import. Existing valid assets are reused; settings, shaders and characters are preserved. If you need to recheck/rebuild the prepared startup assets, close this client's window and run **Prepare-ClientCache.cmd**. It resumes safely after an interrupted preparation. It refuses to write while this copy's client is open.

`cache` contains the server's original game files; `client-state` contains the client's native databases. Keep `client-state` between sessions. World models, textures, audio and other assets outside the startup set still arrive from the local server as needed. The server now forwards compressed cache payloads without unnecessarily decompressing them first. This improves the transfer path but does not preload the entire world or promise an eleven-second first visit to every area.

## Move and back up

Use Stop.cmd before moving or zipping. Copy the whole folder to another Windows x64 computer, extract it, and use Play.cmd. The first launch automatically regenerates client storage paths for its new location.

Characters live in `players\modern950\players`; client preferences and its local cache live in `client-state`. Keep these when backing up your own game. This initial bundle contains no existing characters or client state. Logs and temporary files also stay here.

For a fresh shareable copy, exclude contents of `cache`, `client-state`, `players`, `server-home`, `logs` and `temp`, and any archive of a previous copy left in this folder. The shared copy never carries the cache: it is about 23 GB, it is third-party data, and the recipient downloads it from OpenRS2 using the instructions above. Keep the empty `cache` folder, CACHE.json and this README so those instructions and the pairing hash travel with the bundle. Review LICENSING.md before public distribution.

## Server settings

`server-settings.properties` includes `grandExchange.autoFill=true`, matching the development version. Set it to `false` for player-only Grand Exchange matching, then restart the server. The launcher enables the current world population and content settings automatically. About 450 simulated players populate sixteen towns by default, including world-event crowds and Fort Forinthry portables. The fort starts rebuilt. Population scale and opt-out settings are documented in [the update notes](docs/UPDATE-2026-10-03.md#launch-and-diagnostics). First startup may take longer while the population is prepared.

## Build and develop

After stopping this bundle, double-click **Build-All.cmd**. It builds/tests the Java gameplay engine, builds the full Kotlin/Java OpenNXT frontend and rebuilds the current 950 overrides, then runs protocol and cache-transfer checks. It uses the included Java 8, Java 25, Kotlin compiler and pinned offline dependencies. The normal build needs no internet. Its protocol validation needs paired cache 2721; to keep that cache outside this folder, run `./Build-All.ps1 -CachePath C:\Caches\2721\cache` in PowerShell. The public folder and archive exclude the cache.

- `Valthyron952`: gameplay engine, skills, tests and content data.
- `Valthyron952/reports`: per-skill implementation and audit write-ups. Each one cites the RS3 wiki source and the 950 cache evidence behind every implemented value, and names what could not be established. Read these before changing a skill's numbers.
- `Valthyron952/tools`: the cache and wiki probes that produced those reports. Research source, outside the engine's build; the Java probes compile against the engine jar and the Python ones need their own imports.
- `OpenNXT/src`: frontend/protocol/cache-serving source, including generated mappings.
- `OpenNXT/runtime/lib`: prebuilt server and dependencies.
- `patches/classes`: compiled 950 overrides, rebuilt by Build-950Lobby.ps1.
- `tools`: porting and diagnostic source. Optional historical Python research tools require Python and their imports; normal play and Build-All do not.
- `runtime`, `compiler`, `.gradle-valthyron`: included build/runtime tools.
- `dependencies/maven`: portable offline dependencies; build indexes regenerate locally.
- `docs/history`: prior porting notes, retained as historical context. `docs/history/ROADMAP-TOP50.txt` is the current ranked list of what to do next. This README is the portable bundle's entry point.

This is the current migration snapshot, not a complete implementation of every RuneScape system. Implemented skills, interfaces, banking, equipment, combat, drops/XP, teleports and world NPC population are included. Legacy source beyond the ported systems remains available for further development. Local diagnostic commands are enabled, including `;;item <id> <quantity>`, `;;npc <id>` and `;;obj <id>`.

See LICENSING.md for component ownership and VALIDATION.md for package checks.
