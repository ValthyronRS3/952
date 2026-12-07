package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.Flags;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;

import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Round 7 stream {@code reach}: census of the placed world against the real 950 collision and the
 * real native NPC router.
 *
 * <p>The world is populated exactly as the live server does it: every region any validated placement
 * table ({@link Native950PlacedIdentities#rows()}) or {@code spawns.json} names is drained through
 * {@code Native950World.drainSpawnRegions} (modern areas, the wiki overlays, the legacy rows, clue
 * steps, the tutorial, quests...), in region order. Then, for every NPC with a non-combat option:</p>
 * <ul>
 * <li><b>Reach.</b> From the public floor around the NPC (the largest walkable component within 48
 *     tiles, doors and gates with an "Open" option passable because a player opens them, and floor that a
 *     ladder, staircase or entrance touches counted as public), is there a tile the 910
 *     {@code EntityStrategy} accepts (BEFORE), and one {@link Native950NpcReach} accepts (AFTER)? A
 *     pocket behind a bank booth or shop counter is enclosed, so it is not public floor.</li>
 * <li><b>Route.</b> For every non-combat option: does the native router's {@code npcSkill} chain claim
 *     it (native owner), would it hit the diagnostic gate (a 950 identity the 910 table calls unsafe,
 *     no owner), or go to the legacy 910 handler (safe identity, no owner)? {@code npcSkill} is called
 *     by reflection on a real {@link Native950Interactions}, so the census reads whatever chain the
 *     build it runs on has.</li>
 * </ul>
 *
 * <p>Usage: {@code t5_probe r7-reach tools/reach/NpcReachCensus.java com.rs.game.player.client.NpcReachCensus <out.tsv>}</p>
 */
public final class NpcReachCensus {
    private static final int R = 48, W = 2 * R + 1;
    private static final Set<String> ENTRY_OPS = new HashSet<String>(Arrays.asList("Climb-up", "Climb-down", "Climb",
            "Climb up", "Climb down", "Walk-up", "Walk-down", "Go-up", "Go-down", "Enter", "Exit", "Ascend", "Descend"));
    private static final Set<String> PASS_OPS = new HashSet<String>(Arrays.asList("Open", "Go-through", "Walk-through",
            "Pass-through", "Pass", "Push-open"));

    public static void main(String[] args) throws Exception {
        for (String k : new String[]{"alkharid", "ardougne", "cities", "edgeville", "falador", "havenhythe",
                "lumbridgeOverlay", "rellekka", "taverley", "varrock", "yanille"})
            System.setProperty("valthyron952." + k, "true");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
        System.setProperty(Native950SpawnScope.PROPERTY, "");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final String out = args.length > 1 ? args[1] : "npc-reach-census.tsv";
        final Native950World world = Native950World.getInstance();
        world.execute(() -> { run(world, out); return null; }).get(3600, TimeUnit.SECONDS);
        System.exit(0);
    }

    private static void run(Native950World world, String out) throws Exception {
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init(); NPCSpawnsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        // ---- populate like the live server
        TreeSet<Integer> regions = new TreeSet<Integer>();
        for (Native950PlacedIdentities.Row row : Native950PlacedIdentities.rows()) regions.add(row.regionId());
        for (int region = 0; region <= 65535; region++) if (!NPCSpawnsDataParser.native947Spawns(region).isEmpty()) regions.add(region);
        Field ds = Native950World.class.getDeclaredField("dataSpawns"); ds.setAccessible(true); ds.set(world, true);
        Field pf = Native950World.class.getDeclaredField("pendingSpawnRegions"); pf.setAccessible(true);
        @SuppressWarnings("unchecked") Set<Integer> pending = (Set<Integer>) pf.get(world);
        Method drain = Native950World.class.getDeclaredMethod("drainSpawnRegions"); drain.setAccessible(true);
        List<Integer> batch = new ArrayList<Integer>();
        for (Integer region : regions) {
            batch.add(region);
            if (batch.size() == 32 || region.equals(regions.last())) {
                for (int r : batch) World.getRegion(r, true);
                synchronized (pending) { pending.clear(); pending.addAll(batch); }
                drain.invoke(world);
                batch.clear();
            }
        }
        System.out.println("census: drained " + regions.size() + " regions; world NPCs " + World.getNPCs().size());
        // ---- a real router instance, only for its npcSkill chain
        Native950Interactions router = interactions();
        Method npcSkill = Native950Interactions.class.getDeclaredMethod("npcSkill", NPC.class, int.class);
        npcSkill.setAccessible(true);

        int interactive = 0, beforeUnreachable = 0, afterUnreachable = 0, counterOnly = 0;
        int serviceOptions = 0, nativeOptions = 0, gateOptions = 0, legacyOptions = 0;
        Map<String, int[]> byKind = new TreeMap<String, int[]>();
        Map<String, Integer> gateByLabel = new TreeMap<String, Integer>(), legacyByLabel = new TreeMap<String, Integer>();
        Map<Integer, String> bankObjects = new TreeMap<Integer, String>();
        for (int region : regions) {
            Region r = World.getRegion(region, false);
            List<WorldObject> all = r == null ? null : r.getAllObjects();
            if (all != null) for (WorldObject o : all) {
                ObjectDefinitions d = o.getDefinitions();
                if (d == null || d.options == null || bankObjects.containsKey(o.getId())) continue;
                for (String op : d.options) if ("Bank".equals(op))
                    bankObjects.put(o.getId(), d.name + " " + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
                            + " projectileClip=" + d.isProjectileCliped() + " clipType=" + d.clipType + " e.g. " + o.getX() + "," + o.getY() + "," + o.getPlane());
            }
        }
        try (PrintWriter tsv = new PrintWriter(Files.newBufferedWriter(Paths.get(out), StandardCharsets.UTF_8))) {
            tsv.println("# r7 reach census: every placed NPC with a non-combat option (world replay), 950 collision,"
                    + " public floor within " + R + " tiles (doors/gates passable). before=910 EntityStrategy, after=Native950NpcReach.");
            tsv.println("npcId\tname\tx\ty\tplane\tsource\tbefore\tafter\thow\toptions (slot:label=route)");
            for (NPC npc : World.getNPCs()) {
                if (npc == null || npc.hasFinished()) continue;
                List<String> routes = new ArrayList<String>();
                List<String> labels = new ArrayList<String>();
                boolean service = false;
                for (int slot = 1; slot <= 5; slot++) {
                    String label;
                    try { label = npc.getNative950MenuOption(slot); } catch (RuntimeException e) { label = null; }
                    if (label == null || label.isEmpty() || "null".equals(label)) continue;
                    labels.add(label);
                    if ("Attack".equalsIgnoreCase(label) || "Examine".equalsIgnoreCase(label)) continue;
                    service = true; serviceOptions++;
                    String route;
                    boolean claimed;
                    try { claimed = (Boolean) npcSkill.invoke(router, npc, slot); } catch (Exception e) { claimed = false; }
                    if (claimed) { route = "native:" + owner(npc, slot); nativeOptions++; }
                    else if (npc.isNative950DiagnosticDefinition()
                            && !Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, npc.getId())) {
                        route = "GATE"; gateOptions++; gateByLabel.merge(label, 1, Integer::sum);
                    } else { route = "legacy"; legacyOptions++; legacyByLabel.merge(label, 1, Integer::sum); }
                    routes.add(slot + ":" + label + "=" + route);
                }
                if (!service) continue;
                interactive++;
                int x = npc.getRespawnTile() == null ? npc.getX() : npc.getRespawnTile().getX();
                int y = npc.getRespawnTile() == null ? npc.getY() : npc.getRespawnTile().getY();
                int plane = npc.getPlane(), size = npc.getSize();
                boolean[][] pub = publicFloor(plane, x, y);
                boolean before = false, after = false; String how = "none";
                for (int gx = 0; gx < W && !before; gx++) for (int gy = 0; gy < W; gy++) {
                    if (!pub[gx][gy]) continue;
                    if (Native950NpcReach.adjacent(plane, x - R + gx, y - R + gy, 1, x, y, size)) { before = true; after = true; how = "adjacent"; break; }
                }
                if (!before) for (int gx = 0; gx < W && !after; gx++) for (int gy = 0; gy < W; gy++) {
                    if (!pub[gx][gy]) continue;
                    int px = x - R + gx, py = y - R + gy;
                    if (Native950NpcReach.acrossCounter(plane, px, py, 1, x, y, size)) { after = true; how = "counter@" + px + "," + py; break; }
                }
                if (!before) beforeUnreachable++;
                if (!after) afterUnreachable++;
                if (!before && after) counterOnly++;
                String kind = kind(npc.getName(), labels);
                int[] k = byKind.get(kind); if (k == null) byKind.put(kind, k = new int[3]);
                k[0]++; if (!before) k[1]++; if (!after) k[2]++;
                String source = world.authoredSource(npc);
                tsv.println(npc.getId() + "\t" + npc.getName() + "\t" + x + "\t" + y + "\t" + plane + "\t"
                        + (source == null ? (world.isAuthoredNpc(npc) ? "authored" : "legacy/other") : source) + "\t"
                        + (before ? "reachable" : "UNREACHABLE") + "\t" + (after ? "reachable" : "UNREACHABLE") + "\t" + how
                        + "\t" + String.join(", ", routes));
            }
        }
        System.out.println("NPCs with a non-combat option: " + interactive);
        System.out.println("REACH before (910 EntityStrategy only): unreachable from public floor " + beforeUnreachable);
        System.out.println("REACH after (Native950NpcReach): unreachable " + afterUnreachable + "; reachable only across a counter " + counterOnly);
        System.out.println("  by kind (NPCs / unreachable before / unreachable after):");
        for (Map.Entry<String, int[]> e : byKind.entrySet())
            System.out.println("    " + e.getKey() + "\t" + e.getValue()[0] + "\t" + e.getValue()[1] + "\t" + e.getValue()[2]);
        System.out.println("ROUTES of non-combat options: " + serviceOptions + " = native " + nativeOptions + " + diagnostic gate "
                + gateOptions + " + legacy 910 handler " + legacyOptions);
        System.out.println("  diagnostic-gate options by label: " + gateByLabel);
        System.out.println("  legacy-handler options by label: " + legacyByLabel);
        System.out.println("objects with a Bank op in the census regions:");
        for (Map.Entry<Integer, String> e : bankObjects.entrySet()) System.out.println("  " + e.getKey() + " " + e.getValue());
    }

    private static Native950Interactions interactions() throws Exception {
        int[] seed = {7, 5, 3, 1};
        Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        EmbeddedChannel channel = new EmbeddedChannel(transport);
        Player player = Player.createNative950("r7census", new WorldTile(3222, 3218, 0), channel);
        Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
        Path directory = Files.createTempDirectory("r7-reach-census-");
        Native950SaveStore store = new Native950SaveStore(directory);
        return new Native950Interactions(player, channel, new Native950Content(catalog, bank), store.load("r7census"));
    }

    /** The first native owner (npcSkill order, approximately) that claims this slot; for the report only. */
    static String owner(NPC n, int o) {
        try { if (Native950Bankers.handles(n, o)) return "Bankers"; } catch (Throwable t) { }
        try { if (Native950Shops.handles(n, o)) return "Shops"; } catch (Throwable t) { }
        try { if (Native950QuestHooks.handlesNpc(n, o)) return "QuestHooks"; } catch (Throwable t) { }
        try { if (Native950DialogueClaims.handles(n, o)) return "DialogueClaims"; } catch (Throwable t) { }
        try { if (Native950ItemSets.handles(n, o)) return "ItemSets"; } catch (Throwable t) { }
        try { if (Native950Transports.handles(n, o)) return "Transports"; } catch (Throwable t) { }
        try { if (Native950IngredientGuides.handles(n, o)) return "IngredientGuides"; } catch (Throwable t) { }
        try { if (Native950Tutorial.handles(n, o)) return "Tutorial"; } catch (Throwable t) { }
        try { if (Native950WarriorsGuild.handles(n, o)) return "WarriorsGuild"; } catch (Throwable t) { }
        try { if (Native950Leprechaun.handles(n, o)) return "Leprechaun"; } catch (Throwable t) { }
        try { if (Native950Slayer.handles(n, o)) return "Slayer"; } catch (Throwable t) { }
        try { if (Native950SummoningShop.handles(n, o)) return "SummoningShop"; } catch (Throwable t) { }
        try { if (Native950PlankSeller.handles(n, o)) return "PlankSeller"; } catch (Throwable t) { }
        try { if (Native950CraftingFourthPass.isTanner(n, o)) return "Tanner"; } catch (Throwable t) { }
        try { if (Native950Makeover.handles(n, o)) return "Makeover"; } catch (Throwable t) { }
        try { if (Native950Clothing.handles(n, o)) return "Clothing"; } catch (Throwable t) { }
        try { if (Native950Hairdresser.handles(n, o)) return "Hairdresser"; } catch (Throwable t) { }
        try { if (Native950CooksAssistant.handlesNpc(n, o)) return "CooksAssistant"; } catch (Throwable t) { }
        try { if (Native950DyeMakers.handlesNpc(n, o)) return "DyeMakers"; } catch (Throwable t) { }
        try { if (Native950Fishing.handlesOtto(n, o)) return "Otto"; } catch (Throwable t) { }
        try { if (Native950GravestoneShop.handles(n, o)) return "GravestoneShop"; } catch (Throwable t) { }
        try { if (Native950DeathLedger.handles(n, o)) return "DeathLedger"; } catch (Throwable t) { }
        try { if (Native950RunecraftingPouches.isRepairer(n, o)) return "PouchRepair"; } catch (Throwable t) { }
        try { if (Native950Fishing.isFishingSpot(n, o)) return "FishingSpot"; } catch (Throwable t) { }
        try { if (Native950Thieving.isPickpocket(n, o)) return "Pickpocket"; } catch (Throwable t) { }
        try { if (Native950Hunter.isCatchable(n, o)) return "Hunter"; } catch (Throwable t) { }
        try { if (Native950Divination.isHarvestable(n, o) || Native950Divination.isChronicleNpc(n, o)) return "Divination"; } catch (Throwable t) { }
        try { if (Native950Transcripts.handles(n, o)) return "Transcripts"; } catch (Throwable t) { }
        return "other";
    }

    static String kind(String name, List<String> ops) {
        if (ops.contains("Bank")) return "banker (Bank op)";
        if (name != null && name.contains("Grand Exchange clerk")) return "Grand Exchange clerk";
        if (ops.contains("Trade")) return "trader (Trade op)";
        for (String op : ops) if (Native950Transcripts.isTalkOption(op)) return "talk (no Trade/Bank)";
        return "other service op";
    }

    /** Public floor in the window: largest route-finder component (doors passable) plus any of 400+ tiles. */
    static boolean[][] publicFloor(int plane, int cx, int cy) {
        int bx = cx - R, by = cy - R;
        int[][] m = new int[W][W];
        boolean[][] door = new boolean[W][W], entry = new boolean[W][W];
        for (int x = 0; x < W; x++) for (int y = 0; y < W; y++) m[x][y] = World.getMask(plane, bx + x, by + y);
        for (int rx = bx >> 6; rx <= (bx + W - 1) >> 6; rx++) for (int ry = by >> 6; ry <= (by + W - 1) >> 6; ry++) {
            Region region = World.getRegion((rx << 8) | ry, true);
            List<WorldObject> all = region.getAllObjects();
            if (all != null) for (WorldObject o : all) {
                if (o.getPlane() != plane) continue;
                int t = o.getType();
                // Stairs, ladders and entrances bring players onto this plane/area: the floor they
                // touch is public even when it is not the largest walkable component in the window
                // (Lumbridge Castle's top-floor bank, the Gnome Stronghold's first-floor bank).
                ObjectDefinitions od = o.getDefinitions();
                if (od != null && od.options != null) for (String op : od.options) if (op != null && ENTRY_OPS.contains(op)) {
                    int sx = Math.max(1, od.sizeX), sy = Math.max(1, od.sizeY);
                    if ((o.getRotation() & 1) == 1) { int s = sx; sx = sy; sy = s; }
                    for (int ex = o.getX() - 1; ex <= o.getX() + sx; ex++) for (int ey = o.getY() - 1; ey <= o.getY() + sy; ey++) {
                        int gx = ex - bx, gy = ey - by;
                        if (gx >= 0 && gy >= 0 && gx < W && gy < W) entry[gx][gy] = true;
                    }
                }
                if (t > 3 && t != 9) continue;
                ObjectDefinitions d = o.getDefinitions();
                if (d == null) continue;
                // Only a door or gate a player can actually open (a "Knock-at" door, such as the one
                // into the Varrock West bankers' strip, is not a way in).
                boolean opens = false;
                if (d.options != null) for (String op : d.options) if (op != null && PASS_OPS.contains(op)) opens = true;
                if (!opens) continue;
                int gx = o.getX() - bx, gy = o.getY() - by;
                if (gx >= 0 && gy >= 0 && gx < W && gy < W) door[gx][gy] = true;
            }
        }
        final int blockedTile = Flags.FLOOR_BLOCKSWALK | Flags.FLOORDECO_BLOCKSWALK | Flags.OBJ_BLOCKSWALK_ALTERNATIVE;
        int[][] comp = new int[W][W];
        List<Integer> sizes = new ArrayList<Integer>(); sizes.add(0);
        int[] qx = new int[W * W], qy = new int[W * W];
        int[][] dirs = {{-1, 0, Flags.WALLOBJ_EAST_BLOCKSWALK_ALTERNATIVE}, {1, 0, Flags.WALLOBJ_WEST_BLOCKSWALK_ALTERNATIVE},
                {0, -1, Flags.WALLOBJ_NORTH_BLOCKSWALK_ALTERNATIVE}, {0, 1, Flags.WALLOBJ_SOUTH_BLOCKSWALK_ALTERNATIVE}};
        for (int sx = 0; sx < W; sx++) for (int sy = 0; sy < W; sy++) {
            if (comp[sx][sy] != 0 || m[sx][sy] == -1 || (m[sx][sy] & blockedTile) != 0) continue;
            int id = sizes.size(), count = 0, r = 0, w = 0;
            comp[sx][sy] = id; qx[w] = sx; qy[w++] = sy;
            while (r < w) {
                int x = qx[r], y = qy[r++]; count++;
                for (int[] d : dirs) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx < 0 || ny < 0 || nx >= W || ny >= W || comp[nx][ny] != 0) continue;
                    int mask = m[nx][ny];
                    if (mask == -1 || (mask & blockedTile) != 0) continue;
                    if ((mask & d[2]) != 0 && !door[nx][ny] && !door[x][y]) continue;
                    comp[nx][ny] = id; qx[w] = nx; qy[w++] = ny;
                }
            }
            sizes.add(count);
        }
        int largest = 0;
        for (int i = 1; i < sizes.size(); i++) if (largest == 0 || sizes.get(i) > sizes.get(largest)) largest = i;
        Set<Integer> entered = new HashSet<Integer>();
        for (int x = 0; x < W; x++) for (int y = 0; y < W; y++) if (entry[x][y] && comp[x][y] != 0) entered.add(comp[x][y]);
        boolean[][] pub = new boolean[W][W];
        for (int x = 0; x < W; x++) for (int y = 0; y < W; y++) {
            int c = comp[x][y];
            pub[x][y] = c != 0 && (c == largest || sizes.get(c) >= 400 || entered.contains(c));
        }
        return pub;
    }
}
