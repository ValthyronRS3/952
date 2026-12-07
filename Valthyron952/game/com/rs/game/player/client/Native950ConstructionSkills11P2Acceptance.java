package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 Construction acceptance (pass 2), headless against the read-only 950 cache and the real 950 map, with real
 * encrypted client input through {@link Native950QuestTestFixture} (ISAAC both ways, the real {@link Native950Interactions}
 * router) and real ticks. Fails on master f15ca7d: the fort amenity multilocs resolve to nothing there, the Construction
 * cape has no seller or perk, and the fort buildings give none of the benefits below.
 */
public final class Native950ConstructionSkills11P2Acceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS Construction skills11 pass 2: " + checks + " checks.");
    }

    private static void run() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("constructionp2", new WorldTile(3286, 3553, 0));
        try {
            amenities(f);
            cape(f);
            capePerks(f);
            townHall(f);
            kitchen(f);
            workroom(f);
            grove(f);
            fortNpcs(f);
            commandCentre(f);
            masterOutfit(f);
            plankBox(f);
            sweep();
        } finally { f.close(); }
    }

    // ------------------------------------------------------------------ helpers

    static void require(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    static WorldObject object(int id, int x, int y) {
        Region r = World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
        for (int i = 0; i < 200 && r.getLoadMapStage() != 2; i++) try { Thread.sleep(50); } catch (InterruptedException e) { break; }
        for (WorldObject o : r.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == 0) return o;
        throw new AssertionError("map object " + id + " @" + x + "," + y + " not in the 950 map");
    }

    /** Sets the player's fort to the given building tiers and publishes the varbits (as the login does). */
    static void fort(Player p, String site, int tier) {
        Native950ConstructionFort.State s = Native950ConstructionFort.state(p);
        if (tier == 0) s.built.remove(site); else s.built.put(site, tier);
        Native950ConstructionFort.save(p, s);
        Native950ConstructionFort.publish(p);
        Native950ConstructionFortAmenities.publish(p);
    }

    static Object field(Object owner, String name) throws Exception {
        Field fl = owner.getClass().getDeclaredField(name); fl.setAccessible(true); return fl.get(owner);
    }
    static boolean forgeOpen(Native950QuestTestFixture f) throws Exception { return ((Native950ForgeUi) field(f.input, "forgeUi")).isOpen(); }
    static boolean menuOpen(Native950QuestTestFixture f) throws Exception { return ((Native950ProductionMenu) field(f.input, "productionMenu")).isOpen(); }
    static void closeAll(Native950QuestTestFixture f) {
        f.input.walking(); f.player.getActionManager().forceStop(); f.player.getInterfaceManager().closeScreenInterface(); f.run(1); f.frames.clear();
    }

    /** An encrypted click on the multiloc as the client sends it (the drawn child id), after standing beside it. */
    static void click(Native950QuestTestFixture f, WorldObject base, int option, int drawn) {
        WorldObject view = Native950ConstructionFortAmenities.view(f.player, base, drawn);
        require(view != null, "multiloc " + base.getId() + " draws " + drawn + " for this player");
        f.approach(view);
        f.frames.clear();
        f.objectClick(base, option, drawn);
        f.run(3);
    }

    // ------------------------------------------------------------------ shared capability: fort amenity multilocs

    private static void amenities(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        WorldObject anvil = object(125049, 3280, 3560), forge = object(125050, 3283, 3561), furnace = object(125048, 3277, 3558);
        WorldObject discover = object(125044, 3277, 3555), arch = object(125046, 3277, 3550), chest = object(125239, 3283, 3555);
        WorldObject hallChest = object(125023, 3299, 3567), kitchenRange = object(125195, 3317, 3570), kitchenChest = object(125198, 3316, 3572);
        WorldObject rangerChest = object(125720, 3290, 3536), wheel = object(125721, 3290, 3535);

        // Unbuilt: the Workshop anvil draws nothing, so the client's 125135 click cannot resolve.
        fort(p, "workshop", 0);
        require(Native950ConstructionFortAmenities.drawn(p, anvil) == -1, "unbuilt Workshop: the anvil multiloc draws nothing");
        require(Native950ConstructionFortAmenities.view(p, anvil, 125135) == null, "unbuilt Workshop: an anvil click resolves to nothing");
        require(Native950ConstructionFortAmenities.drawn(p, hallChest) == 125039, "unbuilt Town Hall: its chest spot is mud (125039)");

        fort(p, "workshop", 1);
        require(p.getVarsManager().getBitValue(52502) == 1, "Workshop tier 1 varbit");
        require(Native950ConstructionFortAmenities.drawn(p, anvil) == 125135 && Native950ConstructionFortAmenities.drawn(p, forge) == 125136
                && Native950ConstructionFortAmenities.drawn(p, furnace) == 125137 && Native950ConstructionFortAmenities.drawn(p, discover) == 125056
                && Native950ConstructionFortAmenities.drawn(p, arch) == 125133, "Workshop tier 1 draws anvil 125135, forge 125136, furnace 125137, inventor's 125056, archaeologist's 125133");
        require(p.getVarsManager().getBitValue(Native950ConstructionFortAmenities.STORAGE_VARBIT) == 1, "Workshop tier 1 shows the material storage container");
        WorldObject v1 = Native950ConstructionFortAmenities.view(p, anvil, 125135), v2 = Native950ConstructionFortAmenities.view(p, anvil, 125135);
        require(v1 == v2 && v1.getId() == 125135 && v1.getX() == anvil.getX() && v1.getRotation() == anvil.getRotation(), "a stable per-player view at the multiloc's tile");
        require(Native950Mining.current(v1) && Native950Woodcutting.current(v1), "the view passes the map-identity checks while drawn");
        require(Native950Smithing.isStation(v1) && Native950Smelting.isFurnace(Native950ConstructionFortAmenities.view(p, furnace, 125137)),
                "Smithing/Smelting accept the views unchanged");

        // Anvil "Smith" (encrypted, clicked id = the drawn child) opens the smithing interface.
        closeAll(f);
        click(f, anvil, 1, 125135);
        require(forgeOpen(f), "Workshop anvil: Smith opens the smithing interface through the existing Smithing handler");
        closeAll(f);
        click(f, forge, 4, 125136);
        require(forgeOpen(f), "Workshop forge: Open smithing interface");
        closeAll(f);
        click(f, furnace, 1, 125137);
        require(forgeOpen(f), "Workshop furnace: Smelt opens the smelting interface");
        closeAll(f);
        click(f, discover, 1, 125056);
        require(f.said("You need level 80"), "Workshop inventor's workbench reaches the Invention handler (its own 80/80/80 gate)");
        closeAll(f);
        click(f, chest, 2, 125115);
        require(f.input.snapshot().bankOpen, "Workshop bank chest: Use opens the bank");
        closeAll(f);
        // Town Hall chest: mud until the Town Hall is built; then a bank chest.
        f.approach(hallChest); f.frames.clear();
        f.objectClick(hallChest, 2, 125115); f.run(3);
        require(!f.input.snapshot().bankOpen, "unbuilt Town Hall: the chest click is refused");
        closeAll(f);
        fort(p, "townhall", 1);
        click(f, hallChest, 2, 125115);
        require(f.input.snapshot().bankOpen, "Town Hall tier 1: Access to a bank chest");
        closeAll(f);
        fort(p, "kitchen", 1);
        require(Native950ConstructionFortAmenities.drawn(p, kitchenRange) == 125205 && Native950ConstructionFortAmenities.drawn(p, kitchenChest) == 134035,
                "Kitchen tier 1: range 125205 and bank chest 134035");
        f.give(317, 1);
        click(f, kitchenRange, 1, 125205);
        require(menuOpen(f), "Kitchen range: Cook-at opens the cooking choices");
        closeAll(f);
        f.clearInventory();
        fort(p, "ranger", 1);
        require(Native950ConstructionFortAmenities.drawn(p, rangerChest) == 134035 && Native950ConstructionFortAmenities.drawn(p, wheel) == 125722,
                "Ranger's Workroom tier 1: bank chest and spinning wheel");
        click(f, rangerChest, 2, 134035);
        require(f.input.snapshot().bankOpen, "Ranger's Workroom bank chest opens the bank");
        closeAll(f);
        // Unbuilding (test seam) hides it again: the old view no longer passes the identity check.
        fort(p, "workshop", 0);
        require(!Native950Mining.current(v1) && Native950ConstructionFortAmenities.view(p, anvil, 125135) == null, "a view dies with its building");
        fort(p, "workshop", 1);
    }

    // ------------------------------------------------------------------ Construction cape

    private static void cape(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        for (int id : Native950ConstructionCape.FAMILY) require(Native950ConstructionCape.verified(id), "cape " + id + " is a Construction cape (param 277) with a 99/120 requirement");
        require(!Native950ConstructionCape.verified(10654), "10654 (lookalike) is not a perk cape");
        closeAll(f); f.clearInventory();
        // Seller: the estate agents' shop lists the cape at 99 only.
        f.level(Skills.CONSTRUCTION, 98);
        java.util.List<String> labels = new java.util.ArrayList<>(); java.util.List<Runnable> actions = new java.util.ArrayList<>();
        Native950ConstructionCape.rows(p, labels, actions);
        require(labels.isEmpty(), "level 98: no cape for sale");
        f.level(Skills.CONSTRUCTION, 99);
        labels.clear(); actions.clear(); Native950ConstructionCape.rows(p, labels, actions);
        require(labels.size() == 1 && labels.get(0).equals("Construction cape and hood (99,000 coins)"), "level 99: cape and hood for 99,000 " + labels);
        for (int s = 0; s < Skills.SKILL_NAME.length; s++) if (s != Skills.CONSTRUCTION) f.level(s, 1);
        f.give(995, 200000);
        actions.get(0).run();
        require(f.amount(9789) == 1 && f.amount(9791) == 1 && f.amount(995) == 101000, "bought Construction cape + hood for exactly 99,000");
        f.clearInventory();
        p.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(Native950ConstructionCape.RING_OF_CHAROS_A, 1));
        f.level(Skills.MINING, 99);
        f.give(995, 92000);
        require(Native950ConstructionCape.buyCape(p) && f.amount(9790) == 1 && f.amount(995) == 0, "ring of charos (a): 92,000, and a second 99 gives the trimmed cape (9790)");
        p.getEquipment().getItems().set(Equipment.SLOT_RING, null);
        f.level(Skills.MINING, 1);
        f.clearInventory();
        require(!Native950ConstructionCape.buyMaster(p), "the master cape needs 120 Construction");
        p.getSkills().setXpWithoutRefresh(Skills.CONSTRUCTION, 104273167); p.getSkills().setLevelWithoutRefresh(Skills.CONSTRUCTION, 99);
        f.give(995, 120000);
        require(Native950ConstructionCape.buyMaster(p) && f.amount(31275) == 1 && f.amount(995) == 0, "120 Construction: master cape for 120,000");
        f.clearInventory();
    }

    static void wear(Player p, int cape) { p.getEquipment().getItems().set(Equipment.SLOT_CAPE, cape < 0 ? null : new Item(cape, 1)); }
    static void constructionXp(Player p, int level) {
        p.getSkills().setXpWithoutRefresh(Skills.CONSTRUCTION, level >= 120 ? 104273167 : Skills.getXPForLevel(Skills.CONSTRUCTION, level));
        p.getSkills().setLevelWithoutRefresh(Skills.CONSTRUCTION, Math.min(level, 120));
    }

    private static void capePerks(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        closeAll(f); f.clearInventory();
        constructionXp(p, 99);
        wear(p, -1);
        require(Native950ConstructionCape.saveChance(p) == 0, "no cape, no plank save");
        wear(p, 9789);
        require(Native950ConstructionCape.saveChance(p) == 5 && !Native950ConstructionCape.wearingMaster(p), "Construction cape: 5% plank save");
        // Construction Contracts: a pinned roll below 5 saves exactly one plank of the piece.
        Native950ConstructionCape.rolls = n -> 4;
        require(Native950ConstructionContracts.assign(p, "aggie"), "a contract for Aggie");
        Native950ConstructionContracts.State s = Native950ConstructionContracts.state(p);
        int spot = s.spots()[0];
        Native950ConstructionContracts.Spot sp = Native950ConstructionContracts.spot(spot);
        Native950ConstructionContracts.Furniture fu = Native950ConstructionContracts.FURNITURE.get(sp.furniture);
        WorldObject o = new WorldObject(spot, 10, 0, sp.x, sp.y, sp.plane);
        f.give(2347, 1); f.give(8794, 1); f.give(8782, fu.planks); f.give(4824, fu.nails);
        for (int[] x : fu.extras) f.give(x[0] < 0 ? 2361 : x[0], x[1]);
        f.frames.clear();
        require(Native950ConstructionContracts.complete(p, o, Native950ConstructionContracts.TIERS[3], 4824, fu.nails), "piece repaired");
        require(f.amount(8782) == 1, "cape saved one mahogany plank of " + fu.planks + ", left " + f.amount(8782));
        f.run(1);
        require(f.said(Native950ConstructionCape.SAVE_MESSAGE), "'Your skillcape allows you to save a plank.' " + f.messages());
        // A roll of 5 (not below 5) saves nothing.
        Native950ConstructionCape.rolls = n -> 5;
        int spot2 = s.spots()[1];
        Native950ConstructionContracts.Spot sp2 = Native950ConstructionContracts.spot(spot2);
        Native950ConstructionContracts.Furniture fu2 = Native950ConstructionContracts.FURNITURE.get(sp2.furniture);
        f.clearInventory(); f.give(2347, 1); f.give(8794, 1); f.give(8782, fu2.planks); f.give(4824, fu2.nails);
        for (int[] x : fu2.extras) f.give(x[0] < 0 ? 2361 : x[0], x[1]);
        require(Native950ConstructionContracts.complete(p, new WorldObject(spot2, 10, 0, sp2.x, sp2.y, sp2.plane), Native950ConstructionContracts.TIERS[3], 4824, fu2.nails)
                && f.amount(8782) == 0, "roll 5 of 100: no save at 5%");
        // Master cape: 7%.
        constructionXp(p, 120); wear(p, 31275);
        require(Native950ConstructionCape.saveChance(p) == 7 && Native950ConstructionCape.wearingMaster(p), "Construction master cape: 7% plank save");
        Native950ConstructionCape.rolls = n -> 6;
        require(Native950ConstructionCape.savesPlank(p), "master cape: roll 6 saves (7%)");
        // Furniture workbench: one plank back per piece.
        Native950ConstructionTables.Row chair = null;
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows())
            if (r.family == Native950ConstructionTables.Family.FURNITURE && r.plank == 960 && r.level <= 99) { chair = r; break; }
        require(chair != null, "a plank furniture row");
        f.clearInventory();
        for (Item in : chair.recipe.consumed()) f.give(in.getId(), in.getAmount() * 3);
        int planksBefore = f.amount(960);
        Native950ConstructionAction build = new Native950ConstructionAction(chair, 1);
        require(build.complete(p), "workbench piece built (" + chair.name + ")");
        int used = 0; for (Item in : chair.recipe.consumed()) if (in.getId() == 960) used = in.getAmount();
        require(f.amount(960) == planksBefore - used + 1, "workbench: the master cape returned one plank of " + used);
        // Master cape: planks in 1 tick instead of 2 (sawmill "Cut plank").
        Native950ConstructionTables.Row plank = null;
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows())
            if (r.family == Native950ConstructionTables.Family.PLANK && r.ticks == 2) { plank = r; break; }
        require(plank != null, "a 2-tick plank row");
        Native950ConstructionAction mill = new Native950ConstructionAction(plank, 1);
        require(mill.delay(p) == Native950Skilling.cadence(1), "master cape: " + plank.name + " in 1 tick");
        wear(p, 9789); constructionXp(p, 99);
        require(mill.delay(p) == Native950Skilling.cadence(2), "Construction cape (not master): still 2 ticks");
        wear(p, -1);
        Native950ConstructionCape.rolls = com.rs.utils.Utils::random;
        Native950FeatureState.put(p, Native950ConstructionContracts.TAG, null); Native950ConstructionContracts.forget(p);
        f.clearInventory();
    }

    // ------------------------------------------------------------------ Town Hall: rested experience

    private static void townHall(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        fort(p, "townhall", 0);
        Native950FeatureState.put(p, Native950ConstructionFortBenefits.TAG, null); Native950ConstructionFortBenefits.forget(p);
        long now = 10_000_000_000L;
        Native950ConstructionFortBenefits.rested(p).loggedOut = now - 2 * 3_600_000L;
        Native950ConstructionFortBenefits.login(p, now);
        require(Native950ConstructionFortBenefits.rested(p).points() == 0, "no Town Hall: no rested experience");
        fort(p, "townhall", 1);
        Native950ConstructionFortBenefits.logout(p, now);
        Native950ConstructionFortBenefits.login(p, now + 2 * 3_600_000L + 14 * 60_000L);
        require(Native950ConstructionFortBenefits.rested(p).points() == 8, "2 h 14 min logged out = 8 rested (1 per 15 min), got " + Native950ConstructionFortBenefits.rested(p).points());
        Native950ConstructionFortBenefits.logout(p, now);
        Native950ConstructionFortBenefits.login(p, now + 1000L * 3_600_000L);
        require(Native950ConstructionFortBenefits.rested(p).points() == 500, "tier 1 cap 500");
        fort(p, "townhall", 3);
        Native950ConstructionFortBenefits.logout(p, now);
        Native950ConstructionFortBenefits.login(p, now + 1000L * 3_600_000L);
        require(Native950ConstructionFortBenefits.rested(p).points() == 1500, "tier 3 cap 1,500");
        // Skilling in the fort: 1 per tier per 3 minutes (300 ticks) - tier 2 here.
        fort(p, "townhall", 2);
        Native950ConstructionFortBenefits.Rested r = Native950ConstructionFortBenefits.rested(p);
        r.points = 0; r.skilling = 0; r.lastTotal = -1;
        f.move(3300, 3550, 0);
        require(Native950ConstructionFortBenefits.inFort(p), "3300,3550 is inside the fort");
        for (int t = 0; t < 301; t++) { p.getSkills().addXp(Skills.AGILITY, 1); Native950ConstructionFortBenefits.tick(p); }
        require(r.points() == 2, "tier 2: 3 minutes skilling in the fort = 2 rested, got " + r.points());
        for (int t = 0; t < 400; t++) Native950ConstructionFortBenefits.tick(p);
        require(r.points() == 2, "idle in the fort earns nothing");
        // Aster: RS/100 rounded down to 0.1, all at once.
        r.points = 500;
        f.level(Skills.MINING, 50);
        double star = Native950ConstructionFortBenefits.smallStar(p, Skills.MINING);
        require(star == Math.floor(Native950XpLamps.reward(Skills.MINING, 50, 0) * 1.2 * 10 + 1e-6) / 10.0, "small star = small lamp x 1.2");
        double before = Native950InventionBonusXp.pool(p, Skills.MINING);
        require(Native950ConstructionFortBenefits.tradeIn(p, Skills.MINING), "trade in");
        double expected = Math.floor(500 * star / 100.0 * 10 + 1e-6) / 10.0;
        require(Math.abs(Native950InventionBonusXp.pool(p, Skills.MINING) - before - expected) < 0.05 && r.points() == 0,
                "500 rested = 5 small stars = " + expected + " bonus Mining XP; rested reset to 0");
        require(Math.abs(expected - 5 * star) < 0.11, "the wiki example: 500 rested is worth 5 small prismatic fallen stars");
        // Save round trip (tag 138).
        r.points = 777; Native950ConstructionFortBenefits.save(p, r);
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        Native950FeatureState.stored(p).encode(new java.io.DataOutputStream(bytes));
        Native950FeatureState back = Native950FeatureState.decodeSaved(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        require(back.get(Native950ConstructionFortBenefits.TAG) != null, "tag 138 saved");
        require(!Native950ConstructionFortBenefits.validSaved(new byte[] { 9 }), "a corrupt tag 138 is rejected alone");
        Native950ConstructionFortBenefits.forget(p);
        back.restore(p);
        require(Native950ConstructionFortBenefits.rested(p).points() == 777, "rested experience survives a save");
        f.level(Skills.MINING, 1);
    }

    // ------------------------------------------------------------------ Kitchen

    private static void kitchen(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        WorldObject range = Native950ConstructionFortAmenities.view(p, object(125195, 3317, 3570), 125205);
        fort(p, "kitchen", 1);
        range = Native950ConstructionFortAmenities.view(p, object(125195, 3317, 3570), 125205);
        require(range != null, "kitchen range view");
        Native950CookingTable.Row shrimp = Native950CookingTable.forRaw(317).get(0);
        f.level(Skills.COOKING, 1);
        f.move(3316, 3569, 0);
        require(Native950ConstructionFortBenefits.inKitchen(p), "3316,3569 is inside the Kitchen");
        double base = Native950Cooking.baseExperience(range, shrimp);
        double t1 = Native950Cooking.experience(p, range, shrimp);
        Native950Cooking.Journey j = new Native950Cooking.Journey(range, 317, 1);
        double burn1 = j.burnChance(p);
        fort(p, "kitchen", 2);
        // SKILLS15 cooking: the wiki applies the 3% to the chart's low/high values with integer rounding (Cooking, "Preventing burning"), not to the final chance
        require(Math.abs(j.burnChance(p) - Native950CookingTable.burnChance(shrimp, 1, Native950CookingTable.kind(range), false, false, true)) < 1e-9 && j.burnChance(p) < burn1 && burn1 > 0, "Kitchen tier 2: 3% reduced chance to burn (" + burn1 + " -> " + j.burnChance(p) + ")");
        require(Native950Cooking.experience(p, range, shrimp) == t1, "tier 2: no XP bonus");
        fort(p, "kitchen", 3);
        require(Math.abs(Native950Cooking.experience(p, range, shrimp) - t1 * 1.05) < 1e-9, "Kitchen tier 3: 5% more base Cooking XP (" + base + " base)");
        f.move(3300, 3550, 0);
        require(Native950Cooking.experience(p, range, shrimp) == t1 && j.burnChance(p) == burn1, "outside the Kitchen: no bonus");
    }

    // ------------------------------------------------------------------ Ranger's Workroom

    private static void workroom(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        Native950Production.Recipe shafts = null;
        for (Native950Production.Recipe r : Native950FletchingRecipes.rows()) {
            if (!Native950FletchingPerks.shaftFromLogs(r)) continue;
            for (Item in : r.consumed()) if (in.getId() == 1511) shafts = r;
            if (shafts != null) break;
        }
        require(shafts != null, "arrow shafts from logs recipe");
        f.clearInventory();
        f.move(3289, 3536, 0);
        require(Native950ConstructionFortBenefits.inWorkroom(p), "3289,3536 is inside the Ranger's Workroom");
        fort(p, "ranger", 0);
        double xp0 = f.xp(Skills.FLETCHING);
        Native950ConstructionFortBenefits.random = () -> 0.0;
        Native950ConstructionFortBenefits.fletched(p, shafts);
        require(f.xp(Skills.FLETCHING) == xp0 && f.amount(1511) == 0, "no workroom: nothing");
        fort(p, "ranger", 1);
        Native950ConstructionFortBenefits.fletched(p, shafts);
        Item out = shafts.produced()[0];
        require(f.amount(1511) == 1 && f.amount(out.getId()) == out.getAmount() && Math.abs(f.xp(Skills.FLETCHING) - xp0 - shafts.xp) < 1e-9,
                "tier 1: the 2% save returns the log; the 1% extra bundle gives " + out.getAmount() + " shafts with full XP");
        f.clearInventory();
        fort(p, "ranger", 3);
        Native950ConstructionFortBenefits.random = () -> 0.99;
        xp0 = f.xp(Skills.FLETCHING);
        Native950ConstructionFortBenefits.fletched(p, shafts);
        require(Math.abs(f.xp(Skills.FLETCHING) - xp0 - shafts.xp * 0.05) < 1e-9 && f.amount(out.getId()) == 0, "tier 3: +5% base Fletching XP");
        f.move(3300, 3550, 0);
        xp0 = f.xp(Skills.FLETCHING);
        Native950ConstructionFortBenefits.fletched(p, shafts);
        require(f.xp(Skills.FLETCHING) == xp0, "outside the workroom: nothing");
        Native950ConstructionFortBenefits.random = () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    }

    // ------------------------------------------------------------------ Grove log pile

    private static void grove(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        WorldObject pile = object(Native950ConstructionFortBenefits.LOG_PILE_MULTILOC, 3354, 3537);
        fort(p, "grove", 0);
        require(Native950ConstructionFortAmenities.drawn(p, pile) == 125467, "unbuilt Grove: a boulder");
        require(!Native950BossHooks.matches(pile, Native950ConstructionFortBenefits.LOG_PILE, p), "unbuilt Grove: no Log Pile to click");
        fort(p, "grove", 1);
        require(Native950BossHooks.matches(pile, Native950ConstructionFortBenefits.LOG_PILE, p), "Grove tier 1: the Log Pile resolves");
        closeAll(f); f.clearInventory();
        f.give(1511, 5); f.give(1521, 3); f.give(317, 1);
        int bankBefore = bank(p, 1511);
        f.approach(pile); f.frames.clear();
        f.objectClick(pile, 1, Native950ConstructionFortBenefits.LOG_PILE); f.run(3);
        require(f.amount(1511) == 0 && f.amount(1521) == 0 && f.amount(317) == 1 && bank(p, 1511) == bankBefore + 5 && bank(p, 1521) >= 3,
                "Deposit Logs: 5 logs + 3 oak logs banked, the shrimp stays");
        f.clearInventory();
    }
    // ------------------------------------------------------------------ Command Centre

    private static void commandCentre(Native950QuestTestFixture f) {
        Player p = f.player;
        fort(p, "command", 0);
        require(java.util.Arrays.equals(Native950ConstructionFortBenefits.voyageChances(p, new int[] { 50, 97, 100 }), new int[] { 50, 97, 100 }), "no Command Centre: voyage chances unchanged");
        int cost0 = (int) Native950ArchaeologyResearch.cost(p, 1000), speed0 = Native950ArchaeologyResearch.speedPercent(p);
        fort(p, "command", 1);
        require(java.util.Arrays.equals(Native950ConstructionFortBenefits.voyageChances(p, new int[] { 50, 97, 100 }), new int[] { 53, 100, 100 }), "tier 1: +3%");
        fort(p, "command", 2);
        require(Native950ConstructionFortBenefits.voyageBonus(p) == 6 && Native950ArchaeologyResearch.cost(p, 1000) == cost0 - 30, "tier 2: +6% voyages, chronote cost -3%");
        fort(p, "command", 3);
        require(Native950ConstructionFortBenefits.voyageBonus(p) == 10 && Native950ArchaeologyResearch.speedPercent(p) == speed0 + 3, "tier 3: +10% voyages, research speed +3%");
        fort(p, "command", 0);
        // Workshop tier 3: "Power capacity of machines is increased by 25%".
        fort(p, "workshop", 1);
        require(Native950ConstructionFortBenefits.machinePower(p, 160) == 160, "Workshop tier 1: generator power unchanged");
        fort(p, "workshop", 3);
        require(Native950ConstructionFortBenefits.machinePower(p, 160) == 200, "Workshop tier 3: +25% machine power (160 -> 200)");
        fort(p, "workshop", 1);
    }

    // ------------------------------------------------------------------ master constructor's outfit

    private static void masterOutfit(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        closeAll(f); f.clearInventory();
        require(Native950ConstructionMasterOutfit.handlesWorn(51017, "Teleport") && Native950ConstructionMasterOutfit.handlesWorn(51017, "Make planks")
                && !Native950ConstructionMasterOutfit.handlesWorn(51018, "Teleport"), "the hat's worn options (cache: Teleport, Quick teleport, Configure, Boost, Make planks)");
        require(!Native950ConstructionMasterOutfit.worn(p, 51017, "Boost"), "set effects need the full outfit");
        for (int id : Native950ConstructionContracts.MASTER_OUTFIT)
            p.getEquipment().getItems().set(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot(), new Item(id, 1));
        require(Native950ConstructionContracts.masterOutfit(p), "full master outfit worn");
        constructionXp(p, 80);
        require(Native950ConstructionMasterOutfit.worn(p, 51017, "Boost") && p.getSkills().getLevel(Skills.CONSTRUCTION) == 83, "Boost: +3 Construction (80 -> 83)");
        f.give(1521, 4); f.give(995, 10000);
        require(Native950ConstructionMasterOutfit.worn(p, 51017, "Make planks") && f.amount(8778) == 4 && f.amount(995) == 10000 - 4 * 250,
                "Make planks: 4 oak logs -> 4 oak planks at the operator's 250 each");
        f.clearInventory();
        // Teleport to the current contract's first pending spot.
        require(Native950ConstructionContracts.assign(p, "aggie"), "contract");
        Native950ConstructionContracts.Spot first = Native950ConstructionContracts.spot(Native950ConstructionContracts.state(p).spots()[0]);
        require(Native950ConstructionMasterOutfit.go(p, 0) && p.getNextWorldTile() != null
                && Math.abs(p.getNextWorldTile().getX() - first.x) <= 3 && Math.abs(p.getNextWorldTile().getY() - first.y) <= 3, "Teleport: Construction contract");
        p.setNextWorldTile(null);
        require(Native950ConstructionMasterOutfit.go(p, 100) && Math.abs(p.getNextWorldTile().getX() - 3241) <= 3, "Teleport: Varrock estate agent (3241,3475)");
        p.setNextWorldTile(null);
        Native950ConstructionMasterOutfit.rolls = n -> 4;
        require(Native950ConstructionMasterOutfit.instantFinish(p), "APPROX 5%: roll 4 fills the repair bar at once");
        Native950ConstructionMasterOutfit.rolls = n -> 5;
        require(!Native950ConstructionMasterOutfit.instantFinish(p), "roll 5: no instant finish");
        Native950ConstructionMasterOutfit.rolls = com.rs.utils.Utils::random;
        for (int i = 0; i < 20; i++) p.getEquipment().getItems().set(i, null);
        Native950FeatureState.put(p, Native950ConstructionContracts.TAG, null); Native950ConstructionContracts.forget(p);
        f.move(3300, 3550, 0);
    }

    // ------------------------------------------------------------------ plank box at the furniture workbench

    private static void plankBox(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        closeAll(f); f.clearInventory(); constructionXp(p, 99); wear(p, -1);
        Native950ConstructionTables.Row chair = null;
        for (Native950ConstructionTables.Row r : Native950ConstructionTables.rows())
            if (r.family == Native950ConstructionTables.Family.FURNITURE && r.plank == 960 && r.level <= 99) { chair = r; break; }
        int used = 0; for (Item in : chair.recipe.consumed()) if (in.getId() == 960) used += in.getAmount();
        f.give(Native950ConstructionPlankBox.ITEM, 1);
        Native950ConstructionPlankBox.State s = Native950ConstructionPlankBox.state(p);
        java.util.Arrays.fill(s.held, 0); s.held[Native950ConstructionPlankBox.slot(960)] = 20; Native950ConstructionPlankBox.save(p, s);
        for (Item in : chair.recipe.consumed()) if (in.getId() != 960) f.give(in.getId(), in.getAmount() * 3);
        f.give(960, 1);
        Native950ConstructionAction build = new Native950ConstructionAction(chair, 1);
        require(build.effective(p) != chair.recipe && build.effective(p).refusal(p, 99) == null, "the box covers the missing planks for " + chair.name);
        require(build.complete(p), "piece built with planks from the box");
        require(f.amount(960) == 0 && Native950ConstructionPlankBox.held(p, 960) == 20 - (used - 1),
                "backpack plank used first, then " + (used - 1) + " from the box (box " + Native950ConstructionPlankBox.held(p, 960) + ")");
        f.clearInventory();
        require(Native950ConstructionPlankBox.held(p, 960) == 0, "no box in the backpack: nothing from it");
        java.util.Arrays.fill(s.held, 0); Native950ConstructionPlankBox.save(p, s);
    }

    // ------------------------------------------------------------------ pass-1 sweep fixes

    private static void sweep() {
        // Wiki "Town Hall (Fort Forinthry)": six hotspots; "Kitchen": three at (3313,3564), (3315,3564), (3319,3567).
        int[] hall = Native950ConstructionFort.site("townhall").hotspots, kitchen = Native950ConstructionFort.site("kitchen").hotspots;
        require(hall.length == 6 && java.util.Arrays.stream(hall).anyMatch(h -> h == 125084) && java.util.Arrays.stream(hall).anyMatch(h -> h == 125085),
                "Town Hall: six hotspots incl. 125084/125085 (pass 1 gave them to the Kitchen)");
        require(java.util.Arrays.equals(kitchen, new int[] { 125241, 125242, 125243 }), "Kitchen: three hotspots 125241-125243");
    }

    static int bank(Player p, int id) { Item it = p.getBank().getItem(id); return it == null ? 0 : it.getAmount(); }

    // ------------------------------------------------------------------ fort NPCs

    private static void fortNpcs(Native950QuestTestFixture f) throws Exception {
        Player p = f.player;
        int region = (3296 >> 6) << 8 | (3568 >> 6);
        World.getRegion(region, true);
        Native950BossHooks.populateRegion(region);
        Native950BossHooks.populateRegion(region);
        List<com.rs.game.npc.NPC> placed = Native950ConstructionFortBenefits.placed();
        // SKILLS15 herblore: Granny Rowan's tier 2/3 forms (26136/26137, cache multi-NPC 26134) are placed beside her tier 1 form.
        require(placed.size() == 5, "Granny Rowan (3 tier forms), Copperpot and Aster placed once (idempotent), got " + placed.size());
        com.rs.game.npc.NPC granny = null, copper = null, aster = null;
        for (com.rs.game.npc.NPC n : placed) {
            if (n.getId() == 26135) granny = n; else if (n.getId() == 29815) copper = n; else if (n.getId() == 29809) aster = n;
        }
        require(granny != null && granny.getX() == 3296 && granny.getY() == 3568, "Granny Rowan at the wiki pin 3296,3568");
        require(copper != null && copper.getX() == 3303 && copper.getY() == 3546 && Native950Bankers.isBanker(copper), "Copperpot the banker at 3303,3546");
        fort(p, "botanist", 0); fort(p, "townhall", 0);
        require(!Native950BossHooks.visible(p, granny) && !Native950BossHooks.visible(p, copper) && !Native950BossHooks.visible(p, aster), "hidden before their buildings");
        fort(p, "botanist", 1); fort(p, "townhall", 1);
        require(Native950BossHooks.visible(p, granny) && Native950BossHooks.visible(p, copper) && Native950BossHooks.visible(p, aster), "shown once built");
        require(Native950HerbloreDecanting.handlesNpc(granny, 3), "Granny Rowan's Decant is the Herblore decanting service");
        // Aster's Bonus through the encrypted NPC click.
        Native950ConstructionFortBenefits.rested(p).points = 100;
        closeAll(f);
        f.approachNpc(aster); f.frames.clear();
        f.npcClick(aster, 3); f.run(3);
        Native950PofDialogue d = Native950PofDialogue.current(p);
        require(d != null, "Aster's Bonus opens the trade-in menu");
    }
}
