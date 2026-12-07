package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.network.protocol.modern950.*;
import io.netty.buffer.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real Cache inputs and literal950 morph framing; does not claim a rendered-client comparison. */
public final class Native950DivinationCacheAppearanceAcceptance {
 static int checks,inputs;static Native950DndGuthixianCache gc;
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 static void statue(Native950QuestTestFixture f,WorldObject s){f.approach(s);f.objectClick(s,1,s.getId());f.run(2);}
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
  System.out.println("PASS Cache Cres appearance: "+checks+" checks / "+inputs+" encrypted inputs; exact950 morph bytes, self/peer frames, outfits/gender/title, all exit restoration and guarded unsupported forms.");System.exit(0);
 }
 static void run()throws Exception{
  gc=Native950DndGuthixianCache.live();Native950DivinationCacheAppearance.verify();check(true,"Eight paired cache assets verified");
  for(boolean female:new boolean[]{false,true}){
   Native950Divination.Colony c=Native950Divination.colony("flickering");Native950QuestTestFixture f=new Native950QuestTestFixture(female?"creswoman":"cresman",c.standing());
   try{
    f.level(Skills.DIVINATION,90);if(female)f.player.getAppearence().female();
    for(int id:new int[]{58486,1155,1117,1075,4315}){Native950EquipmentTypes.Type t=Native950EquipmentTypes.resolve(id);check(t!=null,"Actual outfit definition "+id);f.player.getEquipment().getItems().set(t.slot,new Item(id));}
    f.player.getAppearence().setTitle(1);f.player.getAppearence().generateAppearenceData();byte[] normal=f.player.getAppearence().getAppeareanceData().clone();Item[] worn=f.player.getEquipment().getItems().getItems().clone();
    Native950DndGuthixianCache.setCounter(f.player,800);WorldObject rift=World.getObjectWithType(new WorldTile(c.riftX,c.riftY,0),10);f.objectClick(rift,5,rift.getId());f.run(3);gc.worldTick();gc.playerTick(f.player);
    Native950DndGuthixianCache.Visit v=gc.visit(f.player);check(v!=null,"Actual entry creates visit");WorldObject s=World.getObjectWithType(new WorldTile(5773,5774,2),10);
    statue(f,s);check(v.cres&&f.player.getAppearence().getTransformedNpcId()==20204,"Actual statue sets only cache-specific Cres");
    check(f.player.getSize()==2&&f.player.getAppearence().getRenderEmote()==3290,"Authoritative size2 and authored movement set3290");
    check(Arrays.equals(worn,f.player.getEquipment().getItems().getItems()),"Morph never rewrites equipment");byte[] morph=body(f.player,female,1);
    wire(f,morph,normal);
    f.player.setNextAnimation(new Animation(-1));Native950DivinationCacheAppearance.humanAnimation(f.player,21231);check(f.player.getNextAnimation()==null||f.player.getNextAnimation().getIds()[0]==-1,"Human-only harvesting animation is suppressed while Cres");
    f.player.reset(true);check(v.cres&&f.player.getAppearence().getTransformedNpcId()==20204&&Arrays.equals(morph,f.player.getAppearence().getAppeareanceData()),"Ordinary player reset retains live Cache authority and valid Cres body");
    long withheld=f.player.getAppearence().getNative950WithheldBodies();f.player.getEquipment().getItems().set(0,new Item(1139));f.player.getAppearence().generateAppearenceData();check(Arrays.equals(morph,f.player.getAppearence().getAppeareanceData())&&f.player.getAppearence().getNative950WithheldBodies()==withheld,"Legitimate outfit changes retain visible Cres");
    statue(f,s);check(!v.cres&&f.player.getAppearence().getTransformedNpcId()==-1&&f.player.getSize()==1,"Early cancellation restores human identity and size");
    byte[] changed=f.player.getAppearence().getAppeareanceData().clone();check(!Arrays.equals(changed,morph)&&!Arrays.equals(changed,normal),"Human restoration reflects actual changed equipment");
    v.cooldownUntil=0;statue(f,s);v.cresUntil=gc.tick+1;gc.tick++;gc.playerTick(f.player);check(f.player.getAppearence().getTransformedNpcId()==-1&&Arrays.equals(changed,f.player.getAppearence().getAppeareanceData()),"Natural expiry restores exact current human body");
    v.cooldownUntil=0;statue(f,s);check(v.cres,"Transform before logout");gc.onLogout(f.player);check(f.player.getAppearence().getTransformedNpcId()==-1&&Arrays.equals(changed,f.player.getAppearence().getAppeareanceData()),"Logout removes only owned Cres appearance");gc.onLogin(f.player);v=gc.visit(f.player);check(!v.cres&&f.player.getAppearence().getTransformedNpcId()==-1,"Login inside Cache starts human");
    v.cooldownUntil=0;statue(f,s);f.move(c.standing().getX(),c.standing().getY(),0);v.settleUntil=0;gc.playerTick(f.player);check(gc.visit(f.player)==null&&f.player.getAppearence().getTransformedNpcId()==-1&&Arrays.equals(changed,f.player.getAppearence().getAppeareanceData()),"Lost-tile cleanup restores current outfit");
    // No generic transform has been silently enabled, including a forged Cache morph outside its visit.
    for(int unsupported:new int[]{16951,20194,20204}){byte[] before=f.player.getAppearence().getAppeareanceData().clone();withheld=f.player.getAppearence().getNative950WithheldBodies();f.player.getAppearence().transformIntoNPC(unsupported);check(f.player.getAppearence().getNative950WithheldBodies()==withheld+1&&Arrays.equals(before,f.player.getAppearence().getAppeareanceData()),"Unsupported/unowned morph remains withheld "+unsupported);f.player.getAppearence().transformIntoNPC(-1);}
    Native950DndGuthixianCache.setCounter(f.player,800);f.approach(rift);f.objectClick(rift,5,rift.getId());f.run(3);v=gc.visit(f.player);statue(f,s);check(v.cres,"Fresh visit can become Cres");
    WorldObject exit=World.getObjectWithType(Native950DndGuthixianCache.RIFT_TILE,10);f.approach(exit);f.objectClick(exit,2,exit.getId());f.run(3);check(gc.visit(f.player)==null&&f.player.getAppearence().getTransformedNpcId()==-1&&Arrays.equals(changed,f.player.getAppearence().getAppeareanceData()),"Actual Exit cache restores human appearance");
    inputs+=f.inputs;
   }finally{gc.onLogout(f.player);f.close();}
  }
 }
 static byte[] body(Player p,boolean female,int title){
  byte[] raw=p.getAppearence().getAppeareanceData().clone();ByteBuf b=Unpooled.wrappedBuffer(raw);try{
   check(b.readUnsignedByte()==(female?0x49:0x48),"Gender/title/size flags match literal950 contract");check(b.readUnsignedByte()==title&&b.readUnsignedByte()==0,"Title smart and visible render byte");
   check(b.readUnsignedByte()==1&&b.readUnsignedShort()==20204&&b.readUnsignedByte()==p.getEquipment().getItem(Equipment.SLOT_CAPE).getDefinitions().getTeamId(),"Morph escape01 4eec; big-smart NPC then actual cape team");
   for(int colour:p.getAppearence().getColoursCopy())check(b.readUnsignedByte()==colour,"Ten preserved colour bytes without ordinary customization mask");for(int i=0;i<10;i++)check(b.readUnsignedByte()==0,"Ten secondary colour bytes");
   check(b.readUnsignedShort()==3290,"Exact Cache BAS0cda");StringBuilder name=new StringBuilder();int next;while((next=b.readUnsignedByte())!=0)name.append((char)next);check(name.toString().equals(p.getUsername()),"Player identity remains its own name");
   check(b.readUnsignedByte()==p.getSkills().getCombatLevelWithSummoning()&&b.readUnsignedByte()==0&&b.readUnsignedByte()==255&&b.readUnsignedByte()==0&&!b.isReadable(),"Original level and optional-tail0 framing consumes every byte");
  }finally{b.release();}return raw;
 }
 static boolean contains(byte[] whole,byte[] part){outer:for(int i=0;i<=whole.length-part.length;i++){for(int j=0;j<part.length;j++)if(whole[i+j]!=part[j])continue outer;return true;}return false;}
 static void wire(Native950QuestTestFixture f,byte[] morph,byte[] human){
  Native950PlayerInfo.Actor[] world=new Native950PlayerInfo.Actor[2048];world[1]=Native950PlayerInfo.Actor.builder(1,f.player.getX(),f.player.getY(),2).appearance(morph).build();world[2]=Native950PlayerInfo.Actor.builder(2,f.player.getX()+2,f.player.getY(),2).appearance(human).build();
  byte[] biased=new byte[morph.length+1];biased[0]=(byte)(morph.length+128);for(int i=0;i<morph.length;i++)biased[i+1]=(byte)(morph[i]^128);
  for(int local:new int[]{1,2}){Native950PlayerInfo.ViewState view=new Native950PlayerInfo.ViewState(local);Native950PlayerInfo.initialScene(view,world,15,0,0,0);Native950Packets.Packet frame=Native950PlayerInfo.frame(view,world);check(contains(frame.payload(),biased),"Actual multi-player encoder includes exact biased Cres body for viewer"+local);f.channel.write(frame);f.drain();check(f.count(Native950Protocol.ServerPacket.PLAYER_INFO)>0,"ISAAC framing accepts native Cres appearance for viewer"+local);}
 }
}
