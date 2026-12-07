package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted native848 confirmations for augmentor, both siphons and three equipment devices. */
public final class Native950InventionConfirmUiAcceptance {
 static int checks,inputs;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("invention-confirm")){run(f);}return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS native Invention confirmations: "+checks+" checks / "+inputs+" encrypted inputs; augmentor50XP, siphons, dissolve/separate, callbacks/replay; real client visuals remain");System.exit(0);}
 static final int[] DEVICES={36725,36730,38872,36728,36961,41079};
 static Item setup(Native950InventionP2Fixture f,int mode){Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().forceStop();f.clearInventory();
  Item target=mode==0?new Item(4151,1):Native950InventionPerksAcceptance.augmented(mode==2?32645:4151,mode==5?232755:81960,new int[]{Native950InventionPerks.PRECISE,3});
  f.player.getInventory().items.set(0,target);f.give(DEVICES[mode],2);f.player.getInventory().refresh();f.run(2);f.reset();return target;
 }
 static void use(Native950InventionP2Fixture f,int device,int target){f.itemOnItem(device,target);inputs++;}
 static void response(Native950InventionP2Fixture f,int face,int child,int slot){ByteBuf b=Unpooled.buffer(7);b.writeByte(101+f.clientCipher.getAsInt());b.writeInt(face<<16|child);b.writeByte(slot>>>8);b.writeByte(slot+128);f.send(b);inputs++;}
 static boolean shown(Native950InventionP2Fixture f){return Native950InventionConfirmUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,848);}
 static void run(Native950InventionP2Fixture f){f.inventor();Native950InventionDiscovery.discoverAll(f.player);Native950InventionConfirmUi.verify();
  for(int mode=0;mode<DEVICES.length;mode++){
   Item original=setup(f,mode);int id=original.getId(),device=DEVICES[mode];Native950ItemState before=Native950ItemState.capture(original);double xp=f.player.getSkills().getXp(Skills.INVENTION);
   use(f,device,id);check(shown(f)&&!f.player.getDialogueManager().hasDialogue()&&f.opened(848),"Native confirmation replaces options dialogue "+mode);
   check(f.last(3960)!=null&&f.last(3960).s(2).equals(mode==1||mode==2?"SIPHON":"OK")&&f.last(3960).s(3).equals("Cancel"),"Native positive/cancel labels "+mode);
   response(f,1188,8,-1);response(f,848,22,-1);response(f,848,21,0);check(shown(f)&&f.amount(device)==2&&f.player.getSkills().getXp(Skills.INVENTION)==xp,"Wrong/hidden actors cannot mutate "+mode);
   response(f,848,12,-1);check(!shown(f)&&before.equals(Native950ItemState.capture(f.player.getInventory().getItem(0)))&&f.amount(device)==2,"Cancel exact custody "+mode);
   use(f,device,id);response(f,848,21,-1);check(!shown(f)&&f.amount(device)==1,"Positive consumes one device "+mode);
   Item result=f.player.getInventory().getItem(0);
   if(mode==0){check(result.getId()==36621&&result.getInventionData()!=null,"Augmentor creates augmented item");check(f.player.getSkills().getXp(Skills.INVENTION)-xp==50,"Successful augmentation awards Wiki50baseXP once");}
   if(mode==1||mode==2){check(result.getId()==id&&result.getInventionData().getXp()==0&&result.getInventionData().getGizmosCount()==1,"Siphon keeps item/perks and resets XP "+mode);check(before.instanceId().equals(Native950ItemState.capture(result).instanceId()),"Siphon retains UUID "+mode);check(f.player.getSkills().getXp(Skills.INVENTION)>xp,"Siphon gives XP "+mode);}
   if(mode==3)check(f.amount(id)==0&&f.amount(36720)==1,"Equipment dissolver returns gizmo and destroys item");
   if(mode==4)check(f.amount(4151)==1&&f.amount(36720)==0,"Augmentation dissolver destroys perks and returns ordinary item");
   if(mode==5)check(f.amount(id)==1&&f.amount(36720)==1&&result.getInventionData().getXp()==232755&&result.getInventionData().getGizmosCount()==0,"Separator retains equipment XP and returns gizmo");
   double after=f.player.getSkills().getXp(Skills.INVENTION);response(f,848,21,-1);check(f.amount(device)==1&&f.player.getSkills().getXp(Skills.INVENTION)==after,"No replay device/XP "+mode);
  }
  for(int mode=0;mode<DEVICES.length;mode++){
   Item original=setup(f,mode);use(f,DEVICES[mode],original.getId());Item replacement=Native950ItemState.copy(original);f.player.getInventory().items.set(0,replacement);
   double xp=f.player.getSkills().getXp(Skills.INVENTION);response(f,848,21,-1);check(!shown(f)&&f.amount(DEVICES[mode])==2&&f.player.getInventory().getItem(0)==replacement&&f.player.getSkills().getXp(Skills.INVENTION)==xp,"Equal-copy source replacement rejected "+mode);
  }
  for(int mode=0;mode<4;mode++){
   Item original=setup(f,0);final int test=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){
    if(test==0)return false;
    if(test==1)player.getInventory().items.set(0,new Item(4151,1));
    if(test==2)Native950InventionScreens.openCentral(player,848,400,240);
    if(test==3)check(!Native950InventionConfirmUi.open(player,0,1,"Other","Other","OK",()->true,claim->true),"Reentrant confirmation refused");return true;
   }});double xp=f.player.getSkills().getXp(Skills.INVENTION);use(f,36725,4151);response(f,848,21,-1);
   check(f.amount(36725)==(mode==3?1:2),"Final source/controller callback guard "+mode);check(f.player.getSkills().getXp(Skills.INVENTION)-xp==(mode==3?50:0),"No XP on refused callback "+mode);
   if(mode==2)check(Native950InventionScreens.isOpen(f.player,848),"Replacement same-face popup survives");
  }
  Item original=setup(f,0);use(f,36725,4151);f.button(848,32,-1,-1,1);inputs++;check(!shown(f)&&f.amount(36725)==2,"Native X cancels");
  use(f,36725,4151);f.input.walking();check(!shown(f)&&f.amount(36725)==2,"Walking cancels");
  check(f.transport.unhandledFrameCount()==0,"All encrypted input mapped");
 }
}
