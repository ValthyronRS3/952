package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round 6 stream vitals: the acceptance for live defects D1, D2, D6 and D7, the wiki kept-on-death rule,
 * the office Death's "Reclaim items" and the native Wilderness bounds - all through a real
 * {@link Native950Session}, real encrypted 950 inputs where a player acts, the real legacy world task
 * queue, and real native-melee and poison deaths.
 *
 * <p><b>Baseline rule (R6-BRIEF).</b> This program deliberately uses only APIs that already existed at
 * 029136b, so the same source compiles against the baseline classes and FAILS there; every scenario
 * runs even after an earlier one failed, and each prints its own PASS or FAIL line. The report quotes
 * both runs.
 *
 * <p>Scenarios (the survey's proof, section 6 stream 1):
 * <ol>
 * <li>A character at 100 of 1,000 LP (the live save: Constitution 10, hp 10) with Accept Aid OFF
 *     regenerates exactly one engine unit (10 LP) per 100 ticks out of combat - wiki 0.1% of maximum per
 *     6 s - and the client is sent varp 13537 = 110; turning Accept Aid ON changes nothing.</li>
 * <li>Natural regeneration stops in combat and for 10.2 s after it (wiki "Combat"), then resumes.</li>
 * <li>Killed by a Lumbridge Man carrying only a bronze pickaxe and a tinderbox, with Death still holding
 *     a stack from an earlier death and Constitution drained to 1: the character respawns at 3221,3219
 *     with 1,000 LP and Constitution 10, keeps both items, no office is built, and the chat says "Oh dear,
 *     you are dead!".</li>
 * <li>Three reclaimable stacks plus the pickaxe and tinderbox: nothing is escrowed (the wiki's
 *     always-kept items are not among the three).</li>
 * <li>Four rune stacks: one is escrowed, Death's office opens, Death there is NPC 8867, and the
 *     encrypted option 4 "Reclaim items" opens the reclaim list; paying returns the stack.</li>
 * <li>A poison death outside Varrock's east gate (3270,3428): not the Wilderness, so a gravestone
 *     stands where the character fell; the legacy death path also respawns at full LP.</li>
 * </ol>
 */
public final class Native950VitalsAcceptance {
    private static final int MAN = 7873, PICKAXE = 1265, TINDERBOX = 590, COINS = 995;
    private static final int[] RUNE = {1127, 1079, 1163, 1185};
    private static final WorldTile MAN_HOME = new WorldTile(3220, 3248, 0);
    private static final WorldTile HUB = new WorldTile(3221, 3219, 0), VARROCK_EAST = new WorldTile(3270, 3428, 0);
    private static final int NPC_OPTION_4 = 107, OPTIONS = 1188, MESSAGE = 1186;
    private static int passes, failures;

    private Native950VitalsAcceptance() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950VitalsAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Gravestones.verifyCacheBindings();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> {
            if (!World.getPlayers().isEmpty() || !World.getNPCs().isEmpty()) throw new IllegalStateException("Fresh isolated JVM required");
            Native950Bindings table = Native950Bindings.tryLoad();
            if (table == null) throw new IllegalStateException("Actual 950 UI bindings failed to load");
            Native950DeathsOffice.verifyCacheBindings();
            try (Native950InstanceAcceptance.Fixture f = new Native950InstanceAcceptance.Fixture(table)) {
                Native950DeathLedger.binding(f.player, true);
                Native950DeathLedger.acknowledge(f.player); // the live character had met Death already
                f.player.setCreationDate(com.rs.utils.Utils.currentTimeMillis() - 100L * 60 * 60 * 1000);
                World.queueRestoreHitPointsTask(); // the production legacy task, exactly as the live world runs it
                scenario("1 regeneration at 1,000 LP", () -> regeneration(f));
                scenario("2 combat stance", () -> combatStance(f));
                scenario("3 Man death with only always-kept items", () -> manDeathKeepsAlwaysItems(f));
                scenario("4 always-kept items are not among the three", () -> alwaysKeptAreNotCounted(f));
                scenario("5 office Death 8867 and Reclaim items", () -> officeReclaim(f));
                scenario("6 Varrock east is not the Wilderness", () -> varrockEastIsNotTheWilderness(f));
                Native950Instances.releaseAll();
                f.assertHealthy();
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        if (CoresManager.getNative950Scheduler().failed() != 0) { failures++; System.out.println("FAIL: scheduler recorded a failure"); }
        System.out.println((failures == 0 ? "PASS" : "FAIL") + ": Native950VitalsAcceptance " + passes + " checks passed, "
                + failures + " failed.");
        System.out.println("LIMIT: server state and emitted frames only - what the client draws is in"
                + " reports/r6-vitals-2026-09-22.md (LIVE TEST STEPS).");
        System.exit(failures == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ 1. D1

    private static void regeneration(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        stand(f, new WorldTile(3222, 3218, 0));
        constitution(p, 10);
        check(!p.isAcceptingAid(), "Accept Aid starts OFF, as in the live save (acceptAid=0)");
        p.setHitpoints(10);
        p.refreshHitPoints();
        int start = f.output.size();
        for (int i = 0; i < 100; i++) f.tick(null);
        check(p.getHitpoints() == 11, "D1: 100 ticks out of combat at 100/1,000 LP healed exactly 10 LP (wiki 0.1% of"
                + " maximum per 6 s); hp is " + p.getHitpoints() * 10 + " LP");
        check(varp13537(f, start, 110), "the client was sent the life-points varp 13537 = 110");
        p.switchAcceptAid();
        check(p.isAcceptingAid(), "the Lunar Accept Aid toggle still works");
        for (int i = 0; i < 100; i++) f.tick(null);
        check(p.getHitpoints() == 12, "with Accept Aid ON the rate is unchanged (no second heal from the legacy task);"
                + " hp is " + p.getHitpoints() * 10 + " LP");
        p.switchAcceptAid();
        p.setHitpoints(p.getMaxHitpoints());
    }

    // ------------------------------------------------------------------ 2. combat stance

    private static void combatStance(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        Encounter e = new Encounter(f, p);
        try {
            constitution(p, 99); // 9 LP per cycle: a skipped heal is visible within 20 ticks
            p.setHitpoints(500);
            check(e.combat.attack(p, e.man) == null, "the character attacks a Lumbridge Man through native melee");
            int before = p.getHitpoints();
            for (int i = 0; i < 40; i++) e.tick();
            check(p.getHitpoints() == before, "no natural regeneration during 40 ticks of combat (hp " + p.getHitpoints() + ")");
            e.combat.stop(p);
            int stopped = p.getHitpoints();
            for (int i = 0; i < 16; i++) e.tick();
            check(p.getHitpoints() == stopped, "none within 10.2 s of the last combat action (wiki \"Combat\")");
            for (int i = 0; i < 40; i++) e.tick();
            check(p.getHitpoints() > stopped, "regeneration resumes once combat has ended (hp " + stopped + " -> " + p.getHitpoints() + ")");
        } finally { e.close(); constitution(p, 10); p.setHitpoints(p.getMaxHitpoints()); }
    }

    // ------------------------------------------------------------------ 3. D2 + D6 + D7 + kept on death

    private static void manDeathKeepsAlwaysItems(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.singletonList(new Native950DeathLedger.Row(203, 1, 1))); // the live save's earlier stack
        p.getInventory().addItem(new Item(PICKAXE, 1));
        p.getInventory().addItem(new Item(TINDERBOX, 1));
        constitution(p, 10);
        p.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, 1); // drained, as the live respawns at 10 suggest
        int start = f.output.size();
        WorldTile stoodUp = dieToAMan(f);
        check(same(stoodUp, HUB), "D7: respawned at the wiki Lumbridge point 3221,3219 (stood up at " + tile(stoodUp) + ")");
        check(p.getSkills().getLevel(Skills.HITPOINTS) == 10, "D2: Constitution restored to its experience level 10 (is "
                + p.getSkills().getLevel(Skills.HITPOINTS) + ")");
        check(p.getHitpoints() == 100 && p.getMaxHitpoints() == 100, "D2: respawned with full life points, 1,000 LP (hp "
                + p.getHitpoints() * 10 + " of " + p.getMaxHitpoints() * 10 + ")");
        check(p.getInventory().containsItem(PICKAXE, 1) && p.getInventory().containsItem(TINDERBOX, 1),
                "the bronze pickaxe and the tinderbox were both kept");
        check(Native950DeathLedger.rows(p).size() == 1, "nothing new was escrowed (Death holds "
                + Native950DeathLedger.rows(p).size() + " rows)");
        for (int i = 0; i < 3; i++) f.tick(Native950Instances.of(p));
        check(Native950Instances.of(p) == null && Native950DeathsOffice.officeOf(p) == null,
                "D6: no Death's office instance was built although Death still holds an earlier stack");
        check(!Native950Gravestones.active(p), "no gravestone for a death that risked nothing");
        check(message(f, start, "Oh dear, you are dead!"), "the chat says \"Oh dear, you are dead!\" (messages: " + messages(f, start) + ")");
        cleanup(f);
    }

    private static void alwaysKeptAreNotCounted(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        for (int i = 0; i < 3; i++) p.getInventory().addItem(new Item(RUNE[i], 1));
        p.getInventory().addItem(new Item(PICKAXE, 1));
        p.getInventory().addItem(new Item(TINDERBOX, 1));
        dieToAMan(f);
        check(Native950DeathLedger.rows(p).isEmpty(), "three reclaimable stacks + pickaxe + tinderbox: nothing escrowed"
                + " (Death holds " + Native950DeathLedger.rows(p).size() + ")");
        check(p.getInventory().items.getUsedSlots() == 5, "all five stacks are still carried ("
                + p.getInventory().items.getUsedSlots() + ")");
        for (int i = 0; i < 3; i++) f.tick(Native950Instances.of(p));
        check(Native950DeathsOffice.officeOf(p) == null, "and no office");
        cleanup(f);
    }

    // ------------------------------------------------------------------ 5. office + Reclaim items

    private static void officeReclaim(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        for (int id : RUNE) p.getInventory().addItem(new Item(id, 1));
        p.getInventory().addItem(new Item(COINS, 1000));
        dieToAMan(f);
        List<Native950DeathLedger.Row> held = Native950DeathLedger.rows(p);
        check(held.size() == 1, "four rune stacks: exactly one escrowed (Death holds " + held.size() + ")");
        Native950Instances.Instance office = null;
        for (int i = 0; i < 6 && office == null; i++) { f.tick(null); office = Native950DeathsOffice.officeOf(p); }
        check(office != null, "wealth was risked, so Death's office opened");
        if (office == null) { cleanup(f); return; }
        for (int i = 0; i < 10 && p.getRegionId() != office.regionId(); i++) f.tick(office);
        NPC death = null;
        for (NPC npc : office.npcs()) if (npc != null && "Death".equals(npc.getName())) death = npc;
        check(death != null && death.getId() == 8867, "the office Death is NPC 8867 (is " + (death == null ? "absent" : death.getId()) + ")");
        check(death != null && "Reclaim items".equals(death.getNative950MenuOption(4)), "his option 4 is \"Reclaim items\"");
        if (death == null || held.isEmpty()) { cleanup(f); return; }
        long failuresBefore = f.session.snapshot().interactions.handlerFailures;
        npcOption(f, death, NPC_OPTION_4);
        boolean open = false;
        for (int i = 0; i < 25 && !open; i++) { f.tick(office); open = p.getNative950Dialogues().interfaceId() == OPTIONS; }
        check(f.session.snapshot().interactions.handlerFailures == failuresBefore, "the encrypted option 4 did not fail in the router");
        check(open, "encrypted option 4 \"Reclaim items\" opened the reclaim list (dialogue "
                + p.getNative950Dialogues().interfaceId() + ")");
        if (!open) { cleanup(f); return; }
        Native950DeathLedger.Row row = held.get(0);
        int coins = p.getInventory().getNumberOf(COINS);
        f.response(OPTIONS, 8);   // the first held stack
        check(p.getNative950Dialogues().interfaceId() == OPTIONS, "choosing the stack asks to pay");
        f.response(OPTIONS, 8);   // "Pay and reclaim."
        check(Native950DeathLedger.rows(p).isEmpty() && p.getInventory().containsItem(row.id, 1)
                        && p.getInventory().getNumberOf(COINS) == coins - Native950DeathLedger.reclaimFee(p, row),
                "paying returned the stack for its fee (" + coins + " -> " + p.getInventory().getNumberOf(COINS) + " coins)");
        cleanup(f);
    }

    // ------------------------------------------------------------------ 6. Wilderness bounds + sendDeath

    private static void varrockEastIsNotTheWilderness(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        stand(f, VARROCK_EAST);
        for (int id : RUNE) p.getInventory().addItem(new Item(id, 1));
        constitution(p, 10);
        p.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, 1);
        p.getPoison().makePoisoned(p.getHitpoints() + 10);
        p.getPoison().processPoison();
        p.processReceivedHits();
        check(p.isDead(), "the poison hit reached zero life points through Player.sendDeath");
        for (int i = 0; i < 12 && p.isDead(); i++) f.tick(null);
        WorldTile stoodUp = new WorldTile(p);
        check(!Native950DeathLedger.rows(p).isEmpty(), "a rune stack was escrowed");
        NPC marker = Native950Gravestones.marker(p);
        check(Native950Gravestones.active(p) && marker != null && marker.getX() == VARROCK_EAST.getX() && marker.getY() == VARROCK_EAST.getY(),
                "#30: 3270,3428 (outside Varrock's east gate, south of the wall) is not the Wilderness - a gravestone stands there");
        check(same(stoodUp, HUB), "the legacy death path also respawns at 3221,3219 (stood up at " + tile(stoodUp) + ")");
        check(p.getSkills().getLevel(Skills.HITPOINTS) == 10 && p.getHitpoints() == 100,
                "D2 on the legacy death path: Constitution 10 and 1,000 LP (level " + p.getSkills().getLevel(Skills.HITPOINTS)
                        + ", hp " + p.getHitpoints() * 10 + ")");
        cleanup(f);
    }

    // ------------------------------------------------------------------ the Man

    private static final class Encounter {
        final Native950InstanceAcceptance.Fixture f; final Player p; final NPC man; final Native950MeleeCombat combat;
        boolean lethal;
        Encounter(Native950InstanceAcceptance.Fixture f, Player p) {
            this.f = f; this.p = p;
            man = NPC.createNative950(MAN, MAN_HOME, 1);
            World.addNative950Npc(man); World.updateEntityRegion(man);
            final Encounter self = this;
            combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                public boolean accurate(long attack, long defence) { return self.lethal; }
                // r6 integration: since combatmath a creature's hit is rolled in LIFE POINTS (0..the Man's wiki
                // 8 LP, Native950CombatUnits.npcMaxHitLifePoints) and then rounded to the 10-LP engine unit with
                // the round() sample below. The old pin "damage 1" meant one engine unit; it is now 1 LP, which
                // the default round() of 1.0 always floors to 0, so the Man never landed. A lethal encounter now
                // rolls the Man's own maximum and rounds it up (a sample of 0 rounds any remainder up): 8 LP ->
                // one engine unit, which is lethal at the fixture's 1 engine HP, through the real NPC roll,
                // damage() and playerDied() path. Plain methods (no @Override) so the source still compiles at
                // 029136b, whose Rolls has no round().
                public int damage(int maximum) { return self.lethal && maximum > 0 ? maximum : 0; }
                public double unit() { return 0; }
                public double round() { return self.lethal ? 0.0 : 1.0; }
            });
            combat.register(man);
            combat.attach(p);
            if (!combat.supports(man)) throw new IllegalStateException("Man " + MAN + " is not admitted for native combat");
            stand(f, Native950MeleeReach.contactTiles(MAN_HOME, man.getSize()).get(0));
        }
        void tick() { combat.beforeMovement(); combat.afterMovement(); f.tick(Native950Instances.of(p)); }
        void close() {
            combat.detach(p); combat.clear();
            World.removeNative950Npc(man);
        }
    }

    /** Killed by the Man through the real melee loop; returns the tile the character stood up on. */
    private static WorldTile dieToAMan(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        Encounter e = new Encounter(f, p);
        try {
            e.lethal = true;
            p.setHitpoints(1);
            if (e.combat.attack(p, e.man) != null) throw new IllegalStateException("Cannot begin native combat with the Man");
            for (int i = 0; i < 30 && !p.isDead(); i++) { e.tick(); if (!p.isDead()) p.setHitpoints(1); }
            if (!p.isDead()) throw new IllegalStateException("The Man did not kill the character");
            WorldTile stoodUp = null;
            for (int i = 0; i < 20 && stoodUp == null; i++) {
                e.tick();
                if (!p.isDead() && !p.isLocked()) stoodUp = new WorldTile(p);
            }
            if (stoodUp == null) throw new IllegalStateException("The character never recovered");
            // Death's office is opened by the melee loop one tick AFTER the respawn lands; keep it ticking.
            for (int i = 0; i < 4; i++) e.tick();
            return stoodUp;
        } finally { e.close(); }
    }

    // ------------------------------------------------------------------ helpers

    private static void npcOption(Native950InstanceAcceptance.Fixture f, NPC npc, int opcode) {
        ByteBuf bytes = Unpooled.buffer(4);
        bytes.writeByte((opcode + f.inputCipher.getAsInt()) & 255);
        bytes.writeByte(0);
        bytes.writeByte(npc.getIndex() >>> 8); bytes.writeByte(npc.getIndex() + 128);
        f.send(bytes);
    }

    private static void cleanup(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        if (p.getNative950Dialogues().interfaceId() != -1) p.getNative950Dialogues().close();
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(p);
        if (office != null) {
            Native950DeathsOffice.leaveIfInside(p);
            for (int i = 0; i < 30 && !office.released(); i++) f.tick(office);
        }
        Native950Gravestones.onLogout(p);
        for (int i = 0; i < 3; i++) f.tick(null);
    }

    private static void heldRows(Player p, List<Native950DeathLedger.Row> rows) {
        Native950FeatureState.put(p, Native950DeathLedger.TAG, Native950DeathLedger.encode(new Native950DeathLedger.State(true, rows)));
    }

    private static void clearCarried(Player p) {
        for (int slot = 0; slot < p.getInventory().items.getSize(); slot++) p.getInventory().items.set(slot, null);
        for (int slot = 0; slot < p.getEquipment().getItems().getSize(); slot++) p.getEquipment().getItems().set(slot, null);
        p.getInventory().refresh();
    }

    private static void constitution(Player p, int level) {
        p.getSkills().setXpWithoutRefresh(Skills.HITPOINTS, Skills.getXPForLevel(Skills.HITPOINTS, level));
        p.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, level);
    }

    private static void stand(Native950InstanceAcceptance.Fixture f, WorldTile tile) {
        Player p = f.player;
        p.setNextWorldTile(null);
        p.setLocation(new WorldTile(tile));
        World.updateEntityRegion(p);
        p.loadMapRegions();
        p.setClientHasLoadedMapRegion();
        p.resetMasks();
        WorldTasksManager.processTasks();
        f.tick(null);
    }

    private static boolean varp13537(Native950InstanceAcceptance.Fixture f, int from, int value) {
        byte[] small = {(byte) value, 0x34, 0x61};
        byte[] large = {0x61, 0x34, (byte) (value >>> 8), (byte) value, (byte) (value >>> 24), (byte) (value >>> 16)};
        for (int i = from; i < f.output.size(); i++) {
            Native950InstanceAcceptance.Frame frame = f.output.get(i);
            if ((frame.kind == ServerPacket.VARP_LARGE && Arrays.equals(frame.body, large))
                    || (value >= -128 && value <= 127 && frame.kind == ServerPacket.VARP_SMALL && Arrays.equals(frame.body, small))) return true;
        }
        return false;
    }

    private static boolean message(Native950InstanceAcceptance.Fixture f, int from, String part) {
        for (int i = from; i < f.output.size(); i++) {
            Native950InstanceAcceptance.Frame frame = f.output.get(i);
            if (frame.kind == ServerPacket.MESSAGE_GAME && new String(frame.body, StandardCharsets.ISO_8859_1).contains(part)) return true;
        }
        return false;
    }

    private static String messages(Native950InstanceAcceptance.Fixture f, int from) {
        List<String> out = new ArrayList<>();
        for (int i = from; i < f.output.size(); i++) {
            Native950InstanceAcceptance.Frame frame = f.output.get(i);
            if (frame.kind == ServerPacket.MESSAGE_GAME)
                out.add(new String(frame.body, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", " ").trim());
        }
        return out.toString();
    }

    private static boolean same(WorldTile a, WorldTile b) {
        return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane();
    }

    private static String tile(WorldTile t) { return t == null ? "nowhere" : t.getX() + "," + t.getY() + "," + t.getPlane(); }

    private interface Body { void run() throws Exception; }

    private static void scenario(String name, Body body) {
        System.out.println("--- scenario " + name);
        try { body.run(); }
        catch (Throwable failure) {
            failures++;
            System.out.println("FAIL: scenario " + name + " aborted: " + failure);
        }
    }

    private static void check(boolean condition, String what) {
        if (condition) { passes++; System.out.println("PASS: " + what); }
        else { failures++; System.out.println("FAIL: " + what); }
    }
}
