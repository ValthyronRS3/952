package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/** Current Wiki relic/perk composition through the real native meter and encrypted ability inputs. */
public final class Native950AdrenalineEffectsAcceptance {
    private static int checks;
    private static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);checks++;System.out.println("ok "+checks+" "+reason);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AdrenalineEffectsAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.HITPOINTS,Skills.DEFENCE,Skills.ATTACK,Skills.STRENGTH,Skills.INVENTION})f.level(skill,99);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC npc=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
        p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);combat.attach(p);
        combat.register(npc,new Native950NpcCombatProfile(12353,1,126,10000,1,1,0,10,3,3,-1,-1,-1,0,0,"Adrenaline target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false),true);
        p.setHitpoints(p.getMaxHitpoints());Native950Abilities.attach(p);Native950Abilities.bootstrap(p);
        p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
        Native950GameSettings.set(p,4107,0);relics(p,8);Native950Abilities.setAdrenaline(p,1000);
        check(Native950Abilities.basicAttack(p)&&Native950Abilities.adrenaline(p)==1090,"Heightened Senses retains an ordinary basic gain above100percent");
        ticks(f,3);relics(p,6,8);Native950Abilities.setAdrenaline(p,1000);
        check(Native950Abilities.basicAttack(p)&&Native950Abilities.adrenaline(p)==1100,"Fury basic reaches the110percent cap");
        Item armour=Native950InventionPerksAcceptance.augmented(Native950InventionPerksAcceptance.armourBase(),0,new int[]{Native950InventionPerks.IMPATIENT,4},new int[]{Native950InventionPerks.INVIGORATING,4});
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,armour);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);Native950ChargePack.close(p);
        Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        Native950InventionCombatPerks.random=new Random(){@Override public double nextDouble(){return 0;}};
        check(Native950InventionPerks.rank(p,Native950InventionPerks.INVIGORATING)==4,"fixture uses powered real augmented armour with Invigorating4");
        ticks(f,3);Native950Abilities.setAdrenaline(p,0);
        check(Native950Abilities.basicAttack(p)&&Native950Abilities.adrenaline(p)==156,"Invigorating multiplies90base+10Fury+30Impatient exactlyonce");
        ticks(f,3);Native950Abilities.setAdrenaline(p,0);click(f,"Anticipation");
        check(Native950Abilities.remaining(p)>0&&Native950Abilities.adrenaline(p)==130,"encrypted Anticipation receivesFury+Impatient but no basicattack-onlyInvigorating: cooldown="+Native950Abilities.remaining(p)+", meter="+Native950Abilities.adrenaline(p)+", animation="+Native950Abilities.animation(p)+", pendingTile="+p.getNextWorldTile());
        Native950Abilities.reset(p);Native950AbilityUnlocks.grant(p,"natural_instinct");check(combat.attack(p,npc)==null,"NaturalInstinct fixture acquires a real living PvM target");Native950Abilities.setAdrenaline(p,1000);click(f,"Natural Instinct");
        check(Native950DefensiveAbilities.adrenalineGain(p,100)==200,"encrypted Natural Instinct activates the real PvM gain effect");
        ticks(f,3);Native950Abilities.setAdrenaline(p,0);
        check(Native950Abilities.basicAttack(p)&&Native950Abilities.adrenaline(p)==312,"Natural Instinct doubles the complete156unit basicgain");
        ticks(f,3);Native950Abilities.setAdrenaline(p,0);click(f,"Anticipation");
        check(Native950Abilities.adrenaline(p)==260,"Natural Instinct doubles bothFuryandImpatient on an actual defensivebasic");
        Native950InventionCombatPerks.random=null;p.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);
        combat.stop(p);Native950Abilities.reset(p);relics(p,7,8);ticks(f,20);Native950Abilities.setAdrenaline(p,200);ticks(f,2);
        check(Native950Abilities.adrenaline(p)==250,"Persistent Rage generates exactlyfivepercent per two outofcombat ticks");
        int[] belt=Native950Toolbelt.snapshot(p),withBox=Arrays.copyOf(belt,belt.length+1);withBox[belt.length]=53443;Arrays.sort(withBox);Native950Toolbelt.restore(p,withBox);
        Native950Abilities.setAdrenaline(p,200);ticks(f,2);
        check(Native950Abilities.adrenaline(p)==250,"Puzzle Box does not double Persistent Rage gain");
        Native950Abilities.setAdrenaline(p,1080);ticks(f,2);
        check(Native950Abilities.adrenaline(p)==1100,"Persistent Rage plus PuzzleBox never exceeds HeightenedSenses cap");
        ticks(f,4);check(Native950Abilities.adrenaline(p)==1100,"capped passivegeneration remains stable");
        p.setHitpoints(100);Native950Abilities.setAdrenaline(p,200);click(f,"Regenerate");ticks(f,2);
        check(Native950Abilities.adrenaline(p)==50&&p.getHitpoints()==139&&Native950CombatGameplaySettings.regenerating(p),"manual Regenerate healswhilePersistentRagecontinueswithPuzzleBox");
        Native950CombatGameplaySettings.clearRegenerate(p);Native950Toolbelt.restore(p,belt);
        check(combat.attack(p,npc)==null,"second NaturalInstinct cast reacquires its target");Native950Abilities.setAdrenaline(p,1000);click(f,"Natural Instinct");combat.stop(p);ticks(f,20);Native950Abilities.setAdrenaline(p,200);ticks(f,2);
        check(Native950DefensiveAbilities.adrenalineGain(p,100)==200&&Native950Abilities.adrenaline(p)==250,"Persistent Rage is not doubled by stillactive NaturalInstinct");
        Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC);Native950Abilities.setAdrenaline(p,1100);
        check(Native950Abilities.adrenaline(p)==1000,"Classic specialenergy ignores HeightenedSenses extraadrenaline");
        Native950Abilities.setAdrenaline(p,200);ticks(f,2);check(Native950Abilities.adrenaline(p)==200,"Classic ignores PersistentRage");
        check(!Native950Abilities.basicAttack(p)&&Native950Abilities.adrenaline(p)==200,"Classic basicattackcannotgeneratefromperksorrelics");
        Native950Abilities.close(p);combat.detach(p);combat.clear();World.removeNative950Npc(npc);f.drain();check(f.transport.terminalFailure()==null,"all inputs preserve encryptednative transport");
    }finally{Native950InventionCombatPerks.random=null;}}
    private static void relics(Player p,int... powers){Native950ArchaeologyState.Relics r=new Native950ArchaeologyState.Relics();for(int i=0;i<powers.length;i++){r.unlocked|=1L<<powers[i];r.loadouts[0][i]=powers[i];}Native950ArchaeologyState.storeRelics(p,r);}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){Native950Abilities.tick(f.player);f.drain();}}
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
}
