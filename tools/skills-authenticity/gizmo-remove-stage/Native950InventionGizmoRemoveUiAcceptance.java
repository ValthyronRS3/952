package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.WorldTile;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Actual ISAAC item-use and pause actors1714/848, exact two-stage destructive custody. */
public final class Native950InventionGizmoRemoveUiAcceptance {
 static int checks,inputs;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("gizmo-remove")){run(f);}return null;}).get(120,TimeUnit.SECONDS);
  System.out.println("PASS original gizmo dissolver UI: "+checks+" checks / "+inputs+" encrypted inputs; native1714 selection,848 confirmation, identity/callback/replay guards; real client visual review remains");System.exit(0);
 }
 static Item setup(Native950InventionP2Fixture f,int mask){Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().forceStop();f.clearInventory();
  InventionData data=new InventionData(123456);data.setOriginalItemId(39648);Gizmo[] g=new Gizmo[2];
  if((mask&1)!=0)g[0]=Native950InventionDevicesAcceptance.gizmo(Native950InventionPerks.TINKER,4,Native950InventionPerks.PYROMANIAC,4);
  if((mask&2)!=0)g[1]=Native950InventionDevicesAcceptance.gizmo(Native950InventionPerks.CARELESS,3,0,0);
  data.setGizmos(g);Item item=new Item(39649,1);item.setInventionData(data);item=Native950ItemState.copy(item);
  f.player.getInventory().items.set(0,item);f.give(36726,3);f.player.getInventory().refresh();f.run(2);f.reset();return item;
 }
 static void use(Native950InventionP2Fixture f){f.itemOnItem(36726,39649);inputs++;}
 static void pause(Native950InventionP2Fixture f,int face,int child,int slot){ByteBuf b=Unpooled.buffer(7);b.writeByte(101+f.clientCipher.getAsInt());b.writeInt(face<<16|child);b.writeByte(slot>>>8);b.writeByte(slot+128);f.send(b);inputs++;}
 static void button(Native950InventionP2Fixture f,int face,int child,int slot,int item,int op){f.button(face,child,slot,item,op);inputs++;}
 static boolean shown(Native950InventionP2Fixture f,int face){return Native950InventionGizmoRemoveUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,face);}
 static Item target(Native950InventionP2Fixture f){return f.player.getInventory().getItem(0);}
 static void run(Native950InventionP2Fixture f){f.inventor();Native950InventionGizmoRemoveUi.verify();
  Item original=setup(f,3);Native950ItemState before=Native950ItemState.capture(original);use(f);
  check(shown(f,1714)&&f.opened(1714)&&!f.player.getDialogueManager().hasDialogue(),"Two gizmos use native Select Gizmo, no options dialogue");
  check(f.amount(36726)==3&&before.equals(Native950ItemState.capture(target(f))),"Opening spends nothing");
  check(f.last(10836)!=null&&Arrays.equals(f.last(10836).args,new Object[]{1714<<16|15,39649}),"Original item icon script and target");
  check(f.count(1093)==4,"Four authored perk icon rows populated");
  for(int c:new int[]{21,22}){byte[] e=Native950Packets.interfaceEvents(1714,c,-1,-1,1).payload();boolean found=false;for(byte[] b:f.events)if(Arrays.equals(e,b))found=true;check(found,"Original Select Gizmo pause mask "+c);}
  button(f,1714,21,-1,-1,1);pause(f,1714,21,0);pause(f,1714,20,-1);pause(f,848,21,-1);check(shown(f,1714)&&f.amount(36726)==3,"Wrong packet/slot/component/face cannot select or consume");
  pause(f,1714,22,-1);check(shown(f,848)&&!Native950InventionScreens.isOpen(f.player,1714),"Second card opens separate native confirmation");
  Native950InventionP2Fixture.Script confirm=f.last(3960);check(confirm!=null&&Arrays.equals(confirm.args,new Object[]{"Dissolve gizmo",Native950InventionGizmoRemoveUi.body(original.getInventionData().getGizmos()[1]),"OK","Cancel","",-1,-1,0,0,1}),"Wiki warning, selected perks, exact native labels and script signature");
  pause(f,848,22,-1);button(f,848,21,-1,-1,1);pause(f,848,21,0);check(shown(f,848)&&f.amount(36726)==3,"Hidden checkbox/button/wrong slot cannot confirm");
  pause(f,848,12,-1);check(!shown(f,848)&&before.equals(Native950ItemState.capture(target(f)))&&f.amount(36726)==3,"Cancel preserves exact item/device");
  use(f);pause(f,1714,22,-1);pause(f,848,21,-1);Item result=target(f);
  check(result!=original&&result.getId()==39649&&result.getInventionData().getXp()==123456,"Confirmed result keeps augmentation and XP");
  check(before.instanceId().equals(Native950ItemState.capture(result).instanceId()),"Exact item UUID survives gizmo removal");
  check(result.getInventionData().getGizmos()[0]!=null&&result.getInventionData().getGizmos()[1]==null&&result.getInventionData().getGizmos()[0].getPerks()[0].getId()==Native950InventionPerks.TINKER,"Only selected gizmo removed; sibling slot/perk preserved");
  check(f.amount(36726)==2&&!shown(f,848),"Consumes one dissolver and closes");
  Native950ItemState after=Native950ItemState.capture(result);pause(f,848,21,-1);pause(f,1714,21,-1);check(f.amount(36726)==2&&after.equals(Native950ItemState.capture(target(f))),"Replayed actors cannot spend again");
  for(int mask:new int[]{1,2}){original=setup(f,mask);use(f);check(shown(f,848)&&!f.opened(1714),"Single gizmo skips selection including sparse second slot "+mask);pause(f,848,21,-1);check(target(f).getInventionData().getGizmosCount()==0&&f.amount(36726)==2,"Single gizmo correctly removed "+mask);}
  setup(f,0);use(f);check(Native950InventionGizmoRemoveUi.view(f.player)==null&&f.amount(36726)==3,"No-gizmo item opens no destructive UI");
  for(int mode=0;mode<7;mode++){
   original=setup(f,3);use(f);pause(f,1714,21,-1);final Item old=original;WorldTile at=new WorldTile(f.player);
   if(mode==0)f.player.getInventory().items.set(0,Native950ItemState.copy(original));
   if(mode==1)original.getInventionData().setXp(555);
   if(mode==2){int ds=f.slot(36726);f.player.getInventory().items.set(ds,new Item(36726,3));}
   if(mode==3)f.player.getInventory().getItem(f.slot(36726)).setAmount(4);
   if(mode==4)f.player.setLocation(new WorldTile(at.getX()+1,at.getY(),at.getPlane()));
   if(mode==5)f.player.getControlerManager().startControler(new Controller(){public void start(){}});
   if(mode==6)f.player.lock();
   int held=f.amount(36726);pause(f,848,21,-1);check(f.amount(36726)==held&&old.getInventionData().getGizmosCount()==2,"Changed source/context rejects confirmation "+mode);
   check(Native950InventionGizmoRemoveUi.view(f.player)==null,"Stale view retired "+mode);f.player.unlock();f.player.setLocation(at);
  }
  original=setup(f,3);use(f);Object v=Native950InventionGizmoRemoveUi.view(f.player);Native950InventionScreens.openCentral(f.player,1714,361,228);Object foreign=Native950InventionScreens.central(f.player);Native950InventionGizmoRemoveUi.tick(f.player);check(Native950InventionGizmoRemoveUi.view(f.player)==null&&Native950InventionScreens.central(f.player)==foreign,"Stale view cannot close replacement same-face screen");
  setup(f,3);use(f);button(f,1714,18,-1,-1,1);check(!shown(f,1714)&&f.amount(36726)==3,"Selection X preserves items");
  setup(f,1);use(f);button(f,848,32,-1,-1,1);check(!shown(f,848)&&f.amount(36726)==3,"Confirmation X preserves items");
  setup(f,3);use(f);f.input.walking();check(Native950InventionGizmoRemoveUi.view(f.player)==null&&f.amount(36726)==3,"Walking retires selection");
  for(int mode=0;mode<4;mode++){
   original=setup(f,3);final Item selected=original;final int test=mode;
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){
    if(test==0)return false;
    if(test==1)selected.getInventionData().setXp(7);
    if(test==2)Native950InventionScreens.openCentral(player,848,400,240);
    if(test==3)check(!Native950InventionGizmoRemoveUi.open(player,1,0),"Reentrant open refused during commit");
    return true;
   }});use(f);pause(f,1714,21,-1);pause(f,848,21,-1);
   check(f.amount(36726)==(mode==3?2:3),"Controller mutation/refusal/reentry final transaction "+mode);
   if(mode!=3)check(selected.getInventionData().getGizmosCount()==2,"Failed callback keeps both gizmos "+mode);
   if(mode==2)check(Native950InventionScreens.isOpen(f.player,848),"Foreign callback popup retained");
  }
  check(f.transport.unhandledFrameCount()==0,"All encrypted input types mapped");
 }
}
