package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Slot-13 ammunition: what it is, which weapon may fire it and what happens to it after a shot.
 *
 * <p>The cache marks ammunition only by its equipment slot (13) and its projectile (param 2940); it
 * stores no arrow/bolt discriminator and no weapon link. Rows are therefore classified by their
 * cache name, and {@code resources/native950/ranged-ammunition-rules-950.tsv} carries the wiki
 * exceptions: the kind of the rows whose name does not say it (brutal arrows, hand cannon shot,
 * blisterwood stakes, wyvern spines, salamander tars), the exclusive weapon/ammunition pairs
 * (ogre bows, coral crossbow, Hunters' crossbow, Dorgeshuun crossbow, bone bolts, hand cannon,
 * stake-thrower, salamanders, Karil's weapons and bolt racks) and the recovery exceptions.</p>
 *
 * <p>Legacy poisoned variants (param 31 = 1) are refused: "weapon poison is now a buff rather than
 * an item property" ({@code Weapon poison}), so the {@code (p)}/{@code (p+)}/{@code (p++)} rows
 * carry no effect and the fourth pass declines them the same way the loop already declines
 * poisoned thrown weapons.</p>
 */
public final class Native950RangedAmmunition {
    private static Object store;
    private static final Map<Integer, Round> rounds = new HashMap<Integer, Round>();

    private Native950RangedAmmunition() { }

    /** Resolved ammunition for an item id, or null when the row cannot be fired. */
    public static synchronized Round resolve(int itemId) {
        if (itemId < 0) return null;
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalArgumentException("The current combat cache is unavailable.");
        if (store != Cache.STORE) { rounds.clear(); store = Cache.STORE; }
        if (!rounds.containsKey(itemId)) rounds.put(itemId, decode(itemId));
        return rounds.get(itemId);
    }

    private static Round decode(int itemId) {
        ItemDefinitions d;
        try { d = Native950CacheItems.definition(itemId); }
        catch (RuntimeException unreadable) { return null; }
        if (d == null || !d.loaded || d.name == null || "null".equalsIgnoreCase(d.name)) return null;
        if (d.equipSlot != 13) return null;
        if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0 || d.shardTemplateId >= 0) return null;
        if (d.getCSOpcode(2940, -1) <= 0) return null;
        // Legacy poisoned variants carry no effect after the Evolution of Combat (Weapon poison).
        // The cache has no poison flag - param 31 marks untradeable and bound rows, not poison - so
        // the name suffix the wiki itself uses is the only evidence.
        if (Native950RangedAssets.legacyPoisoned(d.getName())) return null;
        Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(itemId);
        if (type == null || type.transform != Native950EquipmentTypes.Transform.NONE) return null;
        String override = Native950RangedAssets.kindOverride(itemId);
        int kind;
        if (override != null) kind = "arrow".equals(override) ? Native950RangedFormulas.KIND_ARROW
                : "bolt".equals(override) ? Native950RangedFormulas.KIND_BOLT : Native950RangedFormulas.KIND_OTHER;
        else {
            String name = Native950RangedAssets.lower(d.getName().trim());
            kind = name.contains("arrow") && !name.contains("arrowhead") ? Native950RangedFormulas.KIND_ARROW
                    : name.contains("bolt") && !name.contains("bolt tip") ? Native950RangedFormulas.KIND_BOLT
                    : Native950RangedFormulas.KIND_OTHER;
        }
        if (kind == Native950RangedFormulas.KIND_OTHER) return null;
        int tier = d.getCSOpcode(23, type.requirements.containsKey(com.rs.game.player.Skills.RANGE)
                ? type.requirements.get(com.rs.game.player.Skills.RANGE) : 1);
        return new Round(itemId, d.getName().trim(), kind, Math.max(1, tier),
                Math.max(0, d.getCSOpcode(643, 0)), d.getCSOpcode(2940, -1));
    }

    /**
     * True when {@code weapon} may fire {@code ammoId}: the weapon's exclusive list (if any) must
     * contain it, the ammunition's exclusive weapon list (if any) must contain the weapon, and the
     * kinds must match.
     */
    public static boolean accepts(Native950RangedWeapons.Profile weapon, int ammoId) {
        if (weapon == null) return false;
        Round round = resolve(ammoId);
        if (round == null) return false;
        Set<Integer> only = Native950RangedAssets.onlyAmmunition(weapon.itemId);
        if (only != null && !only.contains(Integer.valueOf(ammoId))) return false;
        Set<Integer> restricted = Native950RangedAssets.restrictedTo(ammoId);
        if (restricted != null && !restricted.contains(Integer.valueOf(weapon.itemId))) return false;
        return round.kind == weapon.ammunitionKind();
    }

    /** The refusal a player sees when the equipped ammunition does not fit the weapon. */
    public static String refusal(Native950RangedWeapons.Profile weapon, int ammoId) {
        Set<Integer> only = Native950RangedAssets.onlyAmmunition(weapon.itemId);
        if (only != null) {
            Round wanted = resolve(only.iterator().next());
            return "The " + weapon.name.toLowerCase(java.util.Locale.ROOT) + " only fires "
                    + (wanted == null ? "its own ammunition" : wanted.name.toLowerCase(java.util.Locale.ROOT)) + ".";
        }
        if (ammoId >= 0 && Native950RangedAssets.restrictedTo(ammoId) != null)
            return "That ammunition cannot be fired from this weapon.";
        if (ammoId >= 0 && Native950RangedAssets.legacyPoisoned(Native950CacheItems.definition(ammoId).getName()))
            return "That ammunition is a legacy poisoned variant and cannot be fired.";
        return weapon.ammunitionKind() == Native950RangedFormulas.KIND_ARROW
                ? "This bow needs arrows." : "This crossbow needs bolts.";
    }

    /** True when a fired unit is destroyed outright and never lands under the target. */
    public static boolean neverRecovered(int itemId) { return Native950RangedAssets.neverRecovered(itemId); }
    /** True when a surviving unit returns to its slot without an Ava's device (it still breaks). */
    public static boolean alwaysRecovered(int itemId) { return Native950RangedAssets.alwaysRecovered(itemId); }

    /** Immutable per-round contract. */
    public static final class Round {
        public final int itemId, kind, tier, damage643, projectile;
        public final String name;
        Round(int itemId, String name, int kind, int tier, int damage643, int projectile) {
            this.itemId = itemId; this.name = name; this.kind = kind; this.tier = tier;
            this.damage643 = damage643; this.projectile = projectile;
        }
        @Override public String toString() {
            return name + "(" + itemId + ", kind=" + kind + ", tier=" + tier + ", damage=" + damage643 + ")";
        }
    }
}
