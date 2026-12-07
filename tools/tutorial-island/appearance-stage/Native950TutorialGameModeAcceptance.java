package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950TutorialGameModeAcceptance {
 private static int checks,inputs;
 private static void ok(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS Tutorial game mode: "+checks+" checks; "+inputs+" encrypted inputs; original798 Standard-only selection");}
 private static void run()throws Exception{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Player p=f.player;final int[] completed={0};ok(Native950TutorialAppearance.open(p,()->true,()->{completed[0]++;p.getInterfaceManager().setWindowsPane(1477);}),"creator opens");f.drain();Native950TutorialAppearance.State s=Native950TutorialAppearance.view(p);
  click(f,1420,58,-1,-1,1);ok(s.modeOpen&&p.getInterfaceManager().getInterfaceParentId(798)==((1420<<16)|186),"original798 nested in original authored1420 host");
  for(int id:new int[]{22,32,33})click(f,798,id,-1,-1,1);ok(p.getVarsManager().getBitValue(25406)==0&&p.getVarsManager().getBitValue(49039)==0,"unsupported modes cannot be forged");
  click(f,1420,51,-1,-1,1);ok(completed[0]==0&&s.modeOpen,"cannot finish through child overlay");
  click(f,798,6,1,-1,1);click(f,798,6,-1,995,1);click(f,798,6,-1,-1,2);ok(s.modeOpen,"malformed Set Mode refused");
  click(f,798,12,-1,-1,1);click(f,798,6,-1,-1,1);ok(!s.modeOpen&&Native950TutorialAppearance.isOpen(p)&&p.getInterfaceManager().getInterfaceParentId(798)==-1,"Standard returns to appearance without completing tutorial");
  click(f,798,6,-1,-1,1);ok(completed[0]==0,"Set Mode replay cannot complete");
  for(int close:new int[]{7,51}){click(f,1420,58,-1,-1,1);click(f,798,close,-1,-1,1);ok(!s.modeOpen&&Native950TutorialAppearance.isOpen(p),"native Back/X only close mode child");}
  click(f,1420,51,-1,-1,1);ok(completed[0]==1&&!Native950TutorialAppearance.isOpen(p),"Done completes exactly after returning to design");
  Controller veto=new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){return a!=798;}};p.getControlerManager().startControler(veto);Native950TutorialAppearance.open(p,()->true,()->{throw new AssertionError("veto callback");});click(f,1420,58,-1,-1,1);s=Native950TutorialAppearance.view(p);click(f,798,6,-1,-1,1);ok(s.modeOpen,"controller veto preserves mode custody");Native950TutorialAppearance.close(p);p.getControlerManager().removeControlerWithoutCheck();
 }}
 private static void click(Native950ProductionUiAcceptance.Fixture f,int face,int component,int slot,int item,int option){int hash=(face<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte(((option==1?18:122)+f.clientCipher.getAsInt())&255);b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.channel.writeInbound(b);f.channel.runPendingTasks();ok(f.transport.drainActions(a->{ok(a instanceof Native950Actions.InterfaceAction,"native button decoder");Native950TutorialAppearance.handle(f.player,(Native950Actions.InterfaceAction)a);})==1,"one encrypted native action");inputs++;f.drain();}
}
