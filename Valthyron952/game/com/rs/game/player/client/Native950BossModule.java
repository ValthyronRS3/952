package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

/**
 * BOSSES foundation (C0, complete): one module per roster key or system (FOUNDATION 1.1, 2.1). A boss module is
 * {@code Native950B<Camel>} (roster key in CamelCase), a system module {@code Native950BSys<Camel>}; both are listed
 * with a never-reused numeric id in {@link Native950BossModuleTable} and loaded reflectively by
 * {@link Native950BossRegistry}. Every hook reaches the module only through {@link Native950BossHooks}, which isolates
 * every call (a throw is logged once, counted and read as "not mine" / "no change").
 *
 * <p><b>Invariants</b> (the quest-module rules, C/Native950QuestModule.java:14-35): claims are cheap and side-effect
 * free; the action re-checks everything the claim checked; a module lists only ids it may claim; option 6 (examine)
 * is never claimed; {@link #visible} and {@link #matches} allocate nothing. Death-policy answers
 * ({@link #graveTile}, {@link #respawnTile}, {@link #safeDeath}, {@link #teleportRefusal}, {@link #logoutRequest})
 * are asked of the module that owns the player's context first (the owner of the player's boss instance session,
 * else the owner of a public battle whose arena contains the player), then of the other modules in table order,
 * then of the {@code Native950BossDeath} defaults. A {@link #respawnTile} inside the module's own instance requires a
 * non-null {@link #safeDeath} (otherwise Death's office cannot open; the dispatcher refuses such a tile and the
 * audit reports it).
 */
interface Native950BossModule {
    int[] NONE = new int[0];
    // ---- identity
    /** == its {@link Native950BossModuleTable} row key ("king-black-dragon" / "sys:gwd1-dungeon"). */
    String key();
    /** The identity of this key (identity.properties); null for system modules. */
    default Native950BossKey bossKey() { return Native950BossKey.of(key()); }
    /** Pins + semantic identity; throws IllegalStateException on drift. */
    default void verifyCacheBindings() { }
    /** NPC-hook index; the registry ALSO indexes the identity's forms=, killIds= and hardModeKillIds=. */
    default int[] npcIds() { return NONE; }
    /** Base map ids (claims, approach, matches, examine, item-on-object). */
    default int[] objectIds() { return NONE; }
    /** Backpack options, item pairs, item-on-X. */
    default int[] itemIds() { return NONE; }
    // ---- NPCs (Attack is routed to combat at C/Native950Interactions.java:1672; see the encounter's attackRequested)
    default boolean handlesNpc(Player p, NPC n, int option) { return false; }
    default void interactNpc(Player p, NPC n, int option) { }
    default boolean acceptsItemOnNpc(Player p, NPC n, int itemId) { return false; }
    default void useItemOnNpc(Player p, NPC n, int slot, int itemId) { }
    /** Hot path: O(1), no side effects, no allocation. */
    default boolean visible(Player viewer, NPC n) { return true; }
    default String examineNpc(Player p, NPC n) { return null; }
    /** Attack, provoke, abilities, familiars, aggression. */
    default String attackRefusal(Player p, NPC n) { return null; }
    /** Any native death of an indexed NPC, after rewards. */
    default void onNpcDeath(Player credited, NPC n) { }
    /** ORDINARY indexed NPCs only (GWD followers); -1 = engine rule. */
    default int aggressionRadius(NPC n) { return -1; }
    /** null = engine rule; FALSE = never tolerant. */
    default Boolean tolerant(Player p, NPC n) { return null; }
    /** GWD god-item protection. */
    default boolean aggressionSuppressed(Player p, NPC n) { return false; }
    // ---- objects (indexed by objectIds, the MAP/base id)
    /** Claim ONLY the options you own (FOUNDATION 2.9). */
    default boolean acceptsObject(Player p, WorldObject o, int option) { return false; }
    default void useObject(Player p, WorldObject o, int option) { }
    default WorldTile approach(Player p, WorldObject o, int option) { return null; }
    default boolean matches(WorldObject o, int clickedId, Player p) { return false; }
    default String examineObject(Player p, WorldObject o) { return null; }
    default boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return false; }
    default void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { }
    // ---- items and interfaces
    default boolean handlesItem(Player p, int id, String option) { return false; }
    default void useInventory(Player p, int slot, int id, String option) { }
    default boolean handlesPair(Player p, int a, int b) { return false; }
    default boolean combine(Player p, int slotA, int idA, int slotB, int idB) { return false; }
    /** Check YOUR interface is open. */
    default boolean handleButton(Player p, Native950Actions.InterfaceAction action) { return false; }
    /** Only while YOUR prompt is pending. */
    default boolean text(Player p, Native950Actions.StringDialogueAction action) { return false; }
    // ---- player lifecycle (called only on modules that override them)
    default void afterMovement(Player p, int fromX, int fromY, int fromPlane) { }
    default void onLogin(Player p) { }
    /** H40: null = allow; text = refuse/defer (record the request, no other side effect). */
    default String logoutRequest(Player p) { return null; }
    /** Before Native950Instances.onLogout and the final checkpoint; idempotent. */
    default void onLogout(Player p) { }
    /** After the native death policy; never move the player here. */
    default void onPlayerDeath(Player p) { }
    default void playerTick(Player p) { }
    // ---- death policy (owner first, then table order, then Native950BossDeath defaults; FOUNDATION 2.16)
    /** Wiki "Instance" table "Grave location". */
    default WorldTile graveTile(Player p) { return null; }
    /** null = the hub; inside the battle's own instance only with a non-null safeDeath. */
    default WorldTile respawnTile(Player p) { return null; }
    /** Non-null = safe; the message the ledger shows. */
    default String safeDeath(Player p) { return null; }
    /** destination may be null. */
    default String teleportRefusal(Player p, WorldTile destination) { return null; }
    // ---- world
    default java.util.List<Native950BossStanding.Row> standing() { return java.util.Collections.emptyList(); }
    /** An ADOPT row of this module was placed by its generic populator. */
    default void adopt(NPC standing) { }
    default int populateRegion(int region) { return 0; }
    default boolean isAuthoredRow(int npcId, int x, int y, int plane) { return false; }
    default void worldTick() { }
    /** H39: every NPC is about to vanish; drop cached battles/NPC refs. */
    default void worldCleared() { }
    // ---- other systems
    /** Boss-portals pre-step. */
    default WorldTile portalDestination() { return null; }
    /**
     * BOSSAUTH citadel: the music track (cache track id, music-ui-950.tsv) this module plays for a player inside its boss
     * instance, or -1 for the copied region's own track (the default). Asked by {@link #bossMusic} for the session's region
     * music each tick; a fight whose region it shares with another fight (Rasial's Citadel: Hermod / Rasial) names its own.
     */
    default int musicTrack(Player p) { return -1; }

    /**
     * BOSSAUTH citadel: the boss music override for {@code p} - the {@link #musicTrack} of the module owning the player's boss
     * instance, as a playable catalogue track - or null (no instance, no override, or a track not in the paired cache).
     */
    static Native950RegionMusicCatalog.Track bossMusic(Player p) {
        Native950BossInstances.Session s = p == null ? null : Native950BossInstances.of(p);
        Native950BossModule m = s == null ? null : Native950BossRegistry.module(s.key());
        int id = -1;
        try { id = m == null ? -1 : m.musicTrack(p); } catch (RuntimeException failure) { return null; }
        Native950MusicUi.Row row = id < 0 ? null : Native950MusicUi.row(id);
        return row == null || !Native950MusicUi.available(row) ? null : new Native950RegionMusicCatalog.Track(row.name, row.id, row.archive);
    }
    // ---- tooling
    default WorldTile devTile() { return null; }
    default String describe(Player p) { return ""; }
    /**
     * BOSSAUTH zamorak: the kill-count chat line for a recorded kill ({@code count} = the mode's new count). null keeps the
     * generic "Your X kill count is: N." (APPROXIMATED, DECISIONS addendum 3); "" sends nothing (the module prints its own);
     * otherwise the module's transcript line is sent instead.
     */
    default String killCountMessage(Player p, int count, boolean hardMode) { return null; }
}
