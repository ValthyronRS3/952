package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;
import java.io.*;
import java.nio.file.Paths;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real native Make-X, action timing, transactional typed progress and item-variable publication. */
public final class Native950CraftingBowProjectsAcceptance {
    static int checks;
    static final int[][] ROWS={{58120,58121,0},{58124,58125,0},{58121,58122,58118},{58125,58126,58118},{58127,58128,57456}};
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    static Native950Production.Recipe recipe(int id){return Native950MasterworkBowCorrectionsAcceptance.recipe(id);}
    static void start(Native950ProductionUiAcceptance.Fixture f,int[] row){
        f.run(2);f.button(row[0],1);check(f.menu().isNativeOpen(),"Native1370/1371 for "+row[0]);
        check(f.menu().selectedDisplayId()==row[1]&&f.menu().maximumQuantity()==1,"Exact actual product and one project");f.choose(0);f.choose(0);
    }
    static Item source(Native950ProductionUiAcceptance.Fixture f,int[] row){return f.player.getInventory().getItem(f.slot(row[0]));}
    static final class Replacement extends Action {public boolean start(com.rs.game.player.Player p){setActionDelay(p,20);return true;}public boolean process(com.rs.game.player.Player p){return true;}public int processWithDelay(com.rs.game.player.Player p){return 20;}public void stop(com.rs.game.player.Player p){}}
    static void supplies(Native950ProductionUiAcceptance.Fixture f,int[] row){f.clear();f.give(row[0],1);if(row[2]>0)f.give(row[2],1);f.level(Skills.CRAFTING,99);f.run(2);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950CraftingBowProjects.verify();
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950FletchQuestAcceptance.earned(f);f.level(Skills.CRAFTING,99);
            for(int[] row:ROWS){
                supplies(f,row);double xp=f.xp(Skills.CRAFTING);start(f,row);
                f.run(3);check(f.amount(row[1])==0&&f.xp(Skills.CRAFTING)==xp,"No instant first output or XP "+row[1]);
                f.run(1);check(Native950CraftingBowProjects.progress(source(f,row))==1&&f.xp(Skills.CRAFTING)==xp+10,"First exact four-tick progress/XP "+row[1]);
                check(f.slot(row[0])==0,"Typed point stays in selected primary slot");
                if(row[2]>0)check(f.amount(row[2])==0,"Secondary consumed once on committed first point");
                f.run(396);check(Native950CraftingBowProjects.progress(source(f,row))==100&&f.xp(Skills.CRAFTING)==xp+1000,"Hundred points at400ticks");
                f.input.walking();Item saved=Native950ItemState.decode(Native950ItemState.capture(source(f,row)).encode()).materialize(row[0],1);
                check(Native950CraftingBowProjects.progress(saved)==100,"Exact persisted instance retains progress");
                f.run(5);check(f.xp(Skills.CRAFTING)==xp+1000,"Cancellation awards nothing further");
                f.player.getInventory().items.set(f.slot(row[0]),saved);start(f,row);f.run(599);
                check(f.amount(row[1])==0&&Native950CraftingBowProjects.progress(source(f,row))==249,"No early final output");f.run(1);
                check(f.amount(row[0])==0&&f.amount(row[1])==1&&f.xp(Skills.CRAFTING)==xp+2500,"Exact250points/1000ticks/2500XP result "+row[1]);
                check(Native950ItemState.capture(f.player.getInventory().getItem(f.slot(row[1]))).isEmpty(),"Final product carries no previous-stage progress");
            }
            int[] row=ROWS[4];supplies(f,row);for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);
            start(f,row);f.run(4);f.input.walking();check(Native950CraftingBowProjects.progress(source(f,row))==1,"Full backpack first-step typed replacement fits");
            Native950Containers containers=Native950Skilling.containers(f.player);int slot=f.slot(row[0]);
            Item before=Native950ItemState.copy(source(f,row));check(containers.deposit(slot,row[0],1).moved==1,"Progressed actual item deposits");
            int bank=-1;for(int i=0;i<f.player.getBank().bankTabs[0].length;i++)if(f.player.getBank().bankTabs[0][i]!=null&&f.player.getBank().bankTabs[0][i].getId()==row[0])bank=i;
            check(bank>=0&&containers.withdraw(bank,row[0],1).moved==1,"Progressed item withdraws");
            check(Native950ItemState.same(before,source(f,row)),"Banking retains identical typed state and UUID");
            Native950Save base=containers.saveSnapshot(f.player.getUsername(),f.player.getX(),f.player.getY(),f.player.getPlane());
            Native950Save save=Native950PlayerBinder.capture(f.player,base,1234);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
            Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(save),save.username());
            check(Arrays.equals(save.itemStates().encode(),restored.itemStates().encode()),"Full actual save codec preserves project state");
            List<Native950Packets.Packet> packets=new ArrayList<>();f.channel.pipeline().addLast("bow-wire",new ChannelOutboundHandlerAdapter(){@Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise)throws Exception{if(msg instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)msg);super.write(ctx,msg,promise);}});
            start(f,row);f.run(4);check(Arrays.equals(Native950ItemVariables.of(source(f,row)),new int[]{0,2}),"Proven55926/parent0 shows actual progress");f.input.walking();
            Method send=Native950Interactions.class.getDeclaredMethod("sendInventory");send.setAccessible(true);send.invoke(f.input);f.drain();
            Method wire=Native950ItemVariablesAcceptance.class.getDeclaredMethod("last",List.class,int.class);wire.setAccessible(true);
            @SuppressWarnings("unchecked") Map<Integer,int[]> published=(Map<Integer,int[]>)wire.invoke(null,packets,93);
            check(Arrays.equals(published.get(f.slot(row[0])),new int[]{0,2}),"Real full950 inventory packet carries progress");
            check(Native950ItemVariables.of(new Item(1511)).length==0,"Ordinary stacks receive no project fields");
            for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);
            start(f,row);f.run(4*248);
            check(f.amount(row[1])==1&&f.player.getInventory().getFreeSlots()==0,"Final typed-to-ordinary replacement also fits full backpack");
            // A stale native selection cannot switch to a lookalike ordinary item.
            supplies(f,row);f.button(row[0],1);f.player.getInventory().items.set(f.slot(row[0]),new Item(row[0]));f.choose(0);f.choose(0);f.run(4);
            check(Native950CraftingBowProjects.progress(source(f,row))==0&&f.amount(row[2])==1,"Replaced selection refuses before secondary debit");
            // The action rechecks the exact instance and origin after callbacks, even when values match.
            for(int mode=0;mode<9;mode++){
                supplies(f,row);final int m=mode;double xp=f.xp(Skills.CRAFTING);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}
                public boolean canDeleteInventoryItem(int id,int n){if(m==7)player.getActionManager().forceStop();if(m==8)player.getActionManager().setAction(new Replacement());return true;}
                public boolean canAddInventoryItem(int id,int n){
                    if(m==0)return false;
                    if(m==1)player.getInventory().items.set(0,new Item(row[0]));
                    if(m==2)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                    if(m==3)player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,89);
                    if(m==4)player.getInventory().getItem(0).setCharges(7);
                    if(m==5)player.getActionManager().forceStop();
                    if(m==6)player.getActionManager().setAction(new Replacement());
                    return true;
                }});
                check(Native950Crafting.startInventory(f.player,recipe(row[1]),1),"Guarded action starts "+mode);f.run(4);
                check(f.amount(row[2])==1&&f.amount(row[1])==0&&f.xp(Skills.CRAFTING)==xp,"Callback refusal/stale preserves secondary/XP "+mode);
                if(mode==6||mode==8)check(f.player.getActionManager().getAction() instanceof Replacement,"Superseded step preserves replacement action "+mode);
                f.player.getControlerManager().removeControlerWithoutCheck();
            }
            supplies(f,row);Item malformed=source(f,row);malformed.setCharges(7);malformed.generateUUID();
            check(!Native950Crafting.startInventory(f.player,recipe(row[1]),1),"Malformed typed item refuses restart");
            check(Native950ItemVariables.of(malformed).length==0,"Malformed typed item has no forged tooltip");
        }return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" timed masterwork Crafting checks; five native operations, exact timing/XP, cancel/resume, bank/save, native tooltip and transactional refusals");
    }
}
