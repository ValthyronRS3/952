package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * big8 PASS 2 (arc): the castaways of the Arc (RS3 wiki <i>Castaways</i>, the ten island pages, <i>Message in a bottle
 * (...)</i>, <i>Treasure map (...)</i>, Module:Rotations/js {@code castaway}).
 *
 * <p><b>Bottles.</b> Ten multilocs in the cache map carry a "Message in a bottle" [Pick up] child when their varbit is
 * 1: 104053-104057 (varbits 33164-33168) and 104720-104724 (varbits 33883-33887), placed exactly at the wiki's pins
 * (Waiko south-east beach, Whale's Maw, Aminishi, Waiko north-west, Cyclosis south shore, the three Turtle islands,
 * Goshima's south dock). "The cycle is a cycle of one day for the first bottle, two days for the second bottle ...", with
 * the rotation module's start dates; "the available bottles changing at daily reset (00:00 UTC)". "Once a message in a
 * bottle is found and/or when a player has walked near its spawn location when it was visible it will always be
 * visible, unless the message in the bottle or its treasure map is in the player's bank or inventory." The varbits
 * are this player's view of the bottles and are written directly ({@link Native950ArcVars}).
 *
 * <p><b>Maps and islands.</b> "Investigate" turns the bottle into its treasure map; "Selecting travel on Quartermaster
 * Gully with any treasure map in your inventory will prompt him to ask if you'd like to travel to the island". Each
 * island is the Arc islet ({@link Native950ArcUncharted#castawayPlan}) with its castaway; "Each castaway will award the
 * player a taijitu after being talked to for the first time" (saved, tag 65, bit per castaway). Azalea Oakheart's
 * island also records the Tuai Leit glider unlock ({@link #gliderUnlocked}).
 *
 * <p><b>Not reachable here:</b> Manti Claws' bottle lies in Aminishi's Spirit Realm (Spiritual Enlightenment), which is
 * not native - its multiloc is absent from the corporeal map, so Christmas Island cannot be found yet.
 */
final class Native950ArcCastaways {
    static final int BAMBOO_AND_TORTLES = 0, TWO_BAMBOO = 1, BAMBOO_AND_STUMPS = 2, NOTHING = 3;
    static final int BOTTLE = 104058, BOTTLE_ALT = 104059;
    /** Journal bits: 0-9 castaway met, 16-25 bottle revealed. */
    static final int REVEALED_SHIFT = 16;

    enum Castaway {
        MILKY_BAY("Milky Bay", "Milky Joel", 104053, 33164, 1875, 11553, 37790, 37795, BAMBOO_AND_TORTLES, "2025-09-01", 23005),
        GOON_DOCKS("The Goon Docks", "One-Eyed Willy", 104054, 33165, 2042, 11789, 37793, 37798, BAMBOO_AND_TORTLES, "2025-08-31", 23002),
        CHRISTMAS_ISLAND("Christmas Island", "Manti Claws", 104055, 33166, -1, -1, 37791, 37796, BAMBOO_AND_TORTLES, "2025-08-31", 23001),
        MONKEYS("The Island Which May or May Not Have Monkeys on It", "Swabbie Steve", 104056, 33167, 2106, 11274, 37794, 37799, BAMBOO_AND_TORTLES, "2025-08-29", 23003),
        SPRINGBREAK("Springbreak Island", "TzHaar-Ga'al-Knot", 104057, 33168, 1797, 11618, 37792, 37797, BAMBOO_AND_TORTLES, "2025-08-30", 23004),
        CANNONBALL_RUN("Cannonball Run", "The Cannonballs", 104720, 33883, 2316, 11141, 38747, 38752, TWO_BAMBOO, "2025-08-31", 23383, 23382),
        EISETES_CRETOR("Eisetes Cretor", "Azalea Oakheart", 104721, 33884, 2277, 11509, 38748, 38753, TWO_BAMBOO, "2025-08-27", 23384),
        THE_HAMLET("The Hamlet", "Harley", 104722, 33885, 2197, 11474, 38749, 38754, NOTHING, "2025-08-29", 23385),
        QUIS_LAND("Quis-land", "Squick", 104723, 33886, 2091, 11435, 38750, 38755, BAMBOO_AND_STUMPS, "2025-08-31", 23386),
        AGAR_ATOLL("Agar Atoll", "Salmon Ella", 104724, 33887, 2449, 11566, 38751, 38756, NOTHING, "2025-08-25", 23387);

        final String island, castaway; final int loc, varbit, bottle, map, layout; final WorldTile tile; final int[] npcs; final long startDay;
        Castaway(String island, String castaway, int loc, int varbit, int x, int y, int bottle, int map, int layout, String start, int... npcs) {
            this.island = island; this.castaway = castaway; this.loc = loc; this.varbit = varbit; this.tile = x < 0 ? null : new WorldTile(x, y, 0);
            this.bottle = bottle; this.map = map; this.layout = layout; this.npcs = npcs;
            this.startDay = java.time.LocalDate.parse(start).toEpochDay();
        }
        int period() { return ordinal() + 1; }
        static Castaway byLoc(int loc) { for (Castaway c : values()) if (c.loc == loc) return c; return null; }
        static Castaway byItem(int item) { for (Castaway c : values()) if (c.bottle == item || c.map == item) return c; return null; }
        static Castaway byNpc(int npc) { for (Castaway c : values()) for (int n : c.npcs) if (n == npc) return c; return null; }
    }

    private static final Map<Player, int[]> PUBLISHED = new WeakHashMap<>();

    private Native950ArcCastaways() { }

    // ------------------------------------------------------------------ the cycle

    /** "Bottle N ... becoming visible once every N days", from its start date (UTC days). */
    static boolean visibleOn(Castaway c, long day) { return Math.floorMod(day - c.startDay, c.period()) == 0; }

    static boolean holds(Player p, int item) {
        try { return p.getInventory().containsItem(item, 1) || p.getBank() != null && p.getBank().getItem(item) != null; }
        catch (RuntimeException unavailable) { return false; }
    }

    static boolean revealed(Native950ArcState s, Castaway c) { return (s.castaways & (1 << (REVEALED_SHIFT + c.ordinal()))) != 0; }
    static boolean met(Native950ArcState s, Castaway c) { return (s.castaways & (1 << c.ordinal())) != 0; }

    /** This player's view of the bottle today. */
    static boolean visible(Player p, Castaway c) {
        if (c.tile == null) return false;
        Native950ArcState s = Native950ArcState.get(p);
        if (holds(p, c.bottle) || holds(p, c.map)) return false;
        return revealed(s, c) || visibleOn(c, Native950ArcState.today());
    }

    /** Publishes the ten bottle varbits (only the changed ones unless {@code force}). */
    static void publish(Player p, boolean force) {
        if (p == null || p.getRealChannel() == null) return;
        int[] now = new int[Castaway.values().length];
        for (Castaway c : Castaway.values()) now[c.ordinal()] = visible(p, c) ? 1 : 0;
        int[] last;
        synchronized (PUBLISHED) { last = PUBLISHED.get(p); PUBLISHED.put(p, now); }
        for (Castaway c : Castaway.values())
            if (force || last == null || last[c.ordinal()] != now[c.ordinal()]) Native950ArcVars.varbit(p, c.varbit, now[c.ordinal()]);
    }

    static void forget(Player p) { synchronized (PUBLISHED) { PUBLISHED.remove(p); } }

    private static final Map<Player, int[]> TICKS = new WeakHashMap<>();

    /** Every five ticks in the Arc: walking near a bottle that is out today reveals it for good; the varbits follow. */
    static void tick(Player p) {
        int[] n;
        synchronized (TICKS) { n = TICKS.computeIfAbsent(p, k -> new int[1]); }
        if (n[0]++ % 5 != 0 || !Native950ArcTravel.inArc(p)) return;
        Native950ArcState s = Native950ArcState.get(p);
        long day = Native950ArcState.today();
        for (Castaway c : Castaway.values())
            if (c.tile != null && !revealed(s, c) && visibleOn(c, day) && p.getPlane() == c.tile.getPlane() && p.withinDistance(c.tile, 12)) {
                s = Native950ArcState.get(p); s.castaways |= 1 << (REVEALED_SHIFT + c.ordinal()); s.save(p);
            }
        publish(p, false);
    }

    // ------------------------------------------------------------------ the bottle, the map

    static int[] objectIds() { int[] out = new int[Castaway.values().length]; for (Castaway c : Castaway.values()) out[c.ordinal()] = c.loc; return out; }
    static boolean isBottleLoc(WorldObject o) { return o != null && Castaway.byLoc(o.getId()) != null; }
    static boolean matches(WorldObject o, int clickedId) { return isBottleLoc(o) && (clickedId == BOTTLE || clickedId == BOTTLE_ALT); }

    /** "Pick up" on a visible bottle. */
    static boolean pickUp(Player p, WorldObject o) {
        Castaway c = Castaway.byLoc(o.getId());
        if (c == null) return false;
        if (!visible(p, c)) { p.sendMessage("There's nothing there."); return false; }
        if (!Native950Skilling.giveItem(p, c.bottle, 1)) { p.sendMessage("You need a free backpack space."); return false; }
        Native950ArcState s = Native950ArcState.get(p); s.castaways |= 1 << (REVEALED_SHIFT + c.ordinal()); s.save(p);
        p.sendMessage("You pick up the message in a bottle.");
        publish(p, false);
        return true;
    }

    static int[] itemIds() {
        int[] out = new int[Castaway.values().length * 2];
        for (Castaway c : Castaway.values()) { out[c.ordinal() * 2] = c.bottle; out[c.ordinal() * 2 + 1] = c.map; }
        return out;
    }

    static boolean handlesItem(int id, String option) {
        Castaway c = Castaway.byItem(id);
        if (c == null) return false;
        return id == c.bottle ? "Investigate".equalsIgnoreCase(option) : "Read".equalsIgnoreCase(option);
    }

    static void useItem(Player p, int slot, int id, String option) {
        Castaway c = Castaway.byItem(id);
        if (c == null) return;
        if (id == c.bottle) {
            if (!Native950Skilling.exchangeSlot(p, slot, c.bottle, 1, new Item[]{new Item(c.map, 1)})) return;
            p.sendMessage("You pull a treasure map out of the bottle. It shows the way to an uncharted island.");
            return;
        }
        p.sendMessage("The map shows the way to " + c.island + ". Quartermaster Gully could take you there.");
    }

    /** The treasure maps carried, in bottle order. */
    static List<Castaway> carriedMaps(Player p) {
        List<Castaway> out = new ArrayList<>();
        for (Castaway c : Castaway.values()) if (p.getInventory().containsItem(c.map, 1)) out.add(c);
        return out;
    }

    /** Quartermaster Gully's "Travel" with a treasure map: offer the island first. True when the offer was made. */
    static boolean offerVoyage(Player p, NPC gully, Runnable travelMap) {
        List<Castaway> maps = carriedMaps(p);
        if (maps.isEmpty()) return false;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
            for (Castaway c : maps) { labels.add("Sail to " + c.island + "."); branches.add(steps(perform(() -> Native950ArcUncharted.castaway(p, c)))); }
            labels.add("No, show me the travel map."); branches.add(steps(perform(travelMap)));
            return join(steps(say(Native950ArcTravel.QUARTERMASTER, maps.size() == 1 ? "That's a treasure map, Captain! Shall we follow it?"
                            : "Treasure maps! Which one shall we follow?")), Native950ArcJournal.pages(labels, branches, 0, "Follow a treasure map?"));
        }, () -> p.withinDistance(gully, 4) && !gully.hasFinished()));
        return true;
    }

    private static List<Step> join(List<Step> a, List<Step> b) { a.addAll(b); return a; }

    // ------------------------------------------------------------------ the castaways

    static boolean isCastaway(int npc) { return Castaway.byNpc(npc) != null; }

    static int[] npcIds() {
        List<Integer> ids = new ArrayList<>();
        for (Castaway c : Castaway.values()) for (int n : c.npcs) ids.add(n);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }

    static boolean handlesNpc(NPC n, String label) {
        return isCastaway(n.getId()) && ("Talk to".equalsIgnoreCase(label) || "Kick".equalsIgnoreCase(label) || "Check".equalsIgnoreCase(label));
    }

    static void interact(Player p, NPC n, String label) {
        Castaway c = Castaway.byNpc(n.getId());
        if (c == null) return;
        if ("Kick".equalsIgnoreCase(label)) { p.sendMessage("You kick " + c.castaway + " across the sand."); return; }
        if ("Check".equalsIgnoreCase(label)) { p.sendMessage(c.castaway + " is a castaway of the Arc."); return; }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            if (met(Native950ArcState.get(p), c)) return steps(say(n.getId(), line(c)));
            return steps(say(n.getId(), line(c)), perform(() -> meet(p, c)));
        }, () -> p.withinDistance(n, 4) && !n.hasFinished()));
    }

    static String line(Castaway c) {
        switch (c) {
            case MILKY_BAY: return "The Harbinger...";
            case MONKEYS: return "Ook!";
            case EISETES_CRETOR: return "Rescued at last! Take this, and look me up at the gnome colony on Tuai Leit - I'll fly you anywhere.";
            default: return "A visitor! I'd almost given up hope of anyone finding this place. Here, take this for your trouble.";
        }
    }

    /** The first conversation: one taijitu, the journal's castaway page. */
    static boolean meet(Player p, Castaway c) {
        Native950ArcState s = Native950ArcState.get(p);
        if (met(s, c)) return false;
        s.castaways |= 1 << c.ordinal(); s.save(p);
        Native950ArcChimes.grantTaijitu(p, 1);
        int found = Integer.bitCount(Native950ArcState.get(p).castaways & 0x3FF);
        p.sendMessage("You find " + c.castaway + " and receive a taijitu. Castaways found: " + found + " of " + Castaway.values().length + ".");
        return true;
    }

    /** The retail Tuai Leit glider unlock ("talk to Azalea Oakheart ... the Tuai Leit gnome glider location"). */
    static boolean gliderUnlocked(Player p) { return met(Native950ArcState.get(p), Castaway.EISETES_CRETOR); }
}
