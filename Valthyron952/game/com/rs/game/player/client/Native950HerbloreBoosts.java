package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11 herblore: Herblore boosts and perks (RS3 wiki, read 28 Sep 2026).
 * <ul>
 * <li><b>Botanist's outfit</b>: "each piece of the outfit gives a Herblore experience boost of 1%. When all pieces of the set
 * are worn, the player will gain a total of 6% more experience." "The modified mask provides a 5% chance to create a
 * duplicate potion, awarding no additional experience."</li>
 * <li><b>Portable well</b> (item 31044 Deploy -&gt; object 89770 "Mix Potions"/"Take Vials", five minutes): "an infinite supply of
 * vials of water (empty vials are not required). All types of potions, bombs, and powerbursts, including unfinished potions,
 * made while using the portable well give 10% more Herblore experience, along with a 5% chance of creating an extra potion"
 * with the message "You mix such a potent potion that you fill an extra vial, thanks to this incredible mixing station! It
 * has been sent to your bank."; "Combination potions that utilise crystal flasks will not have a chance of generating an
 * extra potion"; "no additional benefits to cleaning grimy herbs"; "a 9x9 area of effect centred at the well after being
 * interacted with".</li>
 * <li><b>Scroll of cleansing</b> (Read; 49 Herblore and 49 Dungeoneering): unlocks Wasteless Herblore - "A 1 in 10 (10%)
 * chance that the secondary ingredient will be saved ... Your wasteless herblore ability allows you to save some
 * ingredients: &lt;number&gt; x &lt;ingredient&gt;"; "The first ingredient of a potion's recipe cannot be saved"; with several
 * secondaries a random one is saved; an ingredient needed in quantity is saved whole. Unlock message: "The secret is yours! You
 * unlock a chance of making potions quicker, and saving herblore secondary ingredients." The 1-in-8 next-potion speed-up is provided by Native950HerbloreSkills11P2.</li>
 * <li><b>Herblore cape</b> perk (Template:Skill cape perks): "instantly cleans all grimy herbs in the player's inventory. No
 * experience will be gained for doing this." (cape "Activate").</li>
 * </ul>
 * Persisted: FeatureState tag {@value #TAG} (skills11 herblore range 150-154), one byte of flags (bit 0 = Wasteless Herblore).
 */
public final class Native950HerbloreBoosts {
    private Native950HerbloreBoosts() { }

    public static final int TAG = 150;
    static final int WASTELESS = 1;

    public static final int[] BOTANIST = {25190, 25191, 25192, 25193, 25194}; // mask, top, trousers, boots, gloves
    public static final int MODIFIED_MASK = 34923, SCROLL = 19890, PORTABLE_WELL_ITEM = 31044, PORTABLE_WELL = 89770;
    public static final int[] CAPES = {9774, 9775, 34266, 34267};
    static final int CRYSTAL_FLASK = 32843, VIAL_OF_WATER = 227;
    static final long WELL_LIFE_MS = 5 * 60 * 1000L;
    /** Botanist's outfit: 1% per piece, 6% for the full five-piece set. */
    static final double PIECE_BONUS = 0.01, SET_BONUS = 0.06, WELL_BONUS = 0.10, WELL_EXTRA = 0.05, MASK_EXTRA = 0.05, WASTELESS_SAVE = 0.10;
    public static final String WELL_MESSAGE = "You mix such a potent potion that you fill an extra vial, thanks to this incredible mixing station! It has been sent to your bank.";
    public static final String SCROLL_MESSAGE = "The secret is yours! You unlock a chance of making potions quicker, and saving herblore secondary ingredients.";

    /** Test seam: uniform [0,1) rolls. */
    static DoubleSupplier rolls = Math::random;
    private static final String ATTUNED = "skills11.portableWell";

    // ------------------------------------------------------------------ persisted flags

    static int flags(Player p) {
        byte[] data = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return data == null || data.length != 1 ? 0 : data[0] & 255;
    }
    public static boolean wasteless(Player p) { return (flags(p) & WASTELESS) != 0; }
    static void setFlags(Player p, int flags) { Native950FeatureState.put(p, TAG, new byte[]{(byte) flags}); }
    /** FeatureState validation: exactly one byte of known flags. */
    public static boolean validSaved(byte[] data) { return data != null && data.length == 1 && (data[0] & ~WASTELESS) == 0; }

    // ------------------------------------------------------------------ outfit

    static boolean wearing(Player p, int id) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        return false;
    }
    /** Botanist's outfit experience bonus as a fraction (the modified mask counts as the mask). */
    static double outfitBonus(Player p) {
        int pieces = 0;
        for (int id : BOTANIST) if (wearing(p, id) || (id == BOTANIST[0] && wearing(p, MODIFIED_MASK))) pieces++;
        return pieces == BOTANIST.length ? SET_BONUS : pieces * PIECE_BONUS;
    }

    // ------------------------------------------------------------------ the production hook

    /** A potion-type row (anything mixed; not herb cleaning or grinding). */
    static boolean potion(Native950Production.Recipe r) { return r != null && r.label.startsWith("Mix "); }

    /**
     * SKILLS11 herblore hook, after a Herblore batch completed and paid its base experience: outfit/well experience, the
     * well's and modified mask's extra potion, and Wasteless Herblore's saved secondary.
     */
    public static void completed(Player p, Native950Production.Recipe r) {
        completed(p, r, p == null || r == null ? null : r.consumed(p));
    }

    /** Inputs are resolved before production commits, so alternatives cannot change after their last item is consumed. */
    public static void completed(Player p, Native950Production.Recipe r, Item[] inputs) {
        completed(p,r,inputs,-1);
    }

    /** The actual committed product carries a botanist amulet's extra dose into both duplication rolls. */
    public static void completed(Player p, Native950Production.Recipe r, Item[] inputs, int actualProduct) {
        if (p == null || r == null || r.skill != Skills.HERBLORE) return;
        if (r.label != null && r.label.startsWith("Clean ")) Native950LeagueRelics.cleaned(p, r, inputs);
        boolean potion = potion(r);
        if (potion && Native950LeagueRelics.divineDruid(p) && rolls.getAsDouble() < 0.75) saveSecondary(p, r, inputs, "Divine Druid saves some ingredients: ");
        boolean well = potion && attunedWell(p) != null;
        double factory = Native950HerbloreFactory.extraExperience(p,r,inputs);
        if (factory > 0) p.getSkills().addXp(Skills.HERBLORE,factory);
        double juju = r.usesInput(CRYSTAL_FLASK) && Native950HerbloreJuju.active(p,com.rs.game.player.content.Pots.Effects.PERFECT_HERBLORE_JUJU) ? 0.05 : 0;
        double bonus = outfitBonus(p) + (well ? WELL_BONUS : 0) + juju;
        if (bonus > 0 && r.xp + factory > 0) p.getSkills().addXp(Skills.HERBLORE, (r.xp + factory) * bonus);
        if (!potion || r.produced().length == 0) return;
        int product = actualProduct > 0 ? actualProduct : r.produced()[0].getId();
        boolean crystal = r.usesInput(CRYSTAL_FLASK)
                || Native950HerbloreSkills15.benchWithoutWellCopy(r); // SKILLS15 herblore: workbench well "duplication only applies to basic overloads"
        if (well && !crystal && rolls.getAsDouble() < WELL_EXTRA * (Native950HerbloreSkills11P2.broochOfTheGods(p) ? 2 : 1)) { boolean banked = bankOrDrop(p, product); p.sendMessage(banked ? WELL_MESSAGE : "Your portable well creates an extra potion, which falls at your feet."); } // SKILLS11P2 herblore: "doubled while ... wearing a Brooch of the Gods"
        if (wearing(p, MODIFIED_MASK) && rolls.getAsDouble() < MASK_EXTRA) {
            boolean banked = bankOrDrop(p, product);
            // The Wiki establishes automatic banking; the fallback message describes the actual delivery.
            p.sendMessage(banked ? "Your modified botanist's mask helps you make an extra potion. It has been sent to your bank."
                    : "Your modified botanist's mask creates an extra potion, which falls at your feet.");
        }
        if (wasteless(p) && !Native950HerbloreSkills11P2.tar(r) && rolls.getAsDouble() < WASTELESS_SAVE) saveSecondary(p, r, inputs, "Your wasteless herblore ability allows you to save some ingredients: "); // SKILLS11P2 herblore: "not affected by the scroll: ... tar"
    }

    private static void saveSecondary(Player p, Native950Production.Recipe r, Item[] used, String prefix) {
        if (used == null || used.length < 2) return;
        // Water/enchanted-water alternatives and the Sanfew base are appended after fixed materials in the cache.
        // They are nevertheless the primary input; the clean herb/nails must remain eligible for the scroll.
        int primary = 0;
        for (int i = 0; i < used.length; i++) {
            if (used[i] != null && (used[i].getId() == VIAL_OF_WATER || used[i].getId() == 30363
                    || Native950HerbloreSkills11P2.primaryInput(r, used[i].getId()))) { primary = i; break; }
        }
        List<Item> secondaries = new ArrayList<Item>();
        for (int i = 0; i < used.length; i++) if (i != primary && used[i] != null) secondaries.add(used[i]);
        if (secondaries.isEmpty()) return;
        Item saved = secondaries.get(Math.min(secondaries.size() - 1, (int) (rolls.getAsDouble() * secondaries.size())));
        // RS3 Scroll of cleansing: these runes participate in the bomb's random selection but cannot be saved.
        if (r.produced().length > 0 && r.produced()[0].getId() == 48951 && (saved.getId() == 562 || saved.getId() == 566)) return;
        if (!Native950Skilling.giveItem(p, saved.getId(), saved.getAmount())) return;
        p.sendMessage(prefix + saved.getAmount() + " x " + Native950Production.name(saved.getId()));
    }
    static boolean bankOrDrop(Player p, int product) {
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers != null && containers.receiveBankItem(new Item(product, 1)).moved == 1) return true;
        World.addGroundItem(new Item(product, 1), new WorldTile(p), p, true, 60);
        return false;
    }

    // ------------------------------------------------------------------ backpack items

    public static boolean handlesItem(int itemId, String option) {
        if (option == null) return false;
        if (itemId == SCROLL) return "Read".equalsIgnoreCase(option);
        if (itemId == PORTABLE_WELL_ITEM) return "Deploy".equalsIgnoreCase(option);
        for (int cape : CAPES) if (cape == itemId) return "Activate".equalsIgnoreCase(option);
        return false;
    }

    /** Null on success, else the refusal. */
    public static String item(Player p, int slot, int itemId, String option) {
        if (itemId == SCROLL) return readScroll(p, slot);
        if (itemId == PORTABLE_WELL_ITEM) return deployWell(p, slot) == null ? "You can't place a portable well here." : null;
        return cleanAll(p);
    }

    static String readScroll(Player p, int slot) {
        if (wasteless(p)) return "You already know the secrets of this scroll."; // APPROX (wiki silent)
        if (p.getSkills().getLevelForXp(Skills.HERBLORE) < 49 || p.getSkills().getLevelForXp(Skills.DUNGEONEERING) < 49)
            return "You need level 49 Herblore and 49 Dungeoneering to read this scroll.";
        if (!Native950Skilling.exchangeSlot(p, slot, SCROLL, 1, new Item[0])) return "You cannot read that right now.";
        setFlags(p, flags(p) | WASTELESS);
        p.sendMessage(SCROLL_MESSAGE);
        return null;
    }

    /** Herblore cape perk: every grimy herb the player can clean is cleaned at once, for no experience. */
    static String cleanAll(Player p) {
        List<Item> consumed = new ArrayList<Item>(), produced = new ArrayList<Item>();
        for (Item item : p.getInventory().getItems().getItems()) {
            if (item == null) continue;
            boolean seen = false;
            for (Item c : consumed) if (c.getId() == item.getId()) seen = true;
            if (seen) continue;
            Native950Production.Recipe clean = Native950Production.cleaning(item.getId());
            if (clean == null || clean.skill != Skills.HERBLORE || p.getSkills().getLevel(Skills.HERBLORE) < clean.level || clean.produced().length == 0) continue;
            int n = p.getInventory().getItems().getNumberOf(item.getId());
            consumed.add(new Item(item.getId(), n));
            produced.add(new Item(clean.produced()[0].getId(), n));
        }
        if (consumed.isEmpty()) return "You have no grimy herbs that you can clean.";
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.exchangeItems(consumed.toArray(new Item[0]), produced.toArray(new Item[0]))) return "You cannot do that right now.";
        for (Item item : consumed) Native950LeaguesGlobal.cleaned(p, item.getId(), item.getAmount());
        return null;
    }

    // ------------------------------------------------------------------ portable well

    static WorldObject deployWell(Player p, int slot) {
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != PORTABLE_WELL_ITEM) return null;
        WorldTile tile = new WorldTile(p);
        if (!World.canMoveNPC(tile.getPlane(), tile.getX(), tile.getY(), 1) || World.getObjectWithSlot(tile, com.rs.game.Region.OBJECT_SLOT_FLOOR) != null
                || World.getObjectWithType(tile, 10) != null) return null;
        if (!Native950Skilling.exchangeSlot(p, slot, PORTABLE_WELL_ITEM, 1, new Item[0])) return null;
        WorldObject well = new WorldObject(PORTABLE_WELL, 10, 0, tile.getX(), tile.getY(), tile.getPlane());
        Native950ProductionPortables.spawn(well);
        if (!p.addWalkSteps(p.getX() - 1, p.getY(), 1)) if (!p.addWalkSteps(p.getX() + 1, p.getY(), 1)) if (!p.addWalkSteps(p.getX(), p.getY() + 1, 1)) p.addWalkSteps(p.getX(), p.getY() - 1, 1);
        p.sendMessage("You deploy a portable well.");
        return well;
    }

    public static boolean isWell(WorldObject o) { return o != null && o.getId() == PORTABLE_WELL; }
    public static boolean handlesObject(WorldObject o, int option) {
        if (Native950HerbloreSkills15.handlesObject(o, option)) return true; // SKILLS15 herblore: the Botanist's workbench
        if (!isWell(o)) return false;
        String[] ops = o.getDefinitions().options;
        String op = ops == null || option < 1 || option > ops.length ? null : ops[option - 1];
        return "Mix Potions".equalsIgnoreCase(op) || "Take Vials".equalsIgnoreCase(op);
    }

    /** "Mix Potions" attunes the well and offers every makeable Herblore product; "Take Vials" fills the backpack with vials of water. */
    public static void object(Player p, WorldObject o, int option, Native950ProductionMenu menu) {
        if (Native950HerbloreSkills15.handlesObject(o, option)) { Native950HerbloreSkills15.object(p, o, option, menu); return; } // SKILLS15 herblore
        if (!handlesObject(o, option)) return;
        p.getTemporaryAttributtes().put(ATTUNED, o); Native950ProductionPortables.attune(p,o);
        String op = o.getDefinitions().options[option - 1];
        if ("Take Vials".equalsIgnoreCase(op)) {
            int free = p.getInventory().getItems().getFreeSlots();
            if (free <= 0) { p.sendMessage("You don't have enough inventory space."); return; }
            Native950Skilling.giveItem(p, VIAL_OF_WATER, free);
            return;
        }
        if (Native950ProductionProteans.well(p,o)) return;
        List<Native950Production.Recipe> list = new ArrayList<Native950Production.Recipe>();
        for (Native950Production.Recipe r : Native950Production.recipes())
            if (r.skill == Skills.HERBLORE && potion(r) && Native950Production.verified(r) && r.maximumByMaterials(p) > 0) list.add(r);
        if (list.isEmpty()) { p.sendMessage("You do not have the ingredients to mix any potions."); return; }
        menu.open("Portable well", list);
    }

    /** The attuned well while it stands and the player is within its 9x9 area, else null. */
    static WorldObject attunedWell(Player p) {
        Object value = p.getTemporaryAttributtes().get(ATTUNED);
        if (!(value instanceof WorldObject)) return null;
        WorldObject well = (WorldObject) value;
        WorldObject standing = World.getObjectWithType(well, 10);
        if (standing != well || !Native950ProductionPortables.attuned(p,well) || well.getPlane() != p.getPlane()
                || Math.abs(well.getX() - p.getX()) > 4 || Math.abs(well.getY() - p.getY()) > 4) return null;
        return well;
    }

    public static void verifyCacheBindings() {
        String[] names = {"Botanist's mask", "Botanist's top", "Botanist's trousers", "Botanist's boots", "Botanist's gloves"};
        for (int i = 0; i < BOTANIST.length; i++) name(BOTANIST[i], names[i]);
        name(MODIFIED_MASK, "Modified botanist's mask"); name(SCROLL, "Scroll of cleansing"); name(PORTABLE_WELL_ITEM, "Portable well");
        name(9774, "Herblore cape"); name(9775, "Herblore cape (t)"); name(34266, "Hooded herblore cape"); name(34267, "Hooded herblore cape (t)");
        com.rs.cache.loaders.ObjectDefinitions well = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(PORTABLE_WELL);
        if (well == null || !"Portable well".equals(well.name)) throw new IllegalStateException("Changed 950 portable well object");
    }
    private static void name(int id, String name) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed 950 Herblore boost item " + id + " (" + name + ")");
    }
}
