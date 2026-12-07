package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Masterwork staff chain acceptance against the read-only 950 cache (no listener, no player-save writes): every
 * Runecrafting-altar step (bricks, grips, conduit imbue, focus housing with the synapse, the elemental and catalytic
 * diamond altars incl. soul and time, housed focus, staff focus, handle, staff), the backpack combinations and Crafting
 * projects, the anvil pieces, the dragonkin anvil breakdown, saved progress across interruption (feature tag 46), and
 * Masterworked Mending.
 */
public final class Native950RunecraftingMasterworkAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0])); Native950Runecrafting.verifyCacheBindings(); Native950RunecraftingWikiPassAssets.verifyAll();
        Native950World.getInstance().execute(() -> { try (Fixture f = new Fixture()) { f.check(); } return null; }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: masterwork staff chain - volatile runic bricks (15 runes, staff-supplied elements, 110 gate), unwrapped grips (10 inert staves),"
                + " conduit imbue 500 actions with saved progress, focus housing needs the abyssal runic synapse (250), runic imbued -> elemental (air/water/earth/fire)"
                + " -> catalysed (11 catalytic altars incl. soul and time) diamonds, housed focus/staff focus/handle (250) and staff (750) with exact 1 XP per action;"
                + " conduit, runic diamond and dyed leather combinations; wrap/smooth/unhoused Crafting projects; base and bracket at an anvil (10,000 progress);"
                + " dragonkin anvil breakdown; Wield option and Masterworked Mending 2%");
    }

    private static final class Fixture implements AutoCloseable {
        final com.rs.network.modern.Native950GameTransport transport = new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p = Player.createNative950("mwstaff-probe", new WorldTile(3217, 3258, 0), channel);
        WorldObject object;

        Fixture() {
            p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
            List<Native950ItemCatalog.Entry> catalog = new ArrayList<>(); Set<Integer> seen = new LinkedHashSet<>();
            for (Native950ItemCatalog.Entry e : Native950Runecrafting.itemEntries()) if (seen.add(e.id)) catalog.add(wearable(e));
            for (int id : new int[]{1381}) if (seen.add(id)) { Native950ItemCatalog.Entry e = Native950CacheItems.entry(id); if (e != null) catalog.add(wearable(e)); }
            Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(catalog)));
        }

        /** Same equipment resolution the live catalog applies (see Native950RunecraftingDivinationAcceptance.wearable). */
        static Native950ItemCatalog.Entry wearable(Native950ItemCatalog.Entry entry) {
            Native950EquipmentTypes.Type type = entry == null ? null : Native950EquipmentTypes.resolve(entry.id);
            if (type == null || entry.equipSlot >= 0) return entry;
            int option = 0; for (int c = 1; c <= 5; c++) if (type.isWearOption(c)) { option = c; break; }
            if (option == 0) return entry;
            String[] options = new String[5]; for (int i = 0; i < 5; i++) options[i] = entry.option(i + 1);
            String named = options[option - 1];
            if (named == null || !("Wear".equalsIgnoreCase(named) || "Wield".equalsIgnoreCase(named))) return entry;
            return new Native950ItemCatalog.Entry(entry.id, entry.name, entry.stackable, options, type.slot, option);
        }

        void check() throws Exception {
            for (int s : new int[]{Skills.RUNECRAFTING, Skills.CRAFTING, Skills.SMITHING}) level(s, 99);
            level(Skills.RUNECRAFTING, 110); level(Skills.CRAFTING, 90); level(Skills.SMITHING, 99);
            checkBricks(); checkGrips(); checkConduit(); checkDiamond(); checkCraftingProjects(); checkAnvils(); checkAssembly(); checkMending();
        }

        // ---------------------------------------------------------------- steps

        void checkBricks() {
            altar(2478);
            give(Native950RunecraftingMasterwork.FRAGMENTS, 2000);
            require(Native950Runecrafting.isAltarItem(object, Native950RunecraftingMasterwork.FRAGMENTS), "Fragments are an altar item");
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.FRAGMENTS) && p.getActionManager().getAction() == null, "Brick without runes must refuse");
            for (int rune : Native950RunecraftingMasterwork.BRICK_RUNES) give(rune, 2000);
            level(Skills.RUNECRAFTING, 109);
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.FRAGMENTS) && p.getActionManager().getAction() == null, "Brick level gate 110");
            level(Skills.RUNECRAFTING, 110);
            double xp = xp(Skills.RUNECRAFTING);
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.FRAGMENTS) && p.getActionManager().getAction() != null, "Brick start");
            runFor(40);
            require(count(Native950RunecraftingMasterwork.BRICK) == 2 && count(Native950RunecraftingMasterwork.FRAGMENTS) == 0, "Two bricks from 2,000 fragments: " + count(Native950RunecraftingMasterwork.BRICK));
            for (int rune : Native950RunecraftingMasterwork.BRICK_RUNES) require(count(rune) == 0, "Brick rune consumed " + rune);
            require(close(xp(Skills.RUNECRAFTING) - xp, scaled(Skills.RUNECRAFTING, 200)), "Brick XP 100 each");
            // A staff of air supplies the air runes.
            clearItems(); p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1381, 1));
            give(Native950RunecraftingMasterwork.FRAGMENTS, 1000);
            for (int rune : Native950RunecraftingMasterwork.BRICK_RUNES) if (rune != 556) give(rune, 1000);
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.FRAGMENTS), "Brick with staff of air");
            runFor(20); require(count(Native950RunecraftingMasterwork.BRICK) == 1, "Staff of air removes the air-rune cost");
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
            // Ourania is not a rune altar for bricks.
            clearItems(); altar(Native950RunecraftingOurania.ALTAR); give(Native950RunecraftingMasterwork.FRAGMENTS, 1000);
            require(!Native950RunecraftingMasterwork.handlesAltarItem(p, object, Native950RunecraftingMasterwork.FRAGMENTS), "Ourania must not make bricks");
            clear();
            System.out.println("PASS bricks");
        }

        void checkGrips() {
            altar(2480);
            give(Native950RunecraftingMasterwork.INERT_STAFF, 9);
            require(!Native950RunecraftingMasterwork.handlesAltarItem(p, object, Native950RunecraftingMasterwork.INERT_STAFF), "Nine staves stay an eternal-weapon imbue");
            give(Native950RunecraftingMasterwork.INERT_STAFF, 11);
            require(Native950RunecraftingMasterwork.handlesAltarItem(p, object, Native950RunecraftingMasterwork.INERT_STAFF), "Ten staves offer the grip");
            double xp = xp(Skills.RUNECRAFTING);
            require(Native950RunecraftingMasterwork.startGrips(p, object), "Grip start");
            runFor(40);
            require(count(Native950RunecraftingMasterwork.UNWRAPPED_GRIP) == 2 && count(Native950RunecraftingMasterwork.INERT_STAFF) == 0, "Two grips from 20 staves");
            require(close(xp(Skills.RUNECRAFTING) - xp, scaled(Skills.RUNECRAFTING, 2)), "Grip XP 1 each");
            clear();
            System.out.println("PASS grips");
        }

        void checkConduit() {
            give(Native950RunecraftingMasterwork.MELODIC, 4); give(Native950RunecraftingMasterwork.BRICK, 1);
            require(Native950RunecraftingMasterwork.handlesPair(Native950RunecraftingMasterwork.MELODIC, Native950RunecraftingMasterwork.BRICK), "Conduit pair");
            double cxp = xp(Skills.CRAFTING);
            require(Native950RunecraftingMasterwork.combine(p, Native950RunecraftingMasterwork.BRICK, Native950RunecraftingMasterwork.MELODIC) && count(Native950RunecraftingMasterwork.CONDUIT) == 1
                    && count(Native950RunecraftingMasterwork.MELODIC) == 0 && count(Native950RunecraftingMasterwork.BRICK) == 0, "Conduit combine");
            require(close(xp(Skills.CRAFTING) - cxp, scaled(Skills.CRAFTING, 1)), "Conduit Crafting XP 1");
            altar(2482);
            double xp = xp(Skills.RUNECRAFTING);
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.CONDUIT) && p.getActionManager().getAction() != null, "Conduit imbue start");
            tickN(5 * 40 + 5); p.getActionManager().forceStop();
            int saved = Native950RunecraftingMasterwork.progress(p, Native950RunecraftingMasterwork.Project.IMBUE_CONDUIT);
            require(saved >= 39 && saved <= 41 && count(Native950RunecraftingMasterwork.CONDUIT) == 1, "Interrupted conduit keeps progress: " + saved);
            byte[] raw = Native950FeatureState.stored(p).get(Native950RunecraftingMasterwork.TAG);
            require(raw != null && raw.length == Native950RunecraftingMasterwork.BYTES && Native950RunecraftingProgress.readAll(p)[3] == -1, "Progress lives in tag 46, tag 44 untouched");
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.CONDUIT), "Conduit resume");
            runFor(5 * 500 + 20);
            require(count(Native950RunecraftingMasterwork.IMBUED_CONDUIT) == 1 && count(Native950RunecraftingMasterwork.CONDUIT) == 0, "Imbued conduit");
            require(close(xp(Skills.RUNECRAFTING) - xp, scaled(Skills.RUNECRAFTING, 500)), "Conduit imbue XP 500 total: " + (xp(Skills.RUNECRAFTING) - xp));
            require(Native950RunecraftingMasterwork.progress(p, Native950RunecraftingMasterwork.Project.IMBUE_CONDUIT) == 0, "Conduit progress reset");
            // Focus housing needs the synapse.
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.IMBUED_CONDUIT) && p.getActionManager().getAction() == null, "Housing refused without synapse");
            give(Native950RunecraftingMasterwork.SYNAPSE, 1); xp = xp(Skills.RUNECRAFTING);
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.SYNAPSE) && p.getActionManager().getAction() != null, "Housing start from the synapse");
            runFor(5 * 250 + 20);
            require(count(Native950RunecraftingMasterwork.HOUSING) == 1 && count(Native950RunecraftingMasterwork.SYNAPSE) == 0 && count(Native950RunecraftingMasterwork.IMBUED_CONDUIT) == 0, "Focus housing");
            require(close(xp(Skills.RUNECRAFTING) - xp, scaled(Skills.RUNECRAFTING, 250)), "Housing XP 250");
            removeObject();
            System.out.println("PASS conduit and focus housing");
        }

        void checkDiamond() {
            give(Native950RunecraftingMasterwork.BINDING, 4); give(Native950RunecraftingMasterwork.DIAMOND, 1);
            require(Native950RunecraftingMasterwork.combine(p, Native950RunecraftingMasterwork.DIAMOND, Native950RunecraftingMasterwork.BINDING) && count(Native950RunecraftingMasterwork.RUNIC_DIAMOND) == 1, "Runic imbued diamond");
            altar(2479); // mind: wrong for a runic imbued diamond
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.RUNIC_DIAMOND) && p.getActionManager().getAction() == null, "Runic diamond refused at mind altar");
            int[] elemental = {2478, 2480, 2481, 2482};
            for (int i = 0; i < elemental.length; i++) {
                altar(elemental[i]);
                require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.RUNIC_DIAMOND), "Diamond at " + elemental[i]);
                if (i == 1) { runFor(10); require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.RUNIC_DIAMOND) && p.getActionManager().getAction() == null, "Same altar twice refused"); continue; }
                runFor(10);
            }
            require(count(Native950RunecraftingMasterwork.ELEMENTAL_DIAMOND) == 1 && count(Native950RunecraftingMasterwork.RUNIC_DIAMOND) == 0, "Elemental diamond after the four elemental altars");
            require(Native950RunecraftingMasterwork.diamondStatus(p, Native950RunecraftingMasterwork.ELEMENTAL_DIAMOND).contains("mind"), "Check lists the catalytic altars");
            int[] catalytic = {2479, 2483, 2484, 2487, 2486, 2485, 17010, 2488, 30624, Native950RunecraftingSoul.ALTAR, 132584};
            for (int id : catalytic) {
                require(count(Native950RunecraftingMasterwork.CATALYSED_DIAMOND) == 0, "Catalysed too early at " + id);
                altar(id);
                require(Native950Runecrafting.isAltarItem(object, Native950RunecraftingMasterwork.ELEMENTAL_DIAMOND), "Elemental diamond is an altar item at " + id);
                require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.ELEMENTAL_DIAMOND), "Catalytic imbue at " + id);
                runFor(10);
            }
            require(count(Native950RunecraftingMasterwork.CATALYSED_DIAMOND) == 1 && count(Native950RunecraftingMasterwork.ELEMENTAL_DIAMOND) == 0, "Catalysed after all 11 catalytic altars (soul and time included)");
            require(Native950RunecraftingMasterwork.state(p)[0] == 0, "Diamond mask cleared");
            removeObject();
            System.out.println("PASS diamond altars");
        }

        void checkCraftingProjects() {
            // Smooth (250 x 4 ticks, 1 XP each), then the unhoused focus (500 x 4 ticks, 2 XP each = 1,000).
            require(Native950RunecraftingMasterwork.handlesOption(Native950RunecraftingMasterwork.CATALYSED_DIAMOND, "Smooth"), "Smooth option");
            double xp = xp(Skills.CRAFTING);
            require(Native950RunecraftingMasterwork.option(p, Native950RunecraftingMasterwork.CATALYSED_DIAMOND, "Smooth"), "Smooth start");
            tickN(4 * 100 + 4); p.getActionManager().forceStop();
            int saved = Native950RunecraftingMasterwork.progress(p, Native950RunecraftingMasterwork.Project.SMOOTH_DIAMOND);
            require(saved >= 99 && saved <= 101, "Smoothing saved " + saved);
            require(Native950RunecraftingMasterwork.option(p, Native950RunecraftingMasterwork.CATALYSED_DIAMOND, "Smooth"), "Smooth resume");
            runFor(4 * 250 + 10);
            require(count(Native950RunecraftingMasterwork.SMOOTHED_DIAMOND) == 1, "Smoothed diamond");
            require(close(xp(Skills.CRAFTING) - xp, scaled(Skills.CRAFTING, 250)), "Smoothing XP 250");
            give(Native950RunecraftingMasterwork.BRICK, 1); xp = xp(Skills.CRAFTING);
            require(Native950RunecraftingMasterwork.combine(p, Native950RunecraftingMasterwork.BRICK, Native950RunecraftingMasterwork.SMOOTHED_DIAMOND), "Unhoused focus start");
            runFor(4 * 500 + 10);
            require(count(Native950RunecraftingMasterwork.UNHOUSED_FOCUS) == 1 && count(Native950RunecraftingMasterwork.BRICK) == 0, "Unhoused focus: unhoused="+count(Native950RunecraftingMasterwork.UNHOUSED_FOCUS)+" brick="+count(Native950RunecraftingMasterwork.BRICK)+" smoothed="+count(Native950RunecraftingMasterwork.SMOOTHED_DIAMOND)+" progress="+Native950RunecraftingMasterwork.progress(p,Native950RunecraftingMasterwork.Project.UNHOUSED)+" msgs="+p.getTemporaryAttributtes());
            require(close(xp(Skills.CRAFTING) - xp, scaled(Skills.CRAFTING, 1000)), "Unhoused focus XP 1,000");
            // Dye leather, wrap two grips.
            give(Native950RunecraftingMasterwork.UNDEAD_LEATHER, 2); give(Native950RunecraftingMasterwork.BROWN_DYE, 2); give(Native950RunecraftingMasterwork.UNWRAPPED_GRIP, 2);
            for (int i = 0; i < 2; i++) require(Native950RunecraftingMasterwork.combine(p, Native950RunecraftingMasterwork.BROWN_DYE, Native950RunecraftingMasterwork.UNDEAD_LEATHER), "Dye leather " + i);
            require(count(Native950RunecraftingMasterwork.DYED_LEATHER) == 2 && count(Native950RunecraftingMasterwork.BROWN_DYE) == 0, "Two dyed leathers");
            for (int i = 0; i < 2; i++) {
                require(Native950RunecraftingMasterwork.option(p, Native950RunecraftingMasterwork.UNWRAPPED_GRIP, "Wrap"), "Wrap " + i);
                runFor(4 * 250 + 10);
            }
            require(count(Native950RunecraftingMasterwork.WRAPPED_GRIP) == 2 && count(Native950RunecraftingMasterwork.DYED_LEATHER) == 0, "Two wrapped grips");
            System.out.println("PASS crafting projects");
        }

        void checkAnvils() {
            WorldObject anvil = station(11497);
            give(Native950RunecraftingMasterwork.GOLD_BAR, 4); give(Native950RunecraftingMasterwork.BRICK, 1); give(Native950RunecraftingMasterwork.CRYSTALLINE, 4); give(Native950RunecraftingMasterwork.GLORIOUS_BAR, 1);
            require(Native950RunecraftingMasterwork.acceptsAnvilItem(anvil, Native950RunecraftingMasterwork.GLORIOUS_BAR), "Glorious bar on an anvil");
            // The hammer comes from the backpack or the toolbelt (the native toolbelt carries one by default).
            give(Native950RunecraftingMasterwork.HAMMER, 1);
            double xp = xp(Skills.SMITHING);
            require(Native950RunecraftingMasterwork.useOnAnvil(p, anvil, Native950RunecraftingMasterwork.GLORIOUS_BAR), "Bracket start");
            tickN(100); p.getActionManager().forceStop();
            require(!Native950RunecraftingMasterwork.useOnAnvil(p, anvil, Native950RunecraftingMasterwork.BRICK), "One masterwork piece at a time");
            require(Native950RunecraftingMasterwork.useOnAnvil(p, anvil, Native950RunecraftingMasterwork.GLORIOUS_BAR), "Bracket resume");
            runFor(1400);
            require(count(Native950RunecraftingMasterwork.BRACKET) == 1 && count(Native950RunecraftingMasterwork.GLORIOUS_BAR) == 0 && count(Native950RunecraftingMasterwork.GOLD_BAR) == 2, "Focus bracket");
            require(close(xp(Skills.SMITHING) - xp, scaled(Skills.SMITHING, 1)), "Bracket XP 1");
            require(Native950RunecraftingMasterwork.useOnAnvil(p, anvil, Native950RunecraftingMasterwork.GOLD_BAR), "Base start");
            runFor(1400);
            require(count(Native950RunecraftingMasterwork.BASE) == 1 && count(Native950RunecraftingMasterwork.CRYSTALLINE) == 0 && count(Native950RunecraftingMasterwork.GOLD_BAR) == 0, "Grounded staff base");
            World.removeObject(anvil);
            // Dragonkin anvil breakdown.
            WorldObject dragonkin = station(Native950RunecraftingMasterwork.DRAGONKIN_ANVIL);
            give(28617, 1); give(37085, 1);
            require(Native950RunecraftingMasterwork.acceptsAnvilItem(dragonkin, 28617) && !Native950RunecraftingMasterwork.acceptsAnvilItem(dragonkin, Native950RunecraftingMasterwork.GOLD_BAR), "Dragonkin anvil items");
            require(Native950RunecraftingMasterwork.useOnAnvil(p, dragonkin, 28617) && count(Native950RunecraftingMasterwork.BINDING) == 2 && count(28617) == 0, "Seismic wand -> 2 binding essence");
            require(Native950RunecraftingMasterwork.useOnAnvil(p, dragonkin, 37085) && count(Native950RunecraftingMasterwork.MELODIC) == 2, "Cywir wand -> 2 melodic essence");
            p.getInventory().deleteItem(Native950RunecraftingMasterwork.BINDING, 2); p.getInventory().deleteItem(Native950RunecraftingMasterwork.MELODIC, 2); p.getInventory().deleteItem(Native950RunecraftingMasterwork.HAMMER, 1);
            World.removeObject(dragonkin); move(new WorldTile(3217, 3258, 0));
            System.out.println("PASS anvils");
        }

        void checkAssembly() {
            altar(2484); // cosmic: any rune altar
            double xp = xp(Skills.RUNECRAFTING);
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.UNHOUSED_FOCUS), "Housed focus start"); runFor(5 * 250 + 20);
            require(count(Native950RunecraftingMasterwork.HOUSED_FOCUS) == 1 && count(Native950RunecraftingMasterwork.HOUSING) == 0, "Housed focus");
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.BRACKET), "Staff focus start"); runFor(5 * 250 + 20);
            require(count(Native950RunecraftingMasterwork.STAFF_FOCUS) == 1, "Staff focus");
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.WRAPPED_GRIP), "Handle start"); runFor(5 * 250 + 20);
            require(count(Native950RunecraftingMasterwork.HANDLE) == 1 && count(Native950RunecraftingMasterwork.WRAPPED_GRIP) == 0 && count(Native950RunecraftingMasterwork.BASE) == 0, "Staff handle (base + 2 grips)");
            altar(Native950RunecraftingSoul.ALTAR); // the soul altar counts as a rune altar
            require(Native950Runecrafting.itemOnAltar(p, object, Native950RunecraftingMasterwork.HANDLE), "Staff start at the soul altar"); runFor(5 * 750 + 20);
            require(count(Native950RunecraftingMasterwork.STAFF) == 1 && count(Native950RunecraftingMasterwork.HANDLE) == 0 && count(Native950RunecraftingMasterwork.STAFF_FOCUS) == 0, "Masterwork staff");
            require(close(xp(Skills.RUNECRAFTING) - xp, scaled(Skills.RUNECRAFTING, 250 * 3 + 750)), "Assembly XP 1,500: " + (xp(Skills.RUNECRAFTING) - xp));
            Native950ItemCatalog.Entry staff = Native950RunecraftingWikiPassAssets.item(Native950RunecraftingMasterwork.STAFF);
            require(staff != null && "Wield".equalsIgnoreCase(staff.option(2)), "Masterwork staff offers Wield");
            Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(Native950RunecraftingMasterwork.STAFF);
            require(type != null && type.slot == Equipment.SLOT_WEAPON, "Masterwork staff equips in the weapon slot");
            clear();
            System.out.println("PASS assembly");
        }

        void checkMending() {
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(Native950RunecraftingMasterwork.STAFF, 1));
            p.setHitpoints(50);
            Native950RunecraftingMasterwork.mending(p, 500);
            require(p.getHitpoints() == 60, "Mending heals 2% of 500 = 10: " + p.getHitpoints());
            Native950RunecraftingMasterwork.mending(p, 30); Native950RunecraftingMasterwork.mending(p, 30);
            require(p.getHitpoints() == 61, "Mending carries fractions: " + p.getHitpoints());
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
            Native950RunecraftingMasterwork.mending(p, 5000);
            require(p.getHitpoints() == 61, "No mending without the weapon");
            System.out.println("PASS mending");
        }

        // ---------------------------------------------------------------- helpers

        void altar(int id) { removeObject(); object = new WorldObject(id, 10, 0, p.getX() + 1, p.getY(), p.getPlane()); World.spawnObject(object); }
        void removeObject() { p.getActionManager().forceStop(); if (object != null) { World.removeObject(object); object = null; } }
        WorldObject station(int id) {
            for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0); boolean free = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) if (!World.isFloorFree(0, x + dx, y + dy, 1)) free = false;
                if (!free) continue;
                World.spawnObject(o);
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                    if (!World.isFloorFree(0, o.getX() + dx, o.getY() + dy, 1)) continue;
                    move(new WorldTile(o.getX() + dx, o.getY() + dy, 0));
                    if (Native950Mining.current(o) && Native950Mining.inReach(p, o)) return o;
                }
                throw new AssertionError("Station adjacency " + id);
            }
            throw new AssertionError("Cannot place station " + id);
        }
        void move(WorldTile tile) { p.resetWalkSteps(); p.setNextWorldTile(new WorldTile(tile)); p.processEntityUpdate(); p.resetMasks(); p.processEntityUpdate(); p.resetMasks(); p.loadMapRegions(); p.setClientHasLoadedMapRegion(); drain(); }
        int count(int id) { return p.getInventory().getAmountOf(id); }
        double xp(int skill) { return p.getSkills().getXp(skill); }
        boolean close(double a, double b) { return Math.abs(a - b) < 0.01; }
        double scaled(int skill, double base) {
            double before = p.getSkills().getXp(skill); int level = p.getSkills().getLevel(skill);
            p.getSkills().addXp(skill, base); double delta = p.getSkills().getXp(skill) - before;
            p.getSkills().setXpWithoutRefresh(skill, before); p.getSkills().setLevelWithoutRefresh(skill, level);
            return delta;
        }
        void runFor(int ticks) { for (int i = 0; i < ticks && p.getActionManager().getAction() != null; i++) tick(); }
        void tickN(int ticks) { for (int i = 0; i < ticks; i++) tick(); }
        void level(int skill, int level) { p.getSkills().setLevelWithoutRefresh(skill, level); p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); }
        void give(int id, int count) { require(Native950Skilling.giveItem(p, id, count), "Cannot give " + id); }
        void clearItems() { p.getActionManager().forceStop(); p.resetWalkSteps(); for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null); p.resetMasks(); }
        void clear() { clearItems(); removeObject(); }
        void tick() {
            p.getActionManager().process(); long refusals = Native950EntityMasks.refusals();
            com.rs.network.protocol.modern950.Native950PlayerMasks.Builder masks = Native950EntityMasks.playerMasks(p);
            if (masks != null) require(com.rs.network.protocol.modern950.Native950PlayerMasks.encode(masks.build()).length > 0, "Empty native masks");
            require(Native950EntityMasks.refusals() == refusals, "Skill animation refused by the native mask bridge"); p.resetMasks(); drain();
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object value; while ((value = channel.readOutbound()) != null) ReferenceCountUtil.release(value);
            channel.checkException(); require(transport.terminalFailure() == null && channel.isActive(), "Native packet transport failed: " + transport.terminalFailure());
        }
        public void close() { clear(); World.removeNative950Player(p); Native950Skilling.detach(p); channel.finishAndReleaseAll(); }
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
