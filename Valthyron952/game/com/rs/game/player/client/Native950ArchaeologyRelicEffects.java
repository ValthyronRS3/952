package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * BIG8 PASS 2 Archaeology: the relic powers whose effects live in other skills (RS3 wiki relic pages, fetched
 * 28 Sep 2026). Each method is the one seam its host calls from a marked {@code // BIG8P2 archaeology:} line; every
 * method is a no-op unless the power is harnessed in the ACTIVE loadout ({@link Native950ArchaeologyRelics#active}).
 *
 * <ul>
 * <li>Font of Life: +500 life points (50 engine units) of maximum health.</li>
 * <li>Berserker's Fury: +0.5% damage per band below full life, bands at 100/91/81/.../11/1% (wiki calculator
 *     module "Berserker's Fury calculator": 0.5% at 91-100% ... 5.0% at 1-11%, the "up to +5.5%" below 1%).</li>
 * <li>Death Ward: 5% less damage when the hit would leave you below 50% life, 10% below 25% (all damage, including
 *     hard typeless; "the effect occurs even if ... current life points are above 50% provided the base damage brings
 *     the player's life points under 50%").</li>
 * <li>Fury of the Small: basic abilities (and basic attacks) +1% adrenaline.</li>
 * <li>Persistent Rage: out of combat adrenaline rises 5% every 1.2 s instead of draining.</li>
 * <li>Heightened Senses: maximum adrenaline 110%.</li>
 * <li>Conservation of Energy: 10% adrenaline back after an ultimate ("You are refunded 10% adrenaline from the relic
 *     power within.").</li>
 * <li>Shadow's Grace: Surge/Escape/Dive/Bladed Dive/Barge/Greater Barge cooldowns halved; does not stack with Mobile.</li>
 * <li>Blessing of Het: food and potions heal 10% more; Hungry Like the Wolf: +100 life points per food.</li>
 * <li>Death Note: bone and ash drops are noted (not plain non-demonic ashes).</li>
 * <li>Ring of Luck / Wealth / Fortune / Luck of the Dwarves: luck tiers 1-4 (the only native luck consumer is the
 *     metamorphic geode chance, "Ring of Wealth or better").</li>
 * <li>Abyssal Link: magic spellbook teleports need no runes and give no Magic experience.</li>
 * <li>Spirit Weaver: summoning pouches +50% base experience, one every 4 ticks.</li>
 * <li>Sticky Fingers: auto-pickpocketing every 2 ticks instead of 3, 33% less experience, success decays 0.17% per
 *     attempt instead of 0.25%.</li>
 * <li>Divine Conversion: the whole backpack of memories is converted at once.</li>
 * <li>Bait and Switch: caught fish are cooked, 50% of the Cooking experience, never burnt.</li>
 * <li>Always Adze: cut logs are burned for Firemaking experience ("As you cut from the tree, the log is incinerated
 *     by the relic power within.").</li>
 * <li>Pharm Ecology: herb (including Herblore Habitat vine herb) and mushroom patches never become diseased.</li>
 * <li>Unexpected Diplomacy: +10% reputation (the Heart of Gielinor is the only native reputation).</li>
 * </ul>
 */
public final class Native950ArchaeologyRelicEffects {
    public static final int FONT_OF_LIFE = 0, BERSERKERS_FURY = 1, HUNGRY_LIKE_THE_WOLF = 2, SHADOWS_GRACE = 3, BLESSING_OF_HET = 4,
            DEATH_WARD = 5, FURY_OF_THE_SMALL = 6, PERSISTENT_RAGE = 7, HEIGHTENED_SENSES = 8, CONSERVATION_OF_ENERGY = 9,
            UNEXPECTED_DIPLOMACY = 10, NEXUS_MOD = 12, PHARM_ECOLOGY = 14, ALWAYS_ADZE = 15, STICKY_FINGERS = 16, DEATHLESS = 17,
            DIVINE_CONVERSION = 18, BAIT_AND_SWITCH = 19, DEATH_NOTE = 21, ABYSSAL_LINK = 22, SLAYER_INTROSPECTION = 23,
            RING_OF_LUCK = 24, RING_OF_WEALTH = 25, RING_OF_FORTUNE = 26, LUCK_OF_THE_DWARVES = 27, SPIRIT_WEAVER = 28;
    private static final Object CACHE = new Object();
    private Native950ArchaeologyRelicEffects() { }

    /** Bit i set = power i harnessed in the active loadout; cached per saved-bytes identity (hot combat paths). */
    static long activeMask(Player p) {
        if (p == null || !p.isNative950()) return 0;
        byte[] raw;
        try { raw = Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_RELICS); } catch (RuntimeException unavailable) { return 0; }
        if (raw == null) return 0;
        Object c = p.getTemporaryAttributtes().get(CACHE);
        if (c instanceof Object[] && ((Object[]) c)[0] == raw) return (Long) ((Object[]) c)[1];
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        long mask = 0;
        for (int v : r.loadouts[r.active]) if (v >= 0 && v < 64) mask |= 1L << v;
        p.getTemporaryAttributtes().put(CACHE, new Object[]{raw, mask});
        return mask;
    }
    public static boolean on(Player p, int power) { return (activeMask(p) & (1L << power)) != 0; }

    // ------------------------------------------------------------------ combat
    /** Font of Life: engine hit points added to {@code Player.getMaxHitpoints()}. */
    public static int maxHitpointsBonus(Player p) { return on(p, FONT_OF_LIFE) ? 50 : 0; }

    /** Berserker's Fury damage multiplier (all styles). */
    public static double berserkersFury(Player p) {
        if (!on(p, BERSERKERS_FURY)) return 1.0;
        int max = p.getMaxHitpoints(), hp = p.getHitpoints();
        if (max <= 0 || hp >= max) return 1.0;
        double percent = hp * 100.0 / max;
        int[] bounds = {100, 91, 81, 71, 61, 51, 41, 31, 21, 11, 1};
        int steps = 0;
        for (int b : bounds) if (percent < b) steps++;
        return 1.0 + 0.005 * steps;
    }

    /** Death Ward: the requested engine damage after the 5% / 10% reduction. */
    public static int deathWard(Player p, int damage) {
        if (damage <= 0 || !on(p, DEATH_WARD)) return damage;
        int max = p.getMaxHitpoints(), after = p.getHitpoints() - damage;
        if (max <= 0) return damage;
        if (after * 4 < max) return (int) Math.round(damage * 0.90);
        if (after * 2 < max) return (int) Math.round(damage * 0.95);
        return damage;
    }

    /** Heightened Senses: the adrenaline cap on the 0..1000 meter (110% = 1100). */
    public static int maxAdrenaline(Player p) { return Native950AbilityBook.MAX + (on(p, HEIGHTENED_SENSES) ? 100 : 0) + Native950HavocArmour.maximumBonus(p); }
    /** Fury of the Small: extra adrenaline units (1% = 10) for one basic ability or basic attack. */
    public static int furyOfTheSmall(Player p) { return on(p, FURY_OF_THE_SMALL) ? 10 : 0; }
    /** Basic attack seam: the extra 1% on top of the meter the basic attack just filled. */
    public static int afterBasicAttack(Player p, int adrenaline) { int extra = furyOfTheSmall(p); return extra == 0 ? adrenaline : Math.min(maxAdrenaline(p), adrenaline + extra); }
    /** Post-payment ultimate refund. Basic Fury gain is included before perk multiplication. */
    public static void afterAbility(Player p, Native950AbilityBook.Ability a) {
        if (p == null || a == null) return;
        int extra = 0;
        if (a.kind == Native950AbilityBook.ULTIMATE && on(p, CONSERVATION_OF_ENERGY)) {
            extra += 100;
            p.sendMessage("You are refunded 10% adrenaline from the relic power within.");
        }
        if (extra > 0) Native950Abilities.setAdrenaline(p, Math.min(maxAdrenaline(p), Native950Abilities.adrenaline(p) + extra));
    }
    /**
     * Persistent Rage37134407 replaces drain with5% every1.2s, including while manual Regenerate runs.
     * The caller must not subtract ordinary drain or double this gain for Natural Instinct/Puzzle Box.
     */
    public static int persistentRage(Player p, int adrenaline, long ticksSinceCombat) {
        if (ticksSinceCombat <= Native950AbilityBook.STANCE_TICKS || (ticksSinceCombat - Native950AbilityBook.STANCE_TICKS - 1) % Native950AbilityBook.DRAIN_INTERVAL != 0
                || !on(p, PERSISTENT_RAGE)) return adrenaline;
        return Math.min(maxAdrenaline(p), Math.max(0, adrenaline) + Native950AbilityBook.DRAIN);
    }
    /** Shadow's Grace: movement ability cooldowns halved unless Mobile already halved them. */
    public static int shadowsGrace(Player p, Native950AbilityBook.Ability a, int ticks) {
        if (a == null || ticks <= 0 || !on(p, SHADOWS_GRACE)) return ticks;
        String n = a.name;
        boolean movement = "Surge".equals(n) || "Escape".equals(n) || "Dive".equals(n) || "Bladed Dive".equals(n) || "Barge".equals(n) || "Greater Barge".equals(n);
        if (!movement || Native950InventionPerks.rank(p, Native950InventionPerks.MOBILE) > 0) return ticks;
        return ticks / 2;
    }

    // ------------------------------------------------------------------ healing
    /** Blessing of Het (x1.1) then Hungry Like the Wolf (+100 life points), on one bite's engine heal. */
    public static int foodHeal(Player p, int heal) {
        if (heal <= 0) return heal;
        int out = heal;
        if (on(p, BLESSING_OF_HET)) out = (int) Math.floor(out * 1.1);
        if (on(p, HUNGRY_LIKE_THE_WOLF)) out += 10;
        return out;
    }
    /** Blessing of Het on a potion: 10% more of what the potion just healed. */
    public static void potionHeal(Player p, int before) {
        if (p == null || !on(p, BLESSING_OF_HET)) return;
        int gained = p.getHitpoints() - before;
        if (gained <= 0) return;
        int extra = gained / 10, cap = Math.max(p.getMaxHitpoints(), p.getHitpoints());
        if (extra > 0) p.setHitpoints(Math.min(cap, p.getHitpoints() + extra));
    }

    // ------------------------------------------------------------------ drops / luck
    /** Death Note: a bone or (demonic) ash drop becomes its noted form. */
    public static Item deathNote(Player owner, Item item) {
        if (item == null || !on(owner, DEATH_NOTE)) return item;
        ItemDefinitions d = Native950CacheItems.definition(item.getId());
        if (d == null || d.name == null || d.certTemplateId != -1) return item;
        String n = d.name.toLowerCase(java.util.Locale.ROOT);
        boolean remains = n.endsWith("bones") || (n.endsWith("ashes") && !n.equals("ashes"));
        int noted = d.certId;
        if (!remains || noted <= 0) return item;
        ItemDefinitions nd = Native950CacheItems.definition(noted);
        return nd == null || nd.certTemplateId == -1 ? item : new Item(noted, item.getAmount());
    }
    /** Highest luck tier (1-4) granted by a harnessed luck relic, 0 when none. */
    public static int luckTier(Player p) {
        long m = activeMask(p);
        if ((m & (1L << LUCK_OF_THE_DWARVES)) != 0) return 4;
        if ((m & (1L << RING_OF_FORTUNE)) != 0) return 3;
        if ((m & (1L << RING_OF_WEALTH)) != 0) return 2;
        if ((m & (1L << RING_OF_LUCK)) != 0) return 1;
        return 0;
    }

    // ------------------------------------------------------------------ skilling
    public static boolean abyssalLink(Player p) { return on(p, ABYSSAL_LINK); }
    /** Spirit Weaver applies to summoning pouch infusions (one input is the empty pouch 12155). */
    public static boolean spiritWeaver(Player p, Native950Production.Recipe r) {
        if (r == null || r.skill != Skills.SUMMONING || !on(p, SPIRIT_WEAVER)) return false;
        for (Item in : r.consumed()) if (in.getId() == 12155) return true;
        return false;
    }
    /** Spirit Weaver: the extra 50% base experience for one pouch just made. */
    public static void produced(Player p, Native950Production.Recipe r) {
        if (spiritWeaver(p, r) && r.xp > 0) p.getSkills().addXp(Skills.SUMMONING, r.xp * 0.5);
    }
    public static boolean stickyFingers(Player p) { return on(p, STICKY_FINGERS); }
    public static double stickyFingersXp(Player p, double xp) { return stickyFingers(p) ? xp * 2 / 3 : xp; }
    /** Sticky Fingers: the per-attempt decay is 0.17% instead of 0.25% (0.08% back per spent attempt). */
    public static int stickyFingersChance(Player p, int basisPoints, int attempts, int boostAttempts) {
        if (!stickyFingers(p)) return basisPoints;
        int spent = Math.max(0, attempts - boostAttempts + 1);
        return Math.min(10000, basisPoints + 8 * spent);
    }
    public static boolean divineConversion(Player p) { return on(p, DIVINE_CONVERSION); }
    /** Bait and Switch: one just-caught raw fish in the backpack becomes the cooked fish, 50% of the Cooking XP. */
    public static void baitAndSwitch(Player p, int rawId) { baitAndSwitch(p,rawId,false); }
    /** Shark consume mode keeps the Cooking XP, but never exchanges an earlier catch from the backpack. */
    public static void baitAndSwitch(Player p, int rawId, boolean alreadyConsumed) {
        if (!on(p, BAIT_AND_SWITCH) || (!alreadyConsumed && !p.getInventory().containsItem(rawId, 1))) return;
        java.util.List<Native950CookingTable.Row> rows = Native950CookingTable.forRaw(rawId);
        if (rows.isEmpty()) return;
        Native950CookingTable.Row row = rows.get(0);
        if (row.product <= 0 || Native950CacheItems.definition(row.product) == null) return;
        if (!alreadyConsumed && !Native950Skilling.exchange(p, new Item[]{new Item(rawId, 1)}, new Item[]{new Item(row.product, 1)})) return;
        double xp = row.xp(Native950CookingTable.Kind.RANGE) * 0.5;
        if (xp > 0) p.getSkills().addXp(Skills.COOKING, xp);
    }
    public static boolean alwaysAdze(Player p) { return on(p, ALWAYS_ADZE); }
    /** Pharm Ecology: true for a herb, vine herb or mushroom crop while the power is harnessed. */
    public static boolean pharmEcology(Player p, int patchType) {
        return (patchType == Native950FarmingPatches.HERB || patchType == Native950FarmingPatches.MUSHROOM || patchType == Native950FarmingPatches.VINE_HERB) && on(p, PHARM_ECOLOGY);
    }
    /** Unexpected Diplomacy: +10% reputation. */
    public static int diplomacy(Player p, int amount) { return amount > 0 && on(p, UNEXPECTED_DIPLOMACY) ? (int) Math.floor(amount * 1.1) : amount; }
    public static boolean deathless(Player p) { return on(p, DEATHLESS); }
    public static boolean slayerIntrospection(Player p) { return on(p, SLAYER_INTROSPECTION); }
}
