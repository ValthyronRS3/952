package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Paired-cache, encrypted inventory routes, spell bills, tooltips and saved container custody. */
public final class Native950RunePouchesAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        try{Native950World.getInstance().execute(()->{run();bank();return null;}).get(240,TimeUnit.SECONDS);}
        catch(Throwable failure){failure.printStackTrace();System.exit(1);return;}
        System.out.println("PASS Native950RunePouchesAcceptance: "+checks+" pouch route, rune payment, tooltip and persistence checks");System.exit(0);
    }
    private static void run()throws Exception{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;check(((Native950QuestModule)Native950QuestRegistry.implementation(30)).devComplete(p)&&Native950QuestRegistry.status(p,30)==2,"Focused pouch combat fixture has canonical Desert Treasure completion; genuine walkthrough tested separately");f.level(Skills.MAGIC,99);Native950RunePouchTooltip.verify();
        int variants=0;
        for(int id=0;id<=Native950ItemCatalog.MAX_ITEM_ID;id++){
            int[] row=Native950RunePouches.row(id);if(row==null||row[0]!=id)continue;variants++;
            f.clear();f.give(id,1);f.give(554,1000);f.run(2);f.use(554,id);f.drain();
            check(f.amount(id)==0&&f.amount(row[1])==1&&f.amount(554)==0,"Encrypted rune fill activates "+id);
            Item filled=p.getInventory().getItem(f.slot(row[1]));check(Native950RunePouches.data(filled).amount(0)==1000,"Exact physical contents for "+id);
            int[] vars=Native950ItemVariables.of(p,filled);check(vars.length==10&&vars[1]==1000&&vars[3]==4,"Native fire rune icon and count for "+id);
            f.run(2);f.button(row[1],3);f.drain();check(f.amount(row[1])==1,"Check runes keeps contents for "+id);
            f.run(2);retrieve(f,row[1]);f.drain();check(f.amount(id)==1&&f.amount(554)==1000&&f.amount(row[1])==0,"Encrypted retrieve reseals "+id);
        }
        check(variants==27,"All 27 colour and size variants covered");
        f.clear();f.give(52215,1);f.give(554,Integer.MAX_VALUE);f.run(2);f.use(554,52215);f.drain();
        Item large=p.getInventory().getItem(f.slot(52217));check(Native950RunePouches.data(large).amount(0)==Integer.MAX_VALUE,"Current max stack accepted");
        check(Native950ItemVariables.of(p,large)[1]==Integer.MAX_VALUE,"Tooltip carries current max stack without signed overflow");
        f.give(565,1000);f.run(2);f.use(565,52217);f.drain();f.run(2);f.button(52217,2);f.drain();
        check(p.getEquipment().getItem(Equipment.SLOT_ARROWS)!=null&&p.getEquipment().getItem(Equipment.SLOT_ARROWS).getId()==52217,"Encrypted Wear equips grasping pouch");
        Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);check(Native950Magic.setAutocast(p,14822),"Blood Barrage selected");
        Native950Magic.Spell spell=Native950Magic.selected(p);check(Native950Magic.cost(p,spell)!=null,"Spell admission sees equipped pouch runes");
        check(Native950CombatRuneCost.pay(p,spell,rolls(.0,.25)),"Non-saving combat roll pays bill");
        check(Native950RunePouches.stored(p,554)==Integer.MAX_VALUE-5L&&Native950RunePouches.stored(p,565)==998,"One Blood Barrage bill removed from stored runes");
        check(Native950CombatRuneCost.pay(p,spell,rolls(.0,Math.nextDown(.25))),"Grasping save roll accepted");
        check(Native950RunePouches.stored(p,565)==998,"Grasping saves entire bill at below 25 percent");
        Native950CombatRuneCost.Bill bill=Native950CombatRuneCost.capture(p,spell);check(bill!=null,"Capture payable pouch bill");
        Item worn=p.getEquipment().getItem(13);p.getEquipment().getItems().set(13,null);check(!bill.pay(p,rolls(.9)),"Even a free combat roll cannot cast after pouch removal");p.getEquipment().getItems().set(13,worn);
        Native950Containers c=Native950Skilling.containers(p);Native950Save save=c.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());
        Native950ItemState state=save.itemStates().at(Native950ItemStates.EQUIPMENT,13);Item restored=Native950ItemState.decode(state.encode()).materialize(52217,1);
        check(Native950ItemState.same(worn,restored),"Saved equipped pouch retains UUID and all rune stacks");
        java.nio.file.Path directory=java.nio.file.Files.createTempDirectory(Paths.get("build"),"rune-pouch-save-");
        Native950SaveStore store=new Native950SaveStore(directory);store.save(save);Native950Save loaded=store.load(p.getUsername());
        check(loaded.itemStates().equals(save.itemStates()),"Real save codec and disk reload preserve pouch metadata");
        check(c.unequip(13,52217).moved==1,"Remove filled pouch");int slot=f.slot(52217);check(c.deposit(slot,52217,1).moved==1,"Bank filled pouch");check(Native950Magic.cost(p,spell)==null,"Banked pouch cannot supply a spell");check(c.withdraw(0,52217,1).moved==1,"Withdraw same pouch");
        check(Native950RunePouches.stored(p,565)==998,"Bank withdrawal retains remaining contents");
        crafting(f);
        f.drain();check(f.transport.terminalFailure()==null,"Native transport remains healthy");
    }}
    private static void crafting(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;f.clear();f.level(Skills.RUNECRAFTING,99);f.give(47661,130);f.run(2);double xp=f.xp(Skills.RUNECRAFTING);
        f.button(47661,1);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==7715,"Weave thread opens actual native pouch category");
        select(f,38450);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);
        check(f.amount(38450)==1&&f.amount(47661)==100,"Native Make weaves one small pouch from 30 thread");check(f.xp(Skills.RUNECRAFTING)==xp+1500,"Small pouch awards 1500 base XP");
        f.run(2);f.button(47661,1);select(f,38452);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(8);
        check(f.amount(38452)==1&&f.amount(47661)==0,"Native Make weaves large pouch from 100 thread");check(f.xp(Skills.RUNECRAFTING)==xp+11500,"Large pouch awards 10000 base XP");
        f.give(554,1000);f.run(2);f.use(554,38452);f.drain();Item before=p.getInventory().getItem(f.slot(38453));java.util.UUID uuid=Native950ItemState.capture(before).instanceId();
        f.give(1763,1);f.run(2);f.use(1763,38453);f.drain();check(f.amount(44393)==1&&f.amount(1763)==0,"Encrypted dye recolours filled pouch");
        check(Native950RunePouches.stored(p,554)==1000&&uuid.equals(Native950ItemState.capture(p.getInventory().getItem(f.slot(44393))).instanceId()),"Dye retains rune custody and UUID");
        f.give(52329,2000);f.give(47661,15);f.run(2);f.button(52329,1);check(f.menu().isNativeOpen(),"Croesus flakes open native production");select(f,52236);f.response(1370,30);f.run(8);
        check(f.amount(52238)==1&&f.amount(44393)==0&&f.amount(52329)==0&&f.amount(47661)==0,"Native upgrade keeps colour and consumes exact materials");
        check(Native950RunePouches.stored(p,554)==1000&&uuid.equals(Native950ItemState.capture(p.getInventory().getItem(f.slot(52238))).instanceId()),"Grasping upgrade preserves contents and UUID");
        check(f.xp(Skills.RUNECRAFTING)==xp+21500,"Grasping upgrade awards 10000 base XP once");
        f.give(3188,1);f.run(2);f.use(3188,52238);f.drain();check(f.amount(52217)==1&&Native950RunePouches.stored(p,554)==1000,"Cleaning cloth removes grasping colour without losing runes");
    }
    private static void select(Native950ProductionUiAcceptance.Fixture f,int output){
        Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());check(category!=null,"Production category exists");
        for(int i=0;i<category.displayIds.length;i++)if(Native950ProductionUiCatalog.outputId(category.displayIds[i])==output){f.nativeButton(1371,22,1+4*i,category.displayIds[i]);check(Native950ProductionUiCatalog.outputId(f.menu().selectedDisplayId())==output,"Native product selection "+output);return;}
        throw new AssertionError("Missing native product "+output);
    }
    private static Item filled(int id,int rune,int amount){int[] ids=new int[Native950RunePouches.row(id)[2]],counts=new int[ids.length];java.util.Arrays.fill(ids,-1);ids[0]=rune;counts[0]=amount;return Native950RunePouches.with(new Item(id),new Native950RunePouches.Data(ids,counts));}
    private static void bank(){try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
        Player p=f.player;f.seed(28,new Item(554,100));p.getInventory().items.set(0,filled(38450,554,1000));f.nextTick();f.nextTick();
        long rejected=f.input.snapshot().rejectedActions;f.button(15,0,38451,9);f.nextTick();
        check(f.input.snapshot().rejectedActions==rejected,"Native bank Retrieve runes operation accepted");
        check(p.getBank().bankTabs[0][f.bankSlot(554)].getAmount()==1100&&p.getInventory().getItem(0).getId()==38450,"Bank retrieval bypasses full backpack and reseals pouch");
        f.seed(28,new Item(554,Integer.MAX_VALUE-3));p.getInventory().items.set(0,filled(38450,554,10));f.nextTick();f.nextTick();f.button(15,0,38451,9);f.nextTick();
        check(p.getBank().bankTabs[0][f.bankSlot(554)].getAmount()==Integer.MAX_VALUE&&Native950RunePouches.data(p.getInventory().getItem(0)).amount(0)==7,"Bank stack overflow leaves excess inside exact pouch");
        f.seed(28,new Item(554,100));Item before=filled(38450,554,10);p.getInventory().items.set(0,before);f.nextTick();f.nextTick();
        p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
        check(!Native950RunePouchBank.retrieve(p,0,()->true)&&p.getInventory().getItem(0)==before&&p.getBank().bankTabs[0][f.bankSlot(554)].getAmount()==100,"Bank controller veto preserves both stores");p.getControlerManager().forceStop();
        check(f.transport.terminalFailure()==null,"Bank pouch routes retain healthy transport");
    }}
    private static void retrieve(Native950ProductionUiAcceptance.Fixture f,int id){
        int hash=(1473<<16)|5;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);
        b.writeByte((49+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(f.slot(id));f.send(b);
    }
    static Native950MeleeCombat.Rolls rolls(double... values){return new Native950MeleeCombat.Rolls(){int index;public boolean accurate(long a,long d){return true;}public boolean hits(double c){return true;}public int damage(int max){return 0;}public double round(){return 1;}public double unit(){return values[Math.min(index++,values.length-1)];}};}
}
