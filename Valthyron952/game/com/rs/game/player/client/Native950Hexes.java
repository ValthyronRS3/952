package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11P2 magic: what the standard book's hex spells DO to a creature, on the shared {@link Native950TargetModifiers} API.
 * RuneScape Wiki (read 29 Sep 2026): <i>Confuse</i> "their chance to hit is reduced by 5% for 1 minute"; <i>Weaken</i> "reduces
 * the target's damage dealt by 5% for 1 minute"; <i>Curse</i> "increases the target's damage received by 5% for 1 minute";
 * <i>Vulnerability</i> "the damage they take from all sources is increased by 10% for 60 seconds"; <i>Enfeeble</i> "reduces
 * the target's damage dealt by 10% for 60 seconds"; <i>Stagger</i> "reduces the target's hit chance by 10% for 60 seconds"
 * (infobox duration 100 ticks). Param8115 is native buff sort priority, not a duration. Pairs share a family (strongest applies). "Experience is
 * gained only if it hits". <i>Hex spells</i> / Template:Skill cape perks: the Magic master cape "doubles the duration of hex
 * spells, except Teleport Block and Bind, Snare, and Entangle in player versus player environments" - so in PvE the binds'
 * hold doubles too.
 */
public final class Native950Hexes {
    private Native950Hexes() { }

    /** Magic master cape (dumps/items.txt 31273 "Magic master cape"). */
    public static final int MAGIC_MASTER_CAPE = 31273;
    public static final int SMOKE_CLOUD = 44912;

    static final class Row {
        final int struct; final String member, family; final Native950TargetModifiers.Stat stat; final double factor;
        Row(int struct, String member, String family, Native950TargetModifiers.Stat stat, double factor) {
            this.struct = struct; this.member = member; this.family = family; this.stat = stat; this.factor = factor;
        }
    }
    static final Row[] ROWS = {
        new Row(14739, "confuse", Native950TargetModifiers.HEX_ACCURACY, Native950TargetModifiers.Stat.HIT_CHANCE, 0.95D),
        new Row(14792, "stagger", Native950TargetModifiers.HEX_ACCURACY, Native950TargetModifiers.Stat.HIT_CHANCE, 0.90D),
        new Row(14745, "weaken", Native950TargetModifiers.HEX_DAMAGE, Native950TargetModifiers.Stat.DAMAGE_DEALT, 0.95D),
        new Row(14787, "enfeeble", Native950TargetModifiers.HEX_DAMAGE, Native950TargetModifiers.Stat.DAMAGE_DEALT, 0.90D),
        new Row(14749, "curse", Native950TargetModifiers.HEX_VULNERABILITY, Native950TargetModifiers.Stat.DAMAGE_TAKEN, 1.05D),
        new Row(14784, "vulnerability", Native950TargetModifiers.HEX_VULNERABILITY, Native950TargetModifiers.Stat.DAMAGE_TAKEN, 1.10D),
        new Row(SMOKE_CLOUD, "smoke-cloud", Native950TargetModifiers.SMOKE_CLOUD, Native950TargetModifiers.Stat.CRITICAL_DAMAGE, 1.15D),
    };
    static Row row(int struct) { for (Row r : ROWS) if (r.struct == struct) return r; return null; }
    /** The statistic, factor and family a hex applies (null / 1 / null for a non-hex). */
    public static Native950TargetModifiers.Stat stat(int struct) { Row r = row(struct); return r == null ? null : r.stat; }
    public static double factor(int struct) { Row r = row(struct); return r == null ? 1D : r.factor; }
    public static String family(int struct) { Row r = row(struct); return r == null ? null : r.family; }

    /** Hit roll source in [0,1); acceptance programs pin it. */
    static volatile DoubleSupplier rolls = () -> ThreadLocalRandom.current().nextDouble();

    /** The Magic master cape is worn by a player who meets its requirements (120 Magic, cache requirement params). */
    public static boolean magicMaster(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        Item cape = p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if (cape == null || cape.getId() != MAGIC_MASTER_CAPE) return false;
        return Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(Native950CacheItems.definition(MAGIC_MASTER_CAPE)),
                p.getSkills()::getXp) == null;
    }

    /** Current Wiki: standard hexes60s; Smoke Cloud120s. The Magic master cape doubles both. */
    public static long durationMillis(Player p, Native950Magic.Spell spell) {
        return spell == null || row(spell.struct) == null ? 0L
                : (spell.struct == SMOKE_CLOUD ? 120_000L : 60_000L) * (magicMaster(p) ? 2 : 1);
    }

    /** Add to the critical multiplier before damage is rolled: e.g.1.50 becomes1.65 for Magic. */
    public static double criticalDamageBonus(NPC target, int style) {
        if (!Native950TargetModifiers.active(target, Native950TargetModifiers.SMOKE_CLOUD, "smoke-cloud")) return 0D;
        return style == Native950CombatStyles.MAGIC ? .15D
                : style == Native950CombatStyles.MELEE || style == Native950CombatStyles.RANGED
                    || style == Native950CombatStyles.NECROMANCY ? .06D : 0D;
    }

    /** Refuse only evidenced spell exceptions before charging runes; never apply a false full-duration debuff. */
    public static String refusal(NPC npc, int spellStruct) {
        if (npc == null) return "That creature is no longer there.";
        if (npc.getId() == 26064 && row(spellStruct) != null)
            return "Debuff spells cannot be cast on a sinister fragment.";
        Native950BossFight fight = Native950BossCombat.fight(npc);
        boolean vorago = fight != null && fight.encounter() instanceof Native950BVoragoEncounter;
        boolean finale = vorago && ((Native950BVoragoEncounter) fight.encounter()).finale();
        if (cleansedWithoutKnownTiming(npc.getId(), vorago, finale, spellStruct))
            return "That spell is not available against this creature yet.";
        return null;
    }

    /** Exact cleanup cadence is not published; preserve this visible limitation instead of inventing a timer. */
    static boolean cleansedWithoutKnownTiming(int npcId, boolean vorago, boolean finale, int spellStruct) {
        if (vorago && !finale && (spellStruct == 14784 || spellStruct == 14792 || spellStruct == SMOKE_CLOUD)) return true;
        if (spellStruct != 14784) return false;
        // Actual Araxxor/Araxxi forms and six brothers; neither encounter's summoned minions inherit this rule.
        return npcId == 19457 || npcId >= 19462 && npcId <= 19467 || npcId >= 18538 && npcId <= 18551;
    }
    /** A bind's creature hold in ticks: cache 2884, doubled by the Magic master cape (PvE). */
    public static int bindTicks(Player p, Native950Magic.Spell spell) {
        return spell.freezeTicks * (magicMaster(p) ? 2 : 1);
    }

    /** Ingenuity37076130: since2024 PvM debuffs always apply with at least1% damage potential. */
    static boolean lands(Player p, NPC npc) {return lands(p,npc,false);}
    static boolean lands(Player p, NPC npc, boolean ingenuity) {
        if(ingenuity)return true;
        if(p.isNative950()&&npc!=null&&npc.isNative950())return spellChance(p,npc)>=.01;
        Native950MeleeCombat combat = p.getNative950Combat();
        double chance = combat == null ? 1D : combat.hitChance(p, npc, 1D);
        return rolls.getAsDouble() < chance;
    }

    /** Explicit hexes/binds are Magic even with a sword, bow or bare hands. Hit chance37172355
     * uses the relevant skill and that class's weapon accuracy, affinity and armour penalties.
     * This pure query neither selects an autocast nor consumes Ingenuity/weapon supplies. */
    static double spellChance(Player p,NPC npc){
        if(p==null||npc==null)return 0;
        Native950NpcCombatProfile target=npc.getNative950CombatProfile();if(target==null)return 0;
        try{
            int accuracy=spellAccuracy(p);
            int rank=Native950InventionPerks.rank(p,Native950InventionPerks.ENERGISING);
            if(rank>0)accuracy+=50+25*rank;
            double chance=Native950Magic.rawHitChance(accuracy,target,Native950CombatPrayer.npcDefenceLevel(npc,target.defenceLevel));
            // Use the Magic role even while an off-style weapon is equipped.
            chance+=Native950DgRing.passiveTier(p,Native950DgRing.BLITZER)*.05;
            chance*=Native950SlayerHelmet.accuracy(p,target.npcId,Native950CombatStyles.MAGIC);
            chance*=Native950CombatRings.hitChanceMultiplier(p);
            chance*=Native950MeleeWeaponSpecials.rampageHitChance(p);
            chance/=Math.max(.01,Native950NecromancyAbilityExpansion.armourMultiplier(npc));
            return Math.max(0,Math.min(1,chance));
        }catch(IllegalArgumentException unavailable){return 0;}
    }
    static int spellAccuracy(Player p){
        int weapon=0;Item held=p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if(held!=null){com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(held.getId());
            if(Native950CombatStyles.classify(d)==Native950CombatStyles.MAGIC)weapon=Math.max(0,d.getCSOpcode(3,0));}
        Native950MeleeGear.Summary worn=Native950MeleeGear.summarise(p,Native950MeleeFormulas.CLASS_MAGIC);
        return Native950CombatPrayer.accuracy(p,com.rs.game.player.Skills.MAGIC,weapon,worn.wrongClassPenalty);
    }

    /** Applies one hex's effect (the caller has paid and rolled a hit). */
    static void apply(Player p, NPC npc, Native950Magic.Spell spell) {
        Row r = row(spell.struct);
        if (r != null) Native950TargetModifiers.apply(npc, r.family, r.member, r.stat, r.factor, durationMillis(p, spell));
    }
}
