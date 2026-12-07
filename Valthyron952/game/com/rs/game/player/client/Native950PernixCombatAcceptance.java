package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual ranged casts through ordinary/boss damage, stored ammunition and strict HP boundary. */
public final class Native950PernixCombatAcceptance {
    private static int checks;
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public boolean hits(double chance){return true;}
        public int damage(int maximum){return 0;}public double unit(){return .5;}public double round(){return 1;}
    };
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950PernixCombatAcceptance: "+checks+" exact quiver identities, native basic/ability/boss impacts, stored-ammo and health-boundary checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.RANGE,Skills.DEFENCE,Skills.HITPOINTS,Skills.ATTACK,Skills.PRAYER})f.level(skill,99);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        Native950NpcCombatProfile profile=new Native950NpcCombatProfile(12353,1,126,50000,1,1,0,10,3,3,-1,-1,-1,0,0,"Quiver target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false);
        try{
            c.attach(p);c.register(n,profile,true);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);
            for(int id:new int[]{52532,52580,52581,52582,52583,52584,52585,52586}){
                prepare(p,c,n,id,10000);
                check(Math.abs(Native950PernixCombat.maxWindowBonus(p,n,Native950CombatStyles.RANGED,110)-4.4)<1e-9,"Exact functional quiver "+id);
                check(Native950PernixCombat.maxWindowBonus(p,n,Native950CombatStyles.MAGIC,110)==0,"Quiver does not boost Magic "+id);
                n.setHitpoints(12500);check(Native950PernixCombat.maxWindowBonus(p,n,Native950CombatStyles.RANGED,110)==0,"Exact25% has no bonus "+id);
                n.setHitpoints(12499);check(Native950PernixCombat.maxWindowBonus(p,n,Native950CombatStyles.RANGED,110)>0,"First engine unit below25% "+id);
            }
            prepare(p,c,n,52495,10000);check(Native950PernixCombat.maxWindowBonus(p,n,1,110)==0,"Unbound tradeable quiver cannot supply a passive");
            prepare(p,c,n,52532,10000);p.getEquipment().getItems().get(13).setAmount(2);check(Native950PernixCombat.maxWindowBonus(p,n,1,110)==0,"Stacked forged equipment cannot supply passive");
            verify(f,c,n,"ordinary");c.stop(p);c.attachEncounter(n,profile,new Native950BossEncounter(){},null);verify(f,c,n,"boss");
            f.drain();check(f.transport.terminalFailure()==null,"Native encrypted output remains valid");
        }finally{c.detach(p);c.clear();Native950Abilities.close(p);World.removeNative950Npc(n);}
    }}
    private static void verify(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,String mode){
        for(String ability:new String[]{null,"Ranged","Piercing Shot"}){
            int ordinary=attack(f,c,n,-1,10000,ability),boosted=attack(f,c,n,52532,10000,ability),boundary=attack(f,c,n,52532,12500,ability);
            check(boosted>ordinary,mode+" "+ability+" actual damage increases only below quarter");
            check(boundary==ordinary,mode+" "+ability+"25% has identical original damage");
        }
    }
    private static int attack(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,int quiver,int hp,String ability){
        Player p=f.player;prepare(p,c,n,quiver,hp);
        if(ability!=null){Native950AbilityBook.Ability row="Ranged".equals(ability)?Native950AbilityBook.byRow(5,100):Native950AbilityBook.byName(ability);
            Native950ActionBar.command(p,new String[]{"1","Ranged".equals(ability)?"ranged basic attack":row.name});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==row,"Encrypted requested row "+row.name);}
        for(int tick=0;tick<12&&n.getHitpoints()==hp;tick++){p.resetMasks();n.resetMasks();Native950Abilities.tick(p);c.beforeMovement();c.afterMovement();f.drain();}
        int dealt=hp-n.getHitpoints();check(dealt>0,"Actual hit landed "+ability);c.cease(p);return dealt;
    }
    private static void prepare(Player p,Native950MeleeCombat c,NPC n,int quiver,int hp){
        c.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);n.setHitpoints(hp);n.resetMasks();
        for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++)p.getEquipment().getItems().set(slot,null);
        p.getEquipment().getItems().set(3,new Item(9185));p.getEquipment().getItems().set(13,quiver<0?new Item(9244,10000):Native950PernixQuiver.copyWith(new Item(quiver),new Native950PernixQuiver.Data(9244,10000,-1,0,0)));
        Native950Abilities.setAdrenaline(p,1000);if(quiver!=52495)check(c.attack(p,n)==null,"Quiver encounter admitted");
    }
}
