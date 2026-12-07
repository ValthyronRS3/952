package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real encrypted720 input plus transaction and full-outfit custody, against the paired cache. */
public final class Native950ArchaeologyTeleportUiAcceptance {
    static int checks,inputs;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("archaeology-teleport")){run(f);}return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS Archaeology teleport720: "+checks+" checks / "+inputs+" encrypted inputs; native pages, token/outfit custody, configuration and callback refusal; client rendering remains");System.exit(0);}
    static void reply(Native950InventionP2Fixture f,int child){Native950InventionConfirmUiAcceptance.response(f,720,child,-1);inputs++;}
    static void row(Native950InventionP2Fixture f,int row){reply(f,Native950ArchaeologyTeleportUi.BUTTONS[row]);}
    static boolean shown(Native950InventionP2Fixture f){return Native950ArchaeologyTeleportUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,720);}
    static void reset(Native950InventionP2Fixture f){Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().forceStop();f.player.unlock();f.player.stopAll();f.player.setNextWorldTile(new WorldTile(3217,3258,0));f.run(2);f.clearInventory();for(int at:Native950ArchaeologyTeleportUi.EQUIPMENT)f.player.getEquipment().getItems().set(at,null);f.level(Skills.ARCHAEOLOGY,120);f.run(2);f.reset();}
    static void token(Native950InventionP2Fixture f){f.give(49935,3);f.run(2);f.reset();f.item(49935,1);inputs++;check(shown(f),"Token opens720 from native backpack");}
    static void outfit(Native950InventionP2Fixture f){for(int i=0;i<5;i++)f.player.getEquipment().getItems().set(Native950ArchaeologyTeleportUi.EQUIPMENT[i],new Item(49941+i,1));f.player.getEquipment().refresh();f.run(2);}
    static void run(Native950InventionP2Fixture f){Native950ArchaeologyTeleportUi.verify();reset(f);token(f);
        Native950InventionP2Fixture.Script args=f.last(10890);check(args!=null&&args.i(0)==2&&args.s(3).equals("Digsites")&&args.s(5).equals("Collectors"),"Current two-category native page");
        check(!f.player.getDialogueManager().hasDialogue()&&f.opened(720)&&!f.opened(1188),"No chatbox substitute");
        f.button(720,1,-1,-1,1);inputs++;check(shown(f)&&Native950ArchaeologyTeleportUi.view(f.player).page==0,"Ordinary IF button cannot impersonate native pause selection");
        Native950InventionConfirmUiAcceptance.response(f,720,1,0);inputs++;check(Native950ArchaeologyTeleportUi.view(f.player).page==0,"Wrong slot cannot choose category");
        reply(f,44);check(shown(f)&&Native950ArchaeologyTeleportUi.view(f.player).page==0&&f.amount(49935)==3,"Hidden row cannot choose destination");
        row(f,0);args=f.last(10890);String[] sites={"Archaeology Campus","Kharid-et","Infernal Source","Everlight","Moonrise","Senntisten","Stormguard Citadel","Daemonheim","Warforge","Orthen"};
        check(args.i(0)==10,"All ten sites fit native screen");for(int i=0;i<10;i++)check(args.s(3+2*i).equals(sites[i]),"Wiki native digsite ordering "+i);
        row(f,0);check(f.amount(49935)==2&&!shown(f)&&f.player.getNextWorldTile()!=null,"Successful selected travel consumes exactly one");f.run(2);check(Math.abs(f.player.getX()-3336)<=8&&Math.abs(f.player.getY()-3378)<=8,"Campus arrival");row(f,0);check(f.amount(49935)==2,"Replay cannot debit token");
        reset(f);token(f);row(f,1);args=f.last(10890);check(args.i(0)==10&&args.s(3).equals("Art Critic Jacques")&&args.s(5).equals("Artiefax")&&args.s(21).equals("[More options]"),"Alphabetic collector first page");
        row(f,9);args=f.last(10890);check(args.i(0)==4&&args.s(3).equals("Velucia")&&args.s(5).equals("Wise Old Man")&&args.s(7).equals("Eblis"),"Collector continuation includes all documented destinations");row(f,3);check(Native950ArchaeologyTeleportUi.view(f.player).page==2,"Native more-options returns to first page");
        f.button(720,18,-1,-1,1);inputs++;check(!shown(f)&&f.amount(49935)==3,"Native close has no cost");
        reset(f);f.level(Skills.ARCHAEOLOGY,1);token(f);row(f,0);args=f.last(10890);check((args.i(1)&(1<<5))!=0,"Moonrise disabled below native level");row(f,4);check(f.amount(49935)==3&&shown(f),"Forged disabled site cannot travel or consume");
        reset(f);token(f);Item original=f.player.getInventory().getItem(f.slot(49935));Item copy=Native950ItemState.copy(original);f.player.getInventory().items.set(f.slot(49935),copy);row(f,0);check(f.amount(49935)==3&&!shown(f)&&f.player.getInventory().getItem(f.slot(49935))==copy,"Equal-copy token replacement invalidates menu");
        reset(f);token(f);f.input.walking();check(!shown(f)&&f.amount(49935)==3,"Walking cancels without debit");
        reset(f);token(f);f.player.getInventory().getItem(f.slot(49935)).setAmount(4);row(f,0);check(!shown(f)&&f.amount(49935)==4,"In-place stack amount change invalidates pending claim");
        reset(f);f.give(49935,3);f.run(2);final boolean[] stopped={false};f.player.getActionManager().setAction(new com.rs.game.player.actions.Action(){public boolean start(com.rs.game.player.Player p){return true;}public boolean process(com.rs.game.player.Player p){return true;}public int processWithDelay(com.rs.game.player.Player p){return 1;}public void stop(com.rs.game.player.Player p){stopped[0]=true;}});
        f.item(49935,1);inputs++;check(stopped[0]&&shown(f),"Opening teleport ends existing skilling action");
        reset(f);f.give(49935,3);f.run(2);f.player.getActionManager().setAction(new com.rs.game.player.actions.Action(){public boolean start(com.rs.game.player.Player p){return true;}public boolean process(com.rs.game.player.Player p){return true;}public int processWithDelay(com.rs.game.player.Player p){return 1;}public void stop(com.rs.game.player.Player p){Native950InventionScreens.openCentral(p,848,400,240);}});
        f.item(49935,1);inputs++;check(!shown(f)&&Native950InventionScreens.isOpen(f.player,848)&&f.amount(49935)==3,"Cleanup callback replacement is preserved");
        for(int mode=0;mode<5;mode++){reset(f);final int test=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile to){
            if(test==0)return false;if(test==1){int slot=player.getInventory().items.lookupSlot(49935);player.getInventory().items.set(slot,new Item(49935,3));}
            if(test==2)Native950InventionScreens.openCentral(player,720,400,240);
            if(test==3)check(!Native950ArchaeologyTeleportUi.open(player,0,player.getInventory().items.lookupSlot(49935)),"Reentrant opening refused");return true;}
            public boolean canDeleteInventoryItem(int id,int count){return test!=4;}});token(f);row(f,0);row(f,0);
            check(f.amount(49935)==(mode==3?2:3),"Teleport/delete callback debit safety "+mode);if(mode==2)check(Native950InventionScreens.isOpen(f.player,720),"Foreign same-face popup survives");}
        reset(f);outfit(f);check(Native950ArchaeologyWorn.worn(f.player,49941,"Teleport")&&shown(f),"Full outfit opens actual720, not667");row(f,1);row(f,9);row(f,0);check(f.player.getNextWorldTile()!=null&&!shown(f),"Hat supports collector destination");f.run(2);
        reset(f);outfit(f);check(Native950ArchaeologyWorn.worn(f.player,49941,"Teleport"),"Hat reopens");f.player.getEquipment().getItems().set(Native950ArchaeologyTeleportUi.EQUIPMENT[4],null);row(f,0);check(!shown(f)&&f.player.getNextWorldTile()==null,"Removing any outfit piece blocks stale teleport");
        reset(f);outfit(f);Native950ArchaeologyState.Progress state=Native950ArchaeologyState.progress(f.player);state.flags=0x15090015;state.excavated=987;Native950ArchaeologyState.store(f.player,state);
        byte[] raw=Native950FeatureState.stored(f.player).get(80),extra=Arrays.copyOf(raw,raw.length+3);extra[raw.length]=99;extra[raw.length+1]=12;extra[raw.length+2]=34;Native950FeatureState.put(f.player,80,extra);
        check(Native950ArchaeologyWorn.worn(f.player,49941,"Configure")&&shown(f),"Native Configure");row(f,1);row(f,9);row(f,0);byte[] after=Native950FeatureState.stored(f.player).get(80);byte[] expected=extra.clone();expected[74]=101;
        check(Arrays.equals(after,expected),"Configure preserves all progress and unknown appended bytes");check(!shown(f)&&f.player.getNextWorldTile()==null,"Configure saves without teleporting");
        check(Native950ArchaeologyWorn.worn(f.player,49941,"Quick teleport"),"Configured native quick travel");f.run(2);check(Math.abs(f.player.getX()-3342)<=8&&Math.abs(f.player.getY()-3385)<=8,"Historical saved Velucia index retained");
        reset(f);outfit(f);byte[] future={2,1,2,3};Native950FeatureState.put(f.player,80,future);check(Native950ArchaeologyWorn.worn(f.player,49941,"Configure"),"Configure unknown profile can be viewed");row(f,0);row(f,0);check(Arrays.equals(future,Native950FeatureState.stored(f.player).get(80))&&shown(f),"Unknown progress version refuses rewrite unchanged");
        check(f.transport.unhandledFrameCount()==0,"All encrypted inputs mapped");
        for(int group=0;group<2;group++)for(int ordinal=0;ordinal<(group==0?10:12);ordinal++){
            reset(f);token(f);row(f,group);if(group==1&&ordinal>=9)row(f,9);row(f,group==0?ordinal:ordinal%9);
            int dest=group==0?Native950ArchaeologyTeleportUi.SITES[ordinal]:Native950ArchaeologyTeleportUi.COLLECTORS[ordinal];WorldTile target=Native950ArchaeologyTeleportUi.destination(dest),actual=f.player.getNextWorldTile();
            check(actual!=null&&actual.getPlane()==target.getPlane()&&Math.abs(actual.getX()-target.getX())<=8&&Math.abs(actual.getY()-target.getY())<=8&&f.amount(49935)==2&&!shown(f),"Exact native destination and single charge for "+Native950ArchaeologyTeleportUi.label(dest));
        }
    }
}
