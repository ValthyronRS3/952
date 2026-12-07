package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The Ectofuntus north of Port Phasmatys: 400% of the base Prayer experience for one bonemeal or
 * demonic ash plus one bucket of slime per worship, five ecto-tokens each (wiki "Ectofuntus").
 * Buckets of slime are drawn one per tick from the Pool of Slime and no empty pot or bucket is
 * needed or returned, matching the modern game.
 */
public final class Native950Ectofuntus {
    public static final int SLIME = 4286, ECTO_TOKEN = 4278;
    public static final int ECTOFUNTUS = 5282, HOPPER = 11162, GRINDER = 11163, BIN = 11164, POOL = 17119;
    public static final int GHOST_DISCIPLE = 1686;
    /** Tokens granted per worship (wiki "Ecto-token"). */
    public static final int TOKENS_PER_WORSHIP = 5;
    private static final Item[] NOTHING = new Item[0];
    /** Local cadences: the wiki publishes rates, not tick counts. See reports/prayer.md. */
    static final int WORSHIP_TICKS = 4, GRIND_TICKS = 3;

    private Native950Ectofuntus() { }

    private static boolean object(WorldObject object, int id, int size, String... options) {
        if (object == null || object.getId() != id || (object.getType() != 10 && object.getType() != 22)) return false;
        if (!Native950PrayerAssets.pin("object", id)) return false;
        ObjectDefinitions definition = object.getDefinitions();
        if (!definition.loaded || definition.transforms != null || definition.options == null
                || definition.options.length < options.length || definition.sizeX * definition.sizeY != size) return false;
        for (int i = 0; i < options.length; i++) if (!options[i].equalsIgnoreCase(definition.options[i])) return false;
        return true;
    }

    public static boolean isEctofuntus(WorldObject o) { return object(o, ECTOFUNTUS, 16, "Worship"); }
    public static boolean isHopper(WorldObject o) { return object(o, HOPPER, 2, "Fill"); }
    public static boolean isGrinder(WorldObject o) { return object(o, GRINDER, 2, "Wind", "Status", "Settings"); }
    public static boolean isBin(WorldObject o) { return object(o, BIN, 2, "Empty"); }
    public static boolean isPool(WorldObject o) { return object(o, POOL, 1, "Use slime"); }

    public static boolean handles(WorldObject object, int option) {
        if (option < 1 || option > 5) return false;
        if (option == 1) return isEctofuntus(object) || isHopper(object) || isBin(object) || isPool(object) || isGrinder(object);
        return option <= 3 && isGrinder(object);
    }

    public static boolean isGhostDisciple(NPC npc, int option) {
        if (npc == null || (option != 1 && option != 2) || npc.getId() != GHOST_DISCIPLE
                || !Native950PrayerAssets.pin("npc", GHOST_DISCIPLE)) return false;
        NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(GHOST_DISCIPLE);
        return definition != null && "Ghost disciple".equals(definition.name);
    }

    public static boolean inReach(Player player, WorldObject object) {
        return Native950Production.Recipe.ready(player) && player.getNextWalkDirection() == -1
                && handles(object, 1) && Native950Mining.current(object) && Native950Mining.inReach(player, object);
    }

    /** Bones go on the hopper or the grinder; bonemeal and demonic ashes go on the Ectofuntus itself. */
    public static boolean acceptsItem(WorldObject object, int itemId) {
        if (isHopper(object) || isGrinder(object)) return grindRecipe(itemId) != null;
        if (isEctofuntus(object)) return worshipRecipe(itemId) != null;
        return false;
    }

    // ---------------------------------------------------------------- grinding

    /** One bone in, one matching pot of bonemeal out. Nothing is ever stranded inside the machine. */
    public static Native950Production.Recipe grindRecipe(int boneId) {
        Native950PrayerRemains.Row row = Native950PrayerRemains.verified(boneId);
        if (row == null || row.ash || !row.ecto || row.bonemeal == 0) return null;
        if (!Native950PrayerAssets.pin("item", row.bonemeal) || !Native950PrayerAssets.pin("sequence", 1649)) return null;
        return new Native950Production.Recipe("Grind " + Native950PrayerAssets.lower(boneId), Skills.PRAYER, 1, 0,
                1649, GRIND_TICKS, new Item[]{new Item(boneId, 1)}, new Item[]{new Item(row.bonemeal, 1)});
    }

    public static List<Native950ProductionMenu.Choice> grindChoices(Player player, WorldObject object) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        if (!inReach(player, object)) return choices;
        Set<Integer> seen = new LinkedHashSet<>();
        for (Item item : player.getInventory().items.getItems()) {
            if (item == null || !seen.add(item.getId())) continue;
            final int id = item.getId();
            Native950Production.Recipe recipe = grindRecipe(id);
            if (recipe == null) continue;
            choices.add(new Native950ProductionMenu.Choice(recipe.label, recipe, n -> startGrind(player, object, id, n)));
        }
        if (choices.isEmpty()) player.sendMessage("You have no bones suitable for grinding.");
        return choices;
    }

    public static boolean startGrind(Player player, WorldObject object, int boneId, int quantity) {
        if (quantity < 1 || quantity > 10000 || !inReach(player, object) || !acceptsItem(object, boneId)) return false;
        final Native950Production.Recipe recipe = grindRecipe(boneId);
        if (recipe == null) return false;
        final WorldObject target = new WorldObject(object);
        player.setNextFaceWorldTile(target);
        return player.getActionManager().setAction(new Native950ProductionAction(recipe, quantity) {
            @Override protected boolean environment(Player p) { return inReach(p, target); }
        });
    }

    /** "Settings" chooses between one bone and the whole backpack, as the retail auto grinder does. */
    public static int grindQuantity(Player player) { return Native950PrayerState.grinderAuto(player) ? 10000 : 1; }

    // ---------------------------------------------------------------- worship

    /** One bonemeal or demonic ash plus one bucket of slime, for four times the base experience. */
    public static Native950Production.Recipe worshipRecipe(int inputId) {
        Native950PrayerRemains.Row row = Native950PrayerRemains.fromBonemeal(inputId);
        boolean ash = false;
        if (row == null) {
            Native950PrayerRemains.Row ashes = Native950PrayerRemains.verified(inputId);
            if (ashes == null || !ashes.ash || !ashes.ecto) return null;
            row = ashes; ash = true;
        }
        if (!Native950PrayerAssets.pin("item", SLIME) || !Native950PrayerAssets.pin("sequence", 1651)) return null;
        if (!ash && !Native950PrayerAssets.pin("item", inputId)) return null;
        return new Native950Production.Recipe("Worship with " + Native950PrayerAssets.lower(inputId), Skills.PRAYER, 1,
                row.ectofuntusExperience(), 1651, WORSHIP_TICKS,
                new Item[]{new Item(inputId, 1), new Item(SLIME, 1)}, NOTHING);
    }

    public static List<Native950ProductionMenu.Choice> worshipChoices(Player player, WorldObject object) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        if (!inReach(player, object)) return choices;
        Set<Integer> seen = new LinkedHashSet<>();
        for (Item item : player.getInventory().items.getItems()) {
            if (item == null || !seen.add(item.getId())) continue;
            final int id = item.getId();
            Native950Production.Recipe recipe = worshipRecipe(id);
            if (recipe == null) continue;
            choices.add(new Native950ProductionMenu.Choice(recipe.label, recipe, n -> startWorship(player, object, id, n)));
        }
        if (choices.isEmpty())
            player.sendMessage("Bring buckets of slime and either bonemeal or demonic ashes to worship here.");
        return choices;
    }

    public static boolean startWorship(Player player, WorldObject object, int inputId, int quantity) {
        if (quantity < 1 || quantity > 10000 || !inReach(player, object) || !isEctofuntus(object)) return false;
        final Native950Production.Recipe recipe = worshipRecipe(inputId);
        if (recipe == null) return false;
        if (Native950PrayerState.tokens(player) + TOKENS_PER_WORSHIP > Native950PrayerState.MAX_TOKENS) {
            player.sendMessage("There isn't room to put any more in. Collect your ecto-tokens from a ghost disciple.");
            return false;
        }
        final WorldObject target = new WorldObject(object);
        player.setNextFaceWorldTile(target);
        return player.getActionManager().setAction(new Native950ProductionAction(recipe, quantity) {
            @Override protected boolean environment(Player p) { return inReach(p, target); }
            @Override public int processWithDelay(Player p) {
                if (Native950PrayerState.tokens(p) + TOKENS_PER_WORSHIP > Native950PrayerState.MAX_TOKENS) {
                    p.sendMessage("There isn't room to put any more in. Collect your ecto-tokens from a ghost disciple.");
                    return -1;
                }
                int delay = super.processWithDelay(p);
                // Tokens are only banked once the exchange and experience have actually happened.
                if (delay >= 0) { Native950PrayerState.addTokens(p, TOKENS_PER_WORSHIP); p.addBonesOffered(); }
                return delay;
            }
        });
    }

    // ---------------------------------------------------------------- slime

    /** One bucket of slime per tick until the backpack is full (wiki "Ectofuntus"). */
    public static boolean startSlime(Player player, WorldObject object) {
        if (!inReach(player, object) || !isPool(object)) return false;
        if (!Native950PrayerAssets.pin("item", SLIME) || !Native950PrayerAssets.pin("sequence", 4471)) return false;
        final WorldObject target = new WorldObject(object);
        player.setNextFaceWorldTile(target);
        return player.getActionManager().setAction(new SlimeAction(target));
    }

    private static final class SlimeAction extends Action {
        private final WorldObject pool;
        private int collected;
        SlimeAction(WorldObject pool) { this.pool = pool; }
        @Override public boolean start(Player player) {
            if (!inReach(player, pool)) return false;
            if (!Native950Skilling.hasSpace(player, SLIME, 1)) {
                player.sendMessage("Your backpack is too full to hold any more slime."); return false;
            }
            setActionDelay(player, 0); return true;
        }
        @Override public boolean process(Player player) { return collected < 10000 && inReach(player, pool); }
        @Override public int processWithDelay(Player player) {
            if (!Native950Skilling.hasSpace(player, SLIME, 1)) {
                player.sendMessage("Your backpack is too full to hold any more slime."); return -1;
            }
            if (!Native950Skilling.giveItem(player, SLIME, 1)) return -1;
            collected++;
            player.setNextAnimation(new Animation(4471));
            return 0; // one bucket per tick; the wiki publishes no exact rate (see reports/prayer.md)
        }
        @Override public void stop(Player player) { player.setNextAnimation(new Animation(-1)); setActionDelay(player, 1); }
    }

    // ---------------------------------------------------------------- tokens

    public static boolean collectTokens(Player player) {
        if (!Native950Production.Recipe.ready(player)) return false;
        int held = Native950PrayerState.tokens(player);
        if (held < 1) { player.sendMessage("You have no ecto-tokens waiting. Worship at the Ectofuntus first."); return true; }
        if (!Native950PrayerAssets.pin("item", ECTO_TOKEN) || Native950PrayerAssets.item(ECTO_TOKEN, null) == null) return false;
        if (!Native950Skilling.hasSpace(player, ECTO_TOKEN, held)) {
            player.sendMessage("You need room for " + held + " ecto-tokens in your backpack."); return true;
        }
        if (!Native950Skilling.giveItem(player, ECTO_TOKEN, held)) return false;
        Native950PrayerState.claimTokens(player);
        player.sendMessage("The ghost disciple hands you " + held + " ecto-tokens.");
        return true;
    }

    // ---------------------------------------------------------------- routing

    public static void handle(Player player, WorldObject object, int option) {
        if (!inReach(player, object)) { player.sendMessage("You cannot reach that."); return; }
        if (isPool(object)) { startSlime(player, object); return; }
        if (isGrinder(object) && option == 2) { status(player); return; }
        if (isGrinder(object) && option == 3) {
            player.sendMessage(Native950PrayerState.toggleGrinderAuto(player)
                    ? "The bone grinder is set to auto: it will grind every bone of one kind in your backpack."
                    : "The bone grinder is set to manual: it will grind one bone at a time.");
            return;
        }
        if (isBin(object)) { status(player); return; }
        if (isEctofuntus(object)) return; // the caller opens the worship menu
    }

    private static void status(Player player) {
        player.sendMessage("The bone grinder is set to " + (Native950PrayerState.grinderAuto(player) ? "auto" : "manual")
                + ". Fill the hopper with bones to grind them into bonemeal; the bin empties itself into your backpack.");
        player.sendMessage("You have " + Native950PrayerState.tokens(player) + " ecto-tokens waiting with the ghost disciples.");
    }

    static void verifyCacheBindings() {
        for (int id : new int[]{ECTOFUNTUS, HOPPER, GRINDER, BIN, POOL})
            if (!Native950PrayerAssets.pin("object", id)) throw new IllegalStateException("Changed 950 Ectofuntus object " + id);
        for (int id : new int[]{SLIME, ECTO_TOKEN})
            if (!Native950PrayerAssets.pin("item", id)) throw new IllegalStateException("Changed 950 Ectofuntus item " + id);
        for (int id : new int[]{1649, 1651, 4471})
            if (!Native950PrayerAssets.pin("sequence", id)) throw new IllegalStateException("Changed 950 Ectofuntus animation " + id);
        if (!Native950PrayerAssets.pin("npc", GHOST_DISCIPLE)) throw new IllegalStateException("Changed 950 Ghost disciple");
    }
}
