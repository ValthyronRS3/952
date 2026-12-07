package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH araxxor: the Corporeal Beast against the current RS3 wiki (Corporeal Beast 37153250 incl. Drops, Corporeal
 * Beast/Strategies 37037765, Dark energy core 37141198, Gem drop table 36827234) and the 950 cache boss guide (Beasts 28645
 * p4831 -> enum 9791). Real session, real ticks, decoded frames; every battle's random is a pinned cycle. The Beast's tick draws
 * (core chance, attack pick[, melee swing]) in that order. Compiles against master (cc911e5) classes; -Dbossauth.soft=true
 * lists every check master fails (negative control).
 */
public final class Native950BCorporealBeastAuthenticityAcceptance {
    static int checks;
    static Native950BossSeamAcceptance.Client A;
    static final boolean SOFT = Boolean.getBoolean("bossauth.soft");
    static final List<String> FAILED = new ArrayList<>();
    static void check(boolean v, String why) { ++checks; if (!v) { if (!SOFT) throw new AssertionError(why); FAILED.add(checks + " " + why); System.out.println("FAILED " + checks + " " + why); return; } System.out.println("ok " + checks + " " + why); }
    static final Native950MeleeCombat.Rolls HARMLESS = new Native950MeleeCombat.Rolls() { public boolean accurate(long a, long d) { return true; } public int damage(int max) { return 0; } };
    static final Native950MeleeCombat.Rolls LETHAL = new Native950MeleeCombat.Rolls() { public boolean accurate(long a, long d) { return true; } public int damage(int max) { return 100000; } public double round() { return 0; } };

    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "true"); System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init(); NPCSpawnsDataParser.init();
            Native950World w = Native950World.getInstance(); w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-corp-authenticity-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("SOFT RUN: " + FAILED.size() + " of " + checks + " checks failed:"); for (String f : FAILED) System.out.println("  " + f); System.exit(1); }
            System.out.println("PASS Native950BCorporealBeastAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static List<Native950BossSeamAcceptance.Frame> step() { int from = A.frames.size(); Native950BossSeamAcceptance.tick(1); return new ArrayList<>(A.frames.subList(from, A.frames.size())); }
    static List<Native950BossSeamAcceptance.Frame> watch(int n) { List<Native950BossSeamAcceptance.Frame> out = new ArrayList<>(); for (int i = 0; i < n; i++) { A.player.setHitpoints(A.player.getMaxHitpoints()); A.player.getPrayer().setPrayerpoints(990); out.addAll(step()); } return out; }
    static boolean npcAnim(List<Native950BossSeamAcceptance.Frame> fs, int seq) { return Native950BAraxxorVisualsAcceptance.npcAnim(fs, seq); }
    static boolean npcSpot(List<Native950BossSeamAcceptance.Frame> fs, int id) { return Native950BAraxxorVisualsAcceptance.npcSpot(fs, id); }
    static int mapAnims(List<Native950BossSeamAcceptance.Frame> fs, int id) { return Native950BAraxxorVisualsAcceptance.mapAnims(fs, id); }
    static int proj(List<Native950BossSeamAcceptance.Frame> fs, int id) { return Native950BAraxxorVisualsAcceptance.proj(fs, id).size(); }
    static boolean music(List<Native950BossSeamAcceptance.Frame> fs, int archive) { for (Native950BossSeamAcceptance.Frame f : fs) if (f.kind == ServerPacket.MUSIC && f.body.length >= 4 && ((f.body[0] & 255) << 24 | (f.body[1] & 255) << 16 | (f.body[2] & 255) << 8 | (f.body[3] & 255)) == archive) return true; return false; }
    static NPC find(Native950World w, int id) { for (NPC n : w.nativeNpcs()) if (n.getId() == id && !n.isDead() && !n.hasFinished()) return n; return null; }
    static int count(Native950BossBattle b, int id) { int n = 0; for (NPC x : b.npcs()) if (x.getId() == id && !x.isDead()) n++; return n; }
    static void wear(Player p, int slot, int id) { p.getEquipment().getItems().set(slot, new Item(id)); p.getAppearence().generateAppearenceData(); }

    static Native950BossBattle open(Native950BossModule corp, double... cycle) {
        // one battle per arena, as in play (the public lair battle is re-populated; tile-anchored effects need an unambiguous arena)
        for (Native950BossBattle live : new ArrayList<Native950BossBattle>(Native950BossBattle.live())) if (live.owner() == corp && !live.closed()) live.close();
        Native950BossBattle b = Native950BossBattle.open(corp, corp.bossKey(), null, Native950BCorporealBeast.ARENA, Native950BossRandom.scripted(cycle));
        NPC n = b.spawn(8133, Native950BCorporealBeast.HOME, new Native950BCorporealBeastEncounter()); Native950BossFight early = b.fight(n); if (early != null) early.setNextAttack(100);
        b.roster().admit(A.player); watch(1); b.fight(n).setNextAttack(100); watch(1);
        check(early != null, "the Beast's fight exists at spawn, so no attack lands before the test engages");
        check(count(b, 8133) == 1, "a Corporeal Beast in a battle with random cycle " + java.util.Arrays.toString(cycle)); return b;
    }
    /** Places the player, wields {@code weapon} (11716 spear for melee reach, 861 shortbow to stay at range) and engages the Beast with an
     *  encrypted Attack; the player's rolls are harmless, so only the Beast acts. */
    static void engage(NPC beast, WorldTile at, int weapon) {
        wear(A.player, Equipment.SLOT_WEAPON, weapon); if (weapon == 861) wear(A.player, Equipment.SLOT_ARROWS, 882); A.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, weapon == 861 ? new Item(882, 1000) : null);
        beast.setFreezeDelay(600); beast.resetWalkSteps(); A.move(at); A.npc(beast, 2); watch(2); A.move(at); watch(1);
    }
    static NPC beast(Native950BossBattle b) { for (NPC n : b.npcs()) if (n.getId() == 8133) return n; return null; }
    /** A free arena tile next to the Beast's west edge (in melee reach), or {@code gap} squares west of it. */
    static WorldTile west(NPC beast, int gap) { return Native950BossSeamAcceptance.nearestFree(new WorldTile(beast.getX() - gap, beast.getY() + 2, beast.getPlane())); }
    static List<Integer> ground(NPC at) { List<Integer> out = new ArrayList<>(); for (FloorItem item : World.getRegion(at.getRegionId()).getGroundItemsSafe()) out.add(item.getId()); return out; }
    static int groundAmount(NPC at, int id) { int n = 0; for (FloorItem item : World.getRegion(at.getRegionId()).getGroundItemsSafe()) if (item.getId() == id) n += item.getAmount(); return n; }
    static void kill(Native950World w, Native950BossBattle b) {
        NPC n = beast(b); WorldTile at = west(n, 1); wear(A.player, Equipment.SLOT_WEAPON, 11716); A.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, null); A.move(at); watch(1);
        w.nativeCombat().rollsForTest(LETHAL); n.setHitpoints(1); A.npc(n, 2);
        for (int i = 0; i < 20 && !n.isDead(); i++) watch(1);
        w.nativeCombat().rollsForTest(HARMLESS); check(n.isDead(), "the Beast dies to the encrypted Attack");
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.5));
        Native950BossModule corp = Native950BossRegistry.module("corporeal-beast"); check(corp != null, "Corporeal Beast module registered");
        corp.verifyCacheBindings(); check(true, "profiles, presentation (SEQ 10053, SPOT 1737) and spear pins verified against the cache");
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); w.addAuthoredNpc(banker, null, 0);
        A = new Native950BossSeamAcceptance.Client(w, "corpauth", 1, new int[]{29, 3, 17, 5}, Native950BCorporealBeast.OUTSIDE, content, store, banker);
        try {
            for (int s : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.PRAYER, Skills.SUMMONING}) Native950KingBlackDragonAcceptance.level(A.player, s, 99);
            Native950KingBlackDragonAcceptance.level(A.player, Skills.DEFENCE, 1); wear(A.player, Equipment.SLOT_WEAPON, 11716); A.player.getCombatDefinitions().setAutoRetaliate(false);
            w.nativeCombat().rollsForTest(HARMLESS); watch(3);
            check(music(A.frames, 26963), "music: Bane of Summer (track 617, MUSIC archive 26963) in the lair (Corporeal Beast's Lair)");
            NPC publicBeast = find(w, 8133); if (publicBeast != null && Native950BossBattle.of(publicBeast) != null) Native950BossBattle.of(publicBeast).close(); watch(2);
            // melee: the boss guide's 10058 (draws: core 0.99 -> none, pick 0.1 -> melee, swing 0.9 -> 10058)
            Native950BossBattle b = open(corp, .99, .1, .9); NPC n = beast(b); engage(n, west(n, 1), 11716); b.fight(n).setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> melee = watch(2);
            check(npcAnim(melee, 10058), "melee attack plays 10058 - boss guide struct 30618 'Melee attack' p4835 = 10058 (the profile's 10057 is the other swing)");
            b.close(); watch(2);
            // magic: every magic attack uses 10410 (draws: core 0.99, pick 0.5 -> between(1,3) = 2, stat drain)
            b = open(corp, .99, .5); n = beast(b); engage(n, west(n, 5), 861); b.fight(n).setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> magic = watch(2);
            check(proj(magic, 1823) + proj(magic, 1824) + proj(magic, 1825) == 1, "a magic attack at range: one of the projectiles 1823/1824/1825");
            check(npcAnim(magic, 10410) && !npcAnim(magic, 10058), "magic attacks play 10410 - boss guide structs 30619/30620 p4835 = 10410 (10058 is a melee swing with its own sound 33074)");
            b.close(); watch(2);
            // devour: its own action with 10053 and spot 1737
            b = open(corp, .99, .5); n = beast(b); engage(n, west(n, 3), 861);
            Native950Familiars.Profile carrier = null; for (Native950Familiars.Profile p : Native950Familiars.profiles()) if (p.storage >= 5) { carrier = p; break; }
            check(carrier != null, "a verified beast of burden exists");
            A.player.getInventory().items.set(0, new Item(carrier.pouchId)); A.player.getSkills().restoreSummoning();
            String refusal = null; for (int i = 0; i < 6; i++) { refusal = Native950Familiars.summon(A.player, 0, carrier); if (refusal == null) break; refusal += " [locked=" + A.player.isLocked() + " tele=" + A.player.hasTeleported() + " next=" + A.player.getNextWorldTile() + " walk=" + A.player.hasWalkSteps() + " fm=" + A.player.isNative950ForceMovementActive() + " cil=" + A.player.closeInterfaceLocked + " active=" + Native950Familiars.activeNpc(A.player) + "]"; watch(1); }
            check(refusal == null && Native950Familiars.activeNpc(A.player) != null, "the familiar is summoned in the chamber: " + refusal + " pouch " + carrier.pouchId + " level " + A.player.getSkills().getLevel(Skills.SUMMONING) + " points " + A.player.getSkills().getLevel(Skills.SUMMONING));
            A.clearSaid(); List<Native950BossSeamAcceptance.Frame> devour = watch(1); b.fight(n).setNextAttack(0); devour.addAll(watch(4));
            check(Native950Familiars.activeNpc(A.player) == null, "the Beast devours the familiar");
            check(npcAnim(devour, 10053) && npcSpot(devour, 1737), "devour plays 10053 with spot 1737 - boss guide struct 30621 'Devour': 10053 + effect seq 10054 / model 41118 (= spot 1737)");
            b.close(); watch(2);
            // multi-hit orb that hits nobody: exactly five sub-orbs, each landing with spot 1806 (draws: core 0.99, pick 0.9 -> orb)
            b = open(corp, .9); n = beast(b); WorldTile aim = west(n, 6); engage(n, aim, 861); b.fight(n).setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> orb = new ArrayList<>(); for (int i = 0; i < 6 && proj(orb, 1824) == 0; i++) orb.addAll(watch(1)); b.fight(n).setNextAttack(100);
            check(proj(orb, 1824) == 1, "the orb flies at the target's tile (projectile 1824) [anim10410=" + npcAnim(orb, 10410) + " p1823=" + proj(orb, 1823) + " p1825=" + proj(orb, 1825) + " refusals=" + b.refusalReasons() + " beast " + new WorldTile(n) + " me " + new WorldTile(A.player) + " live=" + Native950BossBattle.live().size() + "]");
            A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(aim.getX(), aim.getY() + 6, aim.getPlane()))); String perTick = ""; for (int i = 0; i < 9; i++) { List<Native950BossSeamAcceptance.Frame> t = watch(1); perTick += " t" + i + ":p" + proj(t, 1824) + "/a" + mapAnims(t, 1806); orb.addAll(t); }
            int subOrbs = proj(orb, 1824) - 1, landings = mapAnims(orb, 1806);
            check(subOrbs == 5, "nobody hit: 'it will shatter into five smaller orbs which rebound' - five sub-orb projectiles (a constant draw aims them at one tile), saw " + subOrbs);
            check(landings == 5, "each sub-orb lands with spot 1806 on its tile (MAP_ANIM), saw " + landings + perTick);
            check(!npcSpot(orb, 1806), "1806 is not played on the Beast");
            b.close(); watch(2);
            // still five when rebound tiles fall off the floor: draws core .5 (none), pick .9 (orb), then the (x, y) offset pairs cycle
            // (.0, .5) = 3 west of the arena edge, (.9, .0) and (.5, .9) on the floor - five attempts alone would make three sub-orbs
            b = open(corp, .5, .9, .0); n = beast(b); WorldTile edge = Native950BossSeamAcceptance.nearestFree(new WorldTile(2976, 4385, 2));
            check(edge.getX() - 3 < 2974, "the aimed tile is within three squares of the arena's west edge (x 2974) " + edge);
            engage(n, edge, 861); b.fight(n).setNextAttack(0);
            List<Native950BossSeamAcceptance.Frame> edgeOrb = new ArrayList<>(); for (int i = 0; i < 6 && proj(edgeOrb, 1824) == 0; i++) edgeOrb.addAll(watch(1)); b.fight(n).setNextAttack(100);
            check(proj(edgeOrb, 1824) == 1, "the orb flies at the tile by the west edge");
            A.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(edge.getX() + 1, edge.getY() + 6, 2))); edgeOrb.addAll(watch(9));
            check(proj(edgeOrb, 1824) - 1 == 5 && mapAnims(edgeOrb, 1806) == 5, "an off-floor rebound is re-drawn: still exactly five sub-orbs and five landings, saw " + (proj(edgeOrb, 1824) - 1) + "/" + mapAnims(edgeOrb, 1806));
            b.close(); watch(2);
            // core chance rises as the Beast's life points drop (struct 30623): sample 0.07 vs (1+1)/40 = 0.05 at full LP, 0.095 at 10%
            b = open(corp, .07); n = beast(b); engage(n, west(n, 5), 861); b.fight(n).setNextAttack(0); watch(9);
            check(count(b, 8127) == 0, "full life points: no core at a 0.07 draw (chance (players+1)/40 = 0.05)");
            n.setHitpoints(1000); b.fight(n).setNextAttack(0); watch(9);
            check(count(b, 8127) == 1, "10% life points: the same draw summons a core - 'As the Corporeal Beast's life points drop, there is a greater chance he will spawn a dark core' (APPROXIMATED shape)");
            b.close(); watch(2);
            // drops: the main table's unassigned 10/512 is the gem drop table rolled ten times (every draw 0.99 -> Loop half of a key)
            b = open(corp, .99); n = beast(b); kill(w, b); watch(2);
            check(groundAmount(n, 987) == 10, "an empty main roll is the 10/512 gem drop table rolled 10 times (0.99 -> Loop half of a key 987 each time) " + ground(n));
            b.close(); watch(2);
            // drops: draw 0.001 -> main Spirit shield, the independent sigil table (Arcane), 13 gold charms, effigy, head
            b = open(corp, .001); n = beast(b); kill(w, b); watch(2);
            List<Integer> g = ground(n);
            check(g.contains(13734) && g.contains(13746), "one main roll (Spirit shield 13734) AND the independent 1/256 sigil roll (Arcane sigil 13746) on the same kill " + g);
            check(groundAmount(n, 12158) >= 13, "13 charms per drop (CharmDropTable quantity = 13; 0.001 -> gold) " + g);
            check(g.contains(18778), "Starved ancient effigy (level-785 rate 1/292) " + g);
            check(g.contains(63051), "Corporeal Beast's head (1/500) " + g);
            b.close(); watch(2);
            check(Native950BossHooks.failures().isEmpty(), "no isolated callbacks " + Native950BossHooks.failures());
            A.healthy("Corporeal Beast authenticity");
        } finally { w.releaseForTest(A.session); A.released = true; }
    }
}
