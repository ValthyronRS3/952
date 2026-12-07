package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real encrypted activations: exactly one rune transaction before combat side effects. */
public final class Native950CombatRuneCostAcceptance {
    private static int checks;
    private static double unit;
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public boolean hits(double chance){return true;}
        public int damage(int max){return 0;}public double unit(){return unit;}public double round(){return 1;}
    };
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950CombatRuneCostAcceptance: "+checks+" real activation, channel, self-cast and atomic rune checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            for(int skill:new int[]{Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER,Skills.AGILITY})f.level(skill,99);
            c.attach(p);c.register(n,new Native950NpcCombatProfile(12353,1,99,50000,1,1,0,3,3,100,-1,-1,-1,0,0,"Rune payment fixture",true,true,true,0,0,0,1,-1,null));
            Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);Native950GameSettings.set(p,49438,1);
            Native950AbilityUnlocks.grant(p,"sunshine");Native950AbilityUnlocks.grant(p,"golden_touch");Native950AbilityUnlocks.grant(p,"magma_tempest");
            reset(f,c,n);Native950Magic.Spell blood=Native950Magic.selected(p);
            Native950CombatRuneCost.Bill captured=Native950CombatRuneCost.capture(p,blood);
            check(captured!=null,"capture a payable Blood Barrage bill");Native950Magic.setAutocast(p,14801);unit=0;
            check(captured.pay(p,ROLLS)&&f.amount(554)==95&&f.amount(565)==98,"captured bill retains five Fire and two Blood after spell selection changes");
            check(!captured.pay(p,ROLLS)&&f.amount(554)==95&&f.amount(565)==98,"captured payment cannot be replayed");
            reset(f,c,n);unit=.15;check(Native950CombatRuneCost.pay(p,blood,ROLLS)&&f.amount(554)==100&&f.amount(565)==100,"exact15-percent boundary is a valid no-debit cast");
            unit=Math.nextDown(.15);check(Native950CombatRuneCost.pay(p,blood,ROLLS)&&f.amount(554)==95&&f.amount(565)==98,"roll just below15-percent removes one exact bill");
            captured=Native950CombatRuneCost.capture(p,blood);p.getInventory().items.clear();unit=.9;
            check(captured!=null&&!captured.pay(p,ROLLS),"removing resources invalidates a captured bill even on a no-debit roll");

            reset(f,c,n);unit=0;click(f,"Runic Charge");
            check(Native950RangedMagicAbilityExpansion.effectTicks(p,"runic")==25&&f.amount(554)==95&&f.amount(565)==98,"weapon-based self ability pays one rune bill at actual encrypted activation");
            reset(f,c,n);unit=.15;click(f,"Sunshine");
            check(Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("Sunshine"))>0&&f.amount(554)==100,"Sunshine can pass the no-debit roll while requiring resources");
            reset(f,c,n);p.getInventory().items.clear();unit=.9;click(f,"Sunshine");
            check(Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("Sunshine"))==0&&Native950Abilities.adrenaline(p)==1000&&!Native950RangedMagicAbilityExpansion.insideSunshine(p),"missing runes refuse Sunshine before cooldown, adrenaline or zone state");
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);click(f,"Golden Touch");
            check(Native950RangedMagicAbilityExpansion.goldenTouch(p),"weapon-free Golden Touch remains rune-free");

            reset(f,c,n);unit=0;check(c.attack(p,n)==null,"targeted rune fixture admitted");
            use(f,c,n,Native950AbilityBook.byName("Impact"));
            check(n.getHitpoints()<50000&&f.amount(554)==95&&f.amount(565)==98,"targeted Impact pays exactly once across ability and combat owners");
            reset(f,c,n);unit=0;check(c.attack(p,n)==null,"channel rune fixture admitted");use(f,c,n,Native950AbilityBook.byName("Asphyxiate"));
            for(int t=0;t<8;t++)step(f,c,n,false);
            check(n.getHitpoints()<50000&&f.amount(554)==95&&f.amount(565)==98,"four-hit channel and Blood procs pay one cast bill");
            reset(f,c,n);unit=0;check(c.attack(p,n)==null,"manual basic rune fixture admitted");use(f,c,n,Native950AbilityBook.byRow(6,258));
            check(f.amount(554)==95&&f.amount(565)==98,"encrypted manual basic pays one bill before its delayed impact");
            reset(f,c,n);unit=0;Native950GameSettings.set(p,49438,0);Native950Abilities.setAdrenaline(p,0);check(c.attack(p,n)==null,"automatic basic rune fixture admitted");
            for(int t=0;t<10&&Native950Abilities.adrenaline(p)==0;t++)step(f,c,n,true);
            check(Native950Abilities.adrenaline(p)==90&&f.amount(554)==95&&f.amount(565)==98,"automatic basic uses the same one-bill transaction");Native950GameSettings.set(p,49438,1);

            reset(f,c,n);unit=0;check(c.attack(p,n)==null,"controller-veto rune fixture admitted");
            p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
            click(f,"Impact");for(int t=0;t<5;t++)step(f,c,n,true);
            check(f.amount(554)==100&&f.amount(565)==100&&n.getHitpoints()==50000&&Native950Abilities.adrenaline(p)==1000
                    &&Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("Impact"))==0,"vetoed debit preserves resources, damage, adrenaline and cooldown");
            p.getControlerManager().forceStop();Native950OffensiveAbilities.clearQueue(p);
            reset(f,c,n);unit=0;click(f,"Magma Tempest (Targeted)");
            // The tile-selection request itself is free; the real accepted tile owns the bill.
            check(f.amount(554)==100&&f.amount(565)==100,"ground targeting request does not debit runes");
            check(Native950RangedMagicAbilityExpansion.consumeTile(p,new WorldTile(n))&&f.amount(554)==95&&f.amount(565)==98,"accepted Magma tile pays exactly one rune bill");
            for(int t=0;t<17;t++)step(f,c,n,false);
            check(f.amount(554)==95&&f.amount(565)==98,"Magma field pulses never charge extra rune bills");
            f.drain();check(f.transport.terminalFailure()==null,"encrypted rune-payment transport remains healthy");
        }finally{p.getControlerManager().forceStop();Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
    private static void reset(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;c.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());n.setHitpoints(50000);n.resetMasks();
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        p.getInventory().items.clear();for(int rune:Native950Magic.RUNE_IDS)f.give(rune,100);
        Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);check(Native950Magic.setAutocast(p,14822),"select Blood Barrage");Native950Abilities.setAdrenaline(p,1000);
    }
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void use(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a){click(f,a.kind==0?"magic basic attack":a.name);check(Native950OffensiveAbilities.pendingAbility(f.player)==a,"encrypted input queues "+a.name);for(int t=0;t<12&&Native950OffensiveAbilities.pending(f.player);t++)step(f,c,n,true);check(!Native950OffensiveAbilities.pending(f.player),"combat commits "+a.name);}
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,boolean combat){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();if(combat)c.afterMovement();else Native950AbilityExpansion.tick(f.player,c,ROLLS);f.drain();}
}
