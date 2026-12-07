package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual encrypted1615 controls, per-group drop behavior, saved migration and exact physical spring custody. */
public final class Native950InventionSpringUiAcceptance {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static Native950InventionDeviceState state(Player p){return Native950InventionDeviceState.of(p);}
    static void button(Native950InventionP2Fixture f,int c){button(f,c,1);}
    static void button(Native950InventionP2Fixture f,int c,int op){f.run(1);f.button(1615,c,-1,-1,op);f.run(1);}
    static void open(Native950InventionP2Fixture f,int tier){int id=Native950InventionSpringCleaner.CLEANERS[tier];f.item(id,f.option(id,"Operate"));f.run(3);check(Native950InventionSpringUi.opened(f.player),"Encrypted Operate opens tier"+tier);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("spring-ui")){run(f);}return null;}).get(240,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduler failure");System.out.println("PASS: "+checks+" native spring cleaner UI/group/save/custody checks.");
    }
    static void run(Native950InventionP2Fixture f)throws Exception{
        Player p=f.player;f.inventor();f.give(34773,1);Native950InventionDeviceState s=state(p);s.modes[0]=1;s.modes[1]=2;s.modes[2]=1;s.modes[3]=2;s.salvageMode=2;Native950InventionDeviceState.save(p);
        byte[] legacy=s.encode();open(f,5);check(s.springGroups==null&&Arrays.equals(legacy,s.encode()),"Opening does not rewrite legacy mode bytes");
        check(p.getInterfaceManager().getInterfaceParentId(1615)==(1477<<16|736),"Native1615 central mount");
        check(f.scripts.stream().anyMatch(x->x.id==11325)&&f.scripts.stream().anyMatch(x->x.id==11328),"Cache-authored icons/title and upgrade-bar scripts sent");
        check(f.scripts.stream().anyMatch(x->x.id==11322&&x.args.length==1&&x.i(0)==(1615<<16|10)),"Salvage noted panel initializer receives its native component argument");
        check(f.scripts.stream().anyMatch(x->x.id==11322&&x.args.length==1&&x.i(0)==(1615<<16|245)),"Item noted panel initializer receives its native component argument");
        for(int component:Native950InventionSpringUi.NOTED_BUTTONS)check(f.scripts.stream().anyMatch(x->x.id==2559&&x.args.length==1&&x.i(0)==(1615<<16|component)),"Authoritative noted graphic refresh"+component);
        for(int n=0;n<60;n++)check(p.getVarsManager().getBitValue(Native950InventionSpringUi.GROUP_BITS[n])==Native950InventionSpringCleaner.mode(s,n),"Legacy category projects to native group"+n);
        button(f,275); // Research radio, then each ordinary group independently.
        for(int n=0;n<60;n++){
            if(n==20){button(f,429);button(f,263);}
            int before=Native950InventionSpringCleaner.mode(s,n);button(f,Native950InventionSpringUi.GROUP_BUTTONS[n]);
            int after=before==1?0:1;check(s.springGroups!=null&&s.springGroups[n]==after,"Native selected group toggles"+n);
            check(p.getVarsManager().getBitValue(Native950InventionSpringUi.GROUP_BITS[n])==after,"Group varbit updates"+n);
        }
        for(int n=0;n<9;n++){
            button(f,n<4?420:429);int mask=s.springNoted;button(f,Native950InventionSpringUi.NOTED_BUTTONS[n]);
            check(s.springNoted==(mask^(1<<n)),"Native noted switch"+n);button(f,Native950InventionSpringUi.NOTED_BUTTONS[n]);check(s.springNoted==mask,"Restore noted switch"+n);
        }
        // Only a selected group can consume its drops, including its noted policy.
        Arrays.fill(s.springGroups,0);s.springGroups[6]=1;s.springs=50;Native950InventionDeviceState.save(p);f.run(1);
        int black=Native950InventionSpringCleaner.itemNamed("Black dragonhide body"),blue=Native950InventionSpringCleaner.itemNamed("Blue dragonhide body");
        check(Native950InventionSpringCleaner.consume(p,new Item(black),new WorldTile(p)),"Enabled black group researches drop");
        check(!Native950InventionSpringCleaner.consume(p,new Item(blue),new WorldTile(p)),"Disabled blue group preserved separately");
        int noted=Native950InventionMachines.noted(black);s.springNoted&=~1;Native950InventionDeviceState.save(p);
        check(!Native950InventionSpringCleaner.consume(p,new Item(noted,2),new WorldTile(p)),"9001 noted policy excludes disabled noted leather");s.springNoted|=1;
        check(Native950InventionSpringCleaner.consume(p,new Item(noted,2),new WorldTile(p)),"9001 enabled noted leather processes actual stack");
        int tiny=Native950InventionSpringCleaner.itemNamed("Tiny plated iron salvage"),huge=Native950InventionSpringCleaner.itemNamed("Huge plated iron salvage");
        s.springGroups[25]=1;s.springGroups[29]=0;int coins=f.amount(995);
        check(Native950InventionSpringCleaner.consume(p,new Item(tiny),new WorldTile(p))&&f.amount(995)==coins+65,"Metal-major group25 correctly maps tiny iron");
        check(!Native950InventionSpringCleaner.consume(p,new Item(huge),new WorldTile(p)),"Separate salvage size remains off");
        f.run(1);button(f,411);button(f,384);check(s.muted,"Native mute switch saved");button(f,384);check(!s.muted,"Native mute restore");
        byte[] saved=s.encode();check(Native950InventionDeviceState.validSaved(saved),"Native extended state validates");
        Native950InventionDeviceState back=Native950InventionDeviceState.decode(saved);check(Arrays.equals(saved,back.encode()),"All60 modes and9 noted switches round trip");
        check(Native950InventionDeviceState.validSaved(legacy)&&Arrays.equals(legacy,Native950InventionDeviceState.decode(legacy).encode()),"Existing section1..4 bytes unchanged");
        for(int n=saved.length-63;n<saved.length;n++)check(!Native950InventionDeviceState.validSaved(Arrays.copyOf(saved,n)),"Truncated grid refuses custody at"+n);
        byte[] invalid=saved.clone();invalid[invalid.length-1]=(byte)255;invalid[invalid.length-2]=(byte)255;check(!Native950InventionDeviceState.validSaved(invalid),"Out-of-range noted mask refused");
        byte[] opaque=Arrays.copyOf(saved,saved.length+5);opaque[saved.length]=99;opaque[saved.length+2]=2;opaque[saved.length+3]=7;opaque[saved.length+4]=9;
        check(Arrays.equals(opaque,Native950InventionDeviceState.decode(opaque).encode()),"Unknown bounded device section preserved");
        Native950InventionScreens.closeAll(p);f.clearInventory();f.give(31612,1);s.springsUsed=0;s.springs=0;s.springGroups=new int[60];Native950InventionDeviceState.save(p);open(f,0);
        button(f,429);button(f,263);button(f,Native950InventionSpringUi.GROUP_BUTTONS[20]);check(s.springGroups[20]==0,"Base cleaner cannot enable High Alch");
        button(f,11);check(s.springNoted==511,"Base cleaner cannot change hidden noted switches");
        button(f,411);f.give(36090,150);f.give(31613,200);f.run(1);button(f,330);check(Native950InventionSpringUi.inputActive(p),"Native quick upgrade owns numeric prompt");
        f.count(200L);f.run(1);check(s.springsUsed==200&&s.springs==0&&f.amount(34769)==1,"Typed200 upgrades cleaner without charge gain");
        check(f.amount(36090)==0&&f.amount(31613)==150,"Quick upgrade accepts tight and ordinary springs in backpack order");
        check(Native950InventionSpringUi.opened(p),"Authorized item replacement retains same open upgrade window");
        f.count(200L);check(s.springsUsed==200,"Unarmed replay cannot spend again");
        f.give(36090,10000);f.run(1);button(f,330,2);check(s.springsUsed==10000&&s.springs==0&&f.amount(34773)==1,"Native Add all caps cumulative10000 and upgrades through tiers");
        check(f.amount(36090)==200&&f.amount(31613)==150,"Max upgrade leaves unused springs");
        button(f,330,2);check(s.springsUsed==10000&&f.amount(36090)+f.amount(31613)==350,"Fully upgraded button inert");
        Native950InventionScreens.closeAll(p);f.clearInventory();f.give(31612,1);f.give(31613,200);s.springsUsed=0;Native950InventionDeviceState.save(p);open(f,0);button(f,411);
        button(f,330);f.give(995,1);f.count(100L);check(s.springsUsed==0&&f.amount(31613)==200,"Changed inventory invalidates typed upgrade");
        button(f,330);f.count(-1L);check(s.springsUsed==0,"Negative typed upgrade inert");button(f,330);f.count(2147483648L);check(s.springsUsed==0,"Overflow typed upgrade inert");
        button(f,330);io.netty.buffer.ByteBuf escape=io.netty.buffer.Unpooled.buffer(1);escape.writeByte((11+f.clientCipher.getAsInt())&255);f.send(escape);
        check(!Native950InventionSpringUi.inputActive(p),"Escape cancels native upgrade prompt");f.count(100L);check(s.springsUsed==0,"Cancelled prompt cannot replay");
        button(f,330);f.run(101);f.count(100L);check(s.springsUsed==0,"Expired input cannot consume springs");
        button(f,330);p.getInventory().items.set(f.slot(31612),new Item(31612));f.count(100L);check(s.springsUsed==0,"Equal device replacement invalidates window");
        Native950InventionScreens.closeAll(p);custody(f);s=state(p);
        // Separate equipped device custody works, but a physically replaced pocket item invalidates its controls.
        f.clearInventory();p.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(34773));Native950InventionSpringUi.open(p,-1,34773);
        check(Native950InventionSpringUi.opened(p),"Equipped upgraded cleaner opens native window");
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(34773));button(f,275);check(!Native950InventionSpringUi.opened(p),"Replaced pocket item invalidates window");
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,null);f.give(31612,1);open(f,0);WorldTile origin=new WorldTile(p);p.setLocation(origin.transform(1,0,0));button(f,275);
        check(!Native950InventionSpringUi.opened(p),"Walking invalidates late controls");p.setLocation(origin);open(f,0);button(f,522);check(!Native950InventionSpringUi.opened(p),"Native close retires window");
    }
    static void custody(Native950InventionP2Fixture f){
        Player p=f.player;Native950InventionDeviceState s=state(p);f.clearInventory();f.give(31612,1);f.give(31613,200);s.springs=249999;s.springsUsed=0;Native950InventionDeviceState.save(p);
        check(Native950InventionSpringCleaner.addSprings(p,31613,200)==1&&s.springs==250000&&f.amount(31613)==199,"Charge transaction caps250000 exactly");
        check(Native950InventionSpringCleaner.addSprings(p,31613,1)==0&&f.amount(31613)==199,"Full cleaner cannot debit another spring");
        s.springs=0;Native950InventionDeviceState.save(p);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
        check(Native950InventionSpringCleaner.addSprings(p,31613,5)==0&&s.springs==0&&f.amount(31613)==199,"Controller refusal preserves charges/input");p.getControlerManager().removeControlerWithoutCheck();
        final int slot=f.slot(31613);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){p.getInventory().items.set(slot,new Item(31613,199));return true;}});
        check(Native950InventionSpringCleaner.quickUpgrade(p)==0&&s.springsUsed==0&&f.amount(31613)==199,"Equal spring stack replacement refuses prepared upgrade");p.getControlerManager().removeControlerWithoutCheck();
        final int cleaner=f.slot(31612);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){p.getInventory().items.set(cleaner,new Item(31612));return true;}});
        check(Native950InventionSpringCleaner.quickUpgrade(p)==0&&s.springsUsed==0&&f.amount(31613)==199,"Equal cleaner replacement refuses prepared upgrade");p.getControlerManager().removeControlerWithoutCheck();
        Native950FeatureState good=Native950FeatureState.stored(p);Native950FeatureState.put(p,79,new byte[]{9,1,2});
        check(Native950InventionSpringCleaner.quickUpgrade(p)==0&&f.amount(31613)==199,"Unsupported saved device version does not debit");good.commit(p);
    }
}
