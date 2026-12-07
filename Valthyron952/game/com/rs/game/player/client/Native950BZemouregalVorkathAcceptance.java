package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Zemouregal & Vorkath acceptance (bosses10, module 151). Real encrypted client input through real sessions and real ticks,
 * boss RNG pinned. O' rule: this program references framework classes, ids and data only (the module is reached through
 * {@code Native950BossRegistry.module(KEY)} and its {@code describe}), so on master every mechanic scenario fails by name.
 */
public final class Native950BZemouregalVorkathAcceptance {
    static final String KEY = "zemouregal-vorkath";
    static final int STATUE = 128574, STATUE_CHILD = 128575, GATE = 128389, VORKATH = 30690, ZEMOUREGAL = 30692, SOFIA = 30648;
    static final int CASKET_STORY = 56070, CASKET_NORMAL = 56071, CASKET_HARD = 56072;
    static final WorldTile STATUE_TILE = new WorldTile(3310, 3563, 0), TOWN_HALL = new WorldTile(3309, 3564, 0);
    static int checks;
    static Player diagnosed;
    static Native950BossSeamAcceptance.Client diagClient;
    static final List<String> failed = new ArrayList<String>();

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("PASS scenario: " + name); }
        catch (Throwable t) {
            failed.add(name); System.out.println("FAIL scenario: " + name + " -> " + t); t.printStackTrace(System.out);
            if (diagnosed != null) System.out.println("  diag: " + describe(diagnosed) + " at " + new WorldTile(diagnosed) + " hp=" + diagnosed.getHitpoints() + " dead=" + diagnosed.isDead() + " hooks=" + Native950BossHooks.failures() + " said=" + (diagClient == null ? "" : diagClient.messages()));
        }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-zemouregal-vorkath-acceptance-"));
            world.execute(() -> { run(world, store); return null; }).get(1800, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BZemouregalVorkathAcceptance: failed scenarios " + failed); System.exit(1); }
            System.out.println("PASS Native950BZemouregalVorkathAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static final List<Player> healed = new ArrayList<Player>();
    static void safeAll(int n) { for (int i = 0; i < n; i++) { for (Player p : healed) p.setHitpoints(p.getMaxHitpoints()); tick(1); } }
    static void safe(Player p, int n) { for (int i = 0; i < n; i++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); } }
    static void reply(Native950BossSeamAcceptance.Client a, int component) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer(6); b.writeInt((1188 << 16) | component); b.writeByte(255); b.writeByte(127); a.send(101, b);
    }
    static String inventory(Player p) { StringBuilder b = new StringBuilder("["); for (Item i : p.getInventory().items.getItems()) if (i != null) b.append(i.getId()).append('x').append(i.getAmount()).append(' '); return b.append(']').toString(); }
    static Native950BossModule module() { return Native950BossRegistry.module(KEY); }
    static String describe(Player p) { Native950BossModule m = module(); return m == null ? "no module" : m.describe(p); }
    static String field(Player p, String name) {
        for (String part : describe(p).split(" ")) if (part.startsWith(name + "=")) return part.substring(name.length() + 1);
        return null;
    }
    static int intField(Player p, String name) { String v = field(p, name); return v == null ? Integer.MIN_VALUE : Integer.parseInt(v); }
    static List<String> events(Player p) { String v = field(p, "events"); List<String> out = new ArrayList<String>(); if (v != null && !v.isEmpty()) for (String e : v.split(",")) out.add(e); return out; }
    static NPC npc(Player p, int id) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || s.battle() == null) return null;
        for (NPC n : s.battle().npcs()) if (n.getId() == id && !n.hasFinished() && !n.isDead()) return n;
        return null;
    }
    static int count(Player p, int... ids) {
        Native950BossInstances.Session s = Native950BossInstances.of(p); int n = 0;
        if (s == null || s.battle() == null) return 0;
        for (NPC npc : s.battle().npcs()) if (!npc.hasFinished() && !npc.isDead()) for (int id : ids) if (npc.getId() == id) n++;
        return n;
    }
    static WorldTile mapped(Player p, int x, int y) { Native950BossInstances.Session s = Native950BossInstances.of(p); return s.instance().tileOf(new WorldTile(x, y, 0)); }
    static WorldObject gate(Player p) { WorldObject g = Native950BossSeamAcceptance.objectAt(128390, mapped(p, 1237, 2168)); return g != null ? g : Native950BossSeamAcceptance.objectAt(GATE, mapped(p, 1237, 2168)); }
    static void prepare(Player p) {
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861)); p.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
        p.getAppearence().generateAppearenceData(); p.getCombatDefinitions().setAutoRetaliate(false); p.setHitpoints(p.getMaxHitpoints());
    }
    /**
     * Opens the statue's Inspect option and picks a mode (1 story, 2 normal, 3 hard). BOSSAUTH citadel: Inspect opens the
     * instance window 1591 (struct 47892); story = its "Story mode" box (109), hard = its Hard mode box (4), then Start.
     */
    static void start(Native950BossSeamAcceptance.Client a, int modeOption) {
        a.move(TOWN_HALL);
        WorldObject statue = Native950BossSeamAcceptance.objectAt(STATUE, STATUE_TILE);
        check(statue != null, "commemorative statue multiloc 128574 is placed at 3310,3563");
        a.object(statue, 1, STATUE_CHILD); tick(3);
        Native950BossInstanceWindowAcceptance.awaitWindow(a);
        if (modeOption == 1) Native950BossInstanceWindowAcceptance.press(a, 109);
        else if (modeOption == 3) Native950BossInstanceWindowAcceptance.press(a, 4);
        Native950BossInstanceWindowAcceptance.startOpen(a); tick(3);
    }
    static void begin(Native950BossSeamAcceptance.Client a) {
        WorldObject g = gate(a.player);
        check(g != null, "the copied Fort Forinthry Gate is in the instance");
        a.object(g, 1, GATE); safe(a.player, 4);
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "zemvorka", 1, new int[]{11, 13, 17, 19}, TOWN_HALL, content, store, bank);
        Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(world, "zemvorkb", 2, new int[]{23, 29, 31, 37}, TOWN_HALL, content, store, bank);
        try {
            prepare(a.player); prepare(b.player); diagnosed = a.player; diagClient = a; healed.add(a.player); healed.add(b.player);
            scenario("module, data and cache bindings", () -> {
                Native950BossModule m = module();
                check(m != null, "module " + KEY + " is registered " + Native950BossRegistry.failures());
                m.verifyCacheBindings();
                check(Native950BossKey.of(KEY) != null && Native950BossKey.of(KEY).beastsStruct == 49090, "identity: Beasts struct 49090, kill id 30692");
                check(Native950BossProfiles.row(KEY, VORKATH).lifePoints == 750000 && Native950BossProfiles.row(KEY, ZEMOUREGAL).lifePoints == 250000, "wiki normal-mode life points per player");
                Native950BossAttacks attacks = Native950BossAttacks.load(KEY);
                check(attacks.attack("Auto attack").maxLifePoints() == 1224 && attacks.attack("Dragon breath (hard)").maxLifePoints() == 11000, "Vorkath infobox maxima 1,224 / 11,000");
                check(attacks.constant("powerStart") == 75 && attacks.constant("powerCap") == 175 && attacks.constant("ballistaDamage") == 10000, "power meter 75-175 % and ballista 10,000");
            });
            scenario("statue: varbit, Inspect -> hard mode instance, fort arrival", () -> {
                check(Native950BossLairState.value(a.player, 58376) == 1, "login publishes the statue varbit 58376 = 1");
                start(a, 3);
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                check(s != null && KEY.equals(s.key()), "encrypted Inspect -> Hard mode creates the instance " + a.messages());
                check("STAGING".equals(field(a.player, "stage")) && "HARD".equals(field(a.player, "mode")), "pre-staging in the fort: " + describe(a.player));
                check(a.player.matches(mapped(a.player, 1238, 2165)), "arrival inside the fort south of the gate");
                check(npc(a.player, SOFIA) != null, "Guard captain Sofia stands at the gate");
            });
            scenario("hard mode: the gate skips the siege; both bosses at doubled health", () -> {
                begin(a);
                check("BOSS".equals(field(a.player, "stage")) && intField(a.player, "phase") == 1 && intField(a.player, "power") == 75, "hard mode goes straight to the boss phase at 75 % power: " + describe(a.player));
                check("true".equals(field(a.player, "you.eligible")), "the player in the fort is eligible for a chest");
                check(gate(a.player) != null && gate(a.player).getId() == 128390, "the gate now shows its started form 128390 (Leave Fort / Exit Instance)");
                NPC v = npc(a.player, VORKATH), z = npc(a.player, ZEMOUREGAL);
                check(v != null && z != null, "Vorkath and Zemouregal spawned");
                check(Native950BossHud.shownStruct(a.player) == 49042, "Zemouregal's retail primary health HUD is visible");
                check(v.getMaxHitpoints() * 10 == 1500000 && z.getMaxHitpoints() * 10 == 500000, "hard mode solo: 1,500,000 / 500,000 LP (" + v.getMaxHitpoints() + "/" + z.getMaxHitpoints() + ")");
            });
            scenario("phase 1: Zemouregal immune, Vorkath empowers Zemouregal", () -> {
                NPC v = npc(a.player, VORKATH), z = npc(a.player, ZEMOUREGAL);
                a.move(mapped(a.player, 1213, 2186));
                int before = z.getHitpoints();
                world.nativeCombat().abilityHit(a.player, z, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
                check(z.getHitpoints() == before, "phase 1: full immunity");
                safe(a.player, 12);
                check(intField(a.player, "empowerment") > 0, "Vorkath's attacks stack Zemouregal's Empowerment: " + describe(a.player));
            });
            scenario("phase transitions: turn on Zemouregal, barrier 90 %, power steps", () -> {
                NPC v = npc(a.player, VORKATH), z = npc(a.player, ZEMOUREGAL);
                int zBefore = z.getHitpoints();
                v.setHitpoints(v.getMaxHitpoints() * 74 / 100);
                safe(a.player, 2);
                check(intField(a.player, "phase") == 2 && intField(a.player, "power") == 100, "75 %: phase 2 at 100 % power " + describe(a.player));
                safe(a.player, 2);   // v-vorkath: the turn's breath (35695) reaches Zemouregal on its exhale, const turnHitTicks
                check(zBefore - z.getHitpoints() == 1000, "Vorkath turned on Zemouregal for 10,000 (" + (zBefore - z.getHitpoints()) + " engine)");
                int zNow = z.getHitpoints();
                world.nativeCombat().abilityHit(a.player, z, 1000, false, Hit.HitLook.RANGE_DAMAGE, 1);
                check(zNow - z.getHitpoints() >= 90 && zNow - z.getHitpoints() <= 100, "phase 2 barrier: ~90 % reduction (" + (zNow - z.getHitpoints()) + ")");
                v.setHitpoints(v.getMaxHitpoints() * 49 / 100);
                safe(a.player, 2);
                check(intField(a.player, "phase") == 3 && intField(a.player, "power") == 125, "50 %: phase 3 at 125 % power " + describe(a.player));
            });
            scenario("phase 3 Ice Barrage: ballista shoots Vorkath down", () -> {
                NPC v = npc(a.player, VORKATH), sofia = npc(a.player, SOFIA);
                int hpBefore = -1;
                for (int i = 0; i < 40 && !"true".equals(field(a.player, "away")); i++) safe(a.player, 1);
                check("true".equals(field(a.player, "away")), "two autos then Vorkath flies off for the Ice Barrage " + describe(a.player));
                a.move(mapped(a.player, 1239, 2172));
                a.npc(sofia, 1); tick(2); reply(a, 8); tick(1);
                check(a.said("has prepared the ballista to fire upon Vorkath's return."), "the ballista is prepared (fallback route: Sofia)");
                hpBefore = v.getHitpoints();
                int lpPlayer = a.player.getHitpoints();
                for (int i = 0; i < 20 && "true".equals(field(a.player, "away")); i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); }
                check(intField(a.player, "shotDown") == 10000, "shot down: Vorkath takes 10,000 " + describe(a.player));
                check(a.player.getHitpoints() > a.player.getMaxHitpoints() - 1600, "no Ice Barrage lands after the ballista");
            });
            scenario("phase 4 and completion: Vorkath flees, Zemouregal falls, KC and hard casket", () -> {
                NPC v = npc(a.player, VORKATH), z = npc(a.player, ZEMOUREGAL);
                a.move(mapped(a.player, 1213, 2186));
                v.setHitpoints(1);
                int dealt = world.nativeCombat().abilityHit(a.player, v, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
                System.out.println("  vorkath lethal hit dealt=" + dealt + " hp=" + v.getHitpoints() + " " + describe(a.player));
                safe(a.player, 10);   // v-vorkath: he leaves after his take-off animation (35703, const fleeTicks)
                check(intField(a.player, "phase") == 4 && "true".equals(field(a.player, "vorkathGone")) && npc(a.player, VORKATH) == null, "Vorkath flies off at 0 LP in phase 3 " + describe(a.player));
                Native950BossBattle phaseFourBattle = Native950BossInstances.of(a.player).battle();
                Native950BZemouregalVorkathZemouregal zem = (Native950BZemouregalVorkathZemouregal) phaseFourBattle.fight(z).encounter();
                // Arena walls can block an otherwise free tile; choose a real projectile-LOS position.
                placement: for (int radius = 4; radius <= 7; radius++) for (int[] direction : new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,-1},{1,-1},{-1,1}}) {
                    WorldTile candidate = new WorldTile(z.getX() + direction[0] * radius, z.getY() + direction[1] * radius, z.getPlane());
                    if (!phaseFourBattle.arena().contains(candidate) || !Native950BossAreas.floorFree(candidate,1) || !z.clipedProjectile(candidate,false)) continue;
                    a.move(candidate); safe(a.player,1);
                    if (phaseFourBattle.fight(z).lineOfSight(a.player,8)) break placement;
                }
                check(phaseFourBattle.fight(z).lineOfSight(a.player, 8), "phase 4 regression player is in Zemouregal's attack range");
                zem.step = 4; zem.queued.clear(); zem.souls = 0; zem.pausedUntil = 0;
                phaseFourBattle.fight(z).setNextAttack(0);
                safe(a.player, 1);
                check(zem.step == 5, "phase 4 consumes the Bone Spikes slot instead of repeating it forever");
                for (int i = 0; i < 100 && zem.step < 10; i++) safe(a.player, 1);
                check(zem.step >= 10, "phase 4 advances through Blood Siphon and Death Skulls: step=" + zem.step);
                int hard = Native950BossKillCount.hardModeKills(a.player, KEY);
                z.setHitpoints(1);
                world.nativeCombat().abilityHit(a.player, z, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
                safe(a.player, 4);
                check("DONE".equals(field(a.player, "stage")), "Zemouregal's death ends the encounter " + describe(a.player));
                check(Native950BossKillCount.hardModeKills(a.player, KEY) == hard + 1, "hard mode KC +1");
                WorldObject statue = Native950BossSeamAcceptance.objectAt(STATUE, STATUE_TILE);
                b.move(TOWN_HALL); b.object(statue, 2, STATUE_CHILD); safeAll(2); b.text("zemvorka"); safeAll(4);
                check(Native950BossInstances.of(b.player) == null, "nobody can join once the bosses are defeated (8 Jan 2024 fix) " + b.messages());
                boolean casket = false; for (Item i : Native950BossRewardContainers.contents(a.player, KEY)) if (i.getId() == CASKET_HARD) casket = true;
                check(casket, "the hard casket waits in Sofia's custody");
                NPC sofia = npc(a.player, SOFIA);
                check(sofia != null, "Sofia is in the arena");
                System.out.println("  sofia at " + new WorldTile(sofia) + " player at " + new WorldTile(a.player));
                a.npc(sofia, 3); safe(a.player, 12);
                check(a.player.getInventory().containsItem(CASKET_HARD, 1), "Sofia's Claim loot hands over the casket " + a.messages());
                int slot = a.player.getInventory().getItems().lookupSlot(CASKET_HARD);
                int free = a.player.getInventory().getFreeSlots();
                a.itemOption(slot, 1); tick(2);
                check(!a.player.getInventory().containsItem(CASKET_HARD, 1), "Open consumes the casket");
                // pinned boss RNG (0.3): no unique in slot 1, then eight commons at roll 300/1000 = the hard table's bloodweed seed row (4-6)
                check(a.player.getInventory().getNumberOf(37952) >= 32 && a.player.getInventory().getNumberOf(37952) <= 48, "eight hard-mode rolls of bloodweed seeds (" + a.player.getInventory().getNumberOf(37952) + ") " + inventory(a.player));
            });
            scenario("normal mode: siege, places of power, western disruption starts the boss", () -> {
                WorldObject g = gate(a.player);
                a.move(mapped(a.player, 1238, 2165));
                a.object(g, 2, g.getId());
                for (int i = 0; i < 6; i++) { safe(a.player, 1); System.out.println("  exit tick " + i + " at " + new WorldTile(a.player) + " next=" + a.player.getNextWorldTile() + " session=" + (Native950BossInstances.of(a.player) != null) + " exit=" + Native950BossInstances.exitTile(a.player)); }
                check(Native950BossInstances.of(a.player) == null, "Exit Instance leaves the battle");
                start(a, 2);
                check("NORMAL".equals(field(a.player, "mode")), "Inspect -> Normal mode " + describe(a.player));
                begin(a);
                check("SIEGE".equals(field(a.player, "stage")) && count(a.player, 30664, 30665, 30666) == 3, "siege: three undead giants guard the places of power " + describe(a.player));
                safe(a.player, 3);
                int[] horde = {30649, 30650, 30651, 30652, 30653, 30656, 30657, 30658, 30659, 30660, 30661, 30662};
                check(count(a.player, horde) == 3, "the horde spawns from each active site (" + count(a.player, horde) + ") " + events(a.player));
                NPC marcher = null; for (int id : horde) if (marcher == null) marcher = npc(a.player, id);
                WorldTile startTile = new WorldTile(marcher);
                safe(a.player, 4);
                check(marcher.hasFinished() || !startTile.matches(marcher), "the horde marches on the fort walls");
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                WorldObject west = Native950BossSeamAcceptance.objectAt(128512, mapped(a.player, 1179, 2157));
                check(west != null, "the western place of power is placed");
                a.move(mapped(a.player, 1180, 2158)); tick(1);
                a.object(west, 1, 128512); safe(a.player, 3);
                check("SIEGE".equals(field(a.player, "stage")), "the giant still guards it");
                NPC giant = npc(a.player, 30666);
                giant.setHitpoints(1); world.nativeCombat().abilityHit(a.player, giant, 100, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(a.player, 4);
                a.object(west, 1, 128512); safe(a.player, 4);
                check("BOSS".equals(field(a.player, "stage")), "disrupting the western place of power starts the boss phase " + describe(a.player));
                check(count(a.player, 30649, 30650, 30651, 30652, 30653, 30656, 30657, 30658, 30659, 30660, 30661, 30662) == 0, "the siege horde is gone once the boss phase begins");
                NPC v = npc(a.player, VORKATH);
                check(v != null && v.getMaxHitpoints() * 10 == 750000, "normal solo Vorkath 750,000 LP");
            });
            scenario("normal mode rotation: autos, Zonal Ice Breath, Bone Spikes then Soul Strike, minions", () -> {
                a.move(mapped(a.player, 1213, 2186));
                for (int i = 0; i < 40 && !events(a.player).contains("soulstrike"); i++) safe(a.player, 1);
                List<String> ev = events(a.player);
                int breath = ev.indexOf("icebreath");
                int autos = 0; for (int i = 0; i < Math.max(0, breath); i++) if ("auto".equals(ev.get(i))) autos++;
                check(breath >= 4 && autos >= 4, "phase 1: four autos before the Zonal Ice Breath " + ev);
                check(ev.indexOf("bonespikes") > breath && ev.indexOf("soulstrike") > ev.indexOf("bonespikes"), "Bone Spikes with the breath, then Soul Strike " + ev);
                for (int i = 0; i < 80 && count(a.player, 30678, 30679, 30680, 30681, 30682, 30683, 30684, 30685, 30686, 30687, 30688, 30689) == 0; i++) safe(a.player, 1);
                check(count(a.player, 30678, 30679, 30680, 30681, 30682, 30683, 30684, 30685, 30686, 30687, 30688, 30689) == 1 && count(a.player, 30675, 30676, 30677) == 1,
                        "the northern place of power stands: one combat + one support minion " + events(a.player));
            });
            scenario("phase 2 pools hurt only a player who stops in them", () -> {
                NPC v = npc(a.player, VORKATH);
                v.setHitpoints(v.getMaxHitpoints() * 74 / 100); safe(a.player, 2);
                check(intField(a.player, "phase") == 2, "phase 2");
                for (int i = 0; i < 80 && !events(a.player).contains("pools"); i++) safe(a.player, 1);
                check(events(a.player).contains("pools") && intField(a.player, "pools") >= 1, "Vorkath spits pools after the ice breath " + events(a.player));
                for (int i = 0; i < 8 && !events(a.player).contains("poolhit"); i++) safe(a.player, 1);
                check(events(a.player).contains("poolhit"), "standing still in a pool deals poison damage " + events(a.player));
            });
            scenario("phase 3 without the ballista: the Ice Barrage lands", () -> {
                NPC v = npc(a.player, VORKATH);
                v.setHitpoints(v.getMaxHitpoints() * 49 / 100); safe(a.player, 2);
                check(intField(a.player, "phase") == 3 && intField(a.player, "power") == 125, "phase 3 at 125 %");
                for (int i = 0; i < 40 && !"true".equals(field(a.player, "away")); i++) safe(a.player, 1);
                check("true".equals(field(a.player, "away")), "Vorkath flies off");
                int landed = -1;
                for (int i = 0; i < 20 && landed < 0; i++) {
                    a.player.setHitpoints(5000); int before = a.player.getHitpoints(); tick(1);
                    if (events(a.player).contains("icebarrage")) landed = before - a.player.getHitpoints();
                }
                check(landed >= 1400, "the unanswered Ice Barrage lands (rolled 16,000-16,500 LP before the player's Defence reduction; " + landed * 10 + " LP taken)");
                a.player.setHitpoints(a.player.getMaxHitpoints());
            });
            scenario("unclaimed loot blocks a new battle until claimed at the statue", () -> {
                check(Native950BossRewardContainers.deposit(b.player, KEY, java.util.Collections.singletonList(new Item(CASKET_NORMAL, 1))), "setup: b has an unclaimed normal chest");
                b.move(TOWN_HALL);
                WorldObject statue = Native950BossSeamAcceptance.objectAt(STATUE, STATUE_TILE);
                b.object(statue, 1, STATUE_CHILD); safeAll(3);
                // BOSSAUTH citadel: the statue transcript's text (the previously pinned "You must claim your rewards..." was invented)
                check(Native950BossInstances.of(b.player) == null && b.said("Claim your loot before continuing."), "Inspect refused with unclaimed loot");
                b.object(statue, 4, STATUE_CHILD); safeAll(3);
                check(b.player.getInventory().containsItem(CASKET_NORMAL, 1) && Native950BossRewardContainers.contents(b.player, KEY).isEmpty(), "statue Claim loot hands over the chest");
            });
            scenario("group: a late joiner scales the bosses but is not eligible for a chest", () -> {
                NPC v = npc(a.player, VORKATH);
                int maxBefore = v.getMaxHitpoints();
                WorldObject statue = Native950BossSeamAcceptance.objectAt(STATUE, STATUE_TILE);
                b.object(statue, 2, STATUE_CHILD); safeAll(2);
                b.text("zemvorka"); safeAll(4);
                check(Native950BossInstances.of(b.player) == Native950BossInstances.of(a.player), "Join instance by name " + b.messages());
                check("false".equals(field(b.player, "you.eligible")), "joined after the gate: not eligible for a chest");
                WorldObject g = gate(b.player);
                check(g.getId() == 128390, "the started gate reads Leave Fort / Exit Instance");
                b.object(g, 1, g.getId()); safeAll(4);
                b.move(mapped(b.player, 1212, 2184)); safeAll(2); a.player.setHitpoints(a.player.getMaxHitpoints());
                check(v.getMaxHitpoints() == maxBefore * 2, "two players in the arena: Vorkath's health doubles (" + v.getMaxHitpoints() + ")");
            });
            scenario("story mode: all three places of power, story health", () -> {
                for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) {
                    WorldObject g = gate(c.player); c.move(mapped(c.player, 1238, 2165)); c.object(g, 2, g.getId()); safe(c.player, 4);
                }
                b.move(TOWN_HALL);
                start(b, 1);
                check("STORY".equals(field(b.player, "mode")), "Inspect -> Story mode");
                begin(b);
                check("SIEGE".equals(field(b.player, "stage")), "story siege");
                int[][] places = {{128510, 1237, 2210, 30664}, {128511, 1188, 2204, 30665}, {128512, 1179, 2157, 30666}};
                check(npc(b.player, 30666).getMaxHitpoints() == 6128, "story siege giant: 61,275 LP (" + npc(b.player, 30666).getMaxHitpoints() + ")");
                for (int index = 0; index < 3; index++) {
                    NPC giant = npc(b.player, places[index][3]);
                    giant.setHitpoints(1); world.nativeCombat().abilityHit(b.player, giant, 100, false, Hit.HitLook.RANGE_DAMAGE, 1); safe(b.player, 3);
                    WorldObject place = Native950BossSeamAcceptance.objectAt(places[index][0], mapped(b.player, places[index][1], places[index][2]));
                    check(place != null, "place of power " + index + " placed");
                    b.move(Native950BossSeamAcceptance.nearestFree(mapped(b.player, places[index][1] + 1, places[index][2]))); safe(b.player, 1);
                    b.object(place, 1, places[index][0]); safe(b.player, 5);
                    if (index < 2) check("SIEGE".equals(field(b.player, "stage")), "story: the siege continues until all three are disrupted (" + index + ")");
                }
                check("BOSS".equals(field(b.player, "stage")), "story: all three disrupted starts the boss phase " + describe(b.player));
                NPC v = npc(b.player, VORKATH), z = npc(b.player, ZEMOUREGAL);
                check(v.getMaxHitpoints() * 10 == 375000 && z.getMaxHitpoints() * 10 == 125000, "story solo health 375,000 / 125,000");
            });
        } finally {
            world.releaseForTest(a.session); a.released = true;
            world.releaseForTest(b.session); b.released = true;
        }
    }
}
