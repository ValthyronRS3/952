package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.*;
import java.util.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Fresh-player whole-activity test. No lesson, blueprint, material or reward is injected. */
public final class Native950InventionTutorialAcceptance {
 static int checks;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 static void phase(Native950InventionP2Fixture f,int expected){check(Native950InventionTutorial.phase(f.player)==expected,"Tutorial phase expected"+expected+" actual"+Native950InventionTutorial.phase(f.player)+" messages"+f.messages);}
 static void response(Native950InventionP2Fixture f,int face,int component){ByteBuf b=Unpooled.buffer(7);b.writeByte((101+f.clientCipher.getAsInt())&255);b.writeInt(face<<16|component);b.writeByte(255);b.writeByte(127);f.send(b);f.run(2);}
 static void talk(Native950InventionP2Fixture f,Native950NpcView view,NPC doc){talk(f,view,doc,true);}
 static void talk(Native950InventionP2Fixture f,Native950NpcView view,NPC doc,boolean expect){f.closeModal();f.player.stopAll();
  boolean found=false;for(int dx=-1;dx<=1&&!found;dx++)for(int dy=-1;dy<=1&&!found;dy++)if(Math.abs(dx)+Math.abs(dy)==1&&World.isFloorFree(0,doc.getX()+dx,doc.getY()+dy,1)){f.place(doc.transform(dx,dy,0));found=true;}
  check(found,"Doc has a reachable contact tile");view.synchronize(f.player,f.channel,15,true);f.drain();
  ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(doc.getIndex()>>>8);b.writeByte(doc.getIndex()+128);f.send(b);f.run(4);
  if(!expect)return;
  check(f.player.getDialogueManager().hasDialogue(),"Actual encrypted Doc Talk opens NPC speech "+f.messages);
  int face=f.player.getNative950Dialogues().interfaceId();response(f,face,face==1184?15:face==1191?15:2);f.closeModal();f.run(2);
 }
 static WorldObject object(int id){com.rs.game.Region r=World.getRegion((96<<8)|16,true);r.checkLoadMap();for(WorldObject o:r.getAllObjects())if(o.getId()==id)return o;throw new AssertionError("Missing actual guild object"+id);}
 static void beside(Native950InventionP2Fixture f,WorldObject o){f.closeModal();f.player.stopAll();for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++){WorldTile t=o.transform(dx,dy,0);if(!World.isFloorFree(t.getPlane(),t.getX(),t.getY(),1))continue;f.place(t);if(Native950Mining.inReach(f.player,o))return;}throw new AssertionError("Unreachable guild object");}
 static void use(Native950InventionP2Fixture f,WorldObject o,String option){beside(f,o);int op=Arrays.asList(o.getDefinitions().options).indexOf(option)+1;check(op>0,"Authored object option"+option);f.object(o,op);f.run(4);}
 static void discover(Native950InventionP2Fixture f,WorldObject bench,int index){use(f,bench,"Discover");check(Native950InventionDiscoveryUi.opened(f.player),"Discovery uses1708");Native950InventionDiscoveryUiAcceptance.choose(f,index);check(Native950InventionDiscoveryUi.view(f.player).board!=null,"Lesson blueprint selected");Native950InventionDiscoveryUiAcceptance.prototypeCorrect(f);Native950InventionDiscoveryUiAcceptance.perfect(f);Native950InventionDiscoveryUiAcceptance.click(f,103);check(Native950InventionDiscovery.discovered(f.player,index),"Blueprint earned");response(f,847,22);f.closeModal();f.run(2);}
 static void disassemble(Native950InventionP2Fixture f,int id){f.run(2);double xp=f.player.getSkills().getXp(Skills.INVENTION);f.drag(1473,5,f.slot(id),id,Native950InventionUi.HASH>>>16,Native950InventionUi.HASH&65535,Native950InventionUi.SLOT,-1);f.run(5);check(f.amount(id)==0,"Backpack lightbulb consumes Doc item"+id+f.messages);check(f.player.getSkills().getXp(Skills.INVENTION)==xp+30,"Doc item awards30XP");}
 static void make(Native950InventionP2Fixture f,WorldObject bench,int product){use(f,bench,"Manufacture");Native950ProductionMenu menu=f.player.getInterfaceManager().getNative950ProductionMenu();check(menu.isNativeOpen(),"Manufacture uses1370/1371");Native950ProductionUiCatalog.Category target=null;for(Native950ProductionUiCatalog.Category c:Native950ProductionUiCatalog.forProduct(product))if(c.rootId==10738){target=c;break;}check(target!=null,"Native product category");
  if(menu.currentCategoryId()!=target.id){com.rs.cache.loaders.rs3.RS3ClientScriptMap root=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(10738);for(int i=0;i<root.getSize();i++)if(root.getIntValue(i)==target.id){f.button(1371,28,-1,-1,1);f.button(1477,897,i,-1,1);break;}}
  check(menu.currentCategoryId()==target.id,"Native Manufacture dropdown");for(int i=0;i<target.displayIds.length;i++)if(target.displayIds[i]==product){f.button(1371,22,1+4*i,product,1);break;}
  check(menu.maximumQuantity()==1,"Tutorial produces one item");response(f,1370,30);f.run(10);check(f.amount(product)==1,"Native Make product"+product+f.messages);f.closeModal();f.run(2);
 }
 static void saved(Player p)throws Exception{byte[] before=Native950FeatureState.stored(p).get(219);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();Native950FeatureState.capture(p).encode(new java.io.DataOutputStream(out));Native950FeatureState.decodeSaved(new java.io.DataInputStream(new java.io.ByteArrayInputStream(out.toByteArray()))).restore(p);check(Arrays.equals(before,Native950FeatureState.stored(p).get(219)),"Saved tutorial survives real feature codec");}
 static void run()throws Exception{try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("doc-tutorial")){Player p=f.player;Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
  phase(f,0);check(p.getSkills().addXp(Skills.INVENTION,500)==0&&p.getSkills().addNative950RewardXp(Skills.INVENTION,500)==0,"Ordinary XP and lamp XP cannot skip tutorial");for(int skill:new int[]{Skills.CRAFTING,Skills.DIVINATION,Skills.SMITHING})f.level(skill,80);
  check(Native950InventionGuild.enter(p),"Base80 permits guild entry before tutorial");f.run(4);Native950InventionTutorial.populateRegion((96<<8)|16);NPC doc=null;for(NPC n:World.getNPCs())if(n!=null&&n.getId()==22153&&n.getRegionId()==((96<<8)|16)){doc=n;break;}check(doc!=null,"Doc is actually populated");
  talk(f,view,doc);phase(f,1);check(f.varbits.get(30223)==5&&!Native950Toolbelt.has(p,36367),"New tutorial stage5 has no tools yet");
  f.give(28904,1);f.run(2);f.item(28904,1);f.run(2);response(f,1263,74);check(f.amount(28904)==1,"Invalid lamp response preserves lamp");
  ByteBuf lamp=Unpooled.buffer(7);lamp.writeByte((101+f.clientCipher.getAsInt())&255);lamp.writeInt(1263<<16|74);lamp.writeByte(0);lamp.writeByte(27+128);f.send(lamp);f.run(2);check(f.amount(28904)==1&&p.getSkills().getXp(Skills.INVENTION)==0,"Real Invention lamp choice refuses without consuming during tutorial");f.closeModal();p.getInventory().items.set(f.slot(28904),null);p.getInventory().refresh();f.run(2);
  WorldObject discover=object(100873),manufacture=object(100874),bin=object(100877);
  discover(f,discover,0);phase(f,2);check(p.getSkills().getXp(Skills.INVENTION)==200&&Native950Toolbelt.has(p,36367)&&f.varbits.get(30224)==1,"Blueprint200XP and actual toolbelt bit");
  use(f,bin,"Search");check(f.amount(36369)==1&&f.amount(36370)==1,"First bin supplies");use(f,bin,"Search");check(f.amount(36369)==1,"Bin cannot duplicate held parts");
  int timberSlot=f.slot(36369);f.drag(1473,5,timberSlot,36369,1473,9,1,-1);p.getInventory().items.set(timberSlot,new com.rs.game.item.Item(36369));f.run(5);check(f.amount(36369)==1&&Native950Invention.materials(p)[0]==0,"Equal replacement cannot inherit pending disassembly");
  p.setXpLocked(true);f.drag(1473,5,timberSlot,36369,1473,9,1,-1);f.run(4);check(f.amount(36369)==1&&p.getSkills().getXp(Skills.INVENTION)==200,"XP lock preserves lesson item and progress");p.setXpLocked(false);
  f.item(36369,5);f.run(2);check(f.amount(36369)==1&&p.getNative950Dialogues().interfaceId()!=1183,"Tutorial part cannot be destroyed");
  disassemble(f,36369);disassemble(f,36370);phase(f,3);check(Native950Invention.materials(p)[0]==150&&Native950Invention.materials(p)[10]==150,"Exact first150/150 materials");saved(p);
  make(f,manufacture,36389);phase(f,4);f.item(36389,f.option(36389,"Add to tool belt"));f.run(3);phase(f,5);check(p.getSkills().getXp(Skills.INVENTION)==830&&p.getSkills().getLevelForXp(Skills.INVENTION)==2,"Installed pack awards150 and level2 total830");
  discover(f,discover,2);phase(f,6);talk(f,view,doc);check(f.amount(29313)==2000,"Doc supplies2000 pale energy");talk(f,view,doc);check(f.amount(29313)==2000,"Pale energy once");use(f,bin,"Search");for(int id:new int[]{36371,36372,36373})disassemble(f,id);phase(f,7);
  int[] stock=Native950Invention.materials(p);check(stock[2]==15&&stock[1]==67&&stock[7]==67&&stock[28]==12&&stock[15]==67&&stock[24]==10&&stock[13]==7&&stock[38]==3,"Exact modern Doc component table");
  double div=p.getSkills().getXp(Skills.DIVINATION);make(f,manufacture,36725);phase(f,8);check(f.amount(29313)==0&&p.getSkills().getXp(Skills.DIVINATION)==div+100,"Augmentor uses energy and100DivXP");talk(f,view,doc);phase(f,9);check(f.amount(2468)==1,"Doc's purple flowers");
  f.itemOnItem(36725,2468);f.run(3);check(Native950InventionConfirmUi.view(p)!=null,"Augmentation uses848confirmation");response(f,848,21);phase(f,10);check(f.amount(36599)==1&&f.amount(36725)==0,"Actual augmented flower receipt");
  f.item(36599,f.option(36599,"Check"));f.run(3);phase(f,11);check(Native950InventionScreens.isOpen(p,Native950InventionCheckUi.IFACE),"Actual Check screen unlocks gizmo lesson");f.closeModal();
  discover(f,discover,3);phase(f,12);double craft=p.getSkills().getXp(Skills.CRAFTING);make(f,manufacture,36719);phase(f,13);check(p.getSkills().getXp(Skills.CRAFTING)==craft+50,"Shell pays50CraftXP");
  f.item(36719,f.option(36719,"Add materials"));f.run(2);check(Native950InventionGizmoUi.view(p)!=null,"Native1712 perk board");f.button(1712,6,7,-1,1);int[] board=Native950InventionGizmoUi.board(Native950InventionGizmoUi.view(p));long seed=0;while(seed<1000&&Native950InventionPerkRoll.generate(p.getSkills().getLevel(Skills.INVENTION),0,board,false,new Random(seed)).isEmpty())seed++;check(seed<1000,"Tutorial leftovers can make a perk");Native950InventionGizmos.random=new Random(seed);f.button(1712,24,-1,-1,1);f.run(2);phase(f,14);check(f.amount(36720)==1,"Earned weapon gizmo");f.closeModal();saved(p);
  p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(id==36374)Native950InventionInfoUi.openMaterials(p);return true;}});talk(f,view,doc,false);phase(f,14);check(f.amount(36374)==0&&Native950InventionInfoUi.isOpen(p,1709)&&!p.getDialogueManager().hasDialogue(),"Replacement Materials screen preserves pending final reward and is not overwritten");p.getControlerManager().removeControlerWithoutCheck();f.closeModal();f.run(2);
  talk(f,view,doc);phase(f,15);check(f.amount(36374)==3&&f.amount(36720)==1,"Three spare parts; gizmo attachment optional");talk(f,view,doc);check(f.amount(36374)==3&&f.varbits.get(30223)==105,"Final reward once and client complete105");check(p.getSkills().addNative950RewardXp(Skills.INVENTION,10)==10,"Completed tutorial admits later rewards");saved(p);view.close();doc.finish();
 }}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);check(com.rs.cores.CoresManager.getNative950Scheduler().failed()==0,"No isolated native hook failures");System.out.println("PASS "+checks+" Invention tutorial whole activity checks");}
}



