package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.filestore.io.OutputStream;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.item.Item;

/** The single verified Cache morph. All other native player-to-NPC transforms remain refused.
 * 9500x140131CBC ->1EBA: slot0 value1, big-smart NPC, team byte; jumps past customization mask.
 * 0x140132040..272 retains20 colour bytes +BAS; 0x140131550..762 retains name/levels/optional tail.
 * Cache20204 uses Cres model84376 and BAS3290; the quest NPCs16951-53 instead use BAS2834.
 */
public final class Native950DivinationCacheAppearance {
 static final int NPC=20204,BAS=3290,SIZE=2;
 private Native950DivinationCacheAppearance(){}
 static void verify(){
  Native950QuestPinFile.verify("/native950/divination-cache-appearance-950.properties");
  NPCDefinitions d=NPCDefinitions.getNPCDefinitions(NPC);
  if(!"Cres".equals(d.name)||d.size!=SIZE||d.renderEmote!=BAS||d.models==null||d.models.length!=1||d.models[0]!=84376||!Native950EquipmentAnimations.validateBas(BAS))throw new IllegalStateException("Cache Cres assets changed");
 }
 static boolean canStart(Player p){if(p==null||!p.isNative950()||!Cache.isFlatReadOnly()||p.getAppearence().getTransformedNpcId()!=-1)return false;verify();return true;}
 static void begin(Player p){p.getAppearence().transformIntoNPC(NPC);p.setNextAnimation(new Animation(-1));}
 static void humanAnimation(Player p,int id){if(p.getAppearence().getTransformedNpcId()!=NPC)p.setNextAnimation(new Animation(id));}
 static void clear(Player p){if(p!=null&&p.getAppearence()!=null&&p.getAppearence().getTransformedNpcId()==NPC){p.getAppearence().transformIntoNPC(-1);p.setNextAnimation(new Animation(-1));}}
 public static int renderFor(Player p){
  if(p==null||!p.isNative950()||!Cache.isFlatReadOnly()||p.getAppearence().getTransformedNpcId()!=NPC||!Native950DndGuthixianCache.inCache(p))return -1;
  Native950DndGuthixianCache gc=Native950DndGuthixianCache.live();Native950DndGuthixianCache.Visit v=gc==null?null:gc.visit(p);
  return v!=null&&v.player==p&&v.cres&&gc.tick<v.cresUntil?BAS:-1;
 }
 public static byte[] encode(Player p,String name,boolean male,int title,boolean hidden,byte[] colours){
  if(renderFor(p)!=BAS||name==null||name.isEmpty()||name.length()>12||colours==null||colours.length!=10||title < -1||title>32767)return null;
  for(int i=0;i<name.length();i++)if(name.charAt(i)<32||name.charAt(i)>126)return null;
  verify();OutputStream out=new OutputStream();out.writeByte((male?0:1)|((SIZE-1)<<3)|(title==-1?0:0x40));if(title!=-1)out.writeSmart(title);out.writeByte(hidden?1:0);
  Item cape=p.getEquipment().getItem(Equipment.SLOT_CAPE);
  out.writeByte(1);out.writeBigSmart(NPC);out.writeByte(cape==null?0:cape.getDefinitions().getTeamId());
  for(byte colour:colours)out.writeByte(colour);for(int i=0;i<10;i++)out.writeByte(0);out.writeShort(BAS);out.writeString(name);
  boolean pvp=World.isPvpArea(p);out.writeByte(pvp?p.getSkills().getCombatLevel():p.getSkills().getCombatLevelWithSummoning());out.writeByte(pvp?p.getSkills().getCombatLevelWithSummoning():0);out.writeByte(-1);out.writeByte(0);
  byte[] body=new byte[out.getOffset()];System.arraycopy(out.getBuffer(),0,body,0,body.length);return body;
 }
}
