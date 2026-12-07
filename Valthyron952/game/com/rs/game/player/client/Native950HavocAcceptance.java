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
import java.util.concurrent.TimeUnit;

/** Real equipment transactions and encrypted melee ultimates against current Herald of Chaos rules. */
public final class Native950HavocAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950HavocAcceptance: "+checks+" native equipment, ultimate, refund, duration and lifecycle checks");System.exit(0);
    }
    private static void run(){Native950HavocArmour.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.HITPOINTS,Skills.DEFENCE,Skills.ATTACK,Skills.STRENGTH,Skills.RANGE,Skills.INVENTION})f.level(skill,99);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC npc=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);combat.attach(p);
            combat.register(npc,new Native950NpcCombatProfile(12353,1,126,10000,1,1,0,10,3,3,-1,-1,-1,0,0,"Havoc target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false),true);
            Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,4107,0);relic(p,false);
            reset(p,combat,npc,4);Native950Abilities.setAdrenaline(p,1300);
            check(Native950Abilities.adrenaline(p)==1200,"four legitimate pieces and a melee weapon allow120% maximum adrenaline");
            relic(p,true);Native950Abilities.setAdrenaline(p,1400);
            check(Native950Abilities.adrenaline(p)==1300,"Heightened Senses stacks with the four-piece set to130%");
            f.give(841,1);int wield=-1;String[] options=Native950CacheItems.definition(841).inventoryOptions;
            for(int i=0;i<options.length;i++)if("Wield".equals(options[i]))wield=i+1;
            check(wield>0,"shortbow exposes its authored wield action");f.run(2);Native950Abilities.setAdrenaline(p,1300);f.button(841,wield);f.drain();
            check(p.getEquipment().getWeaponId()==841&&Native950Abilities.adrenaline(p)==1100,"encrypted weapon switch immediately removes the melee-only cap and clamps the meter");
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1307));Native950CombatPreferences.equipmentChanged(p,false);
            Native950Abilities.setAdrenaline(p,1300);p.getEquipment().getItems().set(Equipment.SLOT_FEET,null);Native950CombatPreferences.equipmentChanged(p,false);
            check(Native950Abilities.adrenaline(p)==1100,"removing the fourth piece clamps even while a melee weapon remains equipped");
            relic(p,false);reset(p,combat,npc,4);Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
            p.getEquipment().getItems().set(Equipment.SLOT_CHEST,Native950InventionPerksAcceptance.augmented(53378,0));
            p.getEquipment().getItems().set(Equipment.SLOT_LEGS,Native950InventionPerksAcceptance.augmented(53381,0));
            check(Native950HavocArmour.pieces(p)==4,"legitimate powered augmented body and legs retain the set");
            Native950Abilities.setAdrenaline(p,1200);Native950ChargePack.close(p);Native950FeatureState.put(p,8,new Native950ChargePack.Balance(true,0).encode());ticks(f,1);
            check(Native950HavocArmour.pieces(p)==2&&Native950Abilities.adrenaline(p)==1000,"depleted augmentation removes both pieces and clamps the real meter");
            p.getEquipment().getItems().set(Equipment.SLOT_CHEST,new Item(53434));p.getEquipment().getItems().set(Equipment.SLOT_LEGS,new Item(53436));
            check(Native950HavocArmour.pieces(p)==2,"literal forged augmented IDs cannot supply set membership");
            for(int pieces:new int[]{2,3}){
                reset(p,combat,npc,pieces);check(combat.attack(p,npc)==null,"Berserk duration encounter");Native950Abilities.setAdrenaline(p,1000);click(f,"Berserk");
                int duration=pieces==3?43:33;
                check(Native950OffensiveAbilities.berserk(p)==duration,"encrypted Berserk duration is "+duration+" ticks with "+pieces+" pieces");
                check(Native950Abilities.adrenaline(p)==0&&Native950HavocArmour.remaining(p)==30,"first melee ultimate starts the30-tick refund without an instant gain");
                check(Native950BuffBar.shown(p,Native950BuffBar.HAVOC)==30,"accepted ultimate publishes the verified Havoc status46213");
                ticks(f,29);check(Native950Abilities.adrenaline(p)==145&&Native950HavocArmour.remaining(p)==1,"29 actual ticks refund exactly14.5%");
                ticks(f,1);check(Native950Abilities.adrenaline(p)==150&&Native950HavocArmour.remaining(p)==0&&Native950BuffBar.shown(p,Native950BuffBar.HAVOC)<0,"thirtieth tick completes15% and removes the authored status");
                ticks(f,duration-31);check(Native950OffensiveAbilities.berserk(p)==1,"Berserk remains active one tick before exact expiry");
                ticks(f,1);check(Native950OffensiveAbilities.berserk(p)==0,"Berserk expires at its sourced boundary");
            }
            reset(p,combat,npc,2);check(combat.attack(p,npc)==null,"Natural Instinct refund encounter");Native950AbilityUnlocks.grant(p,"natural_instinct");Native950Abilities.setAdrenaline(p,1000);click(f,"Natural Instinct");
            check(Native950DefensiveAbilities.adrenalineGain(p,100)==200&&Native950HavocArmour.remaining(p)==0,"Natural Instinct is active but its non-melee ultimate does not trigger Havoc");
            ticks(f,3);Native950Abilities.setAdrenaline(p,1000);click(f,"Berserk");ticks(f,1);
            check(Native950Abilities.adrenaline(p)==5,"Natural Instinct does not double Havoc's0.5% per tick");
            ticks(f,2);Native950Abilities.setAdrenaline(p,1000);int hp=npc.getHitpoints();click(f,"Overpower");
            check(Native950OffensiveAbilities.pendingAbility(p)==Native950AbilityBook.byName("Overpower"),"encrypted second ultimate queues against the real NPC");
            Native950Abilities.tick(p);combat.beforeMovement();combat.afterMovement();f.drain();
            check(npc.getHitpoints()<hp&&!Native950OffensiveAbilities.pending(p),"second ultimate resolves real damage");
            check(Native950Abilities.adrenaline(p)==600&&Native950HavocArmour.remaining(p)==0,"Overpower spends60%, consumes Havoc and refunds20% once despite Natural Instinct");
            check(Native950BuffBar.shown(p,Native950BuffBar.HAVOC)<0,"second ultimate clears the consumed Havoc icon");ticks(f,3);
            check(Native950Abilities.adrenaline(p)==600,"consumed Havoc cannot continue its old periodic refund");
            reset(p,combat,npc,2);Native950Abilities.setAdrenaline(p,1000);click(f,"Berserk");Native950Abilities.reset(p);ticks(f,2);
            check(Native950HavocArmour.remaining(p)==0&&Native950Abilities.adrenaline(p)==0&&Native950BuffBar.shown(p,Native950BuffBar.HAVOC)<0,"combat reset clears both timed refund and native status");
            Native950Abilities.setAdrenaline(p,1000);click(f,"Berserk");Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC);ticks(f,1);
            check(Native950HavocArmour.remaining(p)==0&&Native950BuffBar.shown(p,Native950BuffBar.HAVOC)<0,"Classic transition removes the EoC armour status");
            Native950Abilities.close(p);ticks(f,2);check(Native950HavocArmour.remaining(p)==0,"closed session cannot generate a stale refund");
            f.drain();check(f.transport.terminalFailure()==null,"encrypted input transport remains healthy");
        }finally{Native950Abilities.close(p);combat.detach(p);combat.clear();World.removeNative950Npc(npc);}
    }}
    private static void reset(Player p,Native950MeleeCombat combat,NPC npc,int count){
        combat.stop(p);Native950Abilities.reset(p);p.resetMasks();p.setHitpoints(p.getMaxHitpoints());npc.setHitpoints(10000);npc.resetMasks();
        int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_FEET},ids={53375,53378,53381,53384};
        for(int i=0;i<slots.length;i++)p.getEquipment().getItems().set(slots[i],i<count?new Item(ids[i]):null);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1307));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
        Native950CombatPreferences.equipmentChanged(p,false);
    }
    private static void relic(Player p,boolean enabled){Native950ArchaeologyState.Relics r=new Native950ArchaeologyState.Relics();if(enabled){r.unlocked=1L<<8;r.loadouts[0][0]=8;}Native950ArchaeologyState.storeRelics(p,r);}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){Native950Abilities.tick(f.player);f.drain();}}
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
}
