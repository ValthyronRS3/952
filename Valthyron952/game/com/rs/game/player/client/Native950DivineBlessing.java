package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.tasks.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.IntUnaryOperator;

/** Brooch divine blessings: first eligible XP per minute,10% spawn,30s,4 equal-type components. */
public final class Native950DivineBlessing {
 static final int NPC_ID=27228;
 static IntUnaryOperator random=com.rs.utils.Utils::random;
 static final List<Integer> UNCOMMON=new ArrayList<>(),RARE=new ArrayList<>();
 static final Map<Integer,String> NAMES=new LinkedHashMap<>();
 static {try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950DivineBlessing.class.getResourceAsStream("/native950/divine-blessing-materials-950.tsv"),StandardCharsets.UTF_8))){for(String line=in.readLine();line!=null;line=in.readLine()){if(line.startsWith("#")||line.isEmpty())continue;String[] cells=line.split("\t");int slot=Integer.parseInt(cells[0]);if(NAMES.put(slot,cells[1])!=null)throw new IOException("Duplicate blessing material");(cells[2].equals("rare")?RARE:UNCOMMON).add(slot);}if(UNCOMMON.size()!=22||RARE.size()!=33)throw new IOException("Wrong blessing table sizes");}catch(IOException bad){throw new ExceptionInInitializerError(bad);}}
 static final Map<NPC,Spawn> SPAWNS=new LinkedHashMap<>();
 static final class Spawn {final String owner;final long until;int material=-1;boolean collecting;Spawn(Player p){owner=p.getUsername();until=Native950Dnd.now()+30000;}}
 private Native950DivineBlessing(){}
 public static void verify(){Native950BroochOfTheGods.verify();for(Map.Entry<Integer,String> row:NAMES.entrySet())if(!row.getValue().equals(Native950Invention.materialName(row.getKey())))throw new IllegalStateException("Changed blessing material "+row.getKey());}
 static boolean eligible(int skill){switch(skill){case Skills.ATTACK:case Skills.STRENGTH:case Skills.DEFENCE:case Skills.HITPOINTS:case Skills.RANGE:case Skills.MAGIC:case Skills.PRAYER:case Skills.SUMMONING:case Skills.NECROMANCY:return false;default:return skill>=0&&skill<Skills.SKILL_COUNT;}}
 public static void xp(Player p,int skill,double xp){if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly()||xp<=0||!eligible(skill)||Native950BroochOfTheGods.worn(p)==null||Native950Invention.requirement(p)!=null)return;long minute=Native950Dnd.now()/60000+1;if(Native950Dnd.get(p,"blessing.minute")==minute)return;Native950Dnd.put(p,"blessing.minute",minute);if(random.applyAsInt(10)==0)spawn(p);}
 static NPC spawn(Player p){verify();WorldTile at=new WorldTile(p);for(int[] d:new int[][]{{1,0},{0,1},{-1,0},{0,-1}})if(World.isFloorFree(p.getPlane(),p.getX()+d[0],p.getY()+d[1],1)){at=new WorldTile(p.getX()+d[0],p.getY()+d[1],p.getPlane());break;}NPC npc=NPC.createNative950Diagnostic(NPC_ID,at);SPAWNS.put(npc,new Spawn(p));
  try{World.addNative950Npc(npc);World.updateEntityRegion(npc);Native950World.getInstance().nativeNpcs().add(npc);}catch(RuntimeException bad){despawn(npc);throw bad;}
  if(Native950PotionBuffs.spiritAttractionActive(p)){p.sendMessage("<col=ffff00>A blessing from the gods appears. Your spirit attraction potion allows you to catch it as it spawns.");collect(p,npc,1);}else p.sendMessage("<col=ffff00>A blessing from the gods appears, interested in your actions.");
  WorldTasksManager.schedule(new WorldTask(){public void run(){expire(npc);}},50);return npc;
 }
 static void despawn(NPC npc){SPAWNS.remove(npc);Native950World.getInstance().nativeNpcs().remove(npc);if(!npc.hasFinished())World.removeNative950Npc(npc);}
 static void expire(NPC npc){Spawn s=SPAWNS.get(npc);if(s==null)return;for(Player p:World.getPlayers())if(p!=null&&p.isActive()&&!p.hasFinished()&&s.owner.equals(p.getUsername()))p.sendMessage("<col=ae0000>A blessing from the gods disappears before you could receive a gift from it.");despawn(npc);}
 public static boolean visible(Player p,NPC npc){Spawn s=SPAWNS.get(npc);return s==null||p!=null&&s.owner.equals(p.getUsername());}
 static boolean handles(NPC npc,int option){return npc!=null&&npc.getId()==NPC_ID&&SPAWNS.containsKey(npc)&&option==1&&"Capture".equalsIgnoreCase(npc.getNative950MenuOption(option));}
 static int reward(int rarity,int selection){List<Integer> rows=rarity==0?RARE:UNCOMMON;if(rarity<0||rarity>=100||selection<0||selection>=rows.size())throw new IllegalArgumentException();return rows.get(selection);}
 static boolean collect(Player p,NPC npc,int option){if(!handles(npc,option))return false;Spawn s=SPAWNS.get(npc);if(!Native950RunePouches.live(p)||!visible(p,npc)||p.getPlane()!=npc.getPlane()||!p.withinDistance(npc,16))return true;if(Native950Dnd.now()>=s.until){expire(npc);return true;}if(s.collecting)return true;s.collecting=true;
  try{if(s.material<0){int rare=random.applyAsInt(100);s.material=reward(rare,random.applyAsInt(rare==0?33:22));}int[] before=Native950Invention.materials(p),after=before.clone();int amount=(int)Math.min(4,Math.max(0L,(long)Native950Invention.materialCap(s.material)-before[s.material]));after[s.material]+=amount;
   Native950Containers c=Native950Skilling.containers(p);if(c==null)return true;Native950FeatureState state=Native950FeatureState.stored(p);
   if(!Native950GraceOfTheElves.commit(p,c.prepareStateCheck(),state,state,new com.rs.game.item.Item[0],new com.rs.game.item.Item[0],()->SPAWNS.get(npc)==s&&!npc.hasFinished()&&visible(p,npc)&&Native950Dnd.now()<s.until&&Arrays.equals(before,Native950Invention.materials(p)),()->Native950Invention.restoreMaterials(p,after)))return true;
   despawn(npc);p.sendMessage("<col=ffff00>The blessing grants you "+amount+" "+NAMES.get(s.material)+"."+(amount<4?" Your material storage is full.":""));return true;
  }finally{s.collecting=false;}
 }
}
