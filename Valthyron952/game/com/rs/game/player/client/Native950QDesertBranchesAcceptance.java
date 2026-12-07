package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.util.*;

/** Encrypted branch walkthrough, reusable after the genuinely completed introduction in the full quest acceptance. */
public final class Native950QDesertBranchesAcceptance {
    public static void main(String[] args){System.setProperty(com.rs.utils.Utils.TEST_CLOCK_PROPERTY,"true");Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.8));Native950QuestAcceptanceKit.main(args,"Desert Treasure branch component fixture",30,new WorldTile(3497,3477,0),k->{k.meetRequirements().setPrerequisitesComplete(29);k.stage(10,127|(7<<26));walkthrough(k);boundaries(k);k.check(Native950QuestHooks.failures().isEmpty(),"No quest hook failures "+Native950QuestHooks.failures());k.check(Native950BossHooks.failures().isEmpty(),"No combat hook failures "+Native950BossHooks.failures());});}
    static Native950QDesertTreasure q(){return Native950QDesertTreasure.module();}
    public static void walkthrough(Native950QuestAcceptanceKit k)throws Exception{
        k.check(q().ready(k.p())&&q().stage(k.p())==10,"Branch walkthrough begins after the mirrors");
        for(int s=0;s<Skills.SKILL_COUNT;s++)k.level(s,99);k.p().getCombatDefinitions().setAutoRetaliate(false);
        k.liveWorld(new WorldTile(2926,3551,0),new WorldTile(3497,3478,0),new WorldTile(3112,9690,0),new WorldTile(2851,3349,0),new WorldTile(3568,3401,0),new WorldTile(3310,2962,0),new WorldTile(3206,9379,0),new WorldTile(3323,9398,0),new WorldTile(3321,9355,0),new WorldTile(2835,3740,0),new WorldTile(2864,3755,0),new WorldTile(2838,3804,0),new WorldTile(2823,3812,1));
        blood(k);smoke(k);ice(k);k.relog();
        k.check(q().blood.finished(k.p())&&q().smoke.finished(k.p())&&q().ice.finished(k.p()),"Three authentic branch rewards survive save/relog");
    }
    static void blood(Native950QuestAcceptanceKit k)throws Exception{
        Native950QDesertBlood b=q().blood;NPC malak=k.npc(1920,3497,3478,0),ruantun=k.npc(1916,3112,9690,0),priest=k.npc(216,2851,3349,0);
        k.talk(malak,"I will kill Dessous.");k.check(b.state(k.p())==1,"Malak bargain accepted");k.relog();
        k.give(2355,1).talk(ruantun,"Desert Treasure").expectItem(4658,1).expectItem(2355,0);k.talk(priest,"Desert Treasure").expectItem(4659,1).expectItem(4658,0);
        int hp=k.p().getHitpoints();k.talk(malak).expectItem(4661,1).expectItem(4659,0);k.check(k.p().getHitpoints()==hp-5,"Malak takes exactly50LP blood");
        k.give(233,1).give(1550,1).give(2007,1).use(233,1550).expectItem(4668,1);k.use(2007,4661).expectItem(4665,1).use(4668,4665).expectItem(4667,1).expectItem(4668,0).expectItem(2007,0);
        WorldObject tomb=k.object(6437,3568,3401,0);k.equip(4151);k.use(4667,tomb).expectItem(4659,1).expectItem(4667,0);Native950QDesertBlood.Dessous a=b.fights.get(k.p());k.check(a!=null&&a.valid()&&a.n.getId()==1914,"Real completed blessed pot raises owned Dessous");a.died(a.f,k.p());k.check(b.state(k.p())==1,"Alive forged Dessous callback cannot advance");k.kill(a.n);k.check(b.state(k.p())==2,"Actual Dessous death persisted");k.relog();
        k.fill(0).talk(malak).expectItem(4670,1);k.check(b.finished(k.p()),"Malak exchanges empty pot for blood diamond even when backpack full");k.unfill().talk(malak).expectItem(4670,1);k.relog();
    }
    static void smoke(Native950QuestAcceptanceKit k)throws Exception{
        Native950QDesertSmoke s=q().smoke;k.give(4164,1).item(4164,"Wear");WorldObject well=k.object(36002,3310,2962,0);k.object(well,"Climb-down").tick(2);k.check(k.p().matches(new WorldTile(3206,9379,0)),"Actual smoke well descent");
        WorldObject chest=k.object(6420,3248,9364,0),gate=k.object(6451,3305,9375,0);k.object(chest,"Open").expectItem(4656,0);k.object(gate,"Open").expectMessage("locked");
        for(int i=0;i<4;i++)k.object(k.object(Native950QDesertSmoke.TORCH[i],Native950QDesertSmoke.TORCH_TILE[i].getX(),Native950QDesertSmoke.TORCH_TILE[i].getY(),0),"Light").expectVarbit(9484+i,1);
        k.object(chest,"Open").expectItem(4656,1);k.check(s.state(k.p())==1,"All four current torches allow actual key retrieval");k.relog().expectVarbit(9484,0);k.object(gate,"Open").tick(2);
        Native950QDesertSmoke.Run run=s.runs.get(k.p());k.check(run!=null&&run.actor!=null&&run.actor.valid(),"Real key and actual gate arrival spawn Fareed");Native950QDesertSmoke.Fareed a=run.actor;k.check(a.f.maxLifePoints()==26250,"Fareed current Wiki life points");
        // Attempting a real attack without ice gloves forces the weapon back into the backpack.
        combat(k,0);k.npc(a.n,"Attack");combat(k,3);k.expectNotWorn(4151);k.check(!a.n.isDead()&&s.state(k.p())==2,"Disarm alone never claims diamond");k.give(1580,1).item(1580,"Wear").equip(4151);k.kill(a.n);k.check(s.finished(k.p()),"Actual Fareed death completes smoke branch");k.expectItem(4672,1).relog();
    }
    static void ice(Native950QuestAcceptanceKit k)throws Exception{
        Native950QDesertIce i=q().ice;NPC child=k.npc(1934,2835,3740,0),dunstan=k.npc(1082,2926,3551,0);WorldObject gate=k.object(5043,2838,3739,0);
        k.object(gate,"Go-through").expectMessage("crying");k.give(1891,1).use(1891,child).expectItem(1891,0);child=k.npc(1933,2835,3740,0);k.talk(child,"Yes.");k.check(i.state(k.p())==2,"Sweet and accepted rescue promise");k.relog();k.object(gate,"Go-through").tick(2);k.check(k.p().getX()==2840,"Actual lower ice gate passage");
        WorldObject cave=k.object(6440,2868,3718,0);k.object(cave,"Enter").expectMessage("too much ice");
        int count=0;Set<NPC> used=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
        for(int attempt=0;attempt<100&&count<5;attempt++){NPC troll=null;for(NPC n:World.getNPCs())if(Native950QDesertIce.pathTroll(n)&&!n.isDead()&&!used.contains(n)){troll=n;break;}if(troll==null){used.clear();k.tick(2);continue;}used.add(troll);
            try{k.kill(troll);}catch(AssertionError blocked){if(blocked.getMessage()!=null&&blocked.getMessage().startsWith("No approach to NPC"))continue;throw blocked;}
            k.check(i.state(k.p())==3+count,"Actual path troll receipt "+(++count));int state=i.state(k.p());i.onNpcDeath(k.p(),troll);k.check(i.state(k.p())==state,"Same actual troll corpse cannot replay quest kill credit");}
        k.check(count==5,"Five reachable existing path trolls defeated without moving the NPCs");k.relog().expectVarbit(9502,5);k.object(cave,"Enter").tick(2);k.check(k.p().matches(new WorldTile(2873,3720,0)),"Actual cleared ice cave passage");
        k.at(2864,3753,0).tick(3);Native950QDesertIce.Run run=i.runs.get(k.p());k.check(run!=null&&run.kamil!=null&&run.kamil.valid(),"Walking into Kamil's area owns the actual boss");Native950QDesertIce.Kamil a=run.kamil;k.kill(a.n);k.check(i.state(k.p())==8,"Actual Kamil death is durable");k.relog();
        k.give(18788,1).give(2351,1).talk(dunstan,"Desert Treasure","Yes.").expectItem(3107,1).expectItem(18788,0).expectItem(2351,0);k.item(3107,"Wear");WorldObject ledge=k.object(6455,2838,3804,0);k.object(ledge,"Use").tick(2);k.check(k.p().getPlane()==2,"Actual lower ice ledge climbs onto ice path");
        WorldObject off=k.object(6456,2852,3809,2);k.object(off,"Step-off").tick(2);k.check(k.p().matches(new WorldTile(2855,3809,1)),"Actual upper ice ledge descends by gate");k.f.objectClick(k.object(6461,2853,3808,1),1,6461);k.tick(4);k.check(k.p().getX()==2852,"Actual summit gate crosses to parents");k.at(2827,3811,1).tick(3);
        run=i.runs.get(k.p());for(int index=0;index<2;index++){Native950QDesertIce.Block b=run.blocks[index];k.check(b!=null&&b.valid(),"Owned ice block "+index);k.npc(b.n,"Smash-ice");for(int tick=0;tick<300&&!b.n.isDead();tick++)combat(k,1);k.check(b.n.isDead(),"Actual Smash-ice destroys1000LP block");k.tick(2);}
        k.check(i.state(k.p())==11,"Both parent release receipts persist");k.tick(2);NPC father=run.parents[0];k.talk(father).tick(3);k.expectItem(4671,1);k.check(i.finished(k.p())&&k.p().getPlane()==0&&k.p().withinDistance(Native950QDesertIce.CHILD_TILE,3),"Actual family return hands over ice diamond");k.relog();
    }
    static void combat(Native950QuestAcceptanceKit k,int ticks){Native950MeleeCombat c=Native950World.getInstance().nativeCombat();c.attach(k.p());for(int tick=0;tick<ticks;tick++){k.p().setHitpoints(k.p().getMaxHitpoints());List<NPC>npcs=new ArrayList<>();for(NPC n:World.getNPCs())if(n!=null&&n.isNative950())npcs.add(n);k.f.worldTick(c::beforeMovement,()->{for(NPC n:npcs)if(!n.hasFinished())n.processNative950Movement();c.afterMovement();});for(NPC n:npcs)n.resetMasks();}k.tick(0);}
    static void boundaries(Native950QuestAcceptanceKit k)throws Exception{
        k.check(q().blood.finished(k.p())&&q().ice.finished(k.p())&&q().smoke.finished(k.p()),"Boundary fixture starts from real branch completions");
        NPC malak=k.npc(1920,3497,3478,0);k.clearBackpack().bank(4670,1).talk(malak).expectItem(4670,0);k.expectOwned(4670,1);k.check(!Native950Achievements.complete(k.p(),32),"Three diamonds alone never finish the quest");
    }
}
