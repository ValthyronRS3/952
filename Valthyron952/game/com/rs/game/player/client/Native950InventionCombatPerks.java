package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Invention perk effects in combat (RS3 wiki perk pages; every number below is quoted from the perk's own page).
 *
 * <ul>
 * <li>Ability damage stat: Eruptive x(1 + 0.005R); Equilibrium +6% + 2%/rank and no critical strikes (also for
 *     30 s after it is unequipped).</li>
 * <li>Critical chance: Biting +2%/rank (x1.1 on a level-20 item).</li>
 * <li>Precise: minimum hit raised by 1.5%/rank of the maximum hit (not damage over time).</li>
 * <li>Outgoing: Demon/Dragon/Undead Slayer +7% (bleeds included); Genocidal up to 4.9% by task progress;
 *     Ruthless +0.5%/rank per stack (5 stacks, 20 s, per kill); Spendthrift 1%/rank chance of +1%/rank damage for
 *     one coin per extra life point (inventory first, then the coin pouch). The last three skip bleeds.</li>
 * <li>Abilities: Ultimatums x(1.03 + 0.01R) on ultimates; Lunging x(1.1 + 0.03R) on Combust/Dismember;
 *     Flanking +40%/rank on Backhand/Impact/Binding Shot/Soul Strike against a target not facing the player.</li>
 * <li>Periodic: Crackling zaps the target every 60 s for 50%/rank ability damage; Aftershock, after every
 *     50,000 damage dealt (at most every 6 s), hits a 3x3 around the target for 24%-39.6% ability damage per rank
 *     in 0.4% steps, 100% accuracy.</li>
 * <li>Incoming (not hard typeless): Absorbative 20% (22%) chance of -5%/rank; Lucky 0.5%/rank chance of the hit
 *     becoming 1; Devoted 3%/rank (Enhanced 4.5%/rank) chance of Devotion for 3 s; Crystal Shield 10% (11%)
 *     chance to store 5%/rank of damage taken for 10 s as a pool that absorbs damage for the next 30 s (1 min
 *     cooldown); Venomblood blocks regular poison.</li>
 * <li>Adrenaline: Impatient 9%/rank chance of +3% on basic abilities and basic attacks; Invigorating +5%/rank on
 *     basic attacks (after Impatient); Relentless 1%/rank chance that an ability's adrenaline is not consumed,
 *     then 30 s before it can happen again.</li>
 * <li>Kills: Looting 25% chance of an extra high-level resource (5 min cooldown); Scavenging 1%/rank chance of
 *     rank x an uncommon component (1% of those rare instead), straight into the component pouch.</li>
 * </ul>
 */
public final class Native950InventionCombatPerks {
    private static final Object KEY = new Object();
    static Random random = null; // tests pin a seeded Random; null = ThreadLocalRandom
    private static Map<Integer, String> slayerKinds;
    private static final int[] LOOTING_ITEMS = {15264, 15270, 1513, 44811, 44813};
    /** The ability-damage percentage of Aftershock steps: 24% + 0.4% x k, k = 0..39. */
    static final int AFTERSHOCK_STEPS = 40, AFTERSHOCK_THRESHOLD_LP = 50000;

    private Native950InventionCombatPerks() {}

    static double unit() { return random != null ? random.nextDouble() : ThreadLocalRandom.current().nextDouble(); }
    static int nextInt(int bound) { return random != null ? random.nextInt(bound) : ThreadLocalRandom.current().nextInt(bound); }

    static final class State {
        long tick;
        long crackleAt = -1, aftershockAt, equilibriumUntil, relentlessUntil, lootingUntil, ruthlessUntil;
        long crystalActiveUntil, crystalAbsorbUntil, crystalCooldown, devotedUntil;
        double aftershockLp, crystalPool;
        int ruthlessStacks;
        boolean aftershockReady,equilibriumEquipped;
        final Item[] equilibriumItems=new Item[Native950InventionPerks.SLOTS.length];
    }

    static State state(Player p) {
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (v instanceof State) return (State) v;
        State s = new State();
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    static boolean live(Player p) { return p != null && p.isNative950() && !p.hasFinished(); }

    // ------------------------------------------------------------------ stat modifiers

    /** Multiplier on the ability damage stat (Eruptive, Equilibrium). */
    public static double abilityDamage(Player p) {
        if (!live(p)) return 1;
        double m = displayAbilityDamage(p);
        equipmentChanged(p);
        return m;
    }

    /** Both perks change the visible base stat; inspecting equipment is not an attack or an unequip event. */
    static double displayAbilityDamage(Player p) {
        if (!live(p)) return 1;
        int eruptive = Native950InventionPerks.rank(p, Native950InventionPerks.ERUPTIVE);
        int equilibrium = Native950InventionPerks.rank(p, Native950InventionPerks.EQUILIBRIUM);
        double m = 1;
        if (eruptive > 0) m *= 1 + 0.005 * eruptive;
        if (equilibrium > 0) m *= 1.06 + 0.02 * equilibrium;
        return m;
    }

    /** Added to every critical-strike chance: Biting, or a large negative while Equilibrium forbids criticals. */
    public static double criticalBonus(Player p) {
        if (!live(p)) return 0;
        State s = state(p);
        equipmentChanged(p);
        if (s.equilibriumEquipped) return -10;
        if (s.tick < s.equilibriumUntil) return -10;
        return Native950InventionPerks.chance(p, Native950InventionPerks.BITING, 0.02);
    }

    /** Wiki37187351: the 30-second exclusion starts when the perk is removed, including idle switches. */
    public static void equipmentChanged(Player p){
        if(!live(p))return;
        State s=state(p);
        for(int i=0;i<Native950InventionPerks.SLOTS.length;i++){
            Item item=p.getEquipment().getItem(Native950InventionPerks.SLOTS[i]);
            if(Native950InventionPerks.rankOn(item,Native950InventionPerks.EQUILIBRIUM)<=0||!Native950ChargePack.powered(p,item))item=null;
            if(s.equilibriumItems[i]!=null&&s.equilibriumItems[i]!=item)s.equilibriumUntil=s.tick+50;
            s.equilibriumItems[i]=item;
        }
        observeEquilibrium(s,Native950InventionPerks.rank(p,Native950InventionPerks.EQUILIBRIUM)>0);
        Native950BuffBar.until(p,14662,Native950Abilities.clock(p)+Math.max(0,s.equilibriumUntil-s.tick));
    }
    static void observeEquilibrium(State s,boolean equipped){
        if(s.equilibriumEquipped&&!equipped)s.equilibriumUntil=s.tick+50;
        s.equilibriumEquipped=equipped;
    }

    /** Captured explicitly in a loadout; another actor's equipment can never change a pending hit. */
    static double precise(Player p) {
        return live(p) ? 0.015 * Native950InventionPerks.rank(p, Native950InventionPerks.PRECISE) : 0;
    }

    /** The raised minimum of a min..max percentage window (Precise), never above the maximum. */
    static double preciseMinimum(int min, int max, double preciseFraction) {
        if (preciseFraction <= 0 || max <= 0) return min;
        return Math.min(max, min + preciseFraction * max);
    }

    // ------------------------------------------------------------------ outgoing damage

    static synchronized Map<Integer, String> slayerKinds() {
        if (slayerKinds != null) return slayerKinds;
        Map<Integer, String> out = new HashMap<>();
        try (BufferedReader in = new BufferedReader(Native950InventionPins.reader("invention-slayer-perk-npcs-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                out.put(Integer.parseInt(c[0]), c[1]);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        slayerKinds = Collections.unmodifiableMap(out);
        return slayerKinds;
    }

    public static boolean isKind(NPC npc, String kind) {
        String kinds = npc == null ? null : slayerKinds().get(npc.getId());
        return kinds != null && kinds.contains(kind);
    }

    /** Engine-unit damage of one player hit on an NPC, before it lands. */
    public static int outgoing(Player p, NPC target, int style, int damage, boolean dot) {
        if (!live(p) || target == null || damage <= 0) return damage;
        double m = 1;
        if (Native950InventionPerks.rank(p, Native950InventionPerks.DEMON_SLAYER) > 0 && isKind(target, "demon")) m *= 1.07;
        if (Native950InventionPerks.rank(p, Native950InventionPerks.DRAGON_SLAYER) > 0 && isKind(target, "dragon")) m *= 1.07;
        if (Native950InventionPerks.rank(p, Native950InventionPerks.UNDEAD_SLAYER) > 0 && isKind(target, "undead")) m *= 1.07;
        if (!dot) {
            if (Native950InventionPerks.rank(p, Native950InventionPerks.GENOCIDAL) > 0) m *= 1 + genocidal(p, target);
            State s = state(p);
            int ruthless = Native950InventionPerks.rank(p, Native950InventionPerks.RUTHLESS);
            if (ruthless > 0 && s.ruthlessStacks > 0 && s.tick < s.ruthlessUntil) m *= 1 + 0.005 * ruthless * s.ruthlessStacks;
        }
        int out = m == 1 ? damage : (int) Math.min(Integer.MAX_VALUE, Math.floor(damage * m));
        if (!dot) out = spendthrift(p, out);
        return out;
    }

    /** Wiki Genocidal: floor(5 (1 - A/A0) x 10) / 10 percent, while the target is on the current task. */
    static double genocidal(Player p, NPC target) {
        Native950Slayer.State task = p.getNative950Slayer();
        if (task == null || !task.hasTask() || task.initialAmount() <= 0) return 0;
        Native950NpcCombatProfile profile = target.getNative950CombatProfile();
        Native950SlayerAssets.Monster monster = profile == null ? null : Native950SlayerAssets.monster(profile.npcId);
        if (monster == null || !Native950SlayerAssets.credits(task.categoryId(), monster.categoryId)) return 0;
        return genocidalFraction(task.remaining(), task.initialAmount());
    }

    static double genocidalFraction(int remaining, int assigned) {
        if (assigned <= 0 || remaining <= 0 || remaining > assigned) return 0;
        return Math.floor(5 * (1 - remaining / (double) assigned) * 10) / 10 / 100;
    }

    static int spendthrift(Player p, int damage) {
        int rank = Native950InventionPerks.rank(p, Native950InventionPerks.SPENDTHRIFT);
        if (rank == 0 || unit() >= Native950InventionPerks.chance(p, Native950InventionPerks.SPENDTHRIFT, 0.01)) return damage;
        int extraEngine = (int) Math.floor(damage * 0.01 * rank);
        int coins = extraEngine * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
        if (extraEngine <= 0 || !payCoins(p, coins)) return damage;
        p.sendMessage("Spendthrift has activated and dealt an additional " + coins + " damage, costing that amount in coins too!");
        return damage + extraEngine;
    }

    /** Inventory coins first, then the coin pouch (wiki Spendthrift). */
    static boolean payCoins(Player p, int cost) {
        if (cost <= 0) return true;
        int carried = p.getInventory().getAmountOf(995); long pouch = p.getMoneyPouchValue();
        if ((long) carried + pouch < cost) return false;
        int fromInventory = Math.min(carried, cost);
        if (fromInventory > 0 && !Native950Skilling.exchange(p, new Item[]{new Item(995, fromInventory)}, new Item[0])) return false;
        if (cost > fromInventory) p.setMoneyPouchValue(pouch - (cost - fromInventory));
        return true;
    }

    /** Per-ability multiplier (Ultimatums, Lunging, Flanking). */
    public static double abilityMultiplier(Player p, Native950AbilityBook.Ability a, NPC target) {
        if (!live(p) || a == null) return 1;
        double m = 1;
        if (a.kind == Native950AbilityBook.ULTIMATE) {
            int r = Native950InventionPerks.rank(p, Native950InventionPerks.ULTIMATUMS);
            if (r > 0) m *= 1.03 + 0.01 * r;
        }
        if ("Combust".equals(a.name) || "Dismember".equals(a.name)) {
            int r = Native950InventionPerks.rank(p, Native950InventionPerks.LUNGING);
            if (r > 0) m *= 1.1 + 0.03 * r;
        }
        m *= flankingMultiplier(p,a,target);
        return m;
    }

    /** A different tank does not establish a flank: the attacker must be to the side or rear.
     * Resolve the live facing target before its movement mask updates the cached angle. */
    static boolean flankingPosition(Player p,NPC target) {
        if(p==null||target==null||p.getPlane()!=target.getPlane())return false;
        double tx=target.getX()+target.getSize()/2.0,ty=target.getY()+target.getSize()/2.0;
        double px=p.getX()+p.getSize()/2.0-tx,py=p.getY()+p.getSize()/2.0-ty;
        if(px==0&&py==0)return false;
        int face=target.getLastFaceEntity();
        if(face==p.getClientIndex())return false;
        com.rs.game.Entity faced=face<0?null:face>=32768?World.getPlayers().get(face-32768):World.getNPCs().get(face);
        if(faced!=null&&!faced.hasFinished()&&faced.getPlane()==target.getPlane()) {
            double fx=faced.getX()+faced.getSize()/2.0-tx,fy=faced.getY()+faced.getSize()/2.0-ty;
            if(fx!=0||fy!=0)return flankingPosition(px,py,fx,fy);
        }
        double radians=target.getDirection()*Math.PI/8192.0;
        return flankingPosition(px,py,-Math.sin(radians),-Math.cos(radians));
    }
    // Exact lateral positions qualify; the 90-degree boundary is the geometric reading of
    // the current Wiki's "side or behind", rather than a documented retail angle threshold.
    static boolean flankingPosition(double px,double py,double fx,double fy) {
        return (px!=0||py!=0)&&(fx!=0||fy!=0)&&px*fx+py*fy<=1e-9;
    }
    static double flankingMultiplier(Player p,Native950AbilityBook.Ability a,NPC target) {
        if(!live(p)||a==null||!flankingAbility(a.name)||!flankingPosition(p,target))return 1;
        return 1+.4*Native950InventionPerks.rank(p,Native950InventionPerks.FLANKING);
    }

    static boolean flankingAbility(String name) {
        return "Backhand".equals(name) || "Impact".equals(name) || "Binding Shot".equals(name) || "Soul Strike".equals(name);
    }

    // ------------------------------------------------------------------ ability durations and cooldowns

    /** Mobile: Surge, Escape, Dive, Bladed Dive, Barge and Greater Barge cooldowns halved (20.4 s -> 10.2 s). */
    public static int mobileCooldown(Player p, Native950AbilityBook.Ability a, int ticks) {
        if (!live(p) || a == null || ticks <= 0) return ticks;
        String n = a.name;
        boolean movement = "Surge".equals(n) || "Escape".equals(n) || "Dive".equals(n) || "Bladed Dive".equals(n) || "Barge".equals(n) || "Greater Barge".equals(n);
        return movement && Native950InventionPerks.rank(p, Native950InventionPerks.MOBILE) > 0 ? ticks / 2 : ticks;
    }

    /** Reflexes halves Anticipation's cooldown (41 -> 20 ticks). */
    public static int anticipationCooldown(Player p, int ticks) {
        return live(p) && Native950InventionPerks.rank(p, Native950InventionPerks.REFLEXES) > 0 ? ticks / 2 : ticks;
    }

    /** Wiki Clear Headed table: +2/+3/+5/+6 ticks, added after Reflexes halves the duration (17 -> 8). */
    static final int[] CLEAR_HEADED_TICKS = {0, 2, 3, 5, 6};

    public static int anticipationDuration(Player p, int ticks) {
        if (!live(p)) return ticks;
        if (Native950InventionPerks.rank(p, Native950InventionPerks.REFLEXES) > 0) ticks /= 2;
        return ticks + CLEAR_HEADED_TICKS[Math.min(4, Native950InventionPerks.rank(p, Native950InventionPerks.CLEAR_HEADED))];
    }

    /** Clear Headed: Anticipation no longer reduces damage taken. */
    public static boolean clearHeaded(Player p) { return live(p) && Native950InventionPerks.rank(p, Native950InventionPerks.CLEAR_HEADED) > 0; }

    /** Wiki Preparation (perk) table: 16 ticks -> 19/22/24/26; cooldown 34 x (1 + 0.15R) floored. */
    static final int[] PREPARATION_TICKS = {16, 19, 22, 24, 26};

    /**
     * A defence ability has just started: adjust its saved cooldown/end tick for Preparation (row 5), Barricade/Turtling
     * (row 10: both x(1 + 0.1R) floored), Rejuvenate/Brief Respite (row 11: cooldown -5%/rank) and Debilitate/Bulwark
     * (row 8: + max(R, floor(t x 0.06R)) ticks).
     */
    public static void defensive(Player p, int row, long now, long[] cooldown, long[] until) {
        if (!live(p) || row < 0 || row >= cooldown.length) return;
        long cd = cooldown[row] - now, length = until[row] - now;
        if (row == 5) {
            int r = Math.min(4, Native950InventionPerks.rank(p, Native950InventionPerks.PREPARATION));
            if (r > 0) { cooldown[row] = now + (long) Math.floor(cd * (1 + 0.15 * r)); until[row] = now + PREPARATION_TICKS[r]; }
        } else if (row == 10) {
            int r = Native950InventionPerks.rank(p, Native950InventionPerks.TURTLING);
            if (r > 0) { cooldown[row] = now + (long) Math.floor(cd * (1 + 0.1 * r)); until[row] = now + (long) Math.floor(length * (1 + 0.1 * r)); }
        } else if (row == 11) {
            int r = Native950InventionPerks.rank(p, Native950InventionPerks.BRIEF_RESPITE);
            if (r > 0) cooldown[row] = now + (long) Math.floor(cd * (1 - 0.05 * r));
        } else if (row == 8) {
            int r = Native950InventionPerks.rank(p, Native950InventionPerks.BULWARK);
            if (r > 0) until[row] = now + length + Math.max(r, (long) Math.floor(length * 0.06 * r));
        }
    }

    /** Debilitate's damage: Bulwark makes it 0, Shield Bashing adds 15%/rank. */
    public static int debilitateDamage(Player p, int damage) {
        if (!live(p) || damage <= 0) return damage;
        if (Native950InventionPerks.rank(p, Native950InventionPerks.BULWARK) > 0) return 0;
        int r = Native950InventionPerks.rank(p, Native950InventionPerks.SHIELD_BASHING);
        return r == 0 ? damage : (int) Math.floor(damage * (1 + 0.15 * r));
    }

    // ------------------------------------------------------------------ incoming damage

    /** Life points of one soft hit on the player after every other reduction (Absorbative, Lucky, Devoted, Crystal Shield). */
    public static double incoming(Player p, int style, boolean prayerAffected, double lp) {
        if (!live(p) || !(lp > 0)) return lp;
        State s = state(p);
        // Devoted / Enhanced Devoted roll on every hit; the hit that activates it is affected too.
        double devoted = Math.max(Native950InventionPerks.chance(p, Native950InventionPerks.DEVOTED, 0.03),
                Native950InventionPerks.chance(p, Native950InventionPerks.ENHANCED_DEVOTED, 0.045));
        if (devoted > 0 && s.tick >= s.devotedUntil && unit() < devoted) s.devotedUntil = s.tick + 5;
        if (s.tick < s.devotedUntil && style >= 0 && prayerAffected && Native950CombatPrayer.protecting(p, style)) lp = Math.min(lp, 1);
        int absorbative = Native950InventionPerks.rank(p, Native950InventionPerks.ABSORBATIVE);
        if (absorbative > 0 && unit() < Native950InventionPerks.chance(p, Native950InventionPerks.ABSORBATIVE, 0.2 / absorbative))
            lp *= 1 - 0.05 * absorbative;
        if (lp > 1 && unit() < Native950InventionPerks.chance(p, Native950InventionPerks.LUCKY, 0.005)) {
            p.sendMessage("Your Lucky perk reduces the damage of this attack by " + (long) Math.floor(lp - 1) + ".");
            lp = 1;
        }
        return crystalShield(p, s, lp);
    }

    static double crystalShield(Player p, State s, double lp) {
        int rank = Native950InventionPerks.rank(p, Native950InventionPerks.CRYSTAL_SHIELD);
        if (rank > 0 && s.tick >= s.crystalCooldown && s.tick >= s.crystalAbsorbUntil
                && unit() < Native950InventionPerks.chance(p, Native950InventionPerks.CRYSTAL_SHIELD, 0.1 / rank)) {
            s.crystalActiveUntil = s.tick + 17; s.crystalPool = 0; s.crystalCooldown = s.tick + 100;
            p.sendMessage("Your Crystal Shield perk has activated and will begin storing damage to use as ablative hitpoints.");
        }
        if (s.tick < s.crystalActiveUntil) { s.crystalPool += lp * 0.05 * Math.max(1, rank); return lp; }
        if (s.tick < s.crystalAbsorbUntil && s.crystalPool > 0) {
            double absorbed = Math.min(lp, s.crystalPool);
            s.crystalPool -= absorbed;
            if (s.crystalPool <= 0) { s.crystalAbsorbUntil = 0; p.sendMessage("Your crystal shield lifepoints have been depleted!"); }
            return lp - absorbed;
        }
        return lp;
    }

    /** Venomblood: regular poison cannot be applied. */
    public static boolean venomblood(Player p) { return live(p) && Native950InventionPerks.rank(p, Native950InventionPerks.VENOMBLOOD) > 0; }

    // ------------------------------------------------------------------ adrenaline

    /** Adrenaline an ability consumes (Relentless may cancel it). */
    public static int cost(Player p, Native950AbilityBook.Ability a, int cost) {
        if (!live(p) || cost <= 0) return cost;
        State s = state(p);
        if (s.tick < s.relentlessUntil) return cost;
        if (unit() < Native950InventionPerks.chance(p, Native950InventionPerks.RELENTLESS, 0.01)) {
            s.relentlessUntil = s.tick + 50;
            p.sendMessage("Your Relentless perk prevents your adrenaline from being drained with this ability.");
            return 0;
        }
        return cost;
    }

    /** Adrenaline an ability generates: Impatient on basic abilities (and Invigorating when it is the basic attack). */
    public static int gain(Player p, Native950AbilityBook.Ability a, boolean basicAttack, int gain) {
        if (!live(p) || a == null || gain <= 0) return gain;
        if (a.kind != Native950AbilityBook.BASIC && !basicAttack) return gain;
        if (unit() < Native950InventionPerks.chance(p, Native950InventionPerks.IMPATIENT, 0.09)) gain += 30;
        if (basicAttack) gain = invigorating(p, gain);
        return gain;
    }

    /** The automatic basic attack's adrenaline (Impatient, then Invigorating multiplicatively). */
    public static int basicAttackGain(Player p, int gain) {
        if (!live(p) || gain <= 0) return gain;
        if (unit() < Native950InventionPerks.chance(p, Native950InventionPerks.IMPATIENT, 0.09)) gain += 30;
        return invigorating(p, gain);
    }

    static int invigorating(Player p, int gain) {
        int r = Native950InventionPerks.rank(p, Native950InventionPerks.INVIGORATING);
        return r == 0 ? gain : (int) Math.floor(gain * (1 + 0.05 * r));
    }

    // ------------------------------------------------------------------ per tick and per kill

    /** Once per world tick for every native player (driven from the charge-pack tick). */
    public static void tick(Player p) {
        if (!live(p)) return;
        State s = state(p);
        s.tick++;
        equipmentChanged(p);
        if (s.crystalActiveUntil > 0 && s.tick == s.crystalActiveUntil) {
            s.crystalActiveUntil = 0;
            if (s.crystalPool >= 1) s.crystalAbsorbUntil = s.tick + 50;
            else p.sendMessage("You did not absorb enough damage to generate a crystal shield.");
        }
        if (s.crystalAbsorbUntil > 0 && s.tick == s.crystalAbsorbUntil && s.crystalPool > 0) {
            s.crystalPool = 0; s.crystalAbsorbUntil = 0; p.sendMessage("Your crystal shield perk has run out!");
        }
        if (s.ruthlessStacks > 0 && s.tick >= s.ruthlessUntil) s.ruthlessStacks = 0;
        if (s.tick % 2 != 0) return; // the periodic perks are checked every other tick
        Native950MeleeCombat combat = p.getNative950Combat();
        NPC target = combat == null ? null : combat.engagedTarget(p);
        crackle(p, s, combat, target);
        aftershock(p, s, combat, target);
    }

    static void crackle(Player p, State s, Native950MeleeCombat combat, NPC target) {
        int rank = Native950InventionPerks.rank(p, Native950InventionPerks.CRACKLING);
        if (rank == 0) { s.crackleAt = -1; return; }
        if (s.crackleAt < 0) s.crackleAt = s.tick + 100;
        if (s.tick < s.crackleAt || target == null || target.isDead() || !combat.available(p, target)) return;
        Native950AbilityLoadout l = combat.abilityLoadout(p, target);
        if (l == null) return;
        int engine = Native950CombatUnits.engine(l.base * 0.5 * rank, unit());
        if (engine > 0) combat.cracklingHit(p,target,engine,l.look(),l.style);
        s.crackleAt = s.tick + 100;
    }

    /** Direct damage the player landed (life points), fed from the equipment-XP hook. */
    static void dealt(Player p, int engineDamage) {
        if (!live(p) || engineDamage <= 0) return;
        State s = state(p);
        if (Native950InventionPerks.rank(p, Native950InventionPerks.AFTERSHOCK) == 0) { s.aftershockLp = 0; return; }
        s.aftershockLp += engineDamage * (double) Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
    }

    static void aftershock(Player p, State s, Native950MeleeCombat combat, NPC target) {
        int rank = Native950InventionPerks.rank(p, Native950InventionPerks.AFTERSHOCK);
        if (rank == 0) { s.aftershockLp = 0; return; }
        if (s.aftershockLp < AFTERSHOCK_THRESHOLD_LP || s.tick < s.aftershockAt || target == null || target.isDead()
                || !combat.available(p, target)) return;
        Native950AbilityLoadout l = combat.abilityLoadout(p, target);
        if (l == null) return;
        s.aftershockLp -= AFTERSHOCK_THRESHOLD_LP;
        s.aftershockAt = s.tick + 10;
        for (NPC n : combat.chainTargets(p, target, 8, 1)) {
            double percent = (24 + 0.4 * nextInt(AFTERSHOCK_STEPS)) * rank / 100.0;
            int engine = Native950CombatUnits.engine(l.base * percent, unit());
            if (engine > 0 && !n.isDead()) combat.abilityHit(p, n, engine, false, l.look(), l.style);
        }
    }

    /** The credited killer of a creature (ordinary kill rewards). */
    public static void onNpcDeath(Player p, NPC npc) {
        if (!live(p) || npc == null) return;
        State s = state(p);
        int ruthless = Native950InventionPerks.rank(p, Native950InventionPerks.RUTHLESS);
        if (ruthless > 0) { s.ruthlessStacks = Math.min(5, s.ruthlessStacks + 1); s.ruthlessUntil = s.tick + 33; }
        Native950NpcCombatProfile profile = npc.getNative950CombatProfile();
        if (profile == null || profile.hp <= 0) return; // "only works on monsters that give combat experience"
        looting(p, s, npc);
        scavenging(p, npc);
    }

    static void looting(Player p, State s, NPC npc) {
        if (Native950InventionPerks.rank(p, Native950InventionPerks.LOOTING) == 0 || s.tick < s.lootingUntil || unit() >= 0.25) return;
        s.lootingUntil = s.tick + 500;
        Item item = new Item(LOOTING_ITEMS[nextInt(LOOTING_ITEMS.length)], 1);
        WorldTile tile = new WorldTile(npc.getCoordFaceX(npc.getSize()), npc.getCoordFaceY(npc.getSize()), npc.getPlane());
        World.addGroundItem(item, tile, p, true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
        p.sendMessage("Your Looting perk adds " + Native950CacheItems.definition(item.getId()).name.toLowerCase() + ".");
    }

    static void scavenging(Player p, NPC npc) {
        int rank = Native950InventionPerks.rank(p, Native950InventionPerks.SCAVENGING);
        if (rank == 0 || unit() >= Native950InventionPerks.chance(p, Native950InventionPerks.SCAVENGING, 0.01)) return;
        boolean rare = unit() < 0.01 * Native950LeagueRelics.rareDropMultiplier(p);
        List<Native950InventionPerkData.MaterialDef> pool = new java.util.ArrayList<>();
        for (Native950InventionPerkData.MaterialDef d : Native950InventionPerkData.materials())
            if (d.category == (rare ? Native950InventionPerkData.CATEGORY_RARE : Native950InventionPerkData.CATEGORY_UNCOMMON)) pool.add(d);
        if (pool.isEmpty()) return;
        Native950InventionPerkData.MaterialDef d = pool.get(nextInt(pool.size()));
        int[] stock = Native950Invention.materials(p), add = new int[Native950Invention.MATERIAL_SLOTS];
        add[d.index] = rank;
        Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(p, stock);
        p.sendMessage("Your Scavenging perk adds: " + rank + " x " + d.name + ".");
    }

    /**
     * Trophy-taker's (wiki): 3%/rank chance a kill adds zero to the Slayer assignment, 2%/rank it adds two, "provided that
     * there is more than one enemy left to kill"; x1.1 on a level-20 item. Returns 0, 1 or 2 kills.
     */
    public static int trophyKills(Player p, int remaining) {
        if (!live(p) || remaining <= 1) return 1;
        int r = Native950InventionPerks.rank(p, Native950InventionPerks.TROPHY_TAKERS);
        if (r == 0) return 1;
        double boost = Native950InventionPerks.boosted(p, Native950InventionPerks.TROPHY_TAKERS) ? 1.1 : 1, roll = unit();
        if (roll < 0.03 * r * boost) return 0;
        if (roll < 0.05 * r * boost) return 2;
        return 1;
    }

    // ------------------------------------------------------------------ BIG8P2 invention: Energising, Taunting, Flanking stun, Brief Respite healing

    /**
     * Energising (wiki, since 2 March 2026): "increases the accuracy bonus by 50 + 25 x rank". The loadout's hit chance
     * is H = Aff x a / (100 d); adding X to the accuracy a scales an uncapped H by (a + X) / a.
     */
    static double energising(Player p, Native950MeleeCombat.Loadout gear, Native950AbilityLoadout l) {
        if (l == null || gear == null || !(l.chance > 0) || l.chance >= 1) return l == null ? 0 : l.chance;
        return Math.min(1,energisingRaw(p,gear,l.chance,l.style));
    }
    static double energisingRaw(Player p,Native950MeleeCombat.Loadout gear,double chance,int style){
        if(gear==null||!(chance>0))return chance;
        int r = Native950InventionPerks.rank(p, Native950InventionPerks.ENERGISING);
        if (r <= 0) return chance;
        int a = baseAccuracy(p, gear, style);
        if (a <= 0) return chance;
        return chance * (a + 50 + 25.0 * r) / a;
    }

    static int baseAccuracy(Player p, Native950MeleeCombat.Loadout gear, int style) {
        try {
            if (style == Native950CombatStyles.MELEE && gear.melee != null) return gear.melee.accuracy(gear.melee.main);
            if (style == Native950CombatStyles.RANGED && gear.ranged != null) return gear.ranged.accuracy();
            if (gear.profile == null) return 0;
            if (style == Native950CombatStyles.MAGIC)
                return Native950CombatPrayer.accuracy(p, com.rs.game.player.Skills.MAGIC, gear.profile.accuracy,
                        Native950MeleeGear.summarise(p, Native950MeleeFormulas.CLASS_MAGIC).wrongClassPenalty);
            if (style == Native950CombatStyles.NECROMANCY) return Native950CombatPrayer.accuracy(p, 28, gear.profile.accuracy,
                    Native950MeleeGear.summarise(p,Native950MeleeFormulas.CLASS_NECROMANCY).wrongClassPenalty);
        } catch (RuntimeException unavailable) { return 0; }
        return 0;
    }

    /** Taunting: a successful Provoke also taunts every engaged monster in the 5x5 area around the target. */
    static void taunting(Player p, Native950MeleeCombat c, NPC target) {
        if (!live(p) || c == null || target == null || Native950InventionPerks.rank(p, Native950InventionPerks.TAUNTING) <= 0) return;
        for (NPC n : World.getNPCs()) {
            if (n == null || n == target || n.hasFinished() || n.isDead() || n.getPlane() != target.getPlane()) continue;
            if (Math.abs(n.getX() - target.getX()) > 2 || Math.abs(n.getY() - target.getY()) > 2) continue;
            if (!n.isNative950CombatEngaged()) continue;
            c.provoke(p, n);
        }
    }

    /** Flanking: against a target not facing the player the flanking abilities lose their stun (the damage bonus is in abilityMultiplier). */
    static boolean flankingSuppressesStun(Player p, Native950AbilityBook.Ability a, NPC target) {
        return flankingMultiplier(p,a,target)>1;
    }

    /**
     * Brief Respite: Rejuvenate restores floor((40 - rank) / 100 x 1/16 x life points) per tick instead of 1/40 (wiki
     * Brief Respite; its cooldown reduction is applied separately).
     */
    static int rejuvenateHeal(Player p, int units) {
        int r = Native950InventionPerks.rank(p, Native950InventionPerks.BRIEF_RESPITE);
        if (r <= 0 || p == null) return units;
        return Math.max(1, (int) Math.floor((40 - r) / 100.0 / 16.0 * p.getMaxHitpoints()));
    }

    /** Test/diagnostic view of the runtime counters. */
    static State peek(Player p) { return state(p); }

    static int engine(double lp) { return (int) Math.floor(lp / Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP); }
    static long now() { return Utils.currentTimeMillis(); }
    static Hit.HitLook look(int style) { return style == 1 ? Hit.HitLook.RANGE_DAMAGE : style == 2 || style == 3 ? Hit.HitLook.MAGIC_DAMAGE : Hit.HitLook.MELEE_DAMAGE; }
}
