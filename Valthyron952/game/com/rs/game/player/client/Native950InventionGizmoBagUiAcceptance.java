package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Native encrypted1900 controls and exact perk-bearing item custody. */
public final class Native950InventionGizmoBagUiAcceptance {
    static int checks;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static Item gizmo(int id,int rank){return Native950InventionPocketDevicesAcceptance.builtGizmo(id,Native950InventionPerks.PRECISE,rank);}
    static void click(Native950InventionP2Fixture f,int c,int slot,int id,int option){f.run(1);f.button(1900,c,slot,id,option);f.run(1);}
    static void click(Native950InventionP2Fixture f,int c){click(f,c,-1,-1,1);}
    static void open(Native950InventionP2Fixture f,int bag){f.item(bag,f.option(bag,"Open"));f.run(2);check(Native950InventionGizmoBagUi.opened(f.player),"Encrypted bag Open mounts1900");}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{
            try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("gizmo-bag-ui")){run(f);}return null;
        }).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler errors");System.out.println("PASS: "+checks+" gizmo bag controls, ownership, exact item states and saved custody checks.");
    }
    static void run(Native950InventionP2Fixture f)throws Exception{
        Player p=f.player;f.inventor();Native950InventionDiscovery.discoverAll(p);f.clearInventory();f.give(41089,1);
        Item first=gizmo(36720,5),second=gizmo(36722,3);p.getInventory().items.set(1,first);p.getInventory().items.set(2,second);f.give(1511,1);p.getInventory().refresh();f.run(2);
        Item firstCopy=Native950ItemState.copy(first),secondCopy=Native950ItemState.copy(second);
        open(f,41089);check(f.opened(1900)&&f.last(13652)!=null,"Native interface and capacity lock script sent");
        check((p.getVarsManager().getValue(7255)&3)==1,"Backpack mask dims bag but admits built gizmo");
        click(f,2,1,36720,2);check(f.last(12189)!=null&&Native950InventionGizmoBag.stored(p)==0,"Check perks renders native row without moving item");
        click(f,2,1,36720,1);check(Native950InventionGizmoBag.stored(p)==1&&f.amount(36720)==0,"Backpack grid deposits selected gizmo");
        check(Native950ItemState.same(Native950ItemState.decode(Native950InventionDeviceState.of(p).bagStates.get(0)).materialize(36720,1),firstCopy),"Stored exact perks/rank/UUID");
        click(f,3,0,36722,1);check(Native950InventionGizmoBag.stored(p)==1,"Wrong item claim cannot withdraw stored index");
        click(f,3,0,36720,2);check(Native950InventionGizmoBagUi.view(p).selected==0,"Stored Check perks selects matching gizmo");
        click(f,26);check(Native950InventionGizmoBag.stored(p)==2&&f.amount(1511)==1,"Native Deposit all admits only built gizmos");
        click(f,3,0,36720,1);check(Native950InventionGizmoBag.stored(p)==1&&Native950ItemState.same(p.getInventory().getItem(f.slot(36720)),firstCopy),"Native Withdraw restores exact first gizmo");
        click(f,18);check(Native950InventionGizmoBag.stored(p)==0&&Native950ItemState.same(p.getInventory().getItem(f.slot(36722)),secondCopy),"Native Withdraw all restores exact remainder");
        f.clearInventory();f.give(41089,1);for(int i=1;i<=11;i++)p.getInventory().items.set(i,gizmo(36724,1));p.getInventory().refresh();f.run(2);
        click(f,26);check(Native950InventionGizmoBag.stored(p)==10&&f.amount(36724)==1,"Small bag capacity10 preserves11th gizmo");
        check(!Native950InventionGizmoBag.deposit(p,41090,f.slot(36724)),"Claimed medium tier without carried medium bag refused");
        Native950Containers containers=Native950Skilling.containers(p);
        check(Native950InventoryDestroy.offer(p,containers,f.slot(41089),41089,"Destroy").plan==null,"Inventory Destroy refuses a nonempty bag");
        for(int i=1;i<28;i++)p.getInventory().items.set(i,new Item(1511));p.getInventory().refresh();f.run(1);click(f,18);
        check(Native950InventionGizmoBag.stored(p)==10&&f.amount(1511)==27,"Full backpack preserves all stored gizmos");
        p.getInventory().items.set(1,null);click(f,18);check(Native950InventionGizmoBag.stored(p)==9&&f.amount(36724)==1,"Withdraw all uses available room and leaves remainder");
        byte[] before=Native950InventionDeviceState.of(p).encode();Native950InventionScreens.closeAll(p);
        p.getInventory().items.set(0,null);f.run(1);check(!Native950InventionGizmoBag.withdraw(p,0)&&Arrays.equals(before,Native950InventionDeviceState.of(p).encode()),"Missing bag cannot withdraw per-player custody");
        p.getInventory().items.set(0,new Item(41090));f.run(1);check(Native950InventionGizmoBag.deposit(p,41090,1)&&Native950InventionGizmoBag.stored(p)==10,"Replacement medium bag accesses saved contents");
        p.getInventory().items.set(1,gizmo(50177,6));p.getInventory().refresh();f.run(1);
        check(Native950InventionGizmoBag.deposit(p,41090,1)&&Native950InventionGizmoBag.stored(p)==11,"Medium bag holds11th ancient gizmo");
        before=Native950InventionDeviceState.of(p).encode();Native950FeatureState features=Native950FeatureState.capture(p);features.restore(p);Native950InventionDeviceState.forget(p);
        check(Arrays.equals(before,Native950InventionDeviceState.of(p).encode()),"Feature restore retains exact ordered gizmo states");
        check(Native950InventionDeviceState.validSaved(before),"Valid saved device state accepted");
        byte[] corrupt=before.clone();corrupt[corrupt.length-1]=(byte)255;check(!Native950InventionDeviceState.validSaved(corrupt),"Invalid siphon mask blocks device-state loss");
        check(!Native950InventionDeviceState.validSaved(Arrays.copyOf(before,before.length-1)),"Truncated reservoir refused");
        check(!Native950InventionDeviceState.validSaved(Arrays.copyOf(before,18)),"Truncation at a section boundary cannot silently erase later bags");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
        Native950FeatureState.EMPTY.with(79,corrupt).encode(out);out.close();boolean refused=false;
        try{Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));}catch(Native950FeatureState.CustodyException expected){refused=true;}
        check(refused,"Full character decoder refuses corrupt economic device state");
        Native950InventionDeviceState duplicate=Native950InventionDeviceState.decode(before);duplicate.bagIds.add(duplicate.bagIds.get(0));duplicate.bagStates.add(duplicate.bagStates.get(0));
        check(!Native950InventionDeviceState.validSaved(duplicate.encode()),"Duplicate stored gizmo UUID refused");
        byte[] unknown=Arrays.copyOf(before,before.length+6);unknown[before.length]=85;unknown[before.length+2]=3;unknown[before.length+3]=1;unknown[before.length+4]=2;unknown[before.length+5]=3;
        check(Native950InventionDeviceState.validSaved(unknown)&&Arrays.equals(unknown,Native950InventionDeviceState.decode(unknown).encode()),"Unknown bounded device sections survive subsequent writes");
        // Controller decisions happen before either stored custody or the exact inventory exchange commits.
        p.getInventory().items.set(1,null);p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
        check(!Native950InventionGizmoBag.withdraw(p,0)&&Arrays.equals(before,Native950InventionDeviceState.of(p).encode()),"Controller refusal preserves exact stored gizmo");p.getControlerManager().removeControlerWithoutCheck();
        p.getInventory().items.set(1,gizmo(36720,1));Item source=p.getInventory().getItem(1);
        p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){p.getInventory().items.set(1,Native950ItemState.copy(source));return true;}});
        check(!Native950InventionGizmoBag.deposit(p,41090,1)&&Arrays.equals(before,Native950InventionDeviceState.of(p).encode()),"Equal replacement gizmo invalidates pending deposit");p.getControlerManager().removeControlerWithoutCheck();
        open(f,41090);WorldTile at=new WorldTile(p);p.setLocation(at.transform(1,0,0));click(f,18);
        check(!Native950InventionGizmoBagUi.opened(p)&&Arrays.equals(before,Native950InventionDeviceState.of(p).encode()),"Walking rejects stale native bag withdrawal");p.setLocation(at);
        open(f,41090);click(f,13);check(!Native950InventionGizmoBagUi.opened(p),"Native Close");
        ownership(f);
    }
    static void ownership(Native950InventionP2Fixture f){Player p=f.player;
        check(!Native950InventionGizmoBag.mayManufacture(p,41089)&&!Native950InventionGizmoBag.mayManufacture(p,41090)&&Native950InventionGizmoBag.mayManufacture(p,41091),"Carried medium admits only next-tier upgrade");
        f.clearInventory();p.getBank().addItem(new Item(41089),false);
        for(int id:new int[]{41089,41090,41091})check(!Native950InventionGizmoBag.mayManufacture(p,id),"Banked bag blocks duplicate or uncarried upgrade "+id);
        p.getBank().removeItem(new Item(41089));check(Native950InventionGizmoBag.mayManufacture(p,41089),"Destroyed/banked-away bag can be recrafted while contents persist");
        f.give(41089,1);check(Native950InventionGizmoBag.mayManufacture(p,41090),"Carried small bag can upgrade");f.give(41091,1);
        check(!Native950InventionGizmoBag.mayManufacture(p,41090),"Existing extra tier prevents another upgrade");
    }
}
