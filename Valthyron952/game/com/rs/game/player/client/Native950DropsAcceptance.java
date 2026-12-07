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
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * r6 drops, player-facing: real encrypted client inputs through Native950Interactions. The player clicks the
 * cache's "Attack" option on a Lumbridge cow (81, cow field 3254,3258), a Lumbridge goblin (12355, 3248,3238) and a
 * Lumbridge man (7873), the world's own native combat owner runs real engine ticks until each creature dies, the
 * death hook creates the loot, the ground view publishes it (OBJ_ADD) and an encrypted Take picks the bones up.
 * Loot is checked against the RS3 wiki pages (Cow rev 37142844, Goblin (Lumbridge) rev 37143270, Man rev 37156803):
 * the cow always leaves bones, cowhide and raw beef and nothing off its page; the goblin and the man leave bones plus
 * at most ONE main-table stack. The cowhide is then watched through real WorldTasksManager ticks: private for 100
 * ticks, public, still on the ground at tick 300, gone by 302 (wiki Drops: 100 + 200 ticks).
 * Only APIs present on the 029136b baseline are used, so the same program demonstrates the baseline defects.
 */
public final class Native950DropsAcceptance {
    private static int checks, inputs, kills;
    private static final List<NPC> npcs = new ArrayList<>();
    private static final List<String> failures = new ArrayList<>();
    /** Loot checks record and continue, so one run reports every defect (the baseline run lists them all). */
    private static void check(boolean ok, String why) { checks++; if (!ok) { failures.add(why); System.out.println("FAIL: " + why); } }
    /** Preconditions (placement, admission, a kill actually happening) stop the run. */
    private static void require(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    // Items each page can leave (members world), charms and the sealed easy clue included where the page has them.
    static final Set<Integer> COW = set(526, 1739, 2132, 19830, 1381, 30447, 30448, 30449, 12158, 12159, 12160, 12163);
    static final Set<Integer> GOBLIN_MAIN = set(54915, 54916, 1237, 1189, 555, 559, 558, 877, 557, 556, 882, 995, 1965, 2307, 288,
            1987, 1949, 1917, 10999, 1009, 1438);
    static final Set<Integer> GOBLIN = union(GOBLIN_MAIN, set(526, 45431, 19830, 1381, 30447, 30448, 30449, 42006));
    static final Set<Integer> MAN_MAIN = set(558, 557, 554, 562, 882, 877, 199, 201, 203, 205, 207, 209, 211, 213, 215, 2485, 217,
            1139, 1203, 25694, 995, 313, 436, 1440, 1965);
    static final Set<Integer> MAN = union(MAN_MAIN, set(526, 19830, 1381, 42006));

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        if (!failures.isEmpty()) throw new AssertionError(failures.size() + " drop check(s) failed of " + checks + "; first: " + failures.get(0));
        System.out.println("PASS drops: " + checks + " checks, " + inputs + " encrypted inputs, " + kills
                + " kills through the native death chain; cow/goblin/man loot on the wiki model, encrypted Take, 100+200-tick ground lifetime");
    }

    private static void run() throws Exception {
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture();
        Native950NpcView view = new Native950NpcView(null, null);
        Field vf = Native950Interactions.class.getDeclaredField("npcView"); vf.setAccessible(true); vf.set(f.input, view);
        Native950GroundItemsView ground = new Native950GroundItemsView(Thread.currentThread(), p -> f.channel.write(p));
        f.input.attachGroundItems(ground);
        Player p = f.player;
        try {
            for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.HITPOINTS}) f.level(skill, 99);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277, 1)); // bronze sword (a verified 950 worn weapon)
            p.getAppearence().generateAppearenceData();
            p.setHitpoints(p.getMaxHitpoints());
            combat.attach(p);

            // 1. Ten Lumbridge cows through encrypted Attack: always bones, cowhide and raw beef; nothing off the page.
            NPC cow = spawn(combat, 81, 3254, 3258);
            List<FloorItem> last = null; int staffs = 0;
            for (int k = 0; k < 10; k++) {
                List<FloorItem> loot = killForLoot(f, view, combat, cow);
                Set<Integer> ids = ids(loot);
                check(ids.containsAll(set(526, 1739, 2132)), "cow kill " + k + " lacks bones/cowhide/raw beef: " + ids);
                check(COW.containsAll(ids), "cow kill " + k + " left items that are not on runescape.wiki/w/Cow: " + ids);
                check(count(ids, set(19830, 1381)) <= 1, "cow kill " + k + " left both beginner weapons");
                check(count(ids, set(12158, 12159, 12160, 12163)) <= 1, "cow kill " + k + " left more than one charm");
                if (ids.contains(1381)) staffs++;
                last = loot;
                if (k < 9) { clearLoot(loot); awaitRespawn(f, combat, cow); }
            }
            // Staff of air is a 1/200 tertiary (not the 910 table's 71%): P(3 or more in 10 kills) is about 1 in 10,000.
            check(staffs <= 2, staffs + " staves of air in 10 cow kills; runescape.wiki/w/Cow gives 1/200");
            // The loot reaches the owner's client and an encrypted Take picks up the bones.
            f.output.clear(); ground.refresh(p); f.drain();
            check(f.count(ServerPacket.OBJ_ADD) >= 3, "the cow's loot was not published to the killer (OBJ_ADD x" + f.count(ServerPacket.OBJ_ADD) + ")");
            FloorItem bones = find(last, 526), hide = find(last, 1739);
            Native950AreaLoot.setEnabled(p, false); // QUICKWINS: this checks the single-item Take transport, not the loot window
            int before = f.amount(526);
            take(f, ground, bones);
            check(f.amount(526) == before + 1 && !stored(bones), "encrypted Take did not move the cow's bones into the backpack");
            // Ground lifetime of the cowhide through real WorldTasksManager ticks.
            for (int t = 0; t < 100; t++) worldTick(f);
            check(stored(hide) && hide.isInvisible(), "cowhide must stay private to the killer for the first 100 ticks");
            worldTick(f);
            check(stored(hide) && !hide.isInvisible(), "cowhide must turn public after 100 ticks");
            for (int t = 0; t < 199; t++) worldTick(f);
            check(stored(hide), "cowhide vanished before the wiki's 200 public ticks (tick 300 after the kill)");
            for (int t = 0; t < 2; t++) worldTick(f);
            check(!stored(hide), "cowhide outlived 100 + 200 ticks");
            clearLoot(last);

            // 2. Ten Lumbridge goblins: bones plus at most ONE main-table stack each.
            NPC goblin = spawn(combat, 12355, 3248, 3238);
            for (int k = 0; k < 10; k++) {
                List<FloorItem> loot = killForLoot(f, view, combat, goblin);
                Set<Integer> ids = ids(loot);
                check(ids.contains(526), "goblin kill " + k + " lacks bones");
                check(GOBLIN.containsAll(ids), "goblin kill " + k + " left items that are not on runescape.wiki/w/Goblin_(Lumbridge): " + ids);
                check(countStacks(loot, GOBLIN_MAIN) <= 1, "goblin kill " + k + " left more than one main-table stack: " + ids);
                clearLoot(loot);
                if (k < 9) awaitRespawn(f, combat, goblin);
            }

            // 3. A Lumbridge man: bones plus at most one main-table stack; he is an easy-clue source (1/128).
            NPC man = spawn(combat, 7873, 3209, 3251); // the Lumbridge overlay's Man tile
            for (int k = 0; k < 5; k++) {
                List<FloorItem> loot = killForLoot(f, view, combat, man);
                Set<Integer> ids = ids(loot);
                check(ids.contains(526) && MAN.containsAll(ids) && countStacks(loot, MAN_MAIN) <= 1,
                        "man kill " + k + " is off runescape.wiki/w/Man: " + ids);
                clearLoot(loot);
                if (k < 4) awaitRespawn(f, combat, man);
            }
            NPC witness = NPC.createNative950Diagnostic(7873, p.transform(1, 0, 0));
            World.addNative950Npc(witness); World.updateEntityRegion(witness); npcs.add(witness); witness.setHitpoints(0);
            FloorItem clue = Native950Clues.onDeath(p, witness, bound -> { check(bound == 128, "Man easy-clue rate is not 1/128: 1/" + bound); return 0; });
            check(clue != null && clue.getId() == 42006, "a Lumbridge man is a wiki easy-clue source (Man rev 37156803, 1/128) but no clue dropped");
            if (clue != null) World.removeGroundItem(clue);
        } finally {
            combat.detach(p);
            combat.clear();
            for (NPC n : npcs) if (World.containsNPC(n)) World.removeNative950Npc(n);
            Native950Clues.worldTick();
            view.close(); f.close();
        }
    }

    private static NPC spawn(Native950MeleeCombat combat, int id, int x, int y) {
        World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(id);
        require(profile != null, "native combat profile for " + id);
        // The placement table's tile, or the nearest clear footprint with a contact tile (overlay tiles can sit on scenery).
        WorldTile t = null;
        for (int r = 0; r <= 8 && t == null; r++)
            for (int dx = -r; dx <= r && t == null; dx++) for (int dy = -r; dy <= r && t == null; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                WorldTile c = new WorldTile(x + dx, y + dy, 0);
                if (Native950MeleeReach.clearFootprint(c, profile.size) && !Native950MeleeReach.contactTiles(c, profile.size).isEmpty()) t = c;
            }
        require(t != null, "clear placement footprint for " + id + " near " + x + "," + y);
        NPC n = NPC.createNative950(id, t, profile.size); World.addNative950Npc(n); World.updateEntityRegion(n); npcs.add(n);
        combat.register(n);
        require(combat.supports(n), "native combat admits " + id);
        return n;
    }

    /** Walk next to the creature, send the encrypted Attack option, run engine ticks until it dies; return the new loot. */
    private static List<FloorItem> killForLoot(Native950ProductionThirdPassAcceptance.Fixture f, Native950NpcView view,
            Native950MeleeCombat combat, NPC n) {
        Set<FloorItem> before = Collections.newSetFromMap(new IdentityHashMap<>());
        before.addAll(World.getRegion(n.getRegionId(), true).getGroundItemsSafe());
        approach(f, view, n);
        int attack = -1;
        for (int op = 1; op <= 5; op++) if ("Attack".equals(n.getNative950MenuOption(op))) { attack = op; break; }
        require(attack > 0, "the 950 cache gives " + n.getId() + " an Attack option");
        click(f, n, attack);
        for (int i = 0; i < 600 && !n.isDead(); i++) {
            f.player.setHitpoints(f.player.getMaxHitpoints());
            combat.beforeMovement(); n.processNative950Movement(); f.run(1); combat.afterMovement(); f.drain(); n.resetMasks();
        }
        require(n.isDead(), "encrypted Attack fought " + n.getId() + " to death (hp=" + n.getHitpoints() + ")");
        kills++;
        List<FloorItem> loot = new ArrayList<>();
        for (FloorItem item : World.getRegion(n.getRegionId(), true).getGroundItemsSafe())
            if (!before.contains(item) && item.isNative950() && f.player.getUsername().equals(item.getOwner())) loot.add(item);
        require(!loot.isEmpty(), "the native death chain created no loot for " + n.getId());
        return loot;
    }

    private static void awaitRespawn(Native950ProductionThirdPassAcceptance.Fixture f, Native950MeleeCombat combat, NPC n) {
        for (int i = 0; i < 200 && n.isDead(); i++) { combat.beforeMovement(); n.processNative950Movement(); f.run(1); combat.afterMovement(); f.drain(); n.resetMasks(); }
        for (int i = 0; i < 3; i++) { combat.beforeMovement(); n.processNative950Movement(); f.run(1); combat.afterMovement(); f.drain(); n.resetMasks(); }
        require(!n.isDead(), "creature " + n.getId() + " respawned");
    }

    private static void approach(Native950ProductionThirdPassAcceptance.Fixture f, Native950NpcView view, NPC n) {
        for (WorldTile contact : Native950MeleeReach.contactTiles(n, n.getSize())) {
            int x = contact.getX(), y = contact.getY();
            f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
            f.player.setLocation(new WorldTile(x, y, n.getPlane())); World.updateEntityRegion(f.player);
            f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(2);
            view.synchronize(f.player, f.channel, 15, true); f.drain();
            return;
        }
        throw new AssertionError("no clear tile beside " + n.getId() + " at " + n.getX() + "," + n.getY());
    }

    private static void click(Native950ProductionThirdPassAcceptance.Fixture f, NPC n, int option) {
        int[] codes = {60, 92, 27, 107, 13};
        ByteBuf b = Unpooled.buffer(4);
        b.writeByte((codes[option - 1] + f.clientCipher.getAsInt()) & 255); b.writeByte(0);
        b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128);
        f.send(b); inputs++;
    }

    private static void take(Native950ProductionThirdPassAcceptance.Fixture f, Native950GroundItemsView ground, FloorItem item) {
        ground.refresh(f.player); f.drain();
        ByteBuf b = Unpooled.buffer(9);
        b.writeByte((22 + f.clientCipher.getAsInt()) & 255); b.writeByte(128);
        b.writeShort(item.getTile().getX()); b.writeShort(item.getTile().getY()); b.writeMedium(item.getId());
        f.send(b); inputs++;
        for (int i = 0; i < 6 && stored(item); i++) f.run(1);
    }

    private static void worldTick(Native950ProductionThirdPassAcceptance.Fixture f) { WorldTasksManager.processTasks(); f.run(1); }
    private static boolean stored(FloorItem item) {
        return World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().stream().anyMatch(v -> v == item);
    }
    private static void clearLoot(List<FloorItem> loot) { for (FloorItem item : loot) if (stored(item)) World.removeGroundItem(item); }
    private static FloorItem find(List<FloorItem> loot, int id) {
        for (FloorItem item : loot) if (item.getId() == id) return item;
        throw new AssertionError("no " + id + " in the loot");
    }
    private static Set<Integer> ids(List<FloorItem> loot) { Set<Integer> s = new HashSet<>(); for (FloorItem i : loot) s.add(i.getId()); return s; }
    private static int count(Set<Integer> ids, Set<Integer> of) { int c = 0; for (int id : ids) if (of.contains(id)) c++; return c; }
    private static int countStacks(List<FloorItem> loot, Set<Integer> of) { int c = 0; for (FloorItem i : loot) if (of.contains(i.getId())) c++; return c; }
    private static Set<Integer> set(Integer... ids) { return new HashSet<>(Arrays.asList(ids)); }
    private static Set<Integer> union(Set<Integer> a, Set<Integer> b) { Set<Integer> s = new HashSet<>(a); s.addAll(b); return s; }
}
