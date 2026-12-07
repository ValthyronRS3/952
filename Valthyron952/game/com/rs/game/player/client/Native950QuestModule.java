package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.Collections;
import java.util.List;

/**
 * One quest's complete seam into the server (QUESTS100 foundation, FRAMEWORK 19.1 + ROUTERS "Hook gaps").
 *
 * <p>A quest implements this interface (normally by extending {@link Native950QuestBase}), names its class in
 * {@link Native950QuestModuleTable}, and is loaded reflectively by {@link Native950QuestRegistry}. Every
 * router, world, combat, login and tooling site reaches it through {@link Native950QuestHooks}, which
 * <ul>
 *   <li>indexes the id-scoped hooks by the ids this module lists in {@link #npcIds()}, {@link #objectIds()}
 *       and {@link #itemIds()}: a module is consulted ONLY for ids it lists (the per-viewer NPC visibility,
 *       the per-hit damage hook and the per-slot multiloc match are hot paths);</li>
 *   <li>calls the player-scoped hooks (movement, login, logout, death, buttons, ticks) only on modules that
 *       override them;</li>
 *   <li>wraps EVERY call per module: a throwing module is logged once per hook, counted, and treated as
 *       "not claimed"/"no change"; it never breaks routing, population, ticks or another module.</li>
 * </ul>
 *
 * <p>Every hook has a no-op default except {@link #key}, {@link #status} and {@link #start}. The Player is
 * passed to every claim so a quest claims an NPC, object or item only while it has something to do with
 * it. Claims must be cheap and side-effect free (they run on every click and every approach tick); the
 * matching action re-checks everything the claim checked, because the world can change between them.
 * {@code notes/QUEST-AUTHORING-950.md} says when each hook fires and what it must never do.
 */
interface Native950QuestModule extends Native950QuestRegistry.Native950Quest {
    int[] NONE = new int[0];

    // ---- identity / cache ---------------------------------------------------------------------------
    /** Pins + semantic identity; throws IllegalStateException on drift. Called by preflight (verifyModules) and lazily. */
    default void verifyCacheBindings() { }
    /** NPC ids this module may claim or observe (the NPC-hook index; also the shared-NPC audit). */
    default int[] npcIds() { return NONE; }
    /** Map (base) object ids this module may claim: object options, multiloc forms, item-on-object, examine. */
    default int[] objectIds() { return NONE; }
    /** Item ids this module may claim: backpack options, item-on-item, worn options, equip gate, ground items. */
    default int[] itemIds() { return NONE; }

    // ---- NPCs (indexed by npcIds) ---------------------------------------------------------------------
    /** Claim an NPC option for this player now (walk there, then {@link #interactNpc}). Player-aware: claim only while the quest has something to say. */
    default boolean handlesNpc(Player p, NPC n, int option) { return false; }
    /**
     * The label of this quest's entry in the shared Talk-to chooser. Null means this module owns the whole
     * conversation when it is the only claimant (its script already contains the NPC's ordinary lines);
     * non-null means it is one topic among others, and the chooser also offers the NPC's ordinary transcript.
     * When two or more modules claim one NPC the chooser always opens (default label: the cache quest name).
     */
    default String topic(Player p, NPC n) { return null; }
    /** The claimed option, after the walk and the controller gate (processNPCClickN, option 5 included). */
    default void interactNpc(Player p, NPC n, int option) { }
    /** Claim a backpack item used on this NPC; the router then WALKS to the NPC like an item-on-object. */
    default boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return false; }
    /** The item use, after the walk and the controller processItemOnNPC gate; {@code slot} is the exact backpack slot. */
    default void useItemOnNpc(Player p, NPC n, int slot, int itemId) { }
    /** Per-viewer NPC publication (a stage-bearing multi-NPC child, a quest-only NPC). Hot path: O(1), no side effects. */
    default boolean visible(Player viewer, NPC n) { return true; }
    /** Examine text for this NPC (option 6), or null for the ordinary examine. */
    default String examineNpc(Player p, NPC n) { return null; }
    /** A refusal message when this player may not fight this NPC now (attack, quest aggression, abilities, familiars, NPC target acquisition). */
    default String attackRefusal(Player p, NPC n) { return null; }
    /**
     * True when Attack on this NPC is a quest action rather than native combat (a combat-level 0 lure).
     * Called from the Attack menu and from combat start when no fighter profile exists.
     */
    default boolean consumeAttack(Player p, NPC n) { return false; }
    /** Player-to-NPC damage about to be applied (every style); return the damage to apply. Hot path: no UI, no item moves. */
    default int damage(Player p, NPC n, int requested, Hit.HitLook look) { return requested; }
    /** The NPC died in native combat; {@code killer} is the credited player (most damage). Inside the combat tick: no dialogue. */
    default void onNpcDeath(Player killer, NPC n) { }
    /** A refusal when this merchant's shop must stay shut for this player (Trade option and transcript shop actions). */
    default String shopRefusal(Player p, NPC merchant) { return null; }
    /**
     * QUESTS10 waterfall-quest: RuneScape's approach range for an NPC that no walkable tile touches (Hudon on his rock in
     * the river). True when {@code p} may use {@code n}'s option from where they stand now, without the touching/counter
     * route; {@code option} 0 asks whether an open conversation with {@code n} may continue. Asked per click, per
     * approach tick and per dialogue input: cheap, no side effects. False (the default) keeps the router's own reach.
     */
    default boolean reachesNpc(Player p, NPC n, int option) { return false; }

    // ---- objects (indexed by objectIds, the map/base id) ----------------------------------------------------
    /** Claim an object option (options 1-5). The client may send a multiloc child id: see {@link #matches}. */
    default boolean acceptsObject(Player p, WorldObject o, int option) { return false; }
    /** The claimed option, after the walk and the controller processObjectClickN gate. */
    default void useObject(Player p, WorldObject o, int option) { }
    /** The tile to walk to before the option (a wall decoration's own tile, a puzzle door's side), or null for the object route. */
    default WorldTile approach(Player p, WorldObject o, int option) { return null; }
    /** True when {@code clickedId} is the multiloc form THIS player's client draws for map object {@code o}. */
    default boolean matches(WorldObject o, int clickedId, Player p) { return false; }
    /** Examine text for this object (option 6), or null. */
    default String examineObject(Player p, WorldObject o) { return null; }
    /** Claim a backpack item used on this object (the router walks there with the object route). */
    default boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return false; }
    /**
     * QUESTS10 waterfall-quest: the tile to walk to before a claimed item use (an object across water, such as the rock
     * in Baxtorian Falls a rope is thrown to), or null for the object route. The router then acts only on that tile.
     */
    default WorldTile approachItem(Player p, WorldObject o, int itemId) { return null; }
    /** The item use, after the walk, the controller handleItemOnObject gate and the router's identity re-check. */
    default void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { }

    // ---- items (indexed by itemIds) --------------------------------------------------------------------------
    /** Claim backpack item {@code a} used on backpack item {@code b} (either order is offered). */
    default boolean handlesPair(Player p, int a, int b) { return false; }
    /** The combination; true when something was made (counted as a transaction). */
    default boolean combine(Player p, int slotA, int idA, int slotB, int idB) { return false; }
    /** Claim a backpack option ("Read", "Rub", "Dig", ...) by its cache label. */
    default boolean handlesItem(Player p, int id, String option) { return false; }
    /** The claimed backpack option; {@code option} is the cache label that was clicked. */
    default void useInventory(Player p, int slot, int id, String option) { }
    /** Claim a worn item's option (anything but Remove, or Remove itself when the quest must refuse it). */
    default boolean handlesWorn(Player p, int slot, int id, String option) { return false; }
    default void useWorn(Player p, int slot, int id, String option) { }
    /** A refusal when this player may not wear this item now (backpack Wear/Wield and bank-preset loads). */
    default String equipRefusal(Player p, int itemId) { return null; }
    /** Per-viewer ground-item publication for a quest item (publication and pickup agree). */
    default boolean groundVisible(Player viewer, FloorItem item) { return true; }
    /** False refuses this Take (send the reason yourself). */
    default boolean canTake(Player p, FloorItem item) { return true; }
    /** A Take of this item committed (it is in the backpack now). */
    default void taken(Player p, FloorItem item) { }

    // ---- player lifecycle (called only on modules that override them) ----------------------------------------
    /** Once per tick after this player's movement when the tile changed (walk, run, teleport); from = the last tile observed. */
    default void afterMovement(Player p, int fromX, int fromY, int fromPlane) { }
    // QUESTS10 biohazard: a teleport (spell, lodestone, jewellery, fairy ring, spirit tree...) moved the player; called from
    // ControlerManager.magicTeleported right after the arrival tile is set (type = Magic.MAGIC_TELEPORT/ITEM_TELEPORT/...).
    default void afterTeleport(Player p, int type) { }
    /** The session is ready (save restored, quest vars published, UI up). */
    default void onLogin(Player p) { }
    /** Logout or disconnect, BEFORE the final checkpoint: move the player out of a quest-only area here. Must be idempotent. */
    default void onLogout(Player p) { }
    /** The native death policy ran; the player respawns at the hub next tick. Reset encounters here; never move the player. */
    default void onPlayerDeath(Player p) { }
    /** An interface button no earlier owner claimed; return true when it was this quest's (check the interface is yours and open). */
    default boolean handleButton(Player p, Native950Actions.InterfaceAction action) { return false; }

    // ---- world -------------------------------------------------------------------------------------------------
    /** Authored NPC rows this module needs; placed per region (dedupe radius, blocked tile logged) and answered in the authored audit. */
    default List<Native950QuestSpawns.Spawn> spawns() { return Collections.emptyList(); }
    /** Placement {@link #spawns()} cannot express; return the number placed. */
    default int populateRegion(int region) { return 0; }
    /** True when this exact (id, tile) is a row this module authors outside {@link #spawns()}. */
    default boolean isAuthoredRow(int npcId, int x, int y, int plane) { return false; }
    /** Once per world tick. */
    default void worldTick() { }
    /** Once per world tick for every native player. */
    default void playerTick(Player p) { }

    // ---- tooling -----------------------------------------------------------------------------------------------
    /** {stage, flags} the pipeline acceptance and {@code ;;nxt quest <key> complete} stage as "complete". */
    default int[] completedState() { return null; }
    /** Stages the completed state for tooling; the default writes {@link #completedState()} and publishes. */
    default boolean devComplete(Player p) {
        int[] state = completedState();
        if (state == null || state.length != 2) return false;
        Native950QuestProgress.set(p, key(), state[0], state[1]);
        publish(p);
        return true;
    }
    /** Where {@code ;;nxt quest <key> tp} takes a developer (the quest start). */
    default WorldTile devTile() { return null; }
    /**
     * Refresh this quest's yellow helper arrow ({@link Native950QuestGuide}). Used by {@code ::nextstep}
     * before teleporting to the current objective. Default is a no-op when the module has no helper.
     */
    default void refreshHelper(Player p) { }
    /** One status line for {@code ;;nxt quest <key> status}. */
    default String describe(Player p) {
        return "stage " + Native950QuestProgress.stage(p, key()) + " flags " + Native950QuestProgress.flags(p, key()) + ", status " + status(p);
    }
}
