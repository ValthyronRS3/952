package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.item.Item;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Native item-instance persistence, shared Mining/Agility charges and encrypted recharge confirmation. */
public final class Native950CollectorsInsigniaAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){
            charges(f);geodes(f);menus(f);
        }return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduler failure");
        System.out.println("PASS: "+checks+" Collector's insignia assertions, shared Mining/Agility pool, item-state codec and encrypted menus");
    }
    static void charges(Native950FishingOutfitAcceptance.Fixture f){
        Player p=f.p;f.clear();f.wear(31924);Item first=Native950CollectorsInsignia.active(p);
        check(first!=null&&ItemDefinitions.getItemDefinitions(31924).getEquipSlot()==Equipment.SLOT_POCKET,"Actual pocket-slot identity");
        check(left(p)==200&&Native950MiningBoosts.geodePercent(p)==2&&Native950MiningBoosts.metamorphicPercent(p)==2.5,"New charged insignia supplies Mining and luck bonuses");
        Native950AgilityProgress.set(p,Native950AgilitySkills11P2.INSIGNIA_SLOT,70);
        check(left(p)==130,"Legacy count read only for worn item");
        near(Native950AgilitySkills11P2.lapBonus(p,205),225.5,"Charged lap bonus");
        check(left(p)==129&&Native950AgilityProgress.laps(p,Native950AgilitySkills11P2.INSIGNIA_SLOT)==0,"First activation migrates old count to item");
        Item saved=Native950ItemState.decode(Native950ItemState.capture(first).encode()).materialize(31924,1);
        f.wear(31924);check(left(p)==200,"Second insignia has an independent full pool");
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,saved);
        check(left(p)==129,"Item codec preserves migrated remaining charges");
        Native950CollectorsInsignia.setRemaining(p,saved,1);
        near(Native950AgilitySkills11P2.lapBonus(p,205),225.5,"Final charged activation receives charged bonus");
        check(left(p)==0,"Final activation reaches zero without resetting");
        near(Native950AgilitySkills11P2.lapBonus(p,205),215.3,"Empty pool retains passive lap bonus");
        check(Native950MiningBoosts.geodePercent(p)==1&&Native950MiningBoosts.metamorphicPercent(p)==2,"Empty pool retains passive Mining and tier-two luck");
        saved=Native950ItemState.decode(Native950ItemState.capture(saved).encode()).materialize(31924,1);
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,saved);check(left(p)==0,"Exhausted state survives codec without recharging");
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,null);p.getEquipment().getItems().set(Equipment.SLOT_AMULET,saved);
        near(Native950AgilitySkills11P2.lapBonus(p,205),205,"Wrong equipment slot grants no insignia effect");
        f.wear(31924);
    }
    static void geodes(Native950FishingOutfitAcceptance.Fixture f){
        Player p=f.p;f.clear();f.wear(31924);p.getSkills().setLevelWithoutRefresh(Skills.MINING,99);
        Native950MiningData.Rock row=Native950MiningData.rockByKey("copper");int base=row.geodePercent(99);
        Native950Geodes.Roll ordinary=Native950Geodes.result(p,row,0,99),bonus=Native950Geodes.result(p,row,base,99);
        check(ordinary.item==44816&&!ordinary.insignia&&bonus.item==44816&&bonus.insignia,"Distinct ordinary and insignia geode outcomes");
        check(Native950Geodes.award(p,ordinary)==44816&&left(p)==200,"Ordinary geode does not consume insignia charge");
        check(Native950Geodes.award(p,bonus)==44816&&left(p)==199,"Additional geode spends one half-percent activation after delivery");
        check(Native950Geodes.result(p,row,base+2,99).item==-1,"Chance upper bound is exclusive");
        f.clear();for(int slot=0;slot<28;slot++)p.getInventory().items.set(slot,new Item(1511,1));
        check(Native950Geodes.award(p,bonus)==-1&&left(p)==199,"Undeliverable geode cannot spend charge");
        f.clear();Native950CollectorsInsignia.setRemaining(p,Native950CollectorsInsignia.active(p),0);
        check(Native950Geodes.result(p,row,base,99).item==44816&&!Native950Geodes.result(p,row,base,99).insignia
                &&Native950Geodes.result(p,row,base+1,99).item==-1,"Exhausted insignia gives exactly the one-percent passive slice");
    }
    static void menus(Native950FishingOutfitAcceptance.Fixture f){
        Player p=f.p;f.clear();f.wear(31924);f.give(31926,5);f.run(2);Item insignia=Native950CollectorsInsignia.active(p);
        check("Check charges".equals(ItemDefinitions.getItemDefinitions(31924).inventoryOptions[2])
                &&"Check charges".equals(ItemDefinitions.getItemDefinitions(31924).getEquipmentOptions()[3]),"Paired cache Check charges operations");
        f.button(100,1462,31,Equipment.SLOT_POCKET,31924);check(left(p)==200,"Worn charge check is read-only");
        f.button(18,1473,5,0,31926);check(p.getInventory().getAmountOf(31926)==5&&!p.getNative950Dialogues().isOpen(1188),"Full insignia refuses recharge without token loss");
        Native950CollectorsInsignia.setRemaining(p,insignia,123);
        f.button(18,1473,5,0,31926);check(p.getNative950Dialogues().isOpen(1188),"Part-charged insignia opens confirmation");
        f.response(13);check(left(p)==123&&p.getInventory().getAmountOf(31926)==5,"Declining retains both charge and token");
        f.button(18,1473,5,0,31926);f.response(8);
        check(left(p)==200&&p.getInventory().getAmountOf(31926)==4,"Confirmed recharge consumes one token and fills item");
        f.run(2);Native950CollectorsInsignia.setRemaining(p,insignia,0);
        f.button(18,1473,5,0,31926);check(left(p)==200&&p.getInventory().getAmountOf(31926)==3,"Empty insignia recharges directly");
        f.run(2);Native950CollectorsInsignia.setRemaining(p,insignia,100);
        f.button(18,1473,5,0,31926);p.getInventory().items.set(0,new Item(31926,3));f.response(8);
        check(left(p)==100&&p.getInventory().getAmountOf(31926)==3,"Same-ID token replacement invalidates confirmation");
        f.run(2);f.button(18,1473,5,0,31926);Item other=new Item(31924);p.getEquipment().getItems().set(Equipment.SLOT_POCKET,other);f.response(8);
        check(Native950CollectorsInsignia.remaining(p,insignia)==100&&left(p)==200&&p.getInventory().getAmountOf(31926)==3,"Replacement insignia cannot receive a stale recharge");
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,null);f.run(2);f.button(18,1473,5,0,31926);
        check(p.getInventory().getAmountOf(31926)==3,"No worn insignia retains token");
        f.give(31924,1);f.run(2);f.button(89,1473,5,p.getInventory().items.lookupSlot(31924),31924);
        check(p.getInventory().getAmountOf(31924)==1,"Backpack Check charges preserves item");
        other.setChargesData(new ChargesData(31924,31924,-1,999,12));p.getEquipment().getItems().set(Equipment.SLOT_POCKET,other);
        check(!Native950CollectorsInsignia.charged(p),"Unknown charge schema grants no charged boost");
        Native950CollectorsInsignia.spend(p);check(other.getChargesData().getMaxCharges()==999,"Unknown charge schema stays intact");
    }
    static int left(Player p){return Native950CollectorsInsignia.remaining(p,Native950CollectorsInsignia.active(p));}
    static void near(double a,double b,String why){check(Math.abs(a-b)<.01,why);}
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}
