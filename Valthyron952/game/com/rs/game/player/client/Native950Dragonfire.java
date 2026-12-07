package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * BOSSES foundation (C0 skeleton; the dragonfire pilot pre-step fills; API fixed now, FOUNDATION 2.19). Dragonfire "is
 * classified as magic damage" (wiki "Dragonfire"): a dragonfire attack is {@code Type.MAGIC} + {@code dragonfire(tier)};
 * the tier replaces the generic prayer step. Tiers ({@code standard, metallic, high, icy} plus per-boss {@code KBD},
 * {@code QBD}) are DATA rows of {@code R/bosses/dragonfire-tiers.tsv} (tier, protection state, breath kind, cap or
 * fraction, message, citation). Elvarg (C/Native950QDragonSlayer.java) stays with the quest pass.
 *
 * <p><b>C0 behaviour.</b> {@link #resolve} and {@link #registerTier} throw "dragonfire not landed"; {@link #shield}
 * answers false and {@link #protection} {@link #NONE}.
 */
final class Native950Dragonfire {
    /** Protection states of {@link #protection}. */
    static final int NONE = 0, ANTIFIRE = 1, SUPER_ANTIFIRE = 2;

    private static final java.util.Map<String,Table> TIERS=new java.util.HashMap<>();
    private Native950Dragonfire() { }

    /** The attack is MAGIC with dragonfire(tier). */
    static Resolution resolve(Player p, Native950BossAttack attack, double rolledLifePoints) {
        if(p==null||attack==null||!attack.dragonfire()||!Double.isFinite(rolledLifePoints)||rolledLifePoints<0)
            throw new IllegalArgumentException("A dragonfire hit needs a player, tier and valid LP");
        String tier=attack.dragonfireTier();
        boolean prayer=Native950CombatPrayer.protecting(p,Native950CombatStyles.MAGIC);
        if(tier.equals("KBD_FIRE")||tier.equals("KBD_SPECIAL")){
            Native950KingBlackDragon.Protection state=Native950KingBlackDragon.protection(p,tier.equals("KBD_FIRE")
                    ?Native950KingBlackDragon.Breath.FIRE:Native950KingBlackDragon.Breath.SHOCKING);
            // Preserve a uniform roll over the protected maximum, rather than clamping all high rolls.
            return new Resolution(rolledLifePoints*state.maxLifePoints/Native950KingBlackDragon.BREATH_MAX_LP,state.message,prayer);
        }
        Table table=TIERS.get(tier);
        if(table==null)throw new IllegalStateException("Missing verified dragonfire tier: "+tier);
        int potion=protection(p);boolean shield=shield(p);
        for(String[] row:table.rows)if(Integer.parseInt(row[0])==potion&&Boolean.parseBoolean(row[1])==shield&&Boolean.parseBoolean(row[2])==prayer){
            double value=Double.parseDouble(row[4]);double lp=row[3].equals("fraction")?rolledLifePoints*value
                    :rolledLifePoints*value/Math.max(1,attack.maxLifePoints());
            return new Resolution(lp,row[5],prayer);
        }
        throw new IllegalStateException("Uncovered dragonfire protection state: "+tier);
    }

    static final class Resolution {
        final double lifePoints;
        final String message;
        final boolean protectedByPrayer;
        Resolution(double lifePoints, String message, boolean protectedByPrayer) {
            if (!(lifePoints >= 0.0D) || Double.isInfinite(lifePoints)) throw new IllegalArgumentException("Dragonfire LP must be finite and >= 0");
            this.lifePoints = lifePoints; this.message = message; this.protectedByPrayer = protectedByPrayer;
        }
    }

    /** Anti-dragon (incl. mole/Dungeoneering), dragonfire shield/deflector/ward/shroud, dragonbane square shield. */
    static boolean shield(Player p) { return p!=null && Native950KingBlackDragon.dragonfireShield(p); }
    /** None / antifire / super antifire family (Player.fireImmune/superAntiFire, C/Native950PotionEffects.java:318-327). */
    static int protection(Player p) { long now=com.rs.utils.Utils.currentTimeMillis();return p==null?NONE:p.getSuperAntiFire()>now?SUPER_ANTIFIRE:p.getFireImmune()>now?ANTIFIRE:NONE; }
    /** Tiers are DATA: {@code R/bosses/dragonfire-tiers.tsv} rows. */
    static void registerTier(String tier, Table table) {
        if(tier==null||tier.isEmpty()||table==null)throw new IllegalArgumentException("dragonfire tier required");
        java.util.Set<String> states=new java.util.HashSet<>();
        for(String[] row:table.rows){
            if(row.length!=7||!row[6].startsWith("https://runescape.wiki/"))throw new IllegalArgumentException("Dragonfire rows require potion, shield, prayer, mode, value, message, citation");
            int potion=Integer.parseInt(row[0]);double value=Double.parseDouble(row[4]);
            if(potion<0||potion>2||!(row[1].equals("true")||row[1].equals("false"))||!(row[2].equals("true")||row[2].equals("false"))
                    ||!(row[3].equals("cap")||row[3].equals("fraction"))||!Double.isFinite(value)||value<0||row[3].equals("fraction")&&value>1)
                throw new IllegalArgumentException("Invalid dragonfire cell");
            if(!states.add(row[0]+":"+row[1]+":"+row[2]))throw new IllegalArgumentException("Duplicate dragonfire cell");
        }
        if(states.size()!=12)throw new IllegalArgumentException("Dragonfire tier must cover all 12 protection combinations");
        if(TIERS.containsKey(tier))throw new IllegalStateException("Dragonfire tier already registered: "+tier);
        TIERS.put(tier,table);
    }

    /**
     * One tier's cells (provisional C0 shape; the pre-step may add overloads): per (protection state, shield, prayer)
     * a cap or fraction, the message and the citation, as {@code R/bosses/dragonfire-tiers.tsv} rows.
     */
    static final class Table {
        final List<String[]> rows;
        Table(List<String[]> rows) {
            if (rows == null || rows.isEmpty()) throw new IllegalArgumentException("A dragonfire tier needs rows");
            List<String[]> copy = new ArrayList<String[]>();
            for (String[] r : rows) copy.add(r.clone());
            this.rows = Collections.unmodifiableList(copy);
        }
    }
}
