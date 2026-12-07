package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real cache classification and grouped primary reduction in ordinary NPC and boss damage paths. */
public final class Native950TankArmourAuthenticityAcceptance {
    private static final int[] SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_HANDS,Equipment.SLOT_FEET,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS};
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    private static void ratio(double actual,double expected,String why){check(Math.abs(actual-expected)<1e-10,why+" = "+actual);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950TankArmourAuthenticityAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run() {
        Native950TankArmour.verify();
        try(Native950ProductionUiAcceptance.Fixture fixture=new Native950ProductionUiAcceptance.Fixture()) {
            Player p=fixture.player;
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER,Skills.RANGE,Skills.MAGIC,28})fixture.level(skill,99);
            p.getPrayer().closeAllPrayers();clear(p);
            for(int[] set:new int[][]{{35159,35161,35163,35165,35167},{35174,35176,35178,35180,35182},{35189,35191,35193,35195,35197},{52260,52264,52268,52272,52278}}) {
                for(int i=0;i<5;i++)p.getEquipment().getItems().set(SLOTS[i],new Item(set[i]));
                ratio(Native950TankArmour.tankReduction(p),.09,"five tier90 tank pieces sum to9percent, set "+set[0]);
                ratio(Native950TankArmour.primaryMultiplier(p,0),.811,"Defence and tank armour share the primary sum");
                clear(p);
            }
            for(int[] witness:new int[][]{{1155,5},{26325,83},{26322,85},{22482,75},{55424,90}}) {
                equip(p,witness[0]);ratio(Native950TankArmour.tankReduction(p),witness[1]*.0002,"effective tank tier for item "+witness[0]);clear(p);
            }
            for(int id:new int[]{20159,28608,10551,55466,55468,37064,2412,1127,11832}) {
                // Known slots are used even for obsolete/nonwearable definitions to reject accidental injection.
                int slot=Native950CacheItems.definition(id).getEquipSlot();p.getEquipment().getItems().set(slot<0?Equipment.SLOT_CHEST:slot,new Item(id));
                ratio(Native950TankArmour.tankReduction(p),0,"power, hybrid, cape or obsolete item is not tank armour: "+id);clear(p);
            }
            p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(35165));ratio(Native950TankArmour.tankReduction(p),0,"item in wrong worn slot contributes no reduction");clear(p);
            Item exhausted=new Item(35159);exhausted.setChargesData(new ChargesData(35240,35159,35160,100000,0));p.getEquipment().getItems().set(Equipment.SLOT_HAT,exhausted);
            ratio(Native950TankArmour.tankReduction(p),0,"zero persisted charges disable armour before broken morph");clear(p);
            equip(p,1173);ratio(Native950TankArmour.shieldReduction(p),.005,"bronze shield uses cache tier5, not level1 requirement");clear(p);
            equip(p,25001);ratio(Native950TankArmour.shieldReduction(p),.07,"tier70 physical shield supplies7percent");clear(p);
            for(int id:new int[]{36160,36161,36162,11235}) {equip(p,id);ratio(Native950TankArmour.shieldReduction(p),0,"defender or current non-shield bow has no shield source: "+id);clear(p);}
            for(int i=0;i<5;i++)p.getEquipment().getItems().set(SLOTS[i],new Item(new int[]{35159,35161,35163,35165,35167}[i]));
            equip(p,25001);equip(p,1277);ratio(Native950TankArmour.primaryMultiplier(p,0),.741,"Defence99, tank90 set and shield70 produce25.9percent primary reduction");
            ratio(Native950TankArmour.primaryMultiplier(p,-1),1,"typeless damage bypasses all primary sources");
            damage(fixture);
        }
    }
    private static void damage(Native950ProductionUiAcceptance.Fixture fixture) {
        Player p=fixture.player;
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int damage){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try {
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);combat.attach(p);
            Native950BossFight fight=combat.attachEncounter(n,new Native950NpcCombatProfile(12353,1,126,10000,1,99,0,10,3,3,-1,-1,-1,0,0,"Tank mitigation target",false,false,false,3,1000,0,1,-1,new int[]{50,50,50,50},0,1,false),new Native950BossEncounter(){},null);
            for(int style=0;style<4;style++) {
                check(Native950DefensiveAbilities.ordinary(p,n,1000,style,false)==741,"ordinary typed damage uses grouped25.9percent reduction style "+style);
                Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.values()[style]).name("Primary reduction probe").range(10000,10000).accuracy(Native950BossAttack.Accuracy.ALWAYS).deflectable(false).build();
                p.setHitpoints(990);p.resetMasks();fight.hit(p,a);int loss=990-p.getHitpoints();check(Math.abs(loss-741)<=1,"boss typed damage matches ordinary primary reduction style "+style+", actual "+loss);
            }
            check(Native950DefensiveAbilities.ordinary(p,n,1000,-1,false)==1000,"ordinary typeless damage is unchanged by worn tank and shield");
            p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
            check(Native950DefensiveAbilities.ordinary(p,n,1000,0,false)==811,"removing shield immediately removes its7percent source");
            clear(p);check(Native950DefensiveAbilities.ordinary(p,n,1000,0,false)==901,"removing tank armour leaves only9.9percent base Defence");
            fixture.drain();check(fixture.transport.terminalFailure()==null,"native mitigation fixture keeps encrypted transport healthy");
        } finally {combat.detach(p);combat.clear();World.removeNative950Npc(n);Native950BossHitDisplay.clear();}
    }
    private static void equip(Player p,int id){p.getEquipment().getItems().set(Native950CacheItems.definition(id).getEquipSlot(),new Item(id));}
    private static void clear(Player p){for(int i=0;i<p.getEquipment().getItems().getItems().length;i++)p.getEquipment().getItems().set(i,null);}
}
