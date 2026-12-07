package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.RuneCrafting;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The Runespan (RS3 wiki "Runespan", "Runespan points", "Floating essence", "Runespan portal", "Wizard Finix", the
 * creature, node and platform tables; state after the 16 Mar 2026 "Dailyscape Overhaul" point doubling and the 13 Apr 2026
 * Focused Siphoning upgrade). Native route only; the 910 RunespanController stays for legacy players.
 *
 * <ul>
 *   <li>Entry: the low-level portal 79519 (anyone) leads to the lower level; the mid-level portal 79520 (multi-loc, varbit
 *       35024: 106604 mid / 106605 high) needs 50 Runecrafting for the middle level, or 66 plus Wizard Rinsit's portal
 *       redirection (and the portal directed high) for the upper level. Arrival beside each level's Wizard Finix.</li>
 *   <li>Exit: Wizard Finix / the Runespan wizards' "Teleport", or any other way out: whenever a native player carrying
 *       Runespan runes or essence is outside the Runespan, "all runes and essence are turned into points" - each rune
 *       type's points rounded down separately (Runespan points: "four air runes, two mind runes, and one water rune ...
 *       still leave with 0 points").</li>
 *   <li>Floating essence tops the backpack up to 25 Runespan essence. Creatures and nodes are siphoned for one rune per
 *       essence at the wiki level and XP; a creature siphoned five times without pause breaks down and leaves 50 essence.
 *       "Chip off" trades ten of the creature's chipping rune for 10-20 essence, never the same creature again until three
 *       others have been chipped. A failed siphon costs nothing and gives 0 or 2 XP.</li>
 *   <li>Platforms: the 346 platform/ladder objects of the 950 map pair up one-to-one (runespan-links-950.tsv, decoded
 *       from the map: 52/46/33 islands per floor, as the wiki counts them). Crossing takes one of each rune the platform
 *       names (missile platforms: the most abundant elemental rune, ties to the lower rune) unless the player moves to a
 *       bigger island or wears a full ethereal outfit. Vine ladder 33, bone ladder 66.</li>
 *   <li>Wizard Finix sells, once per visit, 10 of each rune the player can siphon at the rune's point value
 *       (354 points at 90).</li>
 * </ul>
 *
 * APPROXIMATIONS (values the wiki does not publish): the siphon success chance (65% creatures / 55% nodes, +2% per level
 * above the requirement, capped at 95%, then x1.075 with Focused Siphoning); one siphon per 3 ticks; the higher rune of a
 * combination node comes up one time in three; "similar size" islands are those where the bigger is less than 1.5x the
 * smaller; node lifetimes (200-500 ticks, then replaced in place or gone for 25-60 ticks), one node site per island at
 * its centre, node mix per floor with the rare high nodes weighted to small islands; a broken creature respawns after
 * 10 ticks. Not implemented: the yellow wizard, the runesphere, the minigame HUD overlay (1274) and the ethereal
 * outfits' 5-7% double-XP chance.
 */
public final class Native950Runespan {
    private Native950Runespan() { }

    public static final int ESSENCE = 24227, DUST = 24228;
    public static final int FLOATING_ESSENCE = 15402, FINIX_ROOF = 15417, FINIX = 15418, RINSIT = 24149;
    public static final int LOW_PORTAL = 79519, MID_PORTAL = 79520, MID_FORM = 106604, HIGH_FORM = 106605, PORTAL_VARBIT = 35024;
    public static final int VINE_UP = 70508, VINE_DOWN = 70509, BONE_UP = 70510, BONE_DOWN = 70511;
    public static final WorldTile LOW_PORTAL_TILE = new WorldTile(3108, 3151, 3), MID_PORTAL_TILE = new WorldTile(3095, 3151, 3);
    public static final WorldTile LOWER_ARRIVAL = new WorldTile(3994, 6105, 1), MIDDLE_ARRIVAL = new WorldTile(4138, 6091, 1),
            UPPER_ARRIVAL = new WorldTile(4296, 6038, 1), ROOF_EXIT = new WorldTile(3107, 3153, 3);
    public static final WorldTile FINIX_ROOF_TILE = new WorldTile(3109, 3155, 3), RINSIT_TILE = new WorldTile(3096, 3155, 3);
    static final int SIPHON = 16596, SIPHON_END = 16599, SIPHON_GFX = 3071, CLIMB_UP = 16668, CLIMB_DOWN = 16675;
    static final int FLOATING_CAP = 25, BREAK_ESSENCE = 50, BREAK_SIPHONS = 5, CHIP_RUNES = 10, CYCLE = 3, RESPAWN = 10;
    static final double BIGGER_ISLAND = 1.5D, FOCUSED = 1.075D;
    private static final String BOUGHT_RUNES = "native950.runespan.boughtRunes", CHIPPED = "native950.runespan.chipped";

    /** The fourteen Runespan runes: item, siphon level, points in tenths (16 Mar 2026 values). */
    public enum Rune {
        AIR(24215, 1, 2), MIND(24217, 1, 4), WATER(24214, 5, 6), EARTH(24216, 9, 8), FIRE(24213, 14, 10), BODY(24218, 20, 14),
        COSMIC(24223, 27, 18), CHAOS(24221, 35, 22), ASTRAL(24224, 40, 26), NATURE(24220, 44, 30), LAW(24222, 54, 34),
        DEATH(24219, 65, 50), BLOOD(24225, 77, 60), SOUL(24226, 90, 70);
        public final int item, level, tenths;
        Rune(int item, int level, int tenths) { this.item = item; this.level = level; this.tenths = tenths; }
        static Rune of(int item) { for (Rune r : values()) if (r.item == item) return r; return null; }
    }

    /** Creature: npc, level, siphon XP, rune made, chipping rune. */
    enum Creature {
        AIR_ESSLING(15403, 1, 9.5, Rune.AIR, Rune.AIR), MIND_ESSLING(15404, 1, 10, Rune.MIND, Rune.AIR),
        WATER_ESSLING(15405, 5, 12.6, Rune.WATER, Rune.AIR), EARTH_ESSLING(15406, 9, 14.3, Rune.EARTH, Rune.WATER),
        FIRE_ESSLING(15407, 14, 17.4, Rune.FIRE, Rune.WATER), BODY_ESSHOUND(15408, 20, 23.1, Rune.BODY, Rune.MIND),
        COSMIC_ESSHOUND(15409, 27, 26.6, Rune.COSMIC, Rune.EARTH), CHAOS_ESSHOUND(15410, 35, 30.8, Rune.CHAOS, Rune.FIRE),
        ASTRAL_ESSHOUND(15411, 40, 35.7, Rune.ASTRAL, Rune.COSMIC), NATURE_ESSHOUND(15412, 44, 43.4, Rune.NATURE, Rune.CHAOS),
        LAW_ESSHOUND(15413, 54, 53.9, Rune.LAW, Rune.ASTRAL), DEATH_ESSWRAITH(15414, 65, 60, Rune.DEATH, Rune.NATURE),
        BLOOD_ESSWRAITH(15415, 77, 73.1, Rune.BLOOD, Rune.LAW), SOUL_ESSWRAITH(15416, 90, 106.5, Rune.SOUL, Rune.BLOOD);
        final int npc, level; final double xp; final Rune rune, chip;
        Creature(int npc, int level, double xp, Rune rune, Rune chip) { this.npc = npc; this.level = level; this.xp = xp; this.rune = rune; this.chip = chip; }
        static Creature of(int npc) { for (Creature c : values()) if (c.npc == npc) return c; return null; }
    }

    /** Node: object, level, runes (lower first) with the XP of each. */
    enum Node {
        CYCLONE(70455, 1, new Rune[]{Rune.AIR}, 19), MIND_STORM(70456, 1, new Rune[]{Rune.MIND}, 20),
        WATER_POOL(70457, 5, new Rune[]{Rune.WATER}, 25.3), ROCK_FRAGMENT(70458, 9, new Rune[]{Rune.EARTH}, 28.6),
        FIREBALL(70459, 14, new Rune[]{Rune.FIRE}, 34.8), VINE(70460, 17, new Rune[]{Rune.WATER, Rune.EARTH}, 30.3, 34.3),
        FLESHY_GROWTH(70461, 20, new Rune[]{Rune.BODY}, 46.2), FIRE_STORM(70462, 27, new Rune[]{Rune.AIR, Rune.FIRE}, 22.8, 41.7),
        CHAOTIC_CLOUD(70463, 35, new Rune[]{Rune.CHAOS}, 61.6), NEBULA(70464, 40, new Rune[]{Rune.COSMIC, Rune.ASTRAL}, 63.8, 85.6),
        SHIFTER(70465, 44, new Rune[]{Rune.NATURE}, 86.8), JUMPER(70466, 54, new Rune[]{Rune.LAW}, 107.8),
        SKULLS(70467, 65, new Rune[]{Rune.DEATH}, 120), BLOOD_POOL(70468, 77, new Rune[]{Rune.BLOOD}, 146.3),
        BLOODY_SKULLS(70469, 83, new Rune[]{Rune.DEATH, Rune.BLOOD}, 144, 175.5), LIVING_SOUL(70470, 90, new Rune[]{Rune.SOUL}, 213),
        UNDEAD_SOUL(70471, 95, new Rune[]{Rune.DEATH, Rune.SOUL}, 144, 255.6);
        final int object, level; final Rune[] runes; final double[] xp;
        Node(int object, int level, Rune[] runes, double... xp) { this.object = object; this.level = level; this.runes = runes; this.xp = xp; }
        static Node of(int object) { for (Node n : values()) if (n.object == object) return n; return null; }
    }

    /** Platform type by cache name: level and runes (null = any elemental rune). */
    enum Platform {
        FLOAT("Float platform", 1, Rune.AIR), EARTH("Earth platform", 9, Rune.EARTH), ICE("Ice platform", 15, Rune.AIR, Rune.WATER),
        SMALL_MISSILE("Small missile platform", 20, Rune.MIND, null), CONJURATION("Conjuration platform", 25, (Rune) null, Rune.MIND, Rune.BODY),
        MISSILE("Missile platform", 35, Rune.CHAOS, null), VINE("Vine platform", 44, Rune.WATER, Rune.EARTH, Rune.NATURE),
        MIST("Mist platform", 50, Rune.WATER, Rune.BODY, Rune.NATURE), COMET("Comet platform", 55, Rune.COSMIC, Rune.ASTRAL, Rune.LAW),
        SKELETAL("Skeletal platform", 66, Rune.DEATH), GREATER_MISSILE("Greater missile platform", 77, Rune.DEATH, Rune.BLOOD, null),
        FLESH("Flesh platform", 85, Rune.BODY, Rune.DEATH, Rune.BLOOD),
        GREATER_CONJURATION("Greater conjuration platform", 95, (Rune) null, Rune.MIND, Rune.BODY, Rune.DEATH, Rune.BLOOD, Rune.SOUL);
        final String name; final int level; final Rune[] runes;
        /** Conjuration platforms name Runespan essence first; the elemental wildcard is a trailing null. */
        final boolean essence, elemental;
        Platform(String name, int level, Rune... runes) {
            this.name = name; this.level = level;
            boolean conj = name.contains("onjuration");
            essence = conj; elemental = !conj && runes[runes.length - 1] == null;
            List<Rune> fixed = new ArrayList<>(); for (Rune r : runes) if (r != null) fixed.add(r);
            this.runes = fixed.toArray(new Rune[0]);
        }
        static Platform named(String name) { for (Platform p : values()) if (p.name.equals(name)) return p; return null; }
    }

    // ------------------------------------------------------------------ map data

    static final class Link {
        final int object; final WorldTile from, partner, land; final int fromArea, toArea;
        Link(int object, WorldTile from, WorldTile partner, WorldTile land, int fromArea, int toArea) {
            this.object = object; this.from = from; this.partner = partner; this.land = land; this.fromArea = fromArea; this.toArea = toArea;
        }
        boolean free() { return toArea >= fromArea * BIGGER_ISLAND; }
    }
    static final class Site { final int island, area; final WorldTile tile; Site(int island, WorldTile tile, int area) { this.island = island; this.tile = tile; this.area = area; } }
    static final class Pin { final int npc; final WorldTile tile; Pin(int npc, WorldTile tile) { this.npc = npc; this.tile = tile; } }

    private static final Map<Integer, Link> LINKS = new HashMap<>();
    private static final List<Site> SITES = new ArrayList<>();
    private static final List<Pin> PINS = new ArrayList<>();
    static {
        try (InputStream in = Native950Runespan.class.getResourceAsStream("/native950/runespan-links-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing Runespan links table");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.US_ASCII));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] f = line.split("\t");
                switch (f[0]) {
                    case "L": LINKS.put(key(i(f[2]), i(f[3])), new Link(i(f[1]), t(f[2], f[3]), t(f[4], f[5]), t(f[6], f[7]), i(f[8]), i(f[9]))); break;
                    case "S": SITES.add(new Site(i(f[1]), t(f[2], f[3]), i(f[4]))); break;
                    case "N": PINS.add(new Pin(i(f[1]), t(f[2], f[3]))); break;
                    default: throw new IllegalStateException("Bad Runespan row " + line);
                }
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
    private static int i(String s) { return Integer.parseInt(s.trim()); }
    private static WorldTile t(String x, String y) { return new WorldTile(i(x), i(y), 1); }
    private static int key(int x, int y) { return (x << 16) | y; }
    static int linkCount() { return LINKS.size(); }
    static int siteCount() { return SITES.size(); }
    static int pinCount() { return PINS.size(); }

    // ------------------------------------------------------------------ area

    public static boolean inside(WorldTile t) {
        return t != null && t.getPlane() == 1 && t.getX() >= 3880 && t.getX() <= 4440 && t.getY() >= 5990 && t.getY() <= 6160;
    }
    /** 1 lower, 2 middle, 3 upper. */
    static int floor(WorldTile t) { return t.getX() > 4280 ? 3 : t.getX() > 4090 ? 2 : 1; }
    static boolean at(WorldObject o, WorldTile t) { return o != null && o.getX() == t.getX() && o.getY() == t.getY() && o.getPlane() == t.getPlane(); }
    static boolean verified(String kind, int id) { return Native950RunespanAssets.verified(kind, id); }
    public static boolean isRunespanItem(int id) { return id >= 24213 && id <= DUST; }

    // ------------------------------------------------------------------ objects

    static boolean portal(WorldObject o) {
        return o != null && (o.getId() == LOW_PORTAL && at(o, LOW_PORTAL_TILE) || o.getId() == MID_PORTAL && at(o, MID_PORTAL_TILE)) && verified("object", o.getId())
                && (o.getId() == LOW_PORTAL || verified("object", MID_FORM) && verified("object", HIGH_FORM));
    }
    static Link link(WorldObject o) {
        if (o == null || o.getPlane() != 1) return null;
        Link l = LINKS.get(key(o.getX(), o.getY()));
        return l != null && l.object == o.getId() && verified("object", o.getId()) ? l : null;
    }
    static Node node(WorldObject o) {
        Node n = o == null ? null : Node.of(o.getId());
        return n != null && inside(o) && verified("object", n.object) ? n : null;
    }

    public static boolean handles(WorldObject o, int option) {
        return option == 1 && (portal(o) || link(o) != null || node(o) != null);
    }

    public static boolean start(Player p, WorldObject o, int option) {
        if (p == null || !p.isNative950() || !handles(o, option)) return false;
        if (portal(o)) return enterPortal(p, o);
        if (node(o) != null) return p.getActionManager().setAction(new Siphon(null, o));
        Link l = link(o);
        switch (o.getId()) {
            case VINE_UP: return ladder(p, o, l, 33, "middle", CLIMB_UP);
            case BONE_UP: return ladder(p, o, l, 66, "upper", CLIMB_UP);
            case VINE_DOWN: case BONE_DOWN: return ladder(p, o, l, 1, null, CLIMB_DOWN);
            default: return cross(p, o, l);
        }
    }

    private static boolean ready(Player p, WorldObject o) {
        return Native950Runecrafting.stationary(p) && p.getNextWalkDirection() == -1 && !p.hasTeleported()
                && Native950Mining.current(o) && Native950Mining.inReach(p, o);
    }
    private static boolean move(Player p, WorldTile to) {
        World.getRegion(to.getRegionId(), true);
        if (!World.isFloorFree(to.getPlane(), to.getX(), to.getY()) || !p.getControlerManager().processObjectTeleport(to)) return false;
        p.getActionManager().forceStop(); if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(new WorldTile(to));
        return true;
    }

    static boolean enterPortal(Player p, WorldObject o) {
        if (!ready(p, o)) return false;
        int level = p.getSkills().getLevel(Skills.RUNECRAFTING);
        WorldTile to = LOWER_ARRIVAL;
        if (o.getId() == MID_PORTAL) {
            if (directedHigh(p)) {
                if (level < 66) { p.sendMessage("You need a Runecrafting level of 66 to enter the high-level Runespan portal."); return false; }
                to = UPPER_ARRIVAL;
            } else {
                if (level < 50) { p.sendMessage("You need a Runecrafting level of 50 to enter the mid-level Runespan portal."); return false; }
                to = MIDDLE_ARRIVAL;
            }
        }
        if (!move(p, to)) return false;
        p.getTemporaryAttributtes().remove(BOUGHT_RUNES);
        p.sendMessage("<col=ff0000>When you leave, all the runes you make here will be removed and converted into reward points.</col>");
        return true;
    }

    /** The mid-level portal leads to the upper level once Rinsit's redirection is bought and set high. */
    static boolean directedHigh(Player p) {
        return Native950RunespanPoints.has(p, Native950RunespanPoints.PORTAL_REDIRECT) && Native950RunespanPoints.has(p, Native950RunespanPoints.PORTAL_HIGH);
    }
    static void sendPortalVarbit(Player p) {
        try { p.getVarsManager().sendVarBit(PORTAL_VARBIT, directedHigh(p) ? 1 : 0); } catch (RuntimeException unavailable) { /* no client sink */ }
    }

    static boolean ladder(Player p, WorldObject o, Link l, int level, String floorName, int anim) {
        if (l == null || !ready(p, o)) return false;
        if (p.getSkills().getLevel(Skills.RUNECRAFTING) < level) {
            p.sendMessage("You need a Runecrafting level of " + level + " to reach the " + floorName + " level of the Runespan."); return false;
        }
        if (!move(p, l.land)) return false;
        p.setNextAnimation(new Animation(anim));
        return true;
    }

    /** The runes this crossing would take, or null (message sent) when the player lacks one. */
    static Item[] crossingCost(Player p, Platform type) {
        List<Item> cost = new ArrayList<>();
        if (type.essence) cost.add(new Item(ESSENCE, 1));
        for (Rune r : type.runes) cost.add(new Item(r.item, 1));
        if (type.elemental) {
            Rune best = null; int most = 0;
            for (Rune r : new Rune[]{Rune.AIR, Rune.WATER, Rune.EARTH, Rune.FIRE}) {
                int have = p.getInventory().getAmountOf(r.item);
                if (have > most) { most = have; best = r; }
            }
            if (best == null) { p.sendMessage("You need an elemental rune to use this platform."); return null; }
            cost.add(new Item(best.item, 1));
        }
        for (Item i : cost) if (p.getInventory().getAmountOf(i.getId()) < 1) {
            p.sendMessage("You need " + describe(type) + " to use this platform."); return null;
        }
        return cost.toArray(new Item[0]);
    }
    static String describe(Platform type) {
        List<String> parts = new ArrayList<>();
        if (type.essence) parts.add("rune essence");
        for (Rune r : type.runes) parts.add(r.name().toLowerCase(Locale.ROOT) + " rune");
        if (type.elemental) parts.add("an elemental rune");
        return String.join(", ", parts);
    }

    static boolean cross(Player p, WorldObject o, Link l) {
        if (l == null || !ready(p, o)) return false;
        Platform type = Platform.named(o.getDefinitions().name);
        if (type == null) return false;
        if (p.getSkills().getLevel(Skills.RUNECRAFTING) < type.level) {
            p.sendMessage("You need a Runecrafting level of " + type.level + " to use this platform."); return false;
        }
        Item[] cost = null;
        if (l.free()) p.sendMessage("You were not charged for travelling to the bigger island.");
        else if (RuneCrafting.hasEtherealOutfit(p)) p.sendMessage("Your ethereal outfit carries you across without using any runes.");
        else if ((cost = crossingCost(p, type)) == null) return false;
        World.getRegion(l.land.getRegionId(), true);
        if (!World.isFloorFree(l.land.getPlane(), l.land.getX(), l.land.getY())) return false;
        if (cost != null && !Native950Skilling.exchange(p, cost, new Item[0])) return false;
        if (!move(p, l.land)) return false;
        p.setNextAnimation(new Animation(16645));
        Native950LeaguesDraynor.platform(p, type);
        return true;
    }

    // ------------------------------------------------------------------ npcs

    static boolean wizard(int id) { return id >= 15431 && id <= 15435; }

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null) return false;
        int id = npc.getId();
        if (!verified("npc", id)) return false;
        if (id == FLOATING_ESSENCE) return option == 1 && inside(npc);
        if (Creature.of(id) != null) return (option == 1 || option == 3) && inside(npc);
        if (id == FINIX) return (option == 1 || option == 3 || option == 4) && inside(npc);
        if (wizard(id)) return (option == 1 || option == 3) && inside(npc);
        if (id == FINIX_ROOF || id == RINSIT) return Native950RunespanShop.handles(npc, option);
        return false;
    }

    public static void interactNpc(Player p, NPC npc, int option) {
        if (p == null || !p.isNative950() || !handlesNpc(npc, option)) return;
        int id = npc.getId();
        if (id == FINIX_ROOF || id == RINSIT) { Native950RunespanShop.interact(p, npc, option); return; }
        if (id == FLOATING_ESSENCE) { collect(p); return; }
        Creature c = Creature.of(id);
        if (c != null) { if (option == 1) p.getActionManager().setAction(new Siphon(npc, null)); else chip(p, npc, c); return; }
        if (option == 3) { leave(p); return; }
        if (id == FINIX && option == 4) { buyRunes(p); return; }
        talk(p, npc);
    }

    private static void talk(Player p, NPC npc) {
        final boolean finix = npc.getId() == FINIX;
        p.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue() {
            int stage;
            @Override public void start() {
                sendNPCDialogue(npc.getId(), NORMAL, "Collect essence from the floating essence, then siphon the creatures and nodes into runes. "
                        + "Use your runes to cross the platforms; when you leave, the guild takes your runes for Runespan points.");
            }
            @Override public void run(int interfaceId, int componentId) {
                if (stage == 0) {
                    stage = 1;
                    if (finix) sendOptionsDialogue("Select an Option", "Can I have some runes?", "Can you teleport me back to the Wizards' Tower?", "Nothing, thanks.");
                    else sendOptionsDialogue("Select an Option", "Can you teleport me back to the Wizards' Tower?", "Nothing, thanks.");
                    return;
                }
                end();
                int choice = (componentId - OPTION_1) / 5;
                if (finix && choice == 0) buyRunes(player);
                else if (finix && choice == 1 || !finix && choice == 0) leave(player);
            }
            @Override public void finish() { }
        });
    }

    static boolean collect(Player p) {
        if (!inside(p)) return false;
        int have = p.getInventory().getAmountOf(ESSENCE);
        if (have >= FLOATING_CAP) {
            p.sendMessage("You have already obtained enough essence from the floating essence. Get more from an essence creature."); return false;
        }
        if (!Native950Skilling.giveItem(p, ESSENCE, FLOATING_CAP - have)) { p.sendMessage("You don't have enough inventory space."); return false; }
        p.setNextAnimation(new Animation(SIPHON_END));
        return true;
    }

    @SuppressWarnings("unchecked")
    static boolean chip(Player p, NPC npc, Creature c) {
        if (!inside(p) || npc.hasFinished()) return false;
        Object stored = p.getTemporaryAttributtes().get(CHIPPED);
        LinkedList<NPC> recent = stored instanceof LinkedList ? (LinkedList<NPC>) stored : new LinkedList<>();
        if (recent.contains(npc)) { p.sendMessage("You need to chip three other creatures before chipping this one again."); return false; }
        if (p.getInventory().getAmountOf(c.chip.item) < CHIP_RUNES) {
            p.sendMessage("You need " + CHIP_RUNES + " " + c.chip.name().toLowerCase(Locale.ROOT) + " runes to chip away at this creature."); return false;
        }
        int essence = Native950BossRandom.live().between(10, 20);
        if (!Native950Skilling.exchange(p, new Item[]{new Item(c.chip.item, CHIP_RUNES)}, new Item[]{new Item(ESSENCE, essence)})) return false;
        recent.addFirst(npc); while (recent.size() > 3) recent.removeLast();
        p.getTemporaryAttributtes().put(CHIPPED, recent);
        p.setNextFaceEntity(npc); p.setNextAnimation(new Animation(SIPHON));
        p.sendMessage("You chip " + essence + " rune essence from the creature.");
        return true;
    }

    /** Wizard Finix's once-a-visit starter runes: 10 of every rune the player can siphon, at the runes' point value. */
    static boolean buyRunes(Player p) {
        if (!inside(p)) return false;
        if (Boolean.TRUE.equals(p.getTemporaryAttributtes().get(BOUGHT_RUNES))) { p.sendMessage("Wizard Finix has already given you runes on this visit."); return false; }
        int level = p.getSkills().getLevel(Skills.RUNECRAFTING), cost = starterCost(level);
        List<Item> runes = new ArrayList<>();
        for (Rune r : Rune.values()) if (level >= r.level) runes.add(new Item(r.item, 10));
        if (Native950RunespanPoints.points(p) < cost) { p.sendMessage("You need " + cost + " Runespan points to buy those runes."); return false; }
        Item[] give = runes.toArray(new Item[0]);
        if (!Native950Skilling.canGiveItems(p, give)) { p.sendMessage("You don't have enough inventory space for the runes."); return false; }
        if (!Native950RunespanPoints.spend(p, cost) || !Native950Skilling.giveItems(p, give)) return false;
        p.getTemporaryAttributtes().put(BOUGHT_RUNES, Boolean.TRUE);
        p.sendMessage("Wizard Finix gives you 10 of each rune you can siphon for " + cost + " Runespan points.");
        return true;
    }
    static int starterCost(int level) { int tenths = 0; for (Rune r : Rune.values()) if (level >= r.level) tenths += r.tenths * 10; return tenths / 10; }

    /** A wizard's teleport back to the top of the Wizards' Tower. */
    static boolean leave(Player p) {
        if (!inside(p)) return false;
        if (!move(p, ROOF_EXIT)) return false;
        convert(p);
        return true;
    }

    // ------------------------------------------------------------------ points

    /** Points the carried Runespan runes are worth, each rune type rounded down on its own. */
    public static int carriedPoints(Player p) {
        int points = 0;
        for (Rune r : Rune.values()) points += p.getInventory().getAmountOf(r.item) * r.tenths / 10;
        return points;
    }

    /** Removes every Runespan rune, essence and dust and banks their points; returns the points added. */
    public static int convert(Player p) {
        if (p == null) return 0;
        int points = carriedPoints(p);
        List<Item> carried = new ArrayList<>();
        for (int id = 24213; id <= DUST; id++) { int n = p.getInventory().getAmountOf(id); if (n > 0) carried.add(new Item(id, n)); }
        if (!carried.isEmpty() && !Native950Skilling.exchange(p, carried.toArray(new Item[0]), new Item[0])) {
            for (int slot = 0; slot < 28; slot++) { // the guild takes them regardless of what else the backpack holds
                Item item = p.getInventory().getItem(slot);
                if (item != null && isRunespanItem(item.getId())) p.getInventory().getItems().set(slot, null);
            }
            p.getInventory().refresh();
        }
        p.getTemporaryAttributtes().remove(BOUGHT_RUNES); p.getTemporaryAttributtes().remove(CHIPPED);
        if (points > 0) {
            int total = Native950RunespanPoints.add(p, points);
            p.sendMessage("The Runecrafting Guild converts your runes into " + points + " Runespan points. You now have " + total + ".");
        }
        return points;
    }

    /** Per-tick: anybody outside the Runespan still carrying its runes has left by some other route. */
    public static void tick(Player p) {
        Native950RunecraftingSkills15Attuner.tick(p); // SKILLS15 runecrafting: the attuner's buff entry and varbits follow the worn off-hand
        if (p == null || !p.isNative950() || inside(p)) return;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item != null && isRunespanItem(item.getId())) { convert(p); return; }
        }
    }

    // ------------------------------------------------------------------ siphoning

    static double successChance(Player p, int required, boolean node) {
        int level = p.getSkills().getLevel(Skills.RUNECRAFTING);
        double chance = Math.min(0.95D, ((node ? 55 : 65) + Math.max(0, level - required) * 2) / 100D);
        if (Native950RunespanPoints.has(p, Native950RunespanPoints.FOCUSED_SIPHONING)) chance = Math.min(1D, chance * FOCUSED);
        return chance;
    }

    /** Siphons a creature (npc) or a node (object) until something stops it. */
    static final class Siphon extends Action {
        final NPC npc; final WorldTile site; int streak; boolean begun, stopped;
        Siphon(NPC npc, WorldObject node) { this.npc = npc; this.site = node == null ? null : new WorldTile(node); }

        private WorldObject currentNode() {
            if (site == null) return null;
            WorldObject o = World.getObjectWithType(site, 10);
            return o != null && Node.of(o.getId()) != null ? o : null;
        }
        private int required() {
            if (npc != null) { Creature c = Creature.of(npc.getId()); return c == null ? Integer.MAX_VALUE : c.level; }
            WorldObject o = currentNode(); return o == null ? Integer.MAX_VALUE : Node.of(o.getId()).level;
        }
        private boolean valid(Player p) {
            if (stopped || !inside(p) || !Native950Runecrafting.stationary(p) || Native950Thieving.underCombat(p)) return false;
            if (npc != null) return !npc.hasFinished() && !npc.isDead() && p.getPlane() == npc.getPlane() && p.withinDistance(npc, 6);
            WorldObject o = currentNode();
            if (o == null) { p.sendMessage("The node has faded away."); return false; }
            return p.getPlane() == o.getPlane() && p.withinDistance(o, 6);
        }
        private boolean eligible(Player p, boolean tell) {
            int need = required();
            if (p.getSkills().getLevel(Skills.RUNECRAFTING) < need) {
                if (tell) p.sendMessage(need == Integer.MAX_VALUE ? "There is nothing to siphon." : "You need a Runecrafting level of " + need + " to siphon from that.");
                return false;
            }
            if (p.getInventory().getAmountOf(ESSENCE) < 1) { if (tell) p.sendMessage("You don't have any rune essence to siphon with."); return false; }
            return true;
        }
        @Override public boolean start(Player p) {
            if (!valid(p) || !eligible(p, true)) return false;
            face(p); p.setNextAnimation(new Animation(SIPHON)); setActionDelay(p, Native950Skilling.cadence(CYCLE)); begun = true; return true;
        }
        private void face(Player p) { if (npc != null) { p.setNextFaceEntity(npc); npc.resetWalkSteps(); } else p.setNextFaceWorldTile(site); }
        @Override public boolean process(Player p) { return valid(p) && eligible(p, true); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            face(p);
            boolean node = npc == null;
            Native950BossRandom random = Native950BossRandom.live();
            if (!random.chance(successChance(p, required(), node))) {
                if (random.chance(0.5D)) p.getSkills().addXp(Skills.RUNECRAFTING, 2);
                p.setNextAnimation(new Animation(SIPHON)); return Native950Skilling.cadence(CYCLE);
            }
            Rune rune; double xp; int level;
            if (node) {
                Node n = Node.of(currentNode().getId()); int pick = n.runes.length > 1 && random.chance(1D / 3D) ? 1 : 0;
                rune = n.runes[pick]; xp = n.xp[pick]; level = n.level;
            } else { Creature c = Creature.of(npc.getId()); rune = c.rune; xp = c.xp; level = c.level; }
            if (!Native950Skilling.exchange(p, new Item[]{new Item(ESSENCE, 1)}, new Item[]{new Item(rune.item, 1)})) {
                p.sendMessage("You don't have enough inventory space."); return -1;
            }
            if(node)Native950AchievementEvents.runespanNode(p,Node.of(currentNode().getId()).name());
            else Native950LeaguesDraynor.siphoned(p, npc.getId());
            p.getSkills().addXp(Skills.RUNECRAFTING, xp); Native950SkillingPets.experience(p, Skills.RUNECRAFTING, xp);
            Native950Urns.fill(p, Skills.RUNECRAFTING, level, xp);
            p.setNextAnimation(new Animation(SIPHON)); p.setNextGraphics(new Graphics(SIPHON_GFX));
            if (!node && ++streak >= BREAK_SIPHONS) { breakCreature(p, npc); return -1; }
            return Native950Skilling.cadence(CYCLE);
        }
        @Override public void stop(Player p) { stopped = true; if (begun) p.setNextAnimation(new Animation(SIPHON_END)); setActionDelay(p, 1); }
    }

    /** Five siphons without pause break the creature: 50 essence to the siphoner, the creature comes back shortly. */
    static void breakCreature(Player p, NPC npc) {
        p.sendMessage("The creature has been broken down. You pick up the essence left by the creature.");
        if (!Native950Skilling.giveItem(p, ESSENCE, BREAK_ESSENCE)) World.addGroundItem(new Item(ESSENCE, BREAK_ESSENCE), new WorldTile(p), p, true, 60);
        respawn(npc, RESPAWN);
    }

    /** Removes a creature and puts an identical one back at its spawn tile after {@code delay} ticks. */
    static void respawn(NPC npc, int delay) {
        if (npc == null || npc.hasFinished()) return;
        final int id = npc.getId(), size = npc.getSize(), wander = npc.getNative950Wander();
        final WorldTile home = new WorldTile(npc.getRespawnTile() != null ? npc.getRespawnTile() : npc);
        Native950World world = Native950World.getInstance();
        final boolean owned = world.nativeNpcs().remove(npc);
        World.removeNative950Npc(npc);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { NPC back = place(id, home, size, wander, owned); if (back == null) stop(); }
        }, delay);
    }

    static NPC place(int id, WorldTile tile, int size, int wander, boolean owned) {
        World.getRegion(tile.getRegionId(), true);
        NPC npc = NPC.createNative950(id, new WorldTile(tile), size);
        World.addNative950Npc(npc);
        try {
            World.updateEntityRegion(npc);
            if (wander > 0) npc.setNative950Wander(wander);
            if (owned) { Native950World.getInstance().nativeCombat().register(npc); Native950World.getInstance().nativeNpcs().add(npc); }
        } catch (RuntimeException failure) { World.removeNative950Npc(npc); throw failure; }
        return npc;
    }

    // ------------------------------------------------------------------ population

    private static final Set<Integer> POPULATED = Collections.synchronizedSet(new HashSet<>());

    /**
     * Legacy spawns.json rows for the Runespan's own NPCs stand down: the wiki pins below replace them. The legacy
     * permanent Runesphere (15448) goes too - on the wiki it is an event that "appears every few hours", not implemented here.
     */
    public static final int RUNESPHERE = 15448;
    public static boolean suppressesLegacy(int regionId, int npcId) {
        if (!(npcId >= FLOATING_ESSENCE && npcId <= FINIX || wizard(npcId) || npcId == RUNESPHERE)) return false;
        for (Pin pin : PINS) if (pin.tile.getRegionId() == regionId) return true;
        return false;
    }

    /** Places the region's wiki NPC pins, the roof wizards and starts its node sites, once per region. */
    public static synchronized void populateRegion(int region) {
        if (!Native950RunespanAssets.verified("npc", FINIX) || !POPULATED.add(region)) return;
        for (Pin pin : PINS) {
            if (pin.tile.getRegionId() != region || !verified("npc", pin.npc)) continue;
            com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(pin.npc);
            int wander = Creature.of(pin.npc) != null && (d.movementCapabilities & NPC.NORMAL_WALK) != 0 ? Native950World.DATA_WANDER_RADIUS : 0;
            place(pin.npc, pin.tile, Math.max(1, d.size), wander, true);
        }
        if (region == FINIX_ROOF_TILE.getRegionId()) {
            place(FINIX_ROOF, FINIX_ROOF_TILE, 1, 0, true);
            if (verified("npc", RINSIT)) place(RINSIT, RINSIT_TILE, 1, 0, true);
        }
        for (Site site : SITES) if (site.tile.getRegionId() == region) cycle(site, Native950BossRandom.live().between(0, 20));
    }

    /** One node site: a node lives a while, then is replaced in place or fades for a while. */
    static void cycle(final Site site, int delay) {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { stop(); spawnNode(site); }
        }, Math.max(0, delay));
    }
    static void spawnNode(final Site site) {
        WorldObject old = World.getObjectWithType(site.tile, 10);
        if (old != null && Node.of(old.getId()) != null) World.removeObject(old);
        else if (old != null) return; // something else stands here now; leave the site idle
        Node n = pickNode(site, Native950BossRandom.live());
        World.spawnObject(new WorldObject(n.object, 10, 0, site.tile.getX(), site.tile.getY(), site.tile.getPlane()));
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                stop();
                Native950BossRandom r = Native950BossRandom.live();
                if (r.chance(0.5D)) { spawnNode(site); return; } // "Occasionally a node will be replaced while still active"
                WorldObject current = World.getObjectWithType(site.tile, 10);
                if (current != null && Node.of(current.getId()) != null) World.removeObject(current);
                cycle(site, r.between(25, 60));
            }
        }, Native950BossRandom.live().between(200, 500));
    }
    static Node pickNode(Site site, Native950BossRandom random) {
        int floor = floor(site.tile);
        List<Node> nodes = new ArrayList<>(); List<Double> weights = new ArrayList<>();
        for (Node n : Node.values()) {
            double w;
            if (floor == 1) w = n.level <= 17 ? 1 : 0;
            else if (floor == 2) w = n.level <= 40 ? 1 : n.level <= 54 ? 0.3 : 0;
            else w = n.level >= 65 ? (site.area < 100 ? 1.5 : 0.5) : 1;
            if (w > 0) { nodes.add(n); weights.add(w); }
        }
        double[] ws = new double[weights.size()]; for (int i = 0; i < ws.length; i++) ws[i] = weights.get(i);
        return random.weighted(nodes, ws);
    }

    static void verifyCacheBindings() {
        Native950RunespanAssets.verifyAll();
        if (LINKS.size() != 346 || SITES.size() < 120) throw new IllegalStateException("Runespan links table incomplete");
        for (Link l : LINKS.values()) {
            Link back = LINKS.get(key(l.partner.getX(), l.partner.getY()));
            if (back == null || !back.partner.matches(l.from)) throw new IllegalStateException("Unpaired Runespan platform " + l.from);
            if (l.object != VINE_UP && l.object != VINE_DOWN && l.object != BONE_UP && l.object != BONE_DOWN
                    && Platform.named(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(l.object).name) == null)
                throw new IllegalStateException("Unknown Runespan platform " + l.object);
        }
        for (Node n : Node.values()) if (!n.name().replace("_", "").equalsIgnoreCase(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(n.object).name.replace(" ", "")))
            throw new IllegalStateException("Runespan node name drift " + n);
    }

    static List<Site> sites() { return Collections.unmodifiableList(SITES); }
    static List<Link> links() { return Collections.unmodifiableList(new ArrayList<>(LINKS.values())); }
    static List<Integer> nodeIds() { List<Integer> out = new ArrayList<>(); for (Node n : Node.values()) out.add(n.object); return out; }
    static int[] runeItems() { return Arrays.stream(Rune.values()).mapToInt(r -> r.item).toArray(); }
}
