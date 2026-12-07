package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generic melee weapon recognition straight from the 950 cache - never an item allow-list.
 *
 * <p>A wearable row is a melee weapon when it carries the melee-weapon class flag (param 2825),
 * occupies the main-hand or off-hand slot, is a base row or a validated lent form,
 * has a decodable weapon struct (param 686) with an attack and block sequence, and a stab, slash
 * or crush attack type. Everything the loop needs then comes from the definition: attack rate
 * (param 14, default 4 ticks), attack range (param 13, default 1), weapon accuracy (param 3267),
 * weapon damage (param 641, tenths of a life point) and the six STAT/level requirement pairs.</p>
 *
 * <p>Two-handed rows are the main-hand rows that also occupy the off-hand slot; off-hand rows -
 * including defenders - sit in the shield slot and store the main-hand damage figure, which the
 * client halves (rune off hand scimitar 4800 -> 240.0, rune defender 2400 -> 120.0).</p>
 *
 * <p>Wiki: Weapon/Melee weapons, Off-hand weapons, Dual wielding, Attack rate, Attack range,
 * Equipment tier. Cache evidence and the complete roster: resources/native950/melee-weapons-950.tsv.</p>
 */
public final class Native950MeleeWeapons {
    /** Bare hands: 4 ticks, crush, no weapon accuracy or damage, legacy punch/block sequences. */
    public static final Profile UNARMED = new Profile(-1, "Unarmed", -1, Native950MeleeFormulas.MAIN_HAND,
            4, 1, 0, 0, Native950MeleeFormulas.CRUSH, 422, 425,
            Collections.<Integer, Integer>emptyMap());

    private static Object store;
    private static final Map<Integer, Profile> profiles = new HashMap<Integer, Profile>();

    private Native950MeleeWeapons() { }

    /** Resolved melee weapon for an item id, {@link #UNARMED} for an empty hand, or null. */
    public static synchronized Profile resolve(int itemId) {
        if (itemId < 0) return UNARMED;
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalArgumentException("The current combat cache is unavailable.");
        if (store != Cache.STORE) { profiles.clear(); store = Cache.STORE; }
        if (!profiles.containsKey(itemId)) profiles.put(itemId, decode(itemId));
        return profiles.get(itemId);
    }

    /** True when the item occupies a hand slot and fights as a melee weapon. */
    public static boolean isMeleeWeapon(int itemId) {
        return itemId >= 0 && resolve(itemId) != null;
    }

    private static Profile decode(int itemId) {
        ItemDefinitions d;
        try { d = Native950CacheItems.definition(itemId); }
        catch (RuntimeException unreadable) { return null; }
        if (d == null || !d.loaded || d.name == null || "null".equalsIgnoreCase(d.name)) return null;
        if (d.equipSlot != 3 && d.equipSlot != 5) return null;
        if (d.getCSOpcode(2825, 0) != 1) return null;
        if (d.isNoted() || d.certTemplateId >= 0 || d.bindTemplateId >= 0 || d.shardTemplateId >= 0) return null;
        Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(itemId);
        if (type == null || type.transform == Native950EquipmentTypes.Transform.BOUND) return null;
        // Strict cache resolution already checks the lending template and inherits real equipment
        // fields. Borrowing changes ownership/actions, not the original weapon's combat capability.
        // Require a wearable original base weapon; do not follow arbitrary transformed identities.
        if(type.transform==Native950EquipmentTypes.Transform.LENT){
            ItemDefinitions original=Native950CacheItems.definition(type.sourceId);
            if(original==null||type.sourceId==itemId||original.isNoted()||original.equipSlot!=d.equipSlot
                    ||original.certTemplateId>=0||original.lendTemplateId>=0||original.bindTemplateId>=0||original.shardTemplateId>=0
                    ||resolve(type.sourceId)==null)return null;
        }
        int struct = d.getCSOpcode(686, -1);
        if (struct < 0) return null;
        Map<Integer, Integer> fields;
        try { fields = Native950CombatStyles.struct(Cache.STORE.getIndexes()[22].getFile(struct >>> 5, struct & 31)); }
        catch (RuntimeException unusable) { return null; }
        int attack = fields.containsKey(2914) ? fields.get(2914) : -1;
        int block = fields.containsKey(2917) ? fields.get(2917) : -1;
        if (!Native950CombatStyles.sequence(attack) || !Native950CombatStyles.sequence(block)) return null;
        // The item-level override wins over the family default (Saradomin sword crushes).
        int attackType = d.getCSOpcode(2853, fields.containsKey(2853) ? fields.get(2853) : -1);
        if (attackType < Native950MeleeFormulas.STAB || attackType > Native950MeleeFormulas.CRUSH) return null;
        int hand = d.equipSlot == 5 ? Native950MeleeFormulas.OFF_HAND
                : type.twoHanded ? Native950MeleeFormulas.TWO_HAND : Native950MeleeFormulas.MAIN_HAND;
        int speed = Math.max(1, Math.min(20, d.getCSOpcode(14, 4)));
        int range = Math.max(1, Math.min(10, d.getCSOpcode(13, 1)));
        return new Profile(itemId, d.getName().trim(), struct, hand, speed, range,
                Math.max(0, d.getCSOpcode(3267, 0)), Math.max(0, d.getCSOpcode(641, 0)), attackType,
                attack, block, type.requirements);
    }

    /** Verifies the pinned melee tables; the resolver itself stays generic. */
    public static void verifyCacheBindings() {
        Native950MeleeAssets.verifyAll();
        for (Native950MeleeAssets.Weapon row : Native950MeleeAssets.weapons()) {
            Profile profile = resolve(row.id);
            if (profile == null) throw new IllegalStateException("950 melee weapon no longer resolves: " + row.id);
            if (profile.hand != row.hand || profile.speed != row.speed || profile.range != row.range
                    || profile.accuracy != row.accuracy || profile.damage641 != row.damage641
                    || profile.attackType != row.type || profile.attackAnimation != row.attackAnimation
                    || profile.blockAnimation != row.blockAnimation)
                throw new IllegalStateException("950 melee weapon profile drifted: " + row.id);
        }
    }

    /** Immutable per-weapon combat contract. */
    public static final class Profile {
        public final int itemId, struct, hand, speed, range, accuracy, damage641, attackType,
                attackAnimation, blockAnimation;
        public final String name;
        public final Map<Integer, Integer> requirements;
        Profile(int itemId, String name, int struct, int hand, int speed, int range, int accuracy,
                int damage641, int attackType, int attackAnimation, int blockAnimation,
                Map<Integer, Integer> requirements) {
            this.itemId = itemId; this.name = name; this.struct = struct; this.hand = hand;
            this.speed = speed; this.range = range; this.accuracy = accuracy; this.damage641 = damage641;
            this.attackType = attackType; this.attackAnimation = attackAnimation;
            this.blockAnimation = blockAnimation;
            this.requirements = Collections.unmodifiableMap(new LinkedHashMap<Integer, Integer>(requirements));
        }
        public boolean twoHanded() { return hand == Native950MeleeFormulas.TWO_HAND; }
        public boolean offHand() { return hand == Native950MeleeFormulas.OFF_HAND; }
        /** Weapon damage in life points; off-hand rows store the main-hand figure. */
        public double weaponDamage() { return Native950MeleeFormulas.weaponDamage(damage641, hand); }
        @Override public String toString() {
            return name + "(" + itemId + ", hand=" + hand + ", speed=" + speed + ", range=" + range
                    + ", accuracy=" + accuracy + ", damage=" + damage641 + ", type=" + attackType + ")";
        }
    }
}
