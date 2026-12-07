package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.util.*;
import static com.rs.game.player.client.Native950DgRing.*;

/** Current saved passive tiers exercised inside actual generated floors and the native combat owner. */
public final class Native950DgRingCombatAcceptance {
    static int checks;static double roll;
    static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
    static boolean near(double a,double b){return Math.abs(a-b)<1e-8;}
    public static void main(String[] args){System.setProperty("dg.only","ringcombat");Native950DgPass2Acceptance.main(args);}
    static void tier(Player p,int role,int tier){byte[] b=initial();b[role+1]=(byte)tier;Native950FeatureState.put(p,TAG,b);}
    static void equip(Player p,int weapon,int off){p.getEquipment().getItems().clear();if(weapon>0)p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(weapon));if(off>0)p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(off));}
    static Native950MeleeCombat.Rolls rolls(){return new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return false;}public int damage(int maximum){return 0;}public double unit(){return roll;}};}
    static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b)throws Exception{
        Player p=a.player;Native950KingBlackDragonAcceptance.level(p,Skills.NECROMANCY,120);
        Native950DgFloor floor=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));
        Native950MeleeCombat c=w.nativeCombat();c.rollsForTest(rolls());
        check(active(p)&&p.getEquipment().getRingId()!=RING,"Generated floor activates purchased passives without wearing ring");
        int[] weapons={16757,16889,16867,27687,61313};int[] roles={TACTICIAN,BERSERKER,SNIPER,BLITZER,NECROLORD};
        for(int n=0;n<roles.length;n++){equip(p,weapons[n],-1);Native950MeleeCombat.Loadout gear=Native950MeleeCombat.loadout(p);
            for(int t=0;t<=10;t++){tier(p,roles[n],t);double expected=Math.min(1,.21+t*(n<3?.02:.05));check(near(Native950DgRingCombat.chance(p,gear,.21),expected),"Correct active accuracy role/tier "+roles[n]+":"+t);check(near(Native950DgRingCombat.chance(p,gear,.95),Math.min(1,.95+t*(n<3?.02:.05))),"Chance capped at100%");}
            tier(p,roles[(n+1)%roles.length],10);check(near(Native950DgRingCombat.chance(p,gear,.21),.21),"Unrelated accuracy role cannot boost style");
        }
        equip(p,9174,-1);tier(p,SNIPER,10);check(near(Native950DgRingCombat.chance(p,Native950MeleeCombat.loadout(p),.2),.2),"Sniper does not boost crossbows");
        for(int t=0;t<=10;t++){tier(p,DESPERADO,t);check(Native950DgRingCombat.rangedDamageLevel(p,99)==(t==0?99:99*(110+t)/100),"Desperado current level only "+t);
            tier(p,CONJURER,t);for(int base:new int[]{70,80,90,100})check(Native950DgRingCombat.conjureDuration(p,base)==base*(100+3*t)/100,"Conjurer four pact durations "+t+":"+base);
            tier(p,TANK,t);equip(p,16757,17341);check(Native950DgRingCombat.reduce(p,1000)==(t==0?1000:1000*(95-t)/100),"Tank shield reduction "+t);equip(p,16757,8850);check(Native950DgRingCombat.reduce(p,1000)==1000,"Tank never treats defender as shield");equip(p,16757,-1);check(Native950DgRingCombat.reduce(p,1000)==1000,"Tank requires physical shield");}
        NPC target=null;
        for(Native950DgLayout.Room r:floor.layout.rooms()){Native950DgFloor.RoomState rs=floor.rooms.get(r);floor.reveal(rs);if(!rs.alive.isEmpty()){target=rs.alive.get(0);break;}}
        check(target!=null,"Actual authored room guardian exists");NPC npc=target;
        a.move(Native950MeleeReach.contactTiles(npc,npc.getSize()).get(0));Native950DgPass2Acceptance.safe(p,1);npc.setHitpoints(10000);
        check(Native950DgRingCombat.target(p,npc,c),"Real registered floor target admitted");
        for(int n=0;n<roles.length;n++){
            equip(p,weapons[n],-1);p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(16607,100));
            p.getSkills().set(Skills.ATTACK,1);p.getSkills().set(Skills.RANGE,1);p.getSkills().set(Skills.MAGIC,1);p.getSkills().set(Skills.NECROMANCY,1);
            tier(p,roles[n],0);Native950MeleeCombat.Loadout gear=Native950MeleeCombat.loadout(p);Native950AbilityLoadout before=Native950AbilityLoadout.basic(p,gear,c.fighters.get(npc).profile,999);
            tier(p,roles[n],10);Native950AbilityLoadout after=Native950AbilityLoadout.basic(p,gear,c.fighters.get(npc).profile,999);
            check(before!=null&&after!=null&&before.chance<1&&near(after.chance,Math.min(1,before.chance+(n<3?.2:.5))),"Actual basic/ability loadout reads earned accuracy "+roles[n]);
        }
        for(int skill:new int[]{Skills.ATTACK,Skills.RANGE,Skills.MAGIC})p.getSkills().set(skill,99);p.getSkills().set(Skills.NECROMANCY,120);
        equip(p,16867,-1);p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(16607,100));Native950MeleeCombat.Loadout ranged=Native950MeleeCombat.loadout(p);
        tier(p,DESPERADO,0);Native950AbilityLoadout d0=Native950AbilityLoadout.basic(p,ranged,c.fighters.get(npc).profile,999);tier(p,DESPERADO,10);Native950AbilityLoadout d10=Native950AbilityLoadout.basic(p,ranged,c.fighters.get(npc).profile,999);
        check(d10.base>d0.base&&near(d10.chance,d0.chance)&&d10.critLevel==d0.critLevel,"Actual Desperado boosts damage but no accuracy/critical level");
        equip(p,16867,-1);p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(16607,100));tier(p,KEEN_EYE,10);roll=0;
        int base=c.fighters.get(npc).profile.defenceLevel;
        check(c.abilityHit(p,npc,1,false,Hit.HitLook.RANGE_DAMAGE,Native950CombatStyles.RANGED)>0,"Actual native ranged hit lands");
        check(Native950DgRingCombat.drained(npc)==Math.min(1,base-1),"Keen-eye direct hit applies one level");
        check(Native950CombatPrayer.npcDefenceLevel(npc,base)==Math.max(1,base-1),"Actual subsequent accuracy reads the drain");
        int old=Native950DgRingCombat.drained(npc);c.abilityDotHit(p,npc,1,false,Hit.HitLook.RANGE_DAMAGE,Native950CombatStyles.RANGED);check(Native950DgRingCombat.drained(npc)==old,"DoT cannot recursively drain defence");
        Native950DgRingCombat.onHit(p,npc,0,Native950CombatStyles.RANGED,c);check(Native950DgRingCombat.drained(npc)==old,"Zero damage cannot drain defence");
        tier(p,SOULWEAVER,10);equip(p,61313,61335);check(Native950NecromancyAbilityExpansion.souls(p)==0,"Fresh residual souls empty");roll=.10;
        c.abilityHit(p,npc,1,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);check(Native950NecromancyAbilityExpansion.souls(p)==0,"Soulweaver10% exact boundary fails");roll=.099;
        c.abilityHit(p,npc,1,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);check(Native950NecromancyAbilityExpansion.souls(p)==1,"Actual Necromancy hit adds residual soul");
        for(int i=0;i<8;i++)c.abilityHit(p,npc,1,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);
        check(Native950NecromancyAbilityExpansion.souls(p)==3,"Soulweaver obeys actual lantern soul cap");
        int soul=Native950NecromancyAbilityExpansion.souls(p);c.abilityDotHit(p,npc,1,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY);check(Native950NecromancyAbilityExpansion.souls(p)==soul,"Necromancy DoT does not generate recursive souls");
        tier(p,CONJURER,10);a.give(61176,1);check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Actual dungeon ectoplasm conjures skeleton");
        check(Native950Conjures.remaining(p,0)==96,"Actual70tick conjure lasts91 plus existing5tick materialisation");Native950Conjures.dismissAll(p);
        tier(p,BLAZER,10);equip(p,27687,-1);roll=.50;Native950DgRingCombat.onHit(p,npc,1,Native950CombatStyles.MAGIC,c);check(!Native950DgRingCombat.burning(p,npc),"Blazer50% exact boundary fails");roll=.499;
        c.abilityHit(p,npc,1,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC);check(Native950DgRingCombat.burning(p,npc),"Actual magic hit starts ring Combust");
        c.stop(p);npc.resetWalkSteps();int hp=npc.getHitpoints();Native950DgPass2Acceptance.safe(p,1);check(npc.getHitpoints()==hp,"No immediate Blazer damage");
        Native950DgPass2Acceptance.safe(p,9);check(hp-npc.getHitpoints()==250,"Five fixed500LP hits over10ticks");check(!Native950DgRingCombat.burning(p,npc),"Blazer expires after five hits");
        tier(p,BLAZER,10);roll=0;Native950DgRingCombat.onHit(p,npc,1,Native950CombatStyles.MAGIC,c);check(Native950DgRingCombat.burning(p,npc),"Second Blazer applies");Native950DgRingCombat.clearOn(p,npc);check(!Native950DgRingCombat.burning(p,npc),"Encounter DoT cleanse clears Blazer");
        p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canHit(com.rs.game.Entity n){return false;}});hp=npc.getHitpoints();check(Native950DgRingCombat.fixedHit(p,npc,c,50)==0&&npc.getHitpoints()==hp,"Controller veto preserves target HP");p.getControlerManager().removeControlerWithoutCheck();
        for(int mode=0;mode<7;mode++){
            final int m=mode;final WorldTile pos=new WorldTile(p),np=new WorldTile(npc);tier(p,BLAZER,10);final int before=npc.getHitpoints();
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canHit(com.rs.game.Entity n){
                if(m==0)p.setLocation(pos.transform(1,0,0));if(m==1)p.getControlerManager().removeControlerWithoutCheck();if(m==2)tier(p,BLAZER,1);
                if(m==3)npc.setLocation(np.transform(1,0,0));if(m==4)npc.setHitpoints(before-1);if(m==5)check(Native950DgRingCombat.fixedHit(p,npc,c,50)==0,"Nested DoT receipt rejected");if(m==6){byte[] unknown=initial();unknown[0]=99;Native950FeatureState.put(p,TAG,unknown);}return true;}});
            int applied=Native950DgRingCombat.fixedHit(p,npc,c,50);check(applied==(mode==5?50:0)&&npc.getHitpoints()==before-(mode==5?50:mode==4?1:0),"DoT callback identity/custody "+mode);
            p.getControlerManager().removeControlerWithoutCheck();p.setLocation(pos);npc.setLocation(np);
        }
        tier(p,BLAZER,10);equip(p,27687,-1);a.give(17780,100);Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);roll=.9;
        check(c.attack(p,npc)==null,"Real magic attack context for Combust");Native950ActionBar.command(p,new String[]{"1","Combust"});a.button(1430,66,1,-1,-1);Native950DgPass2Acceptance.safe(p,5);c.stop(p);
        check(Native950RangedMagicAbilityExpansion.ownBurning(p,npc)||Native950OffensiveAbilities.burning(p,npc),"Encrypted actionbar actually applies Combust");
        roll=0;Native950DgRingCombat.onHit(p,npc,1,Native950CombatStyles.MAGIC,c);check(!Native950DgRingCombat.burning(p,npc),"Stronger actual Combust prevents ring burn");Native950RangedMagicAbilityExpansion.clearDotsOn(p,npc);Native950OffensiveAbilities.clearDotsOn(p,npc);
        // The separate copied boss chamber must keep the generated floor's passive authority.
        Native950DgLayout.Room boss=floor.layout.boss(),parent=boss.parent();int dir=parent.dirTo(boss);floor.rooms.get(parent).revealed=true;floor.rooms.get(parent).cleared[dir]=true;
        Native950DgFloorAcceptance.standAt(a,floor,parent,dir);
        if(!floor.rooms.get(boss).revealed){WorldObject door=parent.door(dir)==Native950DgLayout.DOOR_KEY?Native950DgFloorAcceptance.frontObject(floor,parent,dir):Native950DgFloorAcceptance.doorObject(floor,parent,dir);Native950DgFloorAcceptance.click(a,door);}
        Native950DgFloorAcceptance.click(a,Native950DgFloorAcceptance.doorObject(floor,parent,dir));Native950DgPass2Acceptance.safe(p,4);
        Native950DgBossEncounter encounter=Native950BDungeoneeringFloorBosses.of(p);check(encounter!=null&&active(p)&&Native950DgRingCombat.target(p,encounter.npc,c),"Actual copied boss chamber retains passive authority");
        if(encounter.frozen!=null)encounter.frozen.ate=true;encounter.npc.setHitpoints(10000);tier(p,BLAZER,10);int bossHp=encounter.npc.getHitpoints();check(Native950DgRingCombat.fixedHit(p,encounter.npc,c,50)==50&&bossHp-encounter.npc.getHitpoints()==50,"Blazer fixed DoT passes actual boss damage pipeline");
        equip(p,16757,17341);tier(p,TANK,0);int plain=encounter.f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Ring acceptance").range(1000,1000).build()).lifePoints();tier(p,TANK,10);int reduced=encounter.f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Ring acceptance").range(1000,1000).build()).lifePoints();check(reduced==plain/10*85/100*10,"Actual boss hit receives15% Tank reduction");
        tier(p,BLAZER,10);roll=0;Native950DgRingCombat.onHit(p,encounter.npc,1,Native950CombatStyles.MAGIC,c);check(Native950DgRingCombat.burning(p,encounter.npc),"Actual boss has pending burn before exit");Native950DgTasksAcceptance.leave(a);check(!active(p)&&!Native950DgRingCombat.burning(p,encounter.npc),"Leaving actual floor retires the pending effect");
        tier(p,TANK,10);equip(p,16757,17341);check(Native950DgRingCombat.reduce(p,1000)==1000,"No tank reduction outside Daemonheim");
        tier(p,CONJURER,10);check(Native950DgRingCombat.conjureDuration(p,70)==70,"No conjure extension outside Daemonheim");
        Native950FeatureState.put(p,TAG,null);c.rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        System.out.println("PASS Native950DgRingCombatAcceptance: "+checks+" checks");
    }
}
