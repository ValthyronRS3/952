package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * Stream deathpath (#7 round 4): the ONE place a native 950 character's death is decided and
 * presented, whatever killed them.
 *
 * <h2>Why this class exists</h2>
 * Before round 4 a native character could reach zero life points down two paths that did not agree
 * with each other:
 *
 * <ul>
 * <li><b>{@code Native950MeleeCombat.playerDied}</b> - every creature in the live world.
 *     {@code Native950MeleeCombat.damage} writes {@code target.setHitpoints(...)} directly, so
 *     {@code Entity.removeHitpoints} and therefore {@code Player.sendDeath} are never reached. It
 *     committed the ledger and then teleported to Lumbridge. It never referenced
 *     {@link Native950DeathsOffice} at all.</li>
 * <li><b>{@code Entity.removeHitpoints} -&gt; {@code Player.sendDeath}</b> - poison, scripted
 *     damage, a legacy NPC combat script, anything routed through {@code applyHit}. It committed
 *     the same ledger and did open the office, but never moved the character off the tile they
 *     died on.</li>
 * </ul>
 *
 * Both now call {@link #commit} for the decision and {@link #respawned} for the aftermath, so
 * "what a death does" is written once and a new damage source inherits it by construction.
 *
 * <h2>What it does NOT change</h2>
 * Item custody. {@link Native950DeathLedger#onDeath} still owns safe-vs-unsafe, the keep count,
 * escrow, the overflow promotion and the gravestone, and this class calls it exactly once per
 * death and passes its message straight through. Nothing here reads or writes an escrow row.
 *
 * <h2>Where a character wakes up</h2>
 * Wiki "Death (mechanic)": "Once dead, the player will either be placed at Death's office if there
 * was wealth risked upon death or the nearest respawn hub if no wealth was risked", and "If the
 * player died with no wealth risked, they will spawn at the last hub they have visited. The only
 * basic respawn point every player unlocks automatically upon account creation is in Lumbridge."
 * This build has no hub-unlock model, so the respawn hub is always Lumbridge ({@link #RESPAWN}, the
 * wiki "Spawning" point 3221,3219 since round 6), used by both lethal paths. A controller that named
 * its own exit tile (an instance, the Queen Black Dragon) keeps it. Since round 6 the office is owed
 * only when THIS death escrowed a stack or the first-death tutorial is due ({@link #owesOffice}).
 *
 * <h2>Ordering, and why the office is one tick late</h2>
 * {@link Native950Instances#enter} records {@code new WorldTile(player)} as the way back, and a
 * pending {@code setNextWorldTile} has NOT been applied yet at that moment. Opening the office in
 * the same tick as the respawn teleport would therefore make the office's exit the tile the
 * character died on. {@link #respawned} is called the tick AFTER the respawn tile has landed, so
 * leaving Death returns the character to their respawn point.
 */
public final class Native950Death {

    /**
     * The Lumbridge respawn hub. r6 vitals (live defect D7): RS3 wiki "Spawning", Lumbridge row,
     * {@code {{Map|x=3221|y=3219|mtype=square|r=2.5}}} "This is the default spawn point" - in front of the
     * castle, not the old 3217,3258 beside the bank. Floor and melee footprint verified clear on the
     * 950 map by tools/vitals/VitalsCacheProbe and re-asserted by {@link Native950Vitals#verifyCacheBindings}.
     */
    public static final WorldTile RESPAWN = new WorldTile(3221, 3219, 0);

    /** One-shot decision recorded by {@link #commit} and consumed by {@link #respawned}. */
    private static final Object OFFICE_OWED = new Object();
    /** r6 deathrules: recorded by {@link #commit} when the character fell inside the Wilderness. */
    private static final Object WILDERNESS_DEATH = new Object();

    private Native950Death() { }

    /**
     * The policy point. Called exactly once per native death, at the lethal hit, BEFORE prayers are
     * closed and before anything moves the character - so Protect Item is read at the right moment
     * and the gravestone lands on the tile they actually fell on.
     *
     * @param declaredSafe the legacy {@code "safedeath"} attribute, which {@code Player.sendDeath}
     *                     consumes before its task runs and therefore has to carry in by hand
     * @return the item outcome to show the player, exactly as the ledger worded it
     */
    public static String commit(Player player, boolean declaredSafe) {
        Native950DeathLedger.Outcome result = Native950DeathLedger.deathOutcome(player, declaredSafe);
        String outcome = result.message;
        Native950RuneMetrics.death(player);
        boolean office = !declaredSafe && owesOffice(player, result.escrowed);
        if (player != null) {
            if (office) player.getTemporaryAttributtes().put(OFFICE_OWED, Boolean.TRUE);
            else player.getTemporaryAttributtes().remove(OFFICE_OWED);
            // r6 deathrules: the respawn hub follows the tile the character fell on (see hub()).
            if (Native950DeathRules.inWilderness(player)) player.getTemporaryAttributtes().put(WILDERNESS_DEATH, Boolean.TRUE);
            else player.getTemporaryAttributtes().remove(WILDERNESS_DEATH);
            // A player death left no trace in the server log on either path, which is why the live
            // capture looked like the native hook had not run. It always says so now.
            System.out.println("[Valthyron952] Player death player=" + player.getIndex() + " at " + player.getX()
                    + "," + player.getY() + "," + player.getPlane() + " held=" + heldRows(player)
                    + " escrowed=" + result.escrowed
                    + " grave=" + Native950Gravestones.active(player) + " office=" + office
                    + " outcome=" + outcome);
            // QUESTS100: the one place both native lethal paths reach, so quest encounters reset and a narrated
            // scene ends whatever killed the character (the melee path and applyHit -> Player.sendDeath alike).
            Native950QuestHooks.onPlayerDeath(player);
            Native950BossHooks.onPlayerDeath(player); // BOSSES C0 H27: every battle the player is in sees playerDied; their boss hits/DoTs/effects end
        }
        return outcome;
    }

    /**
     * Where this character recovers: the tile the controller named, or the Lumbridge hub, or
     * <b>null</b> when the content they are standing in owns its own death placement.
     *
     * <p>The null case is deliberately conservative. A Daemonheim chamber and a native instance both
     * decide where their own deaths land, and ejecting the character to Lumbridge would remove them
     * from the content rather than respawn them in it - a regression this round would otherwise have
     * introduced, because {@code Player.sendDeath} used to move a native character nowhere at all.
     *
     * @param controllerTile {@code Player.getDeathTile}'s answer, or null
     */
    public static WorldTile respawnTile(Player player, WorldTile controllerTile) {
        if (player!=null&&Native950HousingScene.isInside(player)) return Native950HousingScene.returnTile(player);
        if (controllerTile != null) return controllerTile;
        // r5/officeexit: Death's OFFICE is not content that owns its own death placement. It is a
        // conversation room, and a character who dies inside it (poison, a scripted hit - the native
        // melee path already teleports to the hub on its own) must be put back outside like any
        // other death, not left standing in a private square with a fresh escrow they cannot see.
        // Leaving the tile pending also lets Native950Instances.sweep free the square next tick.
        if (player != null && Native950DeathsOffice.officeOf(player) != null) return new WorldTile(RESPAWN);
        WorldTile boss = Native950BossHooks.respawnTile(player); if (boss != null) return boss; // BOSSES C0 H28: a boss module's respawn tile (before the instance/Daemonheim null)
        if (player != null && (Native950Dungeoneering.inAnyRoom(player) || Native950Instances.of(player) != null))
            return null;
        return hub(player);
    }

    /**
     * The respawn hub for this death. r6 deathrules: wiki "Spawning", Edgeville row - "This is the default
     * spawn point when dying in the Wilderness" - and wiki "Skull (status)": "If the player dies while skulled
     * ... they will respawn in Edgeville instead of Death's office". Every other death uses the Lumbridge hub
     * ({@link #RESPAWN}); this build has no hub-unlock model. When Death's office is owed (an opted-out
     * Wilderness death that escrowed something, wiki "Items Kept on Death": "Opting out of PvP will instead
     * send a player to Death's Office"), it opens from this hub and its exit returns here.
     */
    public static WorldTile hub(Player player) {
        boolean wilderness = player != null && Boolean.TRUE.equals(player.getTemporaryAttributtes().get(WILDERNESS_DEATH));
        WorldTile hub = new WorldTile(wilderness ? Native950DeathRules.EDGEVILLE : RESPAWN);
        // The melee respawn waits for the hub's collision (access.clear); a hub whose region no player has loaded
        // yet (Edgeville after a death deep in the Wilderness) would otherwise read as blocked for ever. Loading
        // a flat-cache region is synchronous and idempotent.
        try { if (com.rs.cache.Cache.isFlatReadOnly()) com.rs.game.World.getRegion(hub.getRegionId(), true); }
        catch (RuntimeException unavailable) { /* the caller's clear() check reports a blocked hub */ }
        return hub;
    }

    /** The hub's name for the recovery message. */
    public static String hubName(Player player) {
        return player != null && Boolean.TRUE.equals(player.getTemporaryAttributtes().get(WILDERNESS_DEATH)) ? "Edgeville" : "Lumbridge";
    }

    /**
     * The visible aftermath, run once the respawn tile has actually been applied. Opens Death's
     * office when this death earned one. Fails soft: {@link Native950DeathsOffice#onRespawn}
     * already leaves the character where they respawned if the room cannot be built, and the
     * escrow was committed long before this runs.
     */
    public static void respawned(Player player) {
        if (player == null || !player.isNative950()) return;
        boolean owed = Boolean.TRUE.equals(player.getTemporaryAttributtes().remove(OFFICE_OWED));
        if (!owed) return;
        Native950DeathsOffice.onRespawn(player);
    }

    /** True when {@link #respawned} would try to build the office for this character right now. */
    public static boolean officePending(Player player) {
        return player != null && Boolean.TRUE.equals(player.getTemporaryAttributtes().get(OFFICE_OWED));
    }

    /**
     * Whether THIS death sends the character to Death's office (r6 vitals, live defect D6).
     *
     * <p>RS3 wiki "Death (mechanic)", Respawning: "If a player risked any wealth when they died they
     * will respawn at Death's office"; "If the player died with no wealth risked, they will spawn at the
     * last hub they have visited". Wiki "Spawning" says what risked means: "If they die without carrying
     * anything that might be lost on death (generally, low level items and certain special items are
     * always saved ..., plus 3 most valuable items are by default safe for free), they instantly
     * respawn at the last 'hub' they visited ... If they are carrying items that must be paid for to
     * save, they are sent to Death's office". The items that must be paid for are exactly the stacks the
     * ledger escrowed at THIS death. Rows Death still holds from an EARLIER death are not wealth risked
     * now: before round 6 they sent the character through the office on every later death (7 of the 8
     * live deaths of 22 September), which is what this replaces. The other door is unchanged - wiki
     * "Death's office": "Players also appear here when they die for the first time".
     *
     * @param escrowedThisDeath the stacks {@link Native950DeathLedger#deathOutcome} escrowed at this death
     */
    static boolean owesOffice(Player player, int escrowedThisDeath) {
        if (player == null || !player.isNative950()) return false;
        if (escrowedThisDeath > 0) return true;
        return Native950DeathPolicy.owesFirstDeathWarning(player);
    }

    /** A death that escrowed nothing: the office is owed only for the first-death tutorial. */
    static boolean owesOffice(Player player) { return owesOffice(player, 0); }

    private static int heldRows(Player player) {
        try { return Native950DeathLedger.rows(player).size(); }
        catch (RuntimeException unreadable) { return -1; }
    }
}
