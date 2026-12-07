package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * BIG8 Archaeology modifiers, in the shape of the RS3 wiki's own model
 * ({@code Module:Archaeology Hotspot Calculator Module} with {@code Module:Skill_calc/Archaeology/data}):
 * <pre>
 *   base precision = (mattock precision + 2 x shop upgrade tier) x (1 + monocle 0.2 + master outfit 0.07
 *                    + Flow State 0.2 + Balarak's sash brush 0.05)
 *   precision      = base precision x (1 + sprite focus 0.1 at 40%+)       (x2..x6 on a 100% focus hit)
 *   success        = (0.21 + focus x 0.0111) x (1 + master 0.07 + sash 0.05) x material manual 1.1
 *   hotspot XP     = XP x (1 + sprite 0.1/0.2 + tea 0.5 + outfit)          (outfit alone elsewhere)
 * </pre>
 * Outfit: [[Archaeologist's outfit]] 1/2/3/4/6% by pieces; the [[master archaeologist's outfit]] counts as the same
 * pieces (calculator {@code gmo = 1}) and its full set adds the 7% success/precision, faster restoring (8 ticks
 * instead of 10) and screening (2 ticks instead of 3) and 30-minute consumable buffs.
 * Soil: 14% per attempt, x1.1 with a [[tarpaulin sheet]], none under Flow State.
 */
public final class Native950ArchaeologyBoosts {
    public static final int SASH_BRUSH = 57022, BROOCH_OF_THE_GODS = 50462, BROOCH_OF_THE_GODS_2 = 50464;
    static final int[] ARCH_CAPES = {49396, 49397, 49401, 50145, 50146};
    static final int[] OUTFIT = {49936, 49937, 49938, 49939, 49940}, MASTER = {49941, 49942, 49943, 49944, 49945};
    public static final int RESTORE_TICKS = 10, RESTORE_TICKS_MASTER = 8, SCREEN_TICKS = 3, SCREEN_TICKS_MASTER = 2;
    public static final long BUFF_MS = 20 * 60_000L, BUFF_MS_MASTER = 30 * 60_000L, BUFF_CAP_MS = 60 * 60_000L;

    private Native950ArchaeologyBoosts() { }

    static int[] worn(Player p) {
        return new int[]{p.getEquipment().getHatId(), p.getEquipment().getChestId(), p.getEquipment().getLegsId(), p.getEquipment().getGlovesId(), p.getEquipment().getBootsId()};
    }
    /** Outfit pieces worn, archaeologist's and master archaeologist's alike (one per slot). */
    public static int outfitPieces(Player p) {
        int[] w = worn(p); int n = 0;
        for (int i = 0; i < 5; i++) if (w[i] == OUTFIT[i] || w[i] == MASTER[i]) n++;
        return n;
    }
    public static boolean fullMaster(Player p) {
        int[] w = worn(p);
        for (int i = 0; i < 5; i++) if (w[i] != MASTER[i]) return false;
        return true;
    }
    /** 1/2/3/4/6% (wiki Archaeologist's outfit). */
    public static double outfitXp(Player p) { int n = outfitPieces(p); return n >= 5 ? 0.06 : n * 0.01; }
    public static boolean sash(Player p) { return p.getEquipment().getShieldId() == SASH_BRUSH && p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY) >= 80; }
    public static boolean buff(Player p, int kind) { return Native950ArchaeologyState.soil(p).buffMs[kind] > 0; }
    public static boolean flowState(Player p) { return Native950ArchaeologyRelics.active(p, Native950ArchaeologyRelics.FLOW_STATE); }

    /** Precision for one excavation hit (before the 100% sprite-focus multiplier). */
    public static double precision(Player p, int basePrecision, boolean sprite40) {
        double mult = 1 + (buff(p, Native950ArchaeologyState.BUFF_MONOCLE) ? 0.2 : 0) + (fullMaster(p) ? 0.07 : 0) + (flowState(p) ? 0.2 : 0) + (sash(p) ? 0.05 : 0);
        double base = (basePrecision + Native950ArchaeologyGuild.precisionBonus(p)) * mult;
        return base * (sprite40 ? 1.1 : 1.0);
    }
    /** Success chance in ten-thousandths. */
    public static int successChance(Player p, int focus) {
        double s = (0.21 + focus * 0.0111) * (1 + (fullMaster(p) ? 0.07 : 0) + (sash(p) ? 0.05 : 0));
        if (buff(p, Native950ArchaeologyState.BUFF_MANUAL)) s *= 1.1;
        return (int) Math.min(10000, Math.round(s * 10000));
    }
    /** Soil chance in ten-thousandths. */
    public static int soilChance(Player p) {
        if (flowState(p)) return 0;
        return Native950FamiliarScrollTargets.soilChance(p, buff(p, Native950ArchaeologyState.BUFF_TARPAULIN) ? 1540 : 1400); // SKILLS11P2 summoning: Dig for Soil
    }
    /** Additive XP multiplier: hotspot excavation adds the sprite and tea terms. */
    public static double xpMultiplier(Player p, boolean hotspot, int spriteFocus) {
        double m = 1 + outfitXp(p);
        if (hotspot) {
            if (buff(p, Native950ArchaeologyState.BUFF_TEA)) m += 0.5;
            if (spriteFocus >= 40) m += 0.2; else if (spriteFocus >= 1) m += 0.1;
        }
        return m;
    }
    public static int restoreTicks(Player p) { return fullMaster(p) ? RESTORE_TICKS_MASTER : RESTORE_TICKS; }
    public static int screenTicks(Player p) { return fullMaster(p) ? SCREEN_TICKS_MASTER : SCREEN_TICKS; }
    /** Screening yield: the master outfit raises the screening success rate by 7% (stat_random x 1.07). */
    public static double screenMultiplier(Player p) { return fullMaster(p) ? 1.07 : 1.0; }
    public static long buffDuration(Player p) { return fullMaster(p) ? BUFF_MS_MASTER : BUFF_MS; }
    /** 100% sprite focus: x2, x3 at 43, x4 at 82, x5 at 101, +1 with a Brooch of the Gods (wiki Time sprite). */
    public static int focusMultiplier(Player p) {
        int level = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY);
        int m = level >= 101 ? 5 : level >= 82 ? 4 : level >= 43 ? 3 : 2;
        int pocket = p.getEquipment().getPocketId(), amulet = p.getEquipment().getAmuletId();
        if (pocket == BROOCH_OF_THE_GODS || pocket == BROOCH_OF_THE_GODS_2 || amulet == BROOCH_OF_THE_GODS || amulet == BROOCH_OF_THE_GODS_2) m++;
        return m;
    }
    /** Balarak's sash brush: occasionally an additional material (calculator doublemat_chance 1.1 = 10%). */
    public static boolean sashExtraMaterial(Player p) { return sash(p) && com.rs.utils.Utils.random(10) == 0; }
    /** Archaeology master cape: 5-15% of the progress to the next artefact after each discovery (wiki Archaeology#Cape). */
    public static int masterCapeHeadStart(Player p, int hitpoints) {
        int cape = p.getEquipment().getCapeId();
        if (cape != 49401 && cape != 50146) return 0;
        return hitpoints * (5 + com.rs.utils.Utils.random(11)) / 100;
    }
    public static boolean archaeologyCape(Player p) {
        int cape = p.getEquipment().getCapeId();
        for (int id : ARCH_CAPES) if (cape == id) return true;
        return false;
    }
}
