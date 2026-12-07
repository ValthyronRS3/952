package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * SKILLS15 woodcutting: the eternal magic tree's 110-update mechanics (RS3 wiki "Eternal magic tree", "Lumberjack's
 * Intuition", "Sharpening stone", "Sharpening stone (status)", "Enchanted bird's nest", Transcript:Eternal magic tree and
 * Transcript:Sharpening stone, fetched 4 Oct 2026).
 * <ul>
 *   <li>Perfect Cut: "guarantees a log from that swing and increases the base experience by 5% for that log at Woodcutting
 *       levels 100-108, and by 10% at levels 109-110"; +10% (11% from 104) under Lumberjack's Intuition, +5% with a
 *       sharpening stone ("additively"); "The first swing under the buff guarantees a Perfect Cut".</li>
 *   <li>Lumberjack's Intuition: falling leaves on a side the player is not using; chopping from one of its three tiles gives
 *       the 30-second buff (5% XP for one log, 3% bird's nests, 1% enchanted bird's nests; 6/4/2 from 104); "Activating
 *       Lumberjack's Intuition within the first nine seconds will guarantee a bird's nest"; it "ends immediately if any
 *       other tree ... is chopped but does not end when the current eternal magic tree is felled". Buff bar struct 29054
 *       ("Lumberjack's Intuition" Infobox Buff id), sharpening stone 29049.</li>
 * </ul>
 * Unpublished numbers (APPROX, listed in the report): base Perfect Cut chance {@value #PERFECT_BASE}%, leaves appear on
 * {@value #LEAVES_DENOMINATOR_TEXT} eternal-tree chop attempts and stay {@value #LEAVES_TICKS} ticks; the falling-leaves spot
 * animation {@value #LEAVES_GFX} is INFERRED (950 spot 8439, model 135303 / seq 36561, modelled with the 110 update next to
 * the tree's own models 135354-135357); its sound is UNBOUND.
 */
public final class Native950WoodcuttingSkills15Eternal {
    private Native950WoodcuttingSkills15Eternal() { }

    /** APPROX (wiki silent): base Perfect Cut chance in percent. */
    static final int PERFECT_BASE = 5;
    /** APPROX (wiki silent): one leaves event per this many eternal-tree attempts without leaves or the buff. */
    static final int LEAVES_DENOMINATOR = 50;
    static final String LEAVES_DENOMINATOR_TEXT = "1/50";
    /** APPROX: leaves stay as long as the guaranteed-nest window ("first nine seconds") = 15 ticks. */
    static final int LEAVES_TICKS = 15, NEST_WINDOW_TICKS = 15, BUFF_TICKS = 50;
    static final int LEAVES_GFX = 8439;
    public static final int INTUITION_STRUCT = 29054, SHARPENING_STRUCT = 29049;
    public static final int SHARPENING_STONE = 58257, ENCHANTED_NEST = 58241;
    /** "20 minutes of buff is gained from one sharpening stone, and the time can be stacked up to 60 minutes." */
    static final long SHARPEN_MILLIS = 20 * 60_000L, SHARPEN_CAP_MILLIS = 60 * 60_000L, SHARPEN_WARN_MILLIS = 40 * 60_000L;
    /** Sharpening stone expiry (wall clock, ms), SKILLS15 woodcutting tag range 345-349. */
    public static final int SHARPEN_TAG = 346;
    static LongSupplier wallClock = System::currentTimeMillis;

    private static final String KEY = "native950.woodcutting.skills15.eternal";

    static final class State {
        String leavesTree, buffTree;
        List<WorldTile> leafTiles = new ArrayList<>();
        long leavesAt = -1, leavesUntil = -1, buffUntil = -1, buffMillis;
        boolean firstSwing;
        long ticks;
    }

    static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s = new State();
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    static String key(WorldObject tree) { return tree.getPlane() + ":" + tree.getX() + ":" + tree.getY(); }

    /** Called from the action's process() every tick while chopping; advances this player's eternal-tree clock. */
    public static void tick(Player p) { if (p != null) state(p).ticks++; }

    public static boolean intuition(Player p) {
        if (p == null) return false;
        State s = state(p);
        if (s.buffTree == null) return false;
        if (s.ticks >= s.buffUntil || wallClock.getAsLong() - s.buffMillis > BUFF_TICKS * 600L + 1200L) { end(p, s); return false; }
        return true;
    }

    private static void end(Player p, State s) {
        s.buffTree = null; s.buffUntil = -1; s.firstSwing = false;
        Native950BuffBar.clear(p, INTUITION_STRUCT);
    }

    static boolean high(Player p) { return p.getSkills().getLevel(Skills.WOODCUTTING) >= 104; }

    /**
     * One chop attempt. Non-eternal trees end the buff. On an eternal tree: activates Intuition when the player stands
     * under falling leaves, rolls new leaves, then returns whether this swing is a Perfect Cut (forced success).
     */
    public static boolean attempt(Player p, WorldObject tree, Native950WoodcuttingTables.Family family) {
        if (p == null || tree == null || family == null) return false;
        State s = state(p);
        boolean eternal = family.is("timed");
        if (!eternal || s.buffTree != null && !s.buffTree.equals(key(tree))) { if (s.buffTree != null) end(p, s); if (!eternal) return false; }
        String k = key(tree);
        // Activation from a leaf tile.
        if (k.equals(s.leavesTree) && s.ticks < s.leavesUntil && onLeaf(p, s)) {
            boolean quick = s.ticks - s.leavesAt <= NEST_WINDOW_TICKS;
            s.buffTree = k; s.buffUntil = s.ticks + BUFF_TICKS; s.buffMillis = wallClock.getAsLong(); s.firstSwing = true;
            s.leavesTree = null; s.leavesUntil = -1; s.leafTiles.clear();
            Native950BuffBar.driveBoss(INTUITION_STRUCT);
            Native950BuffBar.show(p, INTUITION_STRUCT, BUFF_TICKS);
            if (quick) {
                int nest = Native950WoodcuttingSkills15.groveNest(p, Native950WoodcuttingSkills15.random.applyAsInt(Integer.MAX_VALUE));
                Native950WoodcuttingItems.drop(p, nest > 0 ? nest : Native950WoodcuttingItems.pickNestType(Native950WoodcuttingSkills15.random.applyAsInt(Integer.MAX_VALUE)));
                p.sendMessage("<col=00ff00>Your quick reflexes guarantee you a bird's nest!</col>");
            }
        }
        boolean buff = intuition(p) && k.equals(s.buffTree);
        // New leaves only when neither leaves nor the buff are running.
        if (!buff && (s.leavesTree == null || s.ticks >= s.leavesUntil)
                && Native950WoodcuttingSkills15.random.applyAsInt(LEAVES_DENOMINATOR) == 0) leaves(p, s, tree);
        // Intuition's nest and enchanted nest chances on every attempt.
        if (buff) {
            if (Native950WoodcuttingSkills15.random.applyAsInt(100) < (high(p) ? 4 : 3)) {
                int nest = Native950WoodcuttingSkills15.groveNest(p, Native950WoodcuttingSkills15.random.applyAsInt(Integer.MAX_VALUE));
                Native950WoodcuttingItems.drop(p, nest > 0 ? nest : Native950WoodcuttingItems.pickNestType(Native950WoodcuttingSkills15.random.applyAsInt(Integer.MAX_VALUE)));
            }
            if (Native950WoodcuttingSkills15.random.applyAsInt(100) < (high(p) ? 2 : 1)) dropEnchanted(p);
        }
        if (buff && s.firstSwing) { s.firstSwing = false; return true; }
        int chance = PERFECT_BASE + (buff ? (high(p) ? 11 : 10) : 0) + (sharpened(p) ? 5 : 0);
        return Native950WoodcuttingSkills15.random.applyAsInt(100) < chance;
    }

    /** Perfect Cut and Intuition experience for one received log: base x (5% / 10% at 109+) and x (5% / 6% at 104+). */
    public static double bonusXp(Player p, boolean perfect, double baseXp, boolean logObtained) {
        if (p == null || !logObtained) return 0;
        double bonus = 0;
        if (perfect) bonus += baseXp * (p.getSkills().getLevel(Skills.WOODCUTTING) >= 109 ? 0.10 : 0.05);
        if (intuition(p)) bonus += baseXp * (high(p) ? 0.06 : 0.05);
        return bonus;
    }

    private static boolean onLeaf(Player p, State s) {
        for (WorldTile t : s.leafTiles) if (t.matches(p)) return true;
        return false;
    }

    /** Leaves on one side the player is not using: the three tiles along that side of the 3x3 tree. */
    static void leaves(Player p, State s, WorldObject tree) {
        int x = tree.getX(), y = tree.getY(), plane = tree.getPlane(), size = tree.getDefinitions().sizeX;
        int mine = p.getX() < x ? 0 : p.getX() >= x + size ? 1 : p.getY() < y ? 2 : 3;
        List<List<WorldTile>> sides = new ArrayList<>();
        for (int side = 0; side < 4; side++) {
            if (side == mine) continue;
            List<WorldTile> tiles = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                WorldTile t = side == 0 ? new WorldTile(x - 1, y + i, plane) : side == 1 ? new WorldTile(x + size, y + i, plane)
                        : side == 2 ? new WorldTile(x + i, y - 1, plane) : new WorldTile(x + i, y + size, plane);
                if (World.isFloorFree(plane, t.getX(), t.getY(), 1)) tiles.add(t);
            }
            if (!tiles.isEmpty()) sides.add(tiles);
        }
        if (sides.isEmpty()) return;
        s.leafTiles = sides.get(Native950WoodcuttingSkills15.random.applyAsInt(sides.size()));
        s.leavesTree = key(tree); s.leavesAt = s.ticks; s.leavesUntil = s.ticks + LEAVES_TICKS;
        for (WorldTile t : s.leafTiles) Native950ZoneEffects.tileGraphic(p, t, LEAVES_GFX, 0, 0);
    }

    /** Test/inspection seam: the current leaf tiles (empty when none). */
    static List<WorldTile> leafTiles(Player p) { return new ArrayList<>(state(p).leafTiles); }

    // ------------------------------------------------------------------ enchanted bird's nest

    static void dropEnchanted(Player p) {
        String line = Native950WoodcuttingSkills15.deliverNest(p, ENCHANTED_NEST);
        p.sendMessage(line.replace("You find a bird's nest.", "You find an enchanted bird's nest!"));
    }

    static final class Row { final int itemId, weight, min, max; final String name;
        Row(String[] r) { itemId = Integer.parseInt(r[1]); weight = Integer.parseInt(r[2]); min = Integer.parseInt(r[3]); max = Integer.parseInt(r[4]); name = r[5]; } }
    static final List<Row> ENCHANTED = new ArrayList<>();
    static {
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-skills15-eternal-950.tsv"))
            if ("enchanted".equals(r[0])) ENCHANTED.add(new Row(r));
    }

    /** One roll of the enchanted nest table, plus the empty nest. */
    public static Item[] enchantedContents(int sample, int quantitySample) {
        int total = 0; for (Row r : ENCHANTED) total += r.weight;
        int target = Math.floorMod(sample, total);
        for (Row r : ENCHANTED) {
            target -= r.weight;
            if (target < 0) return new Item[]{new Item(r.itemId, r.min + Math.floorMod(quantitySample, r.max - r.min + 1)), new Item(5075, 1)};
        }
        return null;
    }

    // ------------------------------------------------------------------ sharpening stone

    public static boolean sharpened(Player p) { return sharpenedUntil(p) > wallClock.getAsLong(); }

    static long sharpenedUntil(Player p) {
        byte[] b = Native950FeatureState.stored(p).get(SHARPEN_TAG);
        if (b == null || b.length != 9 || b[0] != 1) return 0;
        long v = 0; for (int i = 1; i < 9; i++) v = v << 8 | (b[i] & 255L);
        return v;
    }

    static void setSharpenedUntil(Player p, long until) {
        byte[] b = new byte[9]; b[0] = 1;
        for (int i = 8; i >= 1; i--) { b[i] = (byte) until; until >>>= 8; }
        Native950FeatureState.put(p, SHARPEN_TAG, b);
    }

    /** Transcript:Sharpening stone "Sharpen axe" (below 40 minutes remaining; the warning dialogue covers the rest). */
    public static boolean sharpen(Player p, int slot) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != SHARPENING_STONE) return false;
        long now = wallClock.getAsLong(), until = Math.max(now, sharpenedUntil(p));
        if (until - now >= SHARPEN_WARN_MILLIS) {
            p.getDialogueManager().startDialogue(new SharpenWarning(slot));
            return true;
        }
        return apply(p, slot);
    }

    static boolean apply(Player p, int slot) {
        if (!Native950Skilling.exchangeSlot(p, slot, SHARPENING_STONE, 1, new Item[0])) return false;
        long now = wallClock.getAsLong(), until = Math.min(Math.max(now, sharpenedUntil(p)) + SHARPEN_MILLIS, now + SHARPEN_CAP_MILLIS);
        setSharpenedUntil(p, until);
        p.sendMessage("You run the sharpening stone over your hatchet's edge, increasing your perfect cut chance by 5%.");
        Native950BuffBar.driveBoss(SHARPENING_STRUCT);
        Native950BuffBar.show(p, SHARPENING_STRUCT, (int) Math.min(Integer.MAX_VALUE, (until - now) / 600L));
        return true;
    }

    /** Transcript: "WARNING: You will not gain the full length of this item as you still have another active." */
    static final class SharpenWarning extends com.rs.game.player.dialogue.Dialogue {
        private final int slot;
        SharpenWarning(int slot) { this.slot = slot; }
        @Override public void start() {
            sendItemDialogue(SHARPENING_STONE, 1, "<col=ff0000>WARNING:</col> You will not gain the full length of this item as you still have another active.");
        }
        @Override public void run(int interfaceId, int componentId) {
            if (stage == -1) { stage = 0; sendOptionsDialogue("Are you sure you want to continue?", "Yes, use another item.", "No, do not use another item."); return; }
            if (componentId == OPTION_1) apply(player, slot);
            end();
        }
        @Override public void finish() { }
    }
}
