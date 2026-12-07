package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generic ranged weapon recognition straight from the 950 cache - never an item allow-list.
 *
 * <p>A wearable row is a ranged weapon when it carries the ranged-weapon class flag (param 2826),
 * occupies the main-hand or off-hand slot, is a base row (no cert/lent/bound/shard template), and
 * has a decodable weapon struct (param 686) with an attack and block sequence. The struct id is the
 * weapon family, exactly as the wiki groups them:</p>
 *
 * <table>
 *   <tr><td>14939</td><td>bows, longbows and shieldbows - need arrows ({@code Bows})</td></tr>
 *   <tr><td>14940</td><td>chargebows - supply their own ammunition ({@code Chargebow (bow type)})</td></tr>
 *   <tr><td>14941/14942</td><td>one- and two-handed crossbows - need bolts ({@code Crossbow})</td></tr>
 *   <tr><td>14943-14946</td><td>darts, knives, throwing axes, javelins - stackable rows are their
 *       own ammunition ({@code Thrown weapons}); non-stackable rows (chakrams, glaives, Vanquish,
 *       Sunspear, Gravite knife) are powered and consume nothing</td></tr>
 *   <tr><td>14947</td><td>chinchompas - thrown, and explode in a 3x3 ({@code Chinchompa (weapon)})</td></tr>
 *   <tr><td>31925</td><td>bone blowpipes - powered, no ammunition ({@code Bone blowpipe})</td></tr>
 * </table>
 *
 * <p>Everything else the loop needs comes from the definition: attack rate (param 14), attack range
 * (param 13), damage tier (param 23, else the Ranged requirement), weapon accuracy (param 4),
 * weapon damage (param 643, tenths of a life point) and the six STAT/level requirement pairs. Rows
 * without a rate, a range or a tier are not weapons (the Rainbow Bow and the two removed Decimation
 * rows) and are refused. The complete roster and its cache evidence:
 * {@code resources/native950/ranged-weapons-950.tsv}.</p>
 */
public final class Native950RangedWeapons {
    private static Object store;
    private static final Map<Integer, Profile> profiles = new HashMap<Integer, Profile>();

    private Native950RangedWeapons() { }

    /** Resolved ranged weapon for an item id, or null when the row does not fight as one. */
    public static synchronized Profile resolve(int itemId) {
        if (itemId < 0) return null;
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalArgumentException("The current combat cache is unavailable.");
        if (store != Cache.STORE) { profiles.clear(); store = Cache.STORE; }
        if (!profiles.containsKey(itemId)) profiles.put(itemId, decode(itemId));
        return profiles.get(itemId);
    }

    /** True when the item occupies a hand slot and fights as a ranged weapon. */
    public static boolean isRangedWeapon(int itemId) {
        return itemId >= 0 && resolve(itemId) != null;
    }

    /** The weapon family of a struct id, or 0 when the struct is not a ranged weapon family. */
    static int family(int struct, boolean stackable) {
        switch (struct) {
            case 14939: return Native950RangedFormulas.FAMILY_ARROW;
            case 14940: return Native950RangedFormulas.FAMILY_CHARGE;
            case 14941: case 14942: return Native950RangedFormulas.FAMILY_BOLT;
            case 14943: case 14944: case 14945: case 14946:
                return stackable ? Native950RangedFormulas.FAMILY_THROWN : Native950RangedFormulas.FAMILY_POWERED;
            case 14947: return Native950RangedFormulas.FAMILY_CHINCHOMPA;
            case 31925: return Native950RangedFormulas.FAMILY_POWERED;
            default: return 0;
        }
    }

    private static Profile decode(int itemId) {
        ItemDefinitions d;
        try { d = Native950CacheItems.definition(itemId); }
        catch (RuntimeException unreadable) { return null; }
        if (d == null || !d.loaded || d.name == null || "null".equalsIgnoreCase(d.name)) return null;
        if (d.equipSlot != 3 && d.equipSlot != 5) return null;
        if (d.getCSOpcode(2826, 0) != 1) return null;
        // Lent, bound, certificate and shard rows present another item's combat identity.
        if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0 || d.shardTemplateId >= 0) return null;
        // Legacy poisoned thrown weapons carry no effect since the Evolution of Combat (Weapon poison).
        if (Native950RangedAssets.legacyPoisoned(d.getName())) return null;
        Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(itemId);
        if (type == null || type.transform != Native950EquipmentTypes.Transform.NONE) return null;
        int struct = d.getCSOpcode(686, -1);
        if (struct < 0) return null;
        int family = family(struct, d.isStackable());
        // 952: cache 2779 renamed Kayle's chargebow to a shortbow (struct 14939); the quest hands out no arrows, so it still fires without them
        if (itemId == 15597 && family == Native950RangedFormulas.FAMILY_ARROW && com.rs.network.protocol.modern950.Root952.active()) family = Native950RangedFormulas.FAMILY_CHARGE;
        if (family == 0) return null;
        Map<Integer, Integer> fields;
        try { fields = Native950CombatStyles.struct(Cache.STORE.getIndexes()[22].getFile(struct >>> 5, struct & 31)); }
        catch (RuntimeException unusable) { return null; }
        int attack = fields.containsKey(2914) ? fields.get(2914) : -1;
        int block = fields.containsKey(2917) ? fields.get(2917) : -1;
        if (!Native950CombatStyles.sequence(attack) || !Native950CombatStyles.sequence(block)) return null;
        // The weapon style (8 arrows, 9 bolts, 10 thrown) is also the creature weakness code the
        // retail affinity table matches against (Hit chance, Monster affinity).
        int attackType = d.getCSOpcode(2853, fields.containsKey(2853) ? fields.get(2853) : -1);
        // A combat row always states its attack rate, its attack range and a damage tier.
        int speed = d.getCSOpcode(14, -1), range = d.getCSOpcode(13, -1);
        int tier = d.getCSOpcode(23, type.requirements.containsKey(com.rs.game.player.Skills.RANGE)
                ? type.requirements.get(com.rs.game.player.Skills.RANGE) : -1);
        if (speed <= 0 || range <= 0 || tier <= 0) return null;
        int hand = d.equipSlot == 5 ? Native950MeleeFormulas.OFF_HAND
                : type.twoHanded ? Native950MeleeFormulas.TWO_HAND : Native950MeleeFormulas.MAIN_HAND;
        return new Profile(itemId, d.getName().trim(), struct, family, hand,
                Math.max(1, Math.min(20, speed)), Math.max(1, Math.min(10, range)),
                Math.max(1, Math.min(Native950RangedFormulas.MAXIMUM_LEVEL, tier)),
                Math.max(0, d.getCSOpcode(4, 0)), Math.max(0, d.getCSOpcode(643, 0)),
                attackType, attack, block, type.requirements);
    }

    /** Verifies the pinned Ranged tables; the resolver itself stays generic. */
    public static void verifyCacheBindings() {
        Native950RangedAssets.verifyAll();
        for (Native950RangedAssets.Weapon row : Native950RangedAssets.weapons()) {
            Profile profile = resolve(row.id);
            if (profile == null) throw new IllegalStateException("950 ranged weapon no longer resolves: " + row.id);
            if (profile.hand != row.hand || profile.struct != row.struct || profile.speed != row.speed
                    || profile.range != row.range || profile.tier != row.tier || profile.accuracy != row.accuracy
                    || profile.damage643 != row.damage643 || profile.attackAnimation != row.attackAnimation
                    || profile.blockAnimation != row.blockAnimation)
                throw new IllegalStateException("950 ranged weapon profile drifted: " + row.id);
        }
        for (Native950RangedAssets.Ammunition row : Native950RangedAssets.ammunition())
            if (Native950RangedAmmunition.resolve(row.id) == null)
                throw new IllegalStateException("950 ranged ammunition no longer resolves: " + row.id);
    }

    /** Immutable per-weapon combat contract. */
    public static final class Profile {
        public final int itemId, struct, family, hand, speed, range, tier, accuracy, damage643,
                attackType, attackAnimation, blockAnimation;
        public final String name;
        public final Map<Integer, Integer> requirements;
        Profile(int itemId, String name, int struct, int family, int hand, int speed, int range, int tier,
                int accuracy, int damage643, int attackType, int attackAnimation, int blockAnimation,
                Map<Integer, Integer> requirements) {
            this.itemId = itemId; this.name = name; this.struct = struct; this.family = family;
            this.hand = hand; this.speed = speed; this.range = range; this.tier = tier;
            this.accuracy = accuracy; this.damage643 = damage643; this.attackType = attackType;
            this.attackAnimation = attackAnimation; this.blockAnimation = blockAnimation;
            this.requirements = Collections.unmodifiableMap(new LinkedHashMap<Integer, Integer>(requirements));
        }
        public boolean twoHanded() { return hand == Native950MeleeFormulas.TWO_HAND; }
        public boolean offHand() { return hand == Native950MeleeFormulas.OFF_HAND; }
        /** True when slot 13 must hold matching ammunition before the weapon can fire. */
        public boolean needsAmmunition() {
            return family == Native950RangedFormulas.FAMILY_ARROW || family == Native950RangedFormulas.FAMILY_BOLT;
        }
        /** True when slot 13 ammunition is optional but still consumed and still caps the damage. */
        public boolean optionalAmmunition() { return family == Native950RangedFormulas.FAMILY_CHARGE; }
        /** True when the weapon stack in the hand slot is itself the ammunition. */
        public boolean thrown() {
            return family == Native950RangedFormulas.FAMILY_THROWN
                    || family == Native950RangedFormulas.FAMILY_CHINCHOMPA;
        }
        /** The ammunition kind this weapon accepts, or {@code KIND_OTHER} when it takes none. */
        public int ammunitionKind() {
            return family == Native950RangedFormulas.FAMILY_ARROW || family == Native950RangedFormulas.FAMILY_CHARGE
                    ? Native950RangedFormulas.KIND_ARROW
                    : family == Native950RangedFormulas.FAMILY_BOLT ? Native950RangedFormulas.KIND_BOLT
                    : Native950RangedFormulas.KIND_OTHER;
        }
        @Override public String toString() {
            return name + "(" + itemId + ", family=" + family + ", hand=" + hand + ", speed=" + speed
                    + ", range=" + range + ", tier=" + tier + ", accuracy=" + accuracy
                    + ", damage=" + damage643 + ")";
        }
    }
}
