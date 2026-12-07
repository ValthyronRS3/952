package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.combat.rs2.Rs2CombatFormula;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Round 6 (combatmath): the life-point resolution of native combat, and the RS3 hit chance of a
 * creature's attack on a player.
 *
 * <h2>Units</h2>
 * The RS3 wiki works in life points (LP); this engine stores one tenth of that ("engine HP", the
 * client multiplies by ten - {@link Native950Hits}). Every native hit used to be computed in LP and
 * then FLOORED to a whole engine unit, so anything under 10 LP was lost (bare hands at Strength 1:
 * always 0) and every ability hit lost 4.5 LP on average. Hits are now rolled in LP and converted
 * with {@link #engine(double, double)}: {@code floor(LP/10)} plus one more unit with probability
 * equal to the remainder. The expected engine damage is therefore exactly {@code LP/10}; the
 * hitsplat still shows a multiple of ten, because the engine unit itself is unchanged (moving the
 * engine to 1 LP is the deferred XL migration).
 *
 * <h2>NPC max hits - the contract with {@code npccombat}</h2>
 * {@link #npcMaxHitLifePoints(Native950NpcCombatProfile)} is the ONE place the native loop reads a
 * creature's maximum. See its comment.
 *
 * <h2>NPC -> player hit chance</h2>
 * RS3 wiki <i>Hit chance</i>: "H = Aff x a / d ... The hit chance is capped at 100%", with the
 * target's armour rating d = armour + f(Defence), f(x) = x^3/1250 + 4x + 40, and for a player target
 * "affinity is calculated a little differently ... based on the armour the target is wearing for
 * each of the three combat styles - players never have a specific weakness". <i>Affinity</i>, Player
 * affinity and style bonus: the player's affinity against a style is the armour-weighted average of
 * each worn piece's class affinity (melee armour 60/50/70 against melee/ranged/magic, ranged armour
 * 70/60/50, magic armour 50/70/60, hybrid and Necromancy 60), and "wearing purely hybrid gear (or
 * nothing) ... your affinity is 60" because the Combat Style Modernisation raised the defaults
 * "from 45-55-65 to 50-60-70".
 *
 * <p>Cache parameters, each verified against the wiki infobox of a pinned creature or item by
 * {@link #verifyCacheBindings()} (see {@code reports/r6-combatmath-2026-09-22.md}):
 * NPC 29 = melee accuracy (Man 7873 = 120 = {@code acc_melee9}), NPC 4 = ranged accuracy
 * (Giant spider 60 = 368 = {@code acc_ranged3}), NPC 3 = magic accuracy (Dark wizard 174 = 157 =
 * {@code acc_magic2}; dark wizards carry no param 29 at all); item 2870 = armour x10 (Bronze full
 * helm 1155 = 300 = 0.5 f(5) x10, Equipment tier), item 2821/2822/2823/2824/8897 = melee, ranged,
 * magic, hybrid and Necromancy armour class.</p>
 */
public final class Native950CombatUnits {
    /** One engine HP is ten life points (the client multiplies hitsplats and the LP orb by ten). */
    public static final int LIFE_POINTS_PER_ENGINE_HP = 10;
    public static final int PARAM_MELEE_ACCURACY = 29, PARAM_RANGED_ACCURACY = 4, PARAM_MAGIC_ACCURACY = 3, PARAM_NECROMANCY_ACCURACY = 8879;
    public static final int PARAM_ARMOUR = 2870, PARAM_MELEE_CLASS = 2821, PARAM_RANGED_CLASS = 2822,
            PARAM_MAGIC_CLASS = 2823, PARAM_HYBRID_CLASS = 2824, PARAM_NECROMANCY_CLASS = 8897;
    /** Armour class slots of {@link #wornArmour(Player)}. */
    public static final int ARMOUR_MELEE = 0, ARMOUR_RANGED = 1, ARMOUR_MAGIC = 2, ARMOUR_NEUTRAL = 3;
    /** A player's affinity with nothing worn, or only hybrid/Necromancy armour (Affinity). */
    public static final double PLAYER_NEUTRAL_AFFINITY = 60.0D;

    private static final Map<Integer, int[]> NPC_ACCURACY = new HashMap<Integer, int[]>();
    private static Object accuracyStore, verifiedStore;

    private Native950CombatUnits() { }

    /** Defence skill reduces typed incoming damage by 0.1% per base level, capped at 9.9%.
     * Current Wiki Defence revision37159349; typeless damage does not receive this reduction. */
    static double defenceMultiplier(Player player,int style){
        if(player==null||style<Native950CombatStyles.MELEE||style>Native950CombatStyles.NECROMANCY)return 1;
        return 1.0-Math.min(99,Math.max(0,player.getSkills().getLevelForXp(Skills.DEFENCE)))*.001;
    }

    // ------------------------------------------------------------------ LP -> engine HP

    /**
     * Life points to engine HP with probabilistic rounding: {@code floor(LP/10)}, plus one with
     * probability {@code (LP/10) - floor(LP/10)}. {@code round} is a uniform sample in [0,1]; the
     * value 1.0 always rounds down (the pre-round-6 floor), which is what pinned test rolls use.
     * Non-positive and non-finite amounts are 0.
     */
    public static int engine(double lifePoints, double round) {
        if (!(lifePoints > 0.0D) || Double.isInfinite(lifePoints)) return 0;
        double units = lifePoints / LIFE_POINTS_PER_ENGINE_HP;
        double whole = Math.floor(units);
        if (round < units - whole) whole += 1.0D;
        return whole >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) whole;
    }

    /** A creature's maximum in LP. Published LP values win; authored engine-HP values
     * retain their full resolution instead of truncating to old ten-HP blocks. The roll
     * is made in LP and engine() rounds its remainder without bias. */
    public static int npcMaxHitLifePoints(Native950NpcCombatProfile profile) {
        if (profile == null || profile.maxHit <= 0) return 0;
        if (profile.maxHitLifePoints() >= 0) return profile.maxHitLifePoints();
        return (int) Math.min(Integer.MAX_VALUE, (long) profile.maxHit * LIFE_POINTS_PER_ENGINE_HP);
    }

    // ------------------------------------------------------------------ NPC accuracy

    /** The cache parameter holding a creature's accuracy for one damage type (melee 29, ranged 4, magic 3). */
    public static int accuracyParam(int damageType) {
        return damageType == Native950CombatStyles.RANGED ? PARAM_RANGED_ACCURACY
                : damageType == Native950CombatStyles.MAGIC ? PARAM_MAGIC_ACCURACY : damageType == Native950CombatStyles.NECROMANCY ? PARAM_NECROMANCY_ACCURACY : PARAM_MELEE_ACCURACY;
    }

    /**
     * The creature's accuracy for its own damage type: the cache parameter of that type when it is
     * positive; otherwise the profile's param-29 melee accuracy; otherwise (a creature the cache gives
     * no accuracy at all) {@code 2.5 f(attack level)} rounded, the value the cache itself stores for
     * ordinary creatures - Man 7873, attack 2: 2.5 f(2) = 120.0 = param 29; Guard 5920, attack 18:
     * 2.5 f(18) = 291.7 -> 292 = param 29. That last branch is a local fallback, counted in the report.
     */
    public static int npcBaseAccuracy(Native950NpcCombatProfile profile) {
        int boss = Native950BossHooks.profileAccuracy(profile); if (boss > 0) return boss; // BOSSES C0 H45: a boss profile answers its wiki accuracy first; every other profile -1
        if (profile == null) return 0;
        int[] stored = storedAccuracies(profile.npcId);
        int typed = stored == null ? -1 : stored[profile.damageType == Native950CombatStyles.RANGED ? 1
                : profile.damageType == Native950CombatStyles.MAGIC ? 2 : profile.damageType == Native950CombatStyles.NECROMANCY ? 3 : 0];
        if (typed > 0) return typed;
        if (profile.cacheAccuracy > 0) return profile.cacheAccuracy;
        return (int) Math.round(2.5D * levelBonusExact(Math.max(1, profile.attackLevel)));
    }

    /**
     * The same after the player's curse drains on the creature's attacking level (Sap/Leech/Turmoil
     * family, {@link Native950CombatPrayer#npcAccuracyLevel}). The wiki publishes those drains in
     * LEVELS while an RS3 creature's accuracy is a stored stat, so the drained levels remove exactly
     * the level-bonus difference f(L) - f(L - drain) from it - the part of an accuracy value that a
     * level contributes in the player formula (Hit chance, Accuracy: a = f(level) + weapon). Local
     * approximation, stated in the report.
     */
    public static int npcAccuracy(NPC npc, Native950NpcCombatProfile profile) {
        int base = npcBaseAccuracy(profile);
        if (npc == null || profile == null) return base;
        int level = Math.max(1, profile.attackLevel);
        int drained = Native950CombatPrayer.npcAccuracyLevel(npc, profile.damageType, level);
        if (drained >= level) return base;
        double lost = levelBonusExact(level) - levelBonusExact(Math.max(1, drained));
        return (int) Math.max(0L, (long) Math.floor(base - lost));
    }

    /** {melee 29, ranged 4, magic 3} of one creature definition, -1 where absent; cached per cache store. */
    private static synchronized int[] storedAccuracies(int npcId) {
        if (Cache.STORE == null) return null;
        if (accuracyStore != Cache.STORE) { NPC_ACCURACY.clear(); accuracyStore = Cache.STORE; }
        int[] known = NPC_ACCURACY.get(npcId);
        if (known != null) return known;
        int[] values = {-1, -1, -1, -1};
        try {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(npcId >>> 7, npcId & 127);
            NPCDefinitions definition = raw == null ? null : NPCDefinitions.decodeStrict947(npcId, raw, null);
            if (definition != null && definition.clientScriptData != null) {
                values[0] = intParam(definition.clientScriptData.get(PARAM_MELEE_ACCURACY));
                values[1] = intParam(definition.clientScriptData.get(PARAM_RANGED_ACCURACY));
                values[2] = intParam(definition.clientScriptData.get(PARAM_MAGIC_ACCURACY));
                values[3] = intParam(definition.clientScriptData.get(PARAM_NECROMANCY_ACCURACY));
            }
        } catch (RuntimeException unreadable) { /* absent values fall back, never a guess of a param */ }
        if (NPC_ACCURACY.size() > 8192) NPC_ACCURACY.clear();
        NPC_ACCURACY.put(npcId, values);
        return values;
    }
    private static int intParam(Object value) { return value instanceof Integer ? Math.max(-1, ((Integer) value).intValue()) : -1; }

    // ------------------------------------------------------------------ player armour and affinity

    /**
     * Worn armour by class, in armour points (item param 2870 / 10): {melee, ranged, magic,
     * neutral}. Neutral holds hybrid (2824) and Necromancy (8897) armour - both 60 against every
     * style - and the rare class-less piece that still stores armour, which the wiki's weighted
     * average does not name and this server weights as neutral. Reviewed neutral cosmetics carry no
     * combat metadata and are skipped exactly like {@link Native950MeleeGear#summarise}.
     */
    public static double[] wornArmour(Player player) {
        double[] armour = new double[4];
        if (player == null || player.getEquipment() == null) return armour;
        Item[] worn = player.getEquipment().getItems().getItems();
        for (int slot = 0; slot < worn.length; slot++) {
            Item item = worn[slot];
            if (item == null || Native950CosmeticEquipment.isNeutralCosmeticEquipment(item.getId(), slot)) continue;
            ItemDefinitions definition;
            try { definition = Native950CacheItems.definition(item.getId()); }
            catch (RuntimeException unreadable) { continue; }
            if (definition == null) continue;
            double value = Math.max(0, definition.getCSOpcode(PARAM_ARMOUR, 0)) / 10.0D;
            if (value <= 0.0D) continue;
            armour[armourClass(definition)] += value;
        }
        return armour;
    }

    static int armourClass(ItemDefinitions definition) {
        if (definition.getCSOpcode(PARAM_MELEE_CLASS, 0) == 1) return ARMOUR_MELEE;
        if (definition.getCSOpcode(PARAM_RANGED_CLASS, 0) == 1) return ARMOUR_RANGED;
        if (definition.getCSOpcode(PARAM_MAGIC_CLASS, 0) == 1) return ARMOUR_MAGIC;
        return ARMOUR_NEUTRAL;
    }

    /**
     * The player's affinity against an attack of {@code damageType} (melee 0, ranged 1, magic 2):
     * the armour-weighted average of the class affinities (Affinity, "Calculating affinity and style
     * bonus from armour"), 60 with no armour at all.
     */
    public static double playerAffinity(double[] armour, int damageType) {
        // Current Wiki Affinity oldid37010736, Player affinity: Necromancy is always60.
        if (damageType == Native950CombatStyles.NECROMANCY) return PLAYER_NEUTRAL_AFFINITY;
        double melee = armour[ARMOUR_MELEE], ranged = armour[ARMOUR_RANGED], magic = armour[ARMOUR_MAGIC],
                neutral = armour[ARMOUR_NEUTRAL];
        double total = melee + ranged + magic + neutral;
        if (total <= 0.0D) return PLAYER_NEUTRAL_AFFINITY;
        double weighted;
        if (damageType == Native950CombatStyles.RANGED)
            weighted = 50 * melee + 70 * magic + 60 * ranged + 60 * neutral;
        else if (damageType == Native950CombatStyles.MAGIC)
            weighted = 50 * ranged + 70 * melee + 60 * magic + 60 * neutral;
        else
            weighted = 50 * magic + 70 * ranged + 60 * melee + 60 * neutral;
        return weighted / total;
    }

    /** H = Aff x a / d as a fraction of one, capped at 100 % (Hit chance). */
    public static double hitChance(double affinity, int accuracy, int armourRating) {
        if (affinity <= 0.0D || accuracy <= 0) return 0.0D;
        if (armourRating <= 0) return 1.0D;
        return Math.min(1.0D, affinity * accuracy / (100.0D * armourRating));
    }

    /**
     * RS3 hit chance of this creature's basic attack on this player: the player's affinity against
     * the creature's damage type, the creature's accuracy for that type (after the player's drains)
     * and the player's armour rating d = worn armour + f(Defence), Defence including prayer levels
     * ({@link Native950CombatPrayer#level}: Piety/Rigour/Augury "+8 Defence levels", Fortitude +15%).
     */
    public static double npcHitChance(Player player, NPC npc, Native950NpcCombatProfile profile) {
        double[] armour = wornArmour(player);
        double worn = armour[0] + armour[1] + armour[2] + armour[3];
        int rating = Native950CombatPrayer.armourRating(player,worn);
        return hitChance(playerAffinity(armour, profile.damageType), npcAccuracy(npc, profile), rating);
    }

    /** f(x) = x^3/1250 + 4x + 40 without rounding. */
    static double levelBonusExact(int level) {
        double l = Math.max(0, Math.min(1000, level));
        return l * l * l / 1250.0D + 4.0D * l + 40.0D;
    }

    // ------------------------------------------------------------------ cache bindings

    /**
     * Re-hashes the definitions whose parameters proved what 29/4/3 and 2870/2821-2823 mean, and
     * re-reads the proving values, once per cache store. A re-dumped cache that moves any of them
     * refuses the NPC roll instead of silently reading the wrong stat.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Native combat units require the paired read-only 950 cache");
        if (verifiedStore == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950CombatUnits.class.getResourceAsStream("/native950/combatmath-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing combatmath-950 pins");
            pins.load(in);
        } catch (IOException broken) { throw new IllegalStateException(broken); }
        int checked = 0;
        for (String key : pins.stringPropertyNames()) {
            String[] parts = key.split("\\.");
            if (parts.length != 2) continue;
            int id = Integer.parseInt(parts[1]);
            byte[] raw = "npc".equals(parts[0]) ? Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127)
                    : "item".equals(parts[0]) ? Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255) : null;
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 combatmath pin " + key);
            checked++;
        }
        if (checked != 7) throw new IllegalStateException("combatmath-950 pins are incomplete: " + checked);
        requireNpc(7873, "Man", PARAM_MELEE_ACCURACY, 120);
        requireNpc(5920, "Guard", PARAM_MELEE_ACCURACY, 292);
        requireNpc(60, "Giant spider", PARAM_MELEE_ACCURACY, 268);
        requireNpc(60, "Giant spider", PARAM_RANGED_ACCURACY, 368);
        requireNpc(174, "Dark wizard", PARAM_MAGIC_ACCURACY, 157);
        requireItem(1155, "Bronze full helm", PARAM_ARMOUR, 300, PARAM_MELEE_CLASS);
        requireItem(1129, "Leather body", PARAM_ARMOUR, 345, PARAM_RANGED_CLASS);
        requireItem(577, "Wizard robe top", PARAM_ARMOUR, 345, PARAM_MAGIC_CLASS);
        verifiedStore = Cache.STORE;
    }
    private static void requireNpc(int id, String name, int param, int value) {
        NPCDefinitions definition = NPCDefinitions.decodeStrict947(id,
                Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127), null);
        Object stored = definition.clientScriptData == null ? null : definition.clientScriptData.get(param);
        if (definition.name == null || !name.equals(definition.name.trim()) || !(stored instanceof Integer)
                || ((Integer) stored).intValue() != value)
            throw new IllegalStateException("950 NPC " + id + " no longer carries " + name + " param " + param + " = " + value);
    }
    private static void requireItem(int id, String name, int param, int value, int classParam) {
        ItemDefinitions definition = Native950CacheItems.definition(id);
        if (definition == null || !name.equals(definition.getName().trim()) || definition.getCSOpcode(param, 0) != value
                || definition.getCSOpcode(classParam, 0) != 1)
            throw new IllegalStateException("950 item " + id + " no longer carries " + name + " param " + param + " = " + value);
    }
    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
