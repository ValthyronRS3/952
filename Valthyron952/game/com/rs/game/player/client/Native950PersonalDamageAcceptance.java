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
import java.util.concurrent.TimeUnit;

/** Current maximum-hit/Soul Split/Haunted ordering on ordinary and scripted native targets. */
public final class Native950PersonalDamageAcceptance {
    private static int checks;
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950PersonalDamageAcceptance "+checks+" native cap, uncapped healing, Haunted order, spikes and execution checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,0,10,3,3,-1,-1,-1,0,0,"Damage order target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(990);
            p.getEquipment().getItems().set(3,new Item(1215));c.attach(p);c.register(n,profile,true);Native950Abilities.attach(p);
            p.getPrayer().setPrayerBook(true);p.getPrayer().setPrayerpoints(990);p.setPrayerDelay(0);p.getPrayer().switchPrayer(Native950CombatPrayer.SOUL_SPLIT,false);
            check(p.getPrayer().usingPrayer(1,Native950CombatPrayer.SOUL_SPLIT),"real Soul Split is active");
            check(c.attack(p,n)==null,"ordinary native encounter admitted");verify(p,c,n,"ordinary");
            c.stop(p);Native950BossFight fight=c.attachEncounter(n,profile,new Native950BossEncounter(){},null);
            check(c.attack(p,n)==null,"scripted native encounter admitted");verify(p,c,n,"boss");
            n.setHitpoints(50000);fight.setDefences(Native950BossDefences.builder().hardCap(100).build());p.setHitpoints(100);
            check(c.abilityHit(p,n,5000,true)==10,"boss-specific cap still resolves after personal damage");check(p.getHitpoints()>=187,"Soul Split retains uncapped damage under a boss hard cap");
            fight.setDefences(Native950BossDefences.NOTHING);n.setHitpoints(9000);
            check(c.executionHit(p,n,10000)==9000&&n.isDead(),"explicit100000LP Death Mark bypasses the ordinary hit cap");
            slayerCap(p,c);
            f.drain();check(f.transport.terminalFailure()==null,"damage/healing output preserves native encrypted transport");
        }finally{Native950TargetModifiers.clear(n);Native950NecromancyAbilityExpansion.resetNpc(n);c.detach(p);c.clear();Native950Abilities.close(p);World.removeNative950Npc(n);}
    }}
    private static void verify(Player p,Native950MeleeCombat c,NPC n,String label){
        for(int style=0;style<4;style++){
            n.setHitpoints(50000);p.setHitpoints(100);int actual=c.abilityHit(p,n,5000,true,Native950MeleeCombat.attackLook(style),style);
            check(actual==3000&&n.getHitpoints()==47000,label+" style"+style+" caps actual50000LP request to30000LP");
            check(p.getHitpoints()>=187&&p.getHitpoints()<=188,label+" style"+style+" heals from50000LP including carried fractionalLP");
        }
        Native950NecromancyAbilityExpansion.haunt(p,n,1000);Native950TargetModifiers.apply(n,Native950TargetModifiers.HEX_VULNERABILITY,"vulnerability",Native950TargetModifiers.Stat.DAMAGE_TAKEN,1.1,60000);
        p.setHitpoints(100);check(c.abilityHit(p,n,100,true)==120,label+" stores10Haunted before multiplying100byVulnerability:120not121");
        check(p.getHitpoints()==111,label+" Soul Split uses110personal damage without Haunted");
        check(c.abilityHit(p,n,2999,true)==3000,label+" late Vulnerability and Haunted cannot exceed30000LP");
        Native950TargetModifiers.clear(n);Native950NecromancyAbilityExpansion.resetNpc(n);p.setHitpoints(100);
        check(c.reactionHit(p,n,200,Hit.HitLook.REGULAR_DAMAGE)==200&&p.getHitpoints()==120,label+" armour-spike transaction heals Soul Split");
    }
    private static void slayerCap(Player p,Native950MeleeCombat c){
        c.stop(p);NPC n=NPC.createNative950(41,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(41,1,1,50000,1,1,0,10,3,3,-1,-1,-1,0,0,"On-task cap target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        p.getNative950Slayer().set(5,8461,5);p.getEquipment().getItems().set(0,new Item(15492));
        try{
            c.register(n,profile,true);
            for(int boss=0;boss<2;boss++){
                c.stop(p);if(boss==1)c.attachEncounter(n,profile,new Native950BossEncounter(){},null);
                check(c.attack(p,n)==null,"On-task target admitted "+boss);
                for(int style=0;style<3;style++){
                    n.setHitpoints(50000);p.setHitpoints(100);
                    check(c.abilityHit(p,n,5000,false,Native950MeleeCombat.attackLook(style),style)==3000,"Helmet hit caps only in final target resolution "+boss+":"+style);
                    check(p.getHitpoints()>=192&&p.getHitpoints()<=193,"Soul Split keeps53750LP helmet personal damage "+boss+":"+style);
                    n.setHitpoints(50000);
                    check(c.abilityHit(p,n,1000,false,Native950MeleeCombat.attackLook(style),style)==1075,"Secondary on-task helmet hit is boosted "+boss+":"+style);
                    check(c.abilityDotHit(p,n,1000,false,Native950MeleeCombat.attackLook(style),style)==1000,"Helmet never boosts bleed "+boss+":"+style);
                }
                check(c.abilityHit(p,n,1000,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.NECROMANCY)==1000,"No unearned Necromancy lens "+boss);
            }
        }finally{c.stop(p);Native950BossCombat.detach(n);World.removeNative950Npc(n);p.getEquipment().getItems().set(0,null);p.getNative950Slayer().clearTask();}
    }
}
