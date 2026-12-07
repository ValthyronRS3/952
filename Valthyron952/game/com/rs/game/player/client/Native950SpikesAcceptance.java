package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Disposable950 actors exercising actual NPC attack routing, inventory use, damage units and kill credit. */
public final class Native950SpikesAcceptance {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native armour spikes: "+checks+" checks;950 variants, exact LP conversion/procs, native attempt routing, resource/range/equipment gates, burst cap, dodge and lethal XP ledger.");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;double[] unit={.5};int[] credit={0,0};
        Native950MeleeCombat.Rolls rolls=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return unit[0];}public double round(){return 1;}};
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),rolls,new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}public void kill(Player p,NPC n,int hp,int damage,int style){credit[0]+=damage;credit[1]=style;}});
        List<NPC> actors=new ArrayList<>();NPC n=add(c,actors,3258,3235);c.attach(p);Native950Abilities.attach(p);
        try{
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,99);f.level(Skills.SMITHING,110);p.setHitpoints(990);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);World.updateEntityRegion(p);
            p.getEquipment().getItems().set(3,new Item(1215));p.getEquipment().getItems().set(4,new Item(45543));p.getEquipment().getItems().set(7,new Item(1089));Native950SmithingSpikes.verify();
            f.level(Skills.SMITHING,90);equip(p,47071,10);int hp=n.getHitpoints();attempt(c,n,p,Native950CombatStyles.MAGIC,true);check(hp-n.getHitpoints()==9,"Smithing90 regular spike deals90LP/9engine, correcting the prior900LP bug");check(amount(p)==9,"One blocked incoming attack consumes one spike");
            attempt(c,n,p,0,true);check(n.getHitpoints()==hp-9&&amount(p)==9,"Same tick repeated hit cannot consume or proc twice");c.tick++;attempt(c,n,p,0,true);check(amount(p)==9,"One tick is still inside spike cooldown");c.tick++;attempt(c,n,p,0,true);check(amount(p)==8&&n.getHitpoints()==hp-18,"Second tick boundary allows next activation");
            for(int id:new int[]{47071,47872,52938,52939,57389,57390})for(boolean proc:new boolean[]{false,true}){
                Native950SmithingSpikes.reset(p);equip(p,id,5);f.level(Skills.SMITHING,110);unit[0]=proc?.05:.5;hp=n.getHitpoints();attempt(c,n,p,0,true);
                int expected=Native950CombatUnits.engine(Native950SmithingSpikes.lifePoints(id,110,1,proc),1);check(hp-n.getHitpoints()==expected,"Exact native variant/proc damage "+id+" proc="+proc);check(amount(p)==4,"Exactly one actual variant consumed "+id);
            }
            for(int off:new int[]{8844,11283}){p.getEquipment().getItems().set(5,new Item(off));Native950SmithingSpikes.reset(p);equip(p,57389,5);unit[0]=.05;hp=n.getHitpoints();attempt(c,n,p,0,true);check(hp-n.getHitpoints()==(off==8844?226:302),"Primal proc floors once inLP before engine conversion with defender/shield");}p.getEquipment().getItems().set(5,null);
            Native950SmithingSpikes.reset(p);equip(p,47872,5);f.level(Skills.SMITHING,98);hp=n.getHitpoints();attempt(c,n,p,0,true);check(amount(p)==5&&n.getHitpoints()==hp,"Insufficient Smithing cannot use carried alloy spikes");f.level(Skills.SMITHING,110);
            for(int slot:new int[]{3,4,7}){Item prior=p.getEquipment().getItem(slot);p.getEquipment().getItems().set(slot,slot==3?new Item(52934):null);Native950SmithingSpikes.reset(p);attempt(c,n,p,0,true);check(amount(p)==5,"Missing melee armour or broken melee weapon prevents spike use, slot"+slot);p.getEquipment().getItems().set(slot,prior);}
            p.getEquipment().getItems().set(4,new Item(1127));attempt(c,n,p,0,true);check(amount(p)==5,"Obsolete conversion-only platebody cannot satisfy melee armour");p.getEquipment().getItems().set(4,new Item(45543));
            n.setLocation(new WorldTile(3255,3235,0));World.updateEntityRegion(n);Native950SmithingSpikes.reset(p);equip(p,47071,5);attempt(c,n,p,0,true);check(amount(p)==5,"Regular spikes do not reach distant melee attackers");
            equip(p,47872,5);unit[0]=.5;attempt(c,n,p,2,true);check(amount(p)==5,"Alloy extended range requires incoming melee style");hp=n.getHitpoints();attempt(c,n,p,0,true);check(amount(p)==4&&hp-n.getHitpoints()==11,"Alloy reaches a distant melee attack without multiplying damage units");n.setLocation(new WorldTile(3258,3235,0));World.updateEntityRegion(n);
            Native950SmithingSpikes.reset(p);equip(p,47071,5);hp=n.getHitpoints();attempt(c,n,p,2,false);c.damage(n,p,0,Hit.HitLook.POISON_DAMAGE,false);check(amount(p)==5&&hp==n.getHitpoints(),"Passive magical and poison damage do not trigger spikes");
            f.level(Skills.SMITHING,90);Native950NecromancyAbilityExpansion.self(p,Native950NecromancyAbilityExpansion.ability(107));unit[0]=0;p.resetMasks();hp=n.getHitpoints();c.scriptedNpcHit(n,p,10,0,false,Hit.HitLook.MELEE_DAMAGE,true,true);check(hp-n.getHitpoints()==9&&amount(p)==4,"Dodged real melee attack still triggers attack-based spikes");boolean dodged=false;for(Hit h:p.getNextHits())dodged|=Native950BossHitDisplay.kind(h)==Native950BossHitDisplay.Kind.DODGED;check(dodged,"Attempt followed the actual native dodge path");Native950NecromancyAbilityExpansion.reset(p);unit[0]=.5;
            Native950SmithingSpikes.reset(p);equip(p,47071,20);for(int i=0;i<9;i++){NPC other=add(c,actors,3258,3235);hp=other.getHitpoints();attempt(c,other,p,0,true);check(hp-other.getHitpoints()==(i<8?9:0),"Two-tick burst admits at most eight different attackers, index"+i);}check(amount(p)==12,"Eight-target burst consumes exactly eight spikes");
            Native950SmithingSpikes.reset(p);equip(p,47071,2);NPC last=add(c,actors,3258,3235);last.setHitpoints(9);attempt(c,last,p,0,true);check(last.isDead()&&credit[0]==9&&credit[1]==Native950CombatStyles.MELEE,"A spike-only kill retires the creature and credits exact melee damage once");
        }finally{Native950SmithingSpikes.reset(p);c.detach(p);c.clear();Native950Abilities.close(p);for(NPC actor:actors)World.removeNative950Npc(actor);}
    }}
    private static NPC add(Native950MeleeCombat c,List<NPC> actors,int x,int y){NPC n=NPC.createNative950(12353,new WorldTile(x,y,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);c.register(n);n.setHitpoints(50000);actors.add(n);return n;}
    private static void equip(Player p,int id,int count){p.getEquipment().getItems().set(13,new Item(id,count));}
    private static int amount(Player p){Item item=p.getEquipment().getItem(13);return item==null?0:item.getAmount();}
    private static void attempt(Native950MeleeCombat c,NPC n,Player p,int style,boolean strike){c.scriptedNpcHit(n,p,0,style,false,Native950MeleeCombat.attackLook(style),strike);}
}
