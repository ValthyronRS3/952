package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * SKILLS11 necromancy: ritual disturbances (wiki: Rituals#Ritual disturbances and the six disturbance
 * pages Wandering soul, Sparkling glyph, Shambling horror, Corrupt glyph, Soul storm, Defile).
 *
 * <p><b>When.</b> "Disturbances only occur on determined progress ticks while channelling a ritual,
 * with the amount of soul attraction a player has impacting how likely a random event will occur on
 * that tick." The wiki's table of disturbance ticks (33 -> 20, 8; 39 -> 26, 14, 2; 58 -> 46, 34, 22,
 * 10; 70 -> 58 .. 10; 83 -> 70 .. 10, counted as progress ticks remaining) is reproduced exactly by
 * "every 12 progress ticks, starting 13 progress ticks in for an odd-length ritual and 12 for an even
 * one", and its Speed column (29 -> 16, 4; 35 -> 22, 10; 52 -> 40 .. 4; 63 -> 51 .. 3; 74 -> 61 .. 1)
 * shows the opportunities stay at the same elapsed progress when a Speed glyph shortens the ritual,
 * so an opportunity past the shortened end is lost ("22, 10(, -2)").</p>
 *
 * <p><b>Which.</b> "With a soul attraction of at least 301%, a disturbance is guaranteed at every
 * opportunity." The event is chosen by a random number from 1 to the soul attraction, "capping at 200
 * for Lesser rituals, 500 for Greater rituals, and uncapped for Powerful" (the wiki's cited data), read
 * against the table's bands: 1-100 wandering soul / sparkling glyph, 101-200 shambling horror, 201-300
 * corrupt glyphs (tier 2+), 301-500 soul storm (tier 2+), over 500 defile (tier 3).</p>
 *
 * <p><b>Reward.</b> Experience is the wiki's fraction of a small prismatic lamp at the player's
 * Necromancy level ({@code {{LampXP|multiplier=...}}} = floor(lamp x multiplier x 10) / 10, Module:Lamp):
 * 0.2856 wandering soul and sparkling glyph, 0.5714 shambling horror, 0.857 corrupt glyphs, 1.1428 soul
 * storm (three equal drops), 1.4284 defile. Items go to the ritual chest (Wandering soul: "an item is
 * deposited into the ritual chest"); the Necromancer's tome of experience goes "directly to inventory or
 * on the floor" (Rituals update history, 9 August 2023). Protection glyphs lengthen every disturbance
 * by 20/40/60 % (Glyphs). Interacting with a disturbance pauses the ritual (Rituals#Performing the
 * ritual), and every disturbance disappears when the ritual completes.</p>
 *
 * <p>Retail also shows the glyph and light-source spots as per-player creatures; this server keeps them
 * as saved slots (reports/necromancy.md 8.1), so spot tiles on the site are an approximation and the
 * shambling horror's "click the green-smoke spot" step is a chat menu of the spots.</p>
 */
public final class Native950NecromancyDisturbances {
    public static final int SPARKLING_GLYPH = 30492, WANDERING_SOUL = 30493, SHAMBLING_HORROR = 30494,
            CORRUPT_GLYPH_1 = 30495, CORRUPT_GLYPH_2 = 30496, CORRUPT_GLYPH_3 = 30497,
            SOUL_STORM = 30498, SOUL_STORM_FINAL = 30499, DEFILE = 30500;
    public static final int TOME_OF_EXPERIENCE = 55633, UNCUT_MOONSTONE = 56398, RING_OF_KAYAZU = 61760;

    /** Small prismatic lamp experience by level 1..120 (wiki Module:Lamp/data, lamp_xps). */
    static final double[] LAMP = {
            66.3, 73.8, 82.4, 91.0, 99.5, 111.3, 131.6, 135.9, 154.1, 163.7,
            181.9, 201.2, 219.4, 245.0, 269.6, 279.6, 289.5, 299.9, 310.9, 322.5,
            334.8, 347.8, 361.5, 376.0, 391.3, 407.5, 424.6, 442.7, 461.8, 482.0,
            503.2, 525.7, 549.4, 574.4, 600.8, 628.7, 658.1, 689.1, 721.7, 756.1,
            792.4, 830.6, 870.9, 913.3, 957.9, 1004.8, 1054.2, 1106.1, 1160.7, 1218.1,
            1278.3, 1341.5, 1407.9, 1477.5, 1550.5, 1626.9, 1707.0, 1790.8, 1878.4, 1970.1,
            2065.8, 2165.7, 2270.0, 2378.6, 2491.8, 2609.6, 2732.2, 2859.4, 2991.6, 3128.6,
            3270.6, 3417.5, 3569.4, 3726.3, 3888.2, 4055.0, 4226.7, 4403.1, 4584.3, 4770.1,
            4960.3, 5154.8, 5353.4, 5555.9, 5762.2, 5971.8, 6184.7, 6400.5, 6618.9, 6839.6,
            7062.2, 7286.5, 7512.1, 7738.6, 7965.6, 8192.9, 8419.9, 8646.5, 8872.1, 9096.4,
            9319.2, 9539.9, 9758.4, 9974.3, 10187.3, 10397.2, 10603.5, 10806.2, 11005.0, 11199.7,
            11390.1, 11576.1, 11757.4, 11934.1, 12106.0, 12273.0, 12435.1, 12592.2, 12744.3, 12891.5};

    /** The six disturbances: creature, lifetime in game ticks, lamp multiplier (Um), spawn message. */
    public enum Type {
        WANDERING_SOUL(Native950NecromancyDisturbances.WANDERING_SOUL, 25, 0.2856, "A wandering soul has appeared on the ritual site!"),
        SPARKLING_GLYPH(Native950NecromancyDisturbances.SPARKLING_GLYPH, 15, 0.2856, "One of your glyphs has started to sparkle!"),
        SHAMBLING_HORROR(Native950NecromancyDisturbances.SHAMBLING_HORROR, 25, 0.5714, "A shambling horror has appeared on the ritual site!"),
        CORRUPT_GLYPHS(CORRUPT_GLYPH_1, 28, 0.857, "Corrupt glyphs have appeared on the ritual site!"),
        SOUL_STORM(Native950NecromancyDisturbances.SOUL_STORM, 24, 1.1428, "A soul storm has appeared on the ritual site!"),
        DEFILE(Native950NecromancyDisturbances.DEFILE, 33, 1.4284, "A defile has appeared on the ritual site!");
        public final int npcId, ticks; public final double lamp; public final String message;
        Type(int npcId, int ticks, double lamp, String message) {
            this.npcId = npcId; this.ticks = ticks; this.lamp = lamp; this.message = message;
        }
    }

    // APPROX (wiki silent): the ritual site's spot tiles. The Um site is a 9 x 9 grid around the
    // pedestal (1038,1776,1); disturbances spawn "next to column/row 2, 5 or 8" (Shambling horror).
    static final int SITE_X = 1034, SITE_Y = 1772, PLANE = 1;
    static final int[][] GLYPH_TILES = {{1036, 1774}, {1040, 1774}, {1036, 1778}, {1040, 1778}, {1038, 1778},
            {1036, 1776}, {1040, 1776}, {1034, 1780}, {1042, 1780}, {1034, 1772}, {1042, 1772}};
    static final int[][] LIGHT_TILES = {{1037, 1774}, {1039, 1774}, {1037, 1778}, {1039, 1778}, {1034, 1776},
            {1042, 1776}, {1035, 1780}, {1041, 1780}, {1035, 1772}, {1041, 1772}};

    /** APPROX (wiki silent): defile progress needed, progress cadence and purple-smoke chance. */
    static final int DEFILE_PROGRESS = 8, DEFILE_STEP_TICKS = 2, DEFILE_SMOKE_RESET_TICKS = 3;
    static final double DEFILE_SMOKE_CHANCE = 0.25D;
    /** APPROX (wiki: "Rare"): the uncut moonstone tertiary roll on every completed disturbance. */
    static final int MOONSTONE_ONE_IN = 100;
    /** APPROX (wiki silent): the ritual's base soul attraction before any glyph or ring. */
    public static final double BASE_ATTRACTION = 100.0D;

    static Random random = new Random();
    /** Disturbances spawned since start-up (acceptance evidence only). */
    public static int spawned;
    /** Acceptance/JUnit hook: pins the disturbance RNG. */
    public static void seed(long seed) { random = new Random(seed); }

    private static final Object KEY = new Object();
    private static final Map<NPC, Active> OWNED = new IdentityHashMap<NPC, Active>();

    /** One live disturbance. */
    public static final class Active {
        public final Type type;
        final Player owner;
        final List<NPC> npcs = new ArrayList<NPC>();
        final long born, expires;
        /** Glyph (0..10) or light (100..109) spot the disturbance sits on / moves toward. */
        public final int spot;
        int next = 1, stage = -1, progress;
        boolean revealed, siphoning, smoke;
        long nextProgressAt, smokeAt, lastStep;
        final int[] clicked = new int[3];
        WorldTile goal;
        Active(Type type, Player owner, long born, long expires, int spot) {
            this.type = type; this.owner = owner; this.born = born; this.expires = expires; this.spot = spot;
        }
        public int stage(long now) { return (int) Math.min(2, (now - born) * 3 / Math.max(1, expires - born)); }
    }
    static final class State { long clock; final List<Active> active = new ArrayList<Active>(); }
    static State state(Player player) {
        Object found = player.getTemporaryAttributtes().get(KEY);
        if (found instanceof State) return (State) found;
        State made = new State();
        player.getTemporaryAttributtes().put(KEY, made);
        return made;
    }
    public static List<Active> active(Player player) { return Collections.unmodifiableList(state(player).active); }
    public static long clock(Player player) { return state(player).clock; }

    // ------------------------------------------------------------------ formulas

    /** {{LampXP|multiplier=m}} at a level: floor(lamp_xps[level] x m x 10) / 10 (Module:Lamp). */
    public static double lampXp(int level, double multiplier) {
        int at = Math.max(1, Math.min(120, level));
        return Math.floor(LAMP[at - 1] * multiplier * 10.0D + 1e-9) / 10.0D;
    }
    public static double experience(Player player, Type type) {
        double base = lampXp(player.getSkills().getLevelForXp(Skills.NECROMANCY), type.lamp);
        // Underworld Grimoire 1-4: +3/6/9/12 % experience from ritual disturbances (Rituals).
        double boosted = base * Native950NecromancyRitualGear.disturbanceMultiplier(player);
        // SKILLS11P2 necromancy: Ungael pays the pages' Ungael multipliers (0.8 x Um); the grimoire bonus is "calculated
        // based on the base experience at Um ritual site regardless of which site is used" (Template:Underworld Grimoire).
        if (Native950NecromancyUngael.atUngael(player))
            boosted = lampXp(player.getSkills().getLevelForXp(Skills.NECROMANCY), type.lamp * 0.8D)
                    + base * (Native950NecromancyRitualGear.disturbanceMultiplier(player) - 1.0D);
        return Math.floor(boosted * 10.0D + 1e-9) / 10.0D;
    }

    /** Elapsed progress ticks at which a ritual of {@code baseProgress} ticks may be disturbed. */
    public static List<Integer> opportunities(int baseProgress, int actualProgress) {
        List<Integer> out = new ArrayList<Integer>();
        for (int elapsed = (baseProgress % 2 == 1 ? 13 : 12); elapsed < actualProgress; elapsed += 12) out.add(elapsed);
        return out;
    }

    /** APPROX (wiki: "at least 301% ... guaranteed"): chance = attraction / 301, capped at 1. */
    public static double chance(double attraction) { return Math.max(0.0D, Math.min(1.0D, attraction / 301.0D)); }

    /** Band of a roll (wiki table): the event for a number drawn from 1..min(attraction, cap). */
    public static Type band(int roll, boolean sparkle) {
        if (roll <= 100) return sparkle ? Type.SPARKLING_GLYPH : Type.WANDERING_SOUL;
        if (roll <= 200) return Type.SHAMBLING_HORROR;
        if (roll <= 300) return Type.CORRUPT_GLYPHS;
        if (roll <= 500) return Type.SOUL_STORM;
        return Type.DEFILE;
    }
    /** "capping at 200 for Lesser rituals, 500 for Greater rituals, and uncapped for Powerful". */
    public static int cap(int tier, double attraction) {
        int whole = (int) Math.floor(attraction);
        return Math.max(1, tier <= 1 ? Math.min(200, whole) : tier == 2 ? Math.min(500, whole) : whole);
    }

    // ------------------------------------------------------------------ spawning

    /** Called by the ritual channel on each disturbance opportunity. Returns the spawned event or null. */
    static Active roll(Player player, int tier, double attraction, double protection) {
        if (random.nextDouble() >= chance(attraction)) return null;
        int value = 1 + random.nextInt(cap(tier, attraction));
        Type type = band(value, random.nextBoolean());
        return spawn(player, type, tier, protection);
    }

    /** Spawns a disturbance of the given type now (also used by acceptance). */
    public static Active spawn(Player player, Type type, int tier, double protection) {
        State state = state(player);
        long lifetime = (long) Math.floor(type.ticks * (1.0D + Math.max(0.0D, protection) / 100.0D)
                * Native950NecromancyUngael.lifetimeFactor(player) + 1e-9); // SKILLS11P2 necromancy: Ungael disturbances last 15% longer
        int spot = pickSpot(player, type, tier);
        Active event = new Active(type, player, state.clock, state.clock + lifetime, spot);
        WorldTile at = spotTile(spot);
        switch (type) {
            case WANDERING_SOUL: case SHAMBLING_HORROR: {
                int lane = 1 + 3 * random.nextInt(3); // column/row 2, 5 or 8 of the 9 x 9 site
                boolean vertical = random.nextBoolean(), fromLow = random.nextBoolean();
                WorldTile start = vertical ? new WorldTile(SITE_X + lane, fromLow ? SITE_Y - 1 : SITE_Y + 9, PLANE)
                        : new WorldTile(fromLow ? SITE_X - 1 : SITE_X + 9, SITE_Y + lane, PLANE);
                event.goal = type == Type.SHAMBLING_HORROR ? at : vertical
                        ? new WorldTile(SITE_X + lane, fromLow ? SITE_Y + 9 : SITE_Y - 1, PLANE)
                        : new WorldTile(fromLow ? SITE_X + 9 : SITE_X - 1, SITE_Y + lane, PLANE);
                event.goal = Native950NecromancyUngael.translate(player, event.goal); // SKILLS11P2 necromancy: Ungael site
                add(event, type.npcId, start, true);
                break;
            }
            case CORRUPT_GLYPHS:
                for (int number = 0; number < 3; number++)
                    add(event, CORRUPT_GLYPH_1 + number,
                            new WorldTile(SITE_X + 1 + random.nextInt(7), SITE_Y + 1 + random.nextInt(7), PLANE), false);
                break;
            case SOUL_STORM:
                event.stage = 0;
                add(event, SOUL_STORM, at, false);
                break;
            default:
                add(event, type.npcId, at, false);
        }
        state.active.add(event);
        spawned++;
        player.sendMessage(type.message);
        return event;
    }

    static int pickSpot(Player player, Type type, int tier) {
        Native950Rituals.State site = Native950Rituals.state(player);
        int siteTier = Native950Rituals.siteTier(player);
        if (type == Type.SPARKLING_GLYPH) {
            // "It can occur on any drawn glyph, even if they are not used for the ritual."
            List<Integer> drawn = new ArrayList<Integer>();
            for (int slot = 0; slot < site.glyph.length; slot++) if (site.glyph[slot] >= 0) drawn.add(slot);
            if (!drawn.isEmpty()) return drawn.get(random.nextInt(drawn.size()));
        }
        int glyphs = Native950Rituals.GLYPH_SPOTS[siteTier], lights = Native950Rituals.LIGHT_SPOTS[siteTier];
        int pick = random.nextInt(glyphs + lights);
        return pick < glyphs ? pick : 100 + (pick - glyphs);
    }
    public static WorldTile spotTile(int spot) {
        int[] tile = spot >= 100 ? LIGHT_TILES[Math.min(LIGHT_TILES.length - 1, spot - 100)]
                : GLYPH_TILES[Math.max(0, Math.min(GLYPH_TILES.length - 1, spot))];
        return new WorldTile(tile[0], tile[1], PLANE);
    }
    public static String spotName(Player player, int spot) {
        Native950Rituals.State site = Native950Rituals.state(player);
        boolean light = spot >= 100;
        int slot = light ? spot - 100 : spot;
        int[] slots = light ? site.light : site.glyph;
        List<Native950NecromancyAssets.Component> components = Native950NecromancyAssets.components();
        String what = slot < slots.length && slots[slot] >= 0 && slots[slot] < components.size()
                ? components.get(slots[slot]).name : "empty";
        return (light ? "light source spot " : "glyph spot ") + (slot + 1) + " (" + what + ")";
    }

    private static void add(Active event, int npcId, WorldTile tile, boolean moves) {
        NPC npc = null;
        try {
            if (!Native950NecromancyAssets.npc(npcId)) return;
            tile = Native950NecromancyUngael.translate(event.owner, tile); // SKILLS11P2 necromancy: Ungael site
            npc = NPC.createNative950Diagnostic(npcId, tile);
            if (moves) npc.enableNative950Movement();
            World.addNative950Npc(npc);
            World.updateEntityRegion(npc);
            Native950World.getInstance().nativeNpcs().add(npc);
            event.npcs.add(npc);
            OWNED.put(npc, event);
        } catch (RuntimeException unavailable) {
            if (npc != null) remove(npc);
        }
    }
    private static void remove(NPC npc) {
        OWNED.remove(npc);
        Native950World.getInstance().nativeNpcs().remove(npc);
        if (!npc.hasFinished()) World.removeNative950Npc(npc);
    }
    static void end(Player player, Active event) {
        for (NPC npc : event.npcs) remove(npc);
        event.npcs.clear();
        state(player).active.remove(event);
    }
    /** "Ritual disturbances disappear upon ritual completion" (and when the ritual ends any other way). */
    public static void clear(Player player) {
        for (Active event : new ArrayList<Active>(state(player).active)) end(player, event);
    }

    // ------------------------------------------------------------------ per-tick

    public static void tick(Player player) {
        State state = state(player);
        state.clock++;
        long now = state.clock;
        for (Active event : new ArrayList<Active>(state.active)) {
            if (now >= event.expires) {
                player.sendMessage(expiry(event.type));
                end(player, event);
                continue;
            }
            switch (event.type) {
                case WANDERING_SOUL: case SHAMBLING_HORROR:
                    // Crawling speed: one tile every three ticks across the site (APPROX pace).
                    if (now - event.lastStep >= 3 && !event.npcs.isEmpty() && event.goal != null) {
                        event.lastStep = now;
                        NPC npc = event.npcs.get(0);
                        int dx = Integer.signum(event.goal.getX() - npc.getX()), dy = Integer.signum(event.goal.getY() - npc.getY());
                        if (dx != 0 || dy != 0) { npc.resetWalkSteps(); npc.addWalkSteps(npc.getX() + dx, npc.getY() + dy, 1, false); }
                        else if (event.type == Type.SHAMBLING_HORROR) {
                            player.sendMessage("The shambling horror reaches its target and the link holds.");
                            end(player, event);
                        }
                    }
                    break;
                case SOUL_STORM: {
                    int stage = event.stage(now);
                    if (stage != event.stage) {
                        event.stage = stage;
                        if (stage == 2 && !event.npcs.isEmpty()) { // the dark, lightning-filled cloud
                            WorldTile at = new WorldTile(event.npcs.get(0));
                            for (NPC npc : new ArrayList<NPC>(event.npcs)) remove(npc);
                            event.npcs.clear();
                            add(event, SOUL_STORM_FINAL, at, false);
                        }
                    }
                    break;
                }
                case DEFILE:
                    defileTick(player, event, now);
                    break;
                default:
            }
        }
    }
    static String expiry(Type type) {
        switch (type) {
            case WANDERING_SOUL: return "The wandering soul drifts away.";
            case SPARKLING_GLYPH: return "The sparkles fade from your glyph.";
            case SHAMBLING_HORROR: return "The shambling horror reaches its target and the link holds.";
            case CORRUPT_GLYPHS: return "The corrupt glyphs disintegrate.";
            case SOUL_STORM: return "The soul storm dissipates on its own.";
            default: return "The defile seeps away.";
        }
    }

    // ------------------------------------------------------------------ interaction

    public static boolean handles(NPC npc) { return npc != null && OWNED.containsKey(npc); }
    public static Active of(NPC npc) { return OWNED.get(npc); }

    /** NPC option routed from Native950Necromancy.interactNpc. */
    public static boolean interact(Player player, NPC npc, int option, Native950ProductionMenu menu) {
        Active event = OWNED.get(npc);
        if (event == null) return false;
        if (event.owner != player) {
            player.sendMessage("That disturbance belongs to another necromancer's ritual.");
            return true;
        }
        if (option == 4 && (event.type == Type.SPARKLING_GLYPH || event.type == Type.SOUL_STORM)) {
            player.sendMessage(spotName(player, event.spot) + ": " + durability(player, event.spot));
            return true;
        }
        if (option != 1) return false;
        // "Interacting with a disturbance will pause the ritual."
        Native950Rituals.pause(player);
        long now = state(player).clock;
        switch (event.type) {
            case WANDERING_SOUL:
                finish(player, event, experience(player, event.type), "You dismiss the wandering soul.");
                return true;
            case SPARKLING_GLYPH:
                finish(player, event, experience(player, event.type), "You restore the sparkling glyph.");
                return true;
            case SHAMBLING_HORROR:
                event.revealed = true;
                player.sendMessage("Green smoke rises over " + spotName(player, event.spot) + ".");
                if (menu != null) menu.openChoices("Sever the link at", severChoices(player, event));
                return true;
            case CORRUPT_GLYPHS: {
                int number = npc.getId() - CORRUPT_GLYPH_1 + 1;
                if (number != event.next) {
                    // APPROX (wiki: "must be clicked in sequential order"; a wrong click is not described).
                    player.sendMessage("The glyph resists. Deactivate the corrupt glyphs in order: 1, 2, then 3.");
                    return true;
                }
                remove(npc);
                event.npcs.remove(npc);
                event.next++;
                if (event.next > 3) finish(player, event, experience(player, event.type), "You deactivate the corrupt glyphs.");
                else player.sendMessage("You deactivate corrupt glyph " + number + ".");
                return true;
            }
            case SOUL_STORM: {
                int stage = event.stage(now);
                if (event.clicked[stage] != 0) { player.sendMessage("You have already dissipated this part of the storm."); return true; }
                event.clicked[stage] = 1;
                // "The Necromancy experience gained is given in three equal experience drops."
                double third = Math.floor(experience(player, event.type) / 3.0D * 10.0D + 1e-9) / 10.0D;
                player.getSkills().addXp(Skills.NECROMANCY, third);
                if (stage < 2) { player.sendMessage("You dissipate some of the soul storm."); return true; }
                // "Dissipating the soul storm in its final state also yields a reward item".
                finish(player, event, 0.0D, "You dissipate the soul storm.");
                return true;
            }
            case DEFILE:
                if (event.smoke) { event.smoke = false; player.sendMessage("You keep the defile's corruption in check."); }
                event.siphoning = true;
                // Re-selecting restarts the delay before the next progress (Defile).
                event.nextProgressAt = now + DEFILE_STEP_TICKS;
                return true;
            default:
                return false;
        }
    }

    static String durability(Player player, int spot) {
        Native950Rituals.State site = Native950Rituals.state(player);
        boolean light = spot >= 100;
        int slot = light ? spot - 100 : spot;
        int[] slots = light ? site.light : site.glyph, durability = light ? site.lightDurability : site.glyphDurability;
        if (slot >= slots.length || slots[slot] < 0) return "empty";
        Native950NecromancyAssets.Component component = Native950NecromancyAssets.components().get(slots[slot]);
        return durability[slot] + "/" + component.durability;
    }

    static List<Native950ProductionMenu.Choice> severChoices(final Player player, final Active event) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        int tier = Native950Rituals.siteTier(player);
        for (int slot = 0; slot < Native950Rituals.GLYPH_SPOTS[tier]; slot++) list.add(sever(player, event, slot));
        for (int slot = 0; slot < Native950Rituals.LIGHT_SPOTS[tier]; slot++) list.add(sever(player, event, 100 + slot));
        return list;
    }
    private static Native950ProductionMenu.Choice sever(final Player player, final Active event, final int spot) {
        return new Native950ProductionMenu.Choice(spotName(player, spot), new Runnable() {
            public void run() { severAt(player, event, spot); }
        });
    }
    /** The second half of the shambling horror: choosing the spot under the green smoke. */
    public static boolean severAt(Player player, Active event, int spot) {
        if (event == null || !state(player).active.contains(event) || event.type != Type.SHAMBLING_HORROR) return false;
        if (!event.revealed) { player.sendMessage("Interact with the shambling horror first."); return false; }
        if (spot != event.spot) {
            // "If the wrong glyph or light spot is chosen, the player does not need to interact with the
            // horror again to make another guess."
            player.sendMessage("Nothing happens. The link runs to another spot.");
            return false;
        }
        finish(player, event, experience(player, event.type), "You sever the bond to the shambling horror.");
        return true;
    }

    static void defileTick(Player player, Active event, long now) {
        if (!event.siphoning) return;
        if (event.smoke && now >= event.smokeAt + DEFILE_SMOKE_RESET_TICKS) {
            // "continuing to siphon without reselecting the siphon option will reset progress 3 ticks
            // after the smoke has appeared".
            event.smoke = false;
            event.progress = 0;
            player.sendMessage("Purple smoke billows and your siphoning progress is lost.");
            event.nextProgressAt = now + DEFILE_STEP_TICKS;
            return;
        }
        if (now < event.nextProgressAt) return;
        event.progress++;
        event.nextProgressAt = now + DEFILE_STEP_TICKS;
        if (event.progress >= DEFILE_PROGRESS) {
            finish(player, event, experience(player, event.type), "You siphon away the defile.");
            return;
        }
        if (!event.smoke && random.nextDouble() < DEFILE_SMOKE_CHANCE) {
            event.smoke = true;
            event.smokeAt = now;
            if (!event.npcs.isEmpty()) event.npcs.get(0).setNextForceTalk(new ForceTalk("*fizzle*"));
            player.sendMessage("Purple smoke rises from the defile!");
        }
    }
    /** Stops a defile siphon (the player did something else). */
    public static void stopSiphoning(Player player) {
        for (Active event : state(player).active) if (event.type == Type.DEFILE) event.siphoning = false;
    }

    // ------------------------------------------------------------------ rewards

    static void finish(Player player, Active event, double xp, String message) {
        if(event.owner!=player||!state(player).active.contains(event))return;
        if (xp > 0) player.getSkills().addXp(Skills.NECROMANCY, xp);
        player.sendMessage(message);
        reward(player, event.type);
        Native950AchievementNecromancy.disturbance(player);
        end(player, event);
    }

    /** Main reward rows (item, amount, weight). Equal weights where the wiki gives no rarity (APPROX). */
    static int[][] table(Type type) {
        switch (type) {
            case WANDERING_SOUL: case SPARKLING_GLYPH:
                return new int[][]{{526, 1, 1}, {532, 1, 1}, {534, 1, 1}, {6812, 1, 1}, {55623, 1, 1}, {55625, 1, 1}};
            case SHAMBLING_HORROR:
                return new int[][]{{55599, 20, 1}, {55600, 20, 1}, {55623, 1, 1}, {55625, 1, 1}, {55627, 1, 1}};
            case CORRUPT_GLYPHS:
                return new int[][]{{55599, 30, 1}, {55600, 30, 1}, {55627, 1, 1}, {55629, 1, 1}, {55631, 1, 1}};
            case SOUL_STORM:
                return new int[][]{{55629, 1, 1}, {55631, 1, 1}};
            default: // Defile: the wiki's approximate x/20 rates.
                return new int[][]{{55336, 30, 4}, {55601, 25, 1}, {55596, 2, 2}, {55597, 1, 1}, {55629, 2, 4},
                        {55631, 2, 3}, {55637, 1, 4}, {TOME_OF_EXPERIENCE, 1, 1}};
        }
    }
    static void reward(Player player, Type type) {
        int[][] rows = table(type);
        int total = 0;
        for (int[] row : rows) total += row[2];
        int pick = random.nextInt(total);
        int[] chosen = rows[0];
        for (int[] row : rows) { if (pick < row[2]) { chosen = row; break; } pick -= row[2]; }
        int amount = chosen[1];
        // Ring of Kayazu: "a 20% chance to double the item rewards (excluding uncut moonstones)".
        if (wearing(player, RING_OF_KAYAZU) && random.nextDouble() < 0.20D) amount *= 2;
        give(player, chosen[0], amount);
        if (random.nextInt(MOONSTONE_ONE_IN) == 0) give(player, UNCUT_MOONSTONE, 1);
    }
    static void give(Player player, int id, int amount) {
        if (!Native950NecromancyAssets.item(id)) return;
        if (id == TOME_OF_EXPERIENCE) {
            // "Tomes now go directly to inventory or on the floor."
            for (int i = 0; i < amount; i++)
                if (!Native950Skilling.giveItem(player, id, 1))
                    World.addGroundItem(new Item(id, 1), new WorldTile(player), player, true, 180);
            return;
        }
        Native950NecromancyStorage.deliver(player, id, amount);
    }
    static boolean wearing(Player player, int id) {
        Item ring = player.getEquipment().getItem(Equipment.SLOT_RING);
        return ring != null && ring.getId() == id;
    }

    /** Logout / fixture cleanup. */
    public static void onLogout(Player player) { clear(player); }
}
