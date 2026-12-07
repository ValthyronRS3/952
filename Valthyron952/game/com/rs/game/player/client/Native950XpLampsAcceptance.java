package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Real encrypted backpack, Choose and dynamic confirmation packets. No player files. */
public final class Native950XpLampsAcceptance {
 private static int checks;
 private static final int[] CODES={1,5,2,6,3,7,4,16,18,19,15,17,11,14,13,9,8,10,20,21,12,23,22,24,25,26,27,28,29};
 public static void main(String[] args)throws Exception {
  if(args.length!=1)throw new IllegalArgumentException("Supply950cache");
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950XpLamps.verify();
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS:116 ordinary, 2 Hunter Mark Shop 4 Agility Arena and 1 Prifddinas Farming lamp; all29 skills; encrypted open/confirm/cancel/replay/stale and fixed unmultiplied XP; "+checks+" assertions. No account files.");
 }
 private static void check(Native950ProductionThirdPassAcceptance.Fixture f){
  for(int skill:new int[]{12,13,25})f.level(skill,80);
  for(Native950XpLamps.Lamp lamp:Native950XpLamps.lamps()) {
   f.clear();int skill=lamp.skill<0?Skills.MINING:lamp.skill;f.level(skill,80);f.give(lamp.id,1);f.run(2);
   double before=f.xp(skill);f.button(lamp.id,1);f.run(1);
   require(Native950XpLamps.isOpen(f.player),"Real Rub failed to mount lamp1263: "+lamp.id);
   confirm(f,74,CODES[skill]);f.run(1);
   double expected=lamp.skill<0?Native950XpLamps.reward(skill,80,lamp.size):Native950XpLamps.reward(lamp,80);
   require(f.amount(lamp.id)==0&&Math.abs(f.xp(skill)-before-expected)<1e-6,"Wrong lamp reward/consumption "+lamp.id);
   confirm(f,74,CODES[skill]);f.run(1);require(Math.abs(f.xp(skill)-before-expected)<1e-6,"Replay awarded XP");
   require(!Native950XpLamps.isOpen(f.player),"Consumed lamp retained modal");
  }
  for(int skill=0;skill<29;skill++) {
   f.clear();for(int req:new int[]{12,13,25})f.level(req,80);f.level(skill,80);
   f.give(28904,1);f.run(2);double before=f.xp(skill);f.button(28904,1);f.run(1);confirm(f,74,CODES[skill]);f.run(1);
   require(f.amount(28904)==0&&Math.abs(f.xp(skill)-before-Native950XpLamps.reward(skill,80,0))<1e-6,"Skill enum not routed "+skill);
  }
  f.clear();f.level(Skills.MINING,1);f.give(23713,1);f.run(2);double before=f.xp(Skills.MINING);f.button(23713,1);f.nativeButton(1263,18,-1,-1);confirm(f,74,13);f.run(1);
  require(Math.abs(f.xp(Skills.MINING)-before-66.3)<1e-6,"Level1 reward applied training multipliers");require(f.hasStat(Skills.MINING),"Missing native stat frame");
  f.clear();f.give(23713,1);f.run(2);f.button(23713,1);confirm(f,82,-1);f.run(1);require(f.amount(23713)==1&&!Native950XpLamps.isOpen(f.player),"Cancel consumed lamp");
  f.button(23713,1);f.nativeButton(1263,91,-1,-1);f.run(1);require(f.amount(23713)==1&&!Native950XpLamps.isOpen(f.player),"Close consumed lamp");
  f.button(23713,1);int slot=f.slot(23713);f.player.getInventory().items.set(slot,new Item(23713,1));confirm(f,74,13);f.run(1);require(f.amount(23713)==1,"Replacement lamp spent by stale confirmation");
  f.button(23713,1);confirm(f,74,0);confirm(f,74,30);confirm(f,73,13);f.run(1);require(f.amount(23713)==1,"Forged actor spent lamp");
  f.input.walking();confirm(f,74,13);f.run(1);require(f.amount(23713)==1,"Closed owner confirmation spent lamp");
  f.clear();f.give(23717,1);f.run(2);f.button(23717,1);confirm(f,74,13);f.run(1);require(f.amount(23717)==1,"Attack lamp gave Mining XP");
  f.clear();f.level(Skills.CRAFTING,79);f.give(39424,1);f.run(2);f.button(39424,1);confirm(f,74,27);f.run(1);require(f.amount(39424)==1,"Invention requirement bypassed");
  f.clear();f.player.getSkills().setXpWithoutRefresh(Skills.MINING,Skills.MAXIMUM_EXP);f.give(23713,1);f.run(2);f.button(23713,1);confirm(f,74,13);f.run(1);require(f.amount(23713)==1,"200m destroyed lamp");
  f.clear();f.give(23713,1);f.give(23713,1);f.run(2);f.player.getInventory().getItem(f.slot(23713)).setCharges(9);f.button(23713,1);f.run(1);require(!Native950XpLamps.isOpen(f.player)&&f.amount(23713)==2,"Modified lamp accepted");
  require(Native950XpLamps.reward(Skills.MINING,110,3)==89597.6,"Wiki110 huge value mismatch");
  require(Native950XpLamps.reward(Skills.ARCHAEOLOGY,120,0)==12891.5,"Real120 cap not used");
  require(Native950XpLamps.reward(Skills.DEFENCE,120,0)==8872.1,"Virtual level escaped99 cap");
  require(Native950XpLamps.reward(Skills.INVENTION,99,0)==4436.0,"Invention halfXP truncation drift");
 }
 private static void confirm(Native950ProductionThirdPassAcceptance.Fixture f,int component,int slot){
  ByteBuf b=Unpooled.buffer(7);b.writeByte((101+f.clientCipher.getAsInt())&255);b.writeInt((1263<<16)|component);b.writeByte(slot>>>8);b.writeByte(slot+128);f.send(b);
 }
 private static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}
