package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.concurrent.TimeUnit;

/** Exact current staff families, captured rune bills and actual encrypted combat activations. */
public final class Native950StaffRuneSavingAcceptance {
    private static int checks,draws;private static double fallback=.5;
    private static final ArrayDeque<Double> units=new ArrayDeque<>();
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public boolean hits(double chance){return true;}
        public int damage(int max){return 0;}public double unit(){draws++;return units.isEmpty()?fallback:units.removeFirst();}public double round(){return 1;}
    };
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950StaffRuneSavingAcceptance: "+checks+" exact equipment, payment and encrypted-cast checks");System.exit(0);
    }
    private static void run(){Native950StaffRuneSaving.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            for(int skill:new int[]{Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER,Skills.INVENTION})f.level(skill,99);
            c.attach(p);c.register(n,new Native950NpcCombatProfile(12353,1,99,50000,1,1,0,3,3,100,-1,-1,-1,0,0,"Rune saver fixture",true,true,true,0,0,0,1,-1,null));
            Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);Native950GameSettings.set(p,49438,1);
            reset(f,c,n);equipment(f);transactions(f,c,n);activations(f,c,n);
            f.drain();check(f.transport.terminalFailure()==null,"native rune-saving transport remains healthy");
        }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
    private static void equipment(Native950ProductionUiAcceptance.Fixture f){Player p=f.player;
        for(int id:new int[]{15486,22207,22209,22211,22213,34155}){weapon(p,new Item(id));check(Native950StaffRuneSaving.chance(p)==.125,"current base saver on exact staff"+id);}
        Item charged=darkness(1);weapon(p,charged);check(Native950StaffRuneSaving.chance(p)==.125,"one remaining genuine Darkness charge is active");
        weapon(p,darkness(0));check(Native950StaffRuneSaving.chance(p)==0,"depleted Darkness cannot grant the passive");
        weapon(p,darkness(60001));check(Native950StaffRuneSaving.chance(p)==0,"malformed charges above the maximum fail native item-state validation");
        Item forged=darkness(10);forged.setChargesData(new ChargesData(34155,34155,34153,1,1));weapon(p,forged);check(Native950StaffRuneSaving.chance(p)==0,"forged maximum charge provenance is rejected");
        for(int id:new int[]{15502,36628,36630,34153,1381,36627,36629}){weapon(p,new Item(id));check(Native950StaffRuneSaving.chance(p)==0,"lent, unpowered, unrelated or uninitialised staff"+id+" cannot save");}
        weapon(p,new Item(15486,2));check(Native950StaffRuneSaving.chance(p)==0,"stacked staff is not eligible");
        weapon(p,null);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(15486));check(Native950StaffRuneSaving.chance(p)==0,"offhand-forced staff is not eligible");p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        for(int base:new int[]{15486,34155}){
            Item augmented=Native950InventionPerksAcceptance.augmented(base,0);weapon(p,augmented);
            Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
            check(Native950StaffRuneSaving.chance(p)==.125,"genuine powered augmented staff"+base+" retains saving");
            Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,0).encode());
            check(Native950StaffRuneSaving.chance(p)==0,"same augmented item loses saving when pack depletes");
        }
        weapon(p,new Item(15486));
        for(boolean battle:new boolean[]{false,true})for(int phase=0;phase<5;phase++){
            robes(p,battle,phase);check(Native950StaffRuneSaving.chance(p)==(battle?.5:.2),"complete charged robe set at phase"+phase+" gives sourced staff chance");
        }
        robes(p,true,0);p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(12871));check(Native950StaffRuneSaving.chance(p)==.125,"depleted robe component removes enhanced saving");
        robes(p,false,0);p.getEquipment().getItems().set(Equipment.SLOT_LEGS,null);check(Native950StaffRuneSaving.chance(p)==.125,"partial robe set has only base staff saving");
        robes(p,true,0);p.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(12964));check(Native950StaffRuneSaving.chance(p)==.125,"mixed robe families do not create a full set");
        robes(p,true,0);Item robe=p.getEquipment().getItem(Equipment.SLOT_HAT);robe.generateUUID();robe.setChargesData(new ChargesData(12866,12866,12871,100,100));
        check(Native950StaffRuneSaving.chance(p)==.125,"invented per-instance robe charge data cannot override exact charged definitions");clearRobes(p);
    }
    private static void transactions(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;
        for(double chance:new double[]{.125,.2,.5})for(boolean save:new boolean[]{true,false}){
            reset(f,c,n);if(chance>.125)robes(p,chance==.5,0);
            Native950CombatRuneCost.Bill bill=Native950CombatRuneCost.capture(p,Native950Magic.selected(p));
            samples(.1,save?Math.nextDown(chance):chance);check(bill!=null&&bill.pay(p,ROLLS),"valid bill accepts at exact saver boundary"+chance);
            check(f.amount(554)==(save?100:95)&&f.amount(565)==(save?100:98)&&draws==2,"independent staff roll either preserves or removes the whole bill");
            check(!bill.pay(p,ROLLS)&&draws==2,"saving never makes a bill replayable");
        }
        reset(f,c,n);Native950CombatRuneCost.Bill bill=Native950CombatRuneCost.capture(p,Native950Magic.selected(p));weapon(p,new Item(1381));samples(.1,0);
        check(bill.pay(p,ROLLS)&&f.amount(554)==100&&draws==2,"accepted bill retains its captured eligible staff after a later switch");
        reset(f,c,n);weapon(p,new Item(1381));bill=Native950CombatRuneCost.capture(p,Native950Magic.selected(p));weapon(p,new Item(15486));samples(.1,0);
        check(bill.pay(p,ROLLS)&&f.amount(554)==95&&draws==1,"later staff equip cannot add saving or consume a new random draw");
        reset(f,c,n);bill=Native950CombatRuneCost.capture(p,Native950Magic.selected(p));samples(.15,0);
        check(bill.pay(p,ROLLS)&&f.amount(554)==100&&draws==1,"base no-debit outcome consumes no unnecessary saver sample");
        reset(f,c,n);bill=Native950CombatRuneCost.capture(p,Native950Magic.selected(p));samples(Math.nextDown(.15),.125);
        check(bill.pay(p,ROLLS)&&f.amount(554)==95&&f.amount(565)==98&&draws==2,"eligible cast just below the base boundary still debits when the independent saver fails");
        reset(f,c,n);bill=Native950CombatRuneCost.capture(p,Native950Magic.selected(p));p.getInventory().items.clear();samples(.1,0);
        check(!bill.pay(p,ROLLS)&&draws==0,"even a guaranteed saver cannot cast without the required runes");
    }
    private static void activations(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;
        reset(f,c,n);fallback=.1;check(c.attack(p,n)==null,"real staff encounter admitted");use(f,c,"Impact");
        check(n.getHitpoints()<50000&&f.amount(554)==100&&f.amount(565)==100,"encrypted Impact receives one whole-bill staff save");
        reset(f,c,n);fallback=.13;check(c.attack(p,n)==null,"unsaved real staff encounter admitted");use(f,c,"Impact");
        check(n.getHitpoints()<50000&&f.amount(554)==95&&f.amount(565)==98,"failed staff roll still pays one full bill");
        reset(f,c,n);robes(p,true,0);fallback=.13;check(c.attack(p,n)==null,"battle robe encounter admitted");use(f,c,"Asphyxiate");
        for(int t=0;t<8;t++)step(f,c);check(n.getHitpoints()<50000&&f.amount(554)==100&&f.amount(565)==100,"all accepted channel hits share the one enhanced staff payment");
        reset(f,c,n);fallback=.1;click(f,"Runic Charge");check(Native950RangedMagicAbilityExpansion.effectTicks(p,"runic")==25&&f.amount(554)==100,"targetless Magic shares the staff-saving transaction");
        reset(f,c,n);fallback=0;check(c.attack(p,n)==null,"missing-resource fixture first selects a legitimate target");p.getInventory().items.clear();click(f,"Impact");for(int t=0;t<5;t++)step(f,c);
        check(n.getHitpoints()==50000&&Native950Abilities.adrenaline(p)==1000&&Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("Impact"))==0,"missing resources refuse before damage, cooldown and adrenaline even with saver roll0");
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){Player p=f.player;c.stop(p);Native950Abilities.reset(p);
        p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);p.setHitpoints(p.getMaxHitpoints());n.setHitpoints(50000);n.resetMasks();
        for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++)p.getEquipment().getItems().set(slot,null);weapon(p,new Item(15486));
        p.getInventory().items.clear();for(int rune:Native950Magic.RUNE_IDS)f.give(rune,100);Native950MagicBooks.setBook(p,1);check(Native950Magic.setAutocast(p,14822),"Blood Barrage selected");
        Native950Abilities.setAdrenaline(p,1000);samples();fallback=.5;
    }
    private static Item darkness(int left){Item item=new Item(34155);item.generateUUID();item.setChargesData(new ChargesData(34155,34155,34153,60000,left));return item;}
    private static void weapon(Player p,Item item){p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,item);}
    private static void robes(Player p,boolean battle,int phase){int[] first=battle?new int[]{12866,12873,12880}:new int[]{12964,12971,12978};int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS};for(int i=0;i<slots.length;i++)p.getEquipment().getItems().set(slots[i],new Item(first[i]+(phase+i)%5));}
    private static void clearRobes(Player p){for(int slot:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS})p.getEquipment().getItems().set(slot,null);}
    private static void samples(double... values){units.clear();draws=0;for(double value:values)units.add(value);}
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void use(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,String name){click(f,name);check(Native950OffensiveAbilities.pending(f.player),"encrypted input queues"+name);for(int t=0;t<12&&Native950OffensiveAbilities.pending(f.player);t++)step(f,c);check(!Native950OffensiveAbilities.pending(f.player),"combat commits"+name);}
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c){f.player.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}
}
