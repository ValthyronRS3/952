package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11 agility: Agility experience modifiers from the current RS3 wiki ("Agility" #Useful equipment and the item
 * pages), applied at the Agility award calls of the native courses and shortcuts.
 *
 * <ul>
 * <li><b>Nimble outfit</b> ("Nimble outfit" #Outfit benefits): "Each piece equipped provides a 1% experience boost to
 *     Agility. When all five pieces are worn there is an additional 1% set bonus which gives a total experience boost
 *     of 6%." "Silverhawk boots can be used instead of the nimble boots ... as they will also contribute to the set
 *     bonus."</li>
 * <li><b>Brawling gloves (Agility)</b>: "When worn, players receive a 50% experience boost to Agility. Most experience
 *     modifiers stack multiplicatively with the gloves"; "The gloves last 439 uses on any Agility obstacle." The charge
 *     count is kept on each exact pair; the former player-wide count is migrated once. At zero the pair crumbles.</li>
 * </ul>
 * The Collector's insignia uses the shared per-item charge model through Agility lap awards. Not applied here: Silverhawk feathers, the
 * auras and Double XP. The shared brawling helper applies the earned tier-4 Infernal Puzzle Box bonus.
 */
public final class Native950AgilityBoosts {
    private Native950AgilityBoosts() { }

    /** Nimble headwear, chestpiece, legwear, gloves, boots (dumps/items.txt, cache 2721). */
    static final int[] NIMBLE = { 36894, 36893, 36892, 36891, 36890 };
    /** Silverhawk boots (all five ids named "Silverhawk boots"). */
    static final int[] SILVERHAWK_BOOTS = { 30920, 30921, 30922, 30923, 30924 };
    static final int BRAWLING_GLOVES_AGILITY = 13849;
    static final int BRAWLING_CHARGES = 439;

    static boolean worn(Player p, int slot, int... ids) {
        if (p == null || p.getEquipment() == null) return false;
        Item item = p.getEquipment().getItem(slot);
        if (item == null) return false;
        for (int id : ids) if (item.getId() == id) return true;
        return false;
    }

    /** Nimble outfit multiplier: +1% per worn piece, +1% more for all five (6%). */
    static double nimble(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        int pieces = 0;
        if (worn(p, Equipment.SLOT_HAT, NIMBLE[0])) pieces++;
        if (worn(p, Equipment.SLOT_CHEST, NIMBLE[1])) pieces++;
        if (worn(p, Equipment.SLOT_LEGS, NIMBLE[2])) pieces++;
        if (worn(p, Equipment.SLOT_HANDS, NIMBLE[3])) pieces++;
        if (worn(p, Equipment.SLOT_FEET, NIMBLE[4]) || (worn(p, Equipment.SLOT_FEET, SILVERHAWK_BOOTS)
                && Native950SkillingOutfitHistory.wasOwned(p, NIMBLE[4]))) pieces++;
        return 1 + 0.01 * (pieces == 5 ? 6 : pieces);
    }

    static boolean brawling(Player p) { return worn(p, Equipment.SLOT_HANDS, BRAWLING_GLOVES_AGILITY); }

    /** Imports the former player-wide spent count once into the exact worn pair. Explicit item charges win. */
    static void migrate(Player p){
        if(p==null||p.getEquipment()==null)return;Item glove=p.getEquipment().getItem(Equipment.SLOT_HANDS);
        if(glove==null||glove.getId()!=BRAWLING_GLOVES_AGILITY||Native950ProductionGloves.left(glove)<1)return;
        int used=Native950AgilityProgress.laps(p,Native950AgilityProgress.BRAWLING_USES);if(used<=0)return;
        Native950AgilityProgress.set(p,Native950AgilityProgress.BRAWLING_USES,0);
        if(glove.getCharges()!=0)return;
        int remaining=Math.max(0,BRAWLING_CHARGES-used);
        if(remaining==0)p.getEquipment().getItems().set(Equipment.SLOT_HANDS,null);
        else{Item next=Native950ItemState.copy(glove);next.setCharges(remaining);next.generateUUID();p.getEquipment().getItems().set(Equipment.SLOT_HANDS,next);}
        p.getEquipment().refresh(Equipment.SLOT_HANDS);p.getAppearence().generateAppearenceData();
    }
    /** Preview without spending a charge. */
    public static double experience(Player p,double base){migrate(p);return base*nimble(p)*Native950ProductionGloves.multiplier(p,Skills.AGILITY);}
    /** One actual XP drop consumes one charge on the exact pair before applying its bonus. */
    public static double award(Player p,double base){if(p==null||base<=0)return 0;migrate(p);return Native950ProductionGloves.award(p,Skills.AGILITY,base*nimble(p));}
    static void useGloveCharge(Player p){migrate(p);Native950ProductionGloves.consume(p,Skills.AGILITY,1);}
    public static int gloveUsesLeft(Player p){migrate(p);Item glove=p==null?null:p.getEquipment().getItem(Equipment.SLOT_HANDS);return glove!=null&&glove.getId()==BRAWLING_GLOVES_AGILITY?Native950ProductionGloves.left(glove):0;}
    /** Anachronia awards obstacle, section and island completion separately (one/two/three charges). */
    static double course(Player p,Native950AgilityCourses.Obstacle row,double total){
        if(row.course!=Native950AgilityCourses.ANACHRONIA||total<=row.xp)return award(p,total);
        double rest=total-row.xp,section=Native950AgilityAnachronia.sectionReward(p,Native950AgilityAnachronia.section(row.stage)); // SKILLS15 agility: insignia-boosted section drop
        double awarded=award(p,row.xp);awarded+=award(p,Math.min(rest,section));
        if(rest>section)awarded+=award(p,rest-section);return awarded;
    }
}
