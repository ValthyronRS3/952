package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.util.*;

/**
 * Teleport furniture of the 2026 rework beyond the nexus and jewellery boxes (RS3 wiki "Furniture" new functional
 * furniture; "Teak portal"/"Mahogany portal"/"Marble portal", "Seren teleport stone", "Obelisk (furniture)", "Ritual
 * marker (furniture)", "Spirit tree (furniture)", "Fairy ring (furniture)", "Amulet of glory (furniture)", "Cape of
 * legends (furniture)", "Ports table (furniture)").
 *
 * <p>Attunable portals: "attuned with runes equivalent to the cost of 100 casts of the teleport spell ... allowing
 * unlimited teleports to the attuned location. Attuning a portal yields five times the Magic experience". The seven
 * cache loc variants after each base portal (base+1..+7: Varrock, Lumbridge, Falador, Camelot, Ardougne, Watchtower,
 * Canifis) carry the destination ops (op1 primary, op2 the alternative arrival, op3 Attune). The spell data (level,
 * runes = the nexus 1,000-cast bill / 10, arrival) is the verified nexus table; the XP is the cache spell's cast XP x5.
 * The saved destination is the house counter {@code attune_<placement>} (variant 1..7), cleared with the placement.
 *
 * <p>Gates follow the standing rule (quests enforced once native). Achievement-gated alternatives (Grand Exchange,
 * Seers' Village, Yanille) are waived for the same reason: no native achievement system exists to satisfy them.
 */
public final class Native950HousingTeleports {
    private Native950HousingTeleports() { }

    // ---------------------------------------------------------------- attunable portals
    public static final int TEAK = 62299, MAHOGANY = 62301, MARBLE = 62303;
    /** Variant 1..7 -> {primary nexus destination, alternative (0 none)}. */
    private static final int[][] ATTUNE = { {}, { 2, 3 }, { 5, 0 }, { 6, 0 }, { 7, 8 }, { 9, 0 }, { 10, 11 }, { 18, 0 } };
    private static final String[] COLOURS = { "", "yellow", "blue", "purple", "white", "red", "green", "grey" };

    public static boolean attunable(int item) { return item == TEAK || item == MAHOGANY || item == MARBLE; }
    static String attuneKey(int placement) { return "attune_" + placement; }
    public static int variant(Native950HousingState s, Native950HousingState.Furniture f) { return attunable(f.itemId) ? (int) Math.max(0, Math.min(7, s.counter(attuneKey(f.id)))) : 0; }
    public static boolean matches(Native950HousingCatalog.Furniture d, int loc) { return d != null && attunable(d.itemId) && loc > d.objectId && loc <= d.objectId + 7; }

    static Item[] attuneRunes(Native950HousingTravel.Destination d) {
        Item[] nexus = d.runes(); Item[] out = new Item[nexus.length];
        for (int i = 0; i < nexus.length; i++) out[i] = new Item(nexus[i].getId(), nexus[i].getAmount() / 10);
        return out;
    }
    static double attuneXp(Native950HousingTravel.Destination d) {
        Native950Magic.Spell spell = Native950Magic.spell(d.struct);
        return spell == null ? 0 : spell.castExperience() * 5;
    }

    private static boolean attunePortal(final Player p, final Player owner, final WorldObject o, final Native950HousingState.Furniture placed) {
        if (p != owner) { p.sendMessage("Only the house owner can attune this portal."); return true; }
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        for (int v = 1; v <= 7; v++) {
            final int variant = v; final Native950HousingTravel.Destination d = Native950HousingTravel.destination(ATTUNE[v][0]);
            StringBuilder cost = new StringBuilder();
            for (Item rune : attuneRunes(d)) { if (cost.length() > 0) cost.append(", "); cost.append(rune.getAmount()).append(' ').append(Native950Production.name(rune.getId())); }
            choices.add(new Native950ProductionMenu.Choice(d.name + " (" + cost + ")", () -> attune(p, owner, o, placed.id, variant)));
        }
        Native950HousingFurniture.menu(p, "Attune the portal to which teleport?", choices);
        return true;
    }

    public static boolean attune(Player p, Player owner, WorldObject o, int placementId, int variant) {
        if (p != owner || variant < 1 || variant > 7 || !Native950HousingFurniture.ready(p, owner, o, placementId)) return false;
        Native950HousingTravel.verify();
        Native950HousingState s = Native950HousingState.get(owner);
        Native950HousingState.Furniture f = s.furniture(placementId);
        if (f == null || !attunable(f.itemId)) return false;
        if (s.counter(attuneKey(placementId)) == variant) { p.sendMessage("The portal is already attuned to that teleport."); return false; }
        Native950HousingTravel.Destination d = Native950HousingTravel.destination(ATTUNE[variant][0]);
        String gate = Native950HousingTravel.nexusGate(p, d, true);
        if (gate != null) { p.sendMessage(gate.replace("charge this teleport", "attune this portal")); return false; }
        Item[] runes = attuneRunes(d);
        Native950HousingState next;
        try { next = s.withCounter(attuneKey(placementId), variant); }
        catch (IllegalArgumentException full) { p.sendMessage("There are too many active house services to attune another portal."); return false; }
        if (!Native950Housing.commit(owner, s, next, runes, new Item[0], Native950HousingScene.owner(p) == owner)) {
            p.sendMessage("You need the runes for 100 casts of " + d.name + " Teleport in your backpack."); return false;
        }
        double xp = attuneXp(d);
        if (xp > 0) p.getSkills().addXp(Skills.MAGIC, xp);
        p.sendMessage("You attune the portal to " + d.name + ". It glows " + COLOURS[variant] + ".");
        return true;
    }

    private static boolean usePortal(Player p, Player owner, WorldObject o, Native950HousingState.Furniture placed, String label) {
        if ("Attune".equals(label)) return attunePortal(p, owner, o, placed);
        int variant = variant(Native950HousingState.get(owner), placed);
        if (variant == 0) { p.sendMessage("The portal has not been attuned to a destination yet."); return true; }
        String[] ops = o.getDefinitions().options;
        boolean alternative = ops != null && ops.length > 1 && label.equals(ops[1]) && ATTUNE[variant][1] != 0;
        final Native950HousingTravel.Destination d = Native950HousingTravel.destination(ATTUNE[variant][alternative ? 1 : 0]);
        String gate = Native950HousingTravel.nexusGate(p, d, false);
        if (gate != null && !alternative) { p.sendMessage(gate); return true; }
        final int placement = placed.id; final int expected = variant;
        Native950HousingTravel.trip(p, owner, o, placement, d.name, d.tile(), d.danger,
            () -> Native950HousingState.get(owner).counter(attuneKey(placement)) == expected, () -> { });
        return true;
    }

    // ---------------------------------------------------------------- fixed teleport furniture
    static final class Spot {
        final String name; final WorldTile tile; final boolean danger; final String quest;
        Spot(String name, int x, int y, int z, boolean danger, String quest) { this.name = name; tile = new WorldTile(x, y, z); this.danger = danger; this.quest = quest; }
    }
    /** Amulet of glory (furniture) teleport map (wiki). */
    static final Spot[] GLORY = { new Spot("Edgeville", 3087, 3496, 0, false, null), new Spot("Karamja", 2918, 3176, 0, false, null),
        new Spot("Draynor Village", 3080, 3250, 0, false, null), new Spot("Al Kharid", 3305, 3123, 0, false, null) };
    /** Seren teleport stone: the attuned crystal teleport seed destinations (wiki teleport map; Prifddinas is plane 1). */
    static final Spot[] SEREN = { new Spot("Lletya", 2332, 3170, 0, false, "Mourning's End Part I"), new Spot("Temple of Light", 1940, 4640, 0, false, "Mourning's End Part II"),
        new Spot("Amlodd (Prifddinas)", 2157, 3382, 1, false, "Plague's End"), new Spot("Cadarn (Prifddinas)", 2261, 3339, 1, false, "Plague's End"),
        new Spot("Crwys (Prifddinas)", 2263, 3384, 1, false, "Plague's End"), new Spot("Hefin (Prifddinas)", 2185, 3410, 1, false, "Plague's End"),
        new Spot("Iorwerth (Prifddinas)", 2186, 3312, 1, false, "Plague's End"), new Spot("Ithell (Prifddinas)", 2157, 3340, 1, false, "Plague's End"),
        new Spot("Meilyr (Prifddinas)", 2232, 3410, 1, false, "Plague's End"), new Spot("Trahaearn (Prifddinas)", 2231, 3312, 1, false, "Plague's End") };
    /** The six Wilderness obelisks, in Wilderness-level order (centre objects 65625 in the 950 map). */
    static final Spot[] OBELISKS = { new Spot("Level 13 obelisk", 3156, 3620, 0, true, null), new Spot("Level 18 obelisk", 3219, 3656, 0, true, null),
        new Spot("Level 27 obelisk", 3035, 3732, 0, true, null), new Spot("Level 35 obelisk", 3106, 3794, 0, true, null),
        new Spot("Level 44 obelisk", 2980, 3866, 0, true, null), new Spot("Level 50 obelisk", 3307, 3916, 0, true, null) };
    /** Outside the Legends' Guild gate (south notch of the guild's wiki area map). */
    static final Spot LEGENDS = new Spot("Legends' Guild", 2729, 3348, 0, false, "Legends' Quest");
    /** Daemonheim peninsula, outside the castle (wiki Daemonheim map centre 3449,3714; the free arrival south of it). */
    static final Spot DAEMONHEIM = new Spot("Daemonheim", 3449, 3696, 0, false, null);

    static final int GLORY_ITEM = 62111, LEGENDS_ITEM = 62113, SEREN_ITEM = 62683, OBELISK_ITEM = 62685, SPIRIT_TREE_ITEM = 62413, FAIRY_RING_ITEM = 62405, PORTS_TABLE_ITEM = 62673;
    public static boolean ritualMarker(int item) { return item == 62677 || item == 62679 || item == 62681; }

    private static void go(Player p, Player owner, WorldObject o, int placement, Spot s) {
        String gate = Native950HousingPortals.questRefusal(p, s.quest);
        if (gate != null) { p.sendMessage(gate); return; }
        Native950HousingTravel.trip(p, owner, o, placement, s.name, s.tile, s.danger, () -> Native950HousingPortals.questRefusal(p, s.quest) == null, () -> { });
    }
    private static void choose(Player p, Player owner, WorldObject o, int placement, String title, Spot[] spots) {
        List<Native950ProductionMenu.Choice> c = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Spot s : spots) c.add(new Native950ProductionMenu.Choice(s.name, () -> go(p, owner, o, placement, s)));
        Native950HousingFurniture.menu(p, title, c);
    }

    /** Dispatch for teleport furniture; false when the furniture is not one of these. */
    static boolean interact(Player p, Player owner, WorldObject o, Native950HousingCatalog.Furniture def, Native950HousingState.Furniture placed, String label) {
        int item = def.itemId; int id = placed.id;
        if (attunable(item)) return usePortal(p, owner, o, placed, label);
        if (item == GLORY_ITEM && "Rub".equals(label)) { if (!gloryWindow(p, owner, o, id)) choose(p, owner, o, id, "Where would you like to teleport to?", GLORY); return true; }
        if (item == LEGENDS_ITEM && "Teleport".equals(label)) { go(p, owner, o, id, LEGENDS); return true; }
        if (ritualMarker(item) && "Teleport".equals(label)) { go(p, owner, o, id, DAEMONHEIM); return true; }
        if (item == SEREN_ITEM && "Teleport".equals(label)) { choose(p, owner, o, id, "Seren teleport stone", SEREN); return true; }
        if (item == OBELISK_ITEM) {
            if ("Teleport".equals(label)) { go(p, owner, o, id, OBELISKS[com.rs.utils.Utils.random(OBELISKS.length)]); return true; }
            if ("Choose destination".equals(label)) { choose(p, owner, o, id, "Choose an obelisk", OBELISKS); return true; }
        }
        if (item == SPIRIT_TREE_ITEM && ("Talk to".equals(label) || "Teleport".equals(label))) { spiritTree(p, owner, o, id, "Talk to".equals(label)); return true; }
        if (item == FAIRY_RING_ITEM && ("Configure".equals(label) || "Zanaris".equals(label) || "Last-destination".equals(label))) { fairyRing(p, owner, o, id, label); return true; }
        if (item == PORTS_TABLE_ITEM) {
            if ("Manage".equals(label)) { if (!Native950Port.started(p)) p.sendMessage("You need to visit your player-owned port first."); else Native950PortLog.openLog(p); return true; }
            if ("Teleport".equals(label)) { final Player actor = p; Native950HousingTravel.trip(p, owner, o, id, "your port", Native950PortArea.ARRIVAL, false, () -> true, () -> { }); return true; }
        }
        return false;
    }

    // ---------------------------------------------------------------- spirit tree / fairy ring networks
    /**
     * DIALOGUE-UI: the mounted amulet of glory's Rub on the retail teleport window (720), as a worn amulet's
     * (Patch Notes 31 October 2016: "multi-option teleport jewelry ... a standard interface, rather than dialogue options").
     */
    private static boolean gloryWindow(final Player p, final Player owner, final WorldObject o, final int placement) {
        List<Native950OptionSelector.Row> rows = new ArrayList<Native950OptionSelector.Row>();
        for (final Spot s : GLORY) rows.add(Native950OptionSelector.Row.of(s.name, () -> go(p, owner, o, placement, s)));
        rows.add(Native950OptionSelector.Row.nowhere());
        return Native950OptionSelector.open(p, Native950OptionSelector.WHERE, rows, Native950OptionSelector.stationary(p));
    }

    /** Spirit tree (furniture): "functions the same as other spirit trees" - the fixed network's offered destinations. */
    private static void spiritTree(final Player p, final Player owner, final WorldObject o, final int placement, boolean talk) {
        if (talk) p.sendMessage(Native950SpiritTrees.GREETING);
        // DIALOGUE-UI: the Spirit Trees map (1145), "You are here" on its house row; a row leaves through the housing exit.
        if (Native950SpiritTreeMapUi.open(p, Native950SpiritTreeMapUi.HOUSE_ROW, Native950OptionSelector.stationary(p), row -> {
            if (row == Native950SpiritTreeMapUi.HOUSE_ROW) return false;
            final WorldTile t = new WorldTile(Native950SpiritTreeRooterUi.TILES[row]); final String name = Native950SpiritTreeMapUi.name(row);
            Native950HousingTravel.trip(p, owner, o, placement, name, t, false, () -> free(t), () -> p.sendMessage(Native950SpiritTrees.ARRIVED));
            return true;
        })) return;
        List<Native950ProductionMenu.Choice> c = new ArrayList<Native950ProductionMenu.Choice>();
        String[] names = com.rs.game.player.content.SpiritTree.names(); WorldTile[] tiles = com.rs.game.player.content.SpiritTree.teleports();
        for (final int row : Native950SpiritTrees.destinations()) {
            final WorldTile t = tiles[row]; final String name = names[row];
            c.add(new Native950ProductionMenu.Choice(name, () -> Native950HousingTravel.trip(p, owner, o, placement, name, t, false, () -> Native950SpiritTrees.landable(t), () -> p.sendMessage(Native950SpiritTrees.ARRIVED))));
        }
        if (c.isEmpty()) { p.sendMessage("There is nowhere to travel to from here."); return; }
        Native950HousingFurniture.menu(p, "Where would you like to go?", c);
    }

    /** Authored784 wheels and the same saved travel log as ordinary and portable rings. */
    private static void fairyRing(Player p,Player owner,WorldObject object,int placement,String label){
        Native950FairyRingUi.object(p,object,owner,placement,label);
    }

    static boolean free(WorldTile t) { World.getRegion(t.getRegionId(), true); return World.isFloorFree(t.getPlane(), t.getX(), t.getY(), 1); }

    /** Row id the spirit tree network uses for "Your house" (never a SpiritTree table row). */
    public static final int HOUSE_ROW = -2;
    public static boolean hasHouseSpiritTree(Player p) {
        Native950HousingState s = Native950HousingState.get(p); if (!s.owned) return false;
        for (Native950HousingState.Furniture f : s.furniture()) if (f.itemId == SPIRIT_TREE_ITEM) return true; return false;
    }
    public static List<Integer> withHouseSpiritTree(Player p, List<Integer> rows) {
        if (!hasHouseSpiritTree(p)) return rows; List<Integer> out = new ArrayList<Integer>(rows); out.add(HOUSE_ROW); return out;
    }
    /** Another spirit tree's "Your house" (wiki Spirit tree (furniture): the house tree joins the network). */
    public static boolean spiritTreeHome(Player p) {
        if (!hasHouseSpiritTree(p)) { p.sendMessage("Your house has no spirit tree."); return false; }
        if (!Native950Housing.enter(p, false)) return false;
        p.sendMessage(Native950SpiritTrees.ARRIVED); return true;
    }

    /**
     * Fairy ring code AKP from any other ring leads to the dialler's own house (wiki Fairy ring (furniture)); the arrival
     * is beside the house's own fairy ring when one is placed, otherwise the normal house arrival. Called by the fairy
     * ring network (Native950FairyRings) - returns false when the player has no house fairy ring to land at.
     */
    public static boolean hasHouseFairyRing(Player p) {
        Native950HousingState s = Native950HousingState.get(p); if (!s.owned) return false;
        for (Native950HousingState.Furniture f : s.furniture()) if (f.itemId == FAIRY_RING_ITEM) return true; return false;
    }
    public static boolean fairyRingHome(Player p) {
        Native950HousingState s = Native950HousingState.get(p);
        if (!s.owned) { p.sendMessage("You need your own house before you can travel to its fairy ring."); return false; }
        boolean ring = false; for (Native950HousingState.Furniture f : s.furniture()) if (f.itemId == FAIRY_RING_ITEM) ring = true;
        if (!ring) { p.sendMessage("Your house has no fairy ring for code AKP to reach."); return false; }
        return Native950Housing.enter(p, false);
    }
}
