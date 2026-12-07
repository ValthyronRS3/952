package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import com.rs.game.*;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
public final class Native950HousingNexusUiAcceptance {
 static int checks,inputs;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("nexus-ui")){run(f);}finally{Native950Instances.releaseAll();}return null;}).get(150,TimeUnit.SECONDS);System.out.println("PASS native Portal Nexus1143: "+checks+" checks / "+inputs+" encrypted inputs; original43-slot list, five furniture variants, saved ordering/capacity, exact source and stale context guards.");System.exit(0);}
 static WorldObject setup(Native950InventionP2Fixture f,int item,int count){f.input.walking();Native950Housing.leave(f.player);Native950Instances.releaseAll();f.player.unlock();f.player.getControlerManager().forceStop();f.player.setNextWorldTile(null);f.place(new WorldTile(2939,3223,0));f.level(Skills.CONSTRUCTION,120);f.level(Skills.MAGIC,99);
  Native950HousingState s=Native950HousingPohAcceptance.house();int id=s.nextId();s=s.putFurniture(new Native950HousingState.Furniture(id,item,22,22,0,0));for(int i=1;i<=count;i++)s=s.withCounter("nexus_"+i,i);if(count>0)s=s.withCounter("nexus_default",1);s.commit(f.player);check(Native950Housing.enter(f.player,false),"Enter authentic earned fixture house");f.run(3);
  int x=Native950HousingScene.baseX(f.player)+22,y=Native950HousingScene.baseY(f.player)+22;f.player.setNextWorldTile(null);f.place(new WorldTile(x-1,y,0));f.player.unlock();WorldObject o=World.getObjectWithSlot(new WorldTile(x,y,0),Region.OBJECT_SLOTS[10]);check(o!=null&&o.getId()==Native950HousingCatalog.furniture(item).objectId,"Actual placed nexus object "+item);f.reset();return o;
 }
 static void open(Native950InventionP2Fixture f,WorldObject o){f.object(o,2);inputs++;f.run(3);check(Native950HousingNexusUi.isOpen(f.player)&&f.opened(1143),"Actual Teleport List opens original1143");}
 static void click(Native950InventionP2Fixture f,int child,int slot,int item,int op){f.button(1143,child,child==5?Native950HousingNexusUi.actor(slot):slot,item,op);inputs++;}
 static boolean script(Native950InventionP2Fixture f,int id){return f.last(id)!=null;}
 static void run(Native950InventionP2Fixture f)throws Exception{Native950HousingNexusUi.verify();
  for(int item:new int[]{62469,62471,62473,62475,63650}){WorldObject o=setup(f,item,43);byte[] before=Native950FeatureState.stored(f.player).get(33);open(f,o);int capacity=Native950HousingCatalog.nexusCapacity(item),tier=capacity==5?1:capacity==10?2:capacity==15?3:4;
   check(f.player.getVarsManager().getBitValue(61266)==tier&&script(f,16283),"Native tier and exact onLoad initializer "+item);check(f.varps.get(13524)==Native950HousingCatalog.furniture(item).key,"Selected authored furniture identity");for(int i=0;i<43;i++)check(f.player.getVarsManager().getBitValue(61312+i)==(i<capacity?i+1:0),"Original slot "+i+" respects tier capacity "+capacity);check(Arrays.equals(before,Native950FeatureState.stored(f.player).get(33)),"Opening list never charges/reorders runes or destinations");
   click(f,5,capacity,-1,1);check(Native950HousingNexusUi.isOpen(f.player)&&f.player.getActionManager().getAction()==null,"Out-of-range native slot rejected");click(f,5,0,123,1);click(f,5,0,-1,2);check(Native950HousingNexusUi.isOpen(f.player),"Forged item and extra op refused");click(f,8,-1,-1,1);check(!Native950HousingNexusUi.isOpen(f.player),"Original Close retires window");
  }
  WorldObject o=setup(f,62469,5);Native950HousingState current=Native950HousingState.get(f.player);Native950HousingTravel.ordered(current,Arrays.asList(5,2,1,4,3)).commit(f.player);open(f,o);check(f.player.getVarsManager().getBitValue(61312)==5&&f.player.getVarsManager().getBitValue(61316)==3,"Actual saved ordering drives dynamic row actors");click(f,5,0,-1,1);check(!Native950HousingNexusUi.isOpen(f.player)&&f.player.getActionManager().getAction()!=null,"Native Teleport actor starts existing charged trip");f.run(9);WorldTile target=Native950HousingTravel.destination(5).tile();check(!Native950HousingScene.inside(f.player)&&f.player.withinDistance(target,2),"Selected reordered row reaches Lumbridge through original travel mechanics");
  o=setup(f,62469,5);open(f,o);Native950HousingState.get(f.player).withCounter("nexus_1",0).commit(f.player);click(f,5,0,-1,1);check(!Native950HousingNexusUi.isOpen(f.player)&&Native950HousingScene.inside(f.player),"Changed saved charged list rejects stale row");
  o=setup(f,62469,5);open(f,o);f.player.setLocation(f.player.transform(1,0,0));f.run(1);check(!Native950HousingNexusUi.isOpen(f.player),"Movement retires exact source window");
  o=setup(f,62469,5);open(f,o);Native950Housing.buildMode(f.player,true);f.run(1);check(!Native950HousingNexusUi.isOpen(f.player),"Build mode retires functional furniture UI");
  o=setup(f,62469,5);open(f,o);Native950HousingState.get(f.player).removeFurniture(3).commit(f.player); // Exact owner save replacement is refused even when another placement changed.
  f.run(1);check(!Native950HousingNexusUi.isOpen(f.player),"Changed owner furniture custody retires window");
  o=setup(f,62469,5);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int child,int slot,int id,int op){if(face==1143)Native950HousingState.get(f.player).withCounter("nexus_1",0).commit(f.player);return true;}});open(f,o);click(f,5,0,-1,1);check(!Native950HousingNexusUi.isOpen(f.player)&&f.player.getActionManager().getAction()==null,"Policy callback cannot change charged custody and still travel");
  o=setup(f,62469,5);open(f,o);java.lang.reflect.Field key=Native950InventionScreens.class.getDeclaredField("KEY");key.setAccessible(true);f.player.getTemporaryAttributtes().put(key.get(null),new Native950InventionScreens.Central(1143,f.channel));Native950HousingNexusUi.close(f.player);check(Native950InventionScreens.isOpen(f.player,1143),"Stale same-face close preserves replacement owner");Native950InventionScreens.closeAll(f.player);
  o=setup(f,62469,0);f.object(o,2);inputs++;f.run(2);check(!Native950HousingNexusUi.isOpen(f.player),"No invented destination for empty charge list");
  o=setup(f,62475,43);final int[] observed={-1};f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int child,int slot,int id,int op){if(face==1143&&child==5)observed[0]=slot;return false;}});open(f,o);
  for(int row=0;row<43;row++){observed[0]=-1;click(f,5,row,-1,1);check(observed[0]==Native950HousingNexusUi.actor(row)&&Native950HousingNexusUi.isOpen(f.player),"Every original grouped list actor reaches exact policy slot "+row);observed[0]=-1;f.button(1143,5,Native950HousingNexusUi.actor(row)+1,-1,1);inputs++;check(observed[0]==-1,"Decorative nested child rejected "+row);}
  f.player.getControlerManager().forceStop();Native950InventionScreens.closeAll(f.player);
  for(int i=1;i<=43;i++){Native950HousingTravel.Destination d=Native950HousingTravel.destination(i);DBRow row=DBRow.getDBRow(d.row);check(((Integer)row.data[0][0])==i&&String.valueOf(row.data[1][0]).equals(d.name),"Exact authored DB94 identity/name "+i);}
 }
}
