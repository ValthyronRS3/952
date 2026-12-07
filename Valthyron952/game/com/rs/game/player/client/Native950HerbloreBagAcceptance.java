package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Herb bag custody, cache bindings and native operations; no listener or account files. */
public final class Native950HerbloreBagAcceptance {
    private static int checks;
    private static void check(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}bankMenu();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Herb bag checks: original custody, capacities, notes, native UI, bank, pickup, primary harvest and transaction refusal");
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f){
        f.player.getControlerManager().removeControlerWithoutCheck();Native950HerbloreBagUi.close(f.player);f.clear();f.player.getBank().bankTabs=new Item[][]{new Item[0]};Native950FeatureState.put(f.player,90,null);f.give(48056,1);
    }
    private static Native950HerbloreBag.Anchor anchor(Native950ProductionUiAcceptance.Fixture f){return new Native950HerbloreBag.Anchor(f.player,f.slot(48056));}
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        Native950HerbloreBag.verify();capacity(f);transactions(f);harvest(f);bank(f);saved(f);shop(f);ui(f);pickup(f);destroy(f);merchant(f);
    }
    private static void capacity(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(200,80);f.give(249,1);
        check(Native950HerbloreBag.fill(anchor(f))==50&&f.amount(200)==30&&f.amount(249)==1,"Ordinary bag takes50 noted grimy guam; clean guam stays");
        check(Native950Dnd.get(f.player,"herbbag.199")==50,"Original D&D save key receives exact count");
        Native950Dnd.put(f.player,Native950HerbloreBag.UPGRADE,1);check(Native950HerbloreBag.fill(anchor(f))==30,"Upgrade accepts additional50 capacity without clearing old herbs");
        check(Native950HerbloreBag.withdraw(anchor(f),0,false)==1&&f.amount(199)==1&&Native950Dnd.get(f.player,"herbbag.199")==79,"Single withdrawal returns one unnoted herb");
        check(Native950HerbloreBag.withdraw(anchor(f),0,true)==25&&f.amount(199)==26&&Native950Dnd.get(f.player,"herbbag.199")==54,"Withdraw-all respects backpack capacity");
        reset(f);for(int id:Native950HerbloreBag.HERBS)f.give(Native950CacheItems.definition(id).certId,55);
        check(Native950HerbloreBag.fill(anchor(f))==19*50,"All19 cache-ordered herb compartments accept notes to50 each");
        for(int id:Native950HerbloreBag.HERBS)check(Native950Dnd.get(f.player,"herbbag."+id)==50&&f.amount(Native950CacheItems.definition(id).certId)==5,"Each herb limit enforced "+id);
    }
    private static void transactions(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(200,10);Native950HerbloreBag.Anchor a=anchor(f);
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
        check(Native950HerbloreBag.fill(anchor(f))==0&&f.amount(200)==10&&Native950Dnd.get(f.player,"herbbag.199")==0,"Delete veto preserves herbs and custody");
        f.player.getControlerManager().removeControlerWithoutCheck();int slot=f.slot(48056);
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getInventory().items.set(slot,new Item(48056));return true;}});
        check(Native950HerbloreBag.fill(anchor(f))==0&&f.amount(200)==10&&Native950Dnd.get(f.player,"herbbag.199")==0,"Swapped selected bag invalidates prepared deposit");
        f.player.getControlerManager().removeControlerWithoutCheck();Native950HerbloreBag.fill(anchor(f));
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
        check(Native950HerbloreBag.withdraw(anchor(f),0,true)==0&&Native950Dnd.get(f.player,"herbbag.199")==10&&f.amount(199)==0,"Delivery veto conserves stored herbs");
        f.player.getControlerManager().removeControlerWithoutCheck();
    }
    private static void harvest(Native950ProductionUiAcceptance.Fixture f){
        reset(f);check(Native950HerbloreBag.receiveHarvest(f.player,199,1,new Item[]{new Item(199,3)}),"Primary-plus-two-extra harvest delivered");
        check(Native950Dnd.get(f.player,"herbbag.199")==1&&f.amount(199)==2,"Only primary herb enters bag; extras stay in backpack");
        check(Native950HerbloreBag.receiveHarvest(f.player,249,1,new Item[]{new Item(249)}),"Master farmer clean herb delivery succeeds");
        check(f.amount(249)==1&&Native950Dnd.get(f.player,"herbbag.199")==1,"Cleaned herb never enters bag");
        reset(f);f.give(229,27);check(Native950HerbloreBag.receiveHarvest(f.player,199,1,new Item[]{new Item(199)}),"Bag accepts primary herb with completely full backpack");
        byte[] before=Native950FeatureState.stored(f.player).get(90);
        check(!Native950HerbloreBag.receiveHarvest(f.player,199,1,new Item[]{new Item(199,2)})&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(90)),"Undeliverable extra refuses whole harvest and preserves custody");
        reset(f);f.give(200,49);Native950HerbloreBag.fill(anchor(f));
        check(Native950HerbloreBag.receiveHarvest(f.player,199,2,new Item[]{new Item(199,2)})&&Native950Dnd.get(f.player,"herbbag.199")==50&&f.amount(199)==1,"Partially available compartment sends excess to backpack atomically");
    }
    private static void bank(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(200,20);f.give(204,12);Native950HerbloreBag.fill(anchor(f));
        f.player.getBank().bankTabs=new Item[][]{{new Item(199,Integer.MAX_VALUE)}};
        check(Native950HerbloreBag.emptyBank(f.player,f.slot(48056))==12&&Native950Dnd.get(f.player,"herbbag.199")==20&&Native950Dnd.get(f.player,"herbbag.203")==0,"Overflowing one bank stack retains that compartment while others deposit");
        f.player.getBank().bankTabs=new Item[][]{new Item[0]};check(Native950HerbloreBag.emptyBank(f.player,f.slot(48056))==20&&!Native950HerbloreBag.hasStored(f.player)&&f.player.getBank().getNumberOf(199)==20,"Successful bank empty transfers exact remaining herbs");
    }
    private static void saved(Native950ProductionUiAcceptance.Fixture f){
        reset(f);Native950Dnd.put(f.player,"another.dnd.state",317);Native950Dnd.put(f.player,"herbbag.199",17);f.clear();
        f.give(48056,1);check(Native950HerbloreBag.withdraw(anchor(f),0,true)==17&&Native950Dnd.get(f.player,"another.dnd.state")==317,"Lost bag replacement recovers original custody without disturbing other D&D keys");
        Native950Dnd.put(f.player,"herbbag.199",101);byte[] bad=Native950FeatureState.stored(f.player).get(90);
        check(!Native950HerbloreBag.state(f.player).valid&&Native950HerbloreBag.hasStored(f.player)&&Native950HerbloreBag.withdraw(anchor(f),0,true)==0&&Arrays.equals(bad,Native950FeatureState.stored(f.player).get(90)),"Invalid custody refuses without resetting saved herbs");
        byte[] trailing=Arrays.copyOf(bad,bad.length+1);check(!Native950HerbloreBag.decode(trailing).valid,"Trailing legacy state is not silently accepted");
    }
    private static void shop(Native950ProductionUiAcceptance.Fixture f){
        Native950DndHerbyWerby h=new Native950DndHerbyWerby();
        reset(f);f.clear();f.give(48053,400);
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG_UPGRADE)&&f.amount(48053)==400,"Upgrade requires purchased bag and preserves currency");
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==400&&f.amount(48056)==0&&!Native950DndHerbyWerby.owned(f.player,Native950DndHerbyWerby.Offer.BAG),"Shop delivery veto preserves200 herbs and ownership");
        f.player.getControlerManager().removeControlerWithoutCheck();
        int currency=f.slot(48053);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getInventory().items.set(currency,new Item(48053,400));return true;}});
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==400&&f.amount(48056)==0,"Replaced currency invalidates exact shop snapshot");
        f.player.getControlerManager().removeControlerWithoutCheck();
        check(h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==200&&f.amount(48056)==1,"Bag purchase atomically debits200 and grants bag");
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG)&&f.amount(48053)==200&&f.amount(48056)==1,"Unique bag refuses repeat purchase");
        f.give(200,50);Native950HerbloreBag.fill(anchor(f));
        check(h.buy(f.player,Native950DndHerbyWerby.Offer.BAG_UPGRADE)&&f.amount(48053)==0&&Native950HerbloreBag.state(f.player).capacity()==100&&Native950Dnd.get(f.player,"herbbag.199")==50,"200-herb upgrade preserves exact existing custody");
        f.give(48053,200);check(!h.buy(f.player,Native950DndHerbyWerby.Offer.BAG_UPGRADE)&&f.amount(48053)==200,"Upgrade purchased only once");
        reset(f);f.clear();f.give(48053,100);f.give(229,27);
        check(h.buy(f.player,Native950DndHerbyWerby.Offer.HERBLORE_LAMP)&&f.amount(48053)==0&&f.amount(37716)==1,"Ordinary reward uses slot released by complete currency debit");
        reset(f);f.clear();f.give(48053,200);f.give(229,27);
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.HERBLORE_LAMP)&&f.amount(48053)==200&&f.amount(37716)==0,"Partial currency debit cannot lose herbs on full-backpack reward");
        f.clear();f.give(48053,100);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){Native950Dnd.put(f.player,"another.dnd.state",99);return true;}});
        check(!h.buy(f.player,Native950DndHerbyWerby.Offer.HERBLORE_LAMP)&&f.amount(48053)==100&&f.amount(37716)==0&&Native950Dnd.get(f.player,"another.dnd.state")==99,"Controller change to D&D save prevents stale shop overwrite");
        f.player.getControlerManager().removeControlerWithoutCheck();
    }

    private static void button(Native950ProductionUiAcceptance.Fixture f,int component,int slot,int id,int op){
        int[] codes={18,122,89,100,81,126,49,66,31,59};int hash=(185<<16)|component;
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((codes[op-1]+f.clientCipher.getAsInt())&255);b.writeMedium(id);
        b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);
    }
    private static void ui(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(200,7);f.run(2);f.button(48056,1);f.run(2);
        check(Native950Dnd.get(f.player,"herbbag.199")==7&&f.amount(200)==0,"Encrypted backpack Fill routes through original D&D module into exact bag");
        f.button(48056,3);f.run(1);
        check(Native950HerbloreBagUi.opened(f.player)&&f.player.getInterfaceManager().getInterfaceParentId(185)==((1477<<16)|736),"Encrypted Inspect mounts native Herb bag185 in central host");
        button(f,18,1,199,1);check(f.amount(199)==1&&Native950Dnd.get(f.player,"herbbag.199")==6,"Native dynamic child1 Withdraw returns one guam");
        button(f,18,0,199,1);button(f,18,1,203,1);
        check(f.amount(199)==1&&f.amount(203)==0&&Native950Dnd.get(f.player,"herbbag.199")==6,"Forged background and mismatched herb claims preserve custody");
        button(f,18,1,199,2);check(f.amount(199)==7&&Native950Dnd.get(f.player,"herbbag.199")==0,"Native child1 Withdraw-all returns remaining six");
        button(f,5,-1,-1,1);check(f.amount(199)==0&&Native950Dnd.get(f.player,"herbbag.199")==7,"Native Deposit all uses component5");
        button(f,4,-1,-1,1);check(f.amount(199)==7&&Native950Dnd.get(f.player,"herbbag.199")==0,"Native Withdraw all uses component4");
        button(f,5,-1,-1,1);int slot=f.slot(48056);f.player.getInventory().items.set(slot,new Item(48056));
        button(f,4,-1,-1,1);check(f.amount(199)==0&&Native950Dnd.get(f.player,"herbbag.199")==7&&!Native950HerbloreBagUi.opened(f.player),"Swapped selected bag closes stale native window without output");
        f.run(2);f.button(48056,3);button(f,8,-1,-1,1);
        check(!Native950HerbloreBagUi.opened(f.player),"Native close component8 removes owned window");
        f.run(2);f.button(48056,3);f.player.setLocation(new com.rs.game.WorldTile(f.player.getX()+1,f.player.getY(),f.player.getPlane()));f.run(1);
        check(!Native950HerbloreBagUi.opened(f.player),"Movement retires the exact bag inspection view");
    }
    private static void pickup(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(229,27);com.rs.game.item.floor.FloorItem item=com.rs.game.World.addGroundItem(new Item(199),new com.rs.game.WorldTile(f.player),f.player,true,60,2,60,false);
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==1&&Native950Dnd.get(f.player,"herbbag.199")==1&&f.amount(199)==0,"Actual ground Take automatically stores unnoted herb with full backpack");
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0,"Stale ground Take cannot duplicate bag herb");
        item=com.rs.game.World.addGroundItem(new Item(200),new com.rs.game.WorldTile(f.player),f.player,true,60,2,60,false);
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0&&Native950Dnd.get(f.player,"herbbag.199")==1,"Noted ground herb does not bypass full backpack through bag");com.rs.game.World.removeGroundItem(item);
        Native950Dnd.put(f.player,"herbbag.199",50);item=com.rs.game.World.addGroundItem(new Item(199),new com.rs.game.WorldTile(f.player),f.player,true,60,2,60,false);
        check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0&&Native950Dnd.get(f.player,"herbbag.199")==50,"Full compartment plus full backpack preserves ground herb");com.rs.game.World.removeGroundItem(item);
    }
    private static void destroy(Native950ProductionUiAcceptance.Fixture f){
        reset(f);int slot=f.slot(48056);Native950InventoryDestroy.Offer offer=Native950InventoryDestroy.offer(f.player,Native950Skilling.containers(f.player),slot,48056,"Destroy");
        check(offer.plan!=null,"Empty Herb bag offers normal Destroy confirmation");Native950Dnd.put(f.player,"herbbag.199",1);
        check(Native950InventoryDestroy.offer(f.player,Native950Skilling.containers(f.player),slot,48056,"Destroy").plan==null,"Nonempty Herb bag cannot open Destroy");
        Native950InventoryDestroy.destroy(f.player,Native950Skilling.containers(f.player),offer.plan,false);
        check(f.amount(48056)==1&&Native950Dnd.get(f.player,"herbbag.199")==1,"Adding herbs after Destroy offer invalidates final destruction");
    }
    private static void bankMenu(){try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
        f.seed(0,new Item(995,1));f.player.getInventory().items.set(0,new Item(48056));Native950Dnd.put(f.player,"herbbag.199",17);f.nextTick();f.nextTick();
        long failures=f.input.snapshot().handlerFailures;f.button(15,0,48056,8);f.nextTick();
        check(f.input.snapshot().handlerFailures==failures&&Native950Dnd.get(f.player,"herbbag.199")==0&&f.player.getBank().getNumberOf(199)==17&&f.player.getInventory().getItem(0).getId()==48056,"Actual bank backpack operation8 empties herbs and keeps bag");
    }}
    private static void merchant(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        reset(f);f.clear();f.give(48053,500);
        com.rs.game.npc.NPC npc=com.rs.game.npc.NPC.createNative950Diagnostic(26448,new com.rs.game.WorldTile(f.player.getX()+1,f.player.getY(),f.player.getPlane()));
        Native950World.getInstance().addAuthoredNpc(npc,null,0);Native950NpcView view=new Native950NpcView(null,npc);
        java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);view.synchronize(f.player,f.channel,15,true);f.drain();
        try{
            clickElder(f,npc);f.response(1188,23);f.run(1);
            check(f.amount(48056)==1&&f.amount(48053)==300,"Encrypted elder Open shop then bag choice buys200-herb bag");
            clickElder(f,npc);f.response(1188,28);f.response(1188,8);f.run(1);
            check(Native950HerbloreBag.state(f.player).capacity()==100&&f.amount(48053)==100,"Encrypted shop More then upgrade debits200 without replacing bag");
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
            clickElder(f,npc);f.response(1188,8);f.run(1);
            check(f.amount(37716)==0&&f.amount(48053)==100,"Actual elder ordinary reward delivery veto preserves100 currency");
            f.player.getControlerManager().removeControlerWithoutCheck();clickElder(f,npc);f.response(1188,8);f.run(1);
            check(f.amount(37716)==1&&f.amount(48053)==0,"Actual elder ordinary lamp purchase succeeds after veto removed");
            Native950Dnd.put(f.player,"herbbag.199",14);f.clear();Native950DndHerbyWerby h=new Native950DndHerbyWerby();
            check(h.reclaimBag(f.player,npc)&&f.amount(48056)==1&&Native950Dnd.get(f.player,"herbbag.199")==14,"Actual nearby elder replacement keeps stored herb custody");
            check(!h.reclaimBag(f.player,npc)&&f.amount(48056)==1,"Repeated reclaim cannot duplicate bag");
        }finally{f.player.getControlerManager().removeControlerWithoutCheck();npc.finish();field.set(f.input,null);view.close();}
    }
    private static void clickElder(Native950ProductionUiAcceptance.Fixture f,com.rs.game.npc.NPC npc){
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(4);b.writeByte((27+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(npc.getIndex()>>>8);b.writeByte(npc.getIndex()+128);f.send(b);f.run(3);
        check(f.player.getDialogueManager().hasDialogue(),"Native elder option3 opens reward dialogue");
    }

}
