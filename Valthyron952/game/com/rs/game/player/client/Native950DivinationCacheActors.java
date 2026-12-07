package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import java.util.Arrays;

/** The authored per-viewer Cache forms. Only owned active actors use their variable parent on the wire.
 * The real NPC remains the active child so server BAS, collision and existing subdual authority are unchanged.
 * The stable client parent reads varbit25550 on every form lookup; existing HUD publication changes menus
 * for already visible actors without replacing their identity or requiring a definition-transform mask.
 */
public final class Native950DivinationCacheActors {
 private Native950DivinationCacheActors(){}
 static void verify(){
  Native950QuestPinFile.verify("/native950/divination-cache-actors-950.properties");
  VarBitDefinitions v=VarBitDefinitions.getClientVarpBitDefinitions(25550);
  if(v.baseVar!=4848||v.startBit!=3||v.endBit!=3)throw new IllegalStateException("Cache actor selector changed");
  for(int parent:new int[]{20192,20196,20200}){
   NPCDefinitions d=NPCDefinitions.getNPCDefinitions(parent),human=NPCDefinitions.getNPCDefinitions(parent+1),cres=NPCDefinitions.getNPCDefinitions(parent+2),subdued=NPCDefinitions.getNPCDefinitions(parent+3);
   if(d.varbitId!=25550||d.varId!=-1||d.size!=2||!Arrays.equals(d.transformTo,new int[]{parent+1,parent+2,-1})||human.size!=2||cres.size!=2||subdued.size!=2||human.renderEmote!=cres.renderEmote||!Arrays.equals(human.models,cres.models)||!"Disable".equals(cres.menuOptions[0]))throw new IllegalStateException("Cache actor forms changed: "+parent);
   for(String op:human.menuOptions)if(op!=null)throw new IllegalStateException("Human automaton gained a menu operation");
   for(String op:subdued.menuOptions)if(op!=null)throw new IllegalStateException("Subdued automaton gained a menu operation");
  }
 }
 static int definition(NPC npc){
  int id=npc.getId();
  if(id!=20194&&id!=20198&&id!=20202)return id;
  if(!npc.isNative950()||npc.hasFinished()||!Native950DndGuthixianCache.inCache(npc)||npc.getIndex()<0||World.getNPCs().get(npc.getIndex())!=npc)return id;
  Native950DndGuthixianCache gc=Native950DndGuthixianCache.live();
  Native950DndGuthixianCache.Auto a=gc==null?null:gc.autoOf(npc);
  return a!=null&&a.active()&&a.kind.active==id?id-2:id;
 }
}
