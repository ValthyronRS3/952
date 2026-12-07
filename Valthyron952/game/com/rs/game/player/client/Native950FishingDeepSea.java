package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * SKILLS15 fishing: the Deep Sea Fishing hub (wiki "Deep Sea Fishing", "Deep Sea Fishing hub" and every spot page,
 * fetched 4 Oct 2026). The hub is mapped in the 2721 cache (rowboat 110591, bank boat 110860, magical nets 110857, the
 * Bang ladder 110808 - tools/skills15-fishing/DsfMapProbe.java); its fishing spots are NPCs nothing placed. The wiki's
 * mapID 704 pins are offset by (1984, 6976): the rowboat's pin (152,129) is its cache tile 2136,7105 exactly.
 *
 * <p>What is here: the spot population and its movement, the special spots the ordinary journey cannot express (the
 * swarm's level-weighted table, magical fishing spots and their bait, the electrified jellyfish debuff, fishing
 * frenzy with its streak HUD 1938), the hub's shared loot table and the per-catch rules. The hub's people, objects and
 * items are {@link Native950FishingDeepSeaPeople}; the module seam is {@link Native950BSysDeepSeaFishing}.
 *
 * <p>Ordinary catches (minnows, jellyfish, sailfish, the magical spots' creatures, the swarm) run through
 * {@link Native950Fishing.Journey} from rows in fishing-spots-950.tsv, so tools, boosts, urns, porters and pets apply.
 */
public final class Native950FishingDeepSea {
    private Native950FishingDeepSea() { }

    // ------------------------------------------------------------------ ids (all pinned in fishing-fourthpass-950.properties)

    static final int GOOMAH = 25190, GREGG = 25191, MISTY = 25192, JUDD = 25253;
    static final int FRENZY = 25210, MAGICAL = 25215, SEA_TURTLE = 25216, MANTA_RAY = 25217, GREAT_WHITE = 25218,
            MINNOW_SHOAL = 25219, SWARM = 25220, SAILFISH = 25221, SWIFT_SAILFISH = 25222, GREEN = 25223, BLUE = 25224,
            GREEN_ELECTRIC = 25225, BLUE_ELECTRIC = 25226, CALM_FISH = 25245, FRENZY_FISH = 25246, CALM_SAILFISH = 25247;
    static final int MINNOWS = 42241, TURTLE_BAIT = 42238, MANTA_BAIT = 42239, SHARK_BAIT = 42240;
    static final int BOTTLE = 42282, BARREL = 42283, BROKEN_ROD = 42284, FISHBOWL = 42285, NOTES = 42286, RING = 42287;

    /** Wiki mapID 704 -> world offset (rowboat pin 152,129 = cache 110591 at 2136,7105). */
    static final int OX = 1984, OY = 6976;
    static WorldTile pin(int x, int y) { return new WorldTile(OX + x, OY + y, 0); }

    /** The hub's four map regions (x 2048-2175, y 7040-7167). */
    static boolean hubRegion(int region) { return region == 8302 || region == 8303 || region == 8558 || region == 8559; }
    static boolean inHub(WorldTile t) { return t != null && t.getPlane() == 0 && t.getX() >= 2040 && t.getX() <= 2175 && t.getY() >= 7040 && t.getY() <= 7167; }

    // ------------------------------------------------------------------ pins (wiki FishingSpotLocLine / NPC map, mapID 704)

    static final int[][] MINNOW_PINS = {{142, 117}, {154, 108}};
    /** Pin order; groups are consecutive pairs (Magical fishing spot: "four groups of magical fishing spots with two spots each"). */
    static final int[][] MAGICAL_PINS = {{152, 123}, {148, 137}, {143, 147}, {134, 154}, {118, 138}, {104, 134}, {114, 126}, {109, 118}};
    static final int[][] SWARM_PINS = {{108, 103}, {110, 103}, {112, 103}, {114, 103}};
    static final int[][] JELLY_PINS = {{106, 150}, {103, 142}, {109, 144}, {117, 147}, {123, 142}, {117, 168}, {125, 169}, {120, 162}, {124, 159}, {122, 150}};
    static final int[][] SAILFISH_PINS = {{160, 160}, {154, 148}};
    static final int[] SWIFT_PIN = {165, 153}, CALM_PIN = {159, 155};
    /** Fishing frenzy has no pins ("Towards the north-west portion of the platform"): candidates are found in this box. */
    static final int[] FRENZY_BOX = {2056, 7104, 2081, 7133};
    static final int FRENZY_SPOTS = 8; // Fish (Fishing frenzy): "The eight normal 'fling fish' spots"

    // ------------------------------------------------------------------ randomness and timing (tests pin it)

    static java.util.function.DoubleSupplier rolls = Native950FishingSkills15.rolls;
    static double roll() { return rolls == null ? Math.random() : rolls.getAsDouble(); }
    static int between(int lo, int hi) { return lo + (int) Math.min(hi - lo, Math.floor(roll() * (hi - lo + 1))); }

    /** Fishing spot: "on average every 4 minutes and 12 seconds" (420 ticks). APPROX (wiki silent on the spread): 320-520. */
    static int moveTimer() { return between(320, 520); }
    /** Swift sailfish: "lasts a shorter amount of time". APPROX: 100-200 ticks. */
    static int swiftTimer() { return between(100, 200); }
    /** Calm sailfish: "spawn rarely, and last a longer amount of time". APPROX: 1 in 20 regular moves, 600 ticks. */
    static final int CALM_SAILFISH_CHANCE = 20, CALM_SAILFISH_TICKS = 600;
    /** Jellyfish: "change randomly between normal and electrified green and blue". APPROX: every 200-400 ticks, 1 in 4 electrified. */
    static int jellyTimer() { return between(200, 400); }
    /** Frenzy/calm fish: "despawn after approximately a minute" (100 ticks); APPROX 1 in 40 flings spawns one. */
    static final int SPECIAL_FISH_TICKS = 100, SPECIAL_FISH_CHANCE = 40;

    // ------------------------------------------------------------------ world state (native world thread only)

    static final class Spot {
        final String kind; final int index; final int size;
        WorldTile tile; NPC npc; int npcId; int timer; int flings;
        Spot(String kind, int index, int size, WorldTile tile, int npcId) { this.kind = kind; this.index = index; this.size = size; this.tile = tile; this.npcId = npcId; }
    }

    private static final List<Spot> SPOTS = new ArrayList<>();
    /** Magical fishing spot groups: the creature attracted (0 = none) and the fish left of its 50. */
    static final int[] GROUP_CREATURE = new int[4], GROUP_LEFT = new int[4];
    static final int MAGICAL_CATCHES = 50;
    private static boolean built;

    static synchronized List<Spot> spots() { return Collections.unmodifiableList(new ArrayList<>(SPOTS)); }

    /** Builds the hub's spot table once (needs the map's collision, so it runs when a hub region populates). */
    static synchronized void build() {
        if (built) return;
        built = true;
        for (int i = 0; i < MINNOW_PINS.length; i++) SPOTS.add(new Spot("minnow", i, 2, water(pin(MINNOW_PINS[i][0], MINNOW_PINS[i][1]), 2), MINNOW_SHOAL));
        for (int i = 0; i < MAGICAL_PINS.length; i++) SPOTS.add(new Spot("magical", i, 1, water(pin(MAGICAL_PINS[i][0], MAGICAL_PINS[i][1]), 1), MAGICAL));
        for (int i = 0; i < SWARM_PINS.length; i++) SPOTS.add(new Spot("swarm", i, 2, water(pin(SWARM_PINS[i][0], SWARM_PINS[i][1]), 2), SWARM));
        for (int i = 0; i < JELLY_PINS.length; i++) SPOTS.add(new Spot("jelly", i, 1, water(pin(JELLY_PINS[i][0], JELLY_PINS[i][1]), 1), jellyKind()));
        for (int i = 0; i < SAILFISH_PINS.length; i++) SPOTS.add(new Spot("sailfish", i, 1, water(pin(SAILFISH_PINS[i][0], SAILFISH_PINS[i][1]), 1), SAILFISH));
        SPOTS.add(new Spot("swift", 0, 1, water(pin(SWIFT_PIN[0], SWIFT_PIN[1]), 1), SWIFT_SAILFISH));
        List<WorldTile> frenzy = frenzyCandidates();
        for (int i = 0; i < FRENZY_SPOTS && i < frenzy.size(); i++) SPOTS.add(new Spot("frenzy", i, 1, frenzy.get(i * Math.max(1, frenzy.size() / FRENZY_SPOTS)), FRENZY));
        for (Spot s : SPOTS) s.timer = timer(s);
        Arrays.fill(GROUP_CREATURE, 0); Arrays.fill(GROUP_LEFT, 0);
    }

    static int timer(Spot s) {
        switch (s.kind) {
            case "minnow": case "sailfish": return moveTimer();
            case "swift": return swiftTimer();
            case "jelly": return jellyTimer();
            case "calm": case "special": return s.timer > 0 ? s.timer : SPECIAL_FISH_TICKS;
            default: return 0; // magical, swarm and frenzy spots do not move on a clock
        }
    }

    /** "Any of the spots where green blubber jellyfish appear may occasionally turn into blue ... electrify itself". */
    static int jellyKind() {
        boolean blue = roll() < 0.5, electric = roll() < 0.25;
        return blue ? (electric ? BLUE_ELECTRIC : BLUE) : (electric ? GREEN_ELECTRIC : GREEN);
    }

    /** Places every spot standing in {@code region} (module populateRegion). */
    static synchronized int populateRegion(int region) {
        if (!hubRegion(region) || Cache.STORE == null || !Cache.isFlatReadOnly()) return 0;
        build();
        int placed = 0;
        for (Spot s : SPOTS) if (s.npc == null && s.tile.getRegionId() == region && place(s)) placed++;
        return placed;
    }

    static boolean place(Spot s) {
        try {
            NPC npc = NPC.createNative950Diagnostic(s.npcId, new WorldTile(s.tile));
            Native950World.getInstance().addAuthoredNpc(npc, null, 0);
            s.npc = npc;
            return true;
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Deep Sea Fishing spot " + s.npcId + " refused at " + s.tile + ": " + refused.getMessage());
            return false;
        }
    }

    static void remove(Spot s) {
        NPC npc = s.npc;
        s.npc = null;
        if (npc == null) return;
        try { Native950World.getInstance().removeAuthoredNpc(npc); } catch (RuntimeException ignored) { }
        World.removeNative950Npc(npc);
    }

    /** Replace the spot's NPC with another form or tile (a spot "moves" or "changes"); anyone fishing it stops. */
    static void replace(Spot s, int npcId, WorldTile tile) {
        boolean wasPlaced = s.npc != null;
        remove(s);
        s.npcId = npcId;
        if (tile != null) s.tile = tile;
        if (wasPlaced) place(s);
    }

    static synchronized Spot spotOf(NPC npc) { for (Spot s : SPOTS) if (s.npc == npc && npc != null) return s; return null; }

    static synchronized void worldCleared() {
        for (Spot s : SPOTS) s.npc = null;
        SPOTS.clear(); built = false;
        Arrays.fill(GROUP_CREATURE, 0); Arrays.fill(GROUP_LEFT, 0);
    }

    /** One world tick: spots move, jellyfish change, the swift and calm sailfish come and go. */
    static synchronized void worldTick() {
        if (!built) return;
        for (Spot s : new ArrayList<>(SPOTS)) {
            if (s.npc == null || s.timer <= 0 || --s.timer > 0) continue;
            switch (s.kind) {
                case "minnow":
                    replace(s, MINNOW_SHOAL, nearbyWater(pin(MINNOW_PINS[s.index][0], MINNOW_PINS[s.index][1]), s));
                    s.timer = moveTimer(); break;
                case "sailfish":
                    replace(s, SAILFISH, nearbyWater(pin(SAILFISH_PINS[s.index][0], SAILFISH_PINS[s.index][1]), s));
                    s.timer = moveTimer();
                    if (roll() * CALM_SAILFISH_CHANCE < 1 && find("calm") == null) {
                        Spot calm = new Spot("calm", 0, 2, water(pin(CALM_PIN[0], CALM_PIN[1]), 2), CALM_SAILFISH);
                        calm.timer = CALM_SAILFISH_TICKS; SPOTS.add(calm); place(calm);
                    }
                    break;
                case "swift":
                    replace(s, SWIFT_SAILFISH, nearbyWater(pin(SWIFT_PIN[0], SWIFT_PIN[1]), s));
                    s.timer = swiftTimer(); break;
                case "jelly":
                    replace(s, jellyKind(), null);
                    s.timer = jellyTimer(); break;
                case "calm": case "special":
                    remove(s); SPOTS.remove(s); break;
                default: break;
            }
        }
    }

    static Spot find(String kind) { for (Spot s : SPOTS) if (s.kind.equals(kind)) return s; return null; }

    // ------------------------------------------------------------------ tiles

    /**
     * The nearest free tile (radius 0-8) whose footprint is water and touches a standable tile; the pin itself when none.
     * APPROX: the wiki's spot pins are map-icon positions, several of them 2-8 tiles out from the docks the cache map makes
     * walkable (the jellyfish especially), so each spot stands on the nearest fishable water to its pin.
     */
    static WorldTile water(WorldTile pin, int size) {
        Spot probe = new Spot("probe", 0, size, null, -1);
        for (int r = 0; r <= 8; r++)
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                WorldTile t = new WorldTile(pin.getX() + dx, pin.getY() + dy, pin.getPlane());
                if (fishable(t, size) && !taken(t, probe)) return t;
            }
        return pin;
    }

    static boolean fishable(WorldTile t, int size) {
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++)
            if (World.isFloorFree(t.getPlane(), t.getX() + x, t.getY() + y, 1)) return false;
        for (int i = 0; i < size; i++)
            if (World.isFloorFree(t.getPlane(), t.getX() - 1, t.getY() + i, 1) || World.isFloorFree(t.getPlane(), t.getX() + size, t.getY() + i, 1)
                    || World.isFloorFree(t.getPlane(), t.getX() + i, t.getY() - 1, 1) || World.isFloorFree(t.getPlane(), t.getX() + i, t.getY() + size, 1)) return true;
        return false;
    }

    /** "move to a nearby game square": another fishable tile within 3 of the pin, not the current one, not taken. */
    static WorldTile nearbyWater(WorldTile pin, Spot s) {
        List<WorldTile> options = new ArrayList<>();
        for (int dx = -3; dx <= 3; dx++) for (int dy = -3; dy <= 3; dy++) {
            WorldTile t = new WorldTile(pin.getX() + dx, pin.getY() + dy, 0);
            if (!t.matches(s.tile) && fishable(t, s.size) && !taken(t, s)) options.add(t);
        }
        return options.isEmpty() ? s.tile : options.get((int) Math.min(options.size() - 1, Math.floor(roll() * options.size())));
    }

    static boolean taken(WorldTile t, Spot self) {
        for (Spot o : SPOTS) if (o != self && o.tile != null && Math.abs(o.tile.getX() - t.getX()) < Math.max(o.size, self.size) + 1
                && Math.abs(o.tile.getY() - t.getY()) < Math.max(o.size, self.size) + 1) return true;
        return false;
    }

    /** APPROX (wiki silent on frenzy tiles): every fishable water tile in the north-west box, in a stable order. */
    static List<WorldTile> frenzyCandidates() {
        List<WorldTile> out = new ArrayList<>();
        for (int y = FRENZY_BOX[3]; y >= FRENZY_BOX[1]; y--) for (int x = FRENZY_BOX[0]; x <= FRENZY_BOX[2]; x++) {
            WorldTile t = new WorldTile(x, y, 0);
            if (fishable(t, 1)) out.add(t);
        }
        return out;
    }

    // ------------------------------------------------------------------ the swarm

    /**
     * Swarm: "The player's Fishing level determines the fish that are caught ... You have a chance to catch fish both
     * above and below your current level - this chance diminishes the higher/lower level it is. Your catch rate on trying
     * to catch high level fish isn't great as it still uses your current level" (Mod Timbo). Rows: the Swarm loot table
     * with its availability levels (cavefish 75, rocktail 79, blue blubber jellyfish 80, sailfish 81, everything else 68).
     * APPROX (wiki silent on the weights): weight exp(-|level - fish level| / 4) and a x3.3 catch chance, which reproduce
     * the wiki's level-99 sample (sailfish 64.1%, blue jellyfish 22.2%, rocktail 10.2%, cavefish 3.0%, manta 0.5%) to within a
     * few points and its "around 130,000 experience per hour at level 99" - see status/fishing-report.md.
     */
    static final Object[][] SWARM_TABLE = {
            {"LEATHER_GLOVES", 68}, {"LEATHER_BOOTS", 68}, {"SEAWEED", 68}, {"OYSTER", 68}, {"CASKET", 68}, {"SHRIMPS", 68},
            {"HERRING", 68}, {"TROUT", 68}, {"MACKEREL", 68}, {"COD", 68}, {"PIKE", 68}, {"TUNA", 68}, {"BASS", 68},
            {"SWORDFISH", 68}, {"MONKFISH", 68}, {"MAGNETIC_MINNOW", 68}, {"GREEN_JELLYFISH", 68}, {"SHARK", 68},
            {"BARON_SHARK", 68}, {"GREAT_WHITE_SHARK", 68}, {"SEA_TURTLE", 68}, {"MANTA_RAY", 68}, {"CAVEFISH", 75},
            {"ROCKTAIL", 79}, {"BLUE_JELLYFISH", 80}, {"SAILFISH", 81}};
    static final double SWARM_SPREAD = 4.0, SWARM_CHANCE = 3.3;

    /** The catch one swarm attempt tries, chosen by the player's level. */
    static Native950FishingTables.Catch swarmCatch(int level, double roll) {
        double total = 0; double[] w = new double[SWARM_TABLE.length]; Native950FishingTables.Catch[] rows = new Native950FishingTables.Catch[SWARM_TABLE.length];
        for (int i = 0; i < SWARM_TABLE.length; i++) {
            Native950FishingTables.Catch base = Native950FishingTables.fish((String) SWARM_TABLE[i][0]);
            if (base == null || level < (Integer) SWARM_TABLE[i][1]) continue;
            rows[i] = base;
            w[i] = Math.exp(-Math.abs(level - base.level) / SWARM_SPREAD);
            total += w[i];
        }
        double at = roll * total;
        for (int i = 0; i < rows.length; i++) { if (rows[i] == null) continue; at -= w[i]; if (at <= 0) return swarmRow(rows[i]); }
        for (int i = rows.length - 1; i >= 0; i--) if (rows[i] != null) return swarmRow(rows[i]);
        return null;
    }

    static Native950FishingTables.Catch swarmRow(Native950FishingTables.Catch base) {
        return Native950FishingTables.derived(base, 68, (int) Math.min(256, Math.round(base.low * SWARM_CHANCE)), (int) Math.min(256, Math.round(base.high * SWARM_CHANCE)));
    }

    static Native950Fishing.Attempt swarmAttempt(Player p, Native950FishingTables.Spot spot, Native950Fishing.Attempt attempt) {
        if (spot == null || spot.npcId != SWARM || attempt == null) return attempt;
        Native950FishingTables.Catch c = swarmCatch(p.getSkills().getLevel(Skills.FISHING), roll());
        return c == null ? attempt : new Native950Fishing.Attempt(new Native950FishingTables.Catch[]{c}, 0, attempt.tool, 0);
    }

    // ------------------------------------------------------------------ per-catch rules

    /** Magnetic minnow: "can be caught 1-3 at a time"; every other catch is one. */
    static int quantity(int itemId) { return itemId == MINNOWS ? between(1, 3) : 1; }

    static boolean electric(int npcId) { return npcId == GREEN_ELECTRIC || npcId == BLUE_ELECTRIC; }
    static boolean jelly(int npcId) { return npcId == GREEN || npcId == BLUE || electric(npcId); }

    /** Nothing refuses up front in the hub; the electrified jellyfish punish a catch instead (see {@link #blocksCatch}). */
    static String refusal(Player p, Native950FishingTables.Spot spot) { return null; }

    /**
     * Deep Sea Fishing electrified stacks (buff 39440): "Catching a jellyfish from electrifying jellyfish with 10 stacks, or
     * the timer, prevents the catch from occurring, stuns and binds the player for 10.2 seconds, and sets the electrified
     * debuff to a 2.5 minute timer". True when the catch is prevented.
     */
    static boolean blocksCatch(Player p, Native950FishingTables.Spot spot) {
        if (spot == null || !electric(spot.npcId)) return false;
        State s = state(p);
        if (s.electricStacks < 10 && s.electricCooldown <= 0) return false;
        s.electricStacks = 0; s.electricCooldown = 250;
        p.lock(17); // 10.2 seconds = 17 ticks
        p.resetWalkSteps();
        publishElectric(p, s);
        p.sendMessage("The jellyfish electrifies you!"); // APPROX (wiki silent on the line)
        return true;
    }

    /** After a catch was delivered (from the journey). */
    static void afterCatch(Player p, Native950FishingTables.Spot spot, Native950FishingTables.Catch fish, int caughtId, boolean consumed) {
        if (p == null || spot == null) return;
        boolean hub = inHub(p);
        if (jelly(spot.npcId)) {
            State s = state(p);
            if (electric(spot.npcId)) s.electricStacks = Math.min(10, s.electricStacks + 1);
            else if (s.electricCooldown <= 0) s.electricStacks = Math.max(0, s.electricStacks - 2); // "reduces the debuff by two stacks"
            publishElectric(p, s);
        }
        if (spot.npcId == SEA_TURTLE || spot.npcId == MANTA_RAY || spot.npcId == GREAT_WHITE) catchFromGroup(spot);
        // "Deep Sea Fishing additional catch": 10% chance of another of the same catch. APPROX (wiki silent): no XP,
        // like the Fishing cape's extra catch; it does not count towards a magical spot's 50.
        if (Native950FishingSkills15.extraCatch(p, roll())) {
            Item[] extra = {new Item(caughtId, quantity(caughtId))};
            if (consumed || Native950Skilling.canGiveItems(p, extra) && Native950Skilling.giveItems(p, extra)) {
                p.addFishCaught(1);
                p.sendMessage("Your Deep Sea Fishing boost lets you catch an additional fish."); // APPROX line
            }
        }
        Native950FishingSkills15.taviaProc(p, roll());
        if (hub) sharedLoot(p, roll());
    }

    /** Per attempt, caught or not. True stops the action (the swarm's snag). */
    static boolean afterAttempt(Player p, Native950FishingTables.Spot spot, boolean caught) {
        if (spot != null && spot.npcId == SWARM && roll() * 150 < 1) { // Swarm: "a 1/150 chance per fishing attempt that the player will stop fishing"
            p.sendMessage("A fish snags against the net.");
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ magical fishing spots

    static int group(Spot s) { return s.index / 2; }
    static int creatureFor(int bait) { return bait == TURTLE_BAIT ? SEA_TURTLE : bait == MANTA_BAIT ? MANTA_RAY : bait == SHARK_BAIT ? GREAT_WHITE : -1; }
    /** Magical fishing spot: sea turtle bait 79, manta ray bait 81, great white shark bait 80. */
    static int baitLevel(int bait) { return bait == TURTLE_BAIT ? 79 : bait == MANTA_BAIT ? 81 : bait == SHARK_BAIT ? 80 : 99; }

    /**
     * "Throw bait": "Baiting one magical fishing spot will also bait others nearby ... Once 50 fish are caught, the spot
     * will be depleted". The first bait carried in sea turtle, manta ray, great white order is thrown.
     */
    static boolean throwBait(Player p, NPC npc) {
        Spot s = spotOf(npc);
        if (s == null || !"magical".equals(s.kind) || s.npcId != MAGICAL) return false;
        int bait = -1;
        for (int id : new int[]{TURTLE_BAIT, MANTA_BAIT, SHARK_BAIT}) if (p.getInventory().containsItem(id, 1)) { bait = id; break; }
        if (bait < 0) { p.sendMessage("You need some bait made from magnetic minnows to attract fish here."); return true; } // APPROX line
        if (p.getSkills().getLevel(Skills.FISHING) < baitLevel(bait)) {
            // Patch Notes (26 March 2018): "Players will no longer be able to attract fish to magical fishing spot if they don't have high enough fishing level."
            p.sendMessage("You need a Fishing level of " + baitLevel(bait) + " to attract those fish."); return true;
        }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(bait, 1)}, new Item[0])) return true;
        int g = group(s);
        GROUP_CREATURE[g] = creatureFor(bait); GROUP_LEFT[g] = MAGICAL_CATCHES;
        p.setNextFaceEntity(npc);
        for (Spot o : spots()) if ("magical".equals(o.kind) && group(o) == g) replace(o, GROUP_CREATURE[g], null);
        return true;
    }

    /** "Scare away": the attracted fish leave; the group's spots become magical fishing spots again. */
    static boolean scare(Player p, NPC npc) {
        Spot s = spotOf(npc);
        if (s == null || !"magical".equals(s.kind) || s.npcId == MAGICAL) return false;
        resetGroup(group(s));
        return true;
    }

    static synchronized void resetGroup(int g) {
        GROUP_CREATURE[g] = 0; GROUP_LEFT[g] = 0;
        for (Spot o : spots()) if ("magical".equals(o.kind) && group(o) == g && o.npcId != MAGICAL) replace(o, MAGICAL, null);
    }

    static synchronized void catchFromGroup(Native950FishingTables.Spot row) {
        for (Spot s : SPOTS) if ("magical".equals(s.kind) && s.npcId == row.npcId && s.npc != null) {
            int g = group(s);
            if (GROUP_CREATURE[g] != row.npcId) continue;
            if (--GROUP_LEFT[g] <= 0) resetGroup(g);
            return;
        }
    }

    // ------------------------------------------------------------------ the claims the journey's router asks

    /** Options the Deep Sea Fishing spots own outside the catch table: Fling, Throw bait, Scare away. */
    static boolean handlesSpot(NPC npc, int option) {
        if (npc == null || !npc.isNative950() || npc.hasFinished() || !inHub(npc)) return false;
        if (Native950FishingDeepSeaEvents.handles(npc, option)) return true; // the random events' creatures: Feed, Aid, Cast, Make-wish, Check, Clear
        int id = npc.getId();
        String label = npc.getNative950MenuOption(option);
        if (label == null) return false;
        if ((id == FRENZY || id == CALM_FISH || id == FRENZY_FISH) && option == 1) return "Fling".equalsIgnoreCase(label);
        if (id == MAGICAL && option == 1) return "Throw bait".equalsIgnoreCase(label);
        if ((id == SEA_TURTLE || id == MANTA_RAY || id == GREAT_WHITE) && option == 4) return "Scare away".equalsIgnoreCase(label);
        return false;
    }

    static boolean start(Player p, NPC npc, int option) {
        if (!handlesSpot(npc, option)) return false;
        if (Native950FishingDeepSeaEvents.handles(npc, option)) return Native950FishingDeepSeaEvents.start(p, npc, option);
        int id = npc.getId();
        if (option == 1 && id == MAGICAL) return throwBait(p, npc);
        if (option == 4) return scare(p, npc);
        return p.getActionManager().setAction(new Frenzy(npc));
    }

    // ------------------------------------------------------------------ fishing frenzy

    /** Fish (Fishing frenzy): level 94, a fishing rod, 120 XP a fling. */
    static final int FRENZY_LEVEL = 94;
    static final double FRENZY_XP = 120;
    static final int FRENZY_HUD = 1938, HUD_PARENT = 1477, HUD_SLOT = 639, HUD_WRAPPER = 637;
    /** CS14050 (1938's var-transmit script): streak = varbit 39864; bonus % = min(varbit 42923, streak / max(1, varbit 42922)). */
    static final int VB_STREAK = 39864, VB_STEP = 42922, VB_CAP = 42923;
    static final int STREAK_STEP = 10, STREAK_CAP = 20, STREAK_SOFT_CAP = 200, IDLE_TICKS = 10;

    /** "+1% experience boost for every 10 catches (up to 20% experience boost with a soft cap of 200 streak)". */
    static int bonusPercent(int streak) { return Math.min(STREAK_CAP, streak / STREAK_STEP); }

    /** APPROX (wiki: "Success rate depends on the player's Fishing level, up to a maximum of 100% success at level 99"): 128/256 at 1 to 256/256 at 99. */
    static boolean flingSucceeds(int level, double roll) { return roll * 256 < Native950Fishing.catchRoll(level, 128, 256); }

    static final class Frenzy extends Action {
        final NPC npc; final WorldTile tile; boolean busy;
        Frenzy(NPC npc) { this.npc = npc; this.tile = new WorldTile(npc); }
        boolean valid(Player p) {
            return npc != null && !npc.hasFinished() && npc.matches(tile) && World.getNPCs().get(npc.getIndex()) == npc && p.getPlane() == npc.getPlane()
                    && p.getX() >= npc.getX() - 1 && p.getX() <= npc.getX() + npc.getSize() && p.getY() >= npc.getY() - 1 && p.getY() <= npc.getY() + npc.getSize()
                    && !p.hasWalkSteps() && !p.isLocked();
        }
        public boolean start(Player p) {
            if (!valid(p)) return false;
            if (p.getSkills().getLevel(Skills.FISHING) < FRENZY_LEVEL) { p.sendMessage("You need a Fishing level of " + FRENZY_LEVEL + " to fish here."); return false; }
            if (rod(p) < 0) { p.sendMessage("You need the right fishing tool in your backpack, on your tool belt or equipped."); return false; }
            State s = state(p); s.idle = 0; s.halved = false; // "The streak timer ... now refreshes when clicking the spot"
            openHud(p, s);
            animate(p);
            setActionDelay(p, npc.getId() == CALM_FISH ? 1 : Native950Skilling.cadence(4));
            return true;
        }
        public boolean process(Player p) { return valid(p); }
        public int processWithDelay(Player p) {
            if (busy || !valid(p)) return -1;
            busy = true;
            try {
                State s = state(p);
                boolean calm = npc.getId() == CALM_FISH, special = npc.getId() == FRENZY_FISH;
                if (!flingSucceeds(p.getSkills().getLevel(Skills.FISHING), roll())) { animate(p); return Native950Skilling.cadence(4); }
                s.idle = 0; s.halved = false;
                if (!calm) s.streak++; // calm fish "maintains the streak but doesn't add to it"
                double xp = FRENZY_XP * (1 + bonusPercent(s.streak) / 100.0) * (1 + Native950FishingBoosts.experiencePercent(p) / 100.0);
                Native950ProductionGloves.award(p, Skills.FISHING, xp); // the Deep Sea Fishing XP boost "Has no effect on the Fishing frenzy spots"
                publishStreak(p, s);
                if (s.streak >= STREAK_SOFT_CAP && !s.frenzied) { s.frenzied = true; p.sendMessage("You have reached a streak of 200 in the fishing frenzy."); } // Frenzied (achievement not in the native system) APPROX line
                sharedLoot(p, roll());
                Native950FishingSkills15.taviaProc(p, roll());
                Native950SkillingPets.timed(p, Skills.FISHING, 4);
                Spot spot = spotOf(npc);
                if (spot != null && "frenzy".equals(spot.kind)) {
                    if (spot.flings <= 0) spot.flings = between(1, 3); // "After gaining experience from a spot 1-3 times, its location changes."
                    if (--spot.flings <= 0) { moveFrenzy(spot); maybeSpecial(); return -1; }
                }
                if (special) return -1; // frenzy fish: "the player stops fishing after gaining experience from them"
                animate(p);
                return calm ? 1 : Native950Skilling.cadence(4);
            } finally { busy = false; }
        }
        void animate(Player p) { p.setNextAnimation(new Animation(622)); p.setNextFaceEntity(npc); }
        public void stop(Player p) { p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); setActionDelay(p, 3); }
    }

    static int rod(Player p) {
        Native950FishingTables.Spot rod = Native950FishingTables.row(MINNOW_SHOAL, 1); // any hub rod row: tool = fishing rod
        return rod == null ? -1 : Native950FishingTables.usableTool(p, rod);
    }

    static synchronized void moveFrenzy(Spot s) {
        List<WorldTile> all = frenzyCandidates(), free = new ArrayList<>();
        for (WorldTile t : all) if (!t.matches(s.tile) && !taken(t, s)) free.add(t);
        if (!free.isEmpty()) replace(s, FRENZY, free.get((int) Math.min(free.size() - 1, Math.floor(roll() * free.size()))));
        s.flings = 0;
    }

    /** Frenzy fish and calm fish "may spawn randomly when fishing at these spots" and stay about a minute. */
    static synchronized void maybeSpecial() {
        if (find("special") != null || roll() * SPECIAL_FISH_CHANCE >= 1) return;
        List<WorldTile> free = new ArrayList<>();
        Spot probe = new Spot("special", 0, 2, null, FRENZY_FISH);
        for (WorldTile t : frenzyCandidates()) if (fishable(t, 2) && !taken(t, probe)) free.add(t);
        if (free.isEmpty()) return;
        Spot special = new Spot("special", 0, 2, free.get((int) Math.min(free.size() - 1, Math.floor(roll() * free.size()))), roll() < 0.5 ? FRENZY_FISH : CALM_FISH);
        special.timer = SPECIAL_FISH_TICKS; SPOTS.add(special); place(special);
    }

    // ------------------------------------------------------------------ the shared loot table

    /**
     * Deep Sea Fishing shared loot table: fishing notes, message in a bottle, barrel of bait, broken fishing rod and tangled
     * fishbowl "Rare"; Gregg 'groggy' herring's ring "Very rare"; found "accompanied by the message: While fishing you find
     * something unexpected." APPROX (wiki publishes only the rarity words): 1/1000 each for the rare items, 1/10000 for the
     * ring (once returned it is not found again). The uncharted island maps are a LIMIT (no Deep Sea uncharted isle here).
     */
    static final int[] RARE = {NOTES, BOTTLE, BARREL, BROKEN_ROD, FISHBOWL};
    static boolean sharedLoot(Player p, double roll) {
        int found = -1;
        if (roll < RARE.length / 1000.0) found = RARE[(int) Math.min(RARE.length - 1, Math.floor(roll * 1000))];
        else if (roll < RARE.length / 1000.0 + 1 / 10000.0 && !Native950FishingDeepSeaPeople.ringReturned(p) && !p.getInventory().containsItem(RING, 1)
                && p.getBank().getItem(RING) == null) found = RING;
        if (found < 0 || !Native950FishingTables.pinnedItem(found)) return false;
        Item[] give = {new Item(found, 1)};
        if (!Native950Skilling.canGiveItems(p, give) || !Native950Skilling.giveItems(p, give)) return false;
        p.sendMessage("While fishing you find something unexpected.");
        return true;
    }

    // ------------------------------------------------------------------ per-player state

    static final class State {
        int electricStacks, electricCooldown, streak, idle; boolean halved, hud, frenzied, inHub;
    }
    private static final Object KEY = new Object();
    static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s = new State(); p.getTemporaryAttributtes().put(KEY, s); return s;
    }

    static boolean inHub(Player p) { return p != null && inHub((WorldTile) p); }
    static boolean inHub(NPC n) { return n != null && inHub((WorldTile) n); }

    /** Module playerTick: boost clocks, the electrified timer, the frenzy streak's idle rule, leaving the hub. */
    static void playerTick(Player p) {
        Native950FishingSkills15.tick(p);
        State s = state(p);
        boolean here = inHub(p);
        if (s.electricCooldown > 0 && --s.electricCooldown == 0) publishElectric(p, s);
        if (s.inHub && !here) {
            // "All stacks are removed when leaving the Deep Sea Fishing hub"; the frenzy streak "will be lost if the player leaves".
            if (s.electricStacks > 0) { s.electricStacks = 0; publishElectric(p, s); }
            s.streak = 0; s.idle = 0; s.halved = false; closeHud(p, s);
        }
        s.inHub = here;
        if (s.streak > 0 && !(p.getActionManager().getAction() instanceof Frenzy)) {
            // "The streak will be halved if the player is inactive for six seconds, but it will not decrease further until
            // another fish is flung and inactivity is reached again."
            if (!s.halved && ++s.idle >= IDLE_TICKS) { s.streak /= 2; s.halved = true; publishStreak(p, s); }
        } else s.idle = 0;
    }

    static void onLogout(Player p) { State s = state(p); s.streak = 0; s.hud = false; Native950FishingSkills15.save(p); }

    // ------------------------------------------------------------------ presentation

    static void varbit(Player p, int id, int value) {
        p.getVarsManager().setVarBit(id, value);
        io.netty.channel.Channel c = p.getRealChannel();
        if (c != null && c.isActive()) c.write(Native950Packets.varbitLarge(id, value));
    }

    /** Interface 1938 "Fishing Frenzy" (Streak:/Bonus:) in the HUD Overlays slot (enum 7716 key 1005, struct 21302: wrapper 637, host 639). */
    static void openHud(Player p, State s) {
        if (s.hud) return;
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        c.write(Native950Packets.openSub(HUD_PARENT, HUD_SLOT, FRENZY_HUD, true));
        c.write(Native950Packets.hideInterface(HUD_PARENT, HUD_WRAPPER, false));
        p.getInterfaceManager().registerNativeOpen(FRENZY_HUD, HUD_PARENT, HUD_SLOT);
        s.hud = true;
        varbit(p, VB_STEP, STREAK_STEP); varbit(p, VB_CAP, STREAK_CAP);
        publishStreak(p, s);
    }

    static void closeHud(Player p, State s) {
        if (!s.hud) return;
        s.hud = false;
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        if (p.getInterfaceManager().getInterfaceParentId(FRENZY_HUD) == ((HUD_PARENT << 16) | HUD_SLOT)) {
            c.write(Native950Packets.closeSub(HUD_PARENT, HUD_SLOT));
            c.write(Native950Packets.hideInterface(HUD_PARENT, HUD_WRAPPER, true));
            p.getInterfaceManager().unregisterNativeOpen(FRENZY_HUD);
        }
    }

    static void publishStreak(Player p, State s) { varbit(p, VB_STREAK, Math.max(0, s.streak)); }

    /** Debuff 39440: stacks on varbit 39880 (CS11077), or the 2.5-minute timer (CS4252/11073); off at zero. */
    static final int ELECTRIFIED = 39440, VB_ELECTRIC = 39880;
    private static volatile boolean electricDriven;
    static void publishElectric(Player p, State s) {
        try {
            if (!electricDriven) { Native950BuffBar.driveBoss(ELECTRIFIED); electricDriven = true; }
            varbit(p, VB_ELECTRIC, s.electricCooldown > 0 ? 0 : s.electricStacks);
            if (s.electricCooldown > 0) Native950BuffBar.show(p, ELECTRIFIED, s.electricCooldown);
            else if (s.electricStacks > 0) Native950BuffBar.show(p, ELECTRIFIED, 0);
            else if (Native950BuffBar.shown(p, ELECTRIFIED) >= 0) Native950BuffBar.clear(p, ELECTRIFIED);
        } catch (RuntimeException headless) { /* cache-free unit test */ }
    }

    // ------------------------------------------------------------------ verification

    static void verifyCacheBindings() {
        for (int id : new int[]{GOOMAH, GREGG, MISTY, JUDD, FRENZY, MAGICAL, SEA_TURTLE, MANTA_RAY, GREAT_WHITE, MINNOW_SHOAL, SWARM,
                SAILFISH, SWIFT_SAILFISH, GREEN, BLUE, GREEN_ELECTRIC, BLUE_ELECTRIC, CALM_FISH, FRENZY_FISH, CALM_SAILFISH})
            if (!Native950FishingTables.verified("npc", id)) throw new IllegalStateException("Unpinned Deep Sea Fishing npc " + id);
        for (int id : new int[]{MINNOWS, TURTLE_BAIT, MANTA_BAIT, SHARK_BAIT, BOTTLE, BARREL, BROKEN_ROD, FISHBOWL, NOTES, RING})
            if (!Native950FishingTables.pinnedItem(id)) throw new IllegalStateException("Unpinned Deep Sea Fishing item " + id);
        NPCDefinitions frenzy = NPCDefinitions.getNPCDefinitions(FRENZY);
        if (frenzy == null || !Native950FishingTables.menuMatches(frenzy, 1, "Fling")) throw new IllegalStateException("Deep Sea Fishing frenzy spot no longer offers Fling");
        if (!Native950FishingTables.menuMatches(NPCDefinitions.getNPCDefinitions(MAGICAL), 1, "Throw bait")) throw new IllegalStateException("Magical fishing spot no longer offers Throw bait");
    }
}
