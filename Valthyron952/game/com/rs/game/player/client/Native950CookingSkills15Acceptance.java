package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/**
 * SKILLS15 Cooking acceptance (4 Oct 2026): headless against the read-only 950 cache and the real 950 map, with real encrypted
 * client input through {@link Native950QuestTestFixture} (ISAAC both ways, the real {@link Native950Interactions} router, the
 * native Make-X 1370/1371) and real ticks. The burn roll, the brewing clock and the brewing outcome roll are pinned through
 * their test seams (looked up by reflection, so this program also compiles - and fails - on master 58a416f, where the wrong
 * burn results, the missing gnome cooking, brewing, bacon stacking, cheesecakes and sushi make the first checks fail).
 */
public final class Native950CookingSkills15Acceptance {
    private static int checks;
    private static final double[] ROLL = {0.99};
    private static final long[] NOW = {0};
    private static final int[] OUTCOME = {100};

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(900, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS Native950CookingSkills15Acceptance: " + checks + " checks.");
    }

    private static void run() throws Exception {
        seams();
        Native950QuestTestFixture f = new Native950QuestTestFixture("cook15", new WorldTile(2449, 3505, 1));
        try {
            WorldObject cooker = object(69020, 2447, 3510, 1);
            WorldObject fire = spawn(70755, new WorldTile(3222, 3230, 0));
            burnResults(f, cooker, fire);
            stationRules(f, fire);
            bonfireAndUrns(f, fire);
            NPC[] gnomes = training(f);
            gnomeCrunchies(f, cooker, fire);
            aluftHandIn(f, gnomes[0]);
            eating(f);
            restaurant(f);
            gnomeBatta(f, cooker);
            cocktails(f, cooker);
            extras(f, cooker);
            spitRoast(f);
            brewing(f);
            f = relogBrewing(f);
            appleBarrel(f);
            brewers(f);
        } finally { f.close(); }
    }

    // ------------------------------------------------------------------ seams and helpers

    /** Pins the burn roll, the brewing clock and the outcome roll; a seam this build lacks (master) is reported, and the
     *  behaviour checks then fail on their own (master never burns a karambwanji into ashes, has no brewing, ...). */
    private static void seams() throws Exception {
        Object[][] seams = {{"Native950Cooking", "random", (DoubleSupplier) () -> ROLL[0]}, {"Native950CookingGnome", "random", (DoubleSupplier) () -> ROLL[0]}, {"Native950CookingSpitRoast", "random", (DoubleSupplier) () -> ROLL[0]},
                {"Native950CookingGnomeRestaurant", "clock", (LongSupplier) () -> NOW[0]}, {"Native950CookingGnomeRestaurant", "random", (IntUnaryOperator) bound -> 0},
                {"Native950CookingBrewing", "clock", (LongSupplier) () -> NOW[0]}, {"Native950CookingBrewing", "random", (IntUnaryOperator) bound -> Math.min(bound - 1, OUTCOME[0])}};
        for (Object[] seam : seams)
            try { setStatic((String) seam[0], (String) seam[1], seam[2]); } catch (AssertionError missing) { System.out.println("NOTE: " + missing.getMessage()); }
    }

    private static void setStatic(String simple, String field, Object value) throws Exception {
        Class<?> c;
        try { c = Class.forName("com.rs.game.player.client." + simple); } catch (ClassNotFoundException missing) { throw new AssertionError("missing class " + simple + " (master has no SKILLS15 cooking)"); }
        Field fl;
        try { fl = c.getDeclaredField(field); } catch (NoSuchFieldException missing) { throw new AssertionError("missing seam " + simple + "." + field); }
        fl.setAccessible(true); fl.set(null, value);
    }

    /** Republishes the vat/barrel varbits (as login and arrival do); reflective so this program compiles on master. */
    static void publishBrewing(com.rs.game.player.Player p) {
        try { Class.forName("com.rs.game.player.client.Native950CookingBrewing").getDeclaredMethod("publish", com.rs.game.player.Player.class).invoke(null, p); }
        catch (ReflectiveOperationException missing) { throw new AssertionError("no brewing on this build"); }
    }

    static void require(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    static WorldObject object(int id, int x, int y, int plane) {
        Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        r.checkLoadMap();
        for (WorldObject o : r.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == plane) return o;
        throw new AssertionError("map object " + id + " @" + x + "," + y + "," + plane + " not in the 950 map");
    }

    static WorldObject spawn(int id, WorldTile near) {
        World.getRegion(near.getRegionId(), true).checkLoadMap();
        for (int r = 0; r < 8; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            int x = near.getX() + dx, y = near.getY() + dy;
            boolean clear = true;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (!World.isFloorFree(near.getPlane(), x + a, y + b, 1)) clear = false;
            if (!clear) continue;
            WorldObject o = new WorldObject(id, 10, 0, x, y, near.getPlane());
            World.spawnObject(o);
            return o;
        }
        throw new AssertionError("no free tile for " + id);
    }

    static Native950ProductionMenu menu(Native950QuestTestFixture f) throws Exception {
        Field fl = Native950Interactions.class.getDeclaredField("productionMenu"); fl.setAccessible(true);
        return (Native950ProductionMenu) fl.get(f.input);
    }

    /** Picks {@code product} in the open native Make-X and makes {@code amount}. */
    static void make(Native950QuestTestFixture f, int product, int amount) throws Exception {
        Native950ProductionMenu m = menu(f);
        require(m.isNativeOpen(), "native Make-X (1370/1371) open for " + product);
        Native950ProductionUiCatalog.Category c = Native950ProductionUiCatalog.byId(m.currentCategoryId());
        int ordinal = -1;
        for (int i = 0; i < c.displayIds.length; i++) if (c.displayIds[i] == product) ordinal = i;
        require(ordinal >= 0, "Make-X category " + c.id + " lists " + product);
        f.button(1371, 22, 1, 1 + 4 * ordinal, product);
        f.button(1371, 20, 1, amount - 1, -1);
        f.response(1370, 30);
    }

    static void reset(Native950QuestTestFixture f, int level) {
        f.input.walking(); f.player.getActionManager().forceStop(); f.player.getInterfaceManager().closeScreenInterface();
        f.player.getDialogueManager().finishDialogue();
        f.clearInventory(); f.level(Skills.COOKING, level);
        for (int s = 0; s < 15; s++) f.player.getEquipment().getItems().set(s, null);
        f.run(1); f.frames.clear();
    }

    /** Item-on-item with explicit slots (two of the same item). */
    static void useSlots(Native950QuestTestFixture f, int srcSlot, int dstSlot) {
        int source = f.player.getInventory().getItem(srcSlot).getId(), target = f.player.getInventory().getItem(dstSlot).getId(), hash = (1473 << 16) | 5;
        ByteBuf b = Unpooled.buffer(19);
        b.writeByte((69 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(srcSlot >>> 8); b.writeByte(srcSlot + 128); b.writeByte(source >>> 16); b.writeByte(source); b.writeByte(source >>> 8);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeShort(dstSlot);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeMediumLE(target);
        f.send(b);
    }

    /** The sequence the player shows for {@code action}: now (instant routes) or on the next tick's update. */
    static int animation(Native950QuestTestFixture f, Runnable action) {
        action.run();
        com.rs.game.Animation now = f.player.getNextAnimation();
        final int[] got = {now == null ? -1 : now.getIds()[0]};
        if (got[0] < 0) f.worldTick(() -> { }, () -> { com.rs.game.Animation a = f.player.getNextAnimation(); if (a != null) got[0] = a.getIds()[0]; });
        return got[0];
    }

    /** Item on a multiloc as the client sends it: the object id is the form the client draws. */
    static void useOn(Native950QuestTestFixture f, int source, WorldObject object, int drawn) {
        int slot = f.slot(source), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(19); b.writeByte((90 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(object.getX() >>> 8); b.writeByte(object.getX() + 128); b.writeShort(slot);
        b.writeByte(object.getY() + 128); b.writeByte(object.getY() >>> 8); b.writeMediumLE(source); b.writeIntLE(drawn);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); f.send(b);
    }

    static double rate;
    static double gained(Native950QuestTestFixture f, double before) { return (f.xp(Skills.COOKING) - before) / rate; }
    static boolean near(double a, double b) { return Math.abs(a - b) < 0.01; }
    static int option(int item, String name) {
        String[] ops = ItemDefinitions.getItemDefinitions(item).inventoryOptions;
        // The backpack's UI operations 1-3 are cache options 1-3; cache option 4 is UI operation 7, 5 is 8 (Native950InventoryMenu).
        for (int i = 0; i < ops.length; i++) if (name.equalsIgnoreCase(ops[i])) return i < 3 ? i + 1 : i == 3 ? 7 : 8;
        throw new AssertionError("cache item " + item + " has no option " + name);
    }

    // ------------------------------------------------------------------ P1: burn results, station rules

    private static void burnResults(Native950QuestTestFixture f, WorldObject cooker, WorldObject fire) {
        reset(f, 1);
        double before = f.xp(Skills.COOKING); f.player.getSkills().addXp(Skills.COOKING, 100); rate = (f.xp(Skills.COOKING) - before) / 100; f.level(Skills.COOKING, 1);
        f.approach(cooker);
        // Karambwanji: "it becomes ashes ... "You accidentally burn the karambwanji to ashes.""
        f.give(3150, 5); ROLL[0] = 0; f.frames.clear();
        require(Native950Cooking.start(f.player, cooker, 3150, 3151, 5), "raw karambwanji cooks on the gnome cooker");
        f.run(24);
        require(f.amount(592) == 5 && f.amount(3148) == 0, "a burnt karambwanji is Ashes (592), not a burnt karambwan (" + f.amount(592) + " ashes, " + f.amount(3148) + " burnt karambwan)");
        require(f.said("You accidentally burn the karambwanji to ashes."), "the karambwanji burn message " + f.messages());
        // Cooked meat on purpose: "You deliberately burn the nicely cooked meat", 0 XP, even with the cape's help irrelevant.
        reset(f, 50); f.give(2142, 1); before = f.xp(Skills.COOKING);
        require(Native950Cooking.start(f.player, cooker, 2142, 2146, 1), "cooked meat goes on the range");
        f.run(6);
        require(f.amount(2146) == 1 && f.xp(Skills.COOKING) == before, "cooked meat burns on purpose for 0 XP");
        require(f.said("You deliberately burn the nicely cooked meat."), "the deliberate burn message " + f.messages());
        // Skewered chompy failure on a fire: Ruined chompy (2880) + the iron spit + 2.5 XP.
        reset(f, 30); f.approach(fire); f.give(7230, 1); before = f.xp(Skills.COOKING); ROLL[0] = 0;
        require(Native950Cooking.start(f.player, fire, 7230, 2878, 1), "skewered chompy roasts on a fire");
        f.run(8);
        require(f.amount(2880) == 1 && f.amount(7226) == 0 && f.amount(7225) == 1, "a failed chompy is a Ruined chompy and the iron spit comes back");
        require(near(gained(f, before), 2.5), "a failed chompy still gives 2.5 Cooking XP (" + gained(f, before) + ")");
        ROLL[0] = 0.99;
    }

    private static void stationRules(Native950QuestTestFixture f, WorldObject fire) {
        // Fire: "You can't cook that on a fire." for range-only food, through the real item-on-object route.
        reset(f, 50); f.approach(fire); f.give(2307, 1);
        f.run(2); f.useItemOnObject(2307, fire); f.run(3);
        require(f.said("You can't cook that on a fire."), "bread dough on a fire is refused with the Fire page message " + f.messages());
        require(f.amount(2307) == 1, "the bread dough is untouched");
        // No Make-X category exists for a skewered rabbit or for burning cooked meat: the use acts at once (no chat quantity menu).
        reset(f, 50); f.approach(fire); f.give(7225, 1); f.give(3226, 1); f.run(2);
        f.useItemOnItem(7225, 3226); f.run(1);
        require(f.amount(7224) == 1 && f.amount(3226) == 0 && f.dialogue() != 1188 && !Native950OptionSelector.isOpen(f.player), "an iron spit on raw rabbit skewers it at once");
        // Cooked meat on a station is the Witch's Potion route (one at a time, no menu); its line is now the wiki's.
        f.clearInventory(); f.give(2142, 1); f.run(2); f.frames.clear();
        f.useItemOnObject(2142, fire); f.run(3);
        require(f.amount(2146) == 1 && f.amount(2142) == 0 && f.said("You deliberately burn the nicely cooked meat."), "cooked meat used on a fire burns with the wiki's line " + f.messages());
        // Raw oomlie (only row: always burns, no Make-X category) acts at once on the whole backpack.
        f.clearInventory(); f.give(2337, 2); f.run(2);
        f.useItemOnObject(2337, fire); f.run(12);
        require(f.amount(2426) == 2 && f.amount(2337) == 0 && f.dialogue() != 1188, "raw oomlie on a fire burns without a menu (" + f.amount(2426) + ")");
        // Fort kitchen tier 2: the chart's low/high rise 3% with integer rounding (shrimps 128/512 -> 131/527).
        Native950CookingTable.Row shrimp = Native950CookingTable.forRaw(317).get(0);
        double plain = Native950CookingTable.burnChance(shrimp, 1, Native950CookingTable.Kind.RANGE, false, false);
        double kitchen = burnWithKitchen(shrimp);
        require(near(kitchen, 100 * (1 - Native950CookingTable.successChance(131, 527, 1))) && !near(kitchen, plain * 0.97),
                "Fort kitchen burn = chart 131/527, not x0.97 (" + plain + " -> " + kitchen + ")");
        // Cook-o-Matic 25 lists anchovies, crayfish, chicken, red meats and turkey: APPROX stop 31.
        for (int raw : new int[]{321, 13435, 2138, 2132, 2134, 2136, 10816, 14539})
            require(Native950CookingTable.forRaw(raw).get(0).stop(Native950CookingTable.Kind.LUMBRIDGE, false) == 31, "Lumbridge range reduces " + raw);
    }

    private static double burnWithKitchen(Native950CookingTable.Row row) {
        try {
            java.lang.reflect.Method m = Native950CookingTable.class.getDeclaredMethod("burnChance", Native950CookingTable.Row.class, int.class,
                    Native950CookingTable.Kind.class, boolean.class, boolean.class, boolean.class);
            return (Double) m.invoke(null, row, 1, Native950CookingTable.Kind.RANGE, false, false, true);
        } catch (ReflectiveOperationException missing) { throw new AssertionError("no kitchen-aware burn chance (master scales the final chance)"); }
    }

    // ------------------------------------------------------------------ bonfire boost, urn teleport sequences

    /**
     * Bonfire: "Player-made bonfires will also provide a +10% boost to Cooking" - a player-lit fire pays 33 for shrimps, a
     * permanent bonfire (Prifddinas, 43897) the plain 30. Full cooking urns teleport with their own CACHE-PROVEN sequence.
     */
    private static void bonfireAndUrns(Native950QuestTestFixture f, WorldObject fire) throws Exception {
        reset(f, 99); f.approach(fire); f.give(317, 1); double before = f.xp(Skills.COOKING);
        require(Native950Cooking.start(f.player, fire, 317, 315, 1), "shrimps on a player-made fire");
        f.run(6);
        require(f.amount(315) == 1 && near(gained(f, before), 33), "a player-made bonfire pays +10% (shrimps 33, " + gained(f, before) + ")");
        WorldObject permanent = spawn(43897, new WorldTile(fire.getX() + 8, fire.getY(), fire.getPlane()));
        try {
            reset(f, 99); f.approach(permanent); f.give(317, 1); before = f.xp(Skills.COOKING);
            require(Native950Cooking.isCookingObject(permanent) && Native950Cooking.start(f.player, permanent, 317, 315, 1), "shrimps on a permanent bonfire");
            f.run(6);
            require(f.amount(315) == 1 && near(gained(f, before), 30), "a permanent bonfire gives no Cooking boost (" + gained(f, before) + ")");
        } finally { World.removeObject(permanent); }
        int[][] urns = {{20354, 6794}, {20360, 6795}, {20366, 7126}, {20372, 7133}, {20378, 8629}, {59128, 36814}};
        for (int[] urn : urns) {
            reset(f, 99); f.give(urn[0], 1); f.run(2);
            int seq = animation(f, () -> f.itemOption(f.slot(urn[0]), option(urn[0], "Teleport urn")));
            require(f.amount(urn[0]) == 0 && seq == urn[1], "full urn " + urn[0] + " teleports with its sequence " + urn[1] + " (" + seq + ")");
        }
    }

    // ------------------------------------------------------------------ gnome cooking tutorials

    /** Plays a conversation: Continue through pages, picking {@code rows} (1-based) at each menu in order. */
    static void converse(Native950QuestTestFixture f, NPC n, int... rows) {
        f.talk(n);
        int next = 0;
        for (int guard = 0; guard < 60; guard++) {
            if (Native950OptionSelector.isOpen(f.player) || f.dialogue() == 1188) {
                if (next >= rows.length) throw new AssertionError("unexpected menu in the " + n.getId() + " conversation");
                pick(f, rows[next++]); continue;
            }
            int face = f.dialogue();
            if (face != 1184 && face != 1191 && face != 1186 && face != 1189) break;
            f.cont(); f.run(1);
        }
        f.player.getDialogueManager().finishDialogue(); f.run(1);
    }

    private static NPC[] training(Native950QuestTestFixture f) throws Exception {
        reset(f, 50);
        NPC aluft = NPC.createNative950Diagnostic(850, new WorldTile(2449, 3501, 1)), blurberry = NPC.createNative950Diagnostic(848, new WorldTile(2480, 3490, 1));
        Native950World.getInstance().addAuthoredNpc(aluft, null, 0); Native950World.getInstance().addAuthoredNpc(blurberry, null, 0);
        // Before Aluft's training gnome food is refused; before Blurberry's, cocktails.
        f.approach(object(69020, 2447, 3510, 1));
        f.give(2165, 1); f.give(2171, 1); f.run(2); f.frames.clear();
        f.useItemOnItem(2171, 2165); f.run(1);
        require(f.amount(2165) == 1 && f.amount(2202) == 0 && f.said("Aluft Gianne snr."), "gnome food is refused before Aluft's training " + f.messages());
        f.give(2025, 1); f.run(2); f.frames.clear();
        f.itemOption(f.slot(2025), 1); f.run(1);
        require(!menu(f).isOpen() && f.said("Blurberry"), "cocktails are refused before Blurberry's training " + f.messages());
        // Aluft: "Ok, I'll give it a go." -> Gianne's cook book; next talk -> the toad crunchies ingredients.
        reset(f, 50);
        converse(f, aluft, 2);
        require(f.amount(2167) == 1, "Aluft hands over Gianne's cook book");
        converse(f, aluft);
        require(f.amount(2152) == 2 && f.amount(2169) == 1 && f.amount(2128) == 1 && f.amount(2171) == 1 && f.amount(2165) == 1,
                "Aluft gives two toad's legs, gnome spice, equa leaves, dough and a crunchy tray");
        // Blurberry: "Ok then I'll give it a go." -> cocktail guide; next talk -> the Fruit Blast kit.
        converse(f, blurberry, 2);
        require(f.amount(2023) == 1, "Blurberry hands over the cocktail guide");
        converse(f, blurberry);
        require(f.amount(2102) == 2 && f.amount(2108) == 1 && f.amount(2114) == 1 && f.amount(2026) == 1 && f.amount(2025) == 1,
                "Blurberry gives two lemons, an orange, a pineapple, a glass, a knife and a shaker");
        return new NPC[]{aluft, blurberry};
    }

    /** Handing Aluft the toad crunchies moves the training on to chocolate chip crunchies. */
    private static void aluftHandIn(Native950QuestTestFixture f, NPC aluft) {
        reset(f, 50); f.give(2217, 1); f.run(2);
        converse(f, aluft);
        require(f.amount(2217) == 0 && f.amount(1973) == 2 && f.amount(1975) == 1 && f.amount(2171) == 1, "Aluft takes the toad crunchies and gives the chocolate chip kit");
    }

    /** Gnome dishes eat for their item pages' values (Toad crunchies: "Consumption heals 500 life points"). */
    private static void eating(Native950QuestTestFixture f) {
        f.player.getSkills().setLevelWithoutRefresh(Skills.HITPOINTS, 99); f.player.getSkills().setXpWithoutRefresh(Skills.HITPOINTS, 13034431);
        for (int[] food : new int[][]{{2217, 50}, {2187, 150}, {2195, 100}, {2185, 150}}) {
            reset(f, 1); f.give(food[0], 1); f.run(2);
            f.player.setHitpoints(10); f.player.addFoodDelay(0);
            f.itemOption(f.slot(food[0]), 1); f.run(1);
            require(f.amount(food[0]) == 0 && f.player.getHitpoints() - 10 == food[1], "eating " + food[0] + " heals " + food[1] * 10 + " LP (" + (f.player.getHitpoints() - 10) * 10 + ")");
        }
        // Stackable food eats one from the stack (fishing request): Magnetic minnow "can be eaten without cooking to heal 100 life
        // points each"; Biscuits "can be eaten to restore 200 life points". The ordinary eat sequence 18001 shows and the food delay
        // refuses a second bite. On master Native950Food refuses stackable rows, so the stack stays at three.
        for (int[] food : new int[][]{{42241, 10}, {47385, 20}}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(food[0]);
            require(d.isStackable() && "Eat".equals(d.inventoryOptions[0]), food[0] + " is a stackable Eat item in the 950 cache");
            reset(f, 1); f.give(food[0], 3); f.run(2);
            f.player.setHitpoints(10); f.player.addFoodDelay(0);
            int seq = animation(f, () -> f.itemOption(f.slot(food[0]), 1));
            f.run(1);
            require(f.amount(food[0]) == 2 && f.player.getHitpoints() - 10 == food[1], "eating one " + food[0] + " from a stack of three heals "
                    + food[1] * 10 + " LP and leaves two (" + f.amount(food[0]) + " left, " + (f.player.getHitpoints() - 10) * 10 + " LP)");
            require(seq == 18001, "eating " + food[0] + " plays the eat sequence 18001 (" + seq + ")");
            f.itemOption(f.slot(food[0]), 1); f.run(1);
            require(f.amount(food[0]) == 2 && f.player.getHitpoints() - 10 == food[1], "a second bite of " + food[0] + " within the food delay is refused");
        }
        // Drinks: {item, heal (engine HP), strength after, attack after, leftover} at base 99 Attack/Strength.
        // Asgarnian ale: +2 + 1% Strength (101), -(2 + 5%) Attack (93), 240 LP; a keg has "the exact same effects";
        // Drunk Dragon: +1 + 7% Strength (106), -(3 + 2%) Attack (95), 800 LP.
        for (int[] drink : new int[][]{{1905, 24, 101, 93, 1919}, {5785, 24, 101, 93, 5783}, {2092, 80, 106, 95, 2026}}) {
            reset(f, 1); f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99); f.give(drink[0], 1); f.run(2);
            f.player.setHitpoints(10); f.player.addFoodDelay(0);
            f.itemOption(f.slot(drink[0]), 1); f.run(1);
            require(f.amount(drink[0]) == 0 && f.amount(drink[4]) == 1, "drinking " + drink[0] + " leaves " + drink[4]);
            require(f.player.getHitpoints() - 10 == drink[1], "drinking " + drink[0] + " heals " + drink[1] * 10 + " LP (" + (f.player.getHitpoints() - 10) * 10 + ")");
            require(f.player.getSkills().getLevel(Skills.STRENGTH) == drink[2] && f.player.getSkills().getLevel(Skills.ATTACK) == drink[3],
                    "drinking " + drink[0] + " boosts Strength to " + drink[2] + " and drains Attack to " + drink[3] + " (" + f.player.getSkills().getLevel(Skills.STRENGTH) + "/" + f.player.getSkills().getLevel(Skills.ATTACK) + ")");
        }
        f.level(Skills.ATTACK, 1); f.level(Skills.STRENGTH, 1);
    }

    // ------------------------------------------------------------------ Gnome Restaurant deliveries

    private static long longAt(byte[] d, int o) { long v = 0; for (int i = 0; i < 8; i++) v = (v << 8) | (d[o + i] & 255); return v; }
    private static int intAt(byte[] d, int o) { return ((d[o] & 255) << 24) | ((d[o + 1] & 255) << 16) | ((d[o + 2] & 255) << 8) | (d[o + 3] & 255); }

    /**
     * Gianne Jnr (trained player): an easy order (customer and dish pinned to the tables' first rows: Burkor, toad crunchies),
     * the Aluft aloft box, delivery for "Cooking experience equal to the experience that was received for cooking the
     * delivered item" (100), a coin tip, the twelfth credit's reward token and its delivery, a refusal's five-minute wait,
     * and a hard order's 11-minute expiry.
     */
    private static void restaurant(Native950QuestTestFixture f) throws Exception {
        reset(f, 50);
        NOW[0] = 20_000L * 38_400_000L;
        Native950FeatureState.put(f.player, 336, new byte[]{1, 6, 6, 1}); // both trainings finished (feature tag 336)
        NPC gianne = NPC.createNative950Diagnostic(16900, new WorldTile(2439, 3502, 1));
        Native950World.getInstance().addAuthoredNpc(gianne, null, 0);
        converse(f, gianne, 1, 1); // easy; "Easy-peasy! I'll get started."
        byte[] st = Native950FeatureState.stored(f.player).get(337);
        require(f.amount(9477) == 1 && st != null && st[1] == 1 && intAt(st, 2) == 4601 && intAt(st, 6) == 2217, "an easy order: Burkor wants toad crunchies, in an Aluft aloft box");
        require(longAt(st, 10) == NOW[0] + 6 * 60_000L, "an easy order runs for 6 minutes");
        // Eleven credits already: this delivery's twelfth earns the reward token.
        st[34] = 0; st[35] = 0; st[36] = 0; st[37] = 11; Native950FeatureState.put(f.player, 337, st);
        NPC burkor = NPC.createNative950Diagnostic(4601, new WorldTile(gianne.getX(), gianne.getY() - 3, 1));
        Native950World.getInstance().addAuthoredNpc(burkor, null, 0);
        f.give(2217, 1); double before = f.xp(Skills.COOKING); f.run(2); f.frames.clear();
        f.talk(burkor);
        require(f.amount(2217) == 0 && f.amount(9477) == 0 && f.amount(995) >= 2, "delivering hands over the crunchies and the box for a coin tip");
        require(near(gained(f, before), 100), "a delivery repeats the dish's 100 Cooking XP (" + gained(f, before) + ")");
        require(f.amount(9474) == 1, "the twelfth credit gives the reward token");
        st = Native950FeatureState.stored(f.player).get(337);
        require(intAt(st, 34) == 12 && st[1] == 0, "12 credits, no order running");
        f.run(2); f.frames.clear();
        f.itemOption(f.slot(9474), option(9474, "Activate")); f.run(1);
        require(f.amount(9474) == 0 && f.said("You have made your order, please be patient while the gnome finds you."), "activating the token orders food " + f.messages());
        f.run(10);
        // The pinned roll (0) picks a drink (1 in 4) and the first of them, a Fruit Blast.
        require(f.amount(2084) == 1, "one item of gnome food arrives for 12 credits");
        // Refusing an easy order: five minutes before another easy one.
        f.player.getDialogueManager().finishDialogue(); f.run(1);
        converse(f, gianne, 1, 2, 2); // easy; "I don't think I can complete this one."; "Yes I'm sure"
        st = Native950FeatureState.stored(f.player).get(337);
        require(st[1] == 0 && longAt(st, 18) == NOW[0] + 5 * 60_000L, "refusing an easy order blocks easy orders for 5 minutes");
        // Only a hard job now; it expires after 11 minutes and takes the box back.
        converse(f, gianne, 1, 1); // "I'll give it a go."; "Easy-peasy! I'm on the job."
        st = Native950FeatureState.stored(f.player).get(337);
        require(st[1] == 2 && f.amount(9477) == 1 && longAt(st, 10) == NOW[0] + 11 * 60_000L, "a hard order runs for 11 minutes");
        NOW[0] += 11 * 60_000L + 1; f.run(2); f.frames.clear();
        f.itemOption(f.slot(9477), option(9477, "Check")); f.run(1);
        require(f.amount(9477) == 0 && Native950FeatureState.stored(f.player).get(337)[1] == 0, "the expired order and its box are gone");
        World.removeNPC(gianne); World.removeNPC(burkor);
    }

    // ------------------------------------------------------------------ gnome cooking

    private static void gnomeCrunchies(Native950QuestTestFixture f, WorldObject cooker, WorldObject fire) throws Exception {
        reset(f, 10); f.approach(cooker);
        double start = f.xp(Skills.COOKING);
        // Gianne dough on a crunchy tray -> raw crunchies (0 XP).
        f.give(2165, 1); f.give(2171, 1);
        f.run(2); f.useItemOnItem(2171, 2165); f.run(1);
        require(f.amount(2202) == 1 && f.amount(2165) == 0 && f.amount(2171) == 0, "dough + crunchy tray = raw crunchies");
        // Level gate first: 9 Cooking cannot bake it.
        f.level(Skills.COOKING, 9); f.frames.clear();
        f.run(2); f.useItemOnObject(2202, cooker); f.run(2);
        require(f.amount(2202) == 1 && f.said("You need a Cooking level of 10"), "level 9 cannot bake raw crunchies " + f.messages());
        f.level(Skills.COOKING, 10);
        // A fire refuses every gnome range step.
        f.approach(fire); f.frames.clear(); f.run(2); f.useItemOnObject(2202, fire); f.run(3);
        require(f.amount(2202) == 1 && f.said("You can't cook that on a fire."), "raw crunchies refused on a fire");
        // Bake on the gnome cooker: instant, one item, 30 XP, cooking sequence 897.
        f.approach(cooker); f.frames.clear(); double before = f.xp(Skills.COOKING);
        f.run(2); require(animation(f, () -> f.useItemOnObject(2202, cooker)) == 897, "baking plays the cooking sequence 897");
        f.run(1);
        require(f.amount(2201) == 1 && near(gained(f, before), 30), "raw crunchies bake into a half baked crunchy for 30 XP (" + gained(f, before) + ")");
        // Prepare (cache option 1) opens Make-X category 9742; toad crunchy: 2 toad's legs, gnome spice kept, 30 XP.
        f.give(2152, 2); f.give(2169, 1); before = f.xp(Skills.COOKING);
        require(option(2201, "Prepare") == 1, "half baked crunchy option 1 is Prepare");
        f.run(2); f.itemOption(f.slot(2201), 1); f.run(1);
        require(menu(f).currentCategoryId() == 9742, "Prepare opens the cache crunchy category 9742 (" + menu(f).currentCategoryId() + ")");
        make(f, 9581, 1); f.run(4);
        require(f.amount(9581) == 1 && f.amount(2152) == 0 && f.amount(2169) == 1 && f.amount(2201) == 0, "half made toad crunchy: legs used, spice kept");
        require(near(gained(f, before), 30), "preparing crunchies gives 30 XP (" + gained(f, before) + ")");
        // Heat it: unfinished toad crunchy and the crunchy tray comes back (0 XP).
        before = f.xp(Skills.COOKING); f.run(2); f.useItemOnObject(9581, cooker); f.run(1);
        require(f.amount(9582) == 1 && f.amount(2165) == 1 && f.xp(Skills.COOKING) == before, "heating gives the unfinished crunchy and the tray, 0 XP");
        // Finish with equa leaves: toad crunchies, 40 XP; 100 XP in total.
        f.give(2128, 1); before = f.xp(Skills.COOKING); f.run(2); f.useItemOnItem(2128, 9582); f.run(1);
        require(f.amount(2217) == 1 && f.amount(9582) == 0 && near(gained(f, before), 40), "equa leaves finish toad crunchies for 40 XP");
        require(near(gained(f, start), 100), "toad crunchies total 100 XP (Toad crunchies: \"for 100 Cooking experience\") (" + gained(f, start) + ")");
        // Burning (level 10, chart 118/492 burns) and the "Empty Tray" option.
        f.clearInventory(); f.give(2202, 1); ROLL[0] = 0; before = f.xp(Skills.COOKING);
        f.run(2); f.useItemOnObject(2202, cooker); f.run(1);
        require(f.amount(2199) == 1 && f.xp(Skills.COOKING) == before, "a failed bake is burnt crunchies, no XP");
        f.run(2); f.itemOption(f.slot(2199), option(2199, "Empty Tray")); f.run(1);
        require(f.amount(2199) == 0 && f.amount(2165) == 1, "Empty Tray gives the crunchy tray back");
        // Level 38 never burns (all gnome food stops burning at 38).
        f.level(Skills.COOKING, 38); f.give(2202, 1); f.run(2); f.useItemOnObject(2202, cooker); f.run(1);
        require(f.amount(2201) == 1, "level 38 cannot burn gnome food even on the lowest roll");
        ROLL[0] = 0.99;
    }

    private static void gnomeBatta(Native950QuestTestFixture f, WorldObject cooker) throws Exception {
        reset(f, 26); f.approach(cooker);
        double start = f.xp(Skills.COOKING);
        f.give(2164, 1); f.give(2171, 1); f.run(2); f.useItemOnItem(2171, 2164); f.run(1);
        f.run(2); f.useItemOnObject(2250, cooker); f.run(1);
        require(f.amount(2249) == 1, "raw batta bakes into a half baked batta");
        f.give(2128, 1); f.give(2152, 1); f.give(1985, 1); f.give(2169, 1);
        f.run(2); f.itemOption(f.slot(2249), 1); f.run(1);
        require(menu(f).currentCategoryId() == 9741, "Prepare opens the cache batta category 9741");
        make(f, 9482, 1); f.run(4);
        require(f.amount(9482) == 1, "half made toad batta prepared");
        f.run(2); f.useItemOnObject(9482, cooker); f.run(1);
        require(f.amount(2255) == 1 && f.amount(2164) == 1, "heating the half made toad batta gives the toad batta and the batta tin");
        require(near(gained(f, start), 152), "toad batta totals 152 XP (30 + 40 + 82) (" + gained(f, start) + ")");
    }

    private static void cocktails(Native950QuestTestFixture f, WorldObject cooker) throws Exception {
        reset(f, 32); f.approach(cooker);
        // Fruit Blast: Mix-cocktail (Make-X 9740), 30 XP; Pour with lemon slices + glass, 20 XP, shaker back.
        f.give(2025, 1); f.give(2114, 1); f.give(2102, 1); f.give(2108, 1);
        double before = f.xp(Skills.COOKING);
        require(option(2025, "Mix-cocktail") == 1, "cocktail shaker option 1 is Mix-cocktail");
        f.run(2); f.itemOption(f.slot(2025), 1); f.run(1);
        require(menu(f).currentCategoryId() == 9740, "Mix-cocktail opens the cache cocktail category 9740");
        make(f, 9568, 1); f.run(4);
        require(f.amount(9568) == 1 && f.amount(2025) == 0 && near(gained(f, before), 30), "mixed blast for 30 XP");
        f.give(2106, 1); f.give(2026, 1); before = f.xp(Skills.COOKING);
        f.run(2); f.itemOption(f.slot(9568), option(9568, "Pour")); f.run(1);
        require(f.amount(2084) == 1 && f.amount(2025) == 1 && f.amount(2026) == 0 && near(gained(f, before), 20), "Fruit Blast poured for 20 XP, shaker back");
        // Drunk Dragon: mix, pour, Add-ingreds (pineapple chunks + cream), heat on a range for 130 XP.
        f.clearInventory(); f.give(2025, 1); f.give(2015, 1); f.give(2019, 1); f.give(2126, 1);
        f.run(2); f.itemOption(f.slot(2025), 1); f.run(1); make(f, 9574, 1); f.run(4);
        f.give(2026, 1); f.run(2); f.itemOption(f.slot(9574), option(9574, "Pour")); f.run(1);
        require(f.amount(9575) == 1 && f.amount(2025) == 1, "mixed dragon poured into a glass");
        f.give(2116, 1); f.give(2130, 1); f.run(2); f.itemOption(f.slot(9575), option(9575, "Add-ingreds")); f.run(1);
        require(f.amount(9576) == 1 && f.amount(2116) == 0 && f.amount(2130) == 0, "pineapple chunks and cream garnish the mixed dragon");
        before = f.xp(Skills.COOKING); f.run(2); f.useItemOnObject(9576, cooker); f.run(1);
        require(f.amount(2092) == 1 && near(gained(f, before), 130), "heating the garnished mixed dragon gives a Drunk Dragon for 130 XP");
    }

    // ------------------------------------------------------------------ bacon, cheesecake, sushi, primal, pekin

    private static void extras(Native950QuestTestFixture f, WorldObject cooker) throws Exception {
        reset(f, 99); f.approach(cooker);
        // Two raw bacon (same item) open the bacon Make-X 7552.
        f.give(28635, 1); f.give(28635, 1); double before = f.xp(Skills.COOKING);
        int a = f.player.getInventory().items.lookupSlot(28635), b = -1;
        for (int s = a + 1; s < 28; s++) { Item i = f.player.getInventory().getItem(s); if (i != null && i.getId() == 28635) b = s; }
        f.run(2); useSlots(f, a, b); f.run(1);
        require(menu(f).currentCategoryId() == 7552, "raw bacon on raw bacon opens category 7552 (" + menu(f).currentCategoryId() + ")");
        make(f, 28636, 1); f.run(4);
        require(f.amount(28636) == 1 && f.amount(28635) == 0 && near(gained(f, before), 1), "raw bacon stack for 1 XP");
        // Cheesecake: biscuits + cream cheese + pot of cream with a cake tin, 170 XP (needs Chef's Assistant partial).
        Native950QChefsAssistant chefs = Native950QChefsAssistant.module();
        require(chefs != null, "Chef's Assistant module registered");
        chefs.set(f.player, Native950QChefsAssistant.PARTIAL, 0);
        f.clearInventory(); f.give(47385, 1); f.give(47425, 1); f.give(2130, 1); f.give(1887, 1); before = f.xp(Skills.COOKING);
        f.run(2); f.useItemOnItem(47385, 47425); f.run(1);
        make(f, 47387, 1); f.run(4);
        require(f.amount(47387) == 1 && f.amount(1887) == 1 && near(gained(f, before), 170), "cheesecake for 170 XP, cake tin kept (" + gained(f, before) + ")");
        // Great maki: raw great white shark + seaweed, 150 XP (Make-X 9964 "Sushi").
        f.clearInventory(); f.give(34727, 1); f.give(401, 1); before = f.xp(Skills.COOKING);
        f.run(2); f.useItemOnItem(401, 34727); f.run(1);
        require(menu(f).currentCategoryId() == 9964, "seaweed on a raw great white shark opens the Sushi category 9964");
        make(f, 34734, 1); f.run(4);
        require(f.amount(34734) == 1 && near(gained(f, before), 150), "great maki for 150 XP");
        // Biscuits bake on a range (level 32, 100 XP); pekin rows exist (91, 30 XP).
        Native950CookingTable.Row biscuits = Native950CookingTable.forProduct(47385), pekin = Native950CookingTable.forProduct(38581);
        require(biscuits != null && biscuits.level == 32 && near(biscuits.xp, 100) && biscuits.station == Native950CookingTable.Station.RANGE, "biscuits bake on a range");
        require(pekin != null && pekin.level == 91 && near(pekin.xp, 30), "cooked pekin 91 / 30 XP");
        require(Native950CookingTable.churnFor(47425) != null && Native950CookingTable.churnFor(47425).level == 32, "cream cheese churns at 32");
        // Primal starter at a range: 99, 800 XP.
        f.clearInventory(); for (int id : new int[]{47972, 48933, 48931, 48929}) f.give(id, 1); before = f.xp(Skills.COOKING);
        f.run(2); f.useItemOnObject(48933, cooker); f.run(1);
        make(f, 48682, 1); f.run(8);
        require(f.amount(48682) == 1 && near(gained(f, before), 800), "primal starter for 800 XP (" + gained(f, before) + ")");
    }

    // ------------------------------------------------------------------ ogre spit-roast

    /** Raw chompy on the free spit-roast (multiloc 6895, varbit 10469): 9 ticks, 140 XP; a failure is a ruined chompy + 2.5 XP. */
    private static void spitRoast(Native950QuestTestFixture f) throws Exception {
        reset(f, 30);
        WorldObject spit = object(6895, 2445, 3055, 0);
        f.approach(spit);
        f.give(2876, 2); double before = f.xp(Skills.COOKING); ROLL[0] = 0.99;
        f.run(2); useOn(f, 2876, spit, 3375); f.run(1);
        require(f.varbits.get(10469) != null && f.varbits.get(10469) == 1, "the spit shows the roasting raw chompy (varbit 10469 = 1)");
        f.run(9);
        require(f.amount(2878) == 1 && near(gained(f, before), 140), "the spit-roast cooks a chompy for 140 XP (" + gained(f, before) + ")");
        f.run(3); before = f.xp(Skills.COOKING); ROLL[0] = 0;
        useOn(f, 2876, spit, 3375); f.run(11);
        require(f.amount(2880) == 1 && near(gained(f, before), 2.5), "a failed spit-roast chompy is ruined, 2.5 XP (" + gained(f, before) + ")");
        ROLL[0] = 0.99;
    }

    // ------------------------------------------------------------------ brewing

    private static int vat(Native950QuestTestFixture f) { Integer v = f.varbits.get(80); return v == null ? -1 : v; }
    private static int barrel(Native950QuestTestFixture f) { Integer v = f.varbits.get(82); return v == null ? -1 : v; }
    private static int form(int multiloc, int value) {
        int[] tf = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(multiloc).transforms;
        return tf[value];
    }

    private static void brewing(Native950QuestTestFixture f) throws Exception {
        reset(f, 24);
        WorldObject vat = object(7494, 2917, 10194, 1), barrelObject = object(7431, 2917, 10193, 1), valve = object(7442, 2918, 10193, 1);
        f.approach(vat);
        NOW[0] = 10_000L * 38_400_000L + 1_000; OUTCOME[0] = 100;
        // Brew: left-click "Brew" on the empty vat (form 7437) opens Make-X 10817; Asgarnian ale needs 2 water, 2 malt, 4 hops, yeast.
        f.give(1929, 2); f.give(6008, 2); f.give(5996, 4); f.give(5767, 1);
        double before = f.xp(Skills.COOKING);
        f.run(2); f.objectClick(vat, 1, 7437); f.run(1);
        require(menu(f).currentCategoryId() == 10817, "Brew opens the cache brewing category 10817 (" + menu(f).currentCategoryId() + ")");
        make(f, 1905, 1); f.run(7);
        require(f.amount(5996) == 0 && f.amount(6008) == 0 && f.amount(5767) == 0 && f.amount(1925) == 2 && f.amount(1931) == 1, "ingredients go into the vat; buckets and the pot come back");
        require(near(gained(f, before), 9), "9 XP upon brewing (" + gained(f, before) + ")");
        require(vat(f) == 11, "vat varbit 80 shows Asgarnian ale fermenting (11, " + vat(f) + ")");
        require(Native950FeatureState.stored(f.player).get(335) != null, "brewing state saved in feature tag 335");
        f.frames.clear(); f.run(2); f.objectClick(vat, 1, form(7494, 11)); f.run(2);
        require(f.said("Asgarnian Ale is fermenting in this vat."), "Look in shows the vat's examine line " + f.messages());
        // Two 640-minute boundaries: still fermenting (second form); three: done.
        NOW[0] += 2 * 38_400_000L; publishBrewing(f.player); f.drain();
        require(vat(f) == 12, "second fermenting form after a boundary (" + vat(f) + ")");
        // Premature valve turn asks first.
        f.approach(valve); f.frames.clear(); f.run(2); f.objectClick(valve, 1, 7442); f.run(3);
        require(f.player.getDialogueManager().hasDialogue() || Native950OptionSelector.isOpen(f.player), "turning the valve early asks \"Are you sure you want to drain the vat?\" (chat " + f.dialogue() + ", " + f.messages() + ")");
        pick(f, 2); // No
        require(vat(f) == 12, "answering No keeps the brew");
        f.player.getDialogueManager().finishDialogue();
        NOW[0] += 38_400_000L; publishBrewing(f.player); f.drain();
        require(vat(f) == 13, "after three 640-minute boundaries the vat holds Asgarnian ale (13, " + vat(f) + ")");
        // Valve: the ale runs into the barrel (8 pints), 248 XP on draining.
        before = f.xp(Skills.COOKING); f.run(2); f.objectClick(valve, 1, 7442); f.run(2);
        require(vat(f) == 0 && barrel(f) == 8 + 8 + 7, "the valve empties the vat into the barrel (barrel varbit " + barrel(f) + ")");
        require(near(gained(f, before), 248), "248 XP upon draining (" + gained(f, before) + ")");
        // Beer glasses: one per pint; then a calquat keg takes 4 and another the last 1.
        f.give(1919, 3); f.run(2); useOn(f, 1919, barrelObject, form(7431, barrel(f))); f.run(12);
        require(f.amount(1905) == 3 && f.amount(1919) == 0 && barrel(f) == 8 + 8 + 4, "three glasses of Asgarnian ale (barrel " + barrel(f) + ")");
        f.give(5769, 2); f.run(2); useOn(f, 5769, barrelObject, form(7431, barrel(f))); f.run(12);
        require(f.amount(5785) == 1 && f.amount(5779) == 1 && barrel(f) == 0, "kegs take 4 and 1 doses: Asgarnian ale (4) and (1)");
    }

    private static Native950QuestTestFixture relogBrewing(Native950QuestTestFixture f) throws Exception {
        // Cider with The Stuff: mature roll (OUTCOME 20 < 16 + 82), persisted across a relog.
        reset(f, 14); OUTCOME[0] = 20;
        WorldObject vat = object(7494, 2917, 10194, 1);
        f.approach(vat);
        f.give(6008, 2); f.give(5992, 4); f.give(5767, 1); f.give(8988, 1);
        f.run(2); f.objectClick(vat, 1, 7437); f.run(1); make(f, 5765, 1); f.run(7);
        require(f.amount(8988) == 0 && f.amount(1925) == 4 && vat(f) == 59, "mature cider brewing, apple mush buckets back (vat " + vat(f) + ")");
        Native950QuestTestFixture g = f.relog("cook15b");
        require(Native950FeatureState.stored(g.player).get(335) != null, "brewing state survives the save codec");
        g.frames.clear(); publishBrewing(g.player); g.drain();
        require(g.varbits.get(80) != null && g.varbits.get(80) == 59, "vat varbit republished after relog");
        NOW[0] += 17L * 38_400_000L; publishBrewing(g.player); g.drain();
        require(g.varbits.get(80) == 58 + 4, "with The Stuff the mature cider is ready by 16 boundaries (" + g.varbits.get(80) + ")");
        return g;
    }

    private static void appleBarrel(Native950QuestTestFixture f) throws Exception {
        reset(f, 14);
        WorldObject apples = object(7403, 2914, 10192, 1);
        f.approach(apples);
        f.give(1955, 4); f.give(1925, 1);
        f.run(2); f.objectClick(apples, 1, 7403); f.run(1);
        require(menu(f).currentCategoryId() == 10816, "the apple barrel opens the cache category 10816 (" + menu(f).currentCategoryId() + ")");
        make(f, 5992, 1); f.run(4);
        require(f.amount(5992) == 1 && f.amount(1955) == 0, "4 cooking apples + a bucket = apple mush");
        f.run(2); f.itemOption(f.slot(5992), option(5992, "Empty")); f.run(1);
        require(f.amount(5992) == 0 && f.amount(1925) == 1, "Empty gives the bucket back " + f.messages());
    }

    private static void brewers(Native950QuestTestFixture f) throws Exception {
        reset(f, 1);
        NPC blandebir = NPC.createNative950Diagnostic(2321, new WorldTile(2915, 10194, 1));
        Native950World.getInstance().addAuthoredNpc(blandebir, null, 0);
        f.give(1931, 2); f.give(995, 30); f.frames.clear();
        f.talk(blandebir);
        require(f.dialogue() == 1184, "Blandebir greets");
        f.cont();
        pick(f, 4); // Can you sell me any ale yeast?
        f.cont(); f.cont(); // player line, "I'll want 25 coins for each pot of yeast."
        pick(f, 2); // Fill all your pots
        f.run(1);
        require(f.amount(5767) == 1 && f.amount(1931) == 1 && f.amount(995) == 5, "one pot filled for 25 coins, then the money ran out");
        require(f.said("You can not afford that."), "the red 'You can not afford that.' line " + f.messages());
        f.player.getDialogueManager().finishDialogue();
        World.removeNPC(blandebir);
    }

    private static void pick(Native950QuestTestFixture f, int row) {
        if (Native950OptionSelector.isOpen(f.player)) f.select(row); else f.choose(row);
        f.run(1);
    }
}
