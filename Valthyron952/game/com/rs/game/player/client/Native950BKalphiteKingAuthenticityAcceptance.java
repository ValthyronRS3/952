package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH fronts: the Kalphite King checks that the wiki demands and the BOSSES port missed. One encrypted session enters the
 * King's chamber through the retail instance window; every check decodes the wire or watches real ticks.
 * <ul>
 *   <li>Music: "List of boss music" names "King of the Desert" (950 enum 1345 track 1140 -> enum 1351 archive 27872) - the
 *       chamber (region 11803, copied into the instance) streams that archive (MUSIC frame).</li>
 *   <li>Anti-safespot: Strategies 37165415 "If the Kalphite King is unable to attack his target for more than 10 seconds, he will
 *       immediately change his combat form and rapidly heal for 26,000 health until he attacks or is attacked" - one form change
 *       per episode, then heals every tick.</li>
 *   <li>Dig: the warning is the spike surfacing near the target; there is no chat line for it on the wiki.</li>
 * </ul>
 * Run with {@code -Dfronts.soft=true} to report every failing check (negative control) instead of stopping at the first.
 */
public final class Native950BKalphiteKingAuthenticityAcceptance {
    static int checks, failed;
    static final boolean SOFT = Boolean.getBoolean("fronts.soft");
    static final List<String> FAILURES = new ArrayList<String>();
    static void check(boolean ok, String why) {
        checks++;
        if (ok) { System.out.println("ok " + checks + " " + why); return; }
        failed++; FAILURES.add(why); System.out.println("FAILED " + checks + " " + why);
        if (!SOFT) throw new AssertionError(why);
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.9));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-kk-auth-"));
            world.execute(() -> { run(world, store); return null; }).get(900, TimeUnit.SECONDS);
            if (failed > 0) { System.out.println("FAIL Native950BKalphiteKingAuthenticityAcceptance: " + failed + " of " + checks + " checks failed: " + FAILURES); System.exit(1); }
            System.out.println("PASS Native950BKalphiteKingAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Native950BossSeamAcceptance.Client a, int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); } }
    /** Archive ids of every MUSIC frame the client received since {@code from}. */
    static List<Integer> music(Native950BossSeamAcceptance.Client a, int from) {
        a.drain();
        List<Integer> out = new ArrayList<Integer>();
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != ServerPacket.MUSIC || f.body.length < 4) continue;
            out.add(((f.body[0] & 255) << 24) | ((f.body[1] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255));
        }
        return out;
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        WorldTile outside = new WorldTile(2971, 1656, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "kkauth-a", 1, new int[]{11, 23, 37, 41}, outside, content, store, bank);
        try {
            Native950BossModule m = Native950BossRegistry.module("kalphite-king");
            check(m != null, "Kalphite King module loaded " + Native950BossRegistry.failures());
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861));
            a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
            a.player.getAppearence().generateAppearenceData();
            a.player.getCombatDefinitions().setAutoRetaliate(false);

            // ---- entry through the retail instance window (encrypted object click + Start)
            WorldObject door = Native950BossSeamAcceptance.objectAt(82014, new WorldTile(2971, 1657, 0));
            check(door != null, "chamber entrance 82014 at 2971,1657");
            int before = a.frames.size();
            a.object(door, 1, 82014);
            Native950BossInstanceWindowAcceptance.startOpen(a);
            safe(a, 12);
            Native950BossInstances.Session s = Native950BossInstances.of(a.player);
            check(s != null && "kalphite-king".equals(s.key()), "encrypted Enter creates the King's instance");
            NPC king = null;
            for (NPC n : s.battle().npcs()) if (n.getId() >= 16697 && n.getId() <= 16699) king = n;
            check(king != null, "the King spawned");
            Native950BKalphiteKingEncounter e = (Native950BKalphiteKingEncounter) s.battle().fight(king).encounter();
            Native950BossFight f = e.fight;
            e.next = Long.MAX_VALUE;

            // ---- music: "King of the Desert" (track 1140 -> archive 27872)
            List<Integer> streamed = music(a, before);
            check(streamed.contains(27872), "the chamber streams King of the Desert (MUSIC archive 27872); received " + streamed);
            check(Native950Session.musicRegionId(a.player) == 11803, "the instance plays its source region 11803");

            // ---- anti-safespot: unable to attack for more than 10 s -> ONE form change, then heals until he attacks or is hit
            WorldTile kingCorner = null, playerCorner = null;
            for (int x = 2960; x <= 2970 && kingCorner == null; x++)
                for (int y = 1746; y <= 1756 && kingCorner == null; y++)
                    if (Native950BossAreas.floorFree(s.instance().tileOf(new WorldTile(x, y, 0)), 5)) kingCorner = new WorldTile(x, y, 0);
            for (int x = 2990; x >= 2980 && playerCorner == null; x--)
                for (int y = 1774; y >= 1764 && playerCorner == null; y--)
                    if (Native950BossAreas.floorFree(s.instance().tileOf(new WorldTile(x, y, 0)), 1)) playerCorner = new WorldTile(x, y, 0);
            check(kingCorner != null && playerCorner != null, "found opposite chamber corners " + kingCorner + " / " + playerCorner);
            a.move(s.instance().tileOf(new WorldTile(2975, 1765, 0)));
            safe(a, 1);
            a.npc(king, 2);
            safe(a, 3);
            check(world.nativeCombat().engagedTarget(a.player) == king, "encrypted Attack engages the King");
            world.nativeCombat().stop(a.player);
            f.teleport(s.instance().tileOf(kingCorner));
            a.move(s.instance().tileOf(playerCorner));
            safe(a, 2);
            check(f.target() == a.player, "the King keeps the player as his target across the chamber (target " + f.target() + ")");
            check(f.distance(a.player) > 15, "the target is beyond every form's reach (distance " + f.distance(a.player) + ")");
            king.setHitpoints(king.getMaxHitpoints() / 2);
            int startForm = king.getId(), startHp = king.getHitpoints();
            e.heldUntil = 0; e.aura = 0; e.barricadeUntil = 0; e.thresholds = 3; f.setUntargetable(false); // marauder thresholds spent
            e.lastContact = f.now() - 18; e.next = f.now();
            List<Integer> forms = new ArrayList<Integer>();
            List<Integer> hps = new ArrayList<Integer>();
            for (int i = 0; i < 4; i++) { safe(a, 1); forms.add(king.getId()); hps.add(king.getHitpoints()); }
            int changes = 0, last = startForm;
            for (int id : forms) { if (id != last) changes++; last = id; }
            check(changes == 1 && forms.get(0) != startForm, "one immediate form change for the whole unreachable episode (forms " + startForm + " -> " + forms + ")");
            boolean healing = hps.get(0) > startHp;
            for (int i = 1; i < hps.size(); i++) healing &= hps.get(i) > hps.get(i - 1) || hps.get(i) == king.getMaxHitpoints();
            check(healing, "he keeps healing every tick of the episode (" + startHp + " -> " + hps + ")");
            // being attacked ends the episode; a new one after another 10 s changes form again (once)
            int formAfter = king.getId();
            Native950BossFight.Incoming hit = new Native950BossFight.Incoming(a.player, null, 10, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1, Native950BossFight.Kind.ABILITY, "test", false, -1);
            e.incoming(f, hit);
            e.lastContact = f.now() - 18; e.next = f.now();
            List<Integer> second = new ArrayList<Integer>();
            for (int i = 0; i < 3; i++) { safe(a, 1); second.add(king.getId()); }
            int changes2 = 0; last = formAfter;
            for (int id : second) { if (id != last) changes2++; last = id; }
            check(changes2 == 1, "after being attacked, the next 10 s episode changes form exactly once again (" + formAfter + " -> " + second + ")");
            e.next = Long.MAX_VALUE;

            // ---- Dig: no invented chat line for the warning
            f.teleport(s.instance().tileOf(new WorldTile(2973, 1758, 0)));
            a.move(s.instance().tileOf(new WorldTile(2975, 1765, 0)));
            safe(a, 2);
            a.clearSaid();
            e.heldUntil = 0;
            e.dig(a.player);
            safe(a, 14);
            check(!a.said("horn appears beneath you"), "Dig sends no chat warning (the wiki's warning is the spike itself): " + a.messages());

            // ---- Beetlejuice names what its defensive reset removes (wiki "Defensive ability reset", Kalphite King row)
            Native950DefensiveAcceptance.ready(a.player);
            Native950DefensiveAcceptance.cast(a, "freedom");
            check(Native950DefensiveAbilities.effectRemaining(a.player, 2) > 0, "encrypted Freedom is active");
            a.player.getTemporaryAttributtes().put(Native950LunarCombat.SHIELD, Boolean.TRUE);
            a.clearSaid();
            e.heldUntil = 0; e.beetlejuice(a.player); safe(a, 1);
            check(a.said("The Kalphite King has immobilised you while preparing a powerful attack. You're unable to move."), "Beetlejuice's own line");
            check(a.said("The king's attack has removed your Freedom effect!") && Native950DefensiveAbilities.effectRemaining(a.player, 2) == 0, "Beetlejuice: \"The king's attack has removed your Freedom effect!\" " + a.messages());
            check(a.said("The king's attack has removed your Disruption shield!") && !Native950LunarCombat.shieldActive(a.player), "Beetlejuice removes a Disruption Shield with its line");
            e.generation++; e.heldUntil = 0; e.next = Long.MAX_VALUE; Native950BossStatus.clearAll(a.player); safe(a, 2);
            // ---- the tertiaries the wiki lists: hard clue, elite roll (1 % master), Starved ancient effigy - every roll forced to succeed
            java.lang.reflect.Field rng = Native950BossBattle.class.getDeclaredField("random"); rng.setAccessible(true);
            rng.set(s.battle(), Native950BossRandom.scripted(0.0));
            e.next = Long.MAX_VALUE; e.heldUntil = 0; e.aura = 0; e.barricadeUntil = 0; e.immortalityUntil = 0; e.revived = true; f.setUntargetable(false);
            a.move(s.instance().tileOf(new WorldTile(2975, 1765, 0))); safe(a, 1);
            a.npc(king, 2); safe(a, 2);
            king.setHitpoints(1);
            world.nativeCombat().abilityHit(a.player, king, 100000, false, com.rs.game.Hit.HitLook.RANGE_DAMAGE, 1);
            safe(a, 8);
            check(king.isDead() || f.npc().isDead() || Native950BossKillCount.kills(a.player, "kalphite-king") > 0, "the King is killed");
            boolean hardClue = false, master = false, effigy = false;
            for (com.rs.game.item.floor.FloorItem fi : com.rs.game.World.getRegion(king.getRegionId(), true).getGroundItemsSafe()) {
                if (!a.player.getUsername().equals(fi.getOwner())) continue;
                hardClue |= fi.getId() == 42008; master |= fi.getId() == 42010; effigy |= fi.getId() == 18778;
            }
            check(hardClue, "Sealed clue scroll (hard) is on the King's tertiary table (10/1280)");
            check(master, "the elite clue roll can upgrade to a Sealed clue scroll (master) (1/128 x 1%)");
            check(effigy, "Starved ancient effigy (DropsLineEffigy level 2500: 1/180)");
            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("Kalphite King authenticity");
        } finally {
            world.releaseForTest(a.session); a.released = true;
        }
    }
}
