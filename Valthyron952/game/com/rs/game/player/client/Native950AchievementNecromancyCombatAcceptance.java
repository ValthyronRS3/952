package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementNecromancyCombatAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}};
    private static void reflect()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;f.level(Skills.NECROMANCY,120);f.level(Skills.DEFENCE,99);f.level(Skills.HITPOINTS,99);p.setHitpoints(990);
            Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);c.attach(p);Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            try{
                Native950AbilityUnlocks.grant(p,"necro_talent_greater_shield");for(int id=55337;id<=55340;id++)f.give(id,100);
                for(int mode:new int[]{0,2,1}){
                    Native950AbilityUnlocks.setCounter(p,"necro_bone_shield",0);Native950Abilities.reset(p);p.getEquipment().getItems().set(5,mode==0?new Item(1171):null);
                    if(mode!=0){Native950ActionBar.command(p,new String[]{"1",mode==1?"Lesser Bone Shield":"Greater Bone Shield"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950NecromancyAbilityExpansion.boneShieldTier(p)>0,"Actual incantation enabled "+mode);}
                    Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);Native950ActionBar.command(p,new String[]{"1","Reflect"});f.nativeButton(1430,66,-1,-1);f.drain();
                    check(Native950DefensiveAbilities.effectRemaining(p,7)>0,"Actual Reflect accepted "+mode);
                    check(Native950Achievements.complete(p,3393)==(mode==1),"Only Lesser Bone Shield Reflect awards "+mode);
                }
                Native950FeatureState.capture(p).commit(p);Native950Achievements.refresh(p);check(Native950Achievements.complete(p,3393),"Reflect achievement survives restore");
            }finally{Native950Abilities.close(p);c.detach(p);c.clear();}
        }
    }
    private static NPC npc(Native950MeleeCombat c,int x,int y){
        NPC n=NPC.createNative950(12353,new WorldTile(x,y,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,1,30,3,63,-1,-1,-1,0,0,"Bloat target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        c.attachEncounter(n,profile,new Native950BossEncounter(){},null);return n;
    }
    private static void bloat()throws Exception{
        for(int neighbors=1;neighbors<=2;neighbors++)try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;for(int skill:new int[]{Skills.NECROMANCY,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,99);p.setHitpoints(990);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);World.updateEntityRegion(p);
            p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));
            Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);c.attach(p);NPC primary=npc(c,3258,3235),one=npc(c,3258,3236),two=neighbors==2?npc(c,3257,3235):null;
            try{
                Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950Abilities.setAdrenaline(p,1000);Native950ActionBar.command(p,new String[]{"1","Bloat"});check(c.attack(p,primary)==null,"Bloat target acquired");f.nativeButton(1430,66,-1,-1);f.drain();
                for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++){Native950Abilities.tick(p);c.beforeMovement();c.afterMovement();f.drain();}
                check(Native950NecromancyAbilityExpansion.bloatActive(p,primary),"Actual cast applies Bloat");check(!Native950Achievements.complete(p,3397),"Initial Bloat does not award death spread");
                primary.setHitpoints(50);check(c.executionHit(p,primary,50)==50&&primary.isDead(),"Actual native combat death");
                Native950NecromancyAbilityExpansion.tick(p,c,ROLLS);
                check(Native950NecromancyAbilityExpansion.bloatActive(p,one)&&(two==null||Native950NecromancyAbilityExpansion.bloatActive(p,two)),"Actual death spreads Bloat to nearby admitted targets");
                check(Native950Achievements.complete(p,3397)==(neighbors==2),"Two newly Bloated targets required");
                Native950FeatureState.capture(p).commit(p);Native950Achievements.refresh(p);check(Native950Achievements.complete(p,3397)==(neighbors==2),"Spread outcome persists");
            }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(primary);World.removeNative950Npc(one);if(two!=null)World.removeNative950Npc(two);}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{reflect();bloat();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Necromancy combat achievements, "+checks+" actual casts, deaths, mode and save checks");System.exit(0);
    }
}
