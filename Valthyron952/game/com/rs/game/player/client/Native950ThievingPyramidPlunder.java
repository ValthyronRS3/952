package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 thieving: Pyramid Plunder (RS3 wiki "Pyramid Plunder", "Urn (Pyramid Plunder)", "Grand gold chest",
 * "Sarcophagus (Pyramid Plunder)", "Engraved sarcophagus", "Spear trap", "Tomb door (Pyramid Plunder)",
 * "Transcript:Guardian mummy", "Map:Pyramid Plunder", "An anonymous looking door"; fetched 4 Oct 2026).
 *
 * <p><b>Cache</b> (tools/ThievingSkills15Probe950, all CACHE-PROVEN): the eight rooms are placed at x 1923-1980,
 * y 4419-4478 (region 7749) and the guardian mummy's lobby at x 1935-1950, y 4491-4506 (region 7750; the wiki's
 * map-718 pin (3286,9291) is a region remap of (1942,4491), its "Leave tomb" door 95658). Every container is a
 * per-player multiloc: urns 95637-95651 on varbits 5096-5110 (0 closed 95726/95729/95732 "Search, Check for snakes",
 * 1 opened, 2 snake 95631-95633 "Search, Charm Snake", 3 subdued 95634-95636 "Search"); the hidden urns 12576/95627 on
 * varbits 5130/5131 (0 bricks, 1..4 the same four forms); grand gold chest 95750 on 5114 (0 Search, 1 opened 95752);
 * sarcophagus 95746 on 5113 (0 Open, 1 Search); engraved sarcophagus 59795 on 5133; the four tomb doors 95659-95662 on
 * varbits 5117-5120 (0 Pick-lock, 1 Enter). Exit doors 95657 carry "Leave tomb, Quick-leave tomb"; spear traps
 * 95671/95672 "Pass". The HUD is interface 713 (onLoad key 1005 = the HUD overlay slot 1477:639) whose scripts read
 * varbit 5126 (elapsed ticks, script 6485: 300 - ticks*3/5 seconds, shown while below 500), 5127 (room level) and
 * 5128 (room number, script 323 "N / 8").
 *
 * <p><b>Wiki numbers</b>: rooms need 21 + 10 per room (hard requirement, boosts ignored); five minutes (500 ticks);
 * XP tables per room (check / search / charmed search / chest / Strength / door / trap 10); damage 1,1,1,1,1.5,1.5,2,3%
 * of maximum life points (urns at least 50); the spear trap's published chart (low 160, high 250); the sarcophagus's
 * published Strength chart (low 80 - room level, high 270 - room level) and mummy chance room/9; the engraved
 * sarcophagus (91 Thieving, 75 Runecrafting, chart low -11 high 179, mummy 8/10, Runecrafting 275 XP, sceptre of the
 * gods 1/480, drop log /1960); black ibis 1/800 improved by 1/100 per room, doubled by an equipped sceptre of the gods;
 * Pharaoh's sceptre 1/1000 from chests and sarcophagi without a swarm/mummy; the chest/sarcophagus drop tables.
 *
 * <p><b>APPROX (wiki silent)</b>, each marked in code: urn search/check and tomb-door chances, the chest's scarab chance,
 * the urn artefact weights, a charmed urn's bite chance, the door's lockpick effect, the anonymous door's failure
 * chance, the lobby/arrival tiles, the dead-end/refusal wording, bite poison strength and the sarcophagus retry cadence.
 */
final class Native950ThievingPyramidPlunder {
    private Native950ThievingPyramidPlunder() { }

    // ------------------------------------------------------------------ cache identities
    static final int GUARDIAN_MUMMY = 4476, SCARAB_SWARM = 4500, IFACE = 713;
    static final int[] MUMMIES = {20360, 20361, 20362, 20363, 20364};
    static final int ANONYMOUS_FIRST = 16543, ANONYMOUS_LAST = 16546, LOBBY_EXIT = 95658, EXIT_DOOR = 95657;
    static final int TRAP_A = 95671, TRAP_B = 95672, CHEST = 95750, SARCOPHAGUS = 95746, ENGRAVED = 59795;
    static final int URN_FIRST = 95637, URN_LAST = 95651, HIDDEN_A = 12576, HIDDEN_B = 95627;
    static final int[] DOOR_PARENTS = {95659, 95660, 95661, 95662};
    static final int VB_ELAPSED = 5126, VB_LEVEL = 5127, VB_ROOM = 5128, VB_SARCOPHAGUS = 5113, VB_CHEST = 5114,
            VB_ENGRAVED = 5133, VB_URN0 = 5096, VB_DOOR0 = 5117, VB_HIDDEN_A = 5130, VB_HIDDEN_B = 5131;
    static final int ROUND_TICKS = 500;
    static final int SNAKE_CHARM = 4605, LOCKPICK = 1523, HAIR_CLIP = 11873, MASTER_LOCKPICK = 42617, SCEPTRE_OF_THE_GODS = 21536;
    static final int PHARAOHS_SCEPTRE_3 = 9044, PHARAOHS_SCEPTRE_6 = 27090;
    /** Black ibis mask, body, legs, boots (wiki item_id bucket: the current infobox ids). */
    static final int[] BLACK_IBIS = {21534, 21532, 21533, 21535};
    // artefacts (wiki item_id bucket, names checked in dumps/items.txt)
    static final int IVORY_COMB = 9026, POTTERY_SCARAB = 9032, POTTERY_STATUETTE = 9036, STONE_SEAL = 9042, STONE_SCARAB = 9030,
            STONE_STATUETTE = 9038, GOLD_SEAL = 9040, GOLDEN_SCARAB = 9028, GOLDEN_STATUETTE = 9034,
            JEWELLED_GOLDEN = 20661, JEWELLED_DIAMOND = 21570;

    /** The Sophanem pyramid's north side, where every exit puts the player ("outside the northern entrance"). APPROX tile. */
    static final WorldTile OUTSIDE = new WorldTile(3288, 2801, 0);
    /** Inside the lobby door (95658 at 1942,4491); the mummy stands in front of it. APPROX tiles (pin remapped). */
    static final WorldTile LOBBY = new WorldTile(1942, 4492, 0), MUMMY_TILE = new WorldTile(1942, 4495, 0);

    // ------------------------------------------------------------------ wiki tables
    static final int[] CHECK_XP = {20, 30, 50, 70, 100, 150, 225, 275};
    static final int[] SEARCH_XP = {60, 90, 150, 215, 300, 450, 675, 825};
    static final int[] CHARMED_XP = {40, 60, 100, 140, 200, 300, 450, 550};
    /** wiki "Grand gold chest" #Thieving info xp1..xp8 (the Pyramid Plunder page's table gives 550 for room 8; the chest's own article, 500, is used). */
    static final int[] CHEST_XP = {40, 60, 100, 140, 200, 300, 450, 500};
    static final int[] STRENGTH_XP = {20, 30, 50, 70, 100, 150, 225, 275};
    static final int[] DOOR_XP = {40, 60, 100, 140, 200, 300, 450};
    /** wiki "Pyramid Plunder" #Damage: percent of maximum life points by room (x10 to stay integral). */
    static final int[] DAMAGE_PERMILLE = {10, 10, 10, 10, 15, 15, 20, 30};

    static int level(int room) { return 21 + 10 * (room - 1); }

    // ------------------------------------------------------------------ room geometry (map scan, region 7749)
    static final class Room {
        final int number; final WorldTile arrival; final int[][] urns, doors, traps; final int[] chest, sarcophagus, engraved; final int[][] hidden;
        Room(int number, int[] arrival, int[][] urns, int[][] doors, int[][] traps, int[] chest, int[] sarcophagus, int[] engraved, int[][] hidden) {
            this.number = number; this.arrival = new WorldTile(arrival[0], arrival[1], 0); this.urns = urns; this.doors = doors; this.traps = traps;
            this.chest = chest; this.sarcophagus = sarcophagus; this.engraved = engraved; this.hidden = hidden;
        }
        int level() { return Native950ThievingPyramidPlunder.level(number); }
        boolean contains(int x, int y) { return box[0] <= x && x <= box[1] && box[2] <= y && y <= box[3]; }
        int[] box;
    }
    static final Room[] ROOMS = {
        new Room(1, new int[]{1928, 4477},
            new int[][]{{1924,4468,95637},{1924,4469,95642},{1924,4470,95647},{1924,4471,95638},{1926,4465,95645},{1926,4467,95641},{1926,4468,95651},{1927,4465,95649},{1927,4467,95650},{1927,4468,95646},{1930,4465,95644},{1933,4469,95639},{1933,4470,95648}},
            new int[][]{{1924,4466,95662},{1925,4472,95659},{1932,4472,95660},{1933,4466,95661}},
            new int[][]{{1927,4472},{1927,4473},{1929,4472},{1929,4473}}, new int[]{1929,4468}, new int[]{1928,4464}, null, new int[0][]),
        new Room(2, new int[]{1954, 4477},
            new int[][]{{1949,4470,95638},{1949,4471,95647},{1950,4466,95648},{1951,4471,95651},{1952,4471,95642},{1953,4471,95637},{1956,4469,95641},{1956,4470,95649},{1957,4465,95646},{1957,4469,95645},{1957,4470,95640},{1959,4469,95650},{1959,4470,95644}},
            new int[][]{{1949,4465,95662},{1957,4472,95659},{1959,4465,95661},{1960,4468,95660}},
            new int[][]{{1953,4473},{1953,4474},{1955,4473},{1955,4474}}, new int[]{1954,4468}, new int[]{1949,4468}, null, new int[0][]),
        new Room(3, new int[]{1977, 4471},
            new int[][]{{1970,4459,95643},{1970,4461,95638},{1971,4457,95647},{1971,4462,95642},{1973,4464,95646},{1974,4456,95640},{1974,4457,95651},{1975,4456,95650},{1975,4457,95641},{1977,4455,95637},{1979,4457,95644},{1979,4459,95648}},
            new int[][]{{1969,4460,95662},{1974,4453,95661},{1976,4453,95660},{1980,4458,95659}},
            new int[][]{{1975,4465},{1975,4466},{1977,4465},{1977,4466}}, new int[]{1975,4459}, new int[]{1971,4455}, null, new int[0][]),
        new Room(4, new int[]{1927, 4453},
            new int[][]{{1933,4455,95642},{1935,4450,95650},{1936,4450,95645},{1936,4457,95647},{1938,4450,95640},{1938,4452,95651},{1938,4453,95646},{1939,4450,95649},{1939,4457,95643},{1940,4450,95644},{1940,4455,95641},{1940,4457,95648},{1941,4452,95639}},
            new int[][]{{1932,4450,95662},{1937,4448,95661},{1937,4459,95659},{1941,4456,95660}},
            new int[][]{{1930,4451},{1930,4453},{1931,4451},{1931,4453}}, new int[]{1936,4453}, new int[]{1933,4456}, null, new int[0][]),
        new Room(5, new int[]{1965, 4444},
            new int[][]{{1952,4449,95644},{1952,4451,95640},{1953,4452,95646},{1954,4453,95648},{1955,4444,95639},{1957,4446,95651},{1957,4447,95645},{1958,4446,95641},{1958,4447,95650},{1959,4453,95642},{1961,4449,95643},{1961,4450,95638},{1961,4451,95647}},
            new int[][]{{1952,4447,95659},{1953,4445,95660},{1957,4444,95661},{1962,4448,95662}},
            new int[][]{{1961,4443},{1961,4445},{1962,4443},{1962,4445}}, new int[]{1956,4450}, new int[]{1954,4446}, null, new int[0][]),
        new Room(6, new int[]{1928, 4424},
            new int[][]{{1924,4434,95644},{1924,4435,95649},{1924,4436,95640},{1925,4438,95645},{1927,4439,95637},{1928,4439,95642},{1929,4434,95650},{1929,4435,95641},{1930,4434,95646},{1930,4435,95651},{1931,4431,95639},{1932,4434,95648},{1932,4435,95643}},
            new int[][]{{1924,4432,95659},{1926,4440,95660},{1930,4440,95661},{1932,4432,95662}},
            new int[][]{{1926,4427},{1926,4428},{1928,4427},{1928,4428}}, new int[]{1927,4435}, new int[]{1929,4431}, null, new int[0][]),
        new Room(7, new int[]{1943, 4421},
            new int[][]{{1943,4428,95642},{1943,4430,95637},{1946,4428,95646},{1946,4429,95651},{1947,4428,95641},{1947,4429,95650},{1948,4424,95643},{1950,4423,95648},{1951,4423,95639},{1952,4423,95644},{1954,4427,95649},{1954,4428,95640},{1954,4429,95645}},
            new int[][]{{1946,4433,95659},{1949,4422,95662},{1954,4424,95661},{1955,4430,95660}},
            new int[][]{{1943,4424},{1943,4425},{1945,4424},{1945,4425}}, new int[]{1951,4428}, new int[]{1948,4432}, null,
            new int[][]{{1945,4421,HIDDEN_A},{1948,4426,HIDDEN_B}}),
        new Room(8, new int[]{1974, 4420},
            new int[][]{{1968,4430,95640},{1968,4431,95645},{1970,4428,95649},{1970,4434,95637},{1971,4428,95644},{1971,4434,95642},{1972,4428,95639},{1972,4434,95647},{1974,4435,95651},{1976,4428,95650},{1976,4429,95641},{1977,4429,95646},{1978,4431,95648}},
            new int[][]{{1967,4432,95660},{1969,4427,95659},{1973,4437,95661},{1979,4430,95662}},
            new int[][]{{1973,4423},{1973,4424},{1975,4423},{1975,4424}}, new int[]{1973,4431}, new int[]{1977,4432}, new int[]{1969,4433},
            new int[][]{{1973,4420,HIDDEN_B},{1976,4420,HIDDEN_A}}),
    };
    static {
        int[][] boxes = {{1923,1934,4463,4478},{1948,1961,4462,4478},{1968,1981,4452,4473},{1923,1943,4445,4460},{1950,1967,4440,4456},
                {1922,1934,4421,4441},{1940,1956,4418,4434},{1965,1981,4417,4438}};
        for (int i = 0; i < ROOMS.length; i++) ROOMS[i].box = boxes[i];
    }
    static boolean inPyramid(WorldTile t) {
        return t != null && t.getPlane() == 0 && t.getX() >= 1920 && t.getX() <= 1983 && t.getY() >= 4416 && t.getY() <= 4479;
    }
    static boolean inLobby(WorldTile t) {
        return t != null && t.getPlane() == 0 && t.getX() >= 1933 && t.getX() <= 1953 && t.getY() >= 4489 && t.getY() <= 4509;
    }
    static Room roomAt(WorldTile t) {
        if (!inPyramid(t)) return null;
        for (Room r : ROOMS) if (r.contains(t.getX(), t.getY())) return r;
        return null;
    }

    // ------------------------------------------------------------------ spear trap geometry (computed from the four trap tiles)
    /** Trap zone of a room: the free corridor tiles between the trap pairs, its near/far rows, outside and inside. */
    static final class Trap {
        final List<WorldTile> zone = new ArrayList<>(); final boolean alongY; final int nearRow, farRow, outside, inside, lo, hi;
        Trap(Room r) {
            int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
            for (int[] t : r.traps) { minX = Math.min(minX, t[0]); maxX = Math.max(maxX, t[0]); minY = Math.min(minY, t[1]); maxY = Math.max(maxY, t[1]); }
            alongY = maxX - minX == 2; // the pair two apart sits on the corridor walls; the adjacent pair is the run
            int runLo = alongY ? minY : minX, runHi = alongY ? maxY : maxX;
            lo = alongY ? minX : minY; hi = alongY ? maxX : maxY;
            int arrival = alongY ? r.arrival.getY() : r.arrival.getX();
            boolean fromHigh = arrival > runHi;
            nearRow = fromHigh ? runHi : runLo; farRow = fromHigh ? runLo : runHi;
            outside = fromHigh ? runHi + 1 : runLo - 1; inside = fromHigh ? runLo - 1 : runHi + 1;
            for (int run = runLo; run <= runHi; run++) for (int c = lo; c <= hi; c++) {
                int x = alongY ? c : run, y = alongY ? run : c;
                if (World.isFloorFree(0, x, y)) zone.add(new WorldTile(x, y, 0));
            }
        }
        boolean in(int x, int y) { for (WorldTile t : zone) if (t.getX() == x && t.getY() == y) return true; return false; }
        int run(WorldTile t) { return alongY ? t.getY() : t.getX(); }
        int cross(WorldTile t) { return alongY ? t.getX() : t.getY(); }
        WorldTile at(int run, int cross) { return alongY ? new WorldTile(cross, run, 0) : new WorldTile(run, cross, 0); }
        /** The corridor tile on {@code row} nearest to {@code cross}. */
        WorldTile corridor(int row, int cross) {
            WorldTile best = null; int d = Integer.MAX_VALUE;
            for (WorldTile z : zone) { WorldTile t = at(row, cross(z)); int dd = Math.abs(cross(z) - cross);
                if (dd < d && World.isFloorFree(0, t.getX(), t.getY())) { d = dd; best = t; } }
            return best;
        }
    }
    private static final Map<Room, Trap> TRAPS = new IdentityHashMap<>();
    static synchronized Trap trap(Room r) { Trap t = TRAPS.get(r); if (t == null) { World.getRegion(r.arrival.getRegionId(), true); TRAPS.put(r, t = new Trap(r)); } return t; }

    // ------------------------------------------------------------------ per-player round (not saved: logging out ends the round)
    static final class Round {
        int room = 1, elapsed; final boolean[] passed = new boolean[9]; final boolean[] lootedSarcophagus = new boolean[9];
        boolean mummySpawned, engravedMummy; Object channel;
    }
    private static final Map<Player, Round> ROUNDS = new IdentityHashMap<>();
    static synchronized Round round(Player p) { return ROUNDS.get(p); }
    /** Per-world correct tomb door index (0..3) per room; re-rolled whenever a round starts ("the doors ... change ... when a player joins"). */
    static final int[] CORRECT = new int[9];
    static IntUnaryOperator rolls = b -> ThreadLocalRandom.current().nextInt(b);

    // ------------------------------------------------------------------ verification
    private static Object verified;
    static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null) return;
        if (verified == Cache.STORE) return;
        check(GUARDIAN_MUMMY, "Guardian mummy"); check(SCARAB_SWARM, "Scarab swarm");
        for (int m : MUMMIES) check(m, "Mummy");
        object(EXIT_DOOR, "Tomb door", "Leave tomb"); object(LOBBY_EXIT, "Tomb door", "Leave tomb");
        object(TRAP_A, "Spear trap", "Pass"); object(TRAP_B, "Spear trap", "Pass");
        multiloc(CHEST, VB_CHEST, 95751, "Grand gold chest", "Search");
        multiloc(SARCOPHAGUS, VB_SARCOPHAGUS, 95747, "Sarcophagus", "Open");
        multiloc(ENGRAVED, VB_ENGRAVED, 59796, "Engraved sarcophagus", "Open");
        for (int i = 0; i < 4; i++) multiloc(DOOR_PARENTS[i], VB_DOOR0 + i, 95663, "Tomb door", "Pick-lock");
        for (int id = URN_FIRST; id <= URN_LAST; id++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d.configFileId != VB_URN0 + (id - URN_FIRST) || d.transforms == null || d.transforms.length != 5)
                throw new IllegalStateException("Changed Pyramid Plunder urn " + id);
            String[] names = {"Search", null, "Search", "Search"};
            for (int s = 0; s < 4; s++) { ObjectDefinitions f = ObjectDefinitions.getObjectDefinitions(d.transforms[s]);
                if (!"Urn".equals(f.name) || names[s] != null && !names[s].equals(f.options[0])) throw new IllegalStateException("Changed urn form " + d.transforms[s]); }
        }
        for (int id : new int[]{HIDDEN_A, HIDDEN_B}) { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d.transforms == null || d.transforms.length != 6 || !"Urn".equals(ObjectDefinitions.getObjectDefinitions(d.transforms[1]).name)) throw new IllegalStateException("Changed hidden urn " + id); }
        for (int id = ANONYMOUS_FIRST; id <= ANONYMOUS_LAST; id++) { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d.configFileId != 5122 + (id - ANONYMOUS_FIRST) || d.transforms == null || !"Search".equals(ObjectDefinitions.getObjectDefinitions(d.transforms[0]).options[0]))
                throw new IllegalStateException("Changed anonymous looking door " + id); }
        int[][] vb = {{VB_ELAPSED, 1616, 22, 31}, {VB_LEVEL, 1617, 0, 8}, {VB_ROOM, 1617, 9, 12}};
        for (int[] v : vb) { VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(v[0]);
            if (b.baseVar != v[1] || b.startBit != v[2] || b.endBit != v[3]) throw new IllegalStateException("Changed Pyramid Plunder HUD varbit " + v[0]); }
        int[] items = {SNAKE_CHARM, LOCKPICK, MASTER_LOCKPICK, SCEPTRE_OF_THE_GODS, PHARAOHS_SCEPTRE_3, PHARAOHS_SCEPTRE_6, IVORY_COMB, POTTERY_SCARAB,
                POTTERY_STATUETTE, STONE_SEAL, STONE_SCARAB, STONE_STATUETTE, GOLD_SEAL, GOLDEN_SCARAB, GOLDEN_STATUETTE, JEWELLED_GOLDEN, JEWELLED_DIAMOND};
        String[] names = {"Snake charm", "Lockpick", "Master thief's lockpick", "Sceptre of the gods", "Pharaoh's sceptre (3)", "Pharaoh's sceptre (6)",
                "Ivory comb", "Pottery scarab", "Pottery statuette", "Stone seal", "Stone scarab", "Stone statuette", "Gold seal", "Golden scarab",
                "Golden statuette", "Jewelled golden statuette", "Jewelled diamond statuette"};
        for (int i = 0; i < items.length; i++) verifyItem(items[i], names[i]);
        String[] ibis = {"Black ibis mask", "Black ibis body", "Black ibis legs", "Black ibis boots"};
        for (int i = 0; i < 4; i++) verifyItem(BLACK_IBIS[i], ibis[i]);
        verified = Cache.STORE;
    }
    private static void check(int npc, String name) {
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npc);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed Pyramid Plunder NPC " + npc);
    }
    private static void object(int id, String name, String op) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !name.equals(d.name) || d.options == null || !op.equals(d.options[0])) throw new IllegalStateException("Changed Pyramid Plunder object " + id);
    }
    private static void multiloc(int parent, int varbit, int first, String name, String op) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(parent);
        if (d == null || d.configFileId != varbit || d.transforms == null || d.transforms[0] != first) throw new IllegalStateException("Changed Pyramid Plunder multiloc " + parent);
        object(first, name, op);
    }
    private static void verifyItem(int id, String name) {
        com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed Pyramid Plunder item " + id);
    }

    // ------------------------------------------------------------------ object routing
    static boolean isUrn(int id) { return id >= URN_FIRST && id <= URN_LAST || id == HIDDEN_A || id == HIDDEN_B; }
    static int door(int id) { for (int i = 0; i < 4; i++) if (DOOR_PARENTS[i] == id) return i; return -1; }
    static boolean ours(WorldObject o) {
        if (o == null) return false; int id = o.getId();
        if (id >= ANONYMOUS_FIRST && id <= ANONYMOUS_LAST || id == LOBBY_EXIT) return true;
        if (!inPyramid(o)) return false;
        return isUrn(id) || door(id) >= 0 || id == EXIT_DOOR || id == TRAP_A || id == TRAP_B || id == CHEST || id == SARCOPHAGUS || id == ENGRAVED;
    }
    /** The form this player is shown for a multiloc parent (null for a plain loc). */
    static ObjectDefinitions form(Player p, WorldObject o) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d == null || d.transforms == null || d.configFileId < 0) return d;
        int v = p.getVarsManager().getBitValue(d.configFileId);
        if (v < 0 || v >= d.transforms.length || d.transforms[v] < 0) return null;
        return ObjectDefinitions.getObjectDefinitions(d.transforms[v]);
    }
    static boolean matches(WorldObject o, int clickedId, Player p) {
        if (p == null || !ours(o)) return false;
        ObjectDefinitions f = form(p, o);
        return f != null && f.id == clickedId;
    }
    static String option(Player p, WorldObject o, int option) {
        ObjectDefinitions f = form(p, o);
        if (f == null || f.options == null || option < 1 || option > f.options.length) return null;
        return f.options[option - 1];
    }
    static boolean accepts(Player p, WorldObject o, int option) {
        if (!ours(o) || p == null) return false;
        String op = option(p, o, option);
        return op != null && !"Examine".equalsIgnoreCase(op);
    }

    /** Stand tile for a spear trap's Pass: the corridor tile just outside the trap zone. */
    static WorldTile approach(Player p, WorldObject o, int option) {
        if (o == null || o.getId() != TRAP_A && o.getId() != TRAP_B) return null;
        Room r = roomAt(o); if (r == null) return null;
        Trap t = trap(r);
        return t.corridor(t.outside, t.cross(o));
    }

    static void use(Player p, WorldObject o, int option) {
        String op = option(p, o, option);
        if (op == null) return;
        int id = o.getId();
        if (id >= ANONYMOUS_FIRST && id <= ANONYMOUS_LAST) { searchEntrance(p); return; }
        if (id == LOBBY_EXIT) { p.useStairs(-1, new WorldTile(OUTSIDE), 0, 1); return; }
        Round round = round(p);
        if (round == null) { p.sendMessage("The guardian mummy hasn't let you plunder this tomb."); return; } // APPROX wording: an ejected player standing inside
        Room room = roomAt(o);
        if (room == null || room.number != round.room) return;
        if (id == EXIT_DOOR) { if ("Quick-leave tomb".equalsIgnoreCase(op)) leave(p, "You leave the tomb."); else confirmLeave(p); return; } // APPROX message
        if (id == TRAP_A || id == TRAP_B) { pass(p, round, room, o); return; }
        if (isUrn(id)) { urn(p, round, room, o, op); return; }
        if (id == CHEST) { chest(p, round, room); return; }
        if (id == SARCOPHAGUS) { if ("Open".equalsIgnoreCase(op)) openSarcophagus(p, round, room, false); else searchSarcophagus(p, round, room, false); return; }
        if (id == ENGRAVED) { if ("Open".equalsIgnoreCase(op)) openSarcophagus(p, round, room, true); else searchSarcophagus(p, round, room, true); return; }
        int d = door(id);
        if (d >= 0) { if ("Enter".equalsIgnoreCase(op)) enterNext(p, round, room); else pickDoor(p, round, room, d); }
    }

    // ------------------------------------------------------------------ entrance, lobby and the guardian mummy
    /** "An anonymous looking door": level 21, 20 XP, 30 damage on a failure; 41+ never fails (wiki 18 July 2022). */
    static void searchEntrance(Player p) {
        if (p.getSkills().getLevelForXp(Skills.THIEVING) < 21) { p.sendMessage("You need a Thieving level of 21 to enter the pyramid."); return; } // APPROX wording
        p.setNextAnimation(new Animation(881));
        // APPROX (wiki silent on the rate below 41): the room-1 Pyramid Plunder curve (low 59, high 249).
        boolean ok = p.getSkills().getLevelForXp(Skills.THIEVING) >= 41
                || rolls.applyAsInt(10000) < Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING), 80 - 21, 270 - 21);
        if (!ok) { damageLifePoints(p, 30); p.sendMessage("A mummified hand pushes you back from the door."); return; } // APPROX wording
        Native950Thieving.addXp(p, 20);
        p.useStairs(-1, new WorldTile(LOBBY), 1, 2);
    }
    static boolean talked(Player p) { return (Native950ThievingSkills15State.flags(p) & Native950ThievingSkills15State.PP_TALKED) != 0; }

    static void talk(Player p, NPC mummy) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ThievingSkills15State.setFlag(p, Native950ThievingSkills15State.PP_TALKED);
            List<Step> recap = steps(me("I'd like a recap, please."), say(GUARDIAN_MUMMY, "Oh, really. What exactly is it you want to know?"),
                    me("My, umm, business associate, Simon Templeton would like to inspect some of your artefacts."),
                    say(GUARDIAN_MUMMY, "What? His effrontery knows no ends. Did he inform you that the last time he was here he tried to make off with some of my bandages? He claimed they were useful in some sort of cure for his injuries."),
                    me("I'm sure he's a reformed man, now. All he wants to do is have a look."),
                    say(GUARDIAN_MUMMY, "Never. He'd sell his own mummy for a profit. Tell him that if he ever comes back here, he'll be wearing my bandages alright...around his neck...tightly!"),
                    me("I'm not sure which is more irritating: running out of drinking water all the time or being subjected to this humour."),
                    say(GUARDIAN_MUMMY, "One might call it dry humour..."), me("Taking your loot will be heaps more pleasureable after suffering through that pun."));
            List<Step> rules = steps(me("That sounds like fun; what do I do?"),
                    say(GUARDIAN_MUMMY, "You have five minutes to explore the treasure rooms and collect as many artefacts as you can."),
                    say(GUARDIAN_MUMMY, "The artefacts are in the urns, chests and sarcophagi found in each room."),
                    say(GUARDIAN_MUMMY, "There are eight treasure rooms, each subsequent room requires higher thieving skills to both enter the room and thieve from the urns and other containers."),
                    say(GUARDIAN_MUMMY, "The rewards also become more lucrative the further into the tomb you go."),
                    say(GUARDIAN_MUMMY, "You will also have to deactivate a trap in order to enter the main part of each room."),
                    say(GUARDIAN_MUMMY, "When you want to move onto the next room you need to find the correct door first."),
                    say(GUARDIAN_MUMMY, "There are four possible exits... you must open the door before finding out whether it is the exit or not."),
                    say(GUARDIAN_MUMMY, "Opening the doors require picking their locks. Having a lockpick will make this easier."),
                    menu("Do you have any more questions?", labels("How do I leave the game?", "How do I get the artefacts?", "What do I do with the artefacts I collect?", "I'm ready to give it a go now."),
                            steps(me("How do I leave the game?"), say(GUARDIAN_MUMMY, "If at any point you decide you need to leave just use a glowing door."),
                                    say(GUARDIAN_MUMMY, "The game will end and you will be taken out of the pyramid."), perform(() -> start(p))),
                            steps(me("How do I get the artefacts?"), say(GUARDIAN_MUMMY, "The artefacts are in the urns, chests and sarcophagi."),
                                    say(GUARDIAN_MUMMY, "Urns contain snakes that guard them."), say(GUARDIAN_MUMMY, "The sarcophagi take some strength to open. They take a while to open."),
                                    say(GUARDIAN_MUMMY, "Of course, Mummies have been known to take a nap in the sarcophagi, so beware."),
                                    say(GUARDIAN_MUMMY, "The golden chests generally contain better artefacts, but are also trapped with scarabs!"), perform(() -> start(p))),
                            steps(me("What do I do with the artefacts I collect?"),
                                    say(GUARDIAN_MUMMY, "There are a number of different artefacts, of three main types. The least valuable are the pottery statuettes and scarabs, and the ivory combs."),
                                    say(GUARDIAN_MUMMY, "Next are the stone scarabs, statuettes and seals, and finally the gold versions of those artefacts."),
                                    say(GUARDIAN_MUMMY, "They are not old, but are well made."), me("What do I do with artefacts once I've collected them?"),
                                    say(GUARDIAN_MUMMY, "That Simon Simpleton, I mean Templeton, will probably give you some money for them."),
                                    say(GUARDIAN_MUMMY, "He couldn't spot a real artefact if it came up to him and bit him in the face."),
                                    say(GUARDIAN_MUMMY, "He usually slinks about near the pyramid north-east of Sophanem. I expect he's trying to get some poor fools to steal things from that pyramid as well."),
                                    say(GUARDIAN_MUMMY, "I expect he'll give you more gold for some than others."), perform(() -> start(p))),
                            steps(perform(() -> start(p)))));
            return steps(say(GUARDIAN_MUMMY, "*sigh* Not another one."), me("Another what?"), say(GUARDIAN_MUMMY, "Another 'archaeologist'."),
                    say(GUARDIAN_MUMMY, "I'm not going to let you plunder my master's tomb you know."),
                    me("That's a shame. Have you got anything else I could do while I'm here?"),
                    say(GUARDIAN_MUMMY, "If it will keep you out of mischief I suppose I could set something up for you..."),
                    say(GUARDIAN_MUMMY, "I have a few rooms full of some things you humans might consider valuable, do you want to give it a go?"),
                    menu("Hmm. Pyramid Plunder or questions?", labels("I'd rather talk about artefacts a bit more.", "That sounds like fun; what do I do?", "Not right now.", "I know what I'm doing, so let's get on with it."),
                            recap, rules, steps(me("Not right now."), say(GUARDIAN_MUMMY, "Well, get out of here then.")), steps(perform(() -> start(p)))));
        }, () -> mummy != null && !mummy.hasFinished() && p.withinDistance(mummy, 6)));
    }

    /** "Start minigame": refused with the transcript's red line before the first conversation. */
    static void quickStart(Player p) {
        if (!talked(p)) { p.sendMessage("<col=EB2F2F>You should really find out what to do by talking to the guardian mummy first.</col>"); return; }
        start(p);
    }

    static synchronized void start(Player p) {
        if (p.getSkills().getLevelForXp(Skills.THIEVING) < 21) { p.sendMessage("You need a Thieving level of 21 to plunder the pyramid."); return; } // APPROX wording
        Round r = new Round(); r.channel = p.getRealChannel(); ROUNDS.put(p, r);
        for (int i = 1; i <= 8; i++) CORRECT[i] = rolls.applyAsInt(4);
        resetRoom(p, 1);
        p.useStairs(-1, new WorldTile(ROOMS[0].arrival), 0, 1);
        mountHud(p);
    }

    // ------------------------------------------------------------------ HUD 713 and variables
    /** Server value plus a direct VARBIT_LARGE (opcode 71, CONFIRMED layout): these varps carry no 947 binding, so the
     *  legacy dispatcher would count the write as a drop. */
    static void varbit(Player p, int id, int value) {
        p.getVarsManager().setVarBit(id, value);
        write(p, Native950Packets.varbitLarge(id, value));
    }
    static void resetRoom(Player p, int number) {
        Round r = round(p); if (r == null) return;
        r.room = number; r.mummySpawned = false; r.engravedMummy = false;
        for (int i = 0; i < 15; i++) varbit(p, VB_URN0 + i, 0);
        for (int i = 0; i < 4; i++) varbit(p, VB_DOOR0 + i, 0);
        varbit(p, VB_CHEST, 0); varbit(p, VB_SARCOPHAGUS, 0); varbit(p, VB_ENGRAVED, 0);
        boolean sceptre = sceptreOfTheGods(p) && number >= 7; // "Having the Sceptre equipped will offer more urns to be looted" (rooms 7 and 8 hidden urns)
        varbit(p, VB_HIDDEN_A, sceptre ? 1 : 0); varbit(p, VB_HIDDEN_B, sceptre ? 1 : 0);
        varbit(p, VB_ROOM, number); varbit(p, VB_LEVEL, level(number)); varbit(p, VB_ELAPSED, Math.min(511, r.elapsed));
    }
    static void clearVars(Player p) {
        for (int i = 0; i < 15; i++) varbit(p, VB_URN0 + i, 0);
        for (int i = 0; i < 4; i++) varbit(p, VB_DOOR0 + i, 0);
        varbit(p, VB_CHEST, 0); varbit(p, VB_SARCOPHAGUS, 0); varbit(p, VB_ENGRAVED, 0); varbit(p, VB_HIDDEN_A, 0); varbit(p, VB_HIDDEN_B, 0);
        varbit(p, VB_ROOM, 0); varbit(p, VB_LEVEL, 0); varbit(p, VB_ELAPSED, 0);
    }
    static final int ROOT = 1477, OVERLAY_WRAPPER = 637, OVERLAY_ATTACH = 639;
    static void mountHud(Player p) {
        if (!write(p, Native950Packets.openSub(ROOT, OVERLAY_ATTACH, IFACE, true))) return;
        p.getInterfaceManager().registerNativeOpen(IFACE, ROOT, OVERLAY_ATTACH);
        write(p, Native950Packets.hideInterface(ROOT, OVERLAY_WRAPPER, false));
        write(p, Native950Packets.hideInterface(ROOT, OVERLAY_ATTACH, false));
    }
    static void closeHud(Player p) {
        if (write(p, Native950Packets.closeSub(ROOT, OVERLAY_ATTACH))) p.getInterfaceManager().unregisterNativeOpen(IFACE);
    }
    private static boolean write(Player p, Native950Packets.Packet packet) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null || !p.getRealChannel().isActive()) return false;
        p.getRealChannel().write(packet); return true;
    }

    /** Once per tick: the 5-minute clock (varbit 5126 counts ticks, the HUD script formats it). */
    static void tick(Player p) {
        Round r = round(p);
        if (r == null) return;
        if (p.getRealChannel() != r.channel || !inPyramid(p) && p.getNextWorldTile() == null && !p.hasTeleported()) {
            if (!inPyramid(p) && p.getNextWorldTile() == null) end(p);
            return;
        }
        r.elapsed++;
        varbit(p, VB_ELAPSED, Math.min(511, r.elapsed));
        if (r.elapsed >= ROUND_TICKS) {
            end(p);
            p.useStairs(-1, new WorldTile(OUTSIDE), 0, 1);
            p.sendMessage("Your time is up...");
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(GUARDIAN_MUMMY, "You've had your five minutes of plundering. Now be off with you!")), () -> true));
        }
    }
    static synchronized void end(Player p) {
        Round r = ROUNDS.remove(p);
        if (r == null) return;
        clearVars(p); closeHud(p);
    }
    static void leave(Player p, String message) { end(p); p.useStairs(-1, new WorldTile(OUTSIDE), 0, 1); if (message != null) p.sendMessage(message); }
    static void confirmLeave(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(menu("Leave the tomb?", labels("Yes, leave the tomb.", "No, keep plundering."), // APPROX wording ("Reduced the amount of confirm text on the PP exit")
                steps(perform(() -> leave(p, null))), steps())), () -> round(p) != null));
    }

    // ------------------------------------------------------------------ hazards
    static int maxLifePoints(Player p) { return p.getMaxHitpoints() * 10; }
    /** Damage in life points (the engine counts ten per hit point). Pyramid Plunder damage can kill (no floor). */
    static void damageLifePoints(Player p, int lifePoints) {
        int engine = Math.max(1, (lifePoints + 5) / 10);
        // "It is possible to die" in the pyramid: the native combat owner's typeless self-hit path applies the hit with the
        // ordinary life-sign/death policy (the same path ability recoil uses), so a lethal trap or bite kills properly.
        Native950World.getInstance().nativeCombat().abilitySelfHit(p, engine);
    }
    static int roomDamage(Player p, int room, int minimumLifePoints) {
        return Math.max(minimumLifePoints, maxLifePoints(p) * DAMAGE_PERMILLE[room - 1] / 1000);
    }

    // ------------------------------------------------------------------ spear traps
    /** Walking onto an undisarmed trap tile: damage and back to where the player came from. */
    static void moved(Player p, int fromX, int fromY, int fromPlane) {
        Round round = round(p); if (round == null) return;
        Room room = ROOMS[round.room - 1];
        if (round.passed[room.number]) return;
        Trap t = trap(room);
        if (!t.in(p.getX(), p.getY())) return;
        p.resetWalkSteps();
        damageLifePoints(p, roomDamage(p, room.number, 0));
        p.sendMessage("You are hit by the spear trap!"); // APPROX wording
        WorldTile back = t.in(fromX, fromY) ? t.corridor(t.outside, t.cross(p)) : new WorldTile(fromX, fromY, fromPlane);
        p.setNextWorldTile(back);
    }
    static void pass(Player p, Round round, Room room, WorldObject o) {
        Trap t = trap(room);
        if (round.passed[room.number]) { p.sendMessage("You have already deactivated this trap."); return; } // APPROX wording
        p.setNextAnimation(new Animation(881)); // INFERRED: the generic Thieving reach sequence (frame sound 10431)
        if (t.run(o) != t.nearRow) { // "click on either of the farther squares" damages
            damageLifePoints(p, roomDamage(p, room.number, 0)); p.sendMessage("You are hit by the spear trap!"); return;
        }
        int chance = Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING), 160, 250, Native950Thieving.equipmentBonus(p, false));
        if (rolls.applyAsInt(10000) >= chance) { damageLifePoints(p, roomDamage(p, room.number, 0)); p.sendMessage("You fail to deactivate the trap and are hit by the spears."); return; } // APPROX wording
        round.passed[room.number] = true;
        Native950Thieving.addXp(p, 10);
        WorldTile inside = t.corridor(t.inside, t.cross(p));
        if (inside != null) p.addWalkSteps(inside.getX(), inside.getY(), 6, false);
        p.sendMessage("You deactivate the trap."); // APPROX wording
    }

    // ------------------------------------------------------------------ urns
    static int urnVarbit(Room room, WorldObject o) {
        if (o.getId() == HIDDEN_A) return VB_HIDDEN_A;
        if (o.getId() == HIDDEN_B) return VB_HIDDEN_B;
        return VB_URN0 + (o.getId() - URN_FIRST);
    }
    /** Normal urns: 0 closed, 1 opened, 2 snake, 3 subdued; hidden urns are the same states shifted by one (0 = bricks). */
    static int urnState(Player p, Room room, WorldObject o) {
        int v = p.getVarsManager().getBitValue(urnVarbit(room, o));
        return o.getId() == HIDDEN_A || o.getId() == HIDDEN_B ? v - 1 : v;
    }
    static void setUrn(Player p, Room room, WorldObject o, int state) {
        varbit(p, urnVarbit(room, o), o.getId() == HIDDEN_A || o.getId() == HIDDEN_B ? state + 1 : state);
    }
    /** APPROX (wiki silent: "the chance of being bitten increases in higher-numbered rooms, but decreases with higher Thieving
     *  levels"): the Pyramid Plunder curve the wiki publishes for the sarcophagus (low 80 - room level, high 270 - room level),
     *  read on the Thieving level with the Thieving boosts. */
    static int urnChance(Player p, Room room) {
        return Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING), 80 - room.level(), 270 - room.level(), Native950Thieving.equipmentBonus(p, false));
    }
    static void urn(Player p, Round round, Room room, WorldObject o, String op) {
        int state = urnState(p, room, o);
        if (state < 0 || state == 1) return;
        p.setNextFaceWorldTile(o);
        p.setNextAnimation(new Animation(881)); // INFERRED reach sequence
        int r = room.number - 1;
        if ("Check for snakes".equalsIgnoreCase(op)) {
            if (state != 0) return;
            if (rolls.applyAsInt(10000) >= urnChance(p, room)) { bite(p, room); return; }
            Native950Thieving.addXp(p, CHECK_XP[r]);
            setUrn(p, room, o, 2);
            p.sendMessage("You find a snake in the urn."); // APPROX wording
            return;
        }
        if ("Charm Snake".equalsIgnoreCase(op)) {
            if (state != 2) return;
            if (!p.getInventory().containsItem(SNAKE_CHARM, 1)) { p.sendMessage("You need a snake charm to charm the snake."); return; } // APPROX wording
            setUrn(p, room, o, 3);
            p.sendMessage("You charm the snake."); // APPROX wording
            return;
        }
        // Search. APPROX: a charmed snake halves the bite chance ("a higher chance of not getting bitten").
        int chance = urnChance(p, room);
        if (state == 3) chance = 10000 - (10000 - chance) / 2;
        if (rolls.applyAsInt(10000) >= chance) { bite(p, room); return; }
        Item artefact = new Item(urnArtefact(room.number));
        Item ibis = blackIbis(p, room.number);
        Item[] reward = ibis == null ? new Item[]{artefact} : new Item[]{artefact, ibis};
        if (!Native950Skilling.canGiveItems(p, reward)) {
            if (ibis != null && Native950Skilling.canGiveItems(p, new Item[]{ibis})) reward = new Item[]{ibis}; // "black ibis pieces ... will now replace artefacts if the player has no space"
            else { p.sendMessage("You don't have enough inventory space."); return; }
        }
        if (!Native950Skilling.giveItems(p, reward)) return;
        setUrn(p, room, o, 1);
        Native950Thieving.addXp(p, state == 3 ? CHARMED_XP[r] : SEARCH_XP[r]);
        p.addTimesStolen();
        if (ibis != null) p.sendMessage("You find a piece of Black Ibis clothing.");
        p.sendMessage("You find an artefact in the urn."); // APPROX wording
    }
    static void bite(Player p, Room room) {
        damageLifePoints(p, roomDamage(p, room.number, 50)); // "the minimum a player will take from failing to loot urns is 50 damage"
        p.getPoison().makePoisoned(Math.max(10, roomDamage(p, room.number, 50) / 10)); // APPROX poison strength (wiki: "poisoning them")
        p.sendMessage("You have been bitten by a snake!"); // APPROX wording
    }
    /** APPROX (wiki "Urn (Pyramid Plunder)" #Loot lists no rates): uniform over the artefacts whose "Rooms" range on the
     *  Pyramid Plunder rewards table includes this room. */
    static final int[][] ARTEFACT_ROOMS = {{IVORY_COMB, 1, 2}, {POTTERY_SCARAB, 1, 1}, {POTTERY_STATUETTE, 1, 3}, {STONE_SEAL, 1, 5},
            {STONE_SCARAB, 1, 7}, {STONE_STATUETTE, 1, 8}, {GOLD_SEAL, 3, 8}, {GOLDEN_SCARAB, 5, 8}, {GOLDEN_STATUETTE, 7, 8}, {JEWELLED_GOLDEN, 8, 8}};
    static int urnArtefact(int room) {
        List<Integer> pool = new ArrayList<>();
        for (int[] a : ARTEFACT_ROOMS) if (room >= a[1] && room <= a[2]) pool.add(a[0]);
        return pool.get(rolls.applyAsInt(pool.size()));
    }
    static boolean sceptreOfTheGods(Player p) {
        Item w = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        return w != null && w.getId() == SCEPTRE_OF_THE_GODS;
    }
    /** wiki "Pyramid Plunder" #Black ibis outfit: 1/800, improved by 1/100 per room, doubled with the sceptre; a piece not owned. */
    static Item blackIbis(Player p, int room) {
        int denominator = 800 - 100 * (room - 1);
        if (sceptreOfTheGods(p)) denominator /= 2;
        if (rolls.applyAsInt(denominator) != 0) return null;
        List<Integer> missing = new ArrayList<>();
        for (int id : BLACK_IBIS) if (!Native950QuestExchange.owns(p, id)) missing.add(id);
        return missing.isEmpty() ? null : new Item(missing.get(rolls.applyAsInt(missing.size())));
    }

    // ------------------------------------------------------------------ grand gold chest
    static final int[][][] CHEST_LOOT = { // wiki "Grand gold chest" #Loot, quarters
        {{STONE_SEAL, 1}, {STONE_SCARAB, 2}, {STONE_STATUETTE, 1}}, {{STONE_SCARAB, 2}, {STONE_STATUETTE, 2}},
        {{STONE_SCARAB, 1}, {STONE_STATUETTE, 2}, {GOLD_SEAL, 1}}, {{STONE_STATUETTE, 2}, {GOLD_SEAL, 2}},
        {{STONE_STATUETTE, 1}, {GOLD_SEAL, 2}, {GOLDEN_SCARAB, 1}}, {{GOLD_SEAL, 2}, {GOLDEN_SCARAB, 2}},
        {{GOLD_SEAL, 1}, {GOLDEN_SCARAB, 2}, {GOLDEN_STATUETTE, 1}}, {{GOLDEN_SCARAB, 2}, {GOLDEN_STATUETTE, 2}}};
    static final int[][][] SARCOPHAGUS_LOOT = { // wiki "Sarcophagus (Pyramid Plunder)" #Loot, quarters
        {{POTTERY_SCARAB, 1}, {POTTERY_STATUETTE, 2}, {STONE_SEAL, 1}}, {{POTTERY_STATUETTE, 2}, {STONE_SEAL, 2}},
        {{POTTERY_STATUETTE, 1}, {STONE_SEAL, 2}, {STONE_SCARAB, 1}}, {{STONE_SEAL, 2}, {STONE_SCARAB, 2}},
        {{STONE_SEAL, 1}, {STONE_SCARAB, 2}, {STONE_STATUETTE, 1}}, {{STONE_SCARAB, 2}, {STONE_STATUETTE, 2}},
        {{STONE_SCARAB, 1}, {STONE_STATUETTE, 2}, {GOLD_SEAL, 1}}, {{STONE_STATUETTE, 2}, {GOLD_SEAL, 2}}};
    /** wiki "Engraved sarcophagus" drop log (1,960 plundered): ~452 / 399 / 393 / 488 / 221. */
    static final int[][] ENGRAVED_LOOT = {{GOLD_SEAL, 452}, {GOLDEN_SCARAB, 399}, {GOLDEN_STATUETTE, 393}, {JEWELLED_GOLDEN, 488}, {JEWELLED_DIAMOND, 221}};
    static int weighted(int[][] rows) {
        int total = 0; for (int[] r : rows) total += r[1];
        int pick = rolls.applyAsInt(total);
        for (int[] r : rows) { if (pick < r[1]) return r[0]; pick -= r[1]; }
        return rows[rows.length - 1][0];
    }

    static void chest(Player p, Round round, Room room) {
        if (p.getVarsManager().getBitValue(VB_CHEST) != 0) return;
        int r = room.number - 1;
        p.setNextFaceWorldTile(new WorldTile(room.chest[0], room.chest[1], 0));
        p.setNextAnimation(new Animation(881)); // INFERRED reach sequence
        // APPROX (wiki "Grand gold chest": "can also occasionally spawn an aggressive scarab swarm", rate unpublished): room/9,
        // the published sarcophagus mummy rule for the same room.
        boolean swarm = rolls.applyAsInt(9) < room.number;
        List<Item> loot = new ArrayList<>();
        loot.add(new Item(weighted(CHEST_LOOT[r])));
        boolean sceptre = !swarm && rolls.applyAsInt(1000) == 0;
        Item ibis = blackIbis(p, room.number);
        if (ibis != null) loot.add(ibis);
        if (sceptre) loot.add(new Item(PHARAOHS_SCEPTRE_3));
        Item[] reward = loot.toArray(new Item[0]);
        if (!Native950Skilling.canGiveItems(p, reward) || !Native950Skilling.giveItems(p, reward)) { p.sendMessage("You don't have enough inventory space."); return; }
        varbit(p, VB_CHEST, 1);
        if (ibis != null) p.sendMessage("You find a piece of Black Ibis clothing.");
        if (swarm) { spawnAttacker(p, SCARAB_SWARM, new WorldTile(room.chest[0], room.chest[1], 0)); p.sendMessage("A swarm of scarabs pours out of the chest!"); } // APPROX wording
        else Native950Thieving.addXp(p, CHEST_XP[r]);
        p.addTimesStolen();
        Native950LeaguesDesert.pyramidChest(p, room.number);
        if (sceptre) foundSceptre(p, PHARAOHS_SCEPTRE_3);
    }

    // ------------------------------------------------------------------ sarcophagi (Strength) and the engraved sarcophagus (Runecrafting)
    static void openSarcophagus(Player p, Round round, Room room, boolean engraved) {
        int varbit = engraved ? VB_ENGRAVED : VB_SARCOPHAGUS;
        if (p.getVarsManager().getBitValue(varbit) != 0) return;
        if (engraved && (p.getSkills().getLevelForXp(Skills.THIEVING) < 91 || p.getSkills().getLevel(Skills.RUNECRAFTING) < 75)) {
            p.sendMessage("You need level 91 Thieving and 75 Runecrafting to open this sarcophagus."); return; } // APPROX wording
        p.getActionManager().setAction(new OpenAction(round, room, engraved));
    }
    /** "you will automatically keep attempting to open it until successful"; APPROX: one attempt every three ticks. */
    static final class OpenAction extends com.rs.game.player.actions.Action {
        final Round round; final Room room; final boolean engraved; WorldTile origin;
        OpenAction(Round round, Room room, boolean engraved) { this.round = round; this.room = room; this.engraved = engraved; }
        @Override public boolean start(Player p) { origin = new WorldTile(p); p.setNextAnimation(new Animation(881)); setActionDelay(p, 2); return process(p); }
        @Override public boolean process(Player p) { return round(p) == round && round.room == room.number && p.matches(origin) && !p.isDead(); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int chance = engraved
                    ? Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.RUNECRAFTING), -11, 179)
                    : Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.STRENGTH), 80 - room.level(), 270 - room.level());
            if (rolls.applyAsInt(10000) >= chance) { p.setNextAnimation(new Animation(881)); return 2; }
            if (engraved) p.getSkills().addXp(Skills.RUNECRAFTING, 275); else p.getSkills().addXp(Skills.STRENGTH, STRENGTH_XP[room.number - 1]);
            varbit(p, engraved ? VB_ENGRAVED : VB_SARCOPHAGUS, 1);
            // wiki: mummy chance room/9 (engraved 8/10); hard Desert achievements are not native, so the plain rates apply.
            boolean mummy = engraved ? rolls.applyAsInt(10) < 8 : rolls.applyAsInt(9) < room.number;
            if (engraved) round.engravedMummy = mummy; else round.mummySpawned = mummy;
            if (mummy) { int[] at = engraved ? room.engraved : room.sarcophagus; spawnAttacker(p, MUMMIES[rolls.applyAsInt(MUMMIES.length)], new WorldTile(at[0], at[1], 0));
                p.sendMessage("A mummy rises from the sarcophagus!"); } // APPROX wording
            else p.sendMessage("You open the sarcophagus."); // APPROX wording
            return -1;
        }
        @Override public void stop(Player p) { setActionDelay(p, 3); }
    }
    static void searchSarcophagus(Player p, Round round, Room room, boolean engraved) {
        if (p.getVarsManager().getBitValue(engraved ? VB_ENGRAVED : VB_SARCOPHAGUS) != 1 || round.lootedSarcophagus[engraved ? 0 : room.number]) return;
        p.setNextAnimation(new Animation(881)); // INFERRED reach sequence
        List<Item> loot = new ArrayList<>();
        loot.add(new Item(engraved ? weighted(ENGRAVED_LOOT) : weighted(SARCOPHAGUS_LOOT[room.number - 1])));
        boolean gods = engraved && rolls.applyAsInt(480) == 0; // wiki: base 1/480 (bad-luck mitigation not modelled)
        boolean pharaoh = !(engraved ? round.engravedMummy : round.mummySpawned) && rolls.applyAsInt(1000) == 0;
        Item ibis = engraved ? null : blackIbis(p, room.number);
        if (ibis != null) loot.add(ibis);
        if (gods) loot.add(new Item(SCEPTRE_OF_THE_GODS));
        if (pharaoh) loot.add(new Item(PHARAOHS_SCEPTRE_3));
        Item[] reward = loot.toArray(new Item[0]);
        if (!Native950Skilling.canGiveItems(p, reward) || !Native950Skilling.giveItems(p, reward)) { p.sendMessage("You don't have enough inventory space."); return; }
        round.lootedSarcophagus[engraved ? 0 : room.number] = true;
        if (ibis != null) p.sendMessage("You find a piece of Black Ibis clothing.");
        p.addTimesStolen();
        if (gods) { ejectSceptreOfTheGods(p); return; }
        if (pharaoh) foundSceptre(p, PHARAOHS_SCEPTRE_3);
    }

    static void foundSceptre(Player p, int id) {
        leave(p, null);
        p.sendMessage("The guardian mummy ejects you now that you have found the sceptre.");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(id, "You have found the pharaoh's sceptre."),
                say(GUARDIAN_MUMMY, "You have found my master's sceptre - you have been here long enough. Begone.")), () -> true));
    }
    static void ejectSceptreOfTheGods(Player p) {
        leave(p, null);
        p.sendMessage("The Guardian Mummy ejects you now that you have found the Sceptre.");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(GUARDIAN_MUMMY, "You have found the Sceptre of the Gods! - You have been here long enough. Begone.")), () -> true));
    }

    /** Mummies and scarab swarms attack only the player who woke them (wiki: "only aggressive to the player who opens its sarcophagus"). */
    static NPC spawnAttacker(Player p, int id, WorldTile near) {
        try {
            WorldTile at = Native950ArcEntity.free(near);
            if (at == null) return null;
            NPC n = NPC.createNative950Diagnostic(id, at);
            Native950World.getInstance().addAuthoredNpc(n, null, 0);
            ATTACKERS.put(n, p);
            Native950World.getInstance().nativeCombat().provoke(p, n);
            return n;
        } catch (RuntimeException | LinkageError headless) { return null; }
    }
    static final Map<NPC, Player> ATTACKERS = new IdentityHashMap<>();

    // ------------------------------------------------------------------ tomb doors
    static boolean lockpick(Player p) {
        return p.getInventory().containsItem(LOCKPICK, 1) || p.getInventory().containsItem(HAIR_CLIP, 1)
                || p.getInventory().containsItem(MASTER_LOCKPICK, 1) || Native950Toolbelt.has(p, MASTER_LOCKPICK);
    }
    static void pickDoor(Player p, Round round, Room room, int door) {
        int index = indexOf(room, door);
        if (index < 0 || p.getVarsManager().getBitValue(VB_DOOR0 + door) != 0) return;
        p.setNextAnimation(new Animation(881)); // INFERRED reach sequence
        if (room.number == 8) { leave(p, "You leave the tomb."); return; } // "picking the doors in the final room ... exit the minigame"
        // APPROX chance: the Pyramid Plunder curve (low 80 - room level, high 270 - room level); a lockpick halves the failure
        // chance ("significantly reduce the chance of the player failing ... at the cost of halving the experience gained").
        boolean pick = lockpick(p);
        int chance = Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING), 80 - room.level(), 270 - room.level(), Native950Thieving.equipmentBonus(p, false));
        if (pick) chance = 10000 - (10000 - chance) / 2;
        if (rolls.applyAsInt(10000) >= chance) { damageLifePoints(p, roomDamage(p, room.number, 0)); p.sendMessage("You fail to pick the lock."); return; } // APPROX wording
        Native950Thieving.addXp(p, pick ? DOOR_XP[room.number - 1] / 2.0 : DOOR_XP[room.number - 1]);
        if (index == CORRECT[room.number]) { varbit(p, VB_DOOR0 + door, 1); p.sendMessage("You pick the lock and the door swings open."); } // APPROX wording
        else p.sendMessage("You pick the lock, but the door leads to a dead end."); // APPROX wording
    }
    /** The room's door slot (0..3, its order in {@link Room#doors}) for door varbit index {@code door}. */
    static int indexOf(Room room, int door) {
        for (int i = 0; i < room.doors.length; i++) if (room.doors[i][2] == DOOR_PARENTS[door]) return i;
        return -1;
    }
    static void enterNext(Player p, Round round, Room room) {
        int next = room.number + 1;
        if (next > 8) { leave(p, null); return; }
        if (p.getSkills().getLevelForXp(Skills.THIEVING) < level(next)) { // "hard requirements, meaning boosts will not work"
            p.sendMessage("You need a Thieving level of " + level(next) + " to enter the next room."); return; } // APPROX wording
        resetRoom(p, next);
        p.useStairs(-1, new WorldTile(ROOMS[next - 1].arrival), 0, 1);
    }

    // ------------------------------------------------------------------ guardian mummy NPC
    private static final Map<Integer, NPC> PLACED = new java.util.HashMap<>();
    static synchronized int populate(int region) {
        if (region != MUMMY_TILE.getRegionId() || PLACED.containsKey(region)) return 0;
        try {
            NPC n = NPC.createNative950Diagnostic(GUARDIAN_MUMMY, new WorldTile(MUMMY_TILE));
            Native950World.getInstance().addAuthoredNpc(n, null, 0);
            PLACED.put(region, n);
            return 1;
        } catch (RuntimeException refused) { return 0; }
    }
    static synchronized void worldCleared() { PLACED.clear(); ATTACKERS.clear(); synchronized (Native950ThievingPyramidPlunder.class) { ROUNDS.clear(); } }
    static boolean authoredRow(int id, int x, int y, int plane) { return id == GUARDIAN_MUMMY && x == MUMMY_TILE.getX() && y == MUMMY_TILE.getY() && plane == 0; }

    static boolean handlesNpc(NPC n, int option) {
        if (n == null || n.getId() != GUARDIAN_MUMMY) return false;
        String op = n.getNative950MenuOption(option);
        return "Talk to".equalsIgnoreCase(op) || "Start minigame".equalsIgnoreCase(op) || "Recharge Sceptre".equalsIgnoreCase(op);
    }
    static void interactNpc(Player p, NPC n, int option) {
        String op = n.getNative950MenuOption(option);
        if ("Talk to".equalsIgnoreCase(op)) talk(p, n);
        else if ("Start minigame".equalsIgnoreCase(op)) quickStart(p);
        else if ("Recharge Sceptre".equalsIgnoreCase(op)) recharge(p, n);
    }

    /** Transcript "Recharge Pharaoh's sceptre" for a fully depleted sceptre: 1 jewelled golden / 6 gold / 12 stone / 24 pottery or ivory. */
    static void recharge(Player p, NPC n) {
        boolean empty = p.getInventory().containsItem(9050, 1);
        boolean any = empty || p.getInventory().containsItem(9048, 1) || p.getInventory().containsItem(9046, 1) || p.getInventory().containsItem(PHARAOHS_SCEPTRE_3, 1);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            if (!any) return steps(say(GUARDIAN_MUMMY, "You don't have any sceptres to recharge."));
            if (p.getInventory().containsItem(PHARAOHS_SCEPTRE_3, 1) && !empty && !p.getInventory().containsItem(9048, 1) && !p.getInventory().containsItem(9046, 1))
                return steps(say(GUARDIAN_MUMMY, "Your Sceptre is already fully charged, are you trying to waste my time?"));
            if (!empty) return steps(say(GUARDIAN_MUMMY, "*sigh* Oh, alright. But only if the sceptre is fully empty, I'm not wasting the King's magic..."));
            return steps(me("This sceptre seems to have run out of charges."), say(GUARDIAN_MUMMY, "You shouldn't have that thing in the first place, thief!"),
                    me("If I gave you back some of the artefacts I've taken from the tomb, would you recharge the sceptre for me?"),
                    say(GUARDIAN_MUMMY, "*sigh* Oh, alright. But only if the sceptre is fully empty, I'm not wasting the King's magic..."),
                    menu("Recharge the sceptre with:", labels("Jewelled golden artefact.", "Gold artefacts.", "Stone artefacts.", "Pottery and ivory artefacts."),
                            steps(act(() -> pay(p, new int[]{JEWELLED_GOLDEN}, 1, "You need to have the jewelled golden statuette to recharge your sceptre."))),
                            steps(act(() -> pay(p, new int[]{GOLD_SEAL, GOLDEN_SCARAB, GOLDEN_STATUETTE}, 6, "You need to have 6 gold artefacts to recharge your sceptre."))),
                            steps(act(() -> pay(p, new int[]{STONE_SEAL, STONE_SCARAB, STONE_STATUETTE}, 12, "You need to have 12 stone artefacts to recharge your sceptre."))),
                            steps(act(() -> pay(p, new int[]{POTTERY_SCARAB, POTTERY_STATUETTE, IVORY_COMB}, 24, "You need to have 24 pottery or ivory artefacts to recharge your sceptre.")))));
        }, () -> !n.hasFinished() && p.withinDistance(n, 6)));
    }
    private static List<Step> pay(Player p, int[] ids, int amount, String refusal) {
        int have = 0; for (int id : ids) have += p.getInventory().items.getNumberOf(id) + p.getInventory().items.getNumberOf(notedOf(id));
        if (have < amount || !p.getInventory().containsItem(9050, 1)) return steps(say(GUARDIAN_MUMMY, refusal));
        int left = amount;
        for (int id : ids) for (int form : new int[]{id, notedOf(id)}) { if (form <= 0 || left == 0) continue;
            int take = Math.min(left, p.getInventory().items.getNumberOf(form)); if (take > 0) { p.getInventory().deleteItem(form, take); left -= take; } }
        p.getInventory().deleteItem(9050, 1);
        p.getInventory().addItem(PHARAOHS_SCEPTRE_3, 1);
        return steps(box("You recharge your sceptre with " + (amount == 1 ? "the jewelled golden artefact" : amount == 6 ? "gold artefacts" : amount == 12 ? "stone artefacts" : "pottery and ivory artefacts") + "."));
    }
    static int notedOf(int id) {
        com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);
        return d == null ? -1 : d.getCertId();
    }
}
