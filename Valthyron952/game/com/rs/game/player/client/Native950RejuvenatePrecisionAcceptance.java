package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual encrypted activation and sixteen pulses: floor modern LP before engine-unit carry. */
public final class Native950RejuvenatePrecisionAcceptance {
    private static int checks;
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950RejuvenatePrecisionAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);
        Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        try{scenario(f,99,0,247);scenario(f,73,0,182);scenario(f,99,4,222);scenario(f,73,4,164);check(f.transport.terminalFailure()==null,"healing packets preserve native transport");}finally{Native950Abilities.close(p);}
    }}
    private static void scenario(Native950ProductionUiAcceptance.Fixture f,int level,int rank,int pulseLP){
        Player p=f.player;Native950Abilities.reset(p);for(int slot=0;slot<19;slot++)p.getEquipment().getItems().set(slot,null);f.level(Skills.HITPOINTS,level);p.getEquipment().setEquipmentHpIncrease(0);
        if(rank>0){Item body=Native950InventionPerksAcceptance.augmented(Native950InventionPerksAcceptance.armourBase(),0,new int[]{Native950InventionPerks.BRIEF_RESPITE,rank});p.getEquipment().getItems().set(Native950EquipmentTypes.resolve(body.getId()).slot,body);Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());}
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));p.setHitpoints(100);Native950Abilities.setAdrenaline(p,1000);
        check(p.getMaxHitpoints()==level*10&&Native950InventionPerks.rank(p,Native950InventionPerks.BRIEF_RESPITE)==rank,"real maximum and charged Brief Respite rank "+level+"/"+rank);
        f.input.beginTick();Native950ActionBar.command(p,new String[]{"1","Rejuvenate"});f.nativeButton(1430,66,-1,-1);f.drain();
        check(Native950DefensiveAbilities.effectRemaining(p,11)>0,"actual Rejuvenate starts "+level+"/"+rank);
        for(int pulse=1;pulse<=16;pulse++){if(pulse>1){World.currentTime++;Native950Abilities.tick(p);f.drain();}check(p.getHitpoints()==100+pulse*pulseLP/10,"level "+level+" rank "+rank+" pulse "+pulse+" carries only floored modern LP");}
        World.currentTime++;Native950Abilities.tick(p);check(p.getHitpoints()==100+16*pulseLP/10&&Native950DefensiveAbilities.effectRemaining(p,11)==0,"no seventeenth pulse "+level+"/"+rank);
    }
}
