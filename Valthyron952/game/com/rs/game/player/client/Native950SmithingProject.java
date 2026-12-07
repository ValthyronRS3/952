package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * A live view of one unfinished smithing item (47068) in the backpack.
 *
 * <p>SKILLS11: the project now lives on the item itself ({@link Native950SmithingUnfinished}), so it can be banked and
 * survives logout exactly like retail (RS3 wiki "Unfinished smithing item"). This class decodes the item into the
 * roster row it stands for (product, bar, required progress, station) and writes heat/progress back with {@link #save}.
 * The earlier session-only counter in temporary attributes is gone.
 */
public final class Native950SmithingProject {
    /** Bounds mirror the roster: the largest admitted row is the primal burial set at 10,560 progress. */
    static final int MAX_PROGRESS=100000,MAX_HEAT=5000;
    final int productId,bar,required,upgrade,station,level,slot;
    /** Total experience of the project: param 2697 plus the burial set's 5% (Burial equipment). */
    final double totalXp;
    final Item item;
    int progress,heat,maximumHeat;boolean cape;
    private Native950SmithingProject(Native950SmithingAssets.Row row,Item item,int slot,double setBonus){
        productId=row.id;bar=row.bar;required=row.progress;upgrade=row.upgrade;station=row.station;level=row.level;
        // SKILLS11P2: Solemn Smith I-V add 1% each to complete burial sets (Artisans' Workshop Reward Shop).
        totalXp=row.set?row.xp*(1.05+setBonus):row.xp;this.item=item;this.slot=slot;
        progress=Math.min(required,Native950SmithingUnfinished.progress(item));heat=Native950SmithingUnfinished.heat(item);cape=Native950SmithingUnfinished.capeBonus(item);
    }
    public int productId(){return productId;}
    public int progress(){return progress;}
    public int required(){return required;}
    public int heat(){return heat;}
    public int maximumHeat(){return maximumHeat;}
    public int slot(){return slot;}
    public int heatPercent(){return maximumHeat<1?0:(int)Math.min(100L,Math.max(0L,heat*100L/maximumHeat));}
    public int progressPercent(){return (int)Math.min(100L,Math.max(0L,progress*100L/required));}
    static int firemaking(Player p){return Math.max(1,p.getSkills().getLevel(Skills.FIREMAKING));}
    static int smithing(Player p){return Math.max(1,p.getSkills().getLevel(Skills.SMITHING));}
    /** Recomputes the cap for the player's current levels; retail lowers a live project's cap when a boost lapses. */
    void refreshCap(Player p){
        maximumHeat=Math.max(1,Math.min(MAX_HEAT,Native950SmithingMetals.maximumHeat(bar,smithing(p),firemaking(p))));
        if(heat>maximumHeat)heat=maximumHeat;
    }
    int unbonusedCap(Player p){return Native950SmithingMetals.unbonusedHeatCap(smithing(p),firemaking(p));}
    /**
     * Experience is paid per strike in proportion to the progress made (Smithing "Experience and progress values": "Upon
     * each strike 10 heat is lost and experience is gained. The amount of experience gained is uniform throughout the
     * process"). Tenths are floored on the cumulative schedule, so the strikes of a project always sum to its exact total.
     */
    static double xpBetween(double total,int required,int from,int to){
        long tenths=Math.round(total*10);from=Math.max(0,Math.min(required,from));to=Math.max(from,Math.min(required,to));
        return (tenths*to/required-tenths*from/required)/10.0;
    }
    double xpRemaining(){return xpBetween(totalXp,required,progress,required);}
    /** Writes heat, progress and the cape flag back onto the item. */
    void save(Player p){
        Native950SmithingUnfinished.update(item,heat,progress,cape);
        if(p!=null&&p.getInventory()!=null&&p.getInventory().getItem(slot)==item)p.getInventory().refresh(slot);
    }
    /** The project an unfinished item stands for, with its cap computed for the player's levels; null when unknown. */
    static Native950SmithingProject view(Player p,Item item){
        if(!Native950SmithingUnfinished.marked(item))return null;
        Native950SmithingAssets.Row row=Native950Smithing.row(Native950SmithingUnfinished.product(item));if(row==null)return null;
        int slot=-1;if(p!=null&&p.getInventory()!=null)for(int i=0;i<28;i++)if(p.getInventory().getItem(i)==item)slot=i;
        Native950SmithingProject project=new Native950SmithingProject(row,item,slot,p==null?0:Native950SmithingWorkshop.burialSetBonus(p));if(p!=null)project.refreshCap(p);return project;
    }
    /** The first unfinished item in the backpack ("the one that is first in the backpack will be worked on"). */
    static Native950SmithingProject of(Player p){return of(p,0);}
    /** As {@link #of(Player)}, limited to one station kind (0 = any): burial projects need a burial anvil/forge. */
    static Native950SmithingProject of(Player p,int station){
        int slot=Native950SmithingUnfinished.first(p,product->{Native950SmithingAssets.Row row=Native950Smithing.row(product);return row!=null&&(station==0||row.station==station);});
        return slot<0?null:view(p,p.getInventory().getItem(slot));
    }
    /** The heat a freshly begun item receives: full at a forge, otherwise full only past the metal's full-heat level (Heat). */
    static int initialHeat(Player p,int bar,boolean forge){
        int cap=Math.max(1,Math.min(MAX_HEAT,Native950SmithingMetals.maximumHeat(bar,smithing(p),firemaking(p))));
        return forge||Native950SmithingMetals.startsAtFullHeat(bar,smithing(p))?cap:0;
    }
}
