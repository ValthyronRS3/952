package com.rs.game.player.client;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Cooking;
import com.rs.game.player.actions.Cooking.Cookables;
import com.rs.game.player.client.Native950CookingTable.Kind;
import com.rs.game.player.client.Native950CookingTable.Row;
import java.util.*;

/**
 * Ordinary Cooking on the original ActionManager and inventory boundary, driven by the
 * fourth-pass tables in {@link Native950CookingTable}. Base experience is the wiki/cache value:
 * the inherited 0.4 multiplier was removed in the fourth pass (see reports/cooking.md).
 */
public final class Native950Cooking {
    private Native950Cooking() { }

    /** Every 950 station spells its Cook option differently; all five spellings are retail. */
    public static boolean isCookOption(String option) {
        if (option == null) return false;
        String normalised = option.trim().replace('-', ' ').toLowerCase(Locale.ROOT);
        return normalised.equals("cook") || normalised.equals("cook at") || normalised.equals("cook on");
    }

    public static boolean isCookingObject(WorldObject object) {
        if (object == null || object.getType() < 0 || object.getType() > 22) return false;
        if (Native950Firemaking.isFireObject(object)) return true;
        try {
            ObjectDefinitions d = object.getDefinitions();
            if (!d.loaded || d.transforms != null || d.sizeX < 1 || d.sizeY < 1 || d.sizeX > 16 || d.sizeY > 16) return false;
            if (d.name == null || "null".equalsIgnoreCase(d.name)) return false;
            if (d.options != null) for (String option : d.options) if (isCookOption(option)) return true;
            return false;
        } catch (RuntimeException missing) { return false; }
    }

    /** The 910 enum is kept only so the existing acceptance counts and tests keep their meaning. */
    public static boolean supports(Cookables c) {
        return c != null && !Native950CookingTable.forRaw(c.getRawItem().getId()).isEmpty();
    }

    public static boolean supportsRaw(int rawId) { return Native950ProductionProteans.protein(rawId) || !Native950CookingTable.forRaw(rawId).isEmpty() || Native950ArcCooking.supportsRaw(rawId) // big8 arc
            || Native950CookingGnome.stationInput(rawId) || Native950CookingSkills15.supportsRaw(rawId); } // SKILLS15 cooking: gnome range steps, primal courses

    static boolean eligible(Row row, WorldObject object) {
        return eligible(row, Native950CookingTable.isFire(object));
    }

    static boolean eligible(Row row, boolean fire) {
        if (row == null) return false;
        if (row.station == Native950CookingTable.Station.RANGE && fire) return false;
        if (row.station == Native950CookingTable.Station.FIRE && !fire) return false;
        return true;
    }

    public static List<Row> available(Player player, WorldObject object) {
        if (!isCookingObject(object) || player == null) return Collections.emptyList();
        List<Row> found = new ArrayList<Row>();
        for (Row row : Native950CookingTable.rows())
            if (eligible(row, object) && player.getInventory().containsItem(row.raw, 1)) found.add(row);
        return found;
    }

    public static Native950ProductionMenu.Choice choice(Player player, WorldObject object, Row row) {
        double xp = experience(player, object, row);
        Native950Production.Recipe preview = new Native950Production.Recipe(
                "Cook " + Native950Production.name(row.product), Skills.COOKING, row.level, xp, 897, row.ticks,
                new Item[]{new Item(row.raw, 1)}, row.outputs(false));
        return new Native950ProductionMenu.Choice(
                "Cook " + Native950Production.name(row.product) + " (level " + row.level + ")", preview,
                n -> start(player, object, row.raw, row.product, n));
    }

    public static List<Native950ProductionMenu.Choice> choices(Player player, WorldObject object) {
        Native950ProductionPortables.attune(player,object);
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        for (Row row : available(player, object)) choices.add(choice(player, object, row));
        choices.addAll(Native950ArcCooking.choices(player, object)); // big8 arc: batch recipes (fish oil, gumbo, shark soup)
        choices.addAll(Native950CookingSkills15.choices(player, object, -1)); // SKILLS15 cooking: primal feast courses (range)
        return choices;
    }

    /** Item-on-station: one entry per product this raw item can become at this station. */
    public static List<Native950ProductionMenu.Choice> choices(Player player, WorldObject object, int rawId) {
        Native950ProductionPortables.attune(player,object);
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        if (!isCookingObject(object)) return choices;
        for (Row row : Native950CookingTable.forRaw(rawId)) if (eligible(row, object)) choices.add(choice(player, object, row));
        choices.addAll(Native950ArcCooking.choices(player, object, rawId)); // big8 arc
        choices.addAll(Native950CookingSkills15.choices(player, object, rawId)); // SKILLS15 cooking: primal feast courses (range)
        return choices;
    }

    public static boolean start(Player player, WorldObject object, int rawId, int quantity) {
        for (Row row : Native950CookingTable.forRaw(rawId))
            if (eligible(row, object)) return start(player, object, rawId, row.product, quantity);
        List<Row> rows = Native950CookingTable.forRaw(rawId);
        return !rows.isEmpty() && start(player, object, rawId, rows.get(0).product, quantity);
    }

    public static boolean start(Player player, WorldObject object, int rawId, int productId, int quantity) {
        return player != null && player.isNative950() && quantity > 0 && quantity <= 10000
                && row(rawId, productId) != null && isCookingObject(object)
                && player.getActionManager().setAction(new Cooking(object, new Item(rawId, 1), false, quantity, productId));
    }

    static Row row(int rawId, int productId) {
        for (Row row : Native950CookingTable.forRaw(rawId)) if (row.product == productId) return row;
        return null;
    }

    /**
     * Player-lit fires (bonfires) pay a tenth more, a portable range 21% more, and the Sous chef's outfit adds
     * its percentage (RS wiki pass, {@link Native950CookingBoosts}); the base is the wiki value for this
     * station kind (beltfish pays 165 on a fire and 180 on a range).
     */
    static double experience(Player player, WorldObject object, Row row) {
        return Native950CookingBoosts.experience(player, object, Native950ConstructionFortBenefits.kitchenBase(player, row.product, baseExperience(object, row))); // SKILLS11P2 construction: Kitchen tier 3
    }

    static double baseExperience(WorldObject object, Row row) {
        return row.xp(Native950CookingTable.isFire(object) ? Kind.FIRE : Kind.RANGE);
    }

    /**
     * Refusal for a station or row the player may not use yet, or null. The Lumbridge Castle range needs Cook's
     * Assistant (Cooking range (Lumbridge Castle): "requires completion of the Cook's Assistant quest"), which is
     * native; a record's quest requirement (param 2641 = 61) is enforced only for a quest this port implements.
     */
    static String refusal(Player player, WorldObject object, Row row) {
        if (!Native950CooksAssistant.mayUseStation(player, object)) return Native950CooksAssistant.STATION_REFUSAL;
        if (row != null && row.gateType != 0) {
            java.util.function.Function<Player, String> gate = Native950FletchingGates.gate(row.gateType, row.gateId);
            if (gate != null) return gate.apply(player);
        }
        return null;
    }

    // ------------------------------------------------------------------ SKILLS15 cooking (4 Oct 2026)

    /** Fire (RS3 wiki, trivia): "... giving players the error message "You can't cook that on a fire."" */
    public static final String CANNOT_COOK_ON_FIRE = "You can't cook that on a fire.";
    static final int COOKED_MEAT = 2142, BURNT_MEAT = 2146, RAW_KARAMBWANJI = 3150, SKEWERED_CHOMPY = 7230, RAW_CHOMPY = 2876;
    /** The burn roll; acceptance programs pin it. */
    static java.util.function.DoubleSupplier random = Math::random;

    /**
     * The chat line for a burnt item. Karambwanji (RS3 wiki): "When a karambwanji is burnt, it becomes ashes in the player's
     * inventory and the player receives the message "You accidentally burn the karambwanji to ashes."". Every other food
     * keeps the generic line (APPROX (wiki silent): no page publishes the general burn message).
     */
    static String burnMessage(Row row) {
        if (row != null && row.raw == RAW_KARAMBWANJI) return "You accidentally burn the karambwanji to ashes.";
        return "Oops! You accidentally burn the food.";
    }

    /** Cooked chompy (both recipes): "If you fail, you get a ruined chompy and 2.5 Cooking experience instead." */
    static double failureExperience(Row row) {
        return row != null && row.raw == SKEWERED_CHOMPY ? 2.5 : 0;
    }

    /** Tier-2 Fort Forinthry kitchen in effect (Template:Kitchen tiers: "3% reduced chance to burn food while cooking in the Kitchen"). */
    static boolean fortKitchen(Player player) {
        return player != null && Native950ConstructionFortBenefits.tier(player, "kitchen") >= 2
                && Native950ConstructionFortBenefits.inKitchen(player);
    }

    /**
     * Item-on-station pre-route, true when it handled the use itself: a gnome cooking item takes its single instant range
     * step ({@link Native950CookingGnome#cook}); a raw item that has rows but none for this station kind is refused on a fire
     * with the Fire page's "You can't cook that on a fire.".
     */
    public static boolean useOnStation(Player player, WorldObject object, int rawId) {
        if (player == null || !isCookingObject(object)) return false;
        if (Native950CookingGnome.stationInput(rawId)) { Native950CookingGnome.cook(player, object, rawId); return true; }
        // A raw item whose only row here has no Make-X category in the 950 cache (cooked meat burnt on purpose, raw oomlie,
        // raw chompy cooked directly) has no production screen: the use starts on the whole backpack at once.
        List<Native950ProductionMenu.Choice> offered = choices(player, object, rawId);
        if (offered.size() == 1 && offered.get(0).recipe() != null && offered.get(0).recipe().produced().length > 0
                && Native950ProductionUiCatalog.forProduct(offered.get(0).recipe().produced()[0].getId()).isEmpty()) {
            Row only = null;
            for (Row row : Native950CookingTable.forRaw(rawId)) if (eligible(row, object) && row.product == offered.get(0).recipe().produced()[0].getId()) only = row;
            if (only != null) { start(player, object, rawId, only.product, Math.max(1, player.getInventory().getNumberOf(rawId))); return true; }
        }
        if (!Native950CookingTable.isFire(object)) return false;
        List<Row> rows = Native950CookingTable.forRaw(rawId);
        if (rows.isEmpty() || Native950ProductionProteans.protein(rawId) || Native950ArcCooking.supportsRaw(rawId)) return false;
        for (Row row : rows) if (eligible(row, true)) return false;
        player.sendMessage(CANNOT_COOK_ON_FIRE);
        return true;
    }

    /** Compatibility adapter for the third-pass tests; the table is the real source. */
    static boolean needsRange(Cookables food) {
        if (food == null) return false;
        for (Row row : Native950CookingTable.forRaw(food.getRawItem().getId()))
            if (row.station == Native950CookingTable.Station.RANGE) return true;
        return false;
    }

    /** Compatibility adapter for the third-pass tests; the table is the real source. */
    static double burnChance(Cookables c, int level, boolean fire) {
        List<Row> rows = c == null ? Collections.<Row>emptyList() : Native950CookingTable.forRaw(c.getRawItem().getId());
        if (rows.isEmpty()) return 0;
        return Native950CookingTable.burnChance(rows.get(0), level, fire ? Kind.FIRE : Kind.RANGE, false, false);
    }

    /** Compatibility adapter for the third-pass tests; the table is the real source. */
    static int delay(Cookables c, int level) {
        List<Row> rows = c == null ? Collections.<Row>emptyList() : Native950CookingTable.forRaw(c.getRawItem().getId());
        return rows.isEmpty() ? 4 : rows.get(0).ticks;
    }

    /** One original Cooking instance; no second task/timer loop. */
    public static final class Journey {
        private final WorldObject object;
        private final Row cook;
        private int remaining;
        private WorldTile origin;
        public Journey(WorldObject object, int rawId, int quantity) { this(object, rawId, -1, quantity); }
        public Journey(WorldObject object, int rawId, int productId, int quantity) {
            this.object = object;
            Row selected = productId > 0 ? row(rawId, productId) : null;
            if (selected == null) for (Row row : Native950CookingTable.forRaw(rawId))
                if (eligible(row, object)) { selected = row; break; }
            this.cook = selected;
            this.remaining = quantity;
        }
        public boolean start(Player player) {
            if (cook == null || !isCookingObject(object) || remaining < 1) return false;
            origin = new WorldTile(player);
            if (!process(player)) return false;
            int route = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(),
                    player.getSize(), new ObjectStrategy(object), false);
            if (route != 0 || RouteFinder.lastIsAlternative()) return false;
            player.faceObject(object);
            player.sendMessage("You attempt to cook the food...");
            if (burnChance(player) > 0) player.sendMessage("At your current Cooking level, some of this food may burn.");
            return true;
        }
        double burnChance(Player player) {
            // SKILLS15 cooking: the tier-2 Fort Forinthry kitchen raises the chart's low and high values by 3% (Cooking,
            // "Preventing burning": "reduces burn chance by 3%, by increasing the low and high values ... subject to integer
            // rounding"), inside Native950CookingTable.burnChance instead of scaling the final burn chance.
            if (Native950LeagueRelics.neverBurnFood(player)) return 0;
            return Native950CookingTable.burnChance(cook, Native950LeagueRelics.productionLevel(player, Skills.COOKING, player.getSkills().getLevel(Skills.COOKING)),
                    Native950CookingTable.kind(object), Native950CookingTable.gauntlets(player), Native950CookingTable.cape(player),
                    fortKitchen(player));
        }
        public boolean process(Player player) {
            if (cook == null || origin == null || remaining < 1 || !player.isActive() || player.hasFinished() || player.isDead() || player.isLocked()
                    || player.getNextWorldTile() != null || player.getNextForceMovement() != null || player.isNative950ForceMovementActive()
                    || player.hasWalkSteps() || !player.matches(origin) || !Native950Woodcutting.current(object)
                    || !Native950Woodcutting.inReach(player, object)) return false;
            if (cook.station == Native950CookingTable.Station.RANGE && Native950CookingTable.isFire(object)) {
                player.sendMessage(CANNOT_COOK_ON_FIRE); return false; } // SKILLS15 cooking: Fire (trivia) error message
            if (cook.station == Native950CookingTable.Station.FIRE && !Native950CookingTable.isFire(object)) {
                player.sendMessage("You can only cook this on a fire."); return false; }
            if (player.getSkills().getLevel(Skills.COOKING) < cook.level) {
                player.sendMessage("You need a Cooking level of " + cook.level + " to cook this."); return false; }
            String refused = refusal(player, object, cook);
            if (refused != null) { player.sendMessage(refused); return false; }
            if (!player.getInventory().containsItem(cook.raw, 1)) return false;
            Item[] consumed = new Item[]{new Item(cook.raw, 1)};
            if (!Native950Skilling.canExchange(player, consumed, cook.outputs(false))
                    || (cook.burns() && !Native950Skilling.canExchange(player, consumed, cook.outputs(true)))) {
                player.sendMessage("You need more backpack space to continue cooking."); return false; }
            return true;
        }
        public int cook(Player player) {
            if (!process(player)) return -1;
            boolean burnt = burnChance(player) > random.getAsDouble() * 100; // SKILLS15 cooking: test seam (Math.random in production)
            if (!Native950Skilling.exchange(player, new Item[]{new Item(cook.raw, 1)}, cook.outputs(burnt))) {
                player.sendMessage("You need more backpack space to continue cooking."); return -1; }
            player.setNextAnimation(new Animation(897)); player.faceObject(object);
            if (burnt) {
                Native950LeaguesGlobal.burnedFood(player);
                player.sendMessage(cook.always && cook.raw == 2337
                    ? "The meat is far too delicate to cook like this. Perhaps you should wrap something around it to protect it from the heat."
                    : burnMessage(cook));
                // SKILLS15 cooking: Cooked chompy, success chance: "If you fail, you get a ruined chompy and 2.5 Cooking
                // experience instead."
                double failXp = failureExperience(cook);
                if (failXp > 0) Native950ProductionGloves.award(player, Skills.COOKING, failXp);
            } else if (cook.raw == COOKED_MEAT && cook.product == BURNT_MEAT) {
                // SKILLS15 cooking: Burnt meat: cooking cooked meat on purpose, "displaying the chatbox message "You deliberately
                // burn the nicely cooked meat"" (0 XP, Burnt meat infobox; the Cooking page quotes it with a full stop).
                player.sendMessage("You deliberately burn the nicely cooked meat.");
                Native950LeaguesGlobal.burnedFood(player);
            } else {
                // Fourth pass: the wiki/cache base value, with the bonfire bonus where it applies.
                // RS wiki pass: portable range and Sous chef's outfit bonuses; urns fill from the base value only.
                double base = baseExperience(object, cook);
                boolean effigy = Native950DndEffigy.filling(player, Skills.COOKING);
                Native950ProductionGloves.award(player,Skills.COOKING,experience(player,object,cook));
                Native950SkillingPets.experience(player,Skills.COOKING,base);
                if (!effigy) Native950CookingBoosts.fillUrn(player, cook.level, base);
                Native950CookingBoosts.duplicate(player, object, cook.product);
                player.addFoodCooked();
                Native950AchievementEvents.produced(player,Skills.COOKING,new Item[]{new Item(cook.raw,1)},cook.outputs(false));
                Native950AchievementCooking.cooked(player,object,cook.raw,cook.product);
                player.sendMessage("You successfully cook the food.");
            }
            remaining--;
            // ActionManager waits the returned number of ticks and then processes, so a wiki
            // cadence of N ticks per item is returned as N-1.
            return Math.max(0, cook.ticks - 1);
        }
        public void stop(Player player) { player.setNextAnimation(new Animation(-1)); player.clickedObject = null; }
    }
}
