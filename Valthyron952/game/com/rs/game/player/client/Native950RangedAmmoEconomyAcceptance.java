package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.TemporaryAttributes.Key;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.actions.invention.InventionData;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
/** Actual selected-cache ownership plus the real firing/debit/quiver path, disposable actors only. */
public final class Native950RangedAmmoEconomyAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS ranged ammunition economy: "+checks+" checks;48 functional Blightbound variants,2 master capes, invalid-state admission, real slot/quiver/thrown debits and original recovery behavior.");System.exit(0);
    }
    private static void run(){Native950RangedAmmoEconomy.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;f.level(Skills.RANGE,120);Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        for(int id:Native950RangedAmmoEconomy.BLIGHTBOUND){clear(p);Item item=held(id);int slot=Native950CacheItems.definition(id).equipSlot;p.getEquipment().getItems().set(slot,item);
            check(Native950RangedAmmoEconomy.blightbound(p,slot),"Functional variant "+id);check(Native950RangedAmmoEconomy.breakProtection(p)==.25,"One hand gives exactly25% "+id);
            item.setAmount(2);check(!Native950RangedAmmoEconomy.blightbound(p,slot),"Stacked weapon refused "+id);item.setAmount(1);
        }
        for(int id:new int[]{42771,42773,42775,42777,42790,42793,42820,42822,54307,54309,54312,54314,55108,55110,55113,55115,9185}){
            clear(p);ItemDefinitions d=Native950CacheItems.definition(id);int slot=d.equipSlot==5?5:3;p.getEquipment().getItems().set(slot,new Item(id));check(Native950RangedAmmoEconomy.breakProtection(p)==0,"Nonfunctional or unrelated item refused "+id);
        }
        clear(p);p.getEquipment().getItems().set(3,new Item(42770));p.getEquipment().getItems().set(5,new Item(42774));check(Native950RangedAmmoEconomy.breakProtection(p)==.5,"Paired hands add25+25");
        p.getEquipment().getItems().set(3,new Item(841));check(Native950RangedAmmoEconomy.breakProtection(p)==0,"Forged off-hand behind two-handed bow gives nothing");
        clear(p);Item aug=held(42819);p.getEquipment().getItems().set(3,aug);aug.getInventionData().setOriginalItemId(9185);check(!Native950RangedAmmoEconomy.blightbound(p,3),"Forged augmentation parent refused");
        p.getEquipment().getItems().set(3,held(42819));Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,0).encode());check(!Native950RangedAmmoEconomy.blightbound(p,3),"Empty charge pack disables augmented saving");
        Native950FeatureState.put(p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        clear(p);Item worn=new Item(42772);ConcurrentHashMap<Key,Object> attrs=new ConcurrentHashMap<>();attrs.put(Key.ITEM_UUID,UUID.randomUUID());attrs.put(Key.ITEM_CHARGES_DATA,new ChargesData(42770,42772,42773,60000,1));worn.setAttributes(attrs);p.getEquipment().getItems().set(3,worn);
        check(Native950RangedAmmoEconomy.blightbound(p,3),"Genuine last-charge worn weapon works");worn.getChargesData().setChargesLeft(0);check(!Native950RangedAmmoEconomy.blightbound(p,3),"Exhausted worn weapon gives no passive");
        for(int id:new int[]{31271,53771}){clear(p);p.getEquipment().getItems().set(1,new Item(id));check(Native950RangedAmmoEconomy.masterCape(p),"Verified master cape "+id);
            f.level(Skills.RANGE,119);p.getSkills().setLevelWithoutRefresh(Skills.RANGE,120);check(!Native950RangedAmmoEconomy.masterCape(p),"Boost cannot bypass true mastery");f.level(Skills.RANGE,120);p.getSkills().setLevelWithoutRefresh(Skills.RANGE,99);check(Native950RangedAmmoEconomy.masterCape(p),"Drain does not remove earned mastery");f.level(Skills.RANGE,120);
        }
        for(int id:new int[]{9756,9757,10642,34252,34555,53799,53828,60589,20767}){clear(p);p.getEquipment().getItems().set(1,new Item(id));check(!Native950RangedAmmoEconomy.masterCape(p),"Ordinary/cosmetic/unconfigured multi-perk cape lacks master save "+id);}
        clear(p);p.getEquipment().getItems().set(3,new Item(9185));fire(p,9144,.12,1); // Before: ordinary crossbow destroys the unit.
        p.getEquipment().getItems().set(3,new Item(42770));fire(p,9144,.12,1); // No collector: the same interval is now an intact ground drop.
        p.getEquipment().getItems().set(1,new Item(10499));fire(p,9144,.12,0);fire(p,9144,.10,1);
        p.getEquipment().getItems().set(5,new Item(42774));fire(p,9144,.10,0);fire(p,9144,.07,1);
        p.getEquipment().getItems().set(1,new Item(31271));fire(p,9144,.90,0);fire(p,9144,.06,1);
        // Actual stored quiver debit uses the same fate, without replacing its other ammo stack.
        p.getEquipment().getItems().set(13,Native950PernixQuiver.copyWith(new Item(Native950PernixQuiver.USED),new Native950PernixQuiver.Data(9144,10,892,20,0)));
        Native950RangedLoadout l=Native950RangedLoadout.of(p);check(l.fire(p,null,l.main,.90),"Quiver saved shot fires");check(Native950PernixQuiver.data(p.getEquipment().getItem(13)).amount(0)==10,"Saved quiver unit retained");
        check(l.fire(p,null,l.main,.06),"Quiver ordinary shot fires");Native950PernixQuiver.Data q=Native950PernixQuiver.data(p.getEquipment().getItem(13));check(q.amount(0)==9&&q.amount(1)==20,"Only selected quiver unit debited");
        clear(p);p.getEquipment().getItems().set(1,new Item(31271));p.getEquipment().getItems().set(3,new Item(10033,10));l=Native950RangedLoadout.of(p);check(l!=null&&l.main.thrown(),"Chinchompa has real thrown loadout");
        check(l.fire(p,null,l.main,.95)&&p.getEquipment().getItem(3).getAmount()==10,"Master cape saves otherwise consumed chinchompa");check(l.fire(p,null,l.main,.5)&&p.getEquipment().getItem(3).getAmount()==9,"Unsaved chinchompa is consumed");
    }}
    private static void fire(Player p,int ammo,double unit,int spent){p.getEquipment().getItems().set(13,new Item(ammo,10));Native950RangedLoadout l=Native950RangedLoadout.of(p);check(l!=null&&l.costRefusal(p)==null,"Actual ranged loadout admitted");check(l.fire(p,null,l.main,unit),"Real firing path accepts shot");check(p.getEquipment().getItem(13).getAmount()==10-spent,"Exact real ammunition debit for roll "+unit);}
    private static void clear(Player p){for(int i=0;i<p.getEquipment().getItems().getSize();i++)p.getEquipment().getItems().set(i,null);}
    private static Item held(int id){Item item=new Item(id);ItemDefinitions d=Native950CacheItems.definition(id);if(d.getCSOpcode(5524,0)==1){InventionData data=new InventionData(0);data.setOriginalItemId(d.getCSOpcode(5525,-1));ConcurrentHashMap<Key,Object> a=new ConcurrentHashMap<>();a.put(Key.ITEM_UUID,UUID.randomUUID());a.put(Key.ITEM_INVENTION_DATA,data);item.setAttributes(a);}return item;}
}
