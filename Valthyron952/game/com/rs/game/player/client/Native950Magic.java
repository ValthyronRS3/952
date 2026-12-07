package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * The standard spellbook of the 950 cache: the spell table, the rune bill of every cast and the
 * elemental damage contract the combat loop uses.
 *
 * <p>Every row comes from the cache through {@code tools/MagicFourthPassProbe.java}
 * ({@code resources/native950/magic-spells-950.tsv}); enum 6740 maps a spellbook slot to the
 * struct the wiki's {@code Infobox Spell |id=} names, and the struct carries the level (2807),
 * element (2873), rune counts (2898-2912), base damage x10 (2877), damage scale cap (2879),
 * teleport arrival tile (2941), cast experience x10 (2891) and the cast sequences. Only the
 * skilling spells' experience is absent from the cache; those six numbers are the wiki's and are
 * listed in {@link #SKILLING_EXPERIENCE} with their page.</p>
 *
 * <p>Damage (Elemental spells, Ability damage): a spell hits for 9.6 life points per level of
 * {@code min(weapon tier, max(spell level, min(Magic level, spell scale cap)))}, one and a half
 * times that for a two-handed weapon. The cache stores 2877 = 96 x the spell's own level, so the
 * table and the formula agree row for row, and {@link #verifyCacheBindings()} checks it.</p>
 *
 * <p>Runes (Elemental staves, Combination runes): a staff supplies its element without limit
 * (item params 972 air, 973 water, 974 earth, 975 fire - the mud, lava, steam and elemental
 * staves carry more than one), and a combination rune counts as one rune of each of its two
 * elements. The remaining elemental cost is paid from pure runes first and combination runes
 * second, which is what the client does.</p>
 */
public final class Native950Magic {
    /** Cache element codes (struct param 2873) and the rune-supply item params 972-975. */
    public static final int AIR = 1, WATER = 2, EARTH = 3, FIRE = 4;
    /** Spell types, struct param 2880. */
    public static final int TYPE_COMBAT = 0, TYPE_TELEPORT = 1, TYPE_SKILLING = 2, TYPE_HOME = 4;
    /** Life points a spell adds per level of its damage scale (Ability damage). */
    public static final double DAMAGE_PER_LEVEL = 9.6D;
    /** Two-handed weapons deal one and a half times the main-hand figure (Equipment tier). */
    public static final double TWO_HANDED = 1.5D;

    /** Rune item ids in the TSV's column order: air, water, earth, fire, then the catalytic runes. */
    public static final int[] RUNE_IDS = {556, 555, 557, 554, 558, 559, 562, 560, 565, 566, 9075, 561, 564, 563, 21773};
    /** Index of the four elemental runes inside {@link #RUNE_IDS}; element code - 1 is the index. */
    private static final int ELEMENTS = 4;
    /** Combination runes: item id, first element, second element (Combination runes). */
    static final int[][] COMBINATION = {
        {4695, AIR, WATER}, {4696, AIR, EARTH}, {4697, AIR, FIRE},
        {4698, WATER, EARTH}, {4694, WATER, FIRE}, {4699, EARTH, FIRE}
    };
    /** Item param that makes a wielded weapon supply an element, indexed by element code - 1. */
    private static final int[] SUPPLY_PARAM = {972, 973, 974, 975};

    /**
     * Base experience of the skilling spells the cache does not store, from the RuneScape Wiki
     * spell pages (Lvl-1 to Lvl-6 Enchant, Low/High Level Alchemy, Superheat Item, Bones to
     * Bananas, Bones to Peaches). Charge Orb and Enchant Crossbow Bolt experience is in the cache,
     * on the produced item (param 2697), and is read from there instead.
     */
    public static final Map<Integer, Double> SKILLING_EXPERIENCE;
    /** Ticks between casts, from the wiki cast-speed notes; see {@link #castTicks(Spell)}. */
    private static final Map<Integer, Integer> CAST_TICKS;
    static {
        Map<Integer, Double> xp = new LinkedHashMap<Integer, Double>();
        xp.put(14742, 17.5D);   // Lvl-1 Enchant
        xp.put(14754, 37.0D);   // Lvl-2 Enchant
        xp.put(14765, 59.0D);   // Lvl-3 Enchant
        xp.put(14772, 67.0D);   // Lvl-4 Enchant
        xp.put(14785, 78.0D);   // Lvl-5 Enchant
        xp.put(14797, 97.0D);   // Lvl-6 Enchant
        xp.put(14751, 31.0D);   // Low Level Alchemy
        xp.put(14770, 65.0D);   // High Level Alchemy
        xp.put(14762, 53.0D);   // Superheat Item
        xp.put(14747, 25.0D);   // Bones to Bananas
        xp.put(14776, 35.5D);   // Bones to Peaches
        SKILLING_EXPERIENCE = Collections.unmodifiableMap(xp);
        Map<Integer, Integer> ticks = new LinkedHashMap<Integer, Integer>();
        ticks.put(14770, 5);    // High Level Alchemy: "takes {{ticks|5}} to cast"
        ticks.put(14751, 3);    // Low Level Alchemy (Free-to-play Magic training)
        ticks.put(14762, 3);    // Superheat Item: "can be cast every 3 ticks"
        ticks.put(14742, 2); ticks.put(14754, 2); ticks.put(14765, 2);
        ticks.put(14772, 2); ticks.put(14785, 2); ticks.put(14797, 2);
        ticks.put(14740, 2);    // Enchant Crossbow Bolt
        ticks.put(14747, 2); ticks.put(14776, 2);
        ticks.put(14771, 2); ticks.put(14775, 2); ticks.put(14780, 2); ticks.put(14783, 2);
        CAST_TICKS = Collections.unmodifiableMap(ticks);
    }

    /** One standard-spellbook spell, exactly as the cache stores it. */
    public static final class Spell {
        public final int struct, book, category, type, level, members, element, autocast, cooldown;
        public final int damage10, scaleCap, xp10, animation, altAnimation, graphic;
        public final boolean onItem, backpackItem, noTarget;
        public final int plane, x, y;
        /**
         * Struct param 2872. Among the combat spells that deal damage it is set on exactly the
         * twenty elemental Strike-to-Surge rows and on none of Slayer Dart, Divine Storm, Storm of
         * Armadyl or Crumble Undead, which is what makes it the ladder discriminator in
         * {@link #elemental()}. The cache also sets it on the nine damage-less curses and binds and
         * on three skilling rows, so it is only a discriminator together with the other tests.
         */
        public final boolean basic;
        /** Struct param 2883: a bind spell, holding a creature for {@link #freezeTicks} ticks (2884). */
        public final boolean bind;
        public final int freezeTicks;
        /** Struct param 2886: a curse spell, whose debuff lasts {@link #curseSeconds} (param 8115). */
        public final boolean curse;
        public final int curseSeconds;
        public final String name;
        private final int[] runes;
        Spell(int struct, String name, int book, int category, int type, int level, int members, int element,
                int autocast, int cooldown, int damage10, int scaleCap, int xp10, int[] runes, int animation,
                int altAnimation, int graphic, boolean onItem, boolean backpackItem, boolean noTarget,
                int plane, int x, int y, boolean basic, boolean bind, int freezeTicks,
                boolean curse, int curseSeconds) {
            this.struct = struct; this.name = name; this.book = book; this.category = category; this.type = type;
            this.level = level; this.members = members; this.element = element; this.autocast = autocast;
            this.cooldown = cooldown; this.damage10 = damage10; this.scaleCap = scaleCap; this.xp10 = xp10;
            this.runes = runes.clone(); this.animation = animation; this.altAnimation = altAnimation;
            this.graphic = graphic; this.onItem = onItem; this.backpackItem = backpackItem;
            this.noTarget = noTarget; this.plane = plane; this.x = x; this.y = y; this.basic = basic;
            this.bind = bind; this.freezeTicks = freezeTicks; this.curse = curse; this.curseSeconds = curseSeconds;
        }
        /** A curse or bind: cast at one creature, pays its own experience and deals no damage. */
        public boolean targeted() { return type == TYPE_COMBAT && (bind || curse) && damage10 <= 0; }
        /** Rune counts in {@link #RUNE_IDS} order. */
        public int[] runes() { return runes.clone(); }
        public int rune(int itemId) {
            for (int i = 0; i < RUNE_IDS.length; i++) if (RUNE_IDS[i] == itemId) return runes[i];
            return 0;
        }
        /** Cast experience the cache stores (teleports, curses, binds, Telekinetic Grab). */
        public double castExperience() {
            Double wiki = SKILLING_EXPERIENCE.get(struct);
            return wiki != null ? wiki.doubleValue() : xp10 / 10.0D;
        }
        /**
         * One of the twenty elemental auto-attack spells. The cache's own flag (param 2872) is the
         * discriminator: Slayer Dart, Divine Storm, Storm of Armadyl and Crumble Undead are combat
         * spells with an element and 9.6-per-level damage too, but they carry special weapon, quest
         * or undead requirements this pass does not model and the cache omits the flag on them.
         */
        public boolean elemental() {
            // SKILLS11 magic: the Ancient Magicks combat rows (book 1) omit 2872 but are basic-attack spells too
            // (Ancient Magicks: "100% chance of triggering when using the Magic basic attack").
            return (basic || book == 1) && type == TYPE_COMBAT && autocast == 1 && element >= AIR && element <= FIRE && damage10 > 0;
        }
        public boolean teleport() { return type == TYPE_TELEPORT && x >= 0 && y >= 0 && plane >= 0; }
        @Override public String toString() { return name + "(" + struct + ", level " + level + ")"; }
    }

    private static final Properties PINS = new Properties();
    private static final List<Spell> SPELLS;
    private static final Map<Integer, Spell> BY_STRUCT;
    private static final String AUTOCAST_KEY = "native950.magic.autocast";
    private static Object store;
    private static final Map<String, Boolean> checked = new HashMap<String, Boolean>();
    private static boolean allVerified;

    static {
        try (InputStream pins = Native950Magic.class.getResourceAsStream("/native950/magic-fourthpass-950.properties")) {
            if (pins == null) throw new IllegalStateException("Missing 950 Magic pins");
            PINS.load(pins);
        } catch (IOException broken) { throw new ExceptionInInitializerError(broken); }
        List<Spell> spells = new ArrayList<Spell>();
        Map<Integer, Spell> byStruct = new LinkedHashMap<Integer, Spell>();
        for (String[] row : table("/native950/magic-spells-950.tsv", 13 + RUNE_IDS.length + 14)) {
            int[] runes = new int[RUNE_IDS.length];
            for (int i = 0; i < runes.length; i++) runes[i] = Integer.parseInt(row[13 + i]);
            int next = 13 + runes.length;
            Spell spell = new Spell(Integer.parseInt(row[0]), row[1], Integer.parseInt(row[2]),
                    Integer.parseInt(row[3]), Integer.parseInt(row[4]), Integer.parseInt(row[5]),
                    Integer.parseInt(row[6]), Integer.parseInt(row[7]), Integer.parseInt(row[8]),
                    Integer.parseInt(row[9]), Integer.parseInt(row[10]), Integer.parseInt(row[11]),
                    Integer.parseInt(row[12]), runes, Integer.parseInt(row[next]), Integer.parseInt(row[next + 1]),
                    Integer.parseInt(row[next + 2]), "1".equals(row[next + 3]), "1".equals(row[next + 4]),
                    "1".equals(row[next + 5]), Integer.parseInt(row[next + 6]), Integer.parseInt(row[next + 7]),
                    Integer.parseInt(row[next + 8]), "1".equals(row[next + 9]), "1".equals(row[next + 10]),
                    Integer.parseInt(row[next + 11]), "1".equals(row[next + 12]), Integer.parseInt(row[next + 13]));
            spells.add(spell);
            byStruct.put(spell.struct, spell);
        }
        SPELLS = Collections.unmodifiableList(spells);
        BY_STRUCT = Collections.unmodifiableMap(byStruct);
    }

    private Native950Magic() { }

    static List<String[]> table(String resource, int columns) {
        List<String[]> rows = new ArrayList<String[]>();
        try (InputStream in = Native950Magic.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing 950 Magic table " + resource);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.ISO_8859_1));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t", -1);
                if (parts.length != columns) throw new IllegalStateException("Malformed 950 Magic row: " + line);
                if (!parts[0].isEmpty() && parts[0].charAt(0) >= '0' && parts[0].charAt(0) <= '9') rows.add(parts);
            }
        } catch (IOException broken) { throw new IllegalStateException("Unreadable 950 Magic table " + resource, broken); }
        if (rows.isEmpty()) throw new IllegalStateException("Empty 950 Magic table " + resource);
        return rows;
    }

    public static List<Spell> spells() { return SPELLS; }
    public static Spell spell(int struct) {
        Spell spell = BY_STRUCT.get(struct);
        return spell != null ? spell : Native950MagicBooks.spell(struct); // SKILLS11 magic: Ancient and Lunar rows
    }

    /**
     * SKILLS11 magic: a spell the Magic basic attack can cast - the elemental ladder, the Ancient combat rows and the
     * standard specials (Slayer Dart, Storm of Armadyl, Crumble Undead) whose own requirement {@link Native950MagicSpecials}
     * checks. The automatic "strongest spell" fallback never picks a special.
     */
    public static boolean autocastable(Spell spell) { return spell != null && (spell.elemental() || Native950MagicSpecials.special(spell)); }

    /** The twenty elemental auto-attack spells, in level order. */
    public static List<Spell> elementalSpells() {
        List<Spell> result = new ArrayList<Spell>();
        for (Spell spell : SPELLS) if (spell.elemental()) result.add(spell);
        Collections.sort(result, (a, b) -> a.level != b.level ? Integer.compare(a.level, b.level)
                : Integer.compare(a.struct, b.struct));
        return result;
    }

    /** Teleport spells with a decoded arrival tile, in level order. */
    public static List<Spell> teleports() {
        List<Spell> result = new ArrayList<Spell>();
        for (Spell spell : SPELLS) if (spell.teleport()) result.add(spell);
        Collections.sort(result, (a, b) -> a.level != b.level ? Integer.compare(a.level, b.level)
                : Integer.compare(a.struct, b.struct));
        return result;
    }

    // ---------------------------------------------------------------- runes and staves

    /** Bit set of the elements a wielded item supplies without runes (bit 0 air ... bit 3 fire). */
    public static int elementSupply(int itemId) {
        if (itemId < 0) return 0;
        ItemDefinitions definition;
        try { definition = Native950CacheItems.definition(itemId); }
        catch (RuntimeException unreadable) { return 0; }
        if (definition == null || !definition.loaded) return 0;
        int bits = 0;
        for (int element = AIR; element <= FIRE; element++)
            if (definition.getCSOpcode(SUPPLY_PARAM[element - 1]) == 1) bits |= 1 << (element - 1);
        return bits;
    }

    /** Worn rune sources. Tome of frost37049318 is an offhand, nondegrading water source;
     * cache item18346 independently declares equipment slot5 and supply parameter973=1. */
    public static int wornElementSupply(Player player) {
        if(player==null)return 0;
        int weapon=player.getEquipment().getWeaponId();
        int supply=weapon==18346?0:elementSupply(weapon);
        Item offhand=player.getEquipment().getItems().get(Equipment.SLOT_SHIELD);
        if(offhand!=null&&offhand.getId()==18346&&offhand.getAmount()==1&&offhand.getCharges()==0
                &&Native950ItemState.supported(offhand)&&Native950ItemState.capture(offhand).isEmpty()
                &&pin("item.18346"))supply|=1<<(WATER-1);
        return supply;
    }

    /** True when the weapon the player wields supplies that element. */
    public static boolean supplies(int supply, int element) {
        return element >= AIR && element <= FIRE && (supply & (1 << (element - 1))) != 0;
    }

    private static long held(Player player, int itemId) {
        long amount = Native950RunePouches.stored(player,itemId);
        for (Item item : player.getInventory().items.getItems())
            if (item != null && item.getId() == itemId && item.getCharges() == 0
                    && item.getAttributes() == null && item.getInventionData() == null)
                amount += item.getAmount();
        return amount;
    }

    /**
     * The runes one cast actually removes from the backpack, or null when the backpack cannot pay.
     *
     * <p>The elemental part of the bill drops the elements the wielded weapon supplies, then takes
     * pure runes before combination runes; a combination rune pays one of each of its two elements
     * in a single item, so a mist rune alone casts Water Strike.</p>
     */
    public static Item[] cost(Player player, Spell spell) {
        return cost(player,spell,1);
    }

    /** One atomic bill for repeated casts; supplies and combination runes are resolved once. */
    public static Item[] cost(Player player, Spell spell, int multiplier) {
        if (player == null || spell == null || multiplier<1) return null;
        // Wiki Divine Convergence / Divergence: Runes None; Transmuter must be in the backpack.
        if (Native950LeagueRelics.transmutationSpells(player)
                && Native950LeagueRelics.backpackTransmuter(player)
                && (spell.struct == Native950MagicUtility.LOW_ALCHEMY
                        || spell.struct == Native950MagicUtility.HIGH_ALCHEMY))
            return new Item[0];
        int supply = wornElementSupply(player);
        int[] need = new int[ELEMENTS];
        Map<Integer, Integer> bill = new LinkedHashMap<Integer, Integer>();
        for (int i = 0; i < RUNE_IDS.length; i++) {
            long scaled=(long)spell.runes()[i]*multiplier;
            if(scaled>Integer.MAX_VALUE)return null;
            int count = (int)scaled;
            if (count <= 0) continue;
            if (i < ELEMENTS) {
                if (!supplies(supply, i + 1)) need[i] = count;
            } else {
                // Wiki Transmutation: Deities' Transmuter is infinite nature runes in backpack or pocket.
                if (RUNE_IDS[i] == Native950MagicUtility.NATURE_RUNE
                        && Native950LeagueRelics.transmutation(player)
                        && Native950LeagueRelics.carriesTransmuter(player))
                    continue;
                if (allocate(player, RUNE_IDS[i], count, bill) > 0) return null;
            }
        }
        // Pure runes first.
        for (int element = 0; element < ELEMENTS; element++) {
            if (need[element] <= 0) continue;
            need[element] = allocate(player, RUNE_IDS[element], need[element], bill);
        }
        // Combination runes second, preferring the ones that pay two outstanding elements at once.
        for (int pass = 0; pass < 2; pass++)
            for (int[] combination : COMBINATION) {
                int a = combination[1] - 1, b = combination[2] - 1;
                boolean both = need[a] > 0 && need[b] > 0;
                if (pass == 0 ? !both : (need[a] <= 0 && need[b] <= 0)) continue;
                int want = Math.max(need[a], need[b]);
                int use = (int) Math.min(want, held(player, combination[0]) - count(bill, combination[0]));
                if (use <= 0) continue;
                bill.put(combination[0], count(bill, combination[0]) + use);
                need[a] = Math.max(0, need[a] - use);
                need[b] = Math.max(0, need[b] - use);
            }
        for (int element = 0; element < ELEMENTS; element++) if (need[element] > 0) return null;
        // SKILLS11 magic: time runes (struct param 9235) - Crumble Undead, the Anachronia teleports, Western Kharazi Jungle,
        // Mountain Camp, Paradox (each spell's wiki rune list).
        long scaledTime=(long)Native950MagicBooks.timeRunes(spell)*multiplier;
        if(scaledTime>Integer.MAX_VALUE)return null;
        int time = (int)scaledTime;
        if (time > 0 && allocate(player, Native950MagicBooks.TIME_RUNE, time, bill) > 0) return null;
        List<Item> items = new ArrayList<Item>();
        for (Map.Entry<Integer, Integer> entry : bill.entrySet())
            if (entry.getValue() > 0) items.add(new Item(entry.getKey(), entry.getValue()));
        return items.toArray(new Item[items.size()]);
    }
    /** Resolve only live-floor aliases and retain actual item IDs for the atomic native payment. */
    private static int allocate(Player player, int rune, int wanted, Map<Integer, Integer> bill) {
        for (int id : Native950DgBinds.costIds(player, rune)) {
            int used = count(bill, id);
            int take = (int) Math.min(wanted, Math.max(0L, held(player, id) - used));
            if (take > 0) { bill.put(id, used + take); wanted -= take; }
            if (wanted == 0) break;
        }
        return wanted;
    }
    private static int count(Map<Integer, Integer> bill, int itemId) {
        Integer value = bill.get(itemId);
        return value == null ? 0 : value.intValue();
    }

    /** A player-facing reason the cast cannot happen, or null. Never consumes anything. */
    public static String costRefusal(Player player, Spell spell) {
        if (spell == null) return "That spell is not available.";
        if (player.getSkills().getLevel(Skills.MAGIC) < spell.level)
            return "You need a Magic level of " + spell.level + " to cast " + spell.name + ".";
        String special = Native950MagicSpecials.refusal(player, spell); // SKILLS11 magic: Slayer Dart / Storm of Armadyl gates
        if (special != null) return special;
        if (cost(player, spell) == null) return "You do not have the runes to cast " + spell.name + ": " + billOf(spell) + ".";
        return null;
    }

    /** "1 air rune, 1 water rune" for a message. */
    public static String billOf(Spell spell) {
        StringBuilder out = new StringBuilder();
        int[] runes = spell.runes();
        for (int i = 0; i < RUNE_IDS.length; i++) {
            if (runes[i] <= 0) continue;
            if (out.length() > 0) out.append(", ");
            out.append(runes[i]).append(" x ").append(Native950CacheItems.definition(RUNE_IDS[i]).getName());
        }
        int time = Native950MagicBooks.timeRunes(spell); // SKILLS11 magic
        if (time > 0) out.append(out.length() > 0 ? ", " : "").append(time).append(" x Time rune");
        return out.length() == 0 ? "no runes" : out.toString();
    }

    // ---------------------------------------------------------------- damage

    /**
     * The spell tier one cast is calculated at: {@code min(t, s)} of the Ability damage formula,
     * where {@code s} is the Magic level capped by the spell's own scale limit (param 2879) and
     * {@code t} the tier of the wielded weapon. "Like ranged ammunition, spell damage caps at the
     * level of your weapon" (Elemental spells).
     */
    public static int damageScale(Spell spell, int magicLevel, int weaponTier) {
        return Math.max(1, Math.min(Math.min(Math.max(1, magicLevel), spell.scaleCap), Math.max(1, weaponTier)));
    }

    /** Life points the spell itself contributes: 9.6 per tier, 14.4 two handed (Ability damage). */
    public static double spellDamage(Spell spell, int magicLevel, int weaponTier, boolean twoHanded) {
        double damage = DAMAGE_PER_LEVEL * damageScale(spell, magicLevel, weaponTier);
        return twoHanded ? damage * TWO_HANDED : damage;
    }

    /**
     * Loadout damage of one magic auto-attack, in life points: the spell's own contribution plus
     * the Magic skill bonus, on the same {@link Native950MeleeFormulas} contract the melee loop
     * uses. The server models no Magic damage bonus from worn equipment, so the {@code b} term of
     * the Ability damage formula is zero; that is stated in reports/magic.md.
     */
    public static double loadoutDamage(Spell spell, int magicLevel, Native950CombatStyles.Profile weapon) {
        int hand = weapon.twoHanded ? Native950MeleeFormulas.TWO_HAND : Native950MeleeFormulas.MAIN_HAND;
        return spellDamage(spell, magicLevel, weapon.tier, weapon.twoHanded)
                + Native950MeleeFormulas.skillBonus(magicLevel, hand, weapon.speed);
    }

    /** Hit chance of one magic auto-attack against a resolved creature (Hit chance, Affinity). */
    public static double hitChance(int accuracy, Native950NpcCombatProfile target) {
        return hitChance(accuracy, target, target.defenceLevel);
    }

    /** As above with the creature's Defence level after prayer drains (sap/leech/torment curses). */
    public static double hitChance(int accuracy, Native950NpcCombatProfile target, int defenceLevel) {
        return Math.min(1,rawHitChance(accuracy,target,defenceLevel));
    }
    static double rawHitChance(int accuracy,Native950NpcCombatProfile target,int defenceLevel){
        return rawHitChance(accuracy,target,defenceLevel,-1);
    }
    static double rawHitChance(int accuracy,Native950NpcCombatProfile target,int defenceLevel,int element){
        int affinity = Native950MeleeFormulas.affinity(target.weaknessType, target.combatClass,
                Native950MeleeFormulas.CLASS_MAGIC, element, target.affinities());
        return Native950MeleeFormulas.rawHitChance(affinity, accuracy,
                Native950MeleeFormulas.armourRating(target.cacheArmour, defenceLevel));
    }

    // r6 combatmath: the magic swing is the Magic basic attack (90%-110% of Magic ability damage,
    // Native950BasicAttack / Native950AbilityLoadout); the Legacy-window roll that lived here is gone.

    // ---------------------------------------------------------------- autocast selection

    /** The struct id of the elemental spell the player has selected, or -1 for "strongest available". */
    public static int autocast(Player player) {
        if (player == null) return -1;
        Object value = player.getTemporaryAttributtes().get(AUTOCAST_KEY);
        return value instanceof Integer ? ((Integer) value).intValue() : -1;
    }

    /** Selects an elemental spell by struct id; -1 restores the automatic strongest-air choice. */
    public static boolean setAutocast(Player player, int struct) {
        if (player == null) return false;
        if (struct < 0) { player.getTemporaryAttributtes().remove(AUTOCAST_KEY); return true; }
        Spell spell = spell(struct);
        if (spell == null || !autocastable(spell)) return false;
        player.getTemporaryAttributtes().put(AUTOCAST_KEY, Integer.valueOf(struct));
        return true;
    }

    /**
     * The spell the next auto-attack casts: the player's selection when they still have the level
     * for it, otherwise the strongest spell of the selected element (air by default) their Magic
     * level unlocks - the automatic progression the second pass shipped, widened to four elements.
     */
    public static Spell selected(Player player) {
        int level = player.getSkills().getLevel(Skills.MAGIC);
        Spell chosen = spell(autocast(player));
        // SKILLS11 magic: the spell must belong to the book in use; on the Ancient book the fallback is the strongest
        // Ancient spell of the same element, on the Lunar book (no autocast combat spells) there is none.
        int book = Native950MagicBooks.active(player);
        if (chosen != null && !Native950MagicBooks.canCast(player, chosen)) chosen = null;
        if (book == Native950MagicBooks.LUNAR) return null;
        if (book == Native950MagicBooks.ANCIENT) {
            if (chosen != null && chosen.elemental() && level >= chosen.level
                    && Native950AncientMagicks.unlockRefusal(player, chosen) == null) return chosen;
            int want = chosen == null ? AIR : chosen.element;
            Spell strongest = null;
            for (Spell spell : Native950MagicBooks.ancientCombat()) {
                if (spell.element != want || level < spell.level || Native950AncientMagicks.unlockRefusal(player, spell) != null
                        || !Native950AncientMagicks.zarosian(spell)) continue;
                if (strongest == null || spell.level > strongest.level) strongest = spell;
            }
            return strongest;
        }
        if (chosen != null && chosen.elemental() && level >= chosen.level) return chosen;
        // SKILLS11 magic: Slayer Dart, Storm of Armadyl and Crumble Undead autocast while their own requirement holds.
        if (chosen != null && Native950MagicSpecials.special(chosen) && level >= chosen.level
                && Native950MagicSpecials.refusal(player, chosen) == null) return chosen;
        int element = chosen == null ? AIR : chosen.element;
        Spell best = null;
        for (Spell spell : elementalSpells()) {
            if (spell.element != element || level < spell.level) continue;
            if (best == null || spell.level > best.level) best = spell;
        }
        if (best == null) for (Spell spell : elementalSpells())
            if (spell.element == AIR && spell.level <= 1) best = spell;
        return best;
    }

    /** Gameplay struct32485 is specifically an equip-time selection preference, not a change
     * to the damage spell's level fallback. Called after a successful equipment transaction. */
    public static void equipmentChanged(Player player){
        if(player==null||!player.isNative950()||Native950GameSettings.get(player,32485)!=1)return;
        int weapon=player.getEquipment().getWeaponId();
        if(weapon<0||Native950CombatStyles.classify(Native950CacheItems.definition(weapon))!=Native950CombatStyles.MAGIC)return;
        Spell spell=selected(player);
        if(spell!=null&&autocastable(spell)&&setAutocast(player,spell.struct))
            player.sendMessage("Your Magic basic attacks will use "+spell.name+".");
    }

    // ---------------------------------------------------------------- casting helpers

    /** Ticks the ActionManager waits between repeats of a skilling cast (wiki cast speeds). */
    public static int castTicks(Spell spell) {
        Integer ticks = spell == null ? null : CAST_TICKS.get(spell.struct);
        return ticks == null ? 3 : ticks.intValue();
    }

    /**
     * The cast sequence: the staff variant the cache stores in param 2919 when the wielded weapon
     * actually supplies one of the elements this spell burns (High Level Alchemy's 24891 is the
     * fire-staff animation), otherwise the ordinary 2914 one.
     */
    public static int animation(Player player, Spell spell) {
        if (spell == null) return -1;
        if (spell.altAnimation < 0 || spell.altAnimation == spell.animation) return spell.animation;
        int supply = elementSupply(player.getEquipment().getWeaponId());
        int[] runes = spell.runes();
        for (int element = AIR; element <= FIRE; element++)
            if (runes[element - 1] > 0 && supplies(supply, element)) return spell.altAnimation;
        return spell.animation;
    }

    // ---------------------------------------------------------------- verification

    /** SHA-256 check of one pinned definition. item 19/8, object 16/8, sequence 20/7, enum 17/8, struct 22/5. */
    public static synchronized boolean pin(String key) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (store != Cache.STORE) { store = Cache.STORE; checked.clear(); allVerified = false; }
        Boolean known = checked.get(key);
        if (known != null) return known.booleanValue();
        String expected = PINS.getProperty(key), actual = "missing";
        int separator = key.indexOf('.');
        if (expected == null || separator < 0) { checked.put(key, Boolean.FALSE); return false; }
        String kind = key.substring(0, separator);
        int id;
        try { id = Integer.parseInt(key.substring(separator + 1)); }
        catch (NumberFormatException invalid) { checked.put(key, Boolean.FALSE); return false; }
        int index = "item".equals(kind) ? 19 : "object".equals(kind) ? 16 : "sequence".equals(kind) ? 20
                : "enum".equals(kind) ? 17 : "struct".equals(kind) ? 22 : -1;
        int shift = index == 22 ? 5 : index == 20 ? 7 : 8;
        if (index > 0) {
            try {
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (raw != null) actual = hash(raw);
            } catch (RuntimeException unreadable) { actual = "unreadable"; }
        }
        boolean valid = expected.equals(actual);
        checked.put(key, valid);
        return valid;
    }

    /** True when the definition is pinned and the pin still matches; used by the item tables. */
    public static boolean pinnedItem(int itemId) { return pin("item." + itemId); }

    /**
     * Every pin, plus a re-read of the spell table against the live structs: level, element, rune
     * counts, damage, scale cap, experience and teleport tile must still be what the TSV says, and
     * the damage of every elemental spell must still be 9.6 x its own level.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("950 Magic tables require the paired read-only cache");
        if (store == Cache.STORE && allVerified) return;
        for (String key : PINS.stringPropertyNames())
            if (!pin(key)) throw new IllegalStateException("Changed 950 Magic definition " + key);
        ItemDefinitions tome=Native950CacheItems.definition(18346);
        if(tome==null||tome.equipSlot!=Equipment.SLOT_SHIELD||tome.isNoted()||elementSupply(18346)!=(1<<(WATER-1)))
            throw new IllegalStateException("Changed paired Tome of frost rune source");
        if (SPELLS.isEmpty()) throw new IllegalStateException("Empty 950 Magic spell table");
        for (Spell spell : SPELLS) {
            RS3GeneralRequirementMap struct = RS3GeneralRequirementMap.getMap(spell.struct);
            if (struct == null || struct.getValues() == null)
                throw new IllegalStateException("Missing 950 spell struct " + spell.struct);
            if (!spell.name.equals(String.valueOf(struct.getValues().get(2794L))))
                throw new IllegalStateException("Renamed 950 spell " + spell.struct);
            check(spell, struct, 2807, spell.level);
            check(spell, struct, 2871, spell.book);
            check(spell, struct, 2880, spell.type);
            check(spell, struct, 2877, spell.damage10);
            check(spell, struct, 2879, spell.scaleCap);
            check(spell, struct, 2891, spell.xp10);
            check(spell, struct, 2872, spell.basic ? 1 : 0);
            check(spell, struct, 2883, spell.bind ? 1 : 0);
            check(spell, struct, 2884, spell.freezeTicks);
            check(spell, struct, 2886, spell.curse ? 1 : 0);
            check(spell, struct, 8115, spell.curseSeconds);
            int[] parameters = {2898, 2900, 2899, 2901, 2902, 2903, 2904, 2905, 2906, 2907, 2908, 2909, 2910, 2911, 2912};
            int[] runes = spell.runes();
            for (int i = 0; i < parameters.length; i++) check(spell, struct, parameters[i], runes[i]);
            if (spell.elemental() && spell.damage10 != (int) Math.round(DAMAGE_PER_LEVEL * 10 * spell.level))
                throw new IllegalStateException("950 spell damage is no longer 9.6 per level: " + spell.struct);
            if (spell.teleport()) {
                int packed = value(struct, 2941);
                if ((packed >>> 28) != spell.plane || ((packed >> 14) & 16383) != spell.x || (packed & 16383) != spell.y)
                    throw new IllegalStateException("Moved 950 teleport arrival " + spell.struct);
            }
        }
        Native950MagicBooks.verify(); // SKILLS11 magic: the Ancient and Lunar rows
        // The second pass's air ladder must still name the same five cache rows.
        for (Native950AutoSpells.Spell row : Native950AutoSpells.Spell.values()) {
            Spell spell = spell(row.struct);
            if (spell == null || !spell.name.equals(row.name) || spell.level != row.level
                    || spell.scaleCap != row.damageCap || spell.rune(556) != row.airRunes)
                throw new IllegalStateException("Air spell ladder no longer matches the cache: " + row.name);
        }
        allVerified = true;
    }
    private static void check(Spell spell, RS3GeneralRequirementMap struct, int parameter, int expected) {
        if (value(struct, parameter) != expected)
            throw new IllegalStateException("Changed 950 spell parameter " + parameter + " on " + spell.struct);
    }
    private static int value(RS3GeneralRequirementMap struct, int parameter) {
        Object raw = struct.getValues().get((long) parameter);
        return raw instanceof Integer ? ((Integer) raw).intValue() : 0;
    }

    static String hash(byte[] data) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte value : MessageDigest.getInstance("SHA-256").digest(data))
                out.append(String.format("%02x", value & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    /** Diagnostic line for the dev command and the acceptance program. */
    public static String describe(Player player) {
        Spell spell = selected(player);
        return "Autocast: " + (spell == null ? "none" : spell.name + " (level " + spell.level + ", "
                + billOf(spell) + ")") + "; selection=" + autocast(player)
                + "; worn supplies=" + Arrays.toString(supplyNames(wornElementSupply(player)));
    }
    static String[] supplyNames(int supply) {
        List<String> names = new ArrayList<String>();
        String[] labels = {"air", "water", "earth", "fire"};
        for (int element = AIR; element <= FIRE; element++) if (supplies(supply, element)) names.add(labels[element - 1]);
        return names.toArray(new String[names.size()]);
    }
}
