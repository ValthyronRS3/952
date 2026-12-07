package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 hunter: the trap TRIGGER transitions. Wiki "Box trap" (Laying traps): "Note that just because the animal walks
 * under the trap doesn't mean it has been caught. It must go through the animation of entering the trap first." The 950
 * cache ships, beside every trap's Check / failed morph, an option-less loc whose own objectAnimation is that trigger
 * (950 definitions dumped by tools/Native950HunterSkills15Defs.java):
 * <ul>
 *   <li>bird snare: 19177/19179/19181/19183/19185 (seq 5173) before the per-bird Check 19178..19186 (seq 5174); the fail
 *       trigger 19176 (seq 5169) before the fallen snare 19174 (seq 5170);</li>
 *   <li>box trap: 19188 (seq 5175, frame sound 17069 = the box snapping shut) before every Shaking box (seq 5179, frame
 *       sounds 17216/67); the Penguin Hunter area's own family 43474 (seq 11771, frame sound 17069) before 43470;</li>
 *   <li>net trap: catch trigger (seq 5268) 19655/19658/19666/19674/114086/43478 before Check 19654/19659/19667/19675/
 *       114087/43479, fail trigger (seq 5270) 19657/19660/19668/19676/28561/114088/43480 before the dropped net
 *       19656/19661/19669/19677/28562/114089/43481 (seq 5271);</li>
 *   <li>magic box: 19225 (seq 5222, frame sound 1210) before Retrieve 19226 (seq 5221);</li>
 *   <li>tortle trap: 104014/104016/104018 (seq 29102, frame sounds 415/15176) before Check 104015/104017/104019.</li>
 * </ul>
 * Grade: INFERRED (each trigger loc is the option-less neighbour of its result morph and carries the trigger sequence; the
 * wiki publishes no ids). The sequences' frame sounds then play in the client, so the box snap is heard again.
 * LIMIT: the per-creature/per-approach-side box variants (19193-19204, 28568-28571, 91234-91249 ...) and the deadfall
 * triggers (19207-19214) are not bound - which creature/side each one shows is unpublished; the generic 19188 is used.
 * APPROX (wiki silent): the trigger loc is shown for {@link #TRIGGER_TICKS} ticks before the result morph.
 */
final class Native950HunterSkills15Traps {
    static final int TRIGGER_TICKS = 2;
    private static final Map<Integer, Integer> TRIGGERS = new HashMap<>();
    static {
        int[][] pairs = {
            // bird snare: result <- trigger
            {19178, 19177}, {19180, 19179}, {19182, 19181}, {19184, 19183}, {19186, 19185}, {19174, 19176},
            // net trap catch / fail
            {19654, 19655}, {19659, 19658}, {19667, 19666}, {19675, 19674}, {114087, 114086}, {43479, 43478},
            {19656, 19657}, {19661, 19660}, {19669, 19668}, {19677, 19676}, {28562, 28561}, {114089, 114088}, {43481, 43480},
            // magic box, tortle trap, penguin box
            {19226, 19225}, {104015, 104014}, {104017, 104016}, {104019, 104018}, {43470, 43474},
            // rockodile (plover birds): trigger 109409 (seq 30855) before Check 109411 (seq 30857)
            {109411, 109409}};
        for (int[] p : pairs) TRIGGERS.put(p[0], p[1]);
    }
    /** The ordinary box trap's own closing loc (laid 19187 -> 19188, seq 5175 with the snap frame sound 17069). */
    static final int BOX_TRIGGER = 19188;
    /** Every Shaking box result the creature table uses (box rows' caught morphs). */
    static boolean shakingBox(int id) {
        try {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
            return d != null && "Shaking box".equals(d.name);
        } catch (RuntimeException e) { return false; }
    }

    /** The trigger loc shown before {@code resultId}, or -1 when the cache has none bound here. */
    static int trigger(int resultId) {
        Integer t = TRIGGERS.get(resultId);
        if (t != null) return Native950HunterAssets.verified("object", t) ? t : -1;
        if (resultId != 43470 && shakingBox(resultId)) return Native950HunterAssets.verified("object", BOX_TRIGGER) ? BOX_TRIGGER : -1;
        return -1;
    }

    static final class Pending {
        final Native950HunterTraps.Laid laid; final int resultId, triggerId; int ticks;
        Pending(Native950HunterTraps.Laid laid, int resultId, int triggerId) { this.laid = laid; this.resultId = resultId; this.triggerId = triggerId; ticks = TRIGGER_TICKS; }
    }
    private static final List<Pending> PENDING = new ArrayList<>();

    /** Shows the trigger loc now and the result morph {@link #TRIGGER_TICKS} ticks later; false when there is no trigger. */
    static boolean begin(Native950HunterTraps.Laid laid, int resultId) {
        int t = trigger(resultId);
        if (t < 0) return false;
        cancel(laid);
        World.spawnObject(new WorldObject(t, laid.type, laid.rotation, laid.tile));
        PENDING.add(new Pending(laid, resultId, t));
        return true;
    }

    /** Once per world tick (Native950HunterTraps.tick): swap each finished trigger for its result morph. */
    static void advance() {
        if (PENDING.isEmpty()) return;
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (Native950HunterTraps.at(p.laid.tile) != p.laid || p.laid.currentId != p.resultId) { it.remove(); continue; }
            if (--p.ticks > 0) continue;
            it.remove();
            World.spawnObject(new WorldObject(p.resultId, p.laid.type, p.laid.rotation, p.laid.tile));
        }
    }

    /** The trap leaves the world (collected, collapsed, reset): drop its pending swap; returns the trigger id shown, or -1. */
    static int cancel(Native950HunterTraps.Laid laid) {
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (p.laid == laid) { it.remove(); return p.triggerId; }
        }
        return -1;
    }

    static boolean pending(Native950HunterTraps.Laid laid) { for (Pending p : PENDING) if (p.laid == laid) return true; return false; }
    static void forget() { PENDING.clear(); }
    static List<Pending> pendingView() { return Collections.unmodifiableList(new ArrayList<>(PENDING)); }

    // ------------------------------------------------------------------ plover birds (Sophanem)

    /** Wiki "Plover bird": "set up a trap using the nearby rockodiles and a log"; the rockodile is that bird's trap alone. */
    static final int ROCKODILE = 109405, PLOVER = 24493;
    static boolean anchorAllows(Native950HunterCreatures.TrapDef def, Native950HunterCreatures.Row row) {
        boolean plover = row != null && row.npcIds.length == 1 && row.npcIds[0] == PLOVER;
        return (def != null && def.anchor == ROCKODILE) == plover;
    }

    // ------------------------------------------------------------------ yellow salamander (Anachronia)

    /** Wiki "Yellow salamander": NPC 26576, released on catch ("there is no item or weapon version of it"). */
    static final int YELLOW_SALAMANDER = 26576, COMPACTED_HIDES = 47935, REINFORCED_PELT = 47939, RIB_BONE = 47941;

    /**
     * Wiki "Yellow salamander" Loot: Compacted hides x1 "Uncommon", Reinforced dinosaur pelt x1 "1/1000", Dinosaur rib bone
     * x1 "1/1000". APPROX (wiki silent): "Uncommon" is rolled as 1/10.
     */
    static List<Item> extraLoot(Native950HunterCreatures.Row caught, IntUnaryOperator rolls) {
        List<Item> out = new ArrayList<>();
        if (caught == null || caught.npcIds.length != 1 || caught.npcIds[0] != YELLOW_SALAMANDER) return out;
        if (rolls.applyAsInt(10) == 0 && Native950HunterAssets.item(COMPACTED_HIDES)) out.add(new Item(COMPACTED_HIDES, 1));
        if (rolls.applyAsInt(1000) == 0 && Native950HunterAssets.item(REINFORCED_PELT)) out.add(new Item(REINFORCED_PELT, 1));
        if (rolls.applyAsInt(1000) == 0 && Native950HunterAssets.item(RIB_BONE)) out.add(new Item(RIB_BONE, 1));
        return out;
    }

    static boolean released(Native950HunterCreatures.Row caught) { return caught != null && caught.npcIds.length == 1 && caught.npcIds[0] == YELLOW_SALAMANDER; }

    private Native950HunterSkills15Traps() { }
}
