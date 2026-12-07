package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Actual paired-cache equipment -> native stat variables -> encrypted packet transport. */
public final class Native950EquipmentCombatStatsAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950EquipmentCombatStatsAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950Abilities.attach(p);
        for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);f.level(Skills.NECROMANCY,120);
        for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
        Map<Integer,Integer> bare=Native950EquipmentCombatStats.snapshot(p);
        check(bare.get(711)==0&&bare.get(3596)==0,"empty armour and life bonuses are zero");
        check(bare.get(3563)==1212,"base99 Defence contributes1212 armour");
        for(int id:new int[]{712,713,714,11217})check(bare.get(id)==60,"unarmoured affinity60 in every style "+id);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(55540));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(55542));
        Map<Integer,Integer> necro=Native950EquipmentCombatStats.snapshot(p);
        check(necro.get(717)==37&&necro.get(718)==37,"both Necromancy hands use current enum6744 style37");
        check(necro.get(3561)==1902&&necro.get(3562)==1902,"both Necromancy hands use Necromancy120 accuracy instead of Attack99");
        check(necro.get(3531)>0,"paired Necromancy weapons publish ability damage");
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(55490));
        Map<Integer,Integer> power=Native950EquipmentCombatStats.snapshot(p);
        check(power.get(3531)==necro.get(3531)+52,"Rasial body35.6 bonus adds52 combined ability damage");
        check(power.get(11308)==0&&power.get(1037)>0&&power.get(1038)>0&&power.get(1039)>0,"Necromancy armour penalises the other three styles only");
        check(power.get(3596)==0,"power armour does not acquire a synthetic tank life bonus");
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(45543));
        Map<Integer,Integer> tank=Native950EquipmentCombatStats.snapshot(p);
        check(tank.get(711)>0&&tank.get(3596)>0,"current Rune torso publishes actual armour and tank life bonus");
        check(tank.get(11308)>0&&tank.get(1037)==0,"Rune armour penalises Necromancy and leaves melee accuracy intact");
        int[] legacy=p.getCombatDefinitions().getBonuses().clone();int hp=p.getHitpoints(),max=p.getMaxHitpoints();
        f.output.clear();Native950EquipmentStats.publish(p);f.drain();
        for(Map.Entry<Integer,Integer> e:tank.entrySet())check(p.getVarsManager().getValue(e.getKey())==e.getValue(),"published current combat stat "+e.getKey());
        check(!f.output.isEmpty()&&f.transport.terminalFailure()==null,"stats frames cross encrypted native transport");
        check(Arrays.equals(legacy,p.getCombatDefinitions().getBonuses()),"publishing leaves legacy bonuses untouched");
        check(p.getHitpoints()==hp&&p.getMaxHitpoints()==max,"publishing never alters actual health");
        p.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);Native950EquipmentStats.publish(p);f.drain();
        check(p.getVarsManager().getValue(711)==0&&p.getVarsManager().getValue(3596)==0&&p.getVarsManager().getValue(11308)==0,"removing armour clears all prior defensive and penalty values");
        handChanges(f);
        leechChanges(f);
        Native950Abilities.close(p);
    }}

    private static void handChanges(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
        p.getVarsManager().setVar(3532,99999);Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(3532)==0,"publishing combined ability damage clears stale off-hand contribution");
        check(p.getVarsManager().getValue(717)==7&&p.getVarsManager().getValue(718)==0,"unequipping Necromancy resets crushing main hand and absent off-hand types");
        check(p.getVarsManager().getValue(715)==247&&p.getVarsManager().getValue(716)==0&&p.getVarsManager().getValue(3562)==0,"bare Strength99 publishes247 hand damage and clears off-hand stats");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(45529));
        Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(717)==6&&p.getVarsManager().getValue(718)==6,"current rune scimitars replace both previous types with slashing");
        check(p.getVarsManager().getValue(715)==727&&p.getVarsManager().getValue(716)==727,"tier50 scimitars publish480 weapon plus247.5 skill before client off-hand halving");
        int[] kept=p.getCombatDefinitions().getBonuses().clone();Arrays.fill(p.getCombatDefinitions().getBonuses(),777);
        Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(715)==727&&p.getCombatDefinitions().getBonuses()[0]==777,"current hand readout neither consumes nor mutates arbitrary legacy bonuses");
        System.arraycopy(kept,0,p.getCombatDefinitions().getBonuses(),0,kept.length);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1205));Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(717)==5&&p.getVarsManager().getValue(715)==295,"bronze dagger switches to stabbing and its actual48 weapon damage");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(9185));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(25891));
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(9245,100));Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(717)==9&&p.getVarsManager().getValue(718)==9,"crossbows publish bolt type for both hands");
        check(p.getVarsManager().getValue(715)==727&&p.getVarsManager().getValue(716)==727,"tier80 Onyx bolts cap at each tier50 crossbow in hand display");
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(715)==247&&p.getVarsManager().getValue(716)==247,"removing ammunition clears its contribution from both hands");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(20171));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(715)==1934,"Zaryte chargebow includes its own tier80 arrow plus speed-scaled skill");
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,100));Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(715)==1214,"bronze arrows replace the chargebow arrow contribution instead of adding a second one");
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,null);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(25648));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(25660));
        check(Native950Magic.setAutocast(p,14800),"select current Fire Surge spell");Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(717)==4&&p.getVarsManager().getValue(718)==4,"wand and book use selected Fire spell type");
        check(p.getVarsManager().getValue(715)==535&&p.getVarsManager().getValue(716)==535,"tier30 magic hands publish288 spell plus247.5 Magic skill");
        check(Native950Magic.setAutocast(p,14738),"select current Air Strike spell");Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(717)==1&&p.getVarsManager().getValue(718)==1,"changing selected spell updates both elemental types");
        check(p.getVarsManager().getValue(715)==401&&p.getVarsManager().getValue(716)==401,"Air Strike scale cap16 limits both spell contributions");
        check(Native950Magic.setAutocast(p,14793),"select current Air Surge spell");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(715)==668&&p.getVarsManager().getValue(716)==0,"two-handed air staff follows authored spell and speed components and clears off-hand");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(55540));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(55542));Native950EquipmentStats.publish(p);
        check(p.getVarsManager().getValue(715)==1791&&p.getVarsManager().getValue(716)==1791,"Necromancy120 hand fields use1341 cache weapon plus450 speed-scaled skill");
        f.drain();check(f.transport.terminalFailure()==null,"all four styles and hand changes preserve native packet transport");
    }

    private static void leechChanges(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Prayer prayer=p.getPrayer();prayer.setPrayerBook(true);prayer.setPrayerpoints(990);p.setPrayerDelay(-1);
        for(int index:new int[]{13,Prayer.LEECH_NECROMANCY_ATTACK,Prayer.LEECH_NECROMANCY_STRENGTH}){
            prayer.switchPrayer(index,false);check(prayer.usingPrayer(1,index),"real curse activation "+index);
        }
        com.rs.game.npc.NPC n=com.rs.game.npc.NPC.createNative950(12353,new com.rs.game.WorldTile(p.getX()+1,p.getY(),p.getPlane()),1);
        for(int hit=0;hit<6;hit++)Native950CombatPrayer.outgoing(p,n,10,Native950CombatStyles.NECROMANCY,1000);
        check(prayer.nativeLeechBoost(Prayer.NECROMANCY_LEVEL)==3&&prayer.nativeLeechBoost(Prayer.NECROMANCY_DAMAGE)==6,"six admitted hits accumulate both Necromancy leeches to their caps");
        check(p.getVarsManager().getValue(3561)==2102,"leech accuracy immediately refreshes visible Necromancy hand skill bonus");
        prayer.switchPrayer(Prayer.LEECH_NECROMANCY_ATTACK,false);
        check(prayer.nativeLeechBoost(Prayer.NECROMANCY_LEVEL)==0&&prayer.nativeLeechBoost(Prayer.NECROMANCY_DAMAGE)==6,"disabling Necromancy Attack forfeits only its own accumulated boost");
        check(p.getVarsManager().getValue(3561)==1902,"disabling accuracy leech immediately clears its visible equipment bonus");
        prayer.switchPrayer(Prayer.LEECH_NECROMANCY_STRENGTH,false);
        check(prayer.nativeLeechBoost(Prayer.NECROMANCY_DAMAGE)==0&&Math.abs(Native950CombatPrayer.damageMultiplier(p,3)-1)<1e-9,"disabling damage leech clears its effect while protection remains active");
        prayer.switchPrayer(Prayer.LEECH_NECROMANCY_ATTACK,false);Native950CombatPrayer.outgoing(p,n,10,3,1000);prayer.setPrayerBook(false);
        check(prayer.nativeLeechBoost(Prayer.NECROMANCY_LEVEL)==0,"changing prayer books clears Necromancy leech accumulation");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        p.setPrayerDelay(-1);prayer.switchPrayer(19,false);check(prayer.usingPrayer(0,19),"activate Piety for visible equipment refresh");
        check(p.getVarsManager().getValue(3561)==1448&&p.getVarsManager().getValue(3563)==1448,"Piety immediately publishes Attack107 and Defence107 armour contributions");
        prayer.closeAllPrayers();check(p.getVarsManager().getValue(3561)==1212&&p.getVarsManager().getValue(3563)==1212,"closing prayers restores base99 equipment contributions");
        f.drain();check(f.transport.terminalFailure()==null,"prayer and equipment lifecycle frames remain healthy");
    }
}
