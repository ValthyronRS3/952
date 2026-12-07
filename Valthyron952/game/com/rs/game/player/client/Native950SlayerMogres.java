package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * SKILLS11P2 slayer: [[Mogre]]s lured out of the [[Ominous Fishing Spot]]s at Mudskipper Point.
 *
 * <p>Wiki (29 Sep 2026): mogres "require completion of the mogre lore activity and a Slayer level of 32 to kill. They
 * reside in the waters of Mudskipper Point and must be lured out of the ominous fishing spots using fishing explosives,
 * their shaker version, super fishing explosives or their shaker version". [[Ominous Fishing Spot]]: "Interacting with
 * them requires 32 Slayer (boostable) and the completion of Mogre (lore activity), which also changes the fishing
 * options to "Explode!". Interacting with the spot before these requirements displays a message saying "Something seems
 * to have scared all the fishes away..."". [[Super fishing explosive]]: "deal 150 life points when a mogre comes out of
 * the water". [[Explosive shaker]]: "an unlimited source of fishing explosive ... can be placed on the tool belt".</p>
 *
 * <p>Cache 2721: the three spots are multiloc bases 10087 (2982,3113), 10088 (2996,3106), 10089 (3005,3117) whose
 * children are 96895 "Ominous Fishing Spot" (Lure/Bait) and 97175 (Explode!) - the wiki's infobox ids and pins. Items:
 * fishing explosive 6664, super fishing explosive 12633, explosive shaker 34963, super explosive shaker 34964; mogre 114
 * (Slayer family 67). The Mogre lore activity is not native: its gate is one predicate ({@link #loreDone}), open.</p>
 */
public final class Native950SlayerMogres {
    private Native950SlayerMogres() { }

    public static final int MOGRE = 114, FISHING_EXPLOSIVE = 6664, SUPER_EXPLOSIVE = 12633, EXPLOSIVE_SHAKER = 34963,
            SUPER_SHAKER = 34964, SLAYER_LEVEL = 32, SUPER_DAMAGE_LP = 150, LEASH = 16;
    /** Multiloc base id -> its tile (x, y). */
    static final int[][] SPOTS = {{10087, 2982, 3113}, {10088, 2996, 3106}, {10089, 3005, 3117}};
    static final String SCARED = "Something seems to have scared all the fishes away...";

    private static final Map<Player, NPC> BY_PLAYER = new IdentityHashMap<>();
    private static final Map<NPC, Player> OWNER = new IdentityHashMap<>();

    /** Lore-activity gate: the activity is not native, so it stays open (standing rule: one predicate). */
    static boolean loreDone(Player p) { return true; }

    /** Item-on-object dispatch mode in Native950Interactions (1-24, 60, 61, 70, 71, 170 are taken). */
    public static final int ITEM_ON_OBJECT_MODE = 122;
    /** Drawn children of the spot multilocs (cache transforms of 10087-10089). */
    static final int SPOT_LURE = 96895, SPOT_EXPLODE = 97175;
    /** Native950Interactions.findObject: a click on a drawn child resolves to its base placement. */
    public static boolean matches(WorldObject o, int clickedId) { return (clickedId == SPOT_LURE || clickedId == SPOT_EXPLODE) && isSpot(o); }

    public static boolean isSpot(WorldObject o) {
        if (o == null || o.getPlane() != 0) return false;
        for (int[] s : SPOTS) if (o.getId() == s[0] && o.getX() == s[1] && o.getY() == s[2]) return true;
        return false;
    }
    /** Object option (Lure / Explode!): uses a belted shaker or a backpack explosive. */
    public static boolean accepts(Player p, WorldObject o, int option) { return p != null && p.isNative950() && option == 1 && isSpot(o); }
    public static boolean acceptsItem(WorldObject o, int itemId) { return isSpot(o) && explosive(itemId); }
    static boolean explosive(int id) { return id == FISHING_EXPLOSIVE || id == SUPER_EXPLOSIVE; }

    public static void useObject(Player p, WorldObject o, int option) {
        if (!accepts(p, o, option)) return;
        int item = Native950Toolbelt.has(p, SUPER_SHAKER) ? SUPER_SHAKER : Native950Toolbelt.has(p, EXPLOSIVE_SHAKER) ? EXPLOSIVE_SHAKER
                : p.getInventory().containsItem(SUPER_EXPLOSIVE, 1) ? SUPER_EXPLOSIVE : p.getInventory().containsItem(FISHING_EXPLOSIVE, 1) ? FISHING_EXPLOSIVE : -1;
        if (item < 0) { p.sendMessage("You need a fishing explosive to lure a mogre out of the water."); return; } // APPROX (wiki silent): text
        String msg = lure(p, o, item);
        if (msg != null) p.sendMessage(msg);
    }
    public static void useItem(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItem(o, itemId)) return;
        String msg = lure(p, o, itemId);
        if (msg != null) p.sendMessage(msg);
    }

    /** Returns a refusal, or null after the mogre emerged and attacks the player. World thread. */
    static synchronized String lure(Player p, WorldObject spot, int item) {
        if (p == null || !isSpot(spot)) return "Nothing interesting happens.";
        if (p.getSkills().getLevel(Skills.SLAYER) < SLAYER_LEVEL || !loreDone(p)) return SCARED; // boostable: current level
        NPC current = BY_PLAYER.get(p);
        if (current != null && !current.hasFinished()) return "You are already fighting a mogre."; // APPROX (wiki silent)
        WorldTile tile = freeBeside(p);
        if (tile == null) return "There is no room for a mogre to come out here.";
        if (explosive(item)) p.getInventory().deleteItem(item, 1);
        NPC mogre = NPC.createNative950Diagnostic(MOGRE, tile);
        try {
            World.addNative950Npc(mogre);
            World.updateEntityRegion(mogre);
            Native950World.getInstance().nativeNpcs().add(mogre);
            Native950World.getInstance().nativeCombat().register(mogre);
        } catch (RuntimeException failure) { remove(mogre); throw failure; }
        if (mogre.getNative950CombatProfile() == null) { remove(mogre); return "The mogre cannot be fought right now."; }
        BY_PLAYER.put(p, mogre); OWNER.put(mogre, p);
        String refusal = Native950World.getInstance().nativeCombat().provoke(p, mogre);
        if (refusal != null) { remove(mogre); return refusal; }
        if (item == SUPER_EXPLOSIVE || item == SUPER_SHAKER)
            mogre.setHitpoints(Math.max(1, mogre.getHitpoints() - SUPER_DAMAGE_LP / Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP));
        p.sendMessage("The explosion disturbs a mogre, which comes out of the water!"); // APPROX (wiki silent): text
        watch(mogre);
        return null;
    }
    public static synchronized NPC mogreOf(Player p) { NPC m = BY_PLAYER.get(p); return m == null || m.hasFinished() ? null : m; }

    private static WorldTile freeBeside(Player p) {
        int[][] around = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {0, 2}, {2, 0}, {0, -2}, {-2, 0}};
        for (int[] d : around) {
            int x = p.getX() + d[0], y = p.getY() + d[1];
            if (World.isFloorFree(p.getPlane(), x, y, 2)) return new WorldTile(x, y, p.getPlane());
        }
        return null;
    }

    /** Native950Slayer.onDeath: a killed mogre leaves after its death animation. */
    static synchronized void died(NPC npc) {
        if (npc == null || !OWNER.containsKey(npc)) return;
        final NPC m = npc;
        WorldTasksManager.schedule(new WorldTask() { @Override public void run() { remove(m); } }, 4);
    }
    private static void watch(final NPC mogre) {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                synchronized (Native950SlayerMogres.class) {
                    Player owner = OWNER.get(mogre);
                    if (owner == null || mogre.hasFinished()) { stop(); return; }
                    if (mogre.isNative950DeathVisible()) return;
                    if (!owner.isActive() || owner.hasFinished() || owner.isDead() || owner.getPlane() != mogre.getPlane()
                            || !owner.withinDistance(mogre, LEASH)) { remove(mogre); stop(); }
                }
            }
        }, 2, 2);
    }
    static synchronized void remove(NPC m) {
        if (m == null) return;
        Player owner = OWNER.remove(m);
        if (owner != null && BY_PLAYER.get(owner) == m) BY_PLAYER.remove(owner);
        try { Native950World.getInstance().nativeNpcs().remove(m); } catch (RuntimeException ignored) { }
        if (!m.hasFinished()) World.removeNative950Npc(m);
    }

    /**
     * {@code Native950PlacedCreatureIndex.categoryLevels} hook: the three fishing spots are where mogres are fought, so
     * the mogre family counts as placed when its native combat row resolves.
     */
    static void categoryLevel(Map<Integer, Integer> lowest) {
        Native950SlayerAssets.Monster monster = Native950SlayerAssets.monster(MOGRE);
        if (monster == null) return;
        Native950NpcCombatCatalog.Resolution verdict = Native950PlacedCreatureIndex.resolution(MOGRE);
        if (verdict == null || verdict.profile == null) return;
        int level = Native950Slayer.requiredLevel(MOGRE, verdict.profile.name);
        Integer prior = lowest.get(monster.categoryId);
        if (prior == null || level < prior) lowest.put(monster.categoryId, level);
    }
}
