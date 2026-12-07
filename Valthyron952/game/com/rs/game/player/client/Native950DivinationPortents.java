package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.Utils;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11 divination: the Divination portents and signs the earlier passes left without an effect.
 *
 * <p><b>Portents of degradation</b> (RS3 wiki "Portent of degradation I/II/III" and the attuned pages): "heals the player for
 * 1050 life points while damaging the opponent for 600 life points when a player's life points drop below 50% and they have at
 * least 80 Constitution" (I; attuned I 1400/800; II 1155/660 and attuned 1540/880 at 88 Constitution; III 1200/690 and attuned
 * 1610/920 at 93 Constitution). They trigger like the restoration portents ({@link Native950Portents}): on the hit that crosses
 * 50%, from the backpack, sharing the portents' 12-second activation cooldown. SKILLS11P2: the damage to the opponent is dealt
 * through the combat engine's reflected-hit path ({@link #reflect}, the Vengeance precedent).
 *
 * <p><b>Sign of death / portent of death</b> (wiki pages of the same names): revive after death, "restores the player 15% of
 * their base life points", with the one-hour cooldown "shared with the sign of life, the portent of death, the portent of life,
 * and the Defence cape perk" - so they are candidates of {@link Native950LifeSigns#revive} after the life items. SKILLS11P2: the
 * 15% target damage (max 10,000 / 30,000) is dealt through {@link #reflect} after the revive.
 */
public final class Native950DivinationPortents {
    private Native950DivinationPortents() { }

    public static final int SIGN_OF_DEATH = 31322, PORTENT_OF_DEATH = 31324;
    /** Revive heal: 15% of base life points (sign/portent of death pages). */
    public static final int DEATH_HEAL_PERCENT = 15;

    /** {item id, heal LP, opponent damage LP, Constitution, Divination (attuned only; 0 = none)} strongest first. */
    static final int[][] DEGRADATION = {
            {31321, 1610, 920, 93, 98}, {31317, 1200, 690, 93, 0},
            {31320, 1540, 880, 88, 87}, {31315, 1155, 660, 88, 0},
            {31319, 1400, 800, 80, 77}, {31313, 1050, 600, 80, 0}};
    static final String[] DEGRADATION_NAMES = {"Attuned portent of degradation III", "Portent of degradation III", "Attuned portent of degradation II",
            "Portent of degradation II", "Attuned portent of degradation I", "Portent of degradation I"};
    /** The restoration portents' activation cooldown (RS3 wiki "Portent"): 12 seconds. */
    static final long DELAY_MS = 12000;
    static DoubleSupplier rounding = () -> ThreadLocalRandom.current().nextDouble();

    public static void verify() {
        for (int i = 0; i < DEGRADATION.length; i++) name(DEGRADATION[i][0], DEGRADATION_NAMES[i]);
        name(SIGN_OF_DEATH, "Sign of death"); name(PORTENT_OF_DEATH, "Portent of death");
    }
    private static void name(int id, String expected) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || !expected.equals(d.getName())) throw new IllegalStateException("Divination portent identity changed: " + id);
    }

    /** Engine hit points are tenths of wiki life points; a remainder rounds up with its own probability (as Native950Portents). */
    static int engine(int lifePoints) {
        int whole = lifePoints / 10, remainder = lifePoints % 10;
        return remainder == 0 ? whole : rounding.getAsDouble() < remainder / 10.0 ? whole + 1 : whole;
    }

    /**
     * After-hit seam ({@link Native950DefensiveEffects#beforePlayerDamage}, only when no restoration portent fired): the engine
     * hit points a degradation portent heals, 0 when none activates.
     */
    public static int afterHit(Player p, int hpAfter, int damage) {
        if (p == null || !p.isNative950() || damage <= 0 || hpAfter <= 0 || p.isDead() || p.hasFinished()) return 0;
        int maximum = p.getMaxHitpoints();
        if (maximum <= 0 || hpAfter * 2 >= maximum || (hpAfter + damage) * 2 < maximum) return 0; // the hit that crosses 50%
        if (p.getPortentUseDelay() > Utils.currentTimeMillis()) return 0;
        int constitution = p.getSkills().getLevel(Skills.HITPOINTS);
        for (int[] row : DEGRADATION) {
            if (constitution < row[3]) continue;
            int slot = -1;
            for (int i = 0; i < p.getInventory().items.getSize(); i++) {
                Item item = p.getInventory().items.get(i);
                if (item != null && item.getId() == row[0] && item.getCharges() == 0 && item.getAttributes() == null && item.getInventionData() == null) { slot = i; break; }
            }
            if (slot < 0 || !Native950Skilling.exchangeSlot(p, slot, row[0], 1, new Item[0])) continue;
            int heal = Math.min(engine(row[1]), Math.max(0, maximum - hpAfter));
            p.addPortentUseDelay(DELAY_MS);
            arm(p, row[2]); // SKILLS11P2: the opponent damage, dealt by reflect() on the attacker's swing
            p.sendMessage("Your " + ItemDefinitions.getItemDefinitions(row[0]).getName().toLowerCase(java.util.Locale.ROOT) + " heals you for " + (heal * 10) + " life points.");
            return heal;
        }
        return 0;
    }

    // ------------------------------------------------------------------ SKILLS11P2: damage back to the attacker
    /** Sign of death / portent of death target-damage caps (wiki: "to a maximum of 10,000" / "30,000" damage). */
    public static final int SIGN_OF_DEATH_CAP = 10_000, PORTENT_OF_DEATH_CAP = 30_000;
    private static final String PENDING = "native950.divination.portentReflect";
    /** Pending reflect: {kind (0 flat LP, 1 = 15% of base LP), value (LP or cap), armed at ms}. */
    static void arm(Player p, int flatLp) { p.getTemporaryAttributtes().put(PENDING, new long[]{0, flatLp, Utils.currentTimeMillis()}); }
    /** Called from {@link Native950LifeSigns#revive} when a sign/portent of death was consumed. */
    public static void armDeath(Player p, int id) {
        if (p != null && isDeathItem(id)) p.getTemporaryAttributtes().put(PENDING, new long[]{1, id == PORTENT_OF_DEATH ? PORTENT_OF_DEATH_CAP : SIGN_OF_DEATH_CAP, Utils.currentTimeMillis()});
    }
    /** The LP a death item removes from a target of {@code baseLp}: 15%, capped. */
    public static double deathDamage(int baseLp, int cap) { return Math.min(cap, baseLp * DEATH_HEAL_PERCENT / 100.0); }
    /**
     * Native950MeleeCombat.scriptedNpcHit seam (the Vengeance precedent): the degradation portent that just fired "deal[s] 600
     * damage to your attacker" (660/690, attuned 800/880/920); a sign/portent of death that just revived the player "removes 15%
     * of the target's base life points" (max 10,000 / 30,000). Dealt as a reflected hit through the combat engine's
     * {@code reflectDefensive}. APPROX: reflect immunity is not modelled (the engine has no such flag), and the hit uses the
     * reflected-damage splat rather than the weapon's damage type.
     * @return the LP sent back (0 when nothing was pending)
     */
    static double reflect(Native950MeleeCombat combat, Player p, com.rs.game.npc.NPC npc) {
        if (combat == null || p == null || npc == null) return 0;
        Object pending = p.getTemporaryAttributtes().remove(PENDING);
        if (!(pending instanceof long[])) return 0;
        long[] v = (long[]) pending;
        if (Utils.currentTimeMillis() - v[2] > 1200) return 0;
        double lp;
        if (v[0] == 0) lp = v[1];
        else {
            Native950MeleeCombat.Fighter f = combat.fighters.get(npc);
            if (f == null || f.profile == null) return 0;
            lp = deathDamage(f.profile.hp * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP, (int) v[1]);
        }
        if (lp <= 0 || p.isDead()) return 0;
        combat.reflectDefensive(p, npc, lp);
        return lp;
    }

    // ------------------------------------------------------------------ sign / portent of death (Native950LifeSigns seam)
    public static boolean isDeathItem(int id) { return id == SIGN_OF_DEATH || id == PORTENT_OF_DEATH; }
    /** Revive heal in engine hit points: 25% for the life items, 15% for the death items. */
    public static int reviveHeal(int id, int maximum) { return isDeathItem(id) ? Math.max(1, maximum * DEATH_HEAL_PERCENT / 100) : Math.max(1, maximum / 4); }
    /** A worn sign of death, after the life items (APPROX (wiki silent): the order between life and death items is unpublished). */
    static Native950LifeSigns.Candidate deathCandidate(Player p) {
        Item sign = p.getEquipment().getItems().get(Equipment.SLOT_POCKET);
        if (Native950LifeSigns.plain(sign, SIGN_OF_DEATH)) return new Native950LifeSigns.Candidate(true, Equipment.SLOT_POCKET, sign, SIGN_OF_DEATH, true);
        for (int slot = 0; slot < p.getInventory().items.getSize(); slot++) {
            Item item = p.getInventory().items.get(slot);
            if (Native950LifeSigns.plain(item, PORTENT_OF_DEATH)) return new Native950LifeSigns.Candidate(false, slot, item, PORTENT_OF_DEATH, true);
        }
        return null;
    }
}
