package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;

/**
 * Reheating the first unfinished smithing item in the backpack at a forge. RS3 wiki Heat "Heating": heat per tick is
 * 50 + floor(Smithing/2 + Firemaking/2), which refills the un-bonused cap in exactly six ticks, scaled by
 * 1.5x and 3x at the metal's 33%/66% faster-heating levels so the refill takes four and then two ticks
 * (Smithing: "Refilling from 0-100% heat takes 6 ticks ... decreases to 4 ticks and then 2 ticks").
 * With a +50/+100 material bonus the rate is the bonused cap divided by that tick count (rounded up), so a
 * refill still takes exactly 6/4/2 ticks rather than the 7 the flat 50 + floor(S/2 + F/2) rate would need.
 * SKILLS11: the heat is written onto the item (47068), and a worn Smithing cape arms its "+5 base progress" perk.
 */
public final class Native950SmithingReheat extends Action {
    private final com.rs.game.WorldObject forge;
    private final int station;
    private int ticks;
    Native950SmithingReheat(com.rs.game.WorldObject forge,int station){
        if(forge==null)throw new IllegalArgumentException("Invalid950 reheat");
        this.forge=forge;this.station=station;
    }
    private Native950SmithingProject project(Player p){return Native950SmithingProject.of(p,station);}
    @Override public boolean start(Player p){
        Native950SmithingProject project=project(p);
        if(!Native950Smithing.forgeInReach(p,forge)||project==null)return false;
        if(project.heat>=project.maximumHeat){p.sendMessage("Your unfinished "+Native950Production.name(project.productId).toLowerCase(java.util.Locale.ROOT)+" is already at full heat.");return false;}
        p.setNextFaceWorldTile(forge);setActionDelay(p,0);return true;
    }
    @Override public boolean process(Player p){
        return Native950Production.Recipe.ready(p)&&Native950Smithing.forgeInReach(p,forge)&&project(p)!=null&&ticks<=32;
    }
    @Override public int processWithDelay(Player p){
        if(!process(p))return -1;
        Native950SmithingProject project=project(p);
        ticks++;
        int previousHeat=project.heat;
        project.heat=Math.min(project.maximumHeat,project.heat
                +Native950SmithingMetals.heatPerTick(project.bar,Native950SmithingProject.smithing(p),Native950SmithingProject.firemaking(p)));
        Native950AchievementSmithing.heated(p,project,previousHeat,false);
        // Smithing cape perk: "whenever reheating an unfinished smithing item, the next strike generates +5 base progress".
        if(Native950SmithingBoosts.capePerk(p))project.cape=true;
        project.save(p);
        p.setNextAnimation(new Animation(24976));
        p.getNextHitBars().removeIf(b->b instanceof Native950SmithingGauge);
        p.getNextHitBars().add(Native950SmithingGauge.heat(project.heatPercent()));
        p.getNextHitBars().add(Native950SmithingGauge.progress(project.progressPercent()));
        if(project.heat>=project.maximumHeat){
            p.sendMessage("Your unfinished "+Native950Production.name(project.productId).toLowerCase(java.util.Locale.ROOT)+" is back at full heat. Use an anvil.");
            return -1;
        }
        return 0;
    }
    /** Ticks spent heating, for the acceptance programs. */
    public int ticks(){return ticks;}
    @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
}
