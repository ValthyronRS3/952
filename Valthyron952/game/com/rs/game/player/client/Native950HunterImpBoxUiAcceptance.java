package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted original478 and one-commit remote bank custody; no listener or account writes. */
public final class Native950HunterImpBoxUiAcceptance {
    private static int checks,inputs;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("imp-bank")){run(f);}return null;}).get(150,TimeUnit.SECONDS);
        System.out.println("PASS native imp banking478: "+checks+" checks / "+inputs+" encrypted inputs; original selector, exact charge/item/whole-stack custody, typed metadata, notes, bank capacity, refusal, callbacks and stale ownership.");System.exit(0);
    }
    static void setup(Native950InventionP2Fixture f,Item item){f.input.walking();f.player.getControlerManager().forceStop();f.player.setCanPvp(false);f.player.setTeleBlockDelay(0);f.player.setLocation(new WorldTile(3217,3258,0));f.clearInventory();f.player.getBank().bankTabs=new Item[][]{new Item[0]};f.player.getInventory().items.set(7,new Item(10027));f.player.getInventory().items.set(3,item);f.player.getInventory().refresh();f.run(2);f.reset();}
    static void open(Native950InventionP2Fixture f){int id=f.player.getInventory().getItem(7).getId();int op=f.option(id,"Bank");check(op>0,"Actual Bank cache option");f.item(id,op);inputs++;}
    static void click(Native950InventionP2Fixture f,int slot,int id,int op){f.button(478,1,slot,id,op);inputs++;}
    static int bank(Native950InventionP2Fixture f,int id){int count=0;for(Item i:f.player.getBank().bankTabs[0])if(i.getId()==id)count+=i.getAmount();return count;}
    static boolean direct(Native950InventionP2Fixture f){Item item=f.player.getInventory().getItem(3);return Native950HunterImpBox.use(f.player,3,item.getId(),7,10027);}
    static void run(Native950InventionP2Fixture f)throws Exception{
        Native950HunterImpBoxUi.verify();List<Native950Packets.Packet> packets=new ArrayList<>();f.channel.pipeline().addLast("imp-packets",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext c,Object o,ChannelPromise p)throws Exception{if(o instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)o);super.write(c,o,p);}});
        setup(f,new Item(1511));f.player.getInventory().items.set(4,new Item(314,50));f.run(1);packets.clear();open(f);
        check(Native950HunterImpBoxUi.isOpen(f.player)&&f.opened(478)&&f.last(701)!=null,"Bank opens original form and real inventory renderer");
        check(has(packets,Native950Packets.interfaceEvents(478,1,0,27,6))&&has(packets,Native950Packets.interfaceEvents(478,6,-1,-1,2)),"Native Deposit/Examine/Close actor masks");
        click(f,7,10027,1);check(bank(f,10027)==0&&f.amount(10027)==1,"Selected source cannot bank itself");
        click(f,3,314,1);check(bank(f,1511)==0&&f.amount(10027)==1,"Forged item identity cannot spend charge");
        click(f,3,1511,2);check(bank(f,1511)==0&&f.amount(10027)==1,"Native Examine has no custody effect");
        click(f,3,1511,1);check(bank(f,1511)==1&&f.amount(1511)==0&&f.player.getInventory().getItem(7).getId()==10028,"First real Deposit atomically banks item and changes selected box");
        check(Native950HunterImpBoxUi.isOpen(f.player)&&has(packets,Native950Packets.interfaceText(478,0,"Select an item or stack of items to deposit. <br>You can deposit up to 1 item or stack.")),"Original form remains with one charge");
        click(f,4,314,1);check(bank(f,314)==50&&f.amount(314)==0&&f.amount(10025)==1&&!Native950HunterImpBoxUi.isOpen(f.player),"Second deposit banks whole stack and returns empty box");
        click(f,4,314,1);check(bank(f,314)==50&&f.amount(10025)==1,"Retired-grid replay cannot duplicate");
        setup(f,new Item(1511));f.player.getInventory().items.set(4,new Item(1511));open(f);click(f,3,1511,1);check(bank(f,1511)==1&&f.amount(1511)==1,"Only selected non-stackable goes to bank");
        f.input.walking();check(!Native950HunterImpBoxUi.isOpen(f.player),"Walking closes form");
        setup(f,new Item(1512,31));open(f);click(f,3,1512,1);check(bank(f,1511)==31&&bank(f,1512)==0,"Whole noted stack banks as authoritative unnoted link");
        Item augmented=Native950InventionPerksAcceptance.augmented(4151,81960,new int[]{30,3},new int[]{4,2});Native950ItemState state=Native950ItemState.capture(augmented);
        setup(f,augmented);open(f);click(f,3,augmented.getId(),1);Item stored=f.player.getBank().bankTabs[0][0];check(state.equals(Native950ItemState.capture(stored)),"Native Bank preserves augmented UUID XP and both perks");
        Native950Save saved=Native950Skilling.containers(f.player).saveSnapshot("imp-bank",3217,3258,0);java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
        Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"imp-bank");check(saved.changedSections(restored).isEmpty(),"Full saved-character codec retains banked typed state");
        check(Native950Skilling.containers(f.player).withdraw(0,stored.getId(),1).moved==1&&state.equals(Native950ItemState.capture(f.player.getInventory().getItem(0))),"Withdraw retains original typed instance");
        Item travel=new Item(41076);travel.setCharges(7);travel.generateUUID();state=Native950ItemState.capture(travel);setup(f,travel);check(direct(f)&&state.equals(Native950ItemState.capture(f.player.getBank().bankTabs[0][0])),"Use-on preserves charged travel item state");
        setup(f,new Item(1511));f.player.getBank().bankTabs=new Item[][]{{new Item(1511,0)}};check(direct(f)&&f.player.getBank().bankTabs[0].length==1&&bank(f,1511)==1,"Ordinary placeholder reused");
        setup(f,Native950ItemState.copy(augmented));f.player.getBank().bankTabs=new Item[][]{{new Item(augmented.getId(),0)}};check(direct(f)&&f.player.getBank().bankTabs[0].length==1&&stateDifferent(f,augmented),"Typed placeholder reused without loss");
        setup(f,new Item(314,5));f.player.getBank().bankTabs=new Item[][]{{new Item(314,Integer.MAX_VALUE-3)}};check(!direct(f)&&f.amount(314)==5&&f.amount(10027)==1&&bank(f,314)==Integer.MAX_VALUE-3,"Whole-stack overflow refuses all instead of wasting a charge");
        setup(f,new Item(1511));List<Item> full=new ArrayList<>();for(Native950GuidePrices.Row row:Native950GuidePrices.rows().values())if(row.id!=1511){full.add(new Item(row.id));if(full.size()==Bank.MAX_BANK_SIZE)break;}
        check(full.size()==Bank.MAX_BANK_SIZE,"Real full bank fixture");f.player.getBank().bankTabs=new Item[][]{full.toArray(new Item[0])};check(!direct(f)&&f.amount(1511)==1&&f.amount(10027)==1,"Full bank preserves item and charge");
        for(int energy:Native950HunterRareImplings.ENERGY){setup(f,new Item(energy,10));boolean success=direct(f);check(success==(energy==31312),"Actual divine-energy exception "+energy);check(success?bank(f,energy)==10:f.amount(10027)==1&&f.amount(energy)==10,"Energy refusal/exact delivery "+energy);}
        setup(f,new Item(18159));check(!direct(f)&&f.amount(18159)==1&&f.amount(10027)==1,"Dungeoneering items cannot escape via imp");
        setup(f,new Item(43254));check(!direct(f)&&f.amount(43254)==1,"Unbankable native lamp refused");
        setup(f,new Item(1511));f.player.setAttackedBy(f.player);f.player.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis()+60000);check(!direct(f)&&f.amount(10027)==1,"Under-attack refusal keeps box and item");f.player.setAttackedBy(null);f.player.setAttackedByDelay(0);
        setup(f,new Item(1511));f.player.setTeleBlockDelay(60000);check(!direct(f)&&!Native950HunterImpBoxUi.open(f.player,7,10027),"Teleblock closes transport route");
        setup(f,new Item(1511));f.player.setLocation(new WorldTile(3100,3900,0));f.player.setCanPvp(true);check(!direct(f),"PvP-enabled high Wilderness refuses imp");f.player.setCanPvp(false);check(direct(f),"Opted-out high Wilderness permits imp");
        for(int mode=0;mode<7;mode++){
            setup(f,new Item(1511));open(f);final int which=mode;final int[] nested={-1};
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){
                if(id!=1511)return true;
                if(which==0)return false;
                if(which==1)f.player.getInventory().items.set(3,new Item(1511));
                if(which==2)f.player.getInventory().items.set(7,new Item(10027));
                if(which==3)f.player.getBank().bankTabs=new Item[][]{{new Item(314,9)}};
                if(which==4)Native950HunterImpBoxUi.close(f.player);
                if(which==5)f.player.setTeleBlockDelay(60000);
                if(which==6)nested[0]=direct(f)?1:0;
                return true;
            }});
            // Open captured the former controller; use-on still tests each hostile transaction callback.
            boolean success=Native950HunterImpBox.transfer(f.player,7,3,1511,()->which!=4||Native950HunterImpBoxUi.isOpen(f.player));
            check(success==(mode==6),"Controller mutation/refusal "+mode);check(mode==6?bank(f,1511)==1&&f.amount(10028)==1&&nested[0]==0:f.amount(1511)==1&&f.amount(10027)==1&&bank(f,1511)==0,"Atomic callback conservation "+mode);
        }
        setup(f,new Item(1511));open(f);f.player.getInventory().items.set(7,new Item(10027));f.run(1);check(!Native950HunterImpBoxUi.isOpen(f.player),"Equal-ID source replacement closes form");
        setup(f,new Item(1511));open(f);f.button(478,6,-1,-1,1);inputs++;check(!Native950HunterImpBoxUi.isOpen(f.player)&&f.amount(10027)==1,"Original Close leaves charges untouched");
        setup(f,new Item(1511));open(f);java.lang.reflect.Field key=Native950InventionScreens.class.getDeclaredField("KEY");key.setAccessible(true);f.player.getTemporaryAttributtes().put(key.get(null),new Native950InventionScreens.Central(478,f.channel));Native950HunterImpBoxUi.close(f.player);check(Native950InventionScreens.isOpen(f.player,478),"Stale close cannot unmount newer same-face owner");Native950InventionScreens.closeAll(f.player);
    }
    static boolean stateDifferent(Native950InventionP2Fixture f,Item original){return Native950ItemState.capture(original).equals(Native950ItemState.capture(f.player.getBank().bankTabs[0][0]));}
    static boolean has(List<Native950Packets.Packet> packets,Native950Packets.Packet expected){for(Native950Packets.Packet p:packets)if(p.type()==expected.type()&&Arrays.equals(p.payload(),expected.payload()))return true;return false;}
}
