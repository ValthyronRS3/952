package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * BOSSES foundation (C0 skeleton; the kit stream fills and merges first after C0): the session-based boss acceptance kit
 * (FOUNDATION 2.23). Real {@code Native950Session}s on embedded channels with their own ISAAC pairs and temp save stores,
 * admitted with {@code Native950World.admitForTest}; manual production ticks ({@code manualTicksForTest} +
 * {@code tickForTest}) with the whole body run as world-thread commands; encrypted inputs only; pinned randomness for the
 * combat owner, boss scripts, drops and portents; a 600 ms virtual clock per tick; scenario-isolated verdicts (a failing
 * scenario never stops the next - obligation O'); independent stateful wire decoders ({@link Native950BossWire}); per-battle
 * refusal scoping. Fluent: every {@code K} method answers this kit.
 *
 * <p><b>C0 behaviour ("methods throw kit not landed").</b> Every constructor and method throws
 * {@code IllegalStateException("kit not landed")}, so a boss acceptance compiles against the final signatures today and
 * fails by name until the kit merges.
 */
final class Native950BossAcceptanceKit {
    /** The whole acceptance body, run on the world thread. */
    interface Body { void run(Native950BossAcceptanceKit k) throws Exception; }
    /** One isolated scenario. */
    interface Scenario { void run(Native950BossAcceptanceKit k) throws Exception; }
    /** A body expected to fail ({@link #expectFails}). */
    interface Failing { void run() throws Exception; }

    /** One tick's decoded wire output for a viewer (the kit fills the decoded content). */
    static final class TickLog {
        private TickLog() { }
        long tick() { throw notLanded(); }
    }

    private static IllegalStateException notLanded() { return new IllegalStateException("kit not landed"); }

    /** Spawns off, cache, parsers, verifyModules, manual ticks ON, the WHOLE body as world-thread commands, cleanup, verdict, System.exit. */
    static void main(String[] args, String title, Body body) { throw notLanded(); }

    /** A real Native950Session: embedded channel, ISAAC pair, temp save store, admitForTest. */
    Native950BossAcceptanceKit(String user, WorldTile start) { throw notLanded(); }
    Native950BossAcceptanceKit party(String user, WorldTile start) { throw notLanded(); }
    Player p() { throw notLanded(); }
    Native950Session session() { throw notLanded(); }
    // scenarios (O'): each runs isolated; the verdict lists every failed scenario by name
    Native950BossAcceptanceKit scenario(String name, Scenario s) { throw notLanded(); }
    // preconditions (server-side only)
    Native950BossAcceptanceKit levels(int... skillLevelPairs) { throw notLanded(); }
    Native950BossAcceptanceKit gear(int... wornIds) { throw notLanded(); }
    Native950BossAcceptanceKit give(int id, int n) { throw notLanded(); }
    Native950BossAcceptanceKit prayerPoints(int n) { throw notLanded(); }
    Native950BossAcceptanceKit adrenalineTenths(int n) { throw notLanded(); }
    Native950BossAcceptanceKit bar(int slot, String ability) { throw notLanded(); }
    Native950BossAcceptanceKit acknowledgeDeath() { throw notLanded(); }
    Native950BossAcceptanceKit liveRegions(int... regionIds) { throw notLanded(); }
    // encrypted inputs (drained by session.tickInput, never router-direct)
    Native950BossAcceptanceKit object(WorldObject o, String option) { throw notLanded(); }
    Native950BossAcceptanceKit npc(NPC n, String option) { throw notLanded(); }
    Native950BossAcceptanceKit attack(NPC n) { throw notLanded(); }
    Native950BossAcceptanceKit ability(int slot) { throw notLanded(); }
    Native950BossAcceptanceKit prayer(String name) { throw notLanded(); }
    Native950BossAcceptanceKit quickPrayers() { throw notLanded(); }
    Native950BossAcceptanceKit eat(int id) { throw notLanded(); }
    Native950BossAcceptanceKit drink(int id) { throw notLanded(); }
    Native950BossAcceptanceKit walkTo(int x, int y) { throw notLanded(); }
    Native950BossAcceptanceKit use(int item, NPC n) { throw notLanded(); }
    Native950BossAcceptanceKit use(int item, WorldObject o) { throw notLanded(); }
    Native950BossAcceptanceKit button(int iface, int comp, int slot, int op) { throw notLanded(); }
    Native950BossAcceptanceKit text(String input) { throw notLanded(); }
    Native950BossAcceptanceKit closeModal() { throw notLanded(); }
    Native950BossAcceptanceKit logoutButton() { throw notLanded(); }
    // ticks: tickForTest + 600 ms virtual clock per tick
    Native950BossAcceptanceKit tick(int n) { throw notLanded(); }
    Native950BossAcceptanceKit until(BooleanSupplier done, int cap, String what) { throw notLanded(); }
    Native950BossAcceptanceKit clock(long ms) { throw notLanded(); }
    // determinism
    Native950BossAcceptanceKit rolls(Native950MeleeCombat.Rolls pinned) { throw notLanded(); }
    Native950BossAcceptanceKit lethal() { throw notLanded(); }
    Native950BossAcceptanceKit harmless() { throw notLanded(); }
    Native950BossAcceptanceKit bossRandom(double... units) { throw notLanded(); }
    Native950BossAcceptanceKit dropRolls(double... units) { throw notLanded(); }
    // wire (independent decoders, Native950BossWire)
    TickLog last() { throw notLanded(); }
    List<TickLog> since(int mark) { throw notLanded(); }
    int mark() { throw notLanded(); }
    // expectations (each counts a check; a failure prints the decoded evidence)
    /** Server LP = max. */
    Native950BossAcceptanceKit expectRolledMax(String attack) { throw notLanded(); }
    /** Splat in {floor, ceil} of the max to the 10-LP unit. */
    Native950BossAcceptanceKit expectMaxHitOnWire(String attack) { throw notLanded(); }
    Native950BossAcceptanceKit expectMinHitOnWire(String attack) { throw notLanded(); }
    Native950BossAcceptanceKit expectMiss(String attack) { throw notLanded(); }
    Native950BossAcceptanceKit expectHitOnPlayer(int lp, String displayKind) { throw notLanded(); }
    Native950BossAcceptanceKit expectHitOnBoss(int lp) { throw notLanded(); }
    Native950BossAcceptanceKit expectBossLife(int lp) { throw notLanded(); }
    /** G+: none / matching protect / each wrong protect / matching deflect / +10 % item. */
    Native950BossAcceptanceKit expectPrayerMatrix(String attack) { throw notLanded(); }
    /** T: decoded telegraph -> decoded damage tick delta == attacks.tsv telegraphTicks. */
    Native950BossAcceptanceKit expectTelegraph(String attack) { throw notLanded(); }
    /** T: stepping off on the last allowed tick avoids it, one tick later does not. */
    Native950BossAcceptanceKit expectDodge(String attack) { throw notLanded(); }
    Native950BossAcceptanceKit expectAnimation(NPC n, int seq) { throw notLanded(); }
    Native950BossAcceptanceKit expectSpotanim(Entity e, int spot) { throw notLanded(); }
    Native950BossAcceptanceKit expectProjectile(Entity from, Entity to, int graphic) { throw notLanded(); }
    Native950BossAcceptanceKit expectMapAnim(WorldTile t, int graphic) { throw notLanded(); }
    Native950BossAcceptanceKit expectSay(NPC n, String text) { throw notLanded(); }
    Native950BossAcceptanceKit expectTransform(NPC n, int id) { throw notLanded(); }
    Native950BossAcceptanceKit expectAttackCycle(NPC n, int ticks) { throw notLanded(); }
    /** Refusal of walk/eat/teleport/swing for exactly N ticks. */
    Native950BossAcceptanceKit expectStatus(Player p, String status, int ticks) { throw notLanded(); }
    Native950BossAcceptanceKit expectMessage(String text) { throw notLanded(); }
    Native950BossAcceptanceKit expectVarbit(int id, int value) { throw notLanded(); }
    Native950BossAcceptanceKit expectVarp(int id, int value) { throw notLanded(); }
    Native950BossAcceptanceKit expectInterface(int id) { throw notLanded(); }
    Native950BossAcceptanceKit expectKill(String key, int killsDelta) { throw notLanded(); }
    Native950BossAcceptanceKit expectLoot(Set<Integer> wikiTable, int... always) { throw notLanded(); }
    Native950BossAcceptanceKit expectPlayerDeath(WorldTile respawn, WorldTile grave, boolean office) { throw notLanded(); }
    Native950BossAcceptanceKit relog() { throw notLanded(); }
    Native950BossAcceptanceKit expectFails(String what, Failing body) { throw notLanded(); }
    /** This battle's entities only. */
    Native950BossAcceptanceKit expectNoRefusals() { throw notLanded(); }
    Native950BossAcceptanceKit expectRefusals(String reason, int n) { throw notLanded(); }
    /** Native950BossHooks.failures() + encounter isolation counters. */
    Native950BossAcceptanceKit expectHookFailures(int n) { throw notLanded(); }
    /** No non-battle NPC engaged a kit player (liveRegions). */
    Native950BossAcceptanceKit expectNoForeignEngagement() { throw notLanded(); }
    /** World-thread time per tick. */
    Native950BossAcceptanceKit expectTickBudget(double meanMillis) { throw notLanded(); }
}
