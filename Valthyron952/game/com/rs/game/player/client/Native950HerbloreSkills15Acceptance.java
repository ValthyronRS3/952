package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 herblore acceptance, headless against the read-only 950 cache and the real 950 map, with real encrypted client
 * input through {@link Native950QuestTestFixture} (ISAAC both ways, the real {@link Native950Interactions} router) and real
 * ticks. Fails on master 66d08c2: there the workbench and Granny Rowan's Prepare potions do nothing, the regional/perk
 * four-dose sources do not exist, Zahur cannot clean herbs and Granny Rowan's tier 2/3 forms are never placed.
 */
public final class Native950HerbloreSkills15Acceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(1200, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS Herblore SKILLS15: " + checks + " checks.");
    }

    static void require(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    private static void run() throws Exception {
        Native950Herblore.verifyCacheBindings();
        Native950HerbloreSkills15.verifyCacheBindings();
        com.rs.utils.data.parsers.misc.ShopsDataParser.init(); // the stores the server loads at boot (data/items/shops.json)
        Native950QuestTestFixture f = new Native950QuestTestFixture("herb15", new WorldTile(3222, 3218, 0));
        try {
            bindings();
            doses(f);
            System.out.println("PASS doses (" + checks + ")");
            f = workbench(f);
            System.out.println("PASS workbench + Granny Rowan (" + checks + ")");
            zahur(f);
            System.out.println("PASS Zahur (" + checks + ")");
            extras(f);
            System.out.println("PASS imp repellent / troll potion (" + checks + ")");
        } finally {
            Native950HerbloreSkills15Doses.rolls = () -> com.rs.utils.Utils.random(10000);
            Native950HerbloreSkills15Doses.envenomedPerk = Native950HerbloreSkills15Doses::envenomedOnFarm;
            Native950HerbloreFactory.rolls = () -> com.rs.utils.Utils.random(10000);
            Native950HerbloreAmulet.rolls = () -> com.rs.utils.Utils.random(10000);
            f.close();
        }
    }

    // ------------------------------------------------------------------ helpers

    /** HerbloreAcceptance sweep: a workbench row runs at the tier 3 workbench, introduction done. */
    static void benchReady(Player p) {
        fort(p, 3);
        Native950HerbloreRowan.stage(p, Native950HerbloreRowan.ACCEPTED);
        p.setLocation(new WorldTile(3295, 3568, 0)); World.updateEntityRegion(p);
    }
    static void benchLeave(Player p, WorldTile back) {
        p.setLocation(back); World.updateEntityRegion(p);
    }
    /** ShopSafetyAcceptance: Granny Rowan's form for the merchant id, at her tier, introduction done. */
    static void grannyMerchant(Player p, int id) {
        fort(p, id == Native950HerbloreRowan.GRANNY_T2 ? 2 : 3);
        Native950HerbloreRowan.stage(p, Native950HerbloreRowan.ACCEPTED);
    }
    static void fort(Player p, int tier) {
        Native950ConstructionFort.State s = Native950ConstructionFort.state(p);
        if (tier == 0) s.built.remove("botanist"); else s.built.put("botanist", tier);
        Native950ConstructionFort.save(p, s);
        Native950ConstructionFort.publish(p);
        Native950ConstructionFortAmenities.publish(p);
    }
    static Native950Production.Recipe recipe(int product) {
        Native950Production.Recipe found = null;
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.HERBLORE && r.produced().length > 0 && r.produced()[0].getId() == product && !Native950HerbloreSkills11P2.batch(r) && !Native950HerbloreSkills15.bench(r)
                    && (found == null || r.level < found.level)) found = r;
        if (found == null) throw new AssertionError("no Herblore recipe for " + product);
        return found;
    }
    static Native950ProductionMenu menu(Native950QuestTestFixture f) throws Exception {
        Field fl = Native950Interactions.class.getDeclaredField("productionMenu"); fl.setAccessible(true); return (Native950ProductionMenu) fl.get(f.input);
    }
    static void finish(Native950QuestTestFixture f) {
        for (int i = 0; i < 60; i++) {
            int face = f.dialogue();
            if (face != 1184 && face != 1191 && face != 1186 && face != 1189) return;
            f.cont(); f.run(1);
        }
        throw new AssertionError("conversation did not end");
    }
    /** One potion through the real production action; returns the product left in the backpack (3- or 4-dose). */
    static void mixOnce(Native950QuestTestFixture f, Native950Production.Recipe r) {
        f.clearInventory();
        for (Item in : r.consumed()) f.give(in.getId(), in.getAmount());
        f.level(Skills.HERBLORE, 120); f.run(1);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(r, 1)), "start " + r.label);
        f.run(4);
    }
    static void wear(Player p, int slot, int id) { p.getEquipment().getItems().set(slot, id < 0 ? null : new Item(id)); }

    // ------------------------------------------------------------------ cache bindings and table rows

    private static void bindings() {
        int bench = 0;
        for (Native950Production.Recipe r : Native950Production.recipes()) if (Native950HerbloreSkills15.bench(r)) {
            bench++;
            require(Native950Production.verified(r), "workbench row verified: " + r.label);
        }
        require(bench == 9, "nine workbench finishing rows (55959-55967), got " + bench);
        Native950Production.Recipe overload = null;
        for (Native950Production.Recipe r : Native950Production.recipes()) if (Native950HerbloreSkills15.bench(r) && !Native950HerbloreSkills11P2.batch(r) && r.produced()[0].getId() == 15333) overload = r;
        require(overload != null && overload.level == 96 && overload.xp == 1000 && overload.delay == 1 && overload.consumed()[0].getId() == 55953,
                "Overload (3) from Overload (3) (unfinished): level 96, 1,000 XP, 2 ticks");
        require(!Native950HerbloreSkills15.offered(null, overload), "workbench rows are not offered outside the workbench");
    }

    // ------------------------------------------------------------------ four-dose sources

    private static void doses(Native950QuestTestFixture f) {
        Player p = f.player;
        Native950HerbloreFactory.rolls = () -> 9999; Native950HerbloreAmulet.rolls = () -> 9999;
        Native950Production.Recipe renewal = recipe(21632), antifire = recipe(15305), necro = recipe(55310), superNecro = recipe(55318),
                extremeNecro = recipe(55326), antipoison = recipe(181);

        // Morytania legs 4: through the real encrypted item-on-item + native Make-X.
        Native950HerbloreSkills15Doses.rolls = () -> 0;
        wear(p, Equipment.SLOT_LEGS, Native950HerbloreSkills15Doses.MORYTANIA_LEGS_4);
        f.move(3497, 3487, 0); f.clearInventory(); f.level(Skills.HERBLORE, 120);
        f.give(21628, 1); f.give(21622, 1); f.run(3);
        f.useItemOnItem(21628, 21622); f.run(2);
        try { if (menu(f).isNativeOpen()) f.response(1370, 30); } catch (Exception e) { throw new AssertionError(e); }
        f.run(4);
        require(f.amount(21630) == 1 && f.amount(21632) == 0, "Morytania legs 4 in Canifis: prayer renewal (4) (encrypted item-on-item), got 4:" + f.amount(21630) + " 3:" + f.amount(21632));
        require(f.said("You create a larger dose of potion."), "four-dose message");
        Native950HerbloreSkills15Doses.rolls = () -> 1999; mixOnce(f, renewal);
        require(f.amount(21630) == 1, "20%: roll 1999 of 10000 still gives the four-dose");
        Native950HerbloreSkills15Doses.rolls = () -> 2000; mixOnce(f, renewal);
        require(f.amount(21632) == 1 && f.amount(21630) == 0, "20%: roll 2000 misses");
        Native950HerbloreSkills15Doses.rolls = () -> 0;
        f.move(3222, 3218, 0); mixOnce(f, renewal);
        require(f.amount(21632) == 1, "Morytania legs 4 outside Morytania: no effect");
        wear(p, Equipment.SLOT_LEGS, -1); f.move(3497, 3487, 0); mixOnce(f, renewal);
        require(f.amount(21632) == 1, "Morytania without the legs: no effect");
        mixOnce(f, antifire);
        require(f.amount(15305) == 1, "the legs do not touch other potions");

        // Desert amulet 4.
        wear(p, Equipment.SLOT_AMULET, Native950HerbloreSkills15Doses.DESERT_AMULET_4);
        f.move(3300, 2900, 0); mixOnce(f, antifire);
        require(f.amount(15304) == 1, "Desert amulet 4 in the desert: super antifire (4)");
        Native950HerbloreSkills15Doses.rolls = () -> 2000; mixOnce(f, antifire);
        require(f.amount(15305) == 1, "Desert amulet 4: 20% boundary");
        Native950HerbloreSkills15Doses.rolls = () -> 0; f.move(3222, 3218, 0); mixOnce(f, antifire);
        require(f.amount(15305) == 1, "Desert amulet 4 outside the desert: no effect");
        wear(p, Equipment.SLOT_AMULET, -1);

        // Envenomed (Varanusaur farm totem perk).
        require(!Native950HerbloreSkills15Doses.envenomed(p) && Native950HerbloreSkills15Doses.chance(p, 2448) == 0, "no farm: no Envenomed");
        Native950HerbloreSkills15Doses.envenomedPerk = q -> true;
        mixOnce(f, antipoison);
        require(f.amount(2448) == 1, "Envenomed: super antipoison (4)");
        Native950HerbloreSkills15Doses.rolls = () -> 1000; mixOnce(f, antipoison);
        require(f.amount(181) == 1, "Envenomed: 10% boundary");
        require(Native950HerbloreSkills15Doses.chance(p, 25485) == 1000 && Native950HerbloreSkills15Doses.chance(p, 49115) == 1000, "Envenomed covers weapon poison variants");
        Native950HerbloreSkills15Doses.envenomedPerk = Native950HerbloreSkills15Doses::envenomedOnFarm;
        Native950HerbloreSkills15Doses.rolls = () -> 0;

        // Underworld Grimoire.
        wear(p, Equipment.SLOT_POCKET, Native950NecromancyLupe.GRIMOIRES[0]);
        f.move(1100, 1760, 1); mixOnce(f, necro);
        require(f.amount(55308) == 1, "Underworld Grimoire 1 in the City of Um: necromancy potion (4)");
        mixOnce(f, superNecro);
        require(f.amount(55318) == 1, "Grimoire 1 does not make super necromancy (4)");
        wear(p, Equipment.SLOT_POCKET, Native950NecromancyLupe.GRIMOIRES[1]); mixOnce(f, superNecro);
        require(f.amount(55316) == 1, "Underworld Grimoire 2 in Um: super necromancy (4)");
        mixOnce(f, extremeNecro);
        require(f.amount(55326) == 1, "Grimoire 2 does not make extreme necromancy (4)");
        wear(p, Equipment.SLOT_POCKET, Native950NecromancyLupe.GRIMOIRES[2]); mixOnce(f, extremeNecro);
        require(f.amount(55324) == 1, "Underworld Grimoire 3 in Um: extreme necromancy (4)");
        f.move(3222, 3218, 0); mixOnce(f, necro);
        require(f.amount(55310) == 1, "a worn grimoire outside Um: no effect");
        wear(p, Equipment.SLOT_POCKET, -1);
        p.getBank().addItem(new Item(Native950NecromancyLupe.GRIMOIRES[3]), false);
        mixOnce(f, extremeNecro);
        require(f.amount(55324) == 1, "Underworld Grimoire 4 unlocked: anywhere, unworn");
        p.getBank().removeItem(new Item(Native950NecromancyLupe.GRIMOIRES[3]));
        mixOnce(f, necro);
        require(f.amount(55310) == 1, "without any grimoire: no effect");

        // Order: factory outfit first, then the regional source, the botanist's amulet last (Factory outfit notes).
        f.move(3497, 3487, 0);
        wear(p, Equipment.SLOT_LEGS, Native950HerbloreSkills15Doses.MORYTANIA_LEGS_4);
        wear(p, Equipment.SLOT_AMULET, Native950HerbloreAmulet.NEW);
        Native950HerbloreFactory.rolls = () -> 9999; Native950HerbloreSkills15Doses.rolls = () -> 0; Native950HerbloreAmulet.rolls = () -> 0;
        mixOnce(f, renewal);
        Item amulet = p.getEquipment().getItem(Equipment.SLOT_AMULET);
        require(f.amount(21630) == 1 && amulet != null && amulet.getId() == Native950HerbloreAmulet.NEW, "the legs trigger before the amulet: no charge spent");
        Native950HerbloreSkills15Doses.rolls = () -> 9999; mixOnce(f, renewal);
        amulet = p.getEquipment().getItem(Equipment.SLOT_AMULET);
        require(f.amount(21630) == 1 && amulet != null && amulet.getId() == Native950HerbloreAmulet.USED && amulet.getCharges() == 4, "legs miss: the amulet triggers last and spends a charge");
        wear(p, Equipment.SLOT_LEGS, -1); wear(p, Equipment.SLOT_AMULET, -1);
        Native950HerbloreAmulet.rolls = () -> 9999;
        f.move(3222, 3218, 0); f.clearInventory();
    }

    // ------------------------------------------------------------------ the Botanist's workbench and Granny Rowan

    private static Native950QuestTestFixture workbench(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        int region = (3296 >> 6) << 8 | (3568 >> 6);
        World.getRegion(region, true);
        Native950BossHooks.populateRegion(region);
        NPC t1 = null, t2 = null, t3 = null;
        for (NPC n : Native950ConstructionFortBenefits.placed()) {
            if (n.getId() == Native950HerbloreRowan.GRANNY_T1) t1 = n; else if (n.getId() == Native950HerbloreRowan.GRANNY_T2) t2 = n; else if (n.getId() == Native950HerbloreRowan.GRANNY_T3) t3 = n;
        }
        require(t1 != null && t2 != null && t3 != null && t3.getX() == 3296 && t3.getY() == 3568, "Granny Rowan's three tier forms on her wiki pin 3296,3568");
        fort(p, 1);
        require(Native950BossHooks.visible(p, t1) && !Native950BossHooks.visible(p, t2) && !Native950BossHooks.visible(p, t3), "tier 1: 26135 only");
        fort(p, 2);
        require(!Native950BossHooks.visible(p, t1) && Native950BossHooks.visible(p, t2) && !Native950BossHooks.visible(p, t3), "tier 2: 26136 only");
        fort(p, 3);
        require(!Native950BossHooks.visible(p, t1) && !Native950BossHooks.visible(p, t2) && Native950BossHooks.visible(p, t3), "tier 3: 26137 only");
        require("Prepare potions".equals(t3.getNative950MenuOption(5)) && "Trade".equals(t2.getNative950MenuOption(4)), "cache options per form");
        WorldObject bench = null;
        for (WorldObject o : World.getRegion(region, true).getAllObjects()) if (o.getId() == Native950HerbloreRowan.BENCH_MULTILOC && o.getX() == 3294 && o.getY() == 3568) bench = o;
        require(bench != null, "workbench multiloc 127675 at 3294,3568");
        f.move(3295, 3568, 0); f.frames.clear();

        // Before the introduction: the workbench sends you to Granny Rowan.
        f.objectClick(bench, 1, Native950HerbloreRowan.BENCH_T3); f.run(2);
        require(f.dialogue() == 1184 && f.text(1184, 10) != null && f.text(1184, 10).contains("Over here, dearie!"), "workbench before the introduction: Granny Rowan calls you over, got " + f.text(1184, 10));
        finish(f);
        // Introduction (Transcript:Granny Rowan) - any option starts it.
        f.approachNpc(t3); f.npcClick(t3, 5); f.run(2);
        require(f.dialogue() == 1191, "Prepare potions before the introduction opens the introduction (player page)");
        finish(f);
        require(Native950HerbloreRowan.stage(p) == Native950HerbloreRowan.MET, "first conversation: met");
        f.talk(t3);
        require(f.dialogue() == 1184 && f.text(1184, 10).contains("Have you spoken to little Sofia, yet?"), "second conversation: the return visit");
        finish(f);
        require(Native950HerbloreRowan.introduced(p), "introduction complete");
        f = f.relog("herb15b"); p = f.player;
        require(Native950HerbloreRowan.introduced(p), "the introduction survives a relog (feature tag 355)");
        fort(p, 3);
        Native950BossHooks.populateRegion(region);

        // Prepare potions: no materials -> Overload (3) (unfinished) selected.
        f.level(Skills.HERBLORE, 99); f.clearInventory();
        f.approachNpc(t3); f.npcClick(t3, 5); f.run(2);
        require(f.dialogue() == 1191, "Prepare potions: player line"); f.cont(); f.run(1);
        require(f.dialogue() == 1184 && f.text(1184, 10).contains("I won't be able to take them back afterwards"), "Granny Rowan's warning"); f.cont(); f.run(1);
        require(f.dialogue() == 1188, "Would you like to continue?"); f.choose(1); f.run(2);
        Native950ProductionMenu m = menu(f);
        require(m.isNativeOpen() && m.currentCategoryId() == 5526 && m.selectedDisplayId() == 55953 && m.maximumQuantity() == 0,
                "native Make-X root 5524: Overload (3) (unfinished) selected without materials, category " + m.currentCategoryId() + " display " + m.selectedDisplayId());
        f.closeModal(); m.close(); f.run(1);

        // With noted ingredients for two overloads: two stackable unfinished overloads, no XP.
        int[] notedExtremes = {26613, 26617, 26621, 26625, 26629, 55327, 270};
        for (int id : notedExtremes) f.give(id, 2);
        f.give(15309, 1); // an unnoted extreme stays: "only utilise noted items"
        double xp = f.xp(Skills.HERBLORE);
        f.npcClick(t3, 5); f.run(2); f.cont(); f.run(1); f.cont(); f.run(1); f.choose(1); f.run(2);
        m = menu(f);
        require(m.isNativeOpen() && m.selectedDisplayId() == 55953 && m.maximumQuantity() == 2, "two noted sets: maximum 2, got " + m.maximumQuantity());
        f.response(1370, 30); f.run(2);
        require(f.amount(55953) == 2 && f.amount(26613) == 0 && f.amount(270) == 0 && f.amount(15309) == 1, "two Overload (3) (unfinished) from the noted sets; the unnoted extreme kept");
        require(f.xp(Skills.HERBLORE) == xp, "preparation gives no experience");
        require(f.dialogue() == 1184 && f.text(1184, 10).contains("Here you go!"), "Here you go!");
        finish(f);
        // Level gate (boostable): elder overload needs 106.
        f.give(33211, 1); f.give(48963, 1); f.give(21625, 1);
        require(Native950HerbloreRowan.refusal(p, 55957) != null && Native950HerbloreRowan.sets(p, 55957) == 1, "elder overload (unfinished) needs 106 Herblore");
        f.player.getSkills().setLevelWithoutRefresh(Skills.HERBLORE, 106);
        require(Native950HerbloreRowan.refusal(p, 55957) == null, "a boost to 106 qualifies (skill1boostable = Yes)");
        f.level(Skills.HERBLORE, 99);
        f.player.getInventory().items.set(f.slot(33211), null); f.player.getInventory().items.set(f.slot(48963), null); f.player.getInventory().items.set(f.slot(21625), null);

        // Workbench Mix potions: Overload (3) (unfinished) -> Overload (3), 1,000 XP; amulet/factory have no effect.
        f.player.getInventory().items.set(f.slot(15309), null);
        wear(p, Equipment.SLOT_AMULET, Native950HerbloreAmulet.NEW);
        for (int i = 0; i < 3; i++) wear(p, Native950HerbloreFactory.SLOTS[i], Native950HerbloreFactory.ITEMS[i]);
        Native950HerbloreFactory.rolls = () -> 0; Native950HerbloreAmulet.rolls = () -> 0;
        f.move(3295, 3568, 0); xp = f.xp(Skills.HERBLORE);
        f.objectClick(bench, 1, Native950HerbloreRowan.BENCH_T3); f.run(2);
        m = menu(f);
        require(m.isNativeOpen() && m.selectedDisplayId() == 55959 && m.currentCategoryId() == 6843, "workbench Mix potions: the finishing proxy 55959 in Potions, got " + m.selectedDisplayId());
        f.button(1371, 20, 1, 0, -1); f.response(1370, 30); f.run(4);
        require(f.amount(15333) == 1 && f.amount(15332) == 0 && f.amount(55953) == 1, "one Overload (3) finished at the workbench (three-dose: amulet and outfit have no effect)");
        require(Math.abs(f.xp(Skills.HERBLORE) - xp - 1000) < 1e-6, "the usual 1,000 Herblore XP, got " + (f.xp(Skills.HERBLORE) - xp));
        Item amulet = p.getEquipment().getItem(Equipment.SLOT_AMULET);
        require(amulet != null && amulet.getId() == Native950HerbloreAmulet.NEW, "the botanist's amulet keeps its charges");
        wear(p, Equipment.SLOT_AMULET, -1);
        for (int i = 0; i < 3; i++) wear(p, Native950HerbloreFactory.SLOTS[i], -1);
        Native950HerbloreFactory.rolls = () -> 9999; Native950HerbloreAmulet.rolls = () -> 9999;
        // Away from the workbench the finishing row refuses.
        Native950Production.Recipe finishing = null;
        for (Native950Production.Recipe r : Native950Production.recipes()) if (Native950HerbloreSkills15.bench(r) && !Native950HerbloreSkills11P2.batch(r) && r.produced()[0].getId() == 15333) finishing = r;
        f.move(3222, 3218, 0);
        require(finishing.refusal(p) != null && finishing.refusal(p).contains("botanist's workbench"), "away from the workbench the finishing row refuses: " + finishing.refusal(p));
        require(!p.getActionManager().setAction(new Native950ProductionAction(finishing, 1)) || f.amount(55953) == 1, "no finishing away from the workbench");
        f.run(3);
        require(f.amount(55953) == 1, "the unfinished overload is kept");
        // Master cape batch at the workbench: 4 unfinished -> 5 overloads, 4,000 XP.
        f.move(3295, 3568, 0); f.clearInventory(); f.give(55953, 4); f.level(Skills.HERBLORE, 120);
        wear(p, Equipment.SLOT_CAPE, Native950HerbloreSkills11P2.HERBLORE_MASTER_CAPE); xp = f.xp(Skills.HERBLORE);
        Native950Production.Recipe batch = null;
        for (Native950Production.Recipe r : Native950Production.recipes()) if (Native950HerbloreSkills15.bench(r) && Native950HerbloreSkills11P2.batch(r) && r.produced()[0].getId() == 15333) batch = r;
        require(batch != null && batch.refusal(p) == null && batch.produced()[0].getAmount() == 5 && batch.consumed()[0].getAmount() == 4, "workbench overload batch: 5 from 4");
        require(p.getActionManager().setAction(new Native950ProductionAction(batch, 1)), "batch starts at the workbench");
        f.run(12);
        require(f.amount(15333) == 5 && f.amount(55953) == 0 && Math.abs(f.xp(Skills.HERBLORE) - xp - 4000) < 1e-6, "5 overloads for 4,000 XP from 4 unfinished");
        wear(p, Equipment.SLOT_CAPE, -1);
        // Take vials (tier 2+): the amount prompt, then that many vials of water.
        f.clearInventory(); f.frames.clear();
        f.objectClick(bench, 2, Native950HerbloreRowan.BENCH_T3); f.run(2);
        require(f.opened(1477, 750, 1418) && f.opened(1418, 2, 1469), "Take vials: the amount prompt 1418/1469");
        f.count(5); f.run(2);
        require(f.amount(227) == 5, "Take vials 5: five vials of water, got " + f.amount(227));
        fort(p, 1); f.clearInventory();
        f.objectClick(bench, 2, Native950HerbloreRowan.BENCH_T1); f.run(2);
        require(f.amount(227) == 0, "tier 1 workbench has no Take vials");
        fort(p, 3);
        // Decant on the tier 3 form is the Herblore decanting service.
        require(Native950HerbloreSkills11.handlesNpc(t3, 3) && Native950HerbloreSkills11.handlesNpc(t2, 3), "Decant on the tier 2/3 forms");
        // Trade (tier 2+): Granny Rowan's Supplies, store 3550.
        fort(p, 2); f.clearInventory(); f.approachNpc(t2); f.npcClick(t2, 4); f.run(2);
        com.rs.game.player.content.shops.ShopViewer shop = Native950ShopUi.viewing(p);
        require(shop != null && Native950Shops.shopId(Native950HerbloreRowan.GRANNY_T2) == 3550 && Native950Shops.shopId(Native950HerbloreRowan.GRANNY_T3) == 3550, "tier 2 Trade opens Granny Rowan's Supplies (store 3550)");
        p.closeInterfaces(); f.drain(); f.run(2);
        require(Native950ShopUi.viewing(p) == null && !Native950InventionScreens.isOpen(p, Native950OptionSelector.FACE), "the store closes");
        fort(p, 3);
        // Decant: the retail "Select an option" window (720) with Combine jellyfish (Transcript:Granny Rowan).
        f.clearInventory(); f.give(42260, 1); f.give(42262, 2); f.run(3);
        f.approachNpc(t3); f.npcClick(t3, 3); f.run(2);
        require(Native950OptionSelector.isOpen(p), "Granny Rowan's Decant opens the 720 Decanting Options window");
        f.response(Native950OptionSelector.FACE, Native950OptionSelector.BUTTONS[4]); f.run(2);
        require(f.amount(42258) == 1 && f.amount(42262) == 1 && f.amount(42260) == 0, "Combine jellyfish: 2/3 + 1/3 + 1/3 -> one whole + 1/3");
        require(f.dialogue() == 1184 && f.text(1184, 10).contains("There you go."), "Granny Rowan: There you go.");
        finish(f);
        f.clearInventory();
        return f;
    }

    // ------------------------------------------------------------------ recipes without a cache production record

    private static void extras(Native950QuestTestFixture f) {
        f.move(3222, 3218, 0); f.clearInventory(); f.level(Skills.HERBLORE, 31);
        f.give(Native950HerbloreSkills15.SIEVE, 1); f.give(Native950HerbloreSkills15.ANCHOVY_PASTE, 8); f.give(229, 1); f.run(3);
        f.useItemOnItem(Native950HerbloreSkills15.SIEVE, Native950HerbloreSkills15.ANCHOVY_PASTE); f.run(2);
        require(f.amount(Native950HerbloreSkills15.ANCHOVY_OIL) == 1 && f.amount(Native950HerbloreSkills15.ANCHOVY_PASTE) == 0 && f.amount(229) == 0 && f.amount(Native950HerbloreSkills15.SIEVE) == 1,
                "sieve on 8 anchovy paste with a vial: anchovy oil (no skill)");
        f.give(2462, 1); f.run(3);
        double xp = f.xp(Skills.HERBLORE);
        f.useItemOnItem(2462, Native950HerbloreSkills15.ANCHOVY_OIL); f.run(3);
        require(f.amount(Native950HerbloreSkills15.IMP_REPELLENT) == 1 && f.amount(2462) == 0 && Math.abs(f.xp(Skills.HERBLORE) - xp - 5) < 1e-6,
                "red flowers on anchovy oil: imp repellent, 5 Herblore XP, no Make-X window");
        f.give(Native950HerbloreSkills15.DRIED_THISTLE, 1); f.give(233, 1); f.run(3);
        f.itemOption(f.slot(Native950HerbloreSkills15.DRIED_THISTLE), 1); f.run(2);
        require(f.amount(Native950HerbloreSkills15.GROUND_THISTLE) == 1 && f.amount(Native950HerbloreSkills15.DRIED_THISTLE) == 0, "dried thistle Grind: ground thistle");
        f.give(Native950HerbloreSkills15.RANARR_UNFINISHED, 1); f.run(3);
        xp = f.xp(Skills.HERBLORE);
        f.useItemOnItem(Native950HerbloreSkills15.GROUND_THISTLE, Native950HerbloreSkills15.RANARR_UNFINISHED); f.run(4);
        require(f.amount(Native950HerbloreSkills15.TROLL_POTION) == 1 && Math.abs(f.xp(Skills.HERBLORE) - xp - 77.5) < 1e-6, "troll potion: 77.5 Herblore XP at level 31");
        f.clearInventory();
    }

    // ------------------------------------------------------------------ Zahur

    private static void zahur(Native950QuestTestFixture f) throws Exception {
        f.move(3222, 3218, 0);
        NPC zahur = NPC.createNative950Diagnostic(Native950HerbloreDecanting.ZAHUR, new WorldTile(3222, 3220, 0));
        World.addNative950Npc(zahur); World.updateEntityRegion(zahur);
        try {
            f.clearInventory(); f.level(Skills.HERBLORE, 1);
            f.give(199, 1); f.give(201, 1); f.give(203, 1); f.give(995, 400);
            double xp = f.xp(Skills.HERBLORE);
            f.talk(zahur);
            require(f.dialogue() == 1184 && f.text(1184, 10).contains("200 coins per herb"), "Zahur's greeting");
            f.cont(); f.run(1); f.cont(); f.run(1);
            require(f.dialogue() == 1188, "Select an Option");
            f.choose(1); f.run(2);
            require(f.amount(995) == 0 && f.amount(249) + f.amount(251) + f.amount(253) == 2 && f.amount(199) + f.amount(201) + f.amount(203) == 1, "400 coins clean two of three herbs");
            require(f.said("You can not afford that."), "red refusal for the herb beyond the coins");
            require(f.dialogue() == 1184 && f.text(1184, 10).contains("You don't have enough coins to clean any more herbs."), "Zahur: not enough coins");
            require(f.xp(Skills.HERBLORE) == xp, "Zahur's cleaning gives no experience");
            finish(f);
            // One herb used on Zahur.
            f.give(995, 200);
            int grimy = f.amount(199) > 0 ? 199 : f.amount(201) > 0 ? 201 : 203;
            f.useItemOnNpc(grimy, zahur); f.run(3);
            require(f.amount(grimy) == 0 && f.amount(995) == 0, "a grimy herb used on Zahur is cleaned for 200 coins");
            // Clean all with enough coins.
            f.give(199, 2); f.give(995, 1000);
            f.talk(zahur); f.cont(); f.run(1); f.cont(); f.run(1); f.choose(1); f.run(2);
            require(f.amount(199) == 0 && f.amount(995) == 600 && f.text(1184, 10).contains("that's all the herbs in your inventory cleaned"), "clean all: every herb, 200 each");
            finish(f);
            // Decanting through the conversation, Zahur's reply as his chathead.
            f.clearInventory(); f.give(2428, 1); f.give(995, 1000);
            f.talk(zahur); f.cont(); f.run(1); f.cont(); f.run(1); f.choose(2); f.run(1);
            require(f.dialogue() == 1191, "Please decant my potions."); f.cont(); f.run(1);
            require(f.dialogue() == 1184 && f.text(1184, 10).contains("1-, 2- or 3-dose"), "dose question"); f.cont(); f.run(1);
            f.choose(1); f.run(1); f.cont(); f.run(2);
            require(f.amount(2428) == 0 && f.amount(125) == 4, "an attack potion (4) decanted to four 1-dose, got " + f.amount(125));
            require(f.dialogue() == 1184 && f.text(1184, 10).contains("There you go, enjoy."), "Zahur's reply on his chathead");
            finish(f);
            // Bob Barter (herbs): "Tell me what I can do with empty vials?" -> "Throw the vial away." (drinking setting 41563).
            NPC bob = NPC.createNative950Diagnostic(Native950HerbloreDecanting.BOB_BARTER, new WorldTile(3224, 3218, 0));
            World.addNative950Npc(bob); World.updateEntityRegion(bob);
            try {
                f.clearInventory(); Native950GameSettings.set(f.player, Native950HerbloreSkills15.DISCARD_DRUNK_VIALS, 0);
                f.talk(bob);
                for (int i = 0; i < 4; i++) { f.cont(); f.run(1); }
                require(f.dialogue() == 1188, "Bob: Select an Option"); f.choose(2); f.run(1);
                require(f.dialogue() == 1188, "Bob: Can you..."); f.choose(4); f.run(1);
                f.cont(); f.run(1); f.cont(); f.run(1);
                require(f.dialogue() == 1188, "When finishing the last dose, what would you like to do?"); f.choose(2); f.run(2);
                require(Native950GameSettings.get(f.player, Native950HerbloreSkills15.DISCARD_DRUNK_VIALS) == 1 && f.said("You will no longer receive an empty vial when finishing the last dose of a potion."),
                        "Throw the vial away sets the drinking vial setting");
                f.give(125, 1); f.run(3); f.itemOption(f.slot(125), 1); f.run(3);
                require(f.amount(125) == 0 && f.amount(229) == 0, "the last dose leaves no empty vial");
                Native950GameSettings.set(f.player, Native950HerbloreSkills15.DISCARD_DRUNK_VIALS, 0);
            } finally { World.removeNative950Npc(bob); }
        } finally { World.removeNative950Npc(zahur); }
    }
}
