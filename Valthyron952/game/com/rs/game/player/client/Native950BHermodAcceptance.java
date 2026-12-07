package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * BOSSES10 hermod acceptance: real encrypted client input through real sessions and real ticks, boss randomness pinned.
 * Obligation O': reaches the module only through {@code Native950BossRegistry.module("hermod")} and the framework types
 * (ids, keys and data only), so on master every mechanic scenario fails by name (no module is registered).
 *
 * <p>Scenarios: registry + cache verification; Kharen's gondola both ways; Chamber doorway Enter -> instance; LP and style
 * immunities; the opening four basic attacks; Obliterate dodged (two tiles) and taken (damage + protection prayer closed);
 * the summon (two phantoms, Hermod immune, vulnerable again when both die); kill -> KC + own loot; respawn after the standard
 * spawn speed; a second player joins by name, both damage the next Hermod and both receive KC and their own drop, the next
 * Hermod is scaled to two players; Exit doorway confirmation; Rejoin last instance; the doorway shared with the real Rasial
 * module (int-um): Enter asks Hermod or Rasial, the Rasial choice starts Rasial's solo instance, Rejoin last instance
 * follows the encounter entered last, Join instance stays Hermod's.
 */
public final class Native950BHermodAcceptance {
    static final String KEY = "hermod", RASIAL_KEY = "rasial";
    static final int RASIAL = 30165;
    static final int HERMOD = 30163, PHANTOM = 30164, KHAREN = 30170, DOORWAY = 127142, EXIT = 127143, PROTECT_NECRO = Prayer.PROTECT_FROM_NECROMANCY;
    static final WorldTile UM = new WorldTile(1081, 1810, 1), KHAREN_UM = new WorldTile(1080, 1810, 1), GONDOLA = new WorldTile(864, 1733, 1),
        KHAREN_CITADEL = new WorldTile(861, 1732, 1), DOOR = new WorldTile(861, 1745, 1), OUTSIDE = new WorldTile(864, 1743, 1),
        BEFORE_DOOR = new WorldTile(864, 1744, 1);
    static int checks;
    static final List<String> failed = new ArrayList<String>();

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("ok   " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("FAIL " + name + ": " + t); t.printStackTrace(System.out); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-hermod-acceptance-"));
            world.execute(() -> { run(world, store); return null; }).get(1200, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BHermodAcceptance: " + failed.size() + " scenario(s) failed: " + failed); System.exit(1); }
            System.out.println("PASS Native950BHermodAcceptance: " + checks + " checks; gondola, doorway instance, immunities, rotation, Obliterate dodge/hit, phantoms, kill+KC+own loot, respawn, group join+scaling, exit, rejoin, shared doorway with Rasial.");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a, b;
    static Native950BossModule module;

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "hermoda", 1, new int[]{71, 73, 79, 83}, UM, content, store, bank);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            prepare(a.player);
            scenario("module registered and cache bindings verified", () -> {
                module = Native950BossRegistry.module(KEY);
                check(module != null, "hermod module registered " + Native950BossRegistry.failures());
                module.verifyCacheBindings();
                check(Native950BossKey.of(KEY) != null && Native950BossKey.of(KEY).kills(HERMOD), "identity lists Hermod 30163 as the kill id");
            });
            scenario("Kharen's gondola: Um -> citadel -> Um -> citadel", () -> {
                tick(2);
                NPC um = npcAt(KHAREN, KHAREN_UM);
                check(um != null, "Kharen stands at 1080,1810,1 in the City of Um");
                a.npc(um, 3); tick(4);
                check(a.player.matches(GONDOLA), "Travel lands on the citadel gondola deck " + new WorldTile(a.player));
                tick(2);
                NPC citadel = npcAt(KHAREN, KHAREN_CITADEL);
                check(citadel != null, "Kharen waits at the citadel gondola");
                a.npc(citadel, 1); tick(3);
                check(a.player.getNative950Dialogues().isOpen(1184), "Kharen asks about returning (NPC chat)");
                reply(a, 1184, 15); tick(2);
                check(a.player.getNative950Dialogues().isOpen(1188), "Return to the City of Um? Yes/No");
                reply(a, 1188, 8); tick(3);
                check(a.player.matches(UM), "Yes returns beside Kharen in Um " + new WorldTile(a.player));
                a.npc(npcAt(KHAREN, KHAREN_UM), 3); tick(4);
                check(a.player.matches(GONDOLA), "second trip to the citadel");
            });
            scenario("no public Hermod; Chamber doorway Enter -> Hermod builds the private instance", () -> {
                check(npcNear(HERMOD, GONDOLA, 40) == null, "no Hermod in the static citadel");
                check(Native950BossRegistry.module(RASIAL_KEY) != null, "the Rasial module shares the doorway " + Native950BossRegistry.failures());
                a.move(BEFORE_DOOR);
                WorldObject door = Native950BossSeamAcceptance.objectAt(DOORWAY, DOOR);
                check(door != null, "Chamber doorway 127142 at 861,1745,1");
                a.object(door, 1, DOORWAY); tick(3);
                check(a.player.getNative950Dialogues().isOpen(1188), "Enter asks which encounter (Hermod / Rasial / Cancel)");
                check(Native950BossInstances.of(a.player) == null, "no instance before a choice is made");
                reply(a, 1188, 8); tick(5); Native950BossInstanceWindowAcceptance.startOpen(a); tick(5);
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                check(s != null && KEY.equals(s.key()), "encrypted Enter created a hermod instance");
                check(a.player.matches(s.instance().tileOf(new WorldTile(864, 1747, 1))), "arrival just inside the doorway");
                NPC h = hermod(a.player);
                check(h != null && h.getMaxHitpoints() == 20000, "one Hermod with 200,000 LP for one player: " + (h == null ? null : h.getMaxHitpoints()));
                check(Native950BossSeamAcceptance.objectAt(EXIT, s.instance().tileOf(DOOR)) != null, "exit doorway 127143 replaces the entrance inside");
            });
            scenario("immune to melee, ranged, magic; necromancy damages", () -> {
                NPC h = hermod(a.player);
                for (int style = 0; style < 3; style++)
                    check(world.nativeCombat().abilityHit(a.player, h, 100, false, Native950BKalphiteQueenAcceptance.look(style), style) == 0, "style " + style + " is immune");
                int before = h.getHitpoints();
                check(world.nativeCombat().abilityHit(a.player, h, 100, false, Hit.HitLook.MAGIC_DAMAGE, 3) > 0 && h.getHitpoints() < before, "necromancy damages Hermod");
                h.setHitpoints(h.getMaxHitpoints());
            });
            scenario("opening: four basic necromancy attacks, then Obliterate", () -> {
                NPC h = hermod(a.player);
                a.npc(h, 2);
                int hits = 0, hp = heal(a.player);
                for (int i = 0; i < 80 && step() < 4; i++) { tick(1); if (a.player.getHitpoints() < hp) hits++; hp = heal(a.player); }
                check(step() == 4, "four actions taken: " + describe());
                check(hits >= 3, "basic necromancy hits landed on the player: " + hits);
                check(describe().contains("next Obliterate"), "the fifth action is Obliterate: " + describe());
            });
            scenario("Obliterate dodged by moving two tiles away", () -> {
                heal(a.player);
                untilStep(5);
                WorldTile aimed = new WorldTile(a.player);
                int hp = heal(a.player);
                WorldTile away = freeAway(aimed, 3);
                a.walk(away.getX(), away.getY());
                boolean hit = false;
                for (int i = 0; i < 4; i++) { tick(1); if (a.player.getHitpoints() < hp) hit = true; }
                check(Math.max(Math.abs(a.player.getX() - aimed.getX()), Math.abs(a.player.getY() - aimed.getY())) >= 2, "player left the 3x3 area");
                check(!hit, "no damage when the smash lands on the former location");
            });
            scenario("Obliterate taken: damage and protection prayer turned off", () -> {
                untilStep(6);                                                    // the basic between the smashes has fired
                heal(a.player);
                a.player.getPrayer().setPrayerpoints(990);
                a.player.getPrayer().switchPrayer(PROTECT_NECRO, false);
                check(a.player.getPrayer().usingPrayer(0, PROTECT_NECRO), "Protect from Necromancy on");
                a.player.resetWalkSteps();
                untilStep(7);                                                    // the second Obliterate launches at the player
                int hp = heal(a.player);
                tick(4);
                check(a.player.getHitpoints() < hp, "the smash hit the player standing on the aimed tile");
                check(!a.player.getPrayer().usingPrayer(0, PROTECT_NECRO), "Obliterate disabled Protect from Necromancy");
            });
            scenario("summon: two armoured phantoms, Hermod immune until both die", () -> {
                untilStep(11);
                NPC h = hermod(a.player);
                List<NPC> ph = phantoms(a.player);
                check(ph.size() == 2, "two armoured phantoms: " + ph.size());
                check(ph.get(0).getMaxHitpoints() == 640, "phantom 6,400 LP");
                check(describe().contains("immune"), "Hermod immune while phantoms live: " + describe());
                int before = h.getHitpoints();
                world.nativeCombat().abilityHit(a.player, h, 200, false, Hit.HitLook.MAGIC_DAMAGE, 3);
                check(h.getHitpoints() == before, "necromancy does no damage while the phantoms live");
                ph.get(0).setHitpoints(1); world.nativeCombat().abilityHit(a.player, ph.get(0), 100, false, Hit.HitLook.MAGIC_DAMAGE, 3); tick(1);
                check(describe().contains("immune"), "still immune with one phantom left");
                ph.get(1).setHitpoints(1); world.nativeCombat().abilityHit(a.player, ph.get(1), 100, false, Hit.HitLook.MAGIC_DAMAGE, 3); tick(1);
                check(describe().contains("vulnerable"), "vulnerable once both phantoms are dead: " + describe());
                check(world.nativeCombat().abilityHit(a.player, h, 100, false, Hit.HitLook.MAGIC_DAMAGE, 3) > 0, "necromancy damages Hermod again");
            });
            scenario("kill: KC once and the player's own drop", () -> {
                NPC h = hermod(a.player);
                int kc = Native950BossKillCount.kills(a.player, KEY), loot = owned(h, a.player);
                heal(a.player);
                h.setHitpoints(1);
                world.nativeCombat().abilityHit(a.player, h, 100, false, Hit.HitLook.MAGIC_DAMAGE, 3);
                tick(1);
                check(h.isDead(), "Hermod died");
                check(Native950BossKillCount.kills(a.player, KEY) == kc + 1, "KC +1 (Beasts struct 48463)");
                check(owned(h, a.player) > loot, "a private common drop for the player");
            });
            scenario("respawn after the standard spawn speed (72 s)", () -> {
                NPC old = lastHermod;
                tick(115);
                check(hermod(a.player) == null, "no Hermod before 120 ticks");
                tick(10);
                NPC h = hermod(a.player);
                check(h != null && h != old && h.getHitpoints() == 20000, "a fresh one-player Hermod respawned");
            });
            scenario("a second player joins by name; both get KC and their own drop; next Hermod scaled to two", () -> {
                b = new Native950BossSeamAcceptance.Client(world, "hermodb", 2, new int[]{11, 13, 17, 19}, BEFORE_DOOR, content, store, bank);
                prepare(b.player);
                WorldObject door = Native950BossSeamAcceptance.objectAt(DOORWAY, DOOR);
                b.object(door, 2, DOORWAY); tick(3);
                b.text("hermoda"); tick(4);
                check(Native950BossInstances.of(b.player) == Native950BossInstances.of(a.player), "b joined a's instance by name");
                NPC h = hermod(a.player);
                int kcA = Native950BossKillCount.kills(a.player, KEY), kcB = Native950BossKillCount.kills(b.player, KEY);
                int lootA = owned(h, a.player), lootB = owned(h, b.player);
                heal(a.player); heal(b.player);
                world.nativeCombat().abilityHit(b.player, h, 100, false, Hit.HitLook.MAGIC_DAMAGE, 3);
                h.setHitpoints(1);
                world.nativeCombat().abilityHit(a.player, h, 100, false, Hit.HitLook.MAGIC_DAMAGE, 3);
                tick(1);
                check(h.isDead(), "group kill");
                check(Native950BossKillCount.kills(a.player, KEY) == kcA + 1 && Native950BossKillCount.kills(b.player, KEY) == kcB + 1, "both damaging players get KC once");
                check(owned(h, a.player) > lootA && owned(h, b.player) > lootB, "each member receives their own drop");
                tick(126);
                NPC next = hermod(a.player);
                check(next != null && next.getMaxHitpoints() == 40000, "two players present -> 400,000 LP: " + (next == null ? null : next.getMaxHitpoints()));
            });
            scenario("Exit doorway asks for confirmation and leaves; Rejoin last instance returns", () -> {
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                a.move(s.instance().tileOf(new WorldTile(864, 1746, 1)));
                WorldObject exit = Native950BossSeamAcceptance.objectAt(EXIT, s.instance().tileOf(DOOR));
                a.object(exit, 1, EXIT); tick(3);
                check(a.player.getNative950Dialogues().isOpen(1186), "leave warning message");
                reply(a, 1186, 8); tick(2);
                check(a.player.getNative950Dialogues().isOpen(1188), "EXIT THE ENCOUNTER? Yes/No");
                reply(a, 1188, 8); tick(4);
                check(Native950BossInstances.of(a.player) == null && a.player.matches(OUTSIDE), "outside the doorway " + new WorldTile(a.player));
                WorldObject door = Native950BossSeamAcceptance.objectAt(DOORWAY, DOOR);
                a.object(door, 3, DOORWAY); tick(5);
                check(Native950BossInstances.of(a.player) == s, "Rejoin last instance returns to the live instance");
            });
            scenario("shared doorway with Rasial: the Rasial choice, Rejoin follows the last encounter, Join stays Hermod's", () -> {
                Native950BossInstances.Session hs = Native950BossInstances.of(a.player);
                check(hs != null && KEY.equals(hs.key()), "setup: a is back in the Hermod instance");
                check(Native950BossInstances.leave(a.player), "setup: a leaves the Hermod instance"); tick(3);
                a.move(BEFORE_DOOR);
                WorldObject door = Native950BossSeamAcceptance.objectAt(DOORWAY, DOOR);
                a.object(door, 1, DOORWAY); tick(3);
                check(a.player.getNative950Dialogues().isOpen(1188), "Enter asks which encounter");
                reply(a, 1188, 13); tick(3);
                Native950BossInstanceWindowAcceptance.start(a); tick(5);   // BOSSAUTH citadel: Rasial's 1591 window (struct 47800)
                Native950BossInstances.Session rs = Native950BossInstances.of(a.player);
                check(rs != null && RASIAL_KEY.equals(rs.key()), "the Rasial choice starts Rasial's own instance");
                check(a.player.matches(rs.instance().tileOf(new WorldTile(864, 1747, 1))), "arrival just inside the doorway");
                check(rs.instance().players().size() == 1 && rs.battle() != null && npcIn(rs, RASIAL) != null, "Rasial 30165 alone with the player");
                check(!hs.instance().released() && hs.instance().players().contains(b.player), "the Hermod instance stays live around b");
                a.move(rs.instance().tileOf(new WorldTile(864, 1746, 1)));
                WorldObject rexit = Native950BossSeamAcceptance.objectAt(EXIT, rs.instance().tileOf(DOOR));
                check(rexit != null, "Rasial's instance has its own exit doorway 127143");
                a.object(rexit, 1, EXIT); tick(4);
                check(Native950BossInstances.of(a.player) == null && a.player.matches(OUTSIDE), "Rasial's exit leaves on Hermod's antechamber tile " + new WorldTile(a.player));
                a.object(door, 3, DOORWAY); tick(5);
                check(Native950BossInstances.of(a.player) == rs, "Rejoin last instance -> Rasial (entered last), not Hermod");
                check(Native950BossInstances.leave(a.player), "setup: a leaves Rasial"); tick(3);
                a.move(BEFORE_DOOR);
                a.object(door, 2, DOORWAY); tick(3);
                a.text("hermoda"); tick(4);
                check(Native950BossInstances.of(a.player) == hs, "Join instance is Hermod's (Rasial is solo-only): a rejoins its Hermod instance by name");
                check(Native950BossInstances.leave(a.player), "setup: a leaves Hermod"); tick(3);
                a.move(BEFORE_DOOR);
                a.object(door, 3, DOORWAY); tick(5);
                check(Native950BossInstances.of(a.player) == hs, "Rejoin last instance -> Hermod again once Hermod was entered last");
            });
            scenario("Herman: the pet roll yields Hermod's armour spike; Inspect unlocks Herman", () -> {
                com.rs.game.item.Item token = Native950BossPets.select(a.player, Native950BossKey.of(KEY), HERMOD, false, 1D, Native950BossRandom.scripted(0D));
                check(token != null && token.getId() == 55673, "a forced pet roll returns Hermod's armour spike 55673");
                check(Native950BossPets.select(a.player, Native950BossKey.of(KEY), HERMOD, false, 1D, Native950BossRandom.scripted(.9999D)) == null, "an ordinary roll does not");
                a.give(55673, 1); tick(2);
                a.itemOption(a.slot(55673), 1); tick(2);
                check(Native950BossPets.owned(a.player, 48451) && a.amount(55673) == 0, "Inspect consumed the spike and unlocked Herman (pet struct 48451)");
            });
            a.healthy("hermod");
            if (b != null) b.healthy("hermod second player");
            scenario("no boss hook failures", () -> check(Native950BossHooks.failures().isEmpty(), "boss hook failures " + Native950BossHooks.failures()));
        } finally {
            world.releaseForTest(a.session); a.released = true;
            if (b != null) { world.releaseForTest(b.session); b.released = true; }
        }
    }

    // ------------------------------------------------------------------ helpers (framework types only)

    static NPC lastHermod;

    static void prepare(Player p) {
        Native950BKalphiteQueenAcceptance.prepare(p);
        Native950KingBlackDragonAcceptance.level(p, Skills.NECROMANCY, 99);
        Native950KingBlackDragonAcceptance.level(p, Skills.PRAYER, 99);
        p.setHitpoints(p.getMaxHitpoints());
    }

    static int heal(Player p) { p.setHitpoints(p.getMaxHitpoints()); return p.getHitpoints(); }

    static String describe() { return module == null ? "no module" : module.describe(a.player); }

    static int step() {
        Matcher m = Pattern.compile("step (\\d+)").matcher(describe());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    static void untilStep(int target) {
        for (int i = 0; i < 120 && step() < target; i++) { tick(1); heal(a.player); if (b != null) heal(b.player); }
        check(step() == target, "reached rotation step " + target + ": " + describe());
    }

    static NPC hermod(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || s.battle() == null || s.battle().closed()) return null;
        for (NPC n : s.battle().npcs()) if (n.getId() == HERMOD && !n.isDead() && !n.hasFinished()) { lastHermod = n; return n; }
        return null;
    }

    static NPC npcIn(Native950BossInstances.Session s, int id) {
        if (s == null || s.battle() == null) return null;
        for (NPC n : s.battle().npcs()) if (n.getId() == id && !n.isDead() && !n.hasFinished()) return n;
        return null;
    }

    static List<NPC> phantoms(Player p) {
        List<NPC> out = new ArrayList<NPC>();
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s != null && s.battle() != null) for (NPC n : s.battle().npcs()) if (n.getId() == PHANTOM && !n.isDead()) out.add(n);
        return out;
    }

    static int owned(NPC near, Player owner) {
        int n = 0;
        for (FloorItem i : World.getRegion(near.getRegionId()).getGroundItemsSafe())
            if (i.hasOwner() && owner.getUsername().equalsIgnoreCase(i.getOwner())) n++;
        return n;
    }

    static NPC npcAt(int id, WorldTile tile) {
        World.getRegion(tile.getRegionId(), true);
        for (NPC n : World.getNPCs()) if (n != null && n.getId() == id && !n.hasFinished() && n.getX() == tile.getX() && n.getY() == tile.getY() && n.getPlane() == tile.getPlane()) return n;
        return null;
    }

    static NPC npcNear(int id, WorldTile tile, int radius) {
        for (NPC n : World.getNPCs()) if (n != null && n.getId() == id && !n.hasFinished() && n.getPlane() == tile.getPlane() && n.withinDistance(tile, radius)) return n;
        return null;
    }

    static WorldTile freeAway(WorldTile from, int distance) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, -1}, {0, 1}};
        for (int[] d : dirs) {
            WorldTile t = new WorldTile(from.getX() + d[0] * distance, from.getY() + d[1] * distance, from.getPlane());
            boolean clear = true;
            for (int k = 1; k <= distance && clear; k++) clear = World.isFloorFree(from.getPlane(), from.getX() + d[0] * k, from.getY() + d[1] * k, 1);
            if (clear) return t;
        }
        throw new AssertionError("no free tile " + distance + " away from " + from);
    }

    static void reply(Native950BossSeamAcceptance.Client c, int iface, int component) {
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer(6);
        buf.writeInt((iface << 16) | component); buf.writeByte(255); buf.writeByte(127);
        c.send(101, buf);
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
}
