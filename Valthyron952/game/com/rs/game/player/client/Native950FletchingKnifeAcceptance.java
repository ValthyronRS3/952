package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/** Per-instance knife charges, wielding and real production with the paired cache. */
public final class Native950FletchingKnifeAcceptance {
    private static int checks;
    private static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" crystal knife checks: new/used tools, independent persistent charge, migration, exact 5% cutoff, equipped activation, successful-only wield conversion, removal, expiry seed including full backpack, native used-knife recipe route");
    }
    private static Native950Production.Recipe shafts(){
        for(Native950Production.Recipe r:Native950FletchingRecipes.rows())if(r.produced()[0].getId()==52&&r.usesInput(1511))return r;
        throw new AssertionError("No logs->shafts");
    }
    private static Item active(Native950ProductionUiAcceptance.Fixture f){return Native950FletchingKnife.active(f.player);}
    private static Item worn(Native950ProductionUiAcceptance.Fixture f){return f.player.getEquipment().getItem(Equipment.SLOT_WEAPON);}
    private static void reset(Native950ProductionUiAcceptance.Fixture f){f.clear();f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);f.player.setNative950FletchingUnlocks(1);f.level(Skills.FLETCHING,99);}
    private static void batch(Native950ProductionUiAcceptance.Fixture f){
        f.give(1511,1);f.run(2);check(f.player.getActionManager().setAction(new Native950ProductionAction(shafts(),1)),"shaft action starts");f.run(8);
    }
    private static void run()throws Exception{
        DoubleSupplier saved=Native950FletchingPerks.random;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950FletchingKnife.verifyCacheBindings();Native950FletchingPerks.random=()->0;
            reset(f);f.give(32635,2);
            check(Native950FletchingKnife.description(f.player,active(f)).equals("Your item hasn't been used yet."),"new charge text");checkOption(f,false);
            batch(f);check(f.amount(52)==30&&f.amount(32636)==1&&f.amount(32635)==1,"first new knife becomes used; another stays new");
            checkOption(f,false);Item used=active(f);check(used.getCharges()==5400&&Native950FletchingKnife.description(f.player,used).contains("97%"),"54/56 rounds up to 97%");
            check(f.player.getNative950FletchingUnlocks()==1,"charge migration preserves broad unlock bit");
            UUID identity=Native950ItemState.capture(used).instanceId();
            Item restored=Native950ItemState.decode(Native950ItemState.capture(used).encode()).materialize(32636,1);
            check(restored.getCharges()==5400&&identity.equals(Native950ItemState.capture(restored).instanceId()),"charges and instance survive save");
            int usedSlot=f.slot(32636);f.player.getInventory().items.set(usedSlot,null);batch(f);
            check(active(f).getCharges()==5400&&!identity.equals(Native950ItemState.capture(active(f)).instanceId()),"second knife starts independent full charge");
            f.player.getInventory().items.set(usedSlot,restored);batch(f);
            check(active(f).getCharges()==5200&&identity.equals(Native950ItemState.capture(active(f)).instanceId()),"restored first knife continues its own charges");
            Native950FletchingPerks.random=()->0.05;batch(f);check(active(f).getCharges()==5200,"exact 5% boundary does not proc/degrade");
            Native950FletchingPerks.random=()->0;
            reset(f);Native950FletchingPerks.setChargesUsed(f.player,54);f.give(32635,1);batch(f);
            check(f.amount(32635)==0&&f.amount(32636)==0&&f.amount(32208)==1&&f.player.getNative950FletchingUnlocks()==1,"legacy count migrates once, last use becomes seed");
            equip(f);full(f);route(f);
        }finally{Native950FletchingPerks.random=saved;}
    }
    private static void equip(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(32635,1);f.run(2);
        Native950Containers c=Native950Skilling.containers(f.player);
        check(!Native950EquipmentActions.equip(f.player,c,f.slot(32635),32636,2).accepted&&f.amount(32635)==1&&worn(f)==null,"stale wield does not convert");
        f.button(32635,2);f.run(2);
        check(worn(f)!=null&&worn(f).getId()==32636&&worn(f).getCharges()==5600&&f.amount(32635)==0,"successful native Wield converts to full used knife");
        check(Native950FletchingPerks.substitutes(f.player,946),"equipped knife substitutes for tool");checkOption(f,true);
        batch(f);check(f.amount(52)==30&&worn(f).getCharges()==5400,"equipped knife activation and double shafts");
        UUID identity=Native950ItemState.capture(worn(f)).instanceId();
        check(Native950EquipmentActions.remove(f.player,c,Equipment.SLOT_WEAPON,32636).accepted,"used charged knife removes");
        check(worn(f)==null&&active(f).getCharges()==5400&&identity.equals(Native950ItemState.capture(active(f)).instanceId()),"remove keeps charge/identity");
        f.run(2);f.button(32636,2);f.run(2);worn(f).setCharges(200);batch(f);
        check(worn(f)==null&&f.amount(32208)==1,"equipped spent knife seed returns to backpack");
    }
    private static void full(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,Native950FletchingKnife.charged(new Item(32635),200));
        f.give(1511,28);int before=0;
        for(FloorItem item:World.getRegion(f.player.getRegionId()).getGroundItemsSafe())if(item.getId()==32208)before+=item.getAmount();
        Native950FletchingKnife.spend(f.player);check(worn(f)==null&&f.amount(1511)==28&&f.amount(32208)==0,"full inventory preserved and seed unequipped");
        int after=0;for(FloorItem item:World.getRegion(f.player.getRegionId()).getGroundItemsSafe())if(item.getId()==32208)after+=item.getAmount();
        check(after==before+1,"exactly one recoverable seed on full-backpack expiry");
        for(FloorItem item:new ArrayList<FloorItem>(World.getRegion(f.player.getRegionId()).getGroundItemsSafe()))if(item.getId()==32208)World.removeGroundItem(item);
    }
    private static void checkOption(Native950ProductionUiAcceptance.Fixture f,boolean equipped){
        f.drain();Item selected=active(f);int charge=selected.getCharges();long rejects=f.input.snapshot().rejectedActions;
        int messages=f.count(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.MESSAGE_GAME);
        if(equipped){
            int hash=(1462<<16)|31;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);
            b.writeByte((122+f.clientCipher.getAsInt())&255);b.writeMedium(selected.getId());
            b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(Equipment.SLOT_WEAPON);f.send(b);
        }else f.button(selected.getId(),3);
        f.drain();
        check(f.input.snapshot().rejectedActions==rejects,"Check charges accepted on "+(equipped?"equipment":"backpack"));
        check(f.count(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.MESSAGE_GAME)==messages+1,"Check charges emits one message");
        check(active(f)==selected&&selected.getCharges()==charge,"Check charges does not alter knife state");
    }
    private static void route(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(32636,1);f.give(1511,1);f.run(2);f.use(32636,1511);
        check(f.menu().isNativeOpen(),"used knife opens native recipe menu");
        Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());
        int display=-1,ordinal=-1;for(int i=0;i<category.displayIds.length;i++)if(Native950ProductionUiCatalog.outputId(category.displayIds[i])==52){display=category.displayIds[i];ordinal=i;break;}
        check(display>=0,"native shaft row");f.nativeButton(1371,22,1+4*ordinal,display);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);
        check(f.amount(52)==30&&active(f).getCharges()==5400,"encrypted used-knife recipe produces doubles and debits that knife");
    }
}