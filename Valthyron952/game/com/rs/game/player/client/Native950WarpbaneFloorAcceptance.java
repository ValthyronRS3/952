package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.Collections;

/** NECROFEATURES: Warpbane (+12% vs creatures of Daemonheim, ruinous weapons in both hands) on an actual generated floor,
 * through the real native ability-hit pipeline. Also Soul Spring per actual Necromancy hit. */
public final class Native950WarpbaneFloorAcceptance {
    static int checks;static double roll=1;
    static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
    public static void main(String[] args){System.setProperty("dg.only","warpbane");Native950DgPass2Acceptance.main(args);}
    static void equip(Player p,int main,int off){p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,main>0?new Item(main):null);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,off>0?new Item(off):null);}
    static Native950MeleeCombat.Rolls rolls(){return new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return m;}public double unit(){return roll;}};}
    static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b)throws Exception{
        Player p=a.player;Native950KingBlackDragonAcceptance.level(p,Skills.NECROMANCY,120);
        Native950DgFloor floor=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));
        Native950MeleeCombat c=w.nativeCombat();c.rollsForTest(rolls());
        Native950FeatureState.put(p,Native950DgRing.TAG,null); // no Daemonheim ring passives in this comparison
        NPC npc=null;
        for(Native950DgLayout.Room r:floor.layout.rooms()){Native950DgFloor.RoomState rs=floor.rooms.get(r);floor.reveal(rs);if(!rs.alive.isEmpty()){npc=rs.alive.get(0);break;}}
        check(npc!=null,"Actual authored room guardian exists");
        a.move(Native950MeleeReach.contactTiles(npc,npc.getSize()).get(0));Native950DgPass2Acceptance.safe(p,1);
        check(Native950Warpbane.daemonheim(p,npc),"Floor guardian is a creature of Daemonheim");
        equip(p,61464,61466);check(Native950Warpbane.outgoingMultiplier(p,npc,false)==1.12,"Ruinous pair: 12% against the floor creature");
        check(Native950Warpbane.outgoingMultiplier(p,npc,true)==1,"Damage over time unchanged");
        int with=hit(c,p,npc),plainWith;
        equip(p,61464,13744);plainWith=hit(c,p,npc);
        System.out.println("WARPBANE ruinousPair="+with+" ruinousGuardOnly="+plainWith);
        check(plainWith>0&&with>plainWith&&Math.abs(with-plainWith*1.12)<=2,"Actual Necromancy ability hit is 12% higher with both ruinous hands ("+with+" vs "+plainWith+")");
        // Soul Spring: one landed Necromancy hit, 5% boundary.
        equip(p,61464,61466);p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(56771));
        Native950NecromancyAbilityExpansion.takeSouls(p);roll=.05;hit(c,p,npc);check(Native950NecromancyAbilityExpansion.souls(p)==0,"Soul Spring 5% exact boundary fails");
        roll=.049;hit(c,p,npc);check(Native950NecromancyAbilityExpansion.souls(p)==1,"Soul Spring adds a residual soul on an actual hit");
        c.abilityDotHit(p,npc,100,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);check(Native950NecromancyAbilityExpansion.souls(p)==1,"No Soul Spring from damage over time");
        roll=1;p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
        Native950DgTasksAcceptance.leave(a);
        check(!Native950Warpbane.daemonheim(p,npc)&&Native950Warpbane.outgoingMultiplier(p,npc,false)==1,"No Warpbane after leaving the floor");
        c.rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        System.out.println("PASS Native950WarpbaneFloorAcceptance: "+checks+" checks");
    }
    private static int hit(Native950MeleeCombat c,Player p,NPC npc){npc.setHitpoints(100000);return c.abilityHit(p,npc,1000,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);}
}
