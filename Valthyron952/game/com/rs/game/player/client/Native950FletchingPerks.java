package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * Fletching effects that act after a completed batch (RS3 wiki, fetched 25 Sep 2026; temp/fletching/wiki):
 *
 * <ul>
 *   <li><b>Crystal knife</b> (Crystal knife): used wherever a knife is required. "5% chance of getting double arrow
 *       shafts from fletching logs, including elder arrow shafts" and "5% chance of giving a strung bow instead of an
 *       unstrung bow when fletching unstrung bows. Experience for stringing the bow is given as normal." It "has a
 *       total of 56 charges and will consume two charges per activation" (one in Prifddinas), then
 *       "reverts back to a crystal tool seed". Legacy charges in bits 1-6 of the saved Fletching unlock
 *       byte migrate to per-instance item state; used and wielded knives are supported.</li>
 *   <li><b>Fletching cape perk</b> (Template:Skill cape perks): "0.75% chance to make extra bolts, arrows, and darts
 *       ... Experience is awarded for making extra ammunition", with the wiki's chat line.</li>
 * </ul>
 */
public final class Native950FletchingPerks {
    public static final int KNIFE = 946, CRYSTAL_KNIFE = 32635, CRYSTAL_TOOL_SEED = 32208, BOWSTRING = 1777;
    public static final int CHARGES = 56, CHARGES_PER_ACTIVATION = 2;
    /** Crystal knife charges used, in bits 1-6 of the Fletching unlock byte (bit 0 is broad ammunition). */
    static final int CHARGE_SHIFT = 1, CHARGE_BITS = 0x3F;
    static DoubleSupplier random = () -> ThreadLocalRandom.current().nextDouble();

    private Native950FletchingPerks() { }

    /** True when {@code held} may stand in for the recipe tool {@code required} (a crystal knife for a knife). */
    public static boolean alias(int required, int held) { return required == KNIFE && (Native950FletchingKnife.knife(held) || held == Native950FletchingSkills15.FENSHELL_KNIFE); } // SKILLS15 fletching: the Fenshell knife is a fletching knife

    /** The player carries or wields a substitute for {@code tool} (the crystal knife is not a tool belt item here). */
    public static boolean substitutes(Player p, int tool) {
        return tool == KNIFE && p != null && (Native950FletchingKnife.active(p) != null || Native950FletchingSkills15.fenshell(p) || Native950FletchingSkills15.beaver(p));
    }

    static boolean usesCrystalKnife(Player p, Native950Production.Recipe r) {
        for (int tool : r.tools()) if (tool == KNIFE) return substitutes(p, KNIFE);
        return false;
    }

    public static int chargesUsed(Player p) { return Native950FletchingKnife.chargesUsed(p); }

    static void setChargesUsed(Player p, int used) {
        int bits = p.getNative950FletchingUnlocks() & ~(CHARGE_BITS << CHARGE_SHIFT);
        p.setNative950FletchingUnlocks(bits | ((used & CHARGE_BITS) << CHARGE_SHIFT));
    }

    /** One activation's charges; the knife becomes a crystal tool seed when they run out. */
    static void spendCharges(Player p) { Native950FletchingKnife.spend(p); }

    static String name(int id) {
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            return d == null || d.getName() == null ? "" : d.getName();
        } catch (RuntimeException noCache) { return ""; }
    }

    static boolean isLogs(int id) { return name(id).toLowerCase(Locale.ROOT).endsWith("logs"); }

    /** Arrow shafts cut from logs (arrow, elder, eternal magic ...), never headless shafts. */
    static boolean shaftFromLogs(Native950Production.Recipe r) {
        Item out = r.produced()[0];
        String n = name(out.getId()).toLowerCase(Locale.ROOT);
        if (!n.endsWith("shaft") || n.contains("headless")) return false;
        for (Item in : r.consumed()) if (isLogs(in.getId())) return true;
        return false;
    }

    /** "Unstrung bows": shortbows and longbows, not crossbows. */
    static boolean unstrungBow(Native950Production.Recipe r) {
        String n = name(r.produced()[0].getId()).toLowerCase(Locale.ROOT);
        return n.endsWith("(unstrung)") && (n.contains("shortbow") || n.contains("longbow")) && !n.contains("crossbow");
    }

    /** The recipe that strings {@code unstrung} with a bowstring, or null. */
    static Native950Production.Recipe stringing(int unstrung) {
        for (Native950Production.Recipe r : Native950FletchingRecipes.rows()) {
            if (r.consumed().length != 2) continue;
            boolean bow = false, string = false;
            for (Item in : r.consumed()) { bow |= in.getId() == unstrung; string |= in.getId() == BOWSTRING; }
            if (bow && string) return r;
        }
        return null;
    }

    /** Stringing an unstrung shortbow or longbow (Transcript:Fletching "You add a string to the bow."). */
    static boolean unstrungBowInput(Native950Production.Recipe r) {
        if (r.produced().length == 0 || name(r.produced()[0].getId()).toLowerCase(Locale.ROOT).endsWith("(unstrung)")) return false;
        for (Item in : r.consumed()) {
            String n = name(in.getId()).toLowerCase(Locale.ROOT);
            if (n.endsWith("(unstrung)") && (n.contains("shortbow") || n.contains("longbow")) && !n.contains("crossbow")) return true;
        }
        return false;
    }

    /**
     * "bolts, arrows, and darts" plus headless arrows - not shafts, unfinished bolts or tips. SKILLS15 fletching: the
     * Fletching cape page's 17 July 2023 patch "Additional XP is now awarded when the Fletching Skillcape inspires you to
     * craft extra ranged ammunition and headless arrows" - headless arrows were wrongly excluded.
     */
    static boolean ammunition(Native950Production.Recipe r) {
        String n = name(r.produced()[0].getId()).toLowerCase(Locale.ROOT);
        if (n.contains("headless") && !n.contains("tips")) return true;
        if (n.contains("shaft") || n.contains("(unf)") || n.contains("tips") || n.contains("arrowheads")) return false;
        return n.endsWith("arrow") || n.endsWith("arrows") || n.endsWith("bolt") || n.endsWith("bolts")
                || n.endsWith("dart") || n.endsWith("darts") || n.contains(" arrow (") || n.contains(" bolts (") || n.contains(" dart (");
    }

    /** Called after every completed production batch; only Fletching batches are touched. */
    public static void produced(Player p, Native950Production.Recipe r) {
        if (p == null || r == null || r.skill != Skills.FLETCHING || r.produced().length == 0) return;
        Item out = r.produced()[0];
        Native950FletchingMasterwork.completed(p,out.getId());
        Native950FletchingSkills15.cut(p, r); // SKILLS15 fletching: "You carefully cut the wood into ..." (Transcript:Crystal knife)
        if (usesCrystalKnife(p, r)) {
            if (shaftFromLogs(r) && random.getAsDouble() < 0.05) {
                if (Native950Skilling.giveItem(p, out.getId(), out.getAmount())) {
                    if (r.xp > 0) { p.getSkills().addXp(Skills.FLETCHING, r.xp * (1 + Native950FletchingSkills15.bonus(p))); Native950PortableFletcher.extraExperience(p,r,r.xp); } // SKILLS15 fletching: outfit/offerings boost all Fletching XP
                    p.sendMessage("<col=00ffff>Crystal fletching: you cut double arrow shafts with the knife, degrading it.</col>", true); // SKILLS15 fletching: Transcript:Crystal knife
                    spendCharges(p);
                }
            } else if (unstrungBow(r) && random.getAsDouble() < 0.05) {
                Native950Production.Recipe string = stringing(out.getId());
                Item strung = string == null ? null : string.produced()[0];
                Boolean banked = strung == null ? null : Native950PortableFletcher.convertBanked(p, r, out.getId(), strung.getId());
                if (strung != null && (banked != null ? banked : Native950Skilling.exchange(p, new Item[]{new Item(out.getId(), 1)}, new Item[]{new Item(strung.getId(), 1)}))) {
                    Native950PortableFletcher.converted(p,r);
                    Native950FletchingMasterwork.completed(p,strung.getId());
                    if (string.xp > 0) { p.getSkills().addXp(Skills.FLETCHING, string.xp * (1 + Native950FletchingSkills15.bonus(p))); Native950PortableFletcher.extraExperience(p,string,string.xp); }
                    p.sendMessage("<col=00ffff>Crystal fletching: the knife magically strings your bow.</col>", true); // SKILLS15 fletching: Transcript:Crystal knife
                    spendCharges(p);
                }
            }
        }
        if (Native950SkillcapePerks.fletching(p) && ammunition(r) && random.getAsDouble() < 0.0075
                && Native950Skilling.giveItem(p, out.getId(), out.getAmount())) {
            if (r.xp > 0) { p.getSkills().addXp(Skills.FLETCHING, r.xp * (1 + Native950FletchingSkills15.bonus(p))); Native950PortableFletcher.extraExperience(p,r,r.xp); }
            p.sendMessage("Your fletching skillcape hones your skills, allowing you to spread your resources further to make an extra bundle of: "
                    + name(out.getId()), true);
        }
        Native950ConstructionFortBenefits.fletched(p, r); // SKILLS11P2 construction: Ranger's Workroom benefits
        Native950FletchingSkills15.produced(p, r); // SKILLS15 fletching: transcript lines, Fenshell knife save, Fletcher's Offerings sacrifice
    }
}
