package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.actions.Action;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SKILLS11P2 Smithing: the masterwork chain (RS3 wiki "Smithing#Masterwork armour", "Masterwork equipment" and the page of
 * every intermediate item) and the pass-2 beneficial items that hang off the same completion points.
 *
 * <ol>
 *   <li><b>Alloy bars</b> at any furnace from the metal bank/backpack, 99 Smithing, 10 XP, 4 ticks ("Concentrated alloy bar",
 *       "Enriched alloy bar", "Immaculate alloy bar"): one of each of the ten core bars -> concentrated; 5 concentrated ->
 *       enriched; 10 enriched -> immaculate. Primed glorious bar: 1 glorious + 100 primal bars, 110 Smithing, 10 XP.</li>
 *   <li><b>Folding</b> ("Partially folded alloy bar", "Glorious bar"): an immaculate alloy bar becomes a partially folded alloy
 *       bar that is folded 1,001 times at an anvil, in sets of 60 folds per action, 2 ticks and 1 XP per fold (1,001 XP in
 *       all); after the last fold it is a glorious bar. Not affected by progress boosts and never heated.</li>
 *   <li><b>Project rows</b> (plate, curved plate, untempered piece, armour piece, rivets, trim, trimmed pieces, alloy spikes,
 *       masterwork 2h sword parts) are ordinary anvil projects in {@code smithing-recipes-skills11p2-950.json}, gated here.</li>
 *   <li><b>Instant anvil rows</b>: lined piece (armour piece + leather, 10 XP, 2 ticks), unfinished pieces (2/5/3/1/1 lined
 *       pieces, 20/50/30/10/10 XP, 5 ticks), final masterwork pieces (unfinished riveted piece, 200/500/300/100/100 XP;
 *       ticks 10/25/15/5/5 = XP/20 from the helm and platebody pages).</li>
 *   <li><b>Riveting</b> ("Apply Rivets" on the unfinished piece): one rivet every 5 ticks, 1 XP per rivet, 20/50/30/10/10
 *       rivets; the item is a partially riveted piece in between.</li>
 *   <li><b>Gates</b> ("It Should Have Been Called Aetherium": "Before the achievement is completed, the process can proceed as
 *       far as unfinished masterwork melee pieces"): final pieces, trims and trimmed pieces need the elder rune +5 set made;
 *       trimming also needs While Guthix Sleeps (Smithing#Masterwork armour; ungated while that quest is not native). The
 *       masterwork 2h sword needs the primal +5 set ("It Still Should Have Been Called Aetherium"). The sword parts carry
 *       "You may only work on one masterwork piece at a time."</li>
 *   <li><b>Scroll of efficiency</b> (read once: 55 Smithing and 55 Dungeoneering): on completing a smithing item each bar in the
 *       recipe has a 2% chance (2.5% with the Orthen furnace core equipped) to be refunded.</li>
 *   <li><b>Advanced smithing autoheater</b> "Change mode": overheat mode spends 50 coal for 60% heat instead of 5 for 30%.</li>
 * </ol>
 * Persistent flags are FeatureState tag 146 (smithing range 145-149): version 1 + an int of flag bits.
 */
public final class Native950SmithingMasterwork {
    private Native950SmithingMasterwork() { }

    /** FeatureState tag 146: version byte 1, then four bytes of {@code FLAG_*} bits. */
    public static final int TAG = 146;
    static final int FLAG_SCROLL = 1 << 10, FLAG_OVERHEAT = 1 << 11, ALL_FLAGS = (1 << 12) - 1;
    /** Elder rune +5 armour (It Should Have Been Called Aetherium) then primal +5 armour (It Still Should...), bits 0-9. */
    static final int[] ELDER_SET = {45680, 45742, 45711, 45835, 45804}, PRIMAL_SET = {57290, 57352, 57383, 57259, 57228};
    static final int ELDER_BITS = 0x1F, PRIMAL_BITS = 0x1F << 5;
    /** While Guthix Sleeps catalogue key (npc-transcripts "quest=145"). */
    static final int WHILE_GUTHIX_SLEEPS = 145;

    // Item ids (dumps/items.txt, 2721).
    static final int CONCENTRATED = 45984, ENRICHED = 45986, IMMACULATE = 45988, PARTIALLY_FOLDED = 45990, GLORIOUS = 45991,
            PRIMED_GLORIOUS = 57444, PRIMAL_BAR = 57435, ARMOUR_PIECE = 45999, LINED = 46001, LEATHER = 1741, RIVETS = 46003,
            SCROLL_OF_EFFICIENCY = 19670, ORTHEN_FURNACE_CORE = 50806, HAMMER = 2347;
    static final int[] CORE_BARS = {2349, 2351, 2353, 2359, 2361, 2363, 44838, 44840, 44842, 44844};
    /** Folds from immaculate to glorious (Partially folded alloy bar: "folded 1,001 times"), sets of 60, 2 ticks each. */
    static final int FOLDS = 1001, FOLD_SET = 60, FOLD_TICKS = 2;
    static final double FOLD_XP = 1.0;
    /** Riveting: "A single rivet is applied every 5 game ticks" (Masterwork rivets), 1 XP a rivet (20 XP for the helm's 20). */
    static final int RIVET_TICKS = 5;
    static final double RIVET_XP = 1.0;
    /**
     * {unfinished piece, lined pieces, partially riveted, rivets, unfinished riveted, final piece, final XP x10, final ticks}:
     * helm, platebody, platelegs, gloves, boots (wiki pages of each piece; cache params 2655/2665/7807/2697 agree).
     */
    static final int[][] PIECES = {
            {46007, 2, 46009, 20, 46010, 45955, 2000, 10},
            {46012, 5, 46014, 50, 46015, 45970, 5000, 25},
            {46017, 3, 46019, 30, 46020, 45975, 3000, 15},
            {46022, 1, 46024, 10, 46025, 45960, 1000, 5},
            {46027, 1, 46029, 10, 46030, 45965, 1000, 5}};
    /** Unfinished masterwork piece: "skill1exp" 20/50/30/10/10 (= lined pieces x 10), 5 ticks (helm page). */
    static final int COMBINE_TICKS = 5, LINE_TICKS = 2;
    /** Instant anvil choices: folding, lining, five unfinished pieces, five final pieces. */
    static final int ANVIL_CHOICES = 12;
    static final double LINE_XP = 10.0;
    /** Scroll of efficiency: 2% per bar, 2.5% with the Orthen furnace core, rolled in [0,1000). */
    static final int EFFICIENCY = 20, EFFICIENCY_ORTHEN = 25;
    /** Advanced autoheater overheat mode: 50 coal -> 60% heat. */
    static final int OVERHEAT_COAL = 50, OVERHEAT_PERCENT = 60;

    // ------------------------------------------------------------------ persistent flags (tag 146)
    static int flags(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return raw == null || !validSaved(raw) ? 0 : (raw[1] & 255) << 24 | (raw[2] & 255) << 16 | (raw[3] & 255) << 8 | raw[4] & 255;
    }
    static void setFlags(Player p, int value) {
        value &= ALL_FLAGS;
        Native950FeatureState.put(p, TAG, value == 0 ? null : new byte[]{1, (byte) (value >>> 24), (byte) (value >>> 16), (byte) (value >>> 8), (byte) value});
    }
    /** Tag 146 payload: version 1 + flag int with no unknown bits; anything else is dropped alone at decode. */
    public static boolean validSaved(byte[] raw) {
        if (raw == null || raw.length != 5 || raw[0] != 1) return false;
        int v = (raw[1] & 255) << 24 | (raw[2] & 255) << 16 | (raw[3] & 255) << 8 | raw[4] & 255;
        return v != 0 && (v & ~ALL_FLAGS) == 0;
    }
    public static boolean aetherium(Player p) { return (flags(p) & ELDER_BITS) == ELDER_BITS; }
    public static boolean stillAetherium(Player p) { return (flags(p) & PRIMAL_BITS) == PRIMAL_BITS; }
    public static boolean efficient(Player p) { return (flags(p) & FLAG_SCROLL) != 0; }
    public static boolean overheat(Player p) { return (flags(p) & FLAG_OVERHEAT) != 0; }
    /** Achievement progress "(X/5)" for It Should Have Been Called Aetherium. */
    public static int aetheriumProgress(Player p) { return Integer.bitCount(flags(p) & ELDER_BITS); }
    static boolean guthixSleeps(Player p) {
        // Quest gate coded as one predicate: enforced as soon as While Guthix Sleeps is native.
        return !Native950QuestRegistry.implemented(WHILE_GUTHIX_SLEEPS) || Native950QuestRegistry.status(p, WHILE_GUTHIX_SLEEPS) == 2;
    }

    // ------------------------------------------------------------------ roster rows (smithing-recipes-skills11p2-950.json)
    /** Gate refusal for a masterwork project row, or null. */
    static String refusal(Player p, Native950SmithingAssets.Row row) {
        if (row == null || !row.masterwork) return null;
        if (Native950SmithingArmour.owns(row.id)) { String why=Native950SmithingArmour.refusal(p,row.id);if(why!=null)return why; }
        if (row.gate == 4 && !Native950FletchingMasterwork.unlocked(p)) return Native950FletchingMasterwork.refusal(p);
        if ((row.gate == 1 || row.gate == 2) && !aetherium(p))
            return "You need to complete the achievement It Should Have Been Called Aetherium to smith masterwork armour.";
        if (row.gate == 2 && !guthixSleeps(p)) return "You need to complete While Guthix Sleeps to trim masterwork armour.";
        if (row.gate == 3 && !stillAetherium(p))
            return "You need to complete the achievement It Still Should Have Been Called Aetherium to smith a masterwork 2h sword.";
        if (row.single && Native950SmithingUnfinished.first(p, product -> {
            Native950SmithingAssets.Row other = Native950Smithing.row(product);
            return other != null && other.single;
        }) >= 0) return "You may only work on one masterwork piece at a time.";
        return null;
    }
    /** Cache check for a masterwork row: identity, level, XP, progress, quantity and hammer match the dump. */
    static boolean validRow(Native950SmithingAssets.Row r) {
        if (!Native950SmithingAssets.item(r.id) || !Native950SmithingAssets.item(r.bar) || r.station != Native950SmithingAssets.ANVIL || r.burial || r.set) return false;
        if (r.gate == 4 && !Native950SmithingBow.valid(r)) return false;
        if (r.gate >= 5 && !Native950SmithingArmour.valid(r)) return false;
        if (r.gate < 0 || r.gate > 6 || r.quantity < 1 || r.quantity > 1000 || r.progress < 1 || r.progress > 100000 || r.inputs == null || r.inputs.length == 0) return false;
        if (r.tool != 0 && (r.tool != HAMMER || !Native950SmithingAssets.item(r.tool))) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(r.id);
        if (d.getCSOpcode(2640, 0) != 14 || d.getCSOpcode(2645, 0) != r.level || d.getCSOpcode(7801, 0) != r.progress || d.getCSOpcode(2653, 1) != r.quantity
                || d.getCSOpcode(2697, -1) / 10.0 != r.xp || d.getCSOpcode(2650, 0) != r.tool || !d.name.equals(r.name)) return false;
        int bank = 0;
        for (int i = 0; i < 10; i++) if (d.getCSOpcode(2655 + i, 0) == Native950SmithingAssets.METAL_BANK_OBJECT) bank += d.getCSOpcode(2665 + i, 0);
        if (bank > 0 != r.metalBank) return false;
        for (Native950SmithingAssets.Ingredient i : r.inputs) if (!Native950SmithingAssets.item(i.id) || i.amount < 1 || i.amount > 1000) return false;
        return true;
    }

    // ------------------------------------------------------------------ completion hooks
    /** Called when an anvil project is finished: achievement pieces and the scroll of efficiency refund. */
    static void completed(Player p, Native950SmithingAssets.Row row) {
        if (p == null || row == null) return;
        int bit = -1;
        for (int i = 0; i < 5; i++) { if (ELDER_SET[i] == row.id) bit = i; if (PRIMAL_SET[i] == row.id) bit = 5 + i; }
        if (bit >= 0) {
            int before = flags(p);
            setFlags(p, before | 1 << bit);
            if ((before & ELDER_BITS) != ELDER_BITS && aetherium(p))
                p.sendMessage("Congratulations! You have completed: 'It Should Have Been Called Aetherium' - You can now smith masterwork armour.");
            if ((before & PRIMAL_BITS) != PRIMAL_BITS && stillAetherium(p))
                p.sendMessage("Congratulations! You have completed: 'It Still Should Have Been Called Aetherium' - You can now smith masterwork 2h swords.");
        }
        refund(p, row.inputs);
    }
    /**
     * Scroll of efficiency: "for every bar used to make it (every bar in the recipe, not every bar it contains) there is a 2%
     * chance for that bar to be immediately refunded. While the Orthen furnace core is equipped, this increases to a 2.5%".
     * Refunded bars go to the metal bank (APPROX (wiki silent on where): the forge draws bars from the metal bank first).
     */
    static int refund(Player p, Native950SmithingAssets.Ingredient[] inputs) {
        if (!efficient(p) || inputs == null) return 0;
        int chance = Native950SmithingBoosts.wearing(p, ORTHEN_FURNACE_CORE) ? EFFICIENCY_ORTHEN : EFFICIENCY, total = 0;
        for (Native950SmithingAssets.Ingredient in : inputs) {
            if (!bar(in.id)) continue;
            int saved = 0;
            for (int n = 0; n < in.amount; n++) if (Native950SmithingBoosts.random.nextInt(1000) < chance) saved++;
            if (saved > 0 && Native950MetalBank.credit(p, in.id, saved)) {
                total += saved;
                p.sendMessage("<col=3cb71e>Your Efficient Smithing trait allows you to save: " + saved + " x " + Native950Production.name(in.id) + "</col>");
            }
        }
        return total;
    }
    /** A metal bar in the recipe sense: the eleven core bars (primal included), silver/gold, and the masterwork bars. */
    static boolean bar(int id) {
        if (Native950SmithingMetals.forBar(id) != null) return true;
        return id == 2355 || id == 2357 || id == CONCENTRATED || id == ENRICHED || id == IMMACULATE || id == GLORIOUS || id == PRIMED_GLORIOUS;
    }

    // ------------------------------------------------------------------ furnace: alloy bars
    private static List<Native950Production.Recipe> furnace;
    /** The four masterwork furnace rows, appended to the ordinary furnace list by {@link Native950Smelting#recipes()}. */
    static synchronized List<Native950Production.Recipe> furnaceRecipes() {
        if (furnace != null) return furnace;
        for (int id : new int[]{CONCENTRATED, ENRICHED, IMMACULATE, GLORIOUS, PRIMED_GLORIOUS, PRIMAL_BAR}) if (!Native950SmithingAssets.item(id)) return Collections.emptyList();
        for (int id : CORE_BARS) if (!Native950SmithingAssets.item(id)) return Collections.emptyList();
        List<Native950Production.Recipe> list = new ArrayList<>();
        Item[] ten = new Item[CORE_BARS.length];
        for (int i = 0; i < ten.length; i++) ten[i] = new Item(CORE_BARS[i], 1);
        list.add(alloy(CONCENTRATED, 99, ten));
        list.add(alloy(ENRICHED, 99, new Item[]{new Item(CONCENTRATED, 5)}));
        list.add(alloy(IMMACULATE, 99, new Item[]{new Item(ENRICHED, 10)}));
        list.add(alloy(PRIMED_GLORIOUS, 110, new Item[]{new Item(GLORIOUS, 1), new Item(PRIMAL_BAR, 100)}));
        furnace = Collections.unmodifiableList(list);
        return furnace;
    }
    /** 10 XP and 4 ticks each (Infobox Recipe on the four bar pages); cache 2645/2697 agree. */
    private static Native950Production.Recipe alloy(int id, int level, Item[] inputs) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d.getCSOpcode(2645, 0) != level || d.getCSOpcode(2697, -1) != 100) throw new IllegalStateException("Changed950 alloy bar " + id);
        return new Native950Production.Recipe(d.name, Skills.SMITHING, level, 10.0, 32626, ALLOY_TICKS, inputs, new Item[]{new Item(id, 1)}).withMetalBank();
    }
    static final int ALLOY_TICKS = 4;
    static boolean alloy(int product) { return product == CONCENTRATED || product == ENRICHED || product == IMMACULATE || product == PRIMED_GLORIOUS; }

    // ------------------------------------------------------------------ anvil: instant rows and folding
    /** The instant masterwork rows offered at an anvil (added to {@link Native950Smithing#choices}). */
    static List<Native950ProductionMenu.Choice> anvilChoices(Player p, WorldObject anvil) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<>();
        if (!ready()) return list;
        Native950Production.Recipe fold = new Native950Production.Recipe("Partially folded alloy bar", Skills.SMITHING, 99, 0, 22143, FOLD_TICKS,
                new Item[]{new Item(IMMACULATE, 1)}, new Item[]{new Item(PARTIALLY_FOLDED, 1)}, HAMMER);
        list.add(new Native950ProductionMenu.Choice("Partially folded alloy bar (level 99)", fold, n -> fold(p, anvil)));
        Native950Production.Recipe line = new Native950Production.Recipe("Lined masterwork melee armour piece", Skills.SMITHING, 99, LINE_XP, 22143, LINE_TICKS,
                new Item[]{new Item(ARMOUR_PIECE, 1), new Item(LEATHER, 1)}, new Item[]{new Item(LINED, 1)});
        list.add(choice(p, anvil, line));
        for (int[] piece : PIECES) {
            Native950Production.Recipe combine = new Native950Production.Recipe(ItemDefinitions.getItemDefinitions(piece[0]).name, Skills.SMITHING, 99, piece[1] * 10.0,
                    22143, COMBINE_TICKS, new Item[]{new Item(LINED, piece[1])}, new Item[]{new Item(piece[0], 1)});
            list.add(choice(p, anvil, combine));
        }
        for (int[] piece : PIECES) {
            Native950Production.Recipe finish = new Native950Production.Recipe(ItemDefinitions.getItemDefinitions(piece[5]).name, Skills.SMITHING, 99, piece[6] / 10.0,
                    22143, piece[7], new Item[]{new Item(piece[4], 1)}, new Item[]{new Item(piece[5], 1)})
                    .withGate(pl -> aetherium(pl) ? null : "You need to complete the achievement It Should Have Been Called Aetherium to smith masterwork armour.");
            list.add(choice(p, anvil, finish));
        }
        return list;
    }
    static boolean ready() {
        for (int id : new int[]{IMMACULATE, PARTIALLY_FOLDED, GLORIOUS, ARMOUR_PIECE, LINED, LEATHER, RIVETS}) if (!Native950SmithingAssets.item(id)) return false;
        for (int[] piece : PIECES) for (int i : new int[]{0, 2, 4, 5}) if (!Native950SmithingAssets.item(piece[i])) return false;
        return true;
    }
    private static Native950ProductionMenu.Choice choice(Player p, WorldObject anvil, Native950Production.Recipe recipe) {
        final WorldObject captured = new WorldObject(anvil);
        return new Native950ProductionMenu.Choice(recipe.productName() + " (level " + recipe.level + ")", recipe, n -> {
            if (!Native950Smithing.inReach(p, captured)) return;
            p.setNextFaceWorldTile(captured);
            p.getActionManager().setAction(new Native950ProductionAction(recipe, n) {
                @Override protected boolean environment(Player player) { return Native950Smithing.inReach(player, captured); }
                // The blacksmith's outfit adds its percentage to every Smithing gain (Blacksmith's outfit).
                @Override protected boolean complete(Player player) {
                    if (!super.complete(player)) return false;
                    // Outfit and brawling awards are part of the committed recipe.
                    return true;
                }
            });
        });
    }

    // Per-instance counters on partially folded bars / partially riveted pieces, stored like the unfinished smithing item
    // (charges word + instance UUID, which Native950ItemState saves, banks and trades).
    private static final int COUNTER_MARKER = 0x20000000;
    private static final long COUNTER_LSB = 0x6L << 60, LSB_MASK = 0xFL << 60;
    private static final Random IDS = new Random();
    static int counter(Item item) {
        if (item == null || item.getAmount() != 1 || (item.getCharges() & COUNTER_MARKER) == 0) return 0;
        Object key = item.getAttributes() == null ? null : item.getAttributes().get(Key.ITEM_UUID);
        return key instanceof UUID && (((UUID) key).getLeastSignificantBits() & LSB_MASK) == COUNTER_LSB ? item.getCharges() & 0xFFFF : 0;
    }
    static void setCounter(Item item, int value) {
        ConcurrentHashMap<Key, Object> attributes = new ConcurrentHashMap<>();
        Object old = item.getAttributes() == null ? null : item.getAttributes().get(Key.ITEM_UUID);
        long msb = old instanceof UUID ? ((UUID) old).getMostSignificantBits() : IDS.nextLong() | 1L;
        attributes.put(Key.ITEM_UUID, new UUID(msb, COUNTER_LSB));
        item.setCharges(0);
        item.setCharges(COUNTER_MARKER | Math.max(0, Math.min(0xFFFF, value)));
        item.setAttributes(attributes);
    }

    /** Anvil click / bar on anvil: fold the first partially folded (or immaculate) alloy bar, one set of 60 folds. */
    public static boolean fold(Player p, WorldObject anvil) {
        if (p == null || !Native950Smithing.inReach(p, anvil)) return false;
        if (slot(p, PARTIALLY_FOLDED) < 0 && slot(p, IMMACULATE) < 0) { p.sendMessage("You need an immaculate alloy bar to fold."); return false; }
        if (p.getSkills().getLevel(Skills.SMITHING) < 99) { p.sendMessage("You need level 99 in Smithing to fold alloy bars."); return false; }
        if (!Native950SmithingHammer.available(p)) { p.sendMessage("You need a hammer in your backpack or tool belt."); return false; }
        p.setNextFaceWorldTile(anvil);
        final WorldObject captured = new WorldObject(anvil);
        return p.getActionManager().setAction(new Fold(captured));
    }
    static int slot(Player p, int id) {
        for (int i = 0; i < 28; i++) { Item item = p.getInventory().getItem(i); if (item != null && item.getId() == id) return i; }
        return -1;
    }
    /** Sets of 60 folds (Partially folded alloy bar: "in sets of 60 with a single continuous action. Each fold takes 2 ticks"). */
    static final class Fold extends Action {
        final WorldObject anvil; int done;
        Fold(WorldObject anvil) { this.anvil = anvil; }
        @Override public boolean start(Player p) { if (!process(p)) return false; setActionDelay(p, FOLD_TICKS - 1); return true; }
        @Override public boolean process(Player p) {
            return Native950Production.Recipe.ready(p) && Native950Smithing.inReach(p, anvil) && done < FOLD_SET
                    && Native950SmithingHammer.available(p) && (slot(p, PARTIALLY_FOLDED) >= 0 || slot(p, IMMACULATE) >= 0);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int s = slot(p, PARTIALLY_FOLDED);
            if (s < 0) {
                // The immaculate bar is worked into a partially folded bar by the first fold.
                s = slot(p, IMMACULATE);
                p.getInventory().getItems().set(s, new Item(PARTIALLY_FOLDED, 1));
            }
            Item bar = p.getInventory().getItem(s);
            int folds = counter(bar) + 1;Native950SmithingHammer.strike(p);
            done++;
            Native950ProductionGloves.award(p,Skills.SMITHING,Native950SmithingBoosts.experience(p,FOLD_XP));
            p.setNextAnimation(new Animation(22143));
            if (folds >= FOLDS) {
                p.getInventory().getItems().set(s, new Item(GLORIOUS, 1));
                p.getInventory().refresh(s);
                p.sendMessage("You fold the alloy bar for the final time, creating a glorious bar.");
                return -1;
            }
            setCounter(bar, folds);
            p.getInventory().refresh(s);
            return done >= FOLD_SET ? -1 : FOLD_TICKS - 1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ riveting
    static int[] piece(int id) { for (int[] piece : PIECES) if (piece[0] == id || piece[2] == id) return piece; return null; }
    /** Backpack option names this class answers (one hook in Native950Interactions.backpack). */
    public static boolean handlesOption(int itemId, String option) {
        if (option == null) return false;
        if ("Apply Rivets".equalsIgnoreCase(option)) return piece(itemId) != null;
        if ("Read".equalsIgnoreCase(option)) return itemId == SCROLL_OF_EFFICIENCY;
        if ("Change mode".equalsIgnoreCase(option)) return itemId == Native950SmithingBoosts.ADVANCED_AUTOHEATER;
        return Native950SmithingWorkshop.handlesOption(itemId, option);
    }
    public static boolean option(Player p, int slot, int itemId, String option) {
        if (p == null || !handlesOption(itemId, option)) return false;
        if ("Apply Rivets".equalsIgnoreCase(option)) return rivet(p, slot);
        if ("Read".equalsIgnoreCase(option)) return readScroll(p, slot);
        if ("Change mode".equalsIgnoreCase(option)) {
            boolean on = !overheat(p);
            setFlags(p, on ? flags(p) | FLAG_OVERHEAT : flags(p) & ~FLAG_OVERHEAT);
            // APPROX (wiki silent on the text): the mode names are the wiki's.
            p.sendMessage(on ? "Your autoheater is now in overheat mode: it will use 50 coal to restore 60% heat."
                    : "Your autoheater is now in standard mode: it will use 5 coal to restore 30% heat.");
            return true;
        }
        return Native950SmithingWorkshop.option(p, slot, itemId, option);
    }
    static boolean rivet(Player p, int slot) {
        Item item = p.getInventory().getItem(slot);
        int[] piece = item == null ? null : piece(item.getId());
        if (piece == null) return false;
        if (p.getSkills().getLevel(Skills.SMITHING) < 99) { p.sendMessage("You need level 99 in Smithing to apply masterwork rivets."); return false; }
        if (!p.getInventory().containsItem(RIVETS, 1)) { p.sendMessage("You need masterwork rivets to rivet this."); return false; }
        return p.getActionManager().setAction(new Rivet(slot));
    }
    static final class Rivet extends Action {
        final int slot;
        Rivet(int slot) { this.slot = slot; }
        @Override public boolean start(Player p) { if (!process(p)) return false; setActionDelay(p, RIVET_TICKS - 1); return true; }
        @Override public boolean process(Player p) {
            Item item = p.getInventory().getItem(slot);
            return Native950Production.Recipe.ready(p) && item != null && piece(item.getId()) != null && p.getInventory().containsItem(RIVETS, 1);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            Item item = p.getInventory().getItem(slot);
            int[] piece = piece(item.getId());
            int applied = item.getId() == piece[2] ? counter(item) : 0;
            p.getInventory().deleteItem(RIVETS, 1);
            applied++;
            Native950ProductionGloves.award(p,Skills.SMITHING,Native950SmithingBoosts.experience(p,RIVET_XP));
            p.setNextAnimation(new Animation(22143));
            if (applied >= piece[3]) {
                p.getInventory().getItems().set(slot, new Item(piece[4], 1));
                p.getInventory().refresh(slot);
                return -1;
            }
            Item partial = item.getId() == piece[2] ? item : new Item(piece[2], 1);
            setCounter(partial, applied);
            p.getInventory().getItems().set(slot, partial);
            p.getInventory().refresh(slot);
            return RIVET_TICKS - 1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    /** Examine text for the counted items, or null (wiki infobox examines). */
    public static String examine(Item item) {
        if (item == null) return null;
        if (item.getId() == PARTIALLY_FOLDED)
            return "This Partially folded alloy bar has been folded " + counter(item) + " times"; // {{Sic}} on the wiki
        int[] piece = piece(item.getId());
        if (piece != null && item.getId() == piece[2]) return "Needs more rivets applied. (" + counter(item) + "/" + piece[3] + " rivets)";
        return null;
    }

    // ------------------------------------------------------------------ scroll of efficiency
    static boolean readScroll(Player p, int slot) {
        if (efficient(p)) { p.sendMessage("You have already unlocked the Efficient Smithing trait."); return true; }
        if (p.getSkills().getLevelForXp(Skills.SMITHING) < 55 || p.getSkills().getLevelForXp(Skills.DUNGEONEERING) < 55) {
            p.sendMessage("You need level 55 in Smithing and Dungeoneering to read this scroll.");
            return true;
        }
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != SCROLL_OF_EFFICIENCY) return false;
        p.getInventory().deleteItem(slot, item);
        setFlags(p, flags(p) | FLAG_SCROLL);
        p.sendMessage("The secret is yours! You now have a 2% chance to refund bars you've used to create your smithing items.");
        return true;
    }
}
