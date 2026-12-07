package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.ItemConstants;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The standard spellbook's skilling spells on the surfaces this client actually binds.
 *
 * <p>The 950 ability book (interface 1461) is not bound - no CS2 for its spell buttons has been
 * decoded - so each spell is reached by using the rune that pays for it on its target inside the
 * backpack, which is the only item-on-item hash the native router accepts, and the chooser is the
 * existing production menu:</p>
 *
 * <ul>
 *   <li><b>nature rune</b> on an item: Low/High Level Alchemy (Alchemy spells); on an ore:
 *       Superheat Item; on bones: Bones to Bananas / Bones to Peaches;</li>
 *   <li><b>cosmic rune</b> on jewellery: Lvl-1 to Lvl-6 Enchant (Enchantment spells); on a stack
 *       of crossbow bolts: Enchant Crossbow Bolt;</li>
 *   <li><b>law rune</b> on another rune: the standard teleport list (see
 *       {@link Native950MagicTeleports});</li>
 *   <li><b>elemental or combination rune</b> on another elemental rune, or on a magic weapon in
 *       the backpack: the autocast chooser;</li>
 *   <li><b>unpowered orb</b> on an elemental obelisk: Charge Air/Water/Earth/Fire Orb.</li>
 * </ul>
 *
 * <p>Every cast runs as an ordinary {@link Native950Production.Recipe} on the existing
 * ActionManager, so the level gate, the atomic inventory exchange, the experience and the
 * cancellation rules are the same ones every other skill uses. The cast tick rate is the wiki's
 * (High Level Alchemy "takes 5 ticks", Superheat "can be cast every 3 ticks", enchanting and the
 * rest 2), and a wielded staff that supplies an element is re-checked before every repeat.</p>
 */
public final class Native950MagicUtility {
    public static final int NATURE_RUNE = 561, COSMIC_RUNE = 564, LAW_RUNE = 563, COINS = 995, UNPOWERED_ORB = 567;
    static final int LOW_ALCHEMY = 14751, HIGH_ALCHEMY = 14770, SUPERHEAT = 14762;
    static final int BONES_TO_BANANAS = 14747, BONES_TO_PEACHES = 14776, BOLT_ENCHANT = 14740;
    /** Lvl-1 to Lvl-6 Enchant, indexed by the spell's level number. */
    static final int[] ENCHANT_STRUCTS = {0, 14742, 14754, 14765, 14772, 14785, 14797};
    static final int BANANA = 1963, PEACH = 6883;
    /** High Level Alchemy pays 60 % and Low Level Alchemy 40 % of the item's value. */
    static final double HIGH_RATE = 0.6D, LOW_RATE = 0.4D;

    /** Lvl-1..6 Enchant: base item -> product, and the spell struct of each level. */
    private static final Map<Integer, int[]> ENCHANTS = new LinkedHashMap<Integer, int[]>();
    /** Enchant Crossbow Bolt: base bolt -> enchanted product row. */
    private static final Map<Integer, BoltRow> BOLTS = new LinkedHashMap<Integer, BoltRow>();
    /** Bones both conversion spells accept. */
    private static final List<Integer> BONES = new ArrayList<Integer>();
    /** Charge Orb: obelisk object id -> {spell struct, orb product}. */
    private static final Map<Integer, int[]> OBELISKS = new LinkedHashMap<Integer, int[]>();
    /** Lectern tablet recipes, product id -> row, and every object named "Lectern". */
    private static final Map<Integer, Tablet> TABLETS = new LinkedHashMap<Integer, Tablet>();
    private static final java.util.Set<Integer> LECTERNS = new java.util.LinkedHashSet<Integer>();
    /** Soft clay, the base of every tablet, and the 910 lectern animation. */
    public static final int SOFT_CLAY = 1761;
    static final int LECTERN_ANIMATION = 3652;

    /** One lectern record: the tablet, its Magic level and experience, and its materials. */
    static final class Tablet {
        final int product, level;
        final double xp;
        final boolean gated;
        final Item[] inputs;
        final String name;
        Tablet(int product, String name, int level, double xp, boolean gated, Item[] inputs) {
            this.product = product; this.name = name; this.level = level; this.xp = xp;
            this.gated = gated; this.inputs = inputs;
        }
    }

    static final class BoltRow {
        final int product, base, level, count;
        final double xp;
        final int[] runes;
        BoltRow(int product, int base, int level, double xp, int count, int[] runes) {
            this.product = product; this.base = base; this.level = level; this.xp = xp;
            this.count = count; this.runes = runes;
        }
    }

    static {
        for (String[] row : Native950Magic.table("/native950/magic-enchanting-950.tsv", 6))
            ENCHANTS.put(Integer.parseInt(row[2]), new int[] {Integer.parseInt(row[1]), Integer.parseInt(row[4])});
        for (String[] row : Native950Magic.table("/native950/magic-bolts-950.tsv", 6 + Native950Magic.RUNE_IDS.length)) {
            int[] runes = new int[Native950Magic.RUNE_IDS.length];
            for (int i = 0; i < runes.length; i++) runes[i] = Integer.parseInt(row[6 + i]);
            BOLTS.put(Integer.parseInt(row[2]), new BoltRow(Integer.parseInt(row[0]), Integer.parseInt(row[2]),
                    Integer.parseInt(row[3]), Integer.parseInt(row[4]) / 10.0D, Integer.parseInt(row[5]), runes));
        }
        for (String[] row : Native950Magic.table("/native950/magic-bones-950.tsv", 3))
            BONES.add(Integer.valueOf(row[0]));
        for (String[] row : Native950Magic.table("/native950/magic-tablets-950.tsv", 6)) {
            String[] parts = row[5].split(",");
            Item[] inputs = new Item[parts.length];
            for (int i = 0; i < parts.length; i++) {
                int split = parts[i].indexOf('x');
                inputs[i] = new Item(Integer.parseInt(parts[i].substring(0, split)),
                        Integer.parseInt(parts[i].substring(split + 1)));
            }
            TABLETS.put(Integer.valueOf(Integer.parseInt(row[0])), new Tablet(Integer.parseInt(row[0]), row[1],
                    Integer.parseInt(row[2]), Integer.parseInt(row[3]) / 10.0D, "1".equals(row[4]), inputs));
        }
        for (String[] row : Native950Magic.table("/native950/magic-lecterns-950.tsv", 2))
            LECTERNS.add(Integer.valueOf(row[0]));
        OBELISKS.put(2152, new int[] {14783, 573});   // Obelisk of Air, 3088,3569,0
        OBELISKS.put(2151, new int[] {14771, 571});   // Obelisk of Water, 2844,3422,0
        OBELISKS.put(29415, new int[] {14775, 575});  // Obelisk of Earth, 3085,9933,0
        OBELISKS.put(74862, new int[] {14780, 569});  // Obelisk of Fire, 2819,9828,0 (2153 is unplaced)
    }

    private Native950MagicUtility() { }

    public static List<Integer> bones() { return Collections.unmodifiableList(BONES); }
    public static Map<Integer, int[]> enchants() { return Collections.unmodifiableMap(ENCHANTS); }
    static BoltRow bolt(int baseId) { return BOLTS.get(Integer.valueOf(baseId)); }
    static Map<Integer, Tablet> tablets() { return Collections.unmodifiableMap(TABLETS); }
    public static java.util.Set<Integer> lecterns() { return Collections.unmodifiableSet(LECTERNS); }
    static Map<Integer, BoltRow> bolts() { return Collections.unmodifiableMap(BOLTS); }

    // ------------------------------------------------------------------ item on item

    /** Chooser rows for one backpack item-on-item, or an empty list when no spell applies. */
    public static List<Native950ProductionMenu.Choice> pair(Player player, int sourceId, int sourceSlot,
            int targetId, int targetSlot) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        if (player == null || sourceId == targetId) return choices;
        add(choices, player, sourceId, targetId);
        if (choices.isEmpty()) add(choices, player, targetId, sourceId);
        return choices;
    }

    /**
     * SKILLS11P2 magic: the cast of ONE spell selected on the Magic HUD on one backpack item (Native950SpellTargets, client
     * opcode 69 from a spell row) - the same recipe the rune-on-item chooser builds for that spell, without the chooser.
     */
    static List<Native950ProductionMenu.Choice> spellOnItem(Player player, Native950Magic.Spell spell, int targetId) {
        List<Native950ProductionMenu.Choice> all = new ArrayList<Native950ProductionMenu.Choice>();
        List<Native950ProductionMenu.Choice> out = new ArrayList<Native950ProductionMenu.Choice>();
        if (player == null || spell == null) return out;
        int key = spell.book == Native950MagicBooks.LUNAR ? Native950LunarSpells.ASTRAL_RUNE
                : spell.struct == LOW_ALCHEMY || spell.struct == HIGH_ALCHEMY || spell.struct == SUPERHEAT ? NATURE_RUNE : COSMIC_RUNE;
        add(all, player, key, targetId);
        // Transmutation renames Low/High Alchemy; match the Divine labels so HUD casts still resolve.
        String prefix = spell.struct == SUPERHEAT ? "Superheat"
                : Native950LeagueRelics.transmutationSpells(player) && spell.struct == LOW_ALCHEMY ? "Divine Convergence"
                : Native950LeagueRelics.transmutationSpells(player) && spell.struct == HIGH_ALCHEMY ? "Divine Divergence"
                : spell.name;
        for (Native950ProductionMenu.Choice c : all) if (c.label.startsWith(prefix)) out.add(c);
        return out;
    }

    private static void add(List<Native950ProductionMenu.Choice> choices, Player player, int rune, int target) {
        // SKILLS11 magic: the astral rune reaches the Lunar item spells; every other rune is a standard-book spell and is
        // only offered while the standard book is in use (Spellbook: a spell is cast from the book it belongs to).
        if (rune == Native950LunarSpells.ASTRAL_RUNE) { Native950LunarSpells.astral(choices, player, target); return; }
        if (Native950MagicBooks.active(player) != Native950MagicBooks.STANDARD) return;
        if (rune == LAW_RUNE) {
            if (isRune(target) || Native950CombatStyles.classify(definition(target)) == Native950CombatStyles.MAGIC)
                choices.addAll(Native950MagicTeleports.choices(player));
            return;
        }
        if (rune == NATURE_RUNE) {
            alchemy(choices, player, target);
            superheat(choices, player, target);
            bones(choices, player, target);
            return;
        }
        if (rune == COSMIC_RUNE) {
            enchant(choices, player, target);
            boltEnchant(choices, player, target);
            return;
        }
        if (elementalRune(rune) && (elementalRune(target)
                || Native950CombatStyles.classify(definition(target)) == Native950CombatStyles.MAGIC))
            choices.addAll(autocastChoices(player));
    }

    static boolean isRune(int itemId) {
        for (int id : Native950Magic.RUNE_IDS) if (id == itemId) return true;
        return elementalRune(itemId);
    }
    static boolean elementalRune(int itemId) {
        for (int i = 0; i < 4; i++) if (Native950Magic.RUNE_IDS[i] == itemId) return true;
        for (int[] combination : Native950Magic.COMBINATION) if (combination[0] == itemId) return true;
        return false;
    }
    private static ItemDefinitions definition(int itemId) {
        try { return Native950CacheItems.definition(itemId); }
        catch (RuntimeException unreadable) { return null; }
    }

    // ------------------------------------------------------------------ alchemy

    /** Coins one cast produces: 60 % high, 40 % low, of the cache item value (Alchemy spells). */
    public static int alchemyCoins(int itemId, boolean high) {
        ItemDefinitions definition = definition(itemId);
        if (definition == null || !definition.loaded) return 0;
        if(itemId==44819)return high?1000000:666666; // First Age coin37156172; cache has obsolete value1m.
        // Goldenhawk feather: wiki High 50,000 / Low 33,333. Value 83,334 already floors to those at 0.6/0.4.
        if(itemId==Native950LeagueRelics.FEATHER)return high?50000:33333;
        return (int) Math.floor(Math.max(0, definition.value) * (high ? HIGH_RATE : LOW_RATE));
    }

    /** True when the item may be turned into coins at all. */
    public static boolean alchemisable(int itemId, boolean high) {
        if (itemId == COINS) return false;
        if(itemId==44819)return Native950MiningData.verifiedItem(itemId);
        // League goldenhawk feather: Destroy / untradeable, but the wiki publishes High/Low alchemy.
        if(itemId==Native950LeagueRelics.FEATHER)return alchemyCoins(itemId,high)>0;
        ItemDefinitions definition = definition(itemId);
        if (definition == null || !definition.loaded || definition.getName() == null
                || "null".equalsIgnoreCase(definition.getName())) return false;
        if (definition.lendTemplateId >= 0 || definition.bindTemplateId >= 0 || definition.shardTemplateId >= 0)
            return false;
        for (int rune : Native950Magic.RUNE_IDS) if (rune == itemId) return false;
        for (int[] combination : Native950Magic.COMBINATION) if (combination[0] == itemId) return false;
        if (!ItemConstants.isTradeable(new Item(itemId, 1))) return false;
        return alchemyCoins(itemId, high) > 0;
    }

    private static void alchemy(List<Native950ProductionMenu.Choice> choices, Player player, int target) {
        // Wiki Transmutation: Low Alchemy -> Divine Convergence (downgrade); High -> Divine Divergence (upgrade).
        if (Native950LeagueRelics.transmutationSpells(player)) {
            if (!Native950LeagueRelics.backpackTransmuter(player)) return;
            ItemDefinitions held = definition(target);
            boolean inputNoted = held != null && held.isNoted();
            for (boolean upgrade : new boolean[] {false, true}) {
                Item product = Native950LeagueRelics.transmuteProduct(player, target, upgrade);
                if (product == null) continue;
                Native950Magic.Spell spell = Native950Magic.spell(upgrade ? HIGH_ALCHEMY : LOW_ALCHEMY);
                if (spell == null) continue;
                int outId = product.getId();
                if (inputNoted && !Native950LeagueRelics.transmutationBank(player))
                    outId = Native950LeagueRelics.noted(outId);
                // Wiki: no Magic level gate; Convergence / Divergence cost no runes.
                Native950Production.Recipe base = recipe(player, spell, new Item[] {new Item(target, 1)},
                        new Item[] {new Item(outId, 1)}, Native950LeagueRelics.TRANSMUTE_XP, Skills.MAGIC, 1);
                if (base == null) continue;
                String label = (upgrade ? "Divine Divergence" : "Divine Convergence") + ": "
                        + Native950Production.name(product.getId()) + ", " + (int) Native950LeagueRelics.TRANSMUTE_XP + " XP";
                final Native950Magic.Spell castSpell = spell;
                final Native950Production.Recipe castRecipe = base;
                choices.add(new Native950ProductionMenu.Choice(label, castRecipe, amount -> {
                    int n = Math.min(Native950LeagueRelics.TRANSMUTE_BATCH, Math.max(1, amount));
                    int supply = Native950Magic.wornElementSupply(player);
                    int effect = castSpell.graphic;
                    player.getActionManager().setAction(new Cast(castRecipe, castSpell, supply, effect, -1, 0, 0.0D, n, 0));
                }));
            }
            return;
        }
        for (boolean high : new boolean[] {false, true}) {
            Native950Magic.Spell spell = Native950Magic.spell(high ? HIGH_ALCHEMY : LOW_ALCHEMY);
            if (!alchemisable(target, high)) continue;
            final int coins = alchemyCoins(target, high);
            Native950Production.Recipe base = recipe(player, spell,
                    new Item[] {new Item(target, 1)}, new Item[0],
                    spell.castExperience(), Skills.MAGIC, spell.level);
            if (base == null) continue;
            Native950Production.Recipe recipe = base.withGate(p -> alchemyCoinRefusal(p, base, coins));
            choices.add(choice(player, spell, recipe, spell.name + ": " + coins + " coins, "
                    + spell.castExperience() + " XP", -1, coins));
        }
    }

    /** Null when the pouch (and backpack overflow) can take {@code coins} after the recipe's inputs leave. */
    static String alchemyCoinRefusal(Player player, Native950Production.Recipe base, int coins) {
        if (player == null || base == null || coins < 1) return "You cannot alch that here.";
        long pouchRoom = player.getControlerManager().processMoneyPouch() ? Native950MoneyPouch.room(player) : 0L;
        int overflow = coins - (int) Math.min(coins, pouchRoom);
        if (overflow <= 0) return null;
        if (Native950Skilling.canExchange(player, base.consumed(player), new Item[] {new Item(COINS, overflow)})) return null;
        return "Your money pouch and backpack cannot hold those coins.";
    }

    /** Splits alchemy coins into pouch credit and backpack overflow (wiki Money pouch). */
    static int[] alchemyCoinSplit(Player player, int coins) {
        if (player == null || coins < 1) return new int[] {0, 0};
        long pouchRoom = player.getControlerManager().processMoneyPouch() ? Native950MoneyPouch.room(player) : 0L;
        int toPouch = (int) Math.min(coins, pouchRoom);
        return new int[] {toPouch, coins - toPouch};
    }

    // ------------------------------------------------------------------ superheat

    private static void superheat(List<Native950ProductionMenu.Choice> choices, Player player, int target) {
        Native950Magic.Spell spell = Native950Magic.spell(SUPERHEAT);
        for (Native950Production.Recipe bar : Native950Smelting.recipes()) {
            boolean uses = false;
            List<Item> inputs = new ArrayList<Item>();
            for (Item input : bar.consumed()) { if (input.getId() == target) uses = true; inputs.add(input); }
            if (!uses) continue;
            if(bar.produced().length==1&&bar.produced()[0].getId()==2351&&Native950SmithingBoosts.ringWorn(player)){
                Native950ProductionMenu.Choice ring=Native950SmithingForgingRing.choice(player,spell,bar);
                if(ring!=null)choices.add(ring);continue;
            }
            Native950Production.Recipe recipe = recipe(player, spell, inputs.toArray(new Item[inputs.size()]),
                    bar.produced(), spell.castExperience(), Skills.MAGIC, spell.level);
            if (recipe == null) continue;
            choices.add(choice(player, spell, recipe, "Superheat " + bar.label + " (Smithing " + bar.level
                    + ", " + bar.xp + " Smithing XP)", -1, Skills.SMITHING, bar.level, bar.xp));
        }
    }

    // ------------------------------------------------------------------ enchanting

    /**
     * The enchant structs carry no cast sequence or graphic (params 2914/2920 are absent), so the
     * pair below is the 910 engine's, which this port keeps: levels 1-2 sequence 719 graphic 114,
     * 3-4 720/115, 5 721/116 and 6 721/452. All four sequences and graphics verify in this cache.
     * The 910 branch for levels 3 and 4 was unreachable ({@code enchantLevel == 3 && == 4}); it is
     * written correctly here.
     */
    private static final int[][] ENCHANT_EFFECTS = {
        {0, 0}, {719, 114}, {719, 114}, {720, 115}, {720, 115}, {721, 116}, {721, 452}
    };

    private static void enchant(List<Native950ProductionMenu.Choice> choices, Player player, int target) {
        int[] row = ENCHANTS.get(Integer.valueOf(target));
        if (row == null) return;
        Native950Magic.Spell spell = Native950Magic.spell(row[0]);
        if (spell == null) return;
        int level = 0;
        for (int i = 1; i < ENCHANT_STRUCTS.length; i++) if (ENCHANT_STRUCTS[i] == spell.struct) level = i;
        if (level == 0) return;
        Native950Production.Recipe recipe = recipe(player, spell, new Item[] {new Item(target, 1)},
                new Item[] {new Item(row[1], 1)}, spell.castExperience(), Skills.MAGIC, spell.level,
                ENCHANT_EFFECTS[level][0]);
        if (recipe == null) return;
        if(row[1]==Native950FarmingNatureAmulet.ID)recipe=recipe.withGate(Native950FarmingNatureAmulet::enchantRefusal);
        if(row[1]==11194)recipe=recipe.withGate(Native950DigSiteMuseum::enchantRefusal);
        choices.add(choice(player, spell, recipe, spell.name + ": "
                + Native950CacheItems.definition(row[1]).getName() + ", " + spell.castExperience() + " XP",
                ENCHANT_EFFECTS[level][1]));
    }

    private static void boltEnchant(List<Native950ProductionMenu.Choice> choices, Player player, int target) {
        BoltRow row = BOLTS.get(Integer.valueOf(target));
        if (row == null) return;
        Native950Magic.Spell spell = Native950Magic.spell(BOLT_ENCHANT);
        if (spell == null || player.getSkills().getLevel(Skills.MAGIC) < row.level) return;
        // "Each cast of the spell enchants up to 10 bolts" (Enchant Crossbow Bolt).
        int held = (int) Math.min(row.count, held(player, target));
        if (held < 1) return;
        List<Item> consumed = new ArrayList<Item>();
        consumed.add(new Item(target, held));
        for (int i = 0; i < row.runes.length; i++)
            if (row.runes[i] > 0) consumed.add(new Item(Native950Magic.RUNE_IDS[i], row.runes[i]));
        Native950Production.Recipe recipe = new Native950Production.Recipe(
                Native950CacheItems.definition(row.product).getName(), Skills.MAGIC, row.level, row.xp,
                spell.animation, Native950Magic.castTicks(spell) - 1,
                consumed.toArray(new Item[consumed.size()]), new Item[] {new Item(row.product, held)});
        choices.add(choice(player, spell, recipe, "Enchant Crossbow Bolt: " + held + " x "
                + Native950CacheItems.definition(row.product).getName() + ", " + row.xp + " XP", -1));
    }

    // ------------------------------------------------------------------ bones

    private static void bones(List<Native950ProductionMenu.Choice> choices, Player player, int target) {
        if (!BONES.contains(Integer.valueOf(target))) return;
        for (int struct : new int[] {BONES_TO_BANANAS, BONES_TO_PEACHES}) {
            final Native950Magic.Spell spell = Native950Magic.spell(struct);
            if (spell == null || player.getSkills().getLevel(Skills.MAGIC) < spell.level) continue;
            int fruit = struct == BONES_TO_BANANAS ? BANANA : PEACH;
            List<Item> consumed = new ArrayList<Item>();
            int total = 0;
            // "Converts all bones, up to big bones, in your backpack" - one cast, one rune bill.
            for (int bone : BONES) {
                int count = (int) Math.min(Integer.MAX_VALUE, held(player, bone));
                if (count > 0) { consumed.add(new Item(bone, count)); total += count; }
            }
            if (total < 1) continue;
            Native950Production.Recipe recipe = recipe(player, spell, consumed.toArray(new Item[consumed.size()]),
                    new Item[] {new Item(fruit, total)}, spell.castExperience(), Skills.MAGIC, spell.level);
            if (recipe == null) continue;
            final Native950Production.Recipe started = recipe;
            final int supply = Native950Magic.wornElementSupply(player);
            choices.add(new Native950ProductionMenu.Choice(spell.name + ": " + total + " x "
                    + Native950CacheItems.definition(fruit).getName() + ", " + spell.castExperience() + " XP",
                    (Runnable) () -> player.getActionManager().setAction(
                            new Cast(started, spell, supply, 141, -1, 0, 0.0D, 1))));
        }
    }

    // ------------------------------------------------------------------ charge orbs

    /** True when the item-on-object is an unpowered orb on one of the four elemental obelisks. */
    public static boolean acceptsItem(WorldObject object, int itemId) {
        return object != null && itemId == UNPOWERED_ORB && OBELISKS.containsKey(Integer.valueOf(object.getId()));
    }

    /** True when the item-on-object is soft clay on a lectern. */
    public static boolean acceptsClay(WorldObject object, int itemId) {
        return object != null && itemId == SOFT_CLAY && LECTERNS.contains(Integer.valueOf(object.getId()));
    }

    /** In reach of a lectern; it is a one-tile object. */
    public static boolean atLectern(Player player, WorldObject object) {
        return player != null && object != null && LECTERNS.contains(Integer.valueOf(object.getId()))
                && player.getPlane() == object.getPlane()
                && Math.abs(player.getX() - object.getX()) <= 2 && Math.abs(player.getY() - object.getY()) <= 2;
    }

    /**
     * Magic tablets made at a lectern. Every row is a cache production record of category 4, which
     * enum 681 maps to skill 6 Magic: level 2645, experience 2697 and the soft clay plus runes of
     * 2655+n / 2665+n. Rows whose record carries an extra requirement type (2641-2644, the lectern
     * tier and, on the Ancient and Lunar rows, their spellbook quest) are offered with a label
     * because the server has no house or quest state.
     */
    public static List<Native950ProductionMenu.Choice> lecternChoices(final Player player, final WorldObject object) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        if (!atLectern(player, object)) return choices;
        int level = player.getSkills().getLevel(Skills.MAGIC);
        for (final Tablet tablet : TABLETS.values()) {
            if (level < tablet.level) continue;
            Item[] inputs = new Item[tablet.inputs.length];
            for (int i = 0; i < inputs.length; i++) inputs[i] = new Item(tablet.inputs[i]);
            final Native950Production.Recipe recipe = new Native950Production.Recipe(tablet.name, Skills.MAGIC,
                    tablet.level, tablet.xp, LECTERN_ANIMATION, 2, inputs, new Item[] {new Item(tablet.product, 1)});
            choices.add(new Native950ProductionMenu.Choice(tablet.name + " (level " + tablet.level + ", "
                    + tablet.xp + " XP)" + (tablet.gated ? " [lectern or quest unlock not modelled]" : ""),
                    recipe, amount -> player.getActionManager().setAction(
                            new Native950ProductionAction(recipe, amount) {
                                @Override protected boolean environment(Player p) {
                                    if (atLectern(p, object)) return true;
                                    p.sendMessage("Stand at the lectern to make tablets.");
                                    return false;
                                }
                            })));
        }
        return choices;
    }

    /** In reach of the obelisk footprint; the orb spell is cast on the obelisk itself. */
    public static boolean inReach(Player player, WorldObject object) {
        return player != null && object != null && OBELISKS.containsKey(Integer.valueOf(object.getId()))
                && player.getPlane() == object.getPlane()
                && Math.abs(player.getX() - object.getX()) <= 3 && Math.abs(player.getY() - object.getY()) <= 3;
    }

    public static List<Native950ProductionMenu.Choice> obeliskChoices(Player player, final WorldObject object, int itemId) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        int[] row = object == null ? null : OBELISKS.get(Integer.valueOf(object.getId()));
        if (row == null || itemId != UNPOWERED_ORB || !inReach(player, object)) return choices;
        Native950Magic.Spell spell = Native950Magic.spell(row[0]);
        ItemDefinitions orb = Native950CacheItems.definition(row[1]);
        // The produced orb carries the recipe: level 2645 and experience 2697 (x10).
        int level = orb.getCSOpcode(2645, spell.level);
        double xp = Math.max(0, orb.getCSOpcode(2697, 0)) / 10.0D;
        Native950Production.Recipe recipe = recipe(player, spell, new Item[] {new Item(UNPOWERED_ORB, 1)},
                new Item[] {new Item(row[1], 1)}, xp, Skills.MAGIC, level);
        if (recipe == null) return choices;
        final int supply = Native950Magic.wornElementSupply(player);
        final Native950Production.Recipe started = recipe;
        final Native950Magic.Spell cast = spell;
        choices.add(new Native950ProductionMenu.Choice(spell.name + ": " + orb.getName() + ", " + xp + " XP",
                started, amount -> player.getActionManager().setAction(
                        new Cast(started, cast, supply, cast.graphic, -1, 0, 0.0D, amount) {
                            @Override protected boolean environment(Player p) {
                                if (!inReach(p, object)) { p.sendMessage("Stand next to the obelisk to charge orbs."); return false; }
                                return super.environment(p);
                            }
                        })));
        return choices;
    }

    // ------------------------------------------------------------------ autocast chooser

    /** Elemental spells the player can cast now, plus the automatic and no-selection rows. */
    public static List<Native950ProductionMenu.Choice> autocastChoices(final Player player) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        int level = player.getSkills().getLevel(Skills.MAGIC);
        for (final Native950Magic.Spell spell : Native950Magic.elementalSpells()) {
            if (level < spell.level) continue;
            choices.add(new Native950ProductionMenu.Choice(spell.name + " (level " + spell.level + ", "
                    + Native950Magic.billOf(spell) + ")", (Runnable) () -> {
                        Native950Magic.setAutocast(player, spell.struct);
                        player.sendMessage("You will now cast " + spell.name + ".");
                    }));
        }
        choices.add(new Native950ProductionMenu.Choice("Strongest air spell available", (Runnable) () -> {
            Native950Magic.setAutocast(player, -1);
            player.sendMessage("You will now cast the strongest air spell your Magic level allows.");
        }));
        return choices;
    }

    // ------------------------------------------------------------------ development routes

    /** Obelisk tiles read from the 950 map regions; see reports/magic-audit.md section 2.6. */
    private static final Object[][] OBELISK_TILES = {
        {"air", Integer.valueOf(3088), Integer.valueOf(3569), Integer.valueOf(0)},
        {"water", Integer.valueOf(2844), Integer.valueOf(3422), Integer.valueOf(0)},
        {"earth", Integer.valueOf(3085), Integer.valueOf(9933), Integer.valueOf(0)},
        {"fire", Integer.valueOf(2819), Integer.valueOf(9828), Integer.valueOf(0)}
    };
    /** Runes the ;;nxt mage route supplies, enough for any standard-book cast. */
    private static final int[] SUPPLY_RUNES = {556, 555, 557, 554, 561, 564, 563, 558, 562};

    /** Backs {@code ;;nxt spells|teleports|mage|obelisk <element>}; returns the reply line. */
    public static String devCommand(Player player, String command, String argument) {
        Native950ProductionMenu menu = player.getInterfaceManager().getNative950ProductionMenu();
        if ("spells".equals(command)) {
            if (menu == null) return "The production menu is not attached to this session.";
            menu.openChoices("Autocast spell", autocastChoices(player));
            return Native950Magic.describe(player);
        }
        if ("teleports".equals(command)) {
            if (menu == null) return "The production menu is not attached to this session.";
            java.util.List<Native950ProductionMenu.Choice> choices = Native950MagicTeleports.choices(player);
            if (choices.isEmpty()) return "No standard-spellbook teleport is unlocked at your Magic level.";
            menu.openChoices("Teleport", choices);
            return "Standard teleports: use a law rune on another rune to reopen this list.";
        }
        if ("magicobelisk".equals(command)) {
            for (Object[] row : OBELISK_TILES) {
                if (!row[0].equals(argument)) continue;
                com.rs.game.WorldTile tile = new com.rs.game.WorldTile(((Integer) row[1]).intValue(),
                        ((Integer) row[2]).intValue(), ((Integer) row[3]).intValue());
                player.resetWalkSteps(); player.setNextForceMovement(null); player.setNextWorldTile(tile);
                return "Moved to the obelisk of " + row[0] + " at " + tile.getX() + "," + tile.getY()
                        + "," + tile.getPlane() + ". Use an unpowered orb on it.";
            }
            return "Usage: ;;nxt magicobelisk air|water|earth|fire.";
        }
        if (!"mage".equals(command)) return "Unknown Magic route.";
        int missing = player.getInventory().containsItem(1381, 1) ? 0 : 1;
        for (int rune : SUPPLY_RUNES) if (!player.getInventory().containsItem(rune, 1)) missing++;
        if (player.getInventory().getFreeSlots() < missing)
            return "Free " + missing + " backpack slots for a staff of air and the elemental runes.";
        if (!player.getInventory().containsItem(1381, 1) && !Native950Skilling.giveItem(player, 1381, 1))
            return "The staff of air is unavailable in this cache.";
        for (int rune : SUPPLY_RUNES)
            if (!player.getInventory().containsItem(rune, 200) && !Native950Skilling.giveItem(player, rune, 500))
                return "The runes are unavailable in this cache.";
        Native950MeleeCombat combat = player.getNative950Combat();
        com.rs.game.WorldTile training = combat == null ? null : combat.trainingTile();
        if (training != null) {
            player.resetWalkSteps(); player.setNextForceMovement(null); player.setNextWorldTile(training);
        }
        return "Staff of air and 500 of each standard rune supplied. Wield the staff, then "
                + "use an elemental rune on another elemental rune (or ;;nxt spells) to choose a spell"
                + (training == null ? "." : ", and attack the creature beside you.");
    }

    // ------------------------------------------------------------------ plumbing

    static long held(Player player, int itemId) {
        long amount = 0;
        for (Item item : player.getInventory().items.getItems())
            if (item != null && item.getId() == itemId) amount += item.getAmount();
        return amount;
    }

    /** Builds a cast as an ordinary recipe: the spell's runes after staff supply, plus its target. */
    static Native950Production.Recipe recipe(Player player, Native950Magic.Spell spell, Item[] extra,
            Item[] produced, double xp, int skill, int level) {
        return recipe(player, spell, extra, produced, xp, skill, level, Native950Magic.animation(player, spell));
    }

    static Native950Production.Recipe recipe(Player player, Native950Magic.Spell spell, Item[] extra,
            Item[] produced, double xp, int skill, int level, int animation) {
        if (spell == null) return null;
        // The chooser only lists spells the Magic level already unlocks.
        // Wiki Transmutation: Convergence / Divergence have no Magic level requirement.
        int need = Math.max(level, spell.level);
        if (Native950LeagueRelics.transmutationSpells(player)
                && Native950LeagueRelics.backpackTransmuter(player)
                && (spell.struct == LOW_ALCHEMY || spell.struct == HIGH_ALCHEMY))
            need = Math.max(1, level);
        if (!Native950LeagueRelics.bypassMagicLevel(player)
                && player.getSkills().getLevel(Skills.MAGIC) < need) return null;
        Item[] runes = Native950Magic.cost(player, spell);
        if (runes == null) return null;
        List<Item> consumed = new ArrayList<Item>();
        Collections.addAll(consumed, extra);
        for (Item rune : runes) {
            if (Native950LeagueRelics.transmutation(player) && Native950LeagueRelics.carriesTransmuter(player)
                    && rune.getId() == NATURE_RUNE) continue;
            consumed.add(rune);
        }
        if (consumed.isEmpty()) return null;
        return new Native950Production.Recipe(spell.name, skill, Math.max(1, level), xp,
                Math.max(-1, animation), Native950Magic.castTicks(spell) - 1,
                consumed.toArray(new Item[consumed.size()]), produced);
    }

    static Native950ProductionMenu.Choice choice(Player player, Native950Magic.Spell spell,
            Native950Production.Recipe recipe, String label, int graphic) { // SKILLS11 magic: package access for Lunar spells
        return choice(player, spell, recipe, label, graphic, -1, 0, 0.0D, 0);
    }

    private static Native950ProductionMenu.Choice choice(Player player, Native950Magic.Spell spell,
            Native950Production.Recipe recipe, String label, int graphic, int alchemyCoins) {
        return choice(player, spell, recipe, label, graphic, -1, 0, 0.0D, alchemyCoins);
    }

    private static Native950ProductionMenu.Choice choice(final Player player, final Native950Magic.Spell spell,
            final Native950Production.Recipe recipe, String label, int graphic,
            final int extraSkill, final int extraLevel, final double extraXp) {
        return choice(player, spell, recipe, label, graphic, extraSkill, extraLevel, extraXp, 0);
    }

    private static Native950ProductionMenu.Choice choice(final Player player, final Native950Magic.Spell spell,
            final Native950Production.Recipe recipe, String label, int graphic,
            final int extraSkill, final int extraLevel, final double extraXp, final int alchemyCoins) {
        final int supply = Native950Magic.wornElementSupply(player);
        final int effect = graphic >= 0 ? graphic : spell.graphic;
        return new Native950ProductionMenu.Choice(label, recipe, amount -> player.getActionManager().setAction(
                new Cast(recipe, spell, supply, effect, extraSkill, extraLevel, extraXp, amount, alchemyCoins)));
    }

    /**
     * One skilling cast on the ActionManager: the recipe pays the runes and the target, the spell
     * supplies the animation, graphic and tick rate, and a second skill may take its own level
     * requirement and experience (Superheat Item smelts at the furnace's Smithing level and pays
     * the furnace's Smithing experience on top of the 53 Magic).
     */
    static class Cast extends Native950ProductionAction {
        private final Native950Magic.Spell spell;
        private final int supply, graphic, extraSkill, extraLevel, alchemyCoins;
        private final double extraXp;
        Cast(Native950Production.Recipe recipe, Native950Magic.Spell spell, int supply, int graphic,
                int extraSkill, int extraLevel, double extraXp, int repetitions) {
            this(recipe, spell, supply, graphic, extraSkill, extraLevel, extraXp, repetitions, 0);
        }
        Cast(Native950Production.Recipe recipe, Native950Magic.Spell spell, int supply, int graphic,
                int extraSkill, int extraLevel, double extraXp, int repetitions, int alchemyCoins) {
            super(recipe, repetitions);
            this.spell = spell; this.supply = supply; this.graphic = graphic;
            this.extraSkill = extraSkill; this.extraLevel = extraLevel; this.extraXp = extraXp;
            this.alchemyCoins = alchemyCoins;
        }
        /** Wiki High Level Alchemy / enchant / Superheat: animation + graphic only, never Make-X 1251. */
        @Override protected boolean showsProgress() { return false; }
        /** Presentation starts when the cast begins so the five-tick High Alch wait is not empty. */
        @Override protected boolean animatesOnComplete() { return false; }
        @Override protected boolean environment(Player player) {
            // Convergence / Divergence need no runes; skip staff-supply drift checks for those casts.
            boolean freeTransmute = Native950LeagueRelics.transmutationSpells(player)
                    && (spell.struct == LOW_ALCHEMY || spell.struct == HIGH_ALCHEMY);
            // The rune bill was resolved against the rune sources worn when the chooser opened.
            if (!freeTransmute && Native950Magic.wornElementSupply(player) != supply) {
                player.sendMessage("Your rune supply changed. Cast " + spell.name + " again.");
                return false;
            }
            if (extraSkill >= 0 && player.getSkills().getLevel(extraSkill) < extraLevel) {
                player.sendMessage("You need level " + extraLevel + " in " + Skills.SKILL_NAME[extraSkill]
                        + " to cast " + spell.name + " on that.");
                return false;
            }
            return true;
        }
        @Override public boolean start(Player player) {
            if (!super.start(player)) return false;
            setActionDelay(player, Math.max(0, Native950Magic.castTicks(spell) - 1));
            present(player);
            return true;
        }
        private void present(Player player) {
            if (recipe.animation >= 0) player.setNextAnimation(new Animation(Native950FletchingSkills15.animation(player, recipe)));
            if (graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(graphic))
                player.setNextGraphics(new Graphics(graphic));
        }
        @Override protected boolean complete(Player player) {
            boolean done;
            if (alchemyCoins > 0) {
                int[] split = alchemyCoinSplit(player, alchemyCoins);
                long pouchBefore = Native950MoneyPouch.total(player);
                Item[] out = split[1] > 0 ? new Item[] {new Item(COINS, split[1])} : new Item[0];
                // Preserve xp / gate via withProduced so High Alch still awards Magic XP (65) after pouch split.
                Native950Production.Recipe paid = recipe.withProduced(out);
                done = paid.complete(player, effectiveLevel(player));
                if (done && split[0] > 0) player.setMoneyPouchValue(pouchBefore + split[0]);
            } else done = super.complete(player);
            if (done && Native950LeagueRelics.transmutationSpells(player) && recipe.produced().length > 0
                    && recipe.produced()[0].getId() != COINS)
                Native950LeagueRelics.transmuteBank(player, recipe.produced()[0]);
            if (done) Native950Ingenuity.consume(player);
            return done;
        }
        @Override public int processWithDelay(Player player) {
            Native950GlacorSuperheat.Receipt glacor = spell.struct == SUPERHEAT ? Native950GlacorSuperheat.capture(player, this, recipe) : null;
            int delay = super.processWithDelay(player);
            if (delay < 0) return delay;
            if (spell.struct == SUPERHEAT && recipe.produced().length > 0) {
                Item made = recipe.produced()[0];
                Native950SmithingBoosts.superheatedBars(player, made.getId(), made.getAmount());
            }
            if (glacor != null) glacor.completed();
            if (extraSkill >= 0 && extraXp > 0) player.getSkills().addXp(extraSkill, extraXp);
            Native950MagicBooks.spellCast(player, spell); // SKILLS11 magic: a cast ends a Spellbook Swap
            // Next repeat: start the cast presentation for the following delay window.
            if (process(player)) present(player);
            return delay;
        }
    }
}

