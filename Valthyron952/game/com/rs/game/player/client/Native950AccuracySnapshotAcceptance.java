package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Accepted casts retain attacker accuracy inputs while resolving each target's current defence. */
public final class Native950AccuracySnapshotAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static void equal(double expected,double actual,String why){check(Math.abs(expected-actual)<1e-12,why+" expected="+expected+" actual="+actual);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AccuracySnapshotAcceptance: "+checks+" elemental, equipment, task and per-target snapshot checks");System.exit(0);
    }
    private static Native950NpcCombatProfile profile(int weakness,int armour){return new Native950NpcCombatProfile(12353,1,99,50000,1,99,0,3,3,100,-1,-1,-1,0,0,"Accuracy snapshot fixture",true,true,true,0,armour,0,1,weakness,null);}
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread());
        NPC water=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),fire=NPC.createNative950(12353,new WorldTile(3258,3236,0),1),armoured=NPC.createNative950(12353,new WorldTile(3257,3235,0),1);
        NPC[] targets={water,fire,armoured};
        try{
            for(int skill:new int[]{Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
            c.attach(p);for(NPC n:targets){World.addNative950Npc(n);World.updateEntityRegion(n);c.register(n,profile(n==fire?4:2,n==armoured?20000:10000));n.setHitpoints(50000);}
            Native950Abilities.attach(p);Native950Abilities.bootstrap(p);
            for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_RING,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_SHIELD})p.getEquipment().getItems().set(slot,null);
            for(int rune:Native950Magic.RUNE_IDS)f.give(rune,10000);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);
            check(Native950Magic.setAutocast(p,14823),"Ice Barrage selection");Native950AbilityLoadout ice=c.abilityLoadout(p,water);
            check(ice!=null&&ice.spell.element==2,"accepted Ice snapshot owns water subtype");
            double chance=c.hitChance(p,water,ice),other=c.hitChance(p,fire,ice);
            check(chance>0&&chance<1,"fixture exposes uncapped damage potential");equal(other*9/7,chance,"matching Ice weakness uses90 versus70 affinity");
            check(c.hitChance(p,armoured,ice)<chance,"the captured cast still uses each target's own armour");
            check(ice.hitChance(water,profile(2,10000),50)>chance,"current target Defence drains affect captured accuracy");
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(51772));p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(51470));
            check(Native950Magic.setAutocast(p,14801),"Smoke selection after acceptance");
            equal(chance,c.hitChance(p,water,ice),"weapon, ring and spell switches cannot rewrite an accepted cast");
            Native950AbilityLoadout live=c.abilityLoadout(p,water);check(live!=null&&Math.abs(live.chance-chance)>1e-6,"a subsequent cast uses the changed loadout");
            equal(1,c.hitChance(p,armoured,ice.withIngenuity()),"Ingenuity remains attached across targets");
            check(ice.against(water).accuracySnapshot==ice.accuracySnapshot&&ice.withIngenuity().accuracySnapshot==ice.accuracySnapshot,"snapshot transforms preserve all outgoing accuracy inputs");
            slayer(p);
            f.drain();check(f.transport.terminalFailure()==null,"native snapshot fixture transport remains healthy");
        }finally{Native950Abilities.close(p);c.detach(p);c.clear();for(NPC n:targets)World.removeNative950Npc(n);}
    }}
    private static void slayer(Player p){
        p.getNative950Slayer().set(24,8464,40);p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(15492));
        Native950AccuracySnapshot.Slayer full=Native950AccuracySnapshot.Slayer.capture(p,Native950CombatStyles.MAGIC);
        equal(1.125,full.multiplier(941),"full helmet accuracy applies to assigned green dragon");equal(1,full.multiplier(1631),"primary Slayer entitlement never leaks to an unrelated secondary");
        p.getEquipment().getItems().set(Equipment.SLOT_HAT,null);p.getNative950Slayer().set(51,8464,40);
        equal(1.125,full.multiplier(941),"accepted Slayer task and worn helmet survive later changes");
        equal(1,Native950AccuracySnapshot.Slayer.capture(p,Native950CombatStyles.MAGIC).multiplier(941),"new cast reads current task and equipment");
        p.getNative950Slayer().set(24,8464,40);p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(13263));
        equal(1,Native950AccuracySnapshot.Slayer.capture(p,Native950CombatStyles.MAGIC).multiplier(941),"basic Slayer helmet never grants Magic accuracy");
        equal(1.125,Native950AccuracySnapshot.Slayer.capture(p,Native950CombatStyles.MELEE).multiplier(941),"basic Slayer helmet still grants Melee accuracy");
        p.getNative950Slayer().set(41,8464,40);p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(31091));
        Native950SlayerMasks.Mask mask=Native950SlayerMasks.byItem(31091);Native950SlayerMasks.write(p,mask,0,0);
        Native950AccuracySnapshot.Slayer captured=Native950AccuracySnapshot.Slayer.capture(p,Native950CombatStyles.MAGIC);
        equal(1.125,captured.multiplier(1604),"eligible mask supports its assigned family");
        Native950SlayerMasks.write(p,mask,mask.killsToUpgrade,0);equal(1.125,captured.multiplier(1604),"accepted mask entitlement is immutable");
        equal(1,Native950AccuracySnapshot.Slayer.capture(p,Native950CombatStyles.MAGIC).multiplier(1604),"unlocked mask no longer grants a new accuracy benefit");
    }
}
