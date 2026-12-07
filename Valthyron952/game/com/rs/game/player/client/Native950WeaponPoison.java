package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * SKILLS11 herblore: weapon poison as the current RS3 wiki describes it - a player BUFF, not poisoned weapon ids.
 *
 * <p>Sources (runescape.wiki, read 28 Sep 2026):</p>
 * <ul>
 * <li><b>Weapon poison</b>: "Previous to the addition of Evolution of Combat, Weapon poison was applied directly to specific
 * weapons. It is now a buff on the player that applies a poison effect to enemies no matter what weapon or style of combat
 * is used." Backpack options "Apply, Use, Empty, Drop"; flasks: "Applying weapon poison no longer displays the message that
 * you drank it" (Weapon poison flask, 8 June 2015); "Teleporting no longer removes weapon poison" (23 November 2015).</li>
 * <li><b>Poisonous (status)</b> (buff struct 14901, timer yes): durations weapon poison 2.5 min, + 5 min, ++ 10 min,
 * +++ 12 min; "Grants a 12.5% chance on hit to poison the target"; "Cannot poison targets that are immune".</li>
 * <li><b>Poison</b>, section Weapon poison: "a 1/8 chance to poison targets for 3 minutes, damaging them every 9.6 seconds,
 * hitting 18 times if not reapplied. Tier 1 poison deals a base damage of 20% of ability damage. Each tier of poison deals a
 * quarter more damage, stacking additively (20%, 25%, 30%, 35%, 40%). Poison damage is then multiplied by a randomly chosen
 * factor between 65% and 130% ... If poison damage is not refreshed ... The minimum damage is reduced by 1.5 percentage
 * points and the maximum is reduced by 3 percentage points" per hit. Tier table: weapon poison 1, + 2, ++ 3, +++ 4.</li>
 * <li>Weapon poison+ ... "This deals poison damage on the first application and renews the poison duration."</li>
 * </ul>
 * Susceptibility is the Necromancy pass's cache-pinned poison table ({@link Native950Conjures#poisonSusceptible}).
 *
 * <p>SKILLS11P2 herblore (wiki read 29 Sep 2026):</p>
 * <ul>
 * <li><b>Logout</b>: Buffs and debuffs, Patch Notes (13 April 2015): "The buff timer for weapon poison will now persist through
 * logouts." Saved in FeatureState tag {@value #TAG} (version, tier, remaining ticks); APPROX (wiki silent): the timer is paused
 * while logged out, like the other tick-based buff timers.</li>
 * <li><b>Death</b>: APPROX (wiki silent for weapon poison; Incite needed a patch to "persist on the buff bar if the player dies",
 * so buffs are cleared by death by default): dying removes the buff and its saved timer. Duels ("Removed upon winning or
 * losing a duel", Poisonous (status)) are not native.</li>
 * <li><b>Cinderbane gloves</b> (41106/41108 worn): "1/8 (12.5%) chance to apply tier 2 poison on hit"; "If used with another
 * source of poison, they increase the tier of poison by 1"; "If the target is already poisoned, the gloves add a 1/8 (12.5%)
 * chance for poison hits to refresh the poison effect and deal an extra hit. This extra hit can do the same". Tier 5 =
 * weapon poison+++ with the gloves (Poison: "20%, 25%, 30%, 35%, 40%"). The "guaranteed activation within 16 ticks" line is
 * marked Clarify on the wiki and is not built.</li>
 * <li><b>Boss fights</b>: ability hits on a boss-framework creature proc the poison too (Native950BossCombat.abilityHit hook).</li>
 * </ul>
 */
public final class Native950WeaponPoison {
    private Native950WeaponPoison() { }

    /** Poisonous (status): buff id 14901. */
    public static final int POISONOUS_STRUCT = 14901;
    /** Poison: 9.6 s between poison hits = 16 game ticks; 18 hits if not reapplied (3 minutes). */
    public static final int INTERVAL_TICKS = 16, HITS = 18;
    /** Poisonous (status) durations in ticks: 2.5, 5, 10 and 12 minutes. Index = tier. */
    static final int[] DURATION_TICKS = {0, 250, 500, 1000, 1200};
    /** Poison: base damage 20% of ability damage for tier 1, +5 points per tier. Index = tier. */
    static final double[] TIER_PERCENT = {0, 0.20, 0.25, 0.30, 0.35, 0.40}; // SKILLS11P2: tier 5 = +++ with cinderbane gloves
    /** Poisonous (status) / Poison: 12.5% (1/8) chance on hit. */
    public static final double PROC_CHANCE = 0.125;
    /** Poison: random factor 65%-130%, minimum -1.5 and maximum -3 percentage points per unrefreshed hit. */
    static final double MIN_FACTOR = 0.65, MAX_FACTOR = 1.30, MIN_DECAY = 0.015, MAX_DECAY = 0.03;

    private static final String KEY = "skills11.weaponPoison";
    /** SKILLS11P2: FeatureState tag (herblore range 150-154): byte version=1 | byte tier (1..4) | int ticks left (1..1200). */
    public static final int TAG = 151;
    static final int SAVE_VERSION = 1;
    /** Cinderbane gloves (both charged variants; 41109 is the broken, unwearable one). */
    public static final int[] CINDERBANE = {41106, 41108};
    /** Cinderbane gloves: 1/8 chance for a poison hit to refresh the poison and deal an extra hit (chain-capped). */
    static final double CINDER_CHAIN = 0.125;
    static final int CHAIN_CAP = 20;

    static final class Poisoned {
        final NPC npc; int tier, hitsLeft, countdown, decay; boolean fresh;
        Poisoned(NPC npc) { this.npc = npc; }
    }
    static final class State {
        int tier, ticksLeft;
        Native950DgFloor dungeon;
        final List<Poisoned> victims = new ArrayList<Poisoned>();
    }

    static State state(Player p) {
        Object value = p.getTemporaryAttributtes().get(KEY);
        if (value instanceof State) return (State) value;
        State s = new State();
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    /** Poison tier of a weapon poison potion or flask (1..4), or 0 when the item is not one. */
    public static int tier(int itemId) {
        Native950HerbloreDoses.Chain chain = Native950HerbloreDoses.chain(itemId);
        if (chain == null) return 0;
        String family = chain.family;
        if (family.startsWith("Weapon poison+++")) return 4;
        if (family.startsWith("Weapon poison++")) return 3;
        if (family.startsWith("Weapon poison+")) return 2;
        if (family.startsWith("Weapon poison")) return 1;
        return 0;
    }

    public static boolean handles(int itemId, String option) { return "Apply".equalsIgnoreCase(option) && tier(itemId) > 0; }

    /** The backpack "Apply" option. Returns null on success, else the refusal. */
    public static String apply(Player p, int slot, int itemId) {
        int tier = tier(itemId);
        if (p == null || tier == 0) return "That is not a weapon poison.";
        if (p.isDead() || p.isLocked() || p.hasFinished()) return "You cannot do that right now.";
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId || held.getAmount() != 1) return "The item in that slot has changed.";
        Native950HerbloreDoses.Chain chain = Native950HerbloreDoses.chain(itemId);
        int doses = Native950HerbloreDoses.doses(itemId);
        if (chain == null || doses < 1) return "That is not a weapon poison.";
        // One dose per application; a vial is handed back, a potion flask shatters (Potion flask / Weapon poison flask).
        Item[] next = doses > 1 ? new Item[]{new Item(chain.at(doses - 1), 1)}
                : chain.vial() && chain.empty > 0 ? new Item[]{new Item(chain.empty, 1)} : new Item[0];
        if (!Native950Skilling.exchangeSlot(p, slot, itemId, 1, next)) return "You cannot do that right now.";
        State s = state(p);
        // APPROX (wiki silent): applying any tier replaces the current Poisonous buff with that tier's full duration.
        s.dungeon = null;
        s.tier = tier;
        s.ticksLeft = DURATION_TICKS[tier];
        save(p, s);
        showBuff(p, s.ticksLeft);
        return null;
    }

    // ------------------------------------------------------------------ SKILLS11P2: persistence, death, cinderbane gloves

    static void save(Player p, State s) {
        if(s.dungeon!=null)return; // Dungeon dose never overwrites a saved surface buff.
        if (s.tier < 1 || s.ticksLeft <= 0) { Native950FeatureState.put(p, TAG, null); return; }
        int t = s.ticksLeft;
        Native950FeatureState.put(p, TAG, new byte[]{SAVE_VERSION, (byte) s.tier, (byte) (t >>> 24), (byte) (t >>> 16), (byte) (t >>> 8), (byte) t});
    }
    /** FeatureState validation: version 1, tier 1..4, 1..1200 ticks. */
    public static boolean validSaved(byte[] d) {
        if (d == null || d.length != 6 || d[0] != SAVE_VERSION || d[1] < 1 || d[1] > 4) return false;
        int t = ((d[2] & 255) << 24) | ((d[3] & 255) << 16) | ((d[4] & 255) << 8) | (d[5] & 255);
        return t >= 1 && t <= DURATION_TICKS[4];
    }
    /** Rebuild the buff from the saved tag (login: the temporary state is empty but the tag came back with the profile). */
    static State restore(Player p) {
        byte[] d = Native950FeatureState.stored(p).get(TAG);
        if (!validSaved(d)) return null;
        State s = state(p);
        s.tier = d[1];
        s.ticksLeft = ((d[2] & 255) << 24) | ((d[3] & 255) << 16) | ((d[4] & 255) << 8) | (d[5] & 255);
        showBuff(p, s.ticksLeft);
        return s;
    }
    /**
     * SKILLS11P2 herblore hook (Native950PotionEffects.restoreAfterReset, i.e. after {@code Player.reset}): a reset that
     * cleared the temporary attributes (death) cleared the buff, so its saved timer goes too.
     */
    public static void afterReset(Player p) {
        if (p != null && !(p.getTemporaryAttributtes().get(KEY) instanceof State)) Native950FeatureState.put(p, TAG, null);
    }
    static void dungeonDose(Player p,int tier){State s=state(p);s.dungeon=Native950DgFloor.of(p);s.tier=tier;s.ticksLeft=DURATION_TICKS[tier];showBuff(p,s.ticksLeft);}
    static void leaveDungeon(Player p){Object raw=p.getTemporaryAttributtes().get(KEY);if(raw instanceof State&&((State)raw).dungeon!=null)p.getTemporaryAttributtes().remove(KEY);}
    public static boolean cinderbane(Player p) {
        if (p == null || p.getEquipment() == null) return false;
        Item gloves = p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS);
        if (gloves == null) return false;
        for (int id : CINDERBANE) if (gloves.getId() == id) return true;
        return false;
    }
    /** Poison tier a hit applies: the weapon poison's tier, +1 with cinderbane gloves (tier 2 from the gloves alone). */
    public static int effectiveTier(Player p) {
        int tier = tierActive(p);
        if (cinderbane(p)) return (tier == 0 ? 1 : tier) + 1;
        return tier;
    }

    private static void showBuff(Player p, int ticks) {
        try {
            Native950BuffBar.driveBoss(POISONOUS_STRUCT);
            if (ticks > 0) Native950BuffBar.show(p, POISONOUS_STRUCT, ticks);
        } catch (RuntimeException unavailable) { /* the buff bar is presentation only */ }
    }

    public static int tierActive(Player p) { State s = p == null ? null : (State) p.getTemporaryAttributtes().get(KEY); return s == null || s.ticksLeft <= 0 ? 0 : s.tier; }
    public static int ticksLeft(Player p) { State s = p == null ? null : (State) p.getTemporaryAttributtes().get(KEY); return s == null ? 0 : Math.max(0, s.ticksLeft); }

    /** Poison state this player owns on {@code npc}: {tier, hitsLeft, countdown, decay} or null. */
    static int[] poisonOn(Player p, NPC npc) {
        State s = p == null ? null : (State) p.getTemporaryAttributtes().get(KEY);
        if (s == null) return null;
        for (Poisoned v : s.victims) if (v.npc == npc) return new int[]{v.tier, v.hitsLeft, v.countdown, v.decay};
        return null;
    }

    /** A reused encounter NPC starts its next attempt without an old victim status; the player's buff remains. */
    static void clearTarget(Native950BossFight fight) {
        Native950MeleeCombat combat=fight==null?null:fight.owner();if(combat==null)return;
        for(Player p:combat.access.players()){
            Object raw=p.getTemporaryAttributtes().get(KEY);if(!(raw instanceof State))continue;
            // A lethal poison tick may be iterating this list. Expire in place, never mutate that iterator's list.
            for(Poisoned victim:((State)raw).victims)if(victim.npc==fight.npc())victim.hitsLeft=0;
        }
    }

    /**
     * SKILLS11 herblore hook: after a player's direct (non damage-over-time) hit on a creature lands. A 1/8 roll poisons
     * the target; poisoning (or re-poisoning) deals a poison hit at once and renews the 18-hit duration.
     */
    static void onHit(Player p, NPC npc, int actual, Native950MeleeCombat combat) {
        if (p == null || npc == null || combat == null || actual <= 0 || npc.isDead() || npc.hasFinished()) return;
        int tier = effectiveTier(p); // SKILLS11P2: cinderbane gloves
        if (tier == 0) return;
        if (!Native950Conjures.poisonSusceptible(npc.getId())) return;
        State active=state(p);
        if (!combat.rolls.hits(active.dungeon!=null&&active.dungeon==Native950DgFloor.of(p)?0.15:PROC_CHANCE)) return;
        State s = state(p);
        Poisoned v = null;
        for (Poisoned existing : s.victims) if (existing.npc == npc) v = existing;
        if (v == null) { v = new Poisoned(npc); s.victims.add(v); }
        v.tier = Math.max(v.tier, tier);
        v.hitsLeft = HITS;
        v.decay = 0;
        v.countdown = INTERVAL_TICKS;
        v.fresh = true; // the tick that applied it does not count towards the 9.6 s
        // The initial poison hit can be lethal: record the installed status before dealing it.
        Native950AchievementReefMastery.weaponPoison(npc);
        poisonHit(p, v, combat);
    }

    /** Per-player tick: the Poisonous buff counts down and every creature this player poisoned takes its 9.6 s hits. */
    public static void tick(Player p) {
        if (p == null) return;
        State s = (State) p.getTemporaryAttributtes().get(KEY);
        if(s!=null&&s.dungeon!=null&&s.dungeon!=Native950DgFloor.of(p)){p.getTemporaryAttributtes().remove(KEY);s=null;}
        if (s == null) s = restore(p); // SKILLS11P2: the saved timer after a relog
        if (s == null) return;
        if (s.ticksLeft > 0) { if (--s.ticksLeft == 0) s.tier = 0; save(p, s); }
        if (s.victims.isEmpty()) return;
        Native950MeleeCombat combat = p.getNative950Combat();
        for (Iterator<Poisoned> it = s.victims.iterator(); it.hasNext(); ) {
            Poisoned v = it.next();
            if (combat == null || v.npc.isDead() || v.npc.hasFinished() || v.hitsLeft <= 0) { it.remove(); continue; }
            if (v.fresh) { v.fresh = false; continue; }
            if (--v.countdown > 0) continue;
            v.countdown = INTERVAL_TICKS;
            poisonHit(p, v, combat);
            if (v.hitsLeft <= 0) it.remove();
        }
    }

    private static void poisonHit(Player p, Poisoned v, Native950MeleeCombat combat) {
        poisonHitOnce(p, v, combat);
        // SKILLS11P2: cinderbane gloves - each poison hit may refresh the poison and deal an extra hit, which may chain.
        for (int chain = 0; chain < CHAIN_CAP && cinderbane(p) && !v.npc.isDead() && !v.npc.hasFinished() && combat.rolls.hits(CINDER_CHAIN); chain++) {
            v.hitsLeft = HITS;
            v.decay = 0;
            poisonHitOnce(p, v, combat);
        }
    }
    private static void poisonHitOnce(Player p, Poisoned v, Native950MeleeCombat combat) {
        Native950AbilityLoadout l = combat.abilityLoadout(p, v.npc);
        if (l == null) return;
        double lp = lifePoints(l.base, v.tier, v.decay, combat.rolls.unit());
        v.hitsLeft--;
        v.decay++;
        int engine = Native950CombatUnits.engine(lp, combat.rolls.round());
        if (engine > 0) combat.abilityDotHit(p, v.npc, engine, false, Hit.HitLook.POISON_DAMAGE, l.style);
    }

    /** One poison hit in life points: ability damage x tier percentage x the (decayed) 65%-130% factor. */
    static double lifePoints(double abilityDamage, int tier, int unrefreshedHits, double roll) {
        if (tier < 1 || tier >= TIER_PERCENT.length) return 0;
        double min = Math.max(0, MIN_FACTOR - MIN_DECAY * unrefreshedHits), max = Math.max(min, MAX_FACTOR - MAX_DECAY * unrefreshedHits);
        double factor = min + (max - min) * Math.max(0, Math.min(1, roll));
        return abilityDamage * TIER_PERCENT[tier] * factor;
    }

    /** Death clears the buff and the poisons this player owns (duels also remove it: Poisonous (status)). */
    public static void reset(Player p) { if (p != null) { p.getTemporaryAttributtes().remove(KEY); Native950FeatureState.put(p, TAG, null); } }
}
