package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SKILLS11 magic: the Lunar spellbook's utility and skilling spells (RuneScape Wiki, <i>Lunar spells</i> and each spell's
 * page; the wiki lists them as the 66-99 non-combat Magic training methods).
 *
 * <p>Levels and rune bills are the cache's (magic-books-950.tsv). The cache stores no experience for skilling rows
 * (2891 = 0), so {@link #WIKI_XP} carries each page's infobox {@code exp}. Implemented:</p>
 * <ul>
 *   <li><b>Humidify</b> (68, 65 XP once per cast): fills every empty bowl, bucket, jug, vial, waterskin (0), watering can and
 *       clay (into soft clay) in the backpack.</li>
 *   <li><b>Superglass Make</b> (77, 78 XP): every bucket of sand + seaweed / swamp weed / soda ash pair becomes molten glass,
 *       "producing on average 1.3 pieces" (30% chance of a second piece per pair), 10 Crafting XP per pair (Molten glass:
 *       "only gives 10 Crafting experience per molten glass"; the recipe infobox pays 140 for 14 sets); buckets are consumed.</li>
 *   <li><b>String Jewellery</b> (80): strings each unstrung amulet "one by one ... taking 1.8 seconds per amulet ... 4 Crafting
 *       experience and 83 Magic experience per amulet, costing the runes for every one strung"; no Crafting level.</li>
 *   <li><b>Spin Flax</b> (81): 5 flax per cast into bowstrings, recast until none left; 83 Magic and 75 Crafting (15 per
 *       bowstring) per cast of 5, 3 ticks (Bowstring recipe infobox).</li>
 *   <li><b>Bake Pie</b> (65, 60 XP per pie): cooks each uncooked pie one by one without burning, needing its Cooking level and
 *       paying its Cooking XP (Native950CookingTable), one rune set per pie.</li>
 *   <li><b>Cure Me</b> (71, 69 XP), <b>Cure Group</b> (74, 74 XP; the caster and players within one square).</li>
 *   <li><b>Vengeance</b> (94, 112 XP), <b>Vengeance Group</b> (95, 120 XP; the caster and players within one square),
 *       <b>Disruption Shield</b> (90, 97 XP) - see {@link Native950LunarCombat}.</li>
 *   <li><b>Magic Imbue</b> (82, 86 XP): combination runes without a talisman for 12 seconds, recast at most every 12.6 s.</li>
 *   <li>Using an <b>astral rune</b> on an item in the backpack (the surface Native950MagicUtility uses for every targeted
 *       spell): <b>Plank Make</b> (86, 90 XP, one log per cast every 3 ticks plus 70% of the sawmill fee in coins) and <b>Make
 *       Leather</b> (83, 87 XP per cast, tans every hide of the targeted type; never yak-hide).</li>
 * </ul>
 * Quest unlocks (Lunar Diplomacy for the book, Dream Mentor for Humidify / Superglass Make / Spin Flax / Plank Make / Stat Spy /
 * Monster Examine / Dream / Spellbook Swap) are enforced once the quest is native; Livid Farm unlocks are not modelled.
 */
public final class Native950LunarSpells {
    private Native950LunarSpells() { }

    public static final int BAKE_PIE = 14825, CURE_PLANT = 14826, MONSTER_EXAMINE = 14827, NPC_CONTACT = 14828, CURE_OTHER = 14829,
            HUMIDIFY = 14830, CURE_ME = 14834, CURE_GROUP = 14839, REPAIR_POUCH = 14840, STAT_SPY = 14842, SUPERGLASS = 14845,
            REMOTE_FARM = 14846, DREAM = 14849, SPIRITUAL_HEALING = 44699, STRING_JEWELLERY = 14851, POTION_SHARE = 44700,
            MAGIC_IMBUE = 14853, MAKE_LEATHER = 14854, FERTILE_SOIL = 14855, PLANK_MAKE = 14859, TUNE_BANE = 14861,
            DISRUPTION_SHIELD = 14865, HEAL_OTHER = 14866, VENGEANCE_OTHER = 14869, VENGEANCE = 14870, VENGEANCE_GROUP = 14871,
            HEAL_GROUP = 14872, BORROWED_POWER = 14874, SPIN_FLAX = 39785, TRAP_TELEKINESIS = 44702, FIRE_URN = 44703,
            SIFT_SOIL = 44704, TELEKINETIC_GRIND = 44701, PARADOX = 51279;
    public static final int ASTRAL_RUNE = 9075, COINS = 995;

    /** Infobox {@code exp} of every Lunar skilling/utility page (cache 2891 is 0 on these rows). */
    public static final Map<Integer, Double> WIKI_XP;
    static {
        Map<Integer, Double> xp = new LinkedHashMap<Integer, Double>();
        xp.put(BAKE_PIE, 60D); xp.put(CURE_PLANT, 60D); xp.put(NPC_CONTACT, 63D); xp.put(HUMIDIFY, 65D); xp.put(CURE_ME, 69D);
        xp.put(CURE_GROUP, 74D); xp.put(REPAIR_POUCH, 75D); xp.put(SUPERGLASS, 78D); xp.put(STRING_JEWELLERY, 83D);
        xp.put(SPIN_FLAX, 83D); xp.put(MAGIC_IMBUE, 86D); xp.put(FIRE_URN, 86D); xp.put(MAKE_LEATHER, 87D); xp.put(FERTILE_SOIL, 87D);
        xp.put(TELEKINETIC_GRIND, 89D); xp.put(PLANK_MAKE, 90D); xp.put(TUNE_BANE, 90D); xp.put(SIFT_SOIL, 93D); xp.put(PARADOX, 97D);
        xp.put(TRAP_TELEKINESIS, 132D); xp.put(Native950MagicBooks.SWAP_LUNAR, 130D); xp.put(Native950MagicBooks.SWAP_LUNAR_STANDARD, 130D);
        xp.put(Native950MagicBooks.SWAP_LUNAR_ANCIENT, 130D); xp.put(BORROWED_POWER, 0D);
        // Rows the cache does carry (2891): the wiki agrees except Tele-group Moonclan (cache 66, wiki 67) - the wiki wins.
        xp.put(14832, 67D);
        // Ancient (Seren / Senntisten) rows the wiki pays that the cache omits or differs on: Crystal Mask 112, Crystallise 95,
        // Rapid Growth 95, Vampyrism 155 (cache 154).
        xp.put(32257, 112D); xp.put(32256, 95D); xp.put(32259, 95D); xp.put(53079, 155D);
        WIKI_XP = Collections.unmodifiableMap(xp);
    }

    /** Experience of one cast: the wiki table first, the cache's 2891 otherwise. */
    public static double xp(Native950Magic.Spell spell) {
        Double wiki = spell == null ? null : WIKI_XP.get(spell.struct);
        return wiki != null ? wiki.doubleValue() : spell == null ? 0 : spell.xp10 / 10.0D;
    }

    /** The runes of one cast after staves, plus time runes (param 9235); null when the backpack cannot pay. */
    public static Item[] bill(Player p, Native950Magic.Spell spell) { return Native950Magic.cost(p, spell); }
    private static String noRunes(Native950Magic.Spell spell) {
        return "You do not have the runes to cast " + spell.name + ": " + Native950Magic.billOf(spell) + ".";
    }

    /** Quest gates of the Lunar teleports (wiki unlock lines), enforced once native. */
    static String teleportRefusal(Player p, Native950Magic.Spell spell) {
        if (spell.struct == 14867 || spell.struct == 14868) return Native950HousingPortals.questRefusal(p, "My Arm's Big Adventure");
        if (spell.struct == 51274) return Native950HousingPortals.questRefusal(p, "Legends' Quest");
        return null;
    }
    /** Dream Mentor rows (wiki unlock lines). */
    static boolean dreamMentor(int struct) {
        return struct == HUMIDIFY || struct == SUPERGLASS || struct == SPIN_FLAX || struct == PLANK_MAKE || struct == STAT_SPY
                || struct == MONSTER_EXAMINE || struct == DREAM;
    }

    // ------------------------------------------------------------------ book click

    /** Casts a Lunar (non-teleport) spell from the book. Returns true when the cast went ahead. */
    static boolean cast(Player p, Native950Magic.Spell spell) {
        if (dreamMentor(spell.struct)) {
            String gate = Native950HousingPortals.questRefusal(p, "Dream Mentor");
            if (gate != null) { p.sendMessage(gate); return false; }
        }
        switch (spell.struct) {
            case HUMIDIFY: return humidify(p, spell);
            case SUPERGLASS: return superglass(p, spell);
            case STRING_JEWELLERY: return loop(p, spell, stringRows(), 3, Skills.CRAFTING, 4D, 1, "You have no unstrung jewellery to string.");
            case SPIN_FLAX: return loop(p, spell, flaxRows(), 3, Skills.CRAFTING, 15D, 5, "You have no flax to spin.");
            case BAKE_PIE: return loop(p, spell, pieRows(p), 3, Skills.COOKING, -1, 1, "You have no uncooked pies to bake.");
            case CURE_ME: return cureMe(p, spell);
            case CURE_GROUP: return cureGroup(p, spell);
            case VENGEANCE: case VENGEANCE_GROUP: return vengeance(p, spell);
            case DISRUPTION_SHIELD: return disruptionShield(p, spell);
            case MAGIC_IMBUE: return magicImbue(p, spell);
            case NPC_CONTACT: return Native950NpcContact.open(p, spell); // SKILLS11P2 magic
            case HEAL_GROUP: return Native950LunarOthers.healGroup(p, spell); // SKILLS11P2 magic
            case 14835: return Native950LunarExtras.hunterKit(p, spell); // SKILLS11P2 magic: Hunter Kit
            case FIRE_URN: return Native950LunarExtras.fireUrn(p, spell); // SKILLS11P2 magic
            default:
                if (Native950SpellTargets.targetMask(spell) != 0) { // SKILLS11P2 magic: cast from the HUD onto its target
                    p.sendMessage("Select " + spell.name + " in the Magic book, then click its target.");
                    return false;
                }
                p.sendMessage(spell.name + " is not available yet on this server.");
                return false;
        }
    }

    /** Pays one cast's runes plus {@code extra}, gives {@code produced}; false (nothing taken) when it cannot. */
    static boolean pay(Player p, Native950Magic.Spell spell, Item[] extra, Item[] produced) {
        Item[] runes = bill(p, spell);
        if (runes == null) { p.sendMessage(noRunes(spell)); return false; }
        Item[] consumed = new Item[runes.length + extra.length];
        System.arraycopy(runes, 0, consumed, 0, runes.length);
        System.arraycopy(extra, 0, consumed, runes.length, extra.length);
        if (!Native950Skilling.exchange(p, consumed, produced)) { p.sendMessage("You do not have enough backpack space to cast " + spell.name + "."); return false; }
        Native950Ingenuity.consume(p); // Paid spell commit, not the earlier queued production selection.
        return true;
    }
    private static void effects(Player p, Native950Magic.Spell spell) {
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        if (spell.graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(spell.graphic)) p.setNextGraphics(new Graphics(spell.graphic));
    }

    // ------------------------------------------------------------------ Humidify

    /** Empty vessel -> filled (Humidify table: bowl, bucket, clay, jug, vial, waterskin (0); watering cans (Humidify text)). */
    static final int[][] HUMIDIFY_ROWS = {
        {1923, 1921}, {1925, 1929}, {434, 1761}, {1935, 1937}, {229, 227}, {1831, 1823},
        {5331, 5340}, {5333, 5340}, {5334, 5340}, {5335, 5340}, {5336, 5340}, {5337, 5340}, {5338, 5340}, {5339, 5340}
    };
    static boolean humidify(Player p, Native950Magic.Spell spell) {
        List<Item> in = new ArrayList<Item>(), out = new ArrayList<Item>();
        for (int[] row : HUMIDIFY_ROWS) {
            int n = p.getInventory().getAmountOf(row[0]);
            if (n > 0) { in.add(new Item(row[0], n)); out.add(new Item(row[1], n)); }
        }
        // APPROX (wiki silent): the refusal text is not quoted on the page.
        if (in.isEmpty()) { p.sendMessage("You have nothing in your backpack that this spell can humidify."); return false; }
        if (!pay(p, spell, in.toArray(new Item[0]), out.toArray(new Item[0]))) return false;
        for (Item vessel : in) if (vessel.getId() == 1831) Native950AchievementEveryday.humidifiedWaterskin(p);
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        return true;
    }

    // ------------------------------------------------------------------ Superglass Make

    public static final int BUCKET_OF_SAND = 1783, MOLTEN_GLASS = 1775;
    public static final int[] GLASS_SECONDARIES = {401, 10978, 1781}; // seaweed, swamp weed, soda ash
    public static final double SUPERGLASS_EXTRA = 0.30D, SUPERGLASS_CRAFTING = 10D;
    static boolean superglass(Player p, Native950Magic.Spell spell) { return superglass(p, spell, null); }
    /** {@code rolls} (acceptance): one value in [0,1) per pair; null uses the world RNG. */
    static boolean superglass(Player p, Native950Magic.Spell spell, double[] rolls) {
        int sand = p.getInventory().getAmountOf(BUCKET_OF_SAND);
        List<Item> in = new ArrayList<Item>();
        int pairs = 0;
        for (int weed : GLASS_SECONDARIES) {
            int use = Math.min(sand - pairs, p.getInventory().getAmountOf(weed));
            if (use > 0) { in.add(new Item(weed, use)); pairs += use; }
        }
        if (pairs <= 0) { p.sendMessage("You need buckets of sand and seaweed, swamp weed or soda ash to cast Superglass Make."); return false; }
        in.add(new Item(BUCKET_OF_SAND, pairs));
        int glass = 0;
        for (int i = 0; i < pairs; i++) {
            double roll = rolls != null && i < rolls.length ? rolls[i] : Utils.randomDouble();
            glass += roll < SUPERGLASS_EXTRA ? 2 : 1;
        }
        if (!pay(p, spell, in.toArray(new Item[0]), new Item[] {new Item(MOLTEN_GLASS, glass)})) return false;
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        p.getSkills().addXp(Skills.CRAFTING, SUPERGLASS_CRAFTING * pairs);
        return true;
    }

    // ------------------------------------------------------------------ one-by-one spells (String Jewellery, Spin Flax, Bake Pie)

    /** One per-unit conversion: input -> output, the second skill's level and experience (-1 = use the row's). */
    static final class Row {
        final int input, output, level; final double xp;
        Row(int input, int output, int level, double xp) { this.input = input; this.output = output; this.level = level; this.xp = xp; }
    }
    static List<Row> stringRows() {
        List<Row> rows = new ArrayList<Row>();
        for (Native950Production.Recipe r : Native950Crafting.recipes()) {
            if (!r.label.startsWith("String")) continue;
            Item[] in = r.consumed(), out = r.produced();
            int unstrung = -1;
            for (Item i : in) if (i.getId() != 1759) unstrung = i.getId();
            if (unstrung > 0 && out.length == 1) rows.add(new Row(unstrung, out[0].getId(), 0, 4D));
        }
        return rows;
    }
    static List<Row> flaxRows() { return Collections.singletonList(new Row(1779, 1777, 0, 15D)); }
    static List<Row> pieRows(Player p) {
        List<Row> rows = new ArrayList<Row>();
        for (Item held : p.getInventory().items.getItems()) {
            if (held == null) continue;
            for (Native950CookingTable.Row c : Native950CookingTable.forRaw(held.getId())) {
                String name = Native950CacheItems.definition(c.product).getName();
                if (name != null && name.toLowerCase().endsWith(" pie") && c.extra.length == 0) { rows.add(new Row(c.raw, c.product, c.level, c.xp)); break; }
            }
        }
        return rows;
    }

    /**
     * Converts {@code batch} units per cast every {@code ticks} ticks until none is left, paying the runes and the Magic
     * experience per cast and {@code skillXp} (or the row's) per unit in {@code skill}.
     */
    static boolean loop(Player p, Native950Magic.Spell spell, List<Row> rows, int ticks, int skill, double skillXp, int batch, String none) {
        List<Row> held = new ArrayList<Row>();
        for (Row r : rows) if (p.getInventory().containsItem(r.input, 1)) held.add(r);
        if (held.isEmpty()) { p.sendMessage(none); return false; }
        if (bill(p, spell) == null) { p.sendMessage(noRunes(spell)); return false; }
        p.resetWalkSteps();
        return p.getActionManager().setAction(new Loop(spell, held, ticks, skill, skillXp, batch));
    }
    static final class Loop extends Action {
        final Native950Magic.Spell spell; final List<Row> rows; final int ticks, skill, batch; final double skillXp;
        Loop(Native950Magic.Spell spell, List<Row> rows, int ticks, int skill, double skillXp, int batch) {
            this.spell = spell; this.rows = rows; this.ticks = ticks; this.skill = skill; this.skillXp = skillXp; this.batch = batch;
        }
        @Override public boolean start(Player p) { setActionDelay(p, 0); return true; }
        @Override public boolean process(Player p) { return !p.isDead() && p.isActive() && !p.hasFinished(); }
        @Override public int processWithDelay(Player p) {
            for (Row r : rows) {
                int n = Math.min(batch, p.getInventory().getAmountOf(r.input));
                if (n <= 0) continue;
                if (r.level > 0 && p.getSkills().getLevel(skill) < r.level) continue;
                if (!pay(p, spell, new Item[] {new Item(r.input, n)}, new Item[] {new Item(r.output, n)})) return -1;
                if(spell.struct==STRING_JEWELLERY)Native950AchievementMagic.strung(p);
                effects(p, spell);
                double unitXp = skillXp >= 0 ? skillXp : r.xp;
                // String Jewellery pays 83 Magic per amulet (one amulet per cast); Spin Flax 83 per cast of five.
                p.getSkills().addXp(Skills.MAGIC, xp(spell));
                if (unitXp > 0) p.getSkills().addXp(skill, unitXp * n);
                Native950MagicBooks.spellCast(p, spell);
                return ticks - 1;
            }
            return -1;
        }
        @Override public void stop(Player p) { }
    }

    // ------------------------------------------------------------------ cures and combat buffs

    static boolean cureMe(Player p, Native950Magic.Spell spell) {
        // APPROX (wiki silent): refusal text.
        if (!p.getPoison().isPoisoned()) { p.sendMessage("You are not poisoned."); return false; }
        if (!pay(p, spell, new Item[0], new Item[0])) return false;
        p.getPoison().reset();
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        return true;
    }
    static boolean cureGroup(Player p, Native950Magic.Spell spell) {
        if (!pay(p, spell, new Item[0], new Item[0])) return false;
        for (Player other : nearby(p)) if (other.getPoison().isPoisoned()) other.getPoison().reset();
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        return true;
    }
    /**
     * The caster and every player within one square (Cure Group, Vengeance Group, Heal Group). SKILLS11P2 magic: other players
     * are included only with Accept Aid on (wiki Cure Group / Vengeance Group / Heal Group: "Players must have Accept Aid").
     */
    static List<Player> nearby(Player p) {
        return nearby(p,Native950DropSocialSettings.LUNAR);
    }
    static List<Player> nearby(Player p,int kind){
        List<Player> out = new ArrayList<Player>();
        out.add(p);
        for (Player other : World.getPlayers()) {
            if (other == null || other == p || !other.isActive() || other.hasFinished() || other.getPlane() != p.getPlane()) continue;
            if(!Native950DropSocialSettings.accepts(other,p,Native950DropSocialSettings.LUNAR))continue;
            if (!Native950DropSocialSettings.accepts(other,p,kind)) continue;
            if (Math.abs(other.getX() - p.getX()) <= 1 && Math.abs(other.getY() - p.getY()) <= 1) out.add(other);
        }
        return out;
    }
    static boolean vengeance(Player p, Native950Magic.Spell spell) {
        String refusal = Native950LunarCombat.vengeanceRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (!pay(p, spell, new Item[0], new Item[0])) return false;
        if (spell.struct == VENGEANCE_GROUP) {
            // SKILLS11P2 magic (pass-1 bug: it used Cure Group's one square). Wiki Vengeance Group: "applies the effect of
            // Vengeance on up to 50 players within a 4 square radius of the caster (7x7 square centred on the caster), with the
            // caster having the top priority and players already under the effects of Vengeance with the lowest priority";
            // "the player is informed how many players received the Vengeance effect". The 7x7 square is used.
            List<Player> group = vengeanceGroup(p);
            for (Player other : group) Native950LunarCombat.armVengeance(other);
            p.sendMessage("Vengeance Group affected " + group.size() + (group.size() == 1 ? " player." : " players.")); // APPROX (wiki paraphrase)
        }
        else Native950LunarCombat.armVengeance(p);
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        return true;
    }
    /** SKILLS11P2 magic: Vengeance Group targets - caster first, then the 7x7 square, players already avenged last, at most 50. */
    public static final int VENGEANCE_GROUP_RADIUS = 3, VENGEANCE_GROUP_MAX = 50;
    static List<Player> vengeanceGroup(Player p) {
        List<Player> fresh = new ArrayList<Player>(), avenged = new ArrayList<Player>();
        for (Player other : World.getPlayers()) {
            if (other == null || other == p || !other.isActive() || other.hasFinished() || other.getPlane() != p.getPlane()) continue;
            if (Math.abs(other.getX() - p.getX()) > VENGEANCE_GROUP_RADIUS || Math.abs(other.getY() - p.getY()) > VENGEANCE_GROUP_RADIUS) continue;
            (Native950LunarCombat.vengeanceActive(other) ? avenged : fresh).add(other);
        }
        List<Player> out = new ArrayList<Player>();
        out.add(p); out.addAll(fresh); out.addAll(avenged);
        return out.size() > VENGEANCE_GROUP_MAX ? new ArrayList<Player>(out.subList(0, VENGEANCE_GROUP_MAX)) : out;
    }
    static boolean disruptionShield(Player p, Native950Magic.Spell spell) {
        String refusal = Native950LunarCombat.shieldRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (!pay(p, spell, new Item[0], new Item[0])) return false;
        Native950LunarCombat.armShield(p);
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        return true;
    }

    // ------------------------------------------------------------------ Magic Imbue

    static final String IMBUE_UNTIL = "native950.lunar.imbueUntil";
    /** "combination runes without needing to use opposing talismans for about 12 seconds"; "once about every 12.6 seconds". */
    public static final long IMBUE_MILLIS = 12_000L, IMBUE_RECAST = 12_600L;
    static final String IMBUE_CAST = "native950.lunar.imbueCast";
    static boolean magicImbue(Player p, Native950Magic.Spell spell) {
        long now = Utils.currentTimeMillis();
        Object last = p.getTemporaryAttributtes().get(IMBUE_CAST);
        if (last instanceof Long && now - (Long) last < IMBUE_RECAST) { p.sendMessage("You can only cast Magic Imbue every 12 seconds."); return false; }
        if (!pay(p, spell, new Item[0], new Item[0])) return false;
        p.getTemporaryAttributtes().put(IMBUE_CAST, now);
        p.getTemporaryAttributtes().put(IMBUE_UNTIL, now + IMBUE_MILLIS);
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        p.sendMessage("You are charged to combine runes!");
        return true;
    }
    /** True while Magic Imbue lets combination runes be crafted without a talisman. */
    public static boolean imbued(Player p) {
        Object until = p == null ? null : p.getTemporaryAttributtes().get(IMBUE_UNTIL);
        return until instanceof Long && (Long) until > Utils.currentTimeMillis();
    }

    // ------------------------------------------------------------------ astral rune on an item (Native950MagicUtility)

    /** Plank Make (Plank Make table): log, plank, coins (70% of the sawmill fee). */
    public static final int[][] PLANKS = {
        {1511, 960, 70}, {1521, 8778, 175}, {1519, 54860, 175}, {6333, 8780, 350}, {1517, 54862, 350}, {40285, 54864, 350},
        {6332, 8782, 1050}, {1515, 54866, 1400}, {1513, 54868, 2450}, {29556, 54870, 3500}, {58250, 63190, 4200}
    };
    static int[] plank(int log) { for (int[] r : PLANKS) if (r[0] == log) return r; return null; }
    static final int YAK_HIDE = 10818;

    /** Chooser rows for an astral rune used on {@code target}: Plank Make on a log, Make Leather on a hide. */
    static void astral(List<Native950ProductionMenu.Choice> choices, final Player p, int target) {
        if (Native950MagicBooks.active(p) != Native950MagicBooks.LUNAR) return;
        final int[] row = plank(target);
        if (row != null) {
            final Native950Magic.Spell spell = Native950Magic.spell(PLANK_MAKE);
            if (spell == null || p.getSkills().getLevel(Skills.MAGIC) < spell.level) return;
            if (Native950HousingPortals.questRefusal(p, "Dream Mentor") != null) return;
            Native950Production.Recipe recipe = Native950MagicUtility.recipe(p, spell,
                    new Item[] {new Item(row[0], 1), new Item(COINS, row[2])}, new Item[] {new Item(row[1], 1)}, xp(spell), Skills.MAGIC, spell.level);
            if (recipe != null) choices.add(Native950MagicUtility.choice(p, spell, recipe,
                    "Plank Make: " + Native950CacheItems.definition(row[1]).getName() + " (" + row[2] + " coins, 90 XP)", -1));
            return;
        }
        for (Native950Production.Recipe tan : Native950CraftingFourthPass.tanning(32553)) {
            Item[] in = tan.consumed();
            if (in.length != 1 || in[0].getId() != target || target == YAK_HIDE || tan.produced().length != 1) continue;
            final Native950Magic.Spell spell = Native950Magic.spell(MAKE_LEATHER);
            if (spell == null || p.getSkills().getLevel(Skills.MAGIC) < spell.level) return;
            final int hide = target, leather = tan.produced()[0].getId();
            choices.add(new Native950ProductionMenu.Choice("Make Leather: " + Native950CacheItems.definition(leather).getName()
                    + " (87 XP per cast)", (Runnable) () -> makeLeather(p, spell, hide, leather)));
            return;
        }
    }

    /** Make Leather: "tans all hides of the same type in the backpack when cast". */
    static boolean makeLeather(Player p, Native950Magic.Spell spell, int hide, int leather) {
        int n = p.getInventory().getAmountOf(hide);
        if (n <= 0) return false;
        if (!pay(p, spell, new Item[] {new Item(hide, n)}, new Item[] {new Item(leather, n)})) return false;
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, xp(spell));
        Native950MagicBooks.spellCast(p, spell);
        return true;
    }
}
